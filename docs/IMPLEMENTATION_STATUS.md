# NexGens Implementation Status

- Mod version: `0.0.2-BETA`
- Minecraft target: `1.21.1` only
- Java: `21`
- Mod loader: NeoForge only (`21.1.80` build target)

## Generator Features in This Update

- Overworld fluid-based Stone and Cobblestone generation with level-based weighted ore selection.
- Nether fluid-based Basalt generation with an independent level-based weighted ore table.
- Player-level selection includes every online game mode: Survival, Creative, and Spectator. Hardcore worlds are covered through Survival mode.
- Ten dedicated resource Auto Generator variants: Stone, Coal, Iron, Copper, Gold, Diamond, Emerald, Lapis, Amethyst, and Netherite.
- Netherite Auto Generator randomly produces Ancient Debris or Netherite Scrap; it does not use the Stone generator output pool.
- Auto Generator models use an obsidian base, a visible full-texture glass casing, and a core block matching the generator variant. Netherite uses the tinted-glass texture.
- Dedicated resource generators use rarity-scaled production intervals: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, and Netherite 60s. The legacy Auto Cobble Nether Gens continues using the server-wide interval setting.
- Each regular Auto Generator has its own shaped recipe. The Netherite Auto Generator uses a counted special recipe.
- The counted Netherite recipe requires four Netherite Blocks in each F slot and two Diamond Auto Generators in the center. The recipe is disabled in the vanilla Crafter to prevent one-item-per-slot consumption exploits.
- The original Auto Cobble Nether Gens remains a separate registered, craftable, and creative-tab option. Players can choose it instead of a resource-specific Auto Generator; its dashboard retains the Cobble/Nether mode switch.

## Removed Features

- Economy, Sell, Sellwand, and their plugin-inspired systems remain removed by project decision.

## Platform Scope

- This branch targets Minecraft 1.21.1 with NeoForge 21.1.x.
- A separate `mc1.21.2` branch targets Minecraft 1.21.2 with NeoForge 21.2.x and carries the same user-facing features.
- Fabric is not included.

## Verification Boundary

- Shared `common` sources are statically compiled with Java 21 by `scripts/verify-source.sh`.
- Resource validation checks JSON, NeoForge metadata, all ten resource-generator models/items/recipes, the retained Auto Cobble Nether Gens block/item/recipe, the counted Netherite recipe, full glass UV mapping, and mixin declarations.
- Run Gradle/JUnit and the NeoForge build in CI or on a machine with Gradle distribution/dependency access.
- Client/server runtime, rendering, crafting consumption, Crafter exclusion, fluid interactions, storage, hopper output, and world persistence still require in-game testing for this update.
