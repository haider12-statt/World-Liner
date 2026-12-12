package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Searches for the Elytra frame only after the player reaches the selected End City.
 * Unloaded chunks are never treated as empty; a missing ship is reported only after
 * the nearby loaded area has remained stable for several scans.
 */
public final class EndShipElytraLocator {
    private static final double SEARCH_XZ = 96.0;
    private static final double SEARCH_Y = 80.0;
    private static final double ARRIVAL_SCAN_RADIUS = 40.0;
    private static final double ARRIVAL_NOTICE_RADIUS = 24.0;
    private static final int SEARCH_INTERVAL_TICKS = 10;
    private static final int REQUIRED_STABLE_SCANS = 10;
    private static final int MIN_LOADED_CHUNKS = 16;

    private static NavigationTarget source;
    private static NavigationTarget resolved;
    private static int ticksUntilSearch;
    private static Set<Long> previousLoadedChunks = Set.of();
    private static int stableScanCount;
    private static boolean missingReported;

    private EndShipElytraLocator() {}

    public static void reset() {
        source = null;
        resolved = null;
        ticksUntilSearch = 0;
        previousLoadedChunks = Set.of();
        stableScanCount = 0;
        missingReported = false;
    }

    public static boolean isMissingConfirmed() { return missingReported; }

    public static boolean isElytraTarget(NavigationTarget target) {
        return target != null && "Elytra Item Frame".equals(target.name());
    }

    public static NavigationTarget resolve(MinecraftClient client, NavigationTarget target) {
        if (client.world == null || client.player == null
                || !client.world.getRegistryKey().equals(World.END)
                || target.dimension() != WorldDimension.END
                || !target.name().toLowerCase(Locale.ROOT).contains("city")) {
            return target;
        }

        if (!target.equals(source)) {
            source = target;
            resolved = null;
            ticksUntilSearch = 0;
            previousLoadedChunks = Set.of();
            stableScanCount = 0;
            missingReported = false;
        }

        double cityDx = client.player.getX() - (target.x() + 0.5);
        double cityDz = client.player.getZ() - (target.z() + 0.5);
        double cityDistanceSquared = cityDx * cityDx + cityDz * cityDz;

        // Do not scan distant cities while flying toward them. Start the local search
        // only once the player is actually inside the city area.
        if (cityDistanceSquared > ARRIVAL_SCAN_RADIUS * ARRIVAL_SCAN_RADIUS) {
            return target;
        }

        if (ticksUntilSearch-- > 0) return resolved != null ? resolved : target;
        ticksUntilSearch = SEARCH_INTERVAL_TICKS;

        Box searchArea = new Box(
                target.x() - SEARCH_XZ, target.y() - SEARCH_Y, target.z() - SEARCH_XZ,
                target.x() + SEARCH_XZ + 1.0, target.y() + SEARCH_Y + 1.0, target.z() + SEARCH_XZ + 1.0
        );

        Set<Long> loadedChunks = collectLoadedChunks(client, searchArea);
        ItemFrameEntity frame = client.world.getEntitiesByClass(ItemFrameEntity.class, searchArea,
                        entity -> entity.getHeldItemStack().isOf(Items.ELYTRA))
                .stream()
                .min(Comparator.comparingDouble(entity ->
                        entity.squaredDistanceTo(target.x() + 0.5, target.y() + 0.5, target.z() + 0.5)))
                .orElse(null);

        if (frame != null) {
            BlockPos pos = frame.getBlockPos();
            NavigationTarget next = new NavigationTarget("Elytra Item Frame", WorldDimension.END,
                    pos.getX(), pos.getY(), pos.getZ(), target.color());
            if (!next.equals(resolved)) {
                resolved = next;
                if (client.player != null) {
                    client.player.sendMessage(net.minecraft.text.Text.literal(
                            "§bWorld Liner §7» §aElytra frame located! Destination refreshed."), true);
                }
            }
            previousLoadedChunks = loadedChunks;
            stableScanCount = 0;
            missingReported = false;
            return resolved;
        }

        if (resolved != null) {
            resolved = null;
            previousLoadedChunks = Set.of();
            stableScanCount = 0;
            missingReported = false;
        }

        boolean sameLoadedSet = !loadedChunks.isEmpty() && loadedChunks.equals(previousLoadedChunks);
        stableScanCount = sameLoadedSet ? stableScanCount + 1 : 0;
        previousLoadedChunks = loadedChunks;

        if (!missingReported
                && loadedChunks.size() >= MIN_LOADED_CHUNKS
                && stableScanCount >= REQUIRED_STABLE_SCANS
                && cityDistanceSquared <= ARRIVAL_NOTICE_RADIUS * ARRIVAL_NOTICE_RADIUS) {
            missingReported = true;
            client.player.playSound(SoundEvents.ENTITY_VINDICATOR_AMBIENT, 1.0F, 0.8F);
            client.player.sendMessage(net.minecraft.text.Text.literal(
                    "§bWorld Liner §7» §cNo Elytra frame found in this explored End City. Moving to the next candidate."), false);
        }
        return target;
    }

    private static Set<Long> collectLoadedChunks(MinecraftClient client, Box area) {
        Set<Long> loaded = new HashSet<>();
        int minChunkX = Math.floorDiv((int) Math.floor(area.minX), 16);
        int maxChunkX = Math.floorDiv((int) Math.floor(area.maxX), 16);
        int minChunkZ = Math.floorDiv((int) Math.floor(area.minZ), 16);
        int maxChunkZ = Math.floorDiv((int) Math.floor(area.maxZ), 16);

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (client.world.getChunkManager().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) != null) {
                    loaded.add(ChunkPos.toLong(chunkX, chunkZ));
                }
            }
        }
        return loaded;
    }
}
