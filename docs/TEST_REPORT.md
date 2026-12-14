# NexGens Test Report — 0.0.2-BETA

## Target

- Mod: `0.0.2-BETA`
- Minecraft: `1.21.1` only on the main branch; a separate `mc1.21.2` branch is packaged
- Mod loader: NeoForge only (`21.1.80` build target)
- Java: `21`

## Checks Run During This Packaging Pass

| Check | Result | Notes |
|---|---|---|
| Source and resource validation | PASS | `scripts/validate-project.py` completed 235 checks for the single-target NeoForge project, including Netherite outputs, the retained Auto Cobble Nether Gens choice, glass casing texture mapping, and the rarity-based production interval ladder. |
| Shared Java compilation | PASS | `scripts/verify-source.sh` compiled all `common/src/main/java` sources with `javac --release 21`. |
| JSON resources | PASS | All 47 JSON resources parsed successfully. |
| NeoForge TOML | PASS | `neoforge.mods.toml` parsed and Minecraft/NeoForge dependency ranges were checked. |
| Recipe and model validation | PASS | Ten dedicated resource-generator sets, the original Auto Cobble Nether Gens recipe, ten standard shaped recipes, the counted Netherite recipe, all glass casing UV mappings, and the per-generator production time metadata were checked. |
| CI configuration | PASS | Workflow YAML parsed and builds/uploads only the NeoForge artifact. |
| Shell script syntax | PASS | `scripts/verify-artifacts.sh` passed `sh -n`. |

## Not Run in This Packaging Environment

| Check | Result | Notes |
|---|---|---|
| Gradle JUnit suite (`:common:test`) | NOT RUN | The configured Gradle distribution could not be downloaded because this environment could not resolve services.gradle.org. |
| NeoForge Gradle build (`:neoforge:build`) | NOT RUN | Not run because the Gradle distribution download was blocked by DNS resolution failure for services.gradle.org. |
| NeoForge JAR content verification | NOT RUN | Runs after a successful Gradle build creates the JAR. |
| Minecraft client and dedicated-server launch | NOT RUN | Requires a running Minecraft 1.21.1 NeoForge environment. |
| Generator gameplay, crafting, storage, and persistence | NOT RUN | Requires in-game testing. |

This report distinguishes static validation and common-source compilation from Gradle compilation and in-game verification. No successful NeoForge Gradle build or runtime test is claimed unless its command completes successfully.
