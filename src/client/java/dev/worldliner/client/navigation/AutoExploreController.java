package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** Auto Explore collects End City markers discovered by WorldFinder scans. */
public final class AutoExploreController {
    private static final Map<String, NavigationTarget> CITIES = new LinkedHashMap<>();
    private static final Map<String, Boolean> VISITED = new LinkedHashMap<>();
    private static boolean active;
    private static boolean loaded;
    private static String loadedWorld;

    private AutoExploreController() {}

    public static boolean isActive() { return active; }

    public static void rememberCity(MinecraftClient client, NavigationTarget city) {
        if (city == null) return;
        rememberDiscoveredCities(client, java.util.List.of(city));
    }

    /**
     * Merges a completed WorldFinder scan batch and persists it once, not once per marker.
     * Markers without a vertical sample use a conservative End-city search height.
     */
    public static void rememberDiscoveredCities(MinecraftClient client,
                                                 java.util.List<NavigationTarget> discovered) {
        if (client == null || client.player == null || client.world == null
                || discovered == null || discovered.isEmpty()) return;
        ensureLoaded(client);
        boolean changed = false;
        for (NavigationTarget candidate : discovered) {
            if (candidate == null || candidate.dimension() != WorldDimension.END
                    || candidate.name() == null
                    || !candidate.name().toLowerCase(java.util.Locale.ROOT).contains("city")) continue;
            NavigationTarget city = new NavigationTarget(candidate.name(), WorldDimension.END,
                    candidate.x(), candidate.y() == Integer.MIN_VALUE ? 80 : candidate.y(),
                    candidate.z(), candidate.color());
            String key = key(city);
            if (!CITIES.containsKey(key)) {
                CITIES.put(key, city);
                VISITED.put(key, false);
                changed = true;
            }
        }
        if (changed) {
            save();
            if (active && NavigationController.getTarget() == null) chooseNext(client, null);
        }
    }

    public static void start(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        ensureLoaded(client);
        active = true;
        chooseNext(client, null);
    }

    public static void stop(MinecraftClient client) {
        active = false;
        if (client.player != null) client.player.sendMessage(
                Text.literal("§bWorld Liner §7» §cAuto Explore stopped."), false);
    }

    public static void skip(MinecraftClient client) {
        if (!active) {
            if (client.player != null) client.player.sendMessage(
                    Text.literal("§bWorld Liner §7» §cAuto Explore is not running."), false);
            return;
        }
        NavigationTarget current = NavigationController.getTarget();
        if (current != null && !EndShipElytraLocator.isElytraTarget(current)) markVisited(current);
        chooseNext(client, current);
    }

    public static void onCityMissing(MinecraftClient client, NavigationTarget city) {
        if (!active || city == null) return;
        markVisited(city);
        chooseNext(client, city);
    }

    public static void onElytraReached(MinecraftClient client, NavigationTarget city) {
        if (!active || city == null) return;
        markVisited(city);
        chooseNext(client, city);
    }

    private static void chooseNext(MinecraftClient client, NavigationTarget previous) {
        if (client.player == null) return;
        NavigationTarget next = new ArrayList<>(CITIES.entrySet()).stream()
                .filter(entry -> !VISITED.getOrDefault(entry.getKey(), false))
                .map(Map.Entry::getValue)
                .filter(city -> previous == null || !key(city).equals(key(previous)))
                .min(Comparator.comparingDouble(city ->
                        client.player.squaredDistanceTo(city.x() + 0.5, city.y() + 0.5, city.z() + 0.5)))
                .orElse(null);

        if (next == null) {
            NavigationController.clearForAutoExplore();
            client.player.sendMessage(Text.literal(
                    "§bWorld Liner §7» §eNo unvisited End Cities yet. Auto Explore is waiting for WorldFinder to discover more."), false);
            return;
        }
        NavigationController.setTarget(next.name(), next.dimension(),
                next.x(), next.y(), next.z(), next.color());
        client.player.sendMessage(Text.literal(
                "§bWorld Liner §7» §aAuto Explore → §f" + next.name()
                        + " §8(" + next.x() + ", " + next.y() + ", " + next.z() + ")"), false);
    }

    private static void markVisited(NavigationTarget city) {
        String key = key(city);
        if (CITIES.containsKey(key)) {
            VISITED.put(key, true);
            save();
        }
    }

    private static String key(NavigationTarget city) {
        return city.x() + ":" + city.z();
    }

    private static void ensureLoaded(MinecraftClient client) {
        String world = worldKey(client);
        if (loaded && world.equals(loadedWorld)) return;
        CITIES.clear();
        VISITED.clear();
        loadedWorld = world;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
            if (!world.equals(properties.getProperty("world", ""))) return;
            int count = Integer.parseInt(properties.getProperty("count", "0"));
            for (int i = 0; i < count; i++) {
                String[] parts = properties.getProperty("city." + i, "").split("\\|", -1);
                if (parts.length != 6) continue;
                NavigationTarget city = new NavigationTarget(parts[0], WorldDimension.END,
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4]));
                String key = key(city);
                CITIES.put(key, city);
                VISITED.put(key, Boolean.parseBoolean(parts[5]));
            }
        } catch (Exception ignored) {
            CITIES.clear();
            VISITED.clear();
        }
    }

    private static void save() {
        if (!loaded || loadedWorld == null) return;
        Properties properties = new Properties();
        properties.setProperty("world", loadedWorld);
        properties.setProperty("count", Integer.toString(CITIES.size()));
        int index = 0;
        for (Map.Entry<String, NavigationTarget> entry : CITIES.entrySet()) {
            NavigationTarget city = entry.getValue();
            properties.setProperty("city." + index++, city.name() + "|" + city.x() + "|"
                    + city.y() + "|" + city.z() + "|" + city.color() + "|"
                    + VISITED.getOrDefault(entry.getKey(), false));
        }
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                properties.store(writer, "World Liner Auto Explore destinations");
            }
        } catch (IOException ignored) {
            // Navigation remains usable for this session even if persistence is unavailable.
        }
    }

    private static Path file() {
        String worldSuffix = loadedWorld == null ? "unbound" : Integer.toHexString(loadedWorld.hashCode());
        return FabricLoader.getInstance().getConfigDir().resolve("world-liner")
                .resolve("auto-explore-" + worldSuffix + ".properties");
    }

    private static String worldKey(MinecraftClient client) {
        if (client.getCurrentServerEntry() != null) {
            return "server:" + client.getCurrentServerEntry().address;
        }
        if (client.getServer() != null) {
            return "singleplayer-save:" + client.getServer().getSavePath(WorldSavePath.ROOT)
                    .toAbsolutePath().normalize();
        }
        return "singleplayer-world:" + (client.world == null
                ? "unknown" : client.world.getRegistryKey().getValue());
    }
}
