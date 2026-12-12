package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.concurrent.atomic.AtomicReference;

/** Owns the active destination and arrival/cancellation lifecycle. */
public final class NavigationController {
    private static final AtomicReference<NavigationTarget> TARGET = new AtomicReference<>();
    private static final double ARRIVAL_DISTANCE = 5.0;

    private NavigationController() {}

    public static void setTarget(String name, WorldDimension dimension, int x, int y, int z, int color) {
        EndShipElytraLocator.reset();
        TARGET.set(new NavigationTarget(name, dimension, x, y, z, color));
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§bWorld Liner §7» §fNavigation set: §e" + name
                    + " §8(" + x + ", " + y + ", " + z + ")"), true);
        }
    }

    public static void clear() {
        if (AutoExploreController.isActive()) {
            AutoExploreController.stop(MinecraftClient.getInstance());
        }
        EndShipElytraLocator.reset();
        if (TARGET.getAndSet(null) != null) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) client.player.sendMessage(
                    Text.literal("§bWorld Liner §7» §cNavigation cancelled."), true);
        }
    }

    /** Clears the current route without cancelling Auto Explore's waiting state. */
    public static void clearForAutoExplore() {
        EndShipElytraLocator.reset();
        TARGET.set(null);
    }

    public static NavigationTarget getTarget() { return TARGET.get(); }

    public static void tick(MinecraftClient client) {
        NavigationTarget original = TARGET.get();
        if (original == null || client.player == null || client.world == null) return;

        NavigationTarget target = EndShipElytraLocator.resolve(client, original);
        if (AutoExploreController.isActive() && EndShipElytraLocator.isMissingConfirmed()) {
            AutoExploreController.onCityMissing(client, original);
            return;
        }
        NavigationHud.tick(client, target);
        if (!isSameDimension(client.world.getRegistryKey(), target.dimension())) return;

        // Reaching the city is not completion: only reaching its discovered Elytra frame is.
        if (original.name().toLowerCase(java.util.Locale.ROOT).contains("city")
                && !EndShipElytraLocator.isElytraTarget(target)) {
            return;
        }

        double px = client.player.getX();
        double py = client.player.getY() + client.player.getHeight() * 0.5;
        double pz = client.player.getZ();
        double dx = target.x() + 0.5 - px;
        double dy = target.y() + 0.5 - py;
        double dz = target.z() + 0.5 - pz;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance <= ARRIVAL_DISTANCE) {
            if (AutoExploreController.isActive() && EndShipElytraLocator.isElytraTarget(target)) {
                AutoExploreController.onElytraReached(client, original);
                return;
            }
            if (TARGET.compareAndSet(original, null)) {
                EndShipElytraLocator.reset();
                client.player.sendMessage(Text.literal("§bWorld Liner §7» §aElytra destination reached!"), true);
            }
        }
    }

    public static boolean isSameDimension(net.minecraft.registry.RegistryKey<World> current, WorldDimension target) {
        return switch (target) {
            case OVERWORLD -> current.equals(World.OVERWORLD);
            case NETHER -> current.equals(World.NETHER);
            case END -> current.equals(World.END);
        };
    }
}
