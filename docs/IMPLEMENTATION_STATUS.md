# NexGens Implementation Status

- Mod version: `0.0.2-BETA`
- Configured Minecraft profiles: `1.21.1` through `1.21.11`
- Java compile target: `21`
- Loaders: Fabric and NeoForge, separate artifacts for each profile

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

## Version Compatibility Source

- `build-profiles/` contains one dependency profile for every Minecraft patch from 1.21.1 through 1.21.11.
- Fabric and NeoForge use separate build configurations and upload separate artifacts in the 22-job CI matrix.
- Version-sensitive code is isolated into source overlays: the 1.21.1 interaction/persistence path, the 1.21.2–1.21.5 interaction and Block Entity registration path, the 1.21.6+ ValueInput/ValueOutput persistence path, the 1.21.6+ translucent chunk-layer registration path, and the 1.21.11 Identifier path.
- The Netherite recipe Crafter mixin has its own `Level` adapter for 1.21.1 and `ServerLevel` adapters for 1.21.2+.
- Minecraft 26.x is not implemented in this update. Its non-obfuscated toolchain and Java 25 requirement call for a separate compatibility build, while common NexGens logic can still be shared.

## Verification Boundary

- `scripts/verify-source.sh` passed 1,742 static source/resource checks, compiled the `common` Java sources with Java 21, and validated the artifact verifier shell syntax.
- All 117 JSON resources parse, and the CI workflow parses as YAML with 11 Minecraft profiles across two loaders.
- The build profiles and source overlays are configured, but no Fabric or NeoForge loader build was completed in this packaging environment because Gradle 9.2.1 could not be downloaded.
- The 1.21.11 follow-up fixes isolate portable `CompoundTag` reads in each Block Entity adapter, type GUI containers against the shared Block Entity core, and exclude obsolete Netherite recipe files from the loader source set even when an old checkout retains them.
- CI must pass all 22 loader/version build jobs before these targets are marked build-verified.
- Client/server runtime, rendering, crafting consumption, Crafter exclusion, fluid interactions, storage, hopper output, and world persistence still require in-game testing.

## 1.21.11 Loader Compilation Follow-up

- Portable item metadata parsing is delegated from each shared Block Entity core to its selected compatibility adapter. The 1.21.11 adapter reads `CompoundTag` values through `Optional`-aware methods.
- Dashboard and storage view containers now accept `AutoGenBlockEntityCore`, matching the actual superclass instance passed by `openDashboard` and `openStorage`.
- Fabric and NeoForge Gradle source sets exclude only the exact obsolete `src/main/java/.../NetheriteAutoGeneratorRecipe.java` path. The selected recipe under `src/compat/<band>/java` remains in the compile source set.
- NeoForge `setOwner` remains implemented in the shared core.
- These are source fixes validated statically; the loader Gradle builds still require CI confirmation.

## Gradle 9 Test Runtime Fix

- Added JUnit Platform Launcher 1.11.4 as a `testRuntimeOnly` dependency in `common/build.gradle`.
- The launcher version is aligned with JUnit Jupiter 5.11.4 / JUnit Platform 1.11.4.
- `scripts/validate-project.py` checks that the launcher dependency remains configured.
- CI must rerun `gradle --no-daemon :common:test` to verify the test executor starts successfully.
