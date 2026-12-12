package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Owns the active destination and first-pass guide effect.
 * The first milestone uses Minecraft's particle engine to avoid renderer injections.
 */
public final class NavigationController {
    private static final AtomicReference<NavigationTarget> TARGET = new AtomicReference<>();
    private static final double ARRIVAL_DISTANCE = 8.0;
    private static final int MAX_GUIDE_PARTICLES = 64;
    private static int tickCounter;

    private NavigationController() {}

    public static void setTarget(String name, WorldDimension dimension, int x, int y, int z, int color) {
        TARGET.set(new NavigationTarget(name, dimension, x, y, z, color));
        tickCounter = 0;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§bWorld Liner §7» §fNavigation set: §e" + name
                    + " §8(" + x + ", " + y + ", " + z + ")"), true);
        }
    }

    public static void clear() {
        if (TARGET.getAndSet(null) != null) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) client.player.sendMessage(
                    Text.literal("§bWorld Liner §7» §cNavigation cancelled."), true);
        }
    }

    public static NavigationTarget getTarget() { return TARGET.get(); }

    public static void tick(MinecraftClient client) {
        NavigationTarget target = TARGET.get();
        if (target == null || client.player == null || client.world == null) return;
        if (!isSameDimension(client.world.getRegistryKey(), target.dimension())) return;

        double px = client.player.getX();
        double py = client.player.getY() + client.player.getHeight() * 0.5;
        double pz = client.player.getZ();
        double dx = target.x() + 0.5 - px;
        double dy = target.y() + 0.5 - py;
        double dz = target.z() + 0.5 - pz;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance <= ARRIVAL_DISTANCE) {
            if (TARGET.compareAndSet(target, null)) {
                client.player.sendMessage(Text.literal("§bWorld Liner §7» §aDestination reached!"), true);
            }
            return;
        }

        tickCounter++;
        if (tickCounter % 3 != 0) return;

        int count = MathHelper.clamp((int) Math.ceil(distance / 2.5), 8, MAX_GUIDE_PARTICLES);
        for (int i = 1; i <= count; i++) {
            double t = (double) i / count;
            client.world.addParticle(ParticleTypes.END_ROD,
                    px + dx * t, py + dy * t, pz + dz * t, 0.0, 0.0, 0.0);
        }

        if (tickCounter % 6 == 0) {
            for (int i = 0; i < 3; i++) {
                client.world.addParticle(ParticleTypes.END_ROD,
                        target.x() + 0.5 + (client.world.random.nextDouble() - 0.5) * 0.8,
                        target.y() + 0.5 + (client.world.random.nextDouble() - 0.5) * 0.8,
                        target.z() + 0.5 + (client.world.random.nextDouble() - 0.5) * 0.8,
                        0.0, 0.015, 0.0);
            }
        }
    }

    private static boolean isSameDimension(net.minecraft.registry.RegistryKey<World> current, WorldDimension target) {
        return switch (target) {
            case OVERWORLD -> current.equals(World.OVERWORLD);
            case NETHER -> current.equals(World.NETHER);
            case END -> current.equals(World.END);
        };
    }
}
