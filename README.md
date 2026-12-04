# Stream Stat Overlay

A client-side Fabric HUD counter mod for Minecraft 26.3.

## Features
- Track blocks mined or blocks placed, with a separate block ID and label for each counter.
- Add, remove, and cycle between multiple counters.
- Open the settings with the configurable **O** keybind (also editable in Minecraft Controls).
- Drag the HUD in the Position tab.
- Nunito font, adjustable size and text color, weight choices, shadow offsets/color/depth, and transparent or solid background with opacity.
- Counts and visual settings are saved in `config/stream-stat-overlay.json`.

## Build
Requires Java 25 and Gradle 9.6+.

```sh
gradle build
```

The distributable mod is in `build/libs/stream-stat-overlay-1.0.0.jar`.
