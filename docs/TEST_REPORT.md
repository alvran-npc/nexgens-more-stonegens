# NexGens Test Report

## Release Target

- Mod version: `0.0.1` (stable release; no beta version)
- Minecraft: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Completed Local Checks

- Common module main sources compiled with `javac --release 21`.
- 13 standalone smoke assertions passed for chance scaling, default ore tables, minimum-level eligibility, Ancient Debris restrictions, resource-item mapping, unknown modded ores, and generator toggles.
- 33 project validation assertions passed for release metadata, required README/CHANGELOG structure, JSON/TOML resources, all-game-mode player selection source paths, loader registrations, recipe resources, and removal of discontinued modules.
- Shell syntax validation passed for `scripts/verify-artifacts.sh`.
- All JSON resources parsed successfully.
- The source tree contains only generator implementation, configuration, tests, registry entries, and assets.

## Not Run in This Environment

- Gradle JUnit tests (`:common:test`).
- Fabric Gradle build and NeoForge Gradle build.
- Fabric or NeoForge development client/server launch.
- In-game verification of Survival, Creative, Spectator, or Hardcore behavior.
- World save/reload, hopper, storage-full, and break-rule runtime matrix.

## Build Environment Limitation

No system Gradle installation is available in this environment. The Gradle wrapper could not download its distribution because DNS resolution for `services.gradle.org` failed. The project maintainer previously confirmed that the preceding generator source revision built successfully on Fabric and NeoForge; a fresh build is still required for this cleaned `0.0.1` release source.
