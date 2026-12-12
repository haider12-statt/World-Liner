package dev.worldliner.client.navigation;

import fr.asashiin.worldfinder.api.world.WorldDimension;

public record NavigationTarget(String name, WorldDimension dimension, int x, int y, int z, int color) {}
