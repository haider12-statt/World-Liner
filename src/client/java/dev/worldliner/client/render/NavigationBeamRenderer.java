package dev.worldliner.client.render;

import dev.worldliner.client.navigation.EndShipElytraLocator;
import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.navigation.NavigationTarget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Shows a high-contrast direction arrow above the player's head in third-person view. */
public final class NavigationBeamRenderer {
    private static final double CITY_HIDE_RADIUS_XZ = 100.0;
    private static final double ELYTRA_HIDE_DISTANCE = 5.0;
    private static final double ARROW_LENGTH = 2.35;
    private static final double ARROW_HEAD_LENGTH = 0.78;
    private static final double ARROW_HALF_WIDTH = 0.72;
    private static final double HEIGHT_ABOVE_HEAD = 0.95;

    private NavigationBeamRenderer() {}

    public static void tick(MinecraftClient client) {
        NavigationTarget original = NavigationController.getTarget();
        if (original == null || client.player == null || client.world == null
                || client.options.getPerspective() == Perspective.FIRST_PERSON
                || !NavigationController.isSameDimension(client.world.getRegistryKey(), original.dimension())) {
            return;
        }

        NavigationTarget target = EndShipElytraLocator.resolve(client, original);
        double dx = target.x() + 0.5 - client.player.getX();
        double dz = target.z() + 0.5 - client.player.getZ();
        boolean headingToElytra = EndShipElytraLocator.isElytraTarget(target);

        // Hide the city bearing on arrival, but keep the Elytra bearing until the frame is reached.
        if (headingToElytra) {
            double dy = target.y() + 0.5 - (client.player.getY() + client.player.getHeight() * 0.5);
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) <= ELYTRA_HIDE_DISTANCE) return;
        } else if (Math.sqrt(dx * dx + dz * dz) <= CITY_HIDE_RADIUS_XZ) {
            return;
        }

        Vec3d direction = new Vec3d(dx, 0.0, dz);
        if (direction.lengthSquared() < 0.0001) {
            Vec3d look = client.player.getRotationVec(1.0f);
            direction = new Vec3d(look.x, 0.0, look.z);
        }
        if (direction.lengthSquared() < 0.0001) return;
        direction = direction.normalize();
        Vec3d side = new Vec3d(-direction.z, 0.0, direction.x);

        Vec3d center = new Vec3d(client.player.getX(),
                client.player.getY() + client.player.getHeight() + HEIGHT_ABOVE_HEAD,
                client.player.getZ());
        Vec3d tip = center.add(direction.multiply(ARROW_LENGTH * 0.5));
        Vec3d back = center.subtract(direction.multiply(ARROW_LENGTH * 0.5));
        Vec3d wingBase = tip.subtract(direction.multiply(ARROW_HEAD_LENGTH));
        Vec3d left = wingBase.add(side.multiply(ARROW_HALF_WIDTH));
        Vec3d right = wingBase.subtract(side.multiply(ARROW_HALF_WIDTH));

        float pulse = (float) ((Math.sin(client.world.getTime() * 0.22) + 1.0) * 0.5);
        int glowColor = argb(0.98f, target.color() & 0x00FFFFFF);

        try (var ignored = client.newGizmoScope()) {
            drawLine(back, tip, 0xF0000000, 9.0f);
            drawLine(left, tip, 0xF0000000, 9.0f);
            drawLine(right, tip, 0xF0000000, 9.0f);
            drawLine(back, tip, glowColor, 5.0f + pulse * 0.7f);
            drawLine(left, tip, glowColor, 5.0f + pulse * 0.7f);
            drawLine(right, tip, glowColor, 5.0f + pulse * 0.7f);
            GizmoDrawing.point(tip, 0xFFFFFFFF, 4.0f + pulse)
                    .ignoreOcclusion().withLifespan(1);
        }
    }

    private static void drawLine(Vec3d from, Vec3d to, int color, float width) {
        GizmoDrawing.line(from, to, color, width).ignoreOcclusion().withLifespan(1);
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
