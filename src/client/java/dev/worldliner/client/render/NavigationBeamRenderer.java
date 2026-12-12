package dev.worldliner.client.render;

import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.navigation.NavigationTarget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Live navigation beam using Minecraft 1.21.11's native gizmo pipeline. */
public final class NavigationBeamRenderer {
    private NavigationBeamRenderer() {}

    public static void tick(MinecraftClient client) {
        NavigationTarget target = NavigationController.getTarget();
        if (target == null || client.player == null || client.world == null
                || !NavigationController.isSameDimension(client.world.getRegistryKey(), target.dimension())) {
            return;
        }

        Vec3d start = new Vec3d(client.player.getX(), client.player.getY() + client.player.getHeight() * 0.5, client.player.getZ());
        Vec3d end = new Vec3d(target.x() + 0.5, target.y() + 0.5, target.z() + 0.5);
        float pulse = (float) ((Math.sin(client.world.getTime() * 0.24) + 1.0) * 0.5);
        int rgb = target.color() & 0x00FFFFFF;
        int glow = argb(0.42f, rgb);
        int core = argb(0.98f, brighten(rgb, 0.24f));

        try (var ignored = client.newGizmoScope()) {
            GizmoDrawing.line(start, end, glow, 7.0f + pulse * 1.2f)
                    .ignoreOcclusion().withLifespan(100);
            GizmoDrawing.line(start, end, core, 2.2f + pulse * 0.45f)
                    .ignoreOcclusion().withLifespan(100);
            GizmoDrawing.point(end, argb(1.0f, rgb), 8.0f + pulse * 2.0f)
                    .ignoreOcclusion().withLifespan(100);
            GizmoDrawing.blockLabel(target.name(),
                            new net.minecraft.util.math.BlockPos(target.x(), target.y(), target.z()),
                            2, argb(1.0f, rgb), 1.0f)
                    .ignoreOcclusion().withLifespan(100);
        }
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    private static int brighten(int rgb, float amount) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + Math.round(255.0f * amount));
        int g = Math.min(255, ((rgb >> 8) & 0xFF) + Math.round(255.0f * amount));
        int b = Math.min(255, (rgb & 0xFF) + Math.round(255.0f * amount));
        return (r << 16) | (g << 8) | b;
    }
}
