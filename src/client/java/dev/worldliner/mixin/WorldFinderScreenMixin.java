package dev.worldliner.mixin;

import dev.worldliner.client.navigation.AutoExploreController;
import dev.worldliner.client.navigation.NavigationTarget;
import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Bridges WorldFinder's internal completed structure-scan snapshots to Auto Explore.
 * Reflection keeps WorldFinder's implementation classes out of World Liner's compile classpath.
 */
@Mixin(targets = "fr.asashiin.worldfinder.client.WorldFinderScreen", remap = false)
public abstract class WorldFinderScreenMixin {
    private static final int END_CITY_COLOR = 0xFFD91A6C;

    @Inject(method = "replaceStructureMarkerSnapshot", at = @At("HEAD"), remap = false)
    private void worldliner$captureDiscoveredEndCities(
            @Coerce Object scanKey,
            List<?> markers,
            @Coerce Object sessionIdentity,
            @Coerce Object resourceEpoch,
            CallbackInfo callbackInfo
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || markers == null) return;

        try {
            Object dimension = invoke(scanKey, "dimension");
            if (!"END".equals(String.valueOf(dimension))) return;

            List<NavigationTarget> discovered = new ArrayList<>();
            for (Object marker : markers) {
                String structureId = String.valueOf(invoke(marker, "structureId"));
                String label = String.valueOf(invoke(marker, "label"));
                if (!structureId.contains("end_city")
                        && !label.toLowerCase(java.util.Locale.ROOT).contains("end city")) continue;

                Object position = invoke(marker, "position");
                int x = ((Number) invoke(position, "blockX")).intValue();
                int z = ((Number) invoke(position, "blockZ")).intValue();
                Object blockY = invoke(marker, "blockY");
                int y = blockY instanceof Number number
                        ? number.intValue() : Integer.MIN_VALUE;

                String name = label == null || label.isBlank() || "null".equals(label)
                        ? "End City" : label;
                discovered.add(new NavigationTarget(name, WorldDimension.END,
                        x, y, z, END_CITY_COLOR));
            }
            AutoExploreController.rememberDiscoveredCities(client, discovered);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // WorldFinder internals are version-specific; a failed bridge must not break its map.
        }
    }

    private static Object invoke(Object target, String methodName)
            throws ReflectiveOperationException {
        if (target == null) throw new IllegalArgumentException("Missing WorldFinder scan value");
        Method method = target.getClass().getMethod(methodName);
        return method.invoke(target);
    }
}
