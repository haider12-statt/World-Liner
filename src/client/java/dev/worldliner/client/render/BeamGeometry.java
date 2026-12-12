package dev.worldliner.client.render;

import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a camera-independent, low-poly tube for the live navigation beam.
 *
 * <p>The returned vertices are world-space positions. The renderer is responsible
 * for camera-relative transforms and submitting the quads to the active world pass.
 * Geometry is intentionally bounded so long Elytra routes cannot create unbounded
 * per-frame vertex work.</p>
 */
public final class BeamGeometry {
    private static final int SIDES = 6;
    private static final double MAX_SEGMENT_LENGTH = 12.0;
    private static final int MAX_SEGMENTS = 96;
    private static final double MIN_RADIUS = 0.055;
    private static final double MAX_RADIUS = 0.095;

    private BeamGeometry() {}

    public record Vertex(Vec3d position, float red, float green, float blue, float alpha) {}

    /**
     * Creates a gently pulsing tube along the direct player-to-target vector.
     * The path remains straight; only its radius and brightness animate.
     */
    public static List<Vertex> create(Vec3d start, Vec3d end, int rgb, float pulse) {
        Vec3d delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 0.001) return List.of();

        Vec3d direction = delta.multiply(1.0 / distance);
        Vec3d reference = Math.abs(direction.y) > 0.92
                ? new Vec3d(1.0, 0.0, 0.0)
                : new Vec3d(0.0, 1.0, 0.0);
        Vec3d axisA = direction.crossProduct(reference).normalize();
        Vec3d axisB = direction.crossProduct(axisA).normalize();

        int segments = Math.max(1, Math.min(MAX_SEGMENTS,
                (int) Math.ceil(distance / MAX_SEGMENT_LENGTH)));
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        float brightness = 0.82f + 0.18f * clamp(pulse, 0.0f, 1.0f);
        float r = red / 255.0f * brightness;
        float g = green / 255.0f * brightness;
        float b = blue / 255.0f * brightness;
        float alpha = 0.92f;

        List<Vertex> vertices = new ArrayList<>(segments * SIDES * 4);
        for (int segment = 0; segment < segments; segment++) {
            double t0 = (double) segment / segments;
            double t1 = (double) (segment + 1) / segments;
            double radius0 = radiusAt(t0, pulse);
            double radius1 = radiusAt(t1, pulse);
            Vec3d center0 = start.add(delta.multiply(t0));
            Vec3d center1 = start.add(delta.multiply(t1));

            for (int side = 0; side < SIDES; side++) {
                double a0 = Math.PI * 2.0 * side / SIDES;
                double a1 = Math.PI * 2.0 * (side + 1) / SIDES;
                Vec3d radial0 = axisA.multiply(Math.cos(a0)).add(axisB.multiply(Math.sin(a0)));
                Vec3d radial1 = axisA.multiply(Math.cos(a1)).add(axisB.multiply(Math.sin(a1)));

                vertices.add(vertex(center0.add(radial0.multiply(radius0)), r, g, b, alpha));
                vertices.add(vertex(center0.add(radial1.multiply(radius0)), r, g, b, alpha));
                vertices.add(vertex(center1.add(radial1.multiply(radius1)), r, g, b, alpha));
                vertices.add(vertex(center1.add(radial0.multiply(radius1)), r, g, b, alpha));
            }
        }
        return List.copyOf(vertices);
    }

    private static double radiusAt(double t, float pulse) {
        double endTaper = Math.min(1.0, Math.min(t * 10.0, (1.0 - t) * 10.0));
        double pulseScale = 0.92 + 0.08 * clamp(pulse, 0.0f, 1.0f);
        return (MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * endTaper) * pulseScale;
    }

    private static Vertex vertex(Vec3d position, float r, float g, float b, float a) {
        return new Vertex(position, r, g, b, a);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
