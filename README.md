# NexGens

## Mod Explanation
NexGens is a generator mod for Skyblock, OneBlock, and similar Minecraft worlds. It improves natural Stone and Basalt generation and adds dedicated automated resource generators built around an obsidian base, a glass casing, and a visible resource core.

## Features
- Level-based Overworld Stone and Cobblestone generation with configurable weighted ore selection.
- Level-based Nether Basalt generation with a separate ore table, including Ancient Debris at its configured minimum level.
- Player-level selection includes online Survival, Creative, and Spectator players. Hardcore worlds are included through their Survival game mode.
- Ten dedicated resource Auto Generators: Stone, Coal, Iron, Copper, Gold, Diamond, Emerald, Lapis, Amethyst, and Netherite.
- The original Auto Cobble Nether Gens remains available as a separate craftable generator, with selectable Cobble and Nether modes.
- Auto Generators use an obsidian base, glass casing, and a visible core matching the generator type.
- Auto Generator storage, BLOCK or LOOT output, and automatic output to compatible containers below the block.
- Resource-specific production intervals scale with ore rarity: Stone starts at 1 second, while Netherite takes 60 seconds per output. The legacy Auto Cobble Nether Gens keeps the configurable server interval.
- Configurable chances, minimum levels, weighted drops, player search radius, deepslate variants, and generator access.

## Dependencies
- **Minecraft:** 1.21.2 only on the `mc1.21.2` branch.
- **Mod loader:** NeoForge only (build configured with NeoForge 21.2.1-beta).
- **Java:** Java 21.
- No additional mods are required.

## Recipes
Auto Cobble Nether Gens retains its original recipe and remains separate from the resource-specific generators.

```text
Q Q Q
N U E
O O O
```

- `Q` — Smooth Stone.
- `N` — Lava Bucket.
- `U` — Blue Ice.
- `E` — Water Bucket.
- `O` — Obsidian.

All regular resource Auto Generators use the same pattern. Replace `O` with the block matching the generator type.

```text
X X X
X O X
D D D
```

- `X` — Any full glass block, including stained glass and tinted glass.
- `O` — Stone, Coal Block, Iron Block, Copper Block, Gold Block, Diamond Block, Emerald Block, Lapis Block, or Amethyst Block, depending on the generator.
- `D` — Obsidian.

Netherite Auto Generator:

```text
X X X
F O F
D D D
```

- `X` — Tinted Glass. The Netherite Generator casing also uses the tinted-glass texture.
- `F` — 4 Netherite Blocks in each slot (8 total).
- `O` — 2 Diamond Auto Generators.
- `D` — Obsidian.

The Netherite recipe is a counted special recipe; it is not supported by the vanilla Crafter block.

## Supported Mods and Unsupported Mods
- **Supported:** NeoForge for Minecraft 1.21.2 on this branch. The separate 1.21.1 main branch carries the same mod features.
- **Unsupported:** Fabric and Minecraft versions other than the exact target stated by each branch.
- No third-party mod, pipe, or automation integration has been runtime-verified for this beta.

## Version
- **NexGens:** `0.0.2-BETA`.
- **Release channel:** Beta.
- **Minecraft:** `1.21.2` only on this branch.
- **Mod loader:** NeoForge only (`21.2.1-beta` build target).
- **Java:** 21.
