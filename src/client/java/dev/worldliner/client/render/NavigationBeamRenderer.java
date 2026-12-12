package dev.worldliner.client.render;

import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.navigation.NavigationTarget;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Submits one continuous 3D beam to the world's translucent render pass.
 * Geometry is rebuilt from the live player position, so Elytra movement is tracked
 * without spawning or retaining particle entities.
 */
public final class NavigationBeamRenderer {
    private NavigationBeamRenderer() {}

    public static void register() {
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(NavigationBeamRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        NavigationTarget target = NavigationController.getTarget();
        MinecraftClient client = MinecraftClient.getInstance();
        if (target == null || client.player == null || client.world == null || context.consumers() == null) {
            return;
        }

        Vec3d start = client.player.getPos().add(0.0, client.player.getHeight() * 0.5, 0.0);
        Vec3d end = new Vec3d(target.x() + 0.5, target.y() + 0.5, target.z() + 0.5);
        Vec3d camera = client.gameRenderer.getCamera().getPos();
        float pulse = (float) ((Math.sin(System.nanoTime() / 450_000_000.0) + 1.0) * 0.5);

        List<BeamGeometry.Vertex> vertices = BeamGeometry.create(start, end, target.color(), pulse);
        if (vertices.isEmpty()) return;

        VertexConsumer consumer = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        var matrix = context.matrices().peek().getPositionMatrix();
        for (BeamGeometry.Vertex vertex : vertices) {
            Vec3d relative = vertex.position().subtract(camera);
            consumer.vertex(matrix, (float) relative.x, (float) relative.y, (float) relative.z)
                    .color(vertex.red(), vertex.green(), vertex.blue(), vertex.alpha());
        }
    }
}
