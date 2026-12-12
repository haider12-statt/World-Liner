# World Liner

A client-side live navigation addon for WorldFinder.

World Liner registers a waypoint provider through WorldFinder's public API. Selecting **World Liner — Draw Navigation Line** from the WorldFinder location menu sets the destination and starts a live guide.

## Target platform

- Minecraft Java Edition 1.21.11
- Fabric Loader
- Java 21
- WorldFinder 0.2.x (API generation 2)
- Client-side only; no server installation required

## Current development milestone (0.1.0)

- Adds a World Liner action to WorldFinder's location context menu.
- Tracks the selected structure coordinates.
- Draws a continuous, pulsing navigation beam using Minecraft 1.21.11's native gizmo pipeline.
- Uses a wide translucent halo and a narrow bright core for visibility.
- Marks the destination with a bright point marker and a floating structure-name label.
- Shows a touch-friendly action-bar compass arrow, remaining distance, vertical difference, and live CLOSING / RECEDING / STEADY movement feedback, refreshed four times per second.
- Clears navigation automatically when the player reaches the destination.
- Press H or run `/worldliner cancel` to cancel navigation manually (the chat command is touch-friendly for mobile launchers).
- Selecting another destination replaces the current route.

The beam is refreshed from the player's live position each client tick, uses a 100 ms gizmo lifespan to avoid stale trails, and is hidden when the player changes dimensions. The action-bar guide updates every five ticks. Visual settings and additional route indicators remain in development.

## Build

Builds are intentionally manual while the rendering implementation is under active development. The WorldFinder 0.2.0 API is built from its official source at a pinned commit because the documented Maven URL currently returns 404.

Use JDK 21 and Gradle. From the World Liner repository root:

    git clone https://github.com/Azashiin/WorldFinder.git worldfinder-source
    gradle -p worldfinder-source :api:jar --no-daemon
    gradle build --no-daemon -Pworldfinder_api_jar=worldfinder-source/api/build/libs/worldfinder-api-0.2.0.jar

The distributable JAR is created in build/libs/. The GitHub Actions workflow performs these steps automatically and uploads the JAR as a workflow artifact.

## Installation

Install Fabric Loader, Fabric API, and WorldFinder 0.2.x for Minecraft 1.21.11. Place the World Liner JAR in the mods folder.

## Compatibility

World Liner does not read WorldFinder internals, inject into its UI, or bundle its API. It uses the documented public waypoint integration contract.

## License

MIT. See LICENSE.
