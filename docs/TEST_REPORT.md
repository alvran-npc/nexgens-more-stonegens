# NexGens Test Report — 0.0.2-BETA

## Target

- Mod: `0.0.2-BETA`
- Configured Minecraft profiles: `1.21.1` through `1.21.11`
- Java compile target: `21`
- Loaders: Fabric and NeoForge, built as separate artifacts
- CI build matrix: 22 loader/version combinations

## Checks completed in this packaging pass

| Check | Result | Notes |
|---|---|---|
| Static project validation | PASS | `scripts/validate-project.py` passed 1,742 checks. |
| Shared Java compilation | PASS | All `common/src/main/java` sources compiled with `javac --release 21`. |
| JSON resources | PASS | All 117 JSON resources parsed. |
| NeoForge TOML | PASS | Metadata parsed, including the mixin config declaration and selected loader/version ranges. |
| Fabric metadata | PASS | Fabric dependencies and metadata placeholders are profile-driven. |
| Recipe validation | PASS | Nine shaped generator recipes match their requested patterns and outputs; the counted Netherite special recipe is registered separately. |
| Model validation | PASS | Both loaders have ten dedicated 3D generator models, blockstates, item models, matching cores, obsidian bases, and glass casings. |
| Item display validation | PASS | Dedicated generator item models use reduced GUI and hand scales. |
| Counted recipe source validation | PASS | Netherite recipe checks tinted glass, four Netherite Blocks in each F slot, two Diamond Auto Generators in the middle, and obsidian in the base row. |
| Recipe anti-exploit source validation | PASS | Crafting-table result handling consumes the extra counts; the vanilla Crafter result lookup excludes this counted recipe. |
| Version overlay validation | PASS | Every 1.21.1–1.21.11 profile selects one matching Block, Block Entity, identifier, client setup, and Crafter mixin adapter without duplicate class paths. Portable item-data parsing is implemented in each Block Entity adapter; 1.21.11 uses Optional-aware CompoundTag reads. |
| 1.21.11 shared core validation | PASS | Dashboard/storage containers accept the shared Block Entity superclass; NeoForge retains `setOwner`; obsolete main-source recipe files are excluded by exact-path Gradle source filters. |
| CI workflow syntax | PASS | `.github/workflows/build.yml` parsed as YAML; the workflow declares 11 version profiles and a Fabric/NeoForge loader matrix (22 jobs). |
| Artifact verifier | PASS | `scripts/verify-artifacts.sh` passes shell syntax validation and accepts explicit loader/profile arguments. |
| Gradle bootstrap script syntax | PASS | `gradlew` reads the selected distribution from `gradle-wrapper.properties` and targets Gradle 9.2.1. |

## Compatibility changes represented by source overlays

- Minecraft 1.21.1 keeps the original item interaction return type, Block Entity builder registration, and legacy Block Entity persistence.
- Minecraft 1.21.2–1.21.5 use the unified interaction result API, direct NeoForge Block Entity type construction, and the `ServerLevel` signature for the vanilla Crafter recipe lookup.
- Minecraft 1.21.6–1.21.10 use `ValueInput`/`ValueOutput` for Block Entity persistence and updated item serialization helpers. Fabric and NeoForge client adapters also register translucent chunk layers for the glass generator casings.
- Minecraft 1.21.11 uses its dedicated adapters for `Identifier`, permissions, `ValueInput`/`ValueOutput`, block lifecycle, recipe serializer, NeoForge event subscriber, and `Optional`-returning `CompoundTag` reads.

## Not verified yet

| Check | Result | Notes |
|---|---|---|
| Gradle JUnit suite (`:common:test`) | FIX APPLIED; RERUN REQUIRED | CI reported that Gradle 9.2.1 could not load JUnit Platform Launcher. `common/build.gradle` now declares `junit-platform-launcher:1.11.4` on `testRuntimeOnly`, aligned with JUnit Jupiter 5.11.4. This environment still cannot run the Gradle task, so the CI rerun must confirm the fix. |
| Fabric Gradle build | NOT RUN | The latest user CI log found duplicate stale recipe source plus old CompoundTag reads and GUI-container type mismatches. Source fixes are applied, but no fresh Fabric compile or JAR was completed in this environment. |
| NeoForge Gradle build | NOT RUN | The latest user CI output ended before complete compiler diagnostics. Shared core fixes, NeoForge owner assignment, recipe source exclusion, and 1.21.11 client adapter are included; CI rerun is still required. |
| All 22 loader/version build jobs | PENDING | GitHub Actions must compile and package each configured target before it can be called build-verified. |
| Fabric / NeoForge client and dedicated-server launch | NOT RUN | No Minecraft runtime launch was available. |
| Generator gameplay, storage, hoppers, and persistence | NOT RUN | Output lists and assets passed static validation; production ticks and world save/reload require runtime tests. |
| Netherite counted recipe crafting | NOT RUN | Additional ingredient consumption and Crafter exclusion are source-validated but require in-game testing. |
| Translucent casing and item display | NOT RUN | Model assets and version-specific client setup are present; visual verification remains pending. |
| Stone/Cobblestone/Basalt fluid generation | NOT RUN | Loader hooks require runtime tests for every target version. |
| Minecraft 26.x | NOT INCLUDED | The 26.x toolchain/source port is outside this 1.21.x update. |

## Build environment limitation

OpenJDK 21 is available, but no system Gradle installation or cached Gradle distribution is available. The Gradle wrapper JAR is not bundled; the project's lightweight `gradlew` bootstrap reads `gradle/wrapper/gradle-wrapper.properties` and downloads Gradle 9.2.1. The required distribution host is not reachable from this environment. Therefore, this report does not claim passing JUnit tests, Fabric/NeoForge JAR builds, or runtime tests.
