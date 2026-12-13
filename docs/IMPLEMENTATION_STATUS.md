# NexGens Update Implementation Status

This report separates implemented source from build and gameplay verification.

## Target
- Mod version: `0.0.1-BETA`
- Minecraft target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Part A status

The project maintainer confirmed that the prior Part A source revision built without errors on Fabric and NeoForge and that Part A was playable. The following finishing notes have now been applied to the source:

| Request | Source status | Verification |
|---|---|---|
| Natural GUI text, without blanket bold/italic | Implemented in both loader GUIs; menu labels explicitly disable both styles | Static checks passed; client appearance check pending |
| Fix invisible placed Auto Generator block | Both `AutoGenBlock` implementations explicitly return `RenderShape.MODEL` | Source/static check passed; client render check pending |
| Reduce item display size | GUI scale 0.52 and first/third-person scale 0.34, with smaller ground/fixed transforms | JSON/static check passed; client render check pending |
| Add item name and lore | Item default components set a readable name and three descriptive lore lines | Source/static check passed; tooltip check pending |
| Keep 3D layered block appearance | Existing multi-cuboid model and original side/top/front/trim textures retained | JSON/PNG checks passed |
| Resource item output | BLOCK mode uses the common raw-resource resolver | Common smoke checks passed |
| Stone/cobblestone and basalt hooks | Previous hook implementation retained | The maintainer reported the previous Part A revision working; new source has not been re-run in game |

Part A remains accepted as complete for the previous user-confirmed build. The presentation refinements in this source snapshot still require a fresh loader build and client check.

## Part B — Economy Core

| Feature | Source status | Verification |
|---|---|---|
| Shared economy settings and `economy.properties` | Implemented | Common compilation and static config checks passed |
| Configurable currency symbol, separators, decimal places and starting balance | Implemented | 23 standalone economy smoke assertions passed |
| Integer minor-unit money representation | Implemented; avoids floating-point arithmetic | Parsing/formatting smoke checks passed |
| World-persisted online and offline player balances | Fabric and NeoForge `SavedData` adapters implemented | Static source checks passed; world save/reload test pending |
| Immediate world data flush after economy mutations | Implemented via dirty marking and data-storage save | Static source check passed; live persistence test pending |
| `/balance` and `/pay <player> <amount>` | Implemented for both loaders | Command registration/runtime test pending |
| `/nexgens eco give|take|set <player> <amount>` | Implemented for both loaders; admin target resolves online and cached offline profiles | Command registration/runtime test pending |
| Public API for reading and modifying balances | Implemented in the common module | Common compilation passed; cross-mod integration test pending |
| `/nexgens reload` reloads economy config | Connected to both loader reload flows | Static source check passed; runtime test pending |

## Remaining Part B work

Sell System, Sellwand, Autosell, Tiered Generators, Generator Shop, Corruption, Timed Events, Generator Management, Player Settings GUI, and remaining Admin Tools have not been implemented in this snapshot.

## Build and test gate

The current environment does not have a preinstalled Gradle executable and cannot resolve `services.gradle.org` to download the wrapper distribution. Do not treat common compilation or static checks as proof that the two loader projects compile. Run:

```bash
gradle --no-daemon :common:test :fabric:build :neoforge:build
```

Then launch both client/server environments and complete the workflow test matrix before claiming the current source snapshot fully verified.
