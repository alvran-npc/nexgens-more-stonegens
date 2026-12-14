# NexGens

## Mod Description
NexGens is a generator mod for Skyblock, OneBlock, and similar Minecraft worlds. It improves natural Stone and Basalt generation and adds dedicated automated resource generators built around an obsidian base, a glass casing, and a visible resource core.

## Features
- Level-based Overworld Stone and Cobblestone generation with configurable weighted ore selection.
- Level-based Nether Basalt generation with a separate ore table, including Ancient Debris at its configured minimum level.
- Player-level selection includes online Survival, Creative, and Spectator players. Hardcore worlds are included through their Survival game mode.
- Ten dedicated Auto Generators: Stone, Coal, Iron, Copper, Gold, Diamond, Emerald, Lapis, Amethyst, and Netherite.
- Auto Generators use an obsidian base, glass casing, and a visible core matching the generator type.
- Auto Generator storage, configurable production interval, BLOCK or LOOT output, and automatic output to compatible containers below the block.
- Configurable chances, minimum levels, weighted drops, player search radius, deepslate variants, and generator access.

## Dependencies
- **Fabric:** Fabric Loader and Fabric API.
- **NeoForge:** NeoForge.
- **Java:** Java 21 for Minecraft 1.21.1 through 1.21.11 profiles.
- No additional mods are required.

## Recipes
All regular Auto Generators use the same pattern. Replace `O` with the block matching the generator type.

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

- `X` — Tinted Glass.
- `F` — 4 Netherite Blocks in each slot (8 total).
- `O` — 2 Diamond Auto Generators.
- `D` — Obsidian.

The Netherite recipe is a counted special recipe; it is not supported by the vanilla Crafter block.

## Supported Mods and Unsupported Mods
- Fabric and NeoForge are the intended mod loaders for this project.
- No third-party mod, pipe, or automation integration has been runtime-verified for this beta.
- No third-party compatibility or incompatibility is claimed.

## Version
- **NexGens:** `0.0.2-BETA`.
- **Release channel:** Beta.
- **Configured Minecraft profiles:** `1.21.1` through `1.21.11`, with one selectable profile per patch version.
- **Configured loaders:** Fabric and NeoForge, built as separate artifacts for every selected Minecraft profile.
- **Java:** 21 for all Minecraft `1.21.x` profiles in this release.
- **26.x:** Not included in this source pass. Minecraft 26.x uses a different non-obfuscated toolchain path and will be handled as a separate compatibility build while sharing common NexGens logic where practical.
- A configured profile and CI job do not by themselves prove compatibility. Each loader/version combination must compile successfully and pass client/server runtime tests before it is advertised as fully supported.
