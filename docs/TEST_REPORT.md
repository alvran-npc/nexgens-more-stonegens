# NexGens Test Report — 0.0.2-BETA

## Target

- Mod: `0.0.2-BETA`
- Configured Minecraft build target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Checks Completed in This Packaging Pass

| Check | Result | Notes |
|---|---|---|
| Shared Java compilation | PASS | All `common/src/main/java` sources compiled with `javac --release 21`. |
| Generator type smoke harness | PASS | 10 variants, exact output pools for Stone/Netherite and Iron/Gold, and 10,000 weighted selections. |
| Resource validation | PASS | `scripts/validate-project.py` passed 994 static checks. |
| JSON resources | PASS | All 93 JSON resources parsed. |
| NeoForge TOML | PASS | `neoforge.mods.toml` parsed, including the mixin config declaration and loader/version ranges. |
| Recipe validation | PASS | Nine shaped recipes match their specified 3×3 patterns and outputs; the counted Netherite special recipe is registered separately. |
| Model validation | PASS | Both loaders have ten dedicated 3D generator models, blockstates, item models, matching cores, obsidian bases, and glass casings. |
| Item display validation | PASS | All dedicated generator item models have reduced GUI and hand scales. |
| Counted recipe source validation | PASS | Netherite recipe requires tinted glass, four Netherite Blocks in each F slot, two Diamond Auto Generators in the middle, and obsidian in the base row. |
| Recipe anti-exploit source validation | PASS | Crafting-table result handling consumes the extra counts; the vanilla Crafter result lookup excludes this counted recipe. |
| CI workflow and shell syntax | PASS | Workflow YAML parsed; `scripts/verify-artifacts.sh` passes shell syntax validation. |

## Not Verified Yet

| Check | Result | Notes |
|---|---|---|
| Gradle JUnit suite (`:common:test`) | BLOCKED | Gradle wrapper could not download Gradle 8.10.2 because DNS resolution for `services.gradle.org` failed (`curl: (6) Could not resolve host`). |
| Fabric Gradle build | NOT RUN | No fresh loader compile was completed in this packaging environment. |
| NeoForge Gradle build | NOT RUN | No fresh loader compile was completed in this packaging environment. |
| Fabric / NeoForge client and dedicated-server launch | NOT RUN | No Minecraft runtime launch was available. |
| All ten Auto Generator gameplay tests | NOT RUN | Output pools and assets passed static/smoke checks, but production ticks and storage were not tested in-game. |
| Netherite counted recipe crafting | NOT RUN | Extra ingredient consumption and Crafter exclusion are source-validated but need manual test in a running 1.21.1 game. |
| Translucent block casing and item display | NOT RUN | Models and render-layer registrations are present; visual client verification remains pending. |
| Stone/Cobblestone/Basalt fluid generation | NOT RUN | Fabric mixins and NeoForge fluid event code require runtime tests. |
| Save/reload, hopper output, full-storage pause and break rules | NOT RUN | These require a running game/server. |
| Minecraft 26.3 and intermediate version targets | NOT IMPLEMENTED | Separate Java 25 and version-specific loader ports remain outstanding. See `VERSION_SUPPORT.md`. |

## Build Environment Limitation

OpenJDK 21 is available. No system Gradle installation is available. Running `./gradlew --no-daemon :common:test` attempted to fetch Gradle 8.10.2 but stopped before Gradle startup because `services.gradle.org` could not be resolved. Therefore, this report does not claim passing JUnit, Fabric/NeoForge builds, or runtime tests.
