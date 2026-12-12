package dev.worldliner.client.render;

import dev.worldliner.client.navigation.EndShipElytraLocator;
import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.navigation.NavigationTarget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Single clean navigation beam using Minecraft 1.21.11's native gizmo pipeline. */
public final class NavigationBeamRenderer {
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
        float pulse = (float) ((Math.sin(client.world.getTime() * 0.18) + 1.0) * 0.5);
        int rgb = target.color() & 0x00FFFFFF;

        // Gizmo lifespan is measured in game ticks, not milliseconds.
        // One tick keeps only the current player-to-target segment alive.
        try (var ignored = client.newGizmoScope()) {
            GizmoDrawing.line(start, end, argb(0.96f, rgb), 3.0f + pulse * 0.25f)
                    .ignoreOcclusion().withLifespan(1);
            GizmoDrawing.point(end, argb(1.0f, rgb), 6.0f + pulse)
                    .ignoreOcclusion().withLifespan(1);
            GizmoDrawing.blockLabel(target.name(),
                            new BlockPos(target.x(), target.y(), target.z()),
                            2, argb(1.0f, rgb), 1.0f)
                    .ignoreOcclusion().withLifespan(1);
        }
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
