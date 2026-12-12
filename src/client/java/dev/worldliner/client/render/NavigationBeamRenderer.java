package dev.worldliner.client.render;

import dev.worldliner.client.navigation.EndShipElytraLocator;
import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.navigation.NavigationTarget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/**
 * Draws a clean chain of directional chevrons from the player to the active destination.
 * This is a visual bearing guide, not a terrain-aware pathfinder.
 */
public final class NavigationBeamRenderer {
    private static final int MAX_ARROWS = 9;
    private static final double ARROW_SPACING = 12.0;
    private static final double ARROW_LENGTH = 1.35;
    private static final double ARROW_HALF_WIDTH = 0.62;

    private NavigationBeamRenderer() {}

    public static void tick(MinecraftClient client) {
        NavigationTarget original = NavigationController.getTarget();
        if (original == null || client.player == null || client.world == null
                || !NavigationController.isSameDimension(client.world.getRegistryKey(), original.dimension())) {
            return;
        }

        NavigationTarget target = EndShipElytraLocator.resolve(client, original);
        Vec3d start = new Vec3d(client.player.getX(),
                client.player.getY() + client.player.getHeight() * 0.5, client.player.getZ());
        Vec3d end = new Vec3d(target.x() + 0.5, target.y() + 0.5, target.z() + 0.5);
        Vec3d offset = end.subtract(start);
        double distance = offset.length();
        if (distance < 0.001) return;

        Vec3d direction = offset.multiply(1.0 / distance);
        Vec3d referenceUp = Math.abs(direction.dotProduct(new Vec3d(0.0, 1.0, 0.0))) > 0.94
                ? new Vec3d(0.0, 0.0, 1.0)
                : new Vec3d(0.0, 1.0, 0.0);
        Vec3d side = direction.crossProduct(referenceUp).normalize();
        Vec3d arrowUp = side.crossProduct(direction).normalize();

        float pulse = (float) ((Math.sin(client.world.getTime() * 0.18) + 1.0) * 0.5);
        int rgb = target.color() & 0x00FFFFFF;
        int arrowColor = argb(0.96f, rgb);
        int tipColor = argb(1.0f, rgb);

        int arrowCount = Math.min(MAX_ARROWS, Math.max(1, (int) Math.floor(distance / ARROW_SPACING)));
        double phase = (client.world.getTime() % 20L) / 20.0;
        try (var ignored = client.newGizmoScope()) {
            for (int i = 0; i < arrowCount; i++) {
                double progress = (i + 1.0 + phase) / (arrowCount + 1.5);
                Vec3d tip = start.add(offset.multiply(progress));
                drawArrow(tip, direction, side, arrowColor, 2.4f + pulse * 0.25f);
            }

            // A small destination marker remains visible even when the route is short.
            GizmoDrawing.point(end, tipColor, 6.0f + pulse)
                    .ignoreOcclusion().withLifespan(1);
            GizmoDrawing.blockLabel(target.name(),
                            new BlockPos(target.x(), target.y(), target.z()),
                            2, tipColor, 1.0f)
                    .ignoreOcclusion().withLifespan(1);
        }
    }

    private static void drawArrow(Vec3d tip, Vec3d direction, Vec3d side, int color, float width) {
        Vec3d back = tip.subtract(direction.multiply(ARROW_LENGTH));
        Vec3d left = back.add(side.multiply(ARROW_HALF_WIDTH))
                .add(direction.multiply(ARROW_LENGTH * 0.12));
        Vec3d right = back.subtract(side.multiply(ARROW_HALF_WIDTH))
                .add(direction.multiply(ARROW_LENGTH * 0.12));
        GizmoDrawing.line(back, tip, color, width).ignoreOcclusion().withLifespan(1);
        GizmoDrawing.line(left, tip, color, width).ignoreOcclusion().withLifespan(1);
        GizmoDrawing.line(right, tip, color, width).ignoreOcclusion().withLifespan(1);
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
