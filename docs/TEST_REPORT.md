# NexGens Test Report

## Environment

- Java runtime: OpenJDK 21.0.12.1
- Target source set: Minecraft 1.21.1, Fabric and NeoForge
- Gradle: not available locally; wrapper bootstrap attempted to download Gradle 8.10.2

## Results

| Check | Result | Notes |
|---|---|---|
| Shared module Java compilation | PASS | All `common/src/main/java` sources compiled with `javac --release 21`. |
| Shared core smoke checks | PASS | 11 assertions covering chance scaling/cap, weighted tables, level filtering, Overworld Ancient Debris exclusion, Nether Ancient Debris eligibility, config creation and shared decision logic. |
| Fabric metadata JSON | PASS | Parsed as JSON; mod ID, version placeholder and `>=1.21.1` Minecraft range checked. |
| Fabric Mixin configuration JSON | PASS | Parsed as JSON; expected mixin class names present. |
| NeoForge metadata TOML | PASS | Parsed as TOML; mod ID, version placeholder and `[1.21.1,)` range checked. |
| Default generator properties | PASS | Required default chance values, search radius and Nether debris row checked. |
| README / CHANGELOG structure | PASS | Required player-facing structure checked; incomplete gameplay features are not claimed as shipped. |
| GitHub Actions workflow YAML | PASS | Parsed with PyYAML. |
| Gradle build / JUnit suite | NOT RUN | `./gradlew --version` failed before Gradle startup because DNS could not resolve `services.gradle.org`. |
| Fabric / NeoForge compilation | NOT RUN | Gradle and Minecraft/loader dependencies were unavailable. |
| Fabric / NeoForge client and dedicated-server launch | NOT RUN | No runtime launch was possible. |
| Fluid generator gameplay and Mixin execution | NOT RUN | Source-level hooks are present but not runtime-verified. |
| Auto generator, GUIs, storage, hoppers, break rule and recipe | NOT RUN | Not implemented in this source milestone. |
| Part B economy and related modules | NOT RUN | Not implemented in this source milestone. |

## Release decision

This is a source-development snapshot, not a playable or runtime-verified beta. Do not distribute it as a finished mod until both loader builds pass, client and dedicated-server tests pass, and the missing Part A features are implemented and verified.

## CI compile failure follow-up (December 13, 2026)

A GitHub Actions run reported failure at `:fabric:compileJava`, but the supplied excerpt did not include the Java compiler's `error:` lines. Static inspection found a concrete compile-time issue shared by both loader adapters: the nearest-player predicate was inferred as `Entity`, but the code called `isCreative()` on that un-narrowed variable. Both adapters now use a pattern variable (`entity instanceof ServerPlayer serverPlayer`) before checking the game mode. This correction is source-reviewed only in this environment; the Gradle distribution/dependency network is unavailable here, so the fix has not yet been confirmed by a Gradle compile.

If CI still fails, retain the section beginning with `> Task :fabric:compileJava` and include every `...java:LINE: error:` entry plus the final compiler summary. The generic Gradle `BUILD FAILED` footer alone does not identify subsequent errors.
