# Loli Tool

Fabric mod for Minecraft 26.4.1 that adds the **Universal Tool** (万能工具).

## Features

- **Mines every block** — instantly breaks any block, including normally unbreakable ones (bedrock, barriers, command blocks, ...). Fluids (water / lava) are left untouched.
- **Adjustable mining range** — breaks the targeted block plus every block in a cube around it (1×1 up to 17×17, default 3×3).
- **Drops at your feet** — everything mined (block loot, container contents, bonus drops from Fortune X) spawns at the player's feet instead of at the broken block.
- **Fortune X with toggleable Silk Touch** — by default drops follow the Fortune X loot table; press `G` to switch Silk Touch on/off.
- **One-hit mob kills** — attacking a mob kills it instantly through the normal damage → death pipeline (loot table, experience, death message, advancements, death animation). Damage-immune mobs still die through the normal death routine.
- **Creative tab + crafting recipe** — appears in the *Tools & Utilities* and *Combat* creative tabs, and can be crafted:

```
    Diamond Block
Gold Block  Nether Star  Gold Block
    Diamond Block
```

## Controls

| Action | Key |
| --- | --- |
| Adjust mining range | Hold `Shift` + mouse wheel (while holding the tool) |
| Toggle Silk Touch | `G` (rebindable in Controls → Loli Tool) |

A status line above the hotbar shows the current range and Silk Touch state while the tool is held.

## Build

Requires Java 25 (set `JAVA_HOME` to a JDK 25 installation).

```
./gradlew build
```

The build enables `-Xlint:all` and runs **NullAway** (Error Prone, JSpecify mode) during compilation,
so deprecation warnings and nullness errors (`@NullMarked` packages + `@Nullable`) fail the build.

The mod jar is written to `build/libs/loli-tool-1.0.0.jar`.

## License

CC0-1.0
