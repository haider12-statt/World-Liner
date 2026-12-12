package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.Locale;

/**
 * Re-scans the selected End City for Elytra frames in currently loaded chunks.
 * It cannot prove that unloaded parts of a city contain no Elytra.
 */
public final class EndShipElytraLocator {
    private static final double SEARCH_XZ = 160.0;
    private static final double SEARCH_Y = 96.0;
    private static final double ARRIVAL_NOTICE_RADIUS = 100.0;
    private static final int SEARCH_INTERVAL_TICKS = 10;
    private static final int MISSING_CONFIRM_TICKS = 60;

    private static NavigationTarget source;
    private static NavigationTarget resolved;
    private static int ticksUntilSearch;
    private static int nearbyTicks;
    private static boolean missingReported;

    private EndShipElytraLocator() {}

    public static void reset() {
        source = null;
        resolved = null;
        ticksUntilSearch = 0;
        nearbyTicks = 0;
        missingReported = false;
    }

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
            nearbyTicks = 0;
            missingReported = false;
        }

        if (ticksUntilSearch-- > 0) return resolved != null ? resolved : target;
        ticksUntilSearch = SEARCH_INTERVAL_TICKS;

        Box searchArea = new Box(
                target.x() - SEARCH_XZ, target.y() - SEARCH_Y, target.z() - SEARCH_XZ,
                target.x() + SEARCH_XZ, target.y() + SEARCH_Y, target.z() + SEARCH_XZ
        );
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
            nearbyTicks = 0;
            missingReported = false;
            return resolved;
        }

        // A previously found frame may have unloaded or been removed; never keep a stale target.
        if (resolved != null) {
            resolved = null;
            nearbyTicks = 0;
            missingReported = false;
        }

        if (client.player != null && !missingReported) {
            double dx = client.player.getX() - (target.x() + 0.5);
            double dz = client.player.getZ() - (target.z() + 0.5);
            if (dx * dx + dz * dz <= ARRIVAL_NOTICE_RADIUS * ARRIVAL_NOTICE_RADIUS) {
                nearbyTicks += SEARCH_INTERVAL_TICKS;
                if (nearbyTicks >= MISSING_CONFIRM_TICKS) {
                    missingReported = true;
                    client.player.playSound(SoundEvents.ENTITY_VINDICATOR_AMBIENT, 1.0F, 0.8F);
                    client.player.sendMessage(net.minecraft.text.Text.literal(
                            "§bWorld Liner §7» §cNo Elytra found in currently loaded chunks. Keep exploring the city."), false);
                }
            } else {
                nearbyTicks = 0;
            }
        }
        return target;
    }
}
