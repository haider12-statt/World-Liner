package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.waypoint.WaypointProvider;
import fr.asashiin.worldfinder.api.waypoint.WaypointRequest;
import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

public final class WorldLinerWaypointProvider implements WaypointProvider {
    @Override
    public String id() { return "world_liner:live_navigation"; }

    @Override
    public String displayName() { return "World Liner — Draw Navigation Line"; }

    @Override
    public boolean canCreateWaypoint(WaypointRequest request) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client != null && client.player != null && client.world != null
                && matchesDimension(client.world.getRegistryKey(), request.dimension());
    }

    @Override
    public boolean createWaypoint(WaypointRequest request) {
        if (!canCreateWaypoint(request)) return false;
        NavigationTarget selected = new NavigationTarget(request.name(), request.dimension(),
                request.blockX(), request.blockY(), request.blockZ(), request.color());
        AutoExploreController.rememberCity(MinecraftClient.getInstance(), selected);
        NavigationController.setTarget(request.name(), request.dimension(),
                request.blockX(), request.blockY(), request.blockZ(), request.color());
        return true;
    }

    private static boolean matchesDimension(RegistryKey<World> current, WorldDimension target) {
        return switch (target) {
            case OVERWORLD -> current.equals(World.OVERWORLD);
            case NETHER -> current.equals(World.NETHER);
            case END -> current.equals(World.END);
        };
    }
}
