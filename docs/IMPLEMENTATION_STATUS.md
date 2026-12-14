# NexGens Implementation Status

- Mod version: `0.0.2-BETA`
- Configured Minecraft target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Generator Features in This Update

- Overworld fluid-based Stone and Cobblestone generation with level-based weighted ore selection.
- Nether fluid-based Basalt generation with an independent level-based weighted ore table.
- Player-level selection includes every online game mode: Survival, Creative, and Spectator. Hardcore worlds are covered through Survival mode.
- Ten dedicated Auto Generator variants: Stone, Coal, Iron, Copper, Gold, Diamond, Emerald, Lapis, Amethyst, and Netherite.
- Auto Generator models use an obsidian base, a glass casing, and a visible core block matching the generator variant.
- Each regular Auto Generator has its own shaped recipe. The Netherite Auto Generator uses a counted special recipe.
- The counted Netherite recipe requires four Netherite Blocks in each F slot and two Diamond Auto Generators in the center. The recipe is disabled in the vanilla Crafter to prevent one-item-per-slot consumption exploits.
- The older Auto Cobble Nether Gens block remains registered for existing-world compatibility; newly crafted dedicated variants are shown in the NexGens creative tab.

## Removed Features

- Economy, Sell, Sellwand, and their plugin-inspired systems remain removed by project decision.

## Version Support

- The root Gradle profile is configured for Minecraft 1.21.1, Java 21, Fabric Loader 0.16.10 / Fabric API 0.115.0+1.21.1, and NeoForge 21.1.80.
- Minecraft 26.3 has been identified as a future separate port target requiring Java 25 and current loader toolchains. It is not implemented or verified in this source snapshot.
- Intermediate Minecraft releases also require separate version-specific builds and are not claimed as supported. See `VERSION_SUPPORT.md`.

## Verification Boundary

- Shared `common` sources can be compiled with Java 21 directly.
- Resource validation checks JSON, loader metadata, all ten generator models/items/recipes, the counted recipe and mixin declarations.
- Gradle/JUnit and both loader builds must be run in CI or on a machine with Gradle distribution/dependency access.
- Client/server runtime, rendering, crafting consumption, Crafter exclusion, fluid interactions, storage, hopper output, and world persistence still require in-game testing for this update.
