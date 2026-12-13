# NexGens Part A Implementation Status

This is an engineering status document, not a player-facing feature list. **Implemented in source** does not mean compiled, launched, or verified in Minecraft.

## Target

- Mod version: `0.0.1-BETA`
- First target: Minecraft `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Part A feature status

| Requirement | Source implementation | Verification status |
|---|---|---|
| Shared level-based chance formula and weighted tables | Implemented in `common` | Java 21 smoke assertions passed |
| Overworld minimum-level filtering | Implemented in `common` | Smoke assertions passed |
| Hard Ancient Debris exclusion in Overworld | Implemented in `common` and config parsing | Smoke assertions passed |
| Default Overworld and Nether ore tables | Implemented | Smoke assertions passed |
| Configurable radius, chance, tables and deepslate setting | Implemented | Parser smoke checks passed |
| Unknown ore ID validation and warnings | Implemented in loader adapters; validation is deferred until server startup so modded blocks have registered | Static source review only |
| Fabric lava/water mixin hooks | Implemented for `LiquidBlock.shouldSpreadLiquid` and `LavaFluid.spreadTo` | Not compiled or runtime-tested |
| NeoForge fluid-place hook | Implemented with `BlockEvent.FluidPlaceBlockEvent` | API documentation reviewed; not compiled or runtime-tested |
| Obsidian preservation | Hook transforms only cobblestone, stone and basalt proposals | Not runtime-tested |
| Custom block, item, block entity and creative tab | Implemented on both loaders | Not compiled or runtime-tested |
| Cobble/Nether mode and owner persistence | Implemented in block entity NBT and portable item data | Not runtime-tested |
| Owner XP and offline fallback | Implemented with configurable nearest-player / level-zero fallback | Not runtime-tested |
| 20-tick configurable ticker and BLOCK/LOOT output | Implemented | Not runtime-tested |
| Fortune in LOOT mode | Implemented using the enchantment registry | Not runtime-tested |
| 27-slot storage and take-only menus | Implemented | Not runtime-tested; menu exploit matrix pending |
| Hopper/container output | Fabric Transfer API lookup plus vanilla Container fallback; NeoForge IItemHandler capability plus Container fallback | Not runtime-tested against hoppers or pipes |
| Simulate/commit insertion and pending output queue | Implemented for transfer/capability/container paths | Not runtime-tested under automation stress or crashes |
| Storage Full pause | Implemented by retaining pending drops and pausing generation | Not runtime-tested |
| Owner/operator GUI access | Implemented | Not runtime-tested |
| Diamond Pickaxe break restriction | Implemented on server break hooks; Creative/operator bypass | Not runtime-tested |
| Preserve mode/owner on block item and spill storage on removal | Implemented | Not runtime-tested |
| Explosion and piston resistance | Implemented in block properties | Not runtime-tested |
| Exact recipe, models, texture and English locale | Included in both loader resources | JSON/PNG structure and resource equality checks passed; in-game rendering/crafting not tested |
| `/nexgens reload` | Implemented on both loaders; initial config load runs at server-started lifecycle after registries are available | Not runtime-tested |
| Client/server and singleplayer | Loader entrypoints and client/server metadata present | Not launched |

## Build and runtime gate

Part A is **not yet complete as a verified release**. A successful Gradle compile is still required for both loaders, followed by client, dedicated-server, and singleplayer tests. The detailed test matrix is in `DEVELOPMENT_WORKFLOW.md`.

## Part B

Part B economy, sell system, sellwand, autosell, tiered generators, shop, corruption, events, generator management, player settings and admin tools are not started.
