# Loli Tool

Fabric mod for Minecraft 26.4.1 that adds the **Universal Tool** (万能工具).

## Features

- **Tiered progression** — the tool starts as a broken tool and is upgraded at a crafting table through four tiers; every tier unlocks more abilities (see *Tiers & crafting* below). Configuration is kept across upgrades.
- **Mines every block** — instantly breaks any block, including normally unbreakable ones (bedrock, barriers, command blocks, ...). Fluids (water / lava) are left untouched. From the Awakened tier, the mining area grows.
- **Adjustable mining area** (Awakened+) — breaks the targeted block plus a (2r+1)³ area (1×1 up to 9×9 at Awakened, up to 17×17 at Conqueror) that starts at the targeted block and extends into the block, away from the face you hit, so blocks behind the targeted block are never touched. The configuration screen (opened with `G`) offers three shapes: **Cube** (full cube), **Sphere** (sphere inscribed in the cube) and **Plane** (single layer perpendicular to the hit face). A wireframe outline traces the outer edges of the overall shape formed by every block that one dig will actually break, using the same block list as the mining logic (shape and same-block-only filtering included).
- **Same-block-only mode** (Awakened+) — optionally only mines blocks of the same type as the targeted block inside the area (e.g. target diamond ore to mine only diamond ore).
- **Auto Smelt** (Awakened+) — block drops that have a furnace recipe are converted to their smelted result (disabled while Silk Touch is on). **Mob Auto Smelt** (Conqueror+) is a separate toggle that does the same for mob drops (e.g. raw meat becomes cooked meat).
- **Drops go straight into the inventory** — all drops from one mining action are collected, optionally smelted, merged into full stacks and added to the player's inventory; whatever does not fit spawns at the mined block's position.
- **Fortune X + Looting X, toggleable Silk Touch** — Fortune X / Looting X are granted from the Conqueror tier; Silk Touch can be switched in the configuration screen from the Awakened tier.
- **One-hit mob kills + range kill** (Conqueror+) — attacking a mob kills it instantly through the normal damage → death pipeline (loot table, experience, death message, advancements, death animation). Damage-immune mobs still die through the normal death routine. With **Range Kill** enabled, left-clicking air or attacking an entity also kills every living entity in a cone in front of the player's view; the cone length and width (end radius) are configurable.
- **Night Vision** (Ascended) — a toggle with a brightness slider (gamma 0.5–15.0, default 15.0) that brightens the lightmap while the tool is carried, without touching the vanilla gamma option.
- **Blessing while carried** (Ascended) — carrying the tool anywhere in the inventory (hotbar, main inventory or offhand) makes the player immune to all damage and death (attacks, fall, void, `/kill`, ...), keeps hunger and saturation full, and grants creative-style flight (double-tap jump). Losing the tool revokes the granted flight.
- **Configuration screen** — press `G` while holding the tool to toggle Silk Touch, adjust mining range and shape, Auto Smelt, Mob Auto Smelt, same-block-only, Range Kill (with length/width sliders) and Night Vision (with gamma slider). Controls not yet unlocked by the tool's tier are disabled. All settings are stored on the item stack.
- **No player enchanting** — the tool cannot be enchanted at an enchanting table or anvil; the only enchantments it can ever carry are the ones granted by its tier (Fortune X / Looting X from Conqueror, Silk Touch when enabled from Awakened). Any other enchantments added by commands or other mods are stripped.
- **Creative tab** — all four tiers appear in the *Tools & Utilities* and *Combat* creative tabs.

## Tiers & crafting

**T0 — Broken Universal Tool** (crafting table, shaped)

```
      Diamond Block
Gold Block  Nether Star  Gold Block
      Diamond Block
```

Single-block instant mining of any block, infinite durability; no enchantments, no passive effects, no configuration.

**T1 — Awakened** (place the T0 tool in the centre; shaped)

```
Nether Star  Diamond Block  Nether Star
Diamond Block  T0 Tool  Diamond Block
Nether Star  Diamond Block  Nether Star
```

Unlocks: range mining 3×3–9×9, shapes, same-block-only, Auto Smelt, Silk Touch toggle.

**T2 — Conqueror** (place the T1 tool in the centre; shaped)

```
Nether Star  Wither Skeleton Skull  Nether Star
Netherite Block  T1 Tool  Netherite Block
Nether Star  Wither Skeleton Skull  Nether Star
```

Unlocks: Fortune X / Looting X, one-hit kills, Range Kill, Mob Auto Smelt, range up to 17×17.

**T3 — Ascended** (place the T2 tool in the centre; shaped)

```
Nether Star  Dragon Egg  Nether Star
Netherite Block  T2 Tool  Netherite Block
Nether Star  Elytra  Nether Star
```

Unlocks: Blessing (damage immunity, no hunger drain, flight) and Night Vision.

## Controls

| Action | Key |
| --- | --- |
| Open configuration screen | `G` (rebindable in Controls → Loli Tool) |
| Adjust mining range | Hold `Shift` + mouse wheel (while holding the tool, Awakened+) |
| Range kill | Left-click air or attack an entity (while Range Kill is enabled, Conqueror+) |

Two status lines above the hotbar show the tier and full configuration (range, shape, Silk Touch, Auto Smelt, Mob Auto Smelt, same-block-only, Range Kill, Night Vision) while the tool is held.

## Build

Requires Java 25 (set `JAVA_HOME` to a JDK 25 installation).

```
./gradlew build
```

The build enables `-Xlint:all` with `-Xmaxwarns 1000` so all javac lint warnings are reported.
Nullability annotations (`@NullMarked` packages + `@Nullable`) follow the IDE's JSpecify analysis.

The mod jar is written to `build/libs/loli-tool-1.0.0.jar`.

## License

CC0-1.0
