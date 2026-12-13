# NexGens Implementation Status

This file is a development checklist. It is not a player-facing feature list.

## Current source milestone

| Area | Source status | Runtime status |
|---|---|---|
| Shared Java 21 module | Present | Compiled with local `javac`; Gradle build not run |
| Central version properties | Present | File consistency checked |
| Shared chance formula | Present | Unit scenarios run with a local Java harness |
| Shared weighted ore selection | Present | Unit scenarios run with a local Java harness |
| Min-level candidate filtering | Present | Unit scenarios run with a local Java harness |
| Overworld Ancient Debris hard exclusion | Present in the shared selector and config parser | Unit scenario run; Minecraft event path not tested |
| Config creation, validation, fallback defaults | Present | Parser smoke test run; loader integration not run |
| Fabric fluid-reaction adapter | Source present; intercepts `LiquidBlock.shouldSpreadLiquid` and `LavaFluid.spreadTo` | Not compiled or runtime-tested; redirect targets still require a live 1.21.1 development run |
| NeoForge `FluidPlaceBlockEvent` adapter | Source present | API contract checked against 1.21.1 NeoForge documentation; not compiled or runtime-tested |
| Deepslate variant lookup | Source present in loader adapters | Not runtime-tested |
| `/nexgens reload` | Source present in loader adapters | Not runtime-tested |
| Auto Cobble Nether Gens block/entity | Not implemented | Not tested |
| Interactive main GUI and storage GUI | Not implemented | Not tested |
| Hopper insertion and Fabric/NeoForge transfer capabilities | Not implemented | Not tested |
| Diamond-pickaxe-only break enforcement and ownership access | Not implemented | Not tested |
| Custom block model, texture, item model, creative tab and recipe | Not implemented | Not tested |
| Part B economy and generator modules | Not implemented | Not tested |
| Client/server launch on either loader | Not run | Not tested |
| Gradle build attempt in this workspace | Attempted with `./gradlew --version` | Blocked before Gradle startup because DNS could not resolve `services.gradle.org`; no Gradle distribution or dependencies could be downloaded |
| Save/reload persistence and manual gameplay matrix | Not run | Not tested |

## Important release gate

Do not publish this source snapshot as a playable `0.0.1-BETA` release. Complete the missing Part A items, compile both loader artifacts, run both client and dedicated-server environments, and pass the manual verification matrix in `DEVELOPMENT_WORKFLOW.md` first. Only then add shipped features to `README.md` and `CHANGELOG.md`.

## Version policy

The current source target is Minecraft 1.21.1 with Java 21. A metadata lower-bound is not proof that later Minecraft versions work. Create a separate build target/branch for API-breaking versions and update the README only after each target is compiled and launched successfully.
