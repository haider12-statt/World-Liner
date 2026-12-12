# World Liner

A client-side live navigation addon for WorldFinder.

World Liner registers a waypoint provider through WorldFinder's public API. Selecting **World Liner — Draw Navigation Line** from the WorldFinder location menu sets the destination and starts a live guide.

## Target platform

- Minecraft Java Edition 1.21.11
- Fabric Loader
- Java 21
- WorldFinder 0.2.x (API generation 2)
- Client-side only; no server installation required

## First milestone (0.1.0)

- Adds a World Liner action to WorldFinder's location context menu.
- Tracks the selected structure coordinates.
- Emits a luminous particle guide toward the destination.
- Marks the destination with a small particle cluster.
- Clears navigation automatically when the player reaches the destination.
- Press H to cancel navigation manually.
- Selecting another destination replaces the current route.

The initial guide uses Minecraft's particle engine. A continuous buffered beam renderer and configurable visual settings are planned for a later milestone.

## Build

Use JDK 21 and Gradle:

    gradle build

The distributable JAR is created in build/libs/.

## Installation

Install Fabric Loader, Fabric API, and WorldFinder 0.2.x for Minecraft 1.21.11. Place the World Liner JAR in the mods folder.

## Compatibility

World Liner does not read WorldFinder internals, inject into its UI, or bundle its API. It uses the documented public waypoint integration contract.

## License

MIT. See LICENSE.
