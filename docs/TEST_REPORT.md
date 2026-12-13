# NexGens Test Report

## Environment

- Java runtime: OpenJDK 21.0.12.1
- Target source set: Minecraft 1.21.1, Fabric and NeoForge
- Gradle distribution: unavailable in this execution environment

## Checks that passed

| Check | Result | Notes |
|---|---|---|
| Shared module Java compilation | PASS | All `common/src/main/java` files compiled with `javac --release 21` after the latest lifecycle changes. |
| Shared core smoke checks | PASS | 23 assertions covering chance scaling/caps, weighted eligibility, minimum levels, Ancient Debris exclusion, default ore tables, config creation, invalid config fallback and auto-generator defaults. This was a standalone Java smoke harness, not the Gradle/JUnit suite. |
| Resource JSON parsing | PASS | All 12 loader JSON files parsed successfully. |
| NeoForge TOML parsing | PASS | `neoforge.mods.toml` parsed successfully. |
| Recipe structure | PASS | Both loader recipes match the exact requested pattern, ingredients and output. |
| Cross-loader resource consistency | PASS | Blockstate, models, English locale, texture and recipe copies match between Fabric and NeoForge. |
| Texture file structure | PASS | The custom texture has a valid PNG signature. |
| Version metadata | PASS | `gradle.properties`, Fabric metadata and NeoForge metadata consistently target NexGens `0.0.1-BETA` and Minecraft `1.21.1`. |
| Additional static integration checks | PASS | 35 dependency-free checks cover versions, loader lifecycle registration, break hooks, transfer/capability presence, recipes, duplicated assets and config examples. |
| GitHub Actions YAML parsing | PASS | Workflow parsed using PyYAML 6.0.3. |

## Checks that could not be run

| Check | Result | Notes |
|---|---|---|
| Gradle/JUnit tests | BLOCKED | Retried `./gradlew --no-daemon :common:test :fabric:compileJava :neoforge:compileJava`; the wrapper could not download `gradle-8.10.2` because DNS resolution for `services.gradle.org` failed (`curl: (6) Could not resolve host`). |
| Fabric compilation | NOT RUN | Dependency-resolved `:fabric:compileJava` did not execute locally. |
| NeoForge compilation | NOT RUN | Dependency-resolved `:neoforge:compileJava` did not execute locally. |
| Fabric client/server launch | NOT RUN | No Minecraft runtime available. |
| NeoForge client/server launch | NOT RUN | No Minecraft runtime available. |
| Singleplayer | NOT RUN | No Minecraft runtime available. |
| Fluid hooks and ore replacement | NOT RUN | Mixins/events are present in source but not runtime-proven. |
| Auto generator GUI/storage/automation | NOT RUN | Source is present, but interaction and item-transfer behavior has not been exercised in-game. |
| Diamond-pickaxe and access enforcement | NOT RUN | Server hook source is present; gameplay verification pending. |
| Save/reload, full storage and duplication tests | NOT RUN | No game runtime test was possible. |

## Registry timing review

Configured ore IDs are now validated on `ServerLifecycleEvents.SERVER_STARTED` (Fabric) and `ServerStartedEvent` (NeoForge), after mod block registries are ready. This is important for modded ore IDs. The lifecycle callbacks have source-level verification only; they are not compiled or runtime-tested in this environment.

## Previous CI failure

The supplied GitHub Actions excerpt reported failure at `:fabric:compileJava` but omitted the Java compiler `error:` lines. That excerpt is insufficient to establish the cause. The earlier pattern-matching predicate patch is valid Java syntax, but it has not been proven to fix the reported CI failure. Rerun the current source in CI and capture the full compiler diagnostics if it still fails.

## Release decision

This source snapshot is **not a verified playable beta**. The shared Java logic and resource checks passed, but neither loader has completed a Gradle compile or Minecraft runtime test. Do not mark Part A complete or publish release jars until the remaining checks pass.
