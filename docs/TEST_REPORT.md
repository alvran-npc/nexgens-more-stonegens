# NexGens Test Report — 0.0.2-BETA

## Target

- Mod: `0.0.2-BETA`
- Minecraft: `1.21.2` only on this `mc1.21.2` branch; `main` remains `1.21.1`
- Mod loader: NeoForge only (`21.2.1-beta` build target)
- Java: `21`

## Checks Run During This Packaging Pass

| Check | Result | Notes |
|---|---|---|
| Source and resource validation | PASS | `scripts/validate-project.py` completed 243 checks, including the corrected NeoForge 21.2 block-registration properties signature. |
| Shared Java compilation | PASS | `scripts/verify-source.sh` compiled `common/src/main/java` with `javac --release 21`. |
| JSON resources | PASS | All 47 JSON resources parsed successfully. |
| NeoForge TOML | PASS | `neoforge.mods.toml` parsed and Minecraft/NeoForge dependency ranges were checked. |
| Recipe and model validation | PASS | All ten dedicated generators, Auto Cobble Nether Gens, the counted Netherite recipe, string-based recipe ingredients, glass UV mappings, and rarity-based production data passed static checks. |
| CI configuration | PASS | Workflow is configured to build and upload only the NeoForge artifact. The GitHub Actions run itself has not been run from this packaging environment. |
| Shell script syntax | PASS | `scripts/verify-source.sh` completed its `sh -n` check for the artifact verification script. |

## Not Run in This Packaging Environment

| Check | Result | Notes |
|---|---|---|
| Gradle JUnit suite (`:common:test`) | NOT RUN | The configured Gradle distribution could not be downloaded because this environment could not resolve services.gradle.org. |
| NeoForge Gradle build (`:neoforge:build`) | PENDING RE-RUN | The previous CI build reached `:neoforge:compileJava` and reported that the third `registerBlock` argument must be a concrete `BlockBehaviour.Properties`, not a lambda. This source revision corrects that argument; the full Gradle build has not yet been rerun. |
| NeoForge JAR content verification | NOT RUN | Runs after a successful Gradle build creates the JAR. |
| Minecraft client and dedicated-server launch | NOT RUN | Requires a running Minecraft 1.21.2 NeoForge environment. |
| Generator gameplay, crafting, storage, and persistence | NOT RUN | Requires in-game testing. |

This report distinguishes static validation and common-source compilation from Gradle compilation and in-game verification. No successful NeoForge Gradle build or runtime test is claimed unless its command completes successfully.
