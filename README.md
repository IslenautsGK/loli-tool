# Loli Tool

Fabric mod for Minecraft 26.4.1 that adds the **Universal Tool** (万能工具).

## Features

- **Mines every block** — instantly breaks any block, including normally unbreakable ones (bedrock, barriers, command blocks, ...). Fluids (water / lava) are left untouched.
- **Adjustable mining range** — breaks the targeted block plus a (2r+1)³ cube that starts at the targeted block and extends into the block, away from the face you hit (1×1 up to 17×17, default 3×3), so blocks behind the targeted block are never touched. While looking at a block with the tool, a wireframe box outlines the exact area that one dig will break.
- **Pre-merged drops at the mined block** — all drops from one mining action are collected, merged into full stacks and spawned at the position of the block you mined (e.g. 125 cobblestone become two stacks instead of 125 item entities), keeping large-area mining smooth.
- **Fortune X + Looting X, toggleable Silk Touch** — block drops use Fortune X, mob drops use Looting X; press `G` to switch Silk Touch on/off.
- **One-hit mob kills** — attacking a mob kills it instantly through the normal damage → death pipeline (loot table, experience, death message, advancements, death animation). Damage-immune mobs still die through the normal death routine.
- **Blessing while carried** — carrying the tool anywhere in the inventory (hotbar, main inventory or offhand) makes the player immune to all damage and death (attacks, fall, void, `/kill`, ...), keeps hunger and saturation full, and grants creative-style flight (double-tap jump). Losing the tool revokes the granted flight.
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
