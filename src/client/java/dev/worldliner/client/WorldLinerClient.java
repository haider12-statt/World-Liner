package dev.worldliner.client;

import dev.worldliner.client.navigation.NavigationController;
import dev.worldliner.client.command.WorldLinerCommands;
import dev.worldliner.client.navigation.WorldLinerWaypointProvider;
import dev.worldliner.client.render.NavigationBeamRenderer;
import fr.asashiin.worldfinder.api.WorldFinderApi;
import fr.asashiin.worldfinder.api.waypoint.WaypointRegistration;
import fr.asashiin.worldfinder.api.waypoint.WorldFinderWaypoints;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldLinerClient implements ClientModInitializer {
    public static final String MOD_ID = "world_liner";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static WaypointRegistration waypointRegistration;
    private static KeyBinding cancelNavigationKey;

    @Override
    public void onInitializeClient() {
        if (WorldFinderApi.apiVersion() < 2) {
            throw new IllegalStateException("World Liner requires WorldFinder API generation 2 or newer.");
        }
        waypointRegistration = WorldFinderWaypoints.registerOwned(new WorldLinerWaypointProvider());
        WorldLinerCommands.register();
        cancelNavigationKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.world_liner.cancel_navigation",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                KeyBinding.Category.MISC
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (cancelNavigationKey.wasPressed()) NavigationController.clear();
            NavigationController.tick(client);
            NavigationBeamRenderer.tick(client);
        });
        LOGGER.info("World Liner 0.1.0 initialized; WorldFinder waypoint provider registered.");
    }

    public static void shutdown() {
        NavigationController.clear();
        if (waypointRegistration != null) {
            waypointRegistration.close();
            waypointRegistration = null;
        }
    }
}
