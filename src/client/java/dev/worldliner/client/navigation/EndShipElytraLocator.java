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
 * Searches only full chunk columns that are currently loaded around the selected End City.
 * A missing Elytra notice is issued only after two consecutive scans see the same non-empty
 * loaded-chunk set and no Elytra frame in the search volume. Unloaded chunks are never treated
 * as searched or empty.
 */
public final class EndShipElytraLocator {
    private static final double SEARCH_XZ = 160.0;
    private static final double SEARCH_Y = 96.0;
    private static final double ARRIVAL_NOTICE_RADIUS = 100.0;
    private static final int SEARCH_INTERVAL_TICKS = 10;

    private static NavigationTarget source;
    private static NavigationTarget resolved;
    private static int ticksUntilSearch;
    private static Set<Long> previousLoadedChunks = Set.of();
    private static boolean missingReported;

    private EndShipElytraLocator() {}

    public static void reset() {
        source = null;
        resolved = null;
        ticksUntilSearch = 0;
        previousLoadedChunks = Set.of();
        missingReported = false;
    }

    public static boolean isMissingConfirmed() { return missingReported; }

    public static boolean isElytraTarget(NavigationTarget target) {
        return target != null && "Elytra Item Frame".equals(target.name());
    }

    public static NavigationTarget resolve(MinecraftClient client, NavigationTarget target) {
        if (client.world == null || !client.world.getRegistryKey().equals(World.END)
                || target.dimension() != WorldDimension.END
                || !target.name().toLowerCase(Locale.ROOT).contains("city")) {
            return target;
        }

        if (!target.equals(source)) {
            source = target;
            resolved = null;
            ticksUntilSearch = 0;
            previousLoadedChunks = Set.of();
            missingReported = false;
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
            missingReported = false;
            return resolved;
        }

        // A previously found frame may have unloaded or been removed; never keep a stale target.
        if (resolved != null) {
            resolved = null;
            previousLoadedChunks = Set.of();
            missingReported = false;
        }

        // Require the loaded-chunk set to remain identical across two scans. This avoids
        // declaring a miss while the player is still loading new parts of the city.
        boolean stableLoadedSet = !loadedChunks.isEmpty() && loadedChunks.equals(previousLoadedChunks);
        previousLoadedChunks = loadedChunks;

        if (client.player != null && !missingReported && stableLoadedSet) {
            double dx = client.player.getX() - (target.x() + 0.5);
            double dz = client.player.getZ() - (target.z() + 0.5);
            if (dx * dx + dz * dz <= ARRIVAL_NOTICE_RADIUS * ARRIVAL_NOTICE_RADIUS) {
                missingReported = true;
                client.player.playSound(SoundEvents.ENTITY_VINDICATOR_AMBIENT, 1.0F, 0.8F);
                client.player.sendMessage(net.minecraft.text.Text.literal(
                        "§bWorld Liner §7» §cNo Elytra frame found in " + loadedChunks.size()
                                + " currently loaded chunks. Keep exploring the city."), false);
            }
        }
        return target;
    }

    private static Set<Long> collectLoadedChunks(MinecraftClient client, Box area) {
        Set<Long> loaded = new HashSet<>();
        int minChunkX = ChunkPos.getSectionCoord((int) Math.floor(area.minX));
        int maxChunkX = ChunkPos.getSectionCoord((int) Math.floor(area.maxX));
        int minChunkZ = ChunkPos.getSectionCoord((int) Math.floor(area.minZ));
        int maxChunkZ = ChunkPos.getSectionCoord((int) Math.floor(area.maxZ));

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
