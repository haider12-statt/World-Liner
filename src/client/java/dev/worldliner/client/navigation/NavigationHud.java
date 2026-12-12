package dev.worldliner.client.navigation;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Compact action-bar guidance, designed to remain usable on touch devices. */
public final class NavigationHud {
    private static final int UPDATE_INTERVAL_TICKS = 5;
    private static final double MOVEMENT_THRESHOLD = 0.035;
    private static int ticks;
    private static boolean dimensionWarningShown;

    private NavigationHud() {}

    public static void tick(MinecraftClient client, NavigationTarget target) {
        if (client.player == null || target == null) {
            ticks = 0;
            dimensionWarningShown = false;
            return;
        }
        if (++ticks < UPDATE_INTERVAL_TICKS) return;
        ticks = 0;

        if (client.world == null
                || !NavigationController.isSameDimension(client.world.getRegistryKey(), target.dimension())) {
            if (!dimensionWarningShown) {
                client.player.sendMessage(Text.literal("§bWorld Liner §7» §cDestination is in another dimension"), true);
                dimensionWarningShown = true;
            }
            return;
        }
        dimensionWarningShown = false;

        Vec3d player = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        double dx = target.x() + 0.5 - player.x;
        double dy = target.y() + 0.5 - (player.y + client.player.getHeight() * 0.5);
        double dz = target.z() + 0.5 - player.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double distance = Math.sqrt(horizontal * horizontal + dy * dy);

        // Minecraft yaw is negative when facing +X (east), while atan2(dx, dz)
        // is positive for an eastward bearing. Add yaw so left/right stay correct.
        double bearing = Math.toDegrees(Math.atan2(dx, dz));
        double relative = MathHelper.wrapDegrees(bearing + client.player.getYaw());
        String arrow = directionArrow(relative);
        String distanceText = formatDistance(distance);
        String altitude = (dy >= 0 ? "§a↑" : "§c↓") + Math.round(Math.abs(dy)) + "m";
        String movement = movementStatus(client, dx, dy, dz, distance);

        client.player.sendMessage(Text.literal("§bWorld Liner §8| " + arrow + " §f" + distanceText
                + " §8| " + altitude + " §8| " + movement + " §8| §7" + target.name()), true);
    }

    /** Positive velocity toward the target means the player is closing the gap. */
    private static String movementStatus(MinecraftClient client, double dx, double dy, double dz, double distance) {
        if (distance < 0.001) return "§aARRIVED";
        Vec3d direction = new Vec3d(dx, dy, dz).normalize();
        double closingSpeed = client.player.getVelocity().dotProduct(direction);
        if (closingSpeed > MOVEMENT_THRESHOLD) return "§aCLOSING";
        if (closingSpeed < -MOVEMENT_THRESHOLD) return "§cRECEDING";
        return "§7STEADY";
    }

    private static String directionArrow(double relative) {
        int sector = Math.floorMod((int) Math.floor((relative + 22.5) / 45.0), 8);
        return switch (sector) {
            case 0 -> "§a↑";
            case 1 -> "§e↗";
            case 2 -> "§e→";
            case 3 -> "§e↘";
            case 4 -> "§c↓";
            case 5 -> "§e↙";
            case 6 -> "§e←";
            default -> "§e↖";
        };
    }

    private static String formatDistance(double distance) {
        if (distance >= 1000.0) return String.format(java.util.Locale.ROOT, "%.2f km", distance / 1000.0);
        return Math.round(distance) + " m";
    }
}
