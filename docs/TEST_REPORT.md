# NexGens Update Test Report

## Environment
- Java runtime: OpenJDK 21.0.12.1
- Target: Minecraft 1.21.1, Fabric and NeoForge
- Gradle distribution: 8.10.2 in the user-provided CI log; unavailable to download in this local execution environment

## Checks passed for this source revision

| Check | Result | Details |
|---|---|---|
| Common module compilation | PASS | All `common/src/main/java` files compiled using `javac --release 21`. |
| Common smoke assertions | PASS | 17 standalone assertions checked coal, raw copper/iron/gold, lapis, redstone, diamond, emerald, deepslate, Nether Quartz/Gold, Ancient Debris, unknown/modded fallback and ore-selection safeguards. |
| Static project validation | PASS | 62 dependency-free checks cover metadata, recipe, assets, 3D model geometry, the six-row GUI layout, shared raw-resource resolution, and the loader fluid-hook declarations. |
| JSON resources | PASS | All project JSON resources parsed successfully. |
| NeoForge metadata | PASS | TOML parsed and version placeholders checked. |
| PNG assets | PASS | Four original 3D model textures were checked for valid PNG signatures and identical Fabric/NeoForge copies. |
| Recipe | PASS | Fabric and NeoForge recipe definitions match the requested 3x3 recipe. |
| GitHub Actions YAML | PASS | Workflow YAML parsed successfully in the prior validation run; workflow definition remains unchanged in this update. |

## Checks blocked or pending

| Check | Result | Details |
|---|---|---|
| User-provided Gradle build | FAILED (diagnosed) | Gradle 8.10.2 compiled `common`; NeoForge artifact generation ran and no NeoForge Java compiler error was reported. Fabric failed at `AutoGenBlockEntity.java:467` because the expression was statically typed as `Player`, whose `closeContainer()` method is protected. |
| Fabric close-button compile fix | PATCHED; rebuild pending | The call now narrows the viewer to `ServerPlayer` before calling its public `closeContainer()` override. The Minecraft 1.21.1 NeoForge Javadoc documents `ServerPlayer.closeContainer()` as public and overriding `Player.closeContainer()`. |
| Fabric and NeoForge full build | PENDING | Rerun `gradle --no-daemon :fabric:build :neoforge:build` against this patched source. |
| Local Gradle invocation | BLOCKED | The local wrapper cannot download Gradle because DNS resolution for `services.gradle.org` fails (`curl: (6) Could not resolve host`). |
| 3D block appearance | PENDING | Model and textures pass static checks; inspect in a Minecraft client. |
| Redesigned GUI | PENDING | Dashboard source/layout checks pass; test clicks, navigation, and appearance in-game. |
| BLOCK output mapping in loaders | PENDING | Common resolver passed Java smoke tests; confirm item stacks in both loader runtimes. |
| Overworld fluid generators | PENDING | Hook declarations and target method names were checked against 1.21.1 API references; confirm cobblestone and downward stone in-game. |
| Nether basalt generator | PENDING | Confirm soul-soil + blue-ice conversion in-game. |
| Obsidian preservation | PENDING | Source transform intentionally leaves obsidian unchanged; confirm in-game. |
| Hopper automation, Storage Full, and world persistence | PENDING | Requires live server/client tests. |

## Fluid hook references reviewed

- Minecraft 1.21.1 mappings document `LiquidBlock.shouldSpreadLiquid` as a private method: https://mappings.dev/1.21.1/net/minecraft/world/level/block/LiquidBlock.html
- NeoForge 1.21.1 documents `BlockEvent.FluidPlaceBlockEvent` as the event for changing liquid-placed block results: https://aldak.netlify.app/javadoc/1.21.1/1.21.x/net/neoforged/neoforge/event/level/blockevent.fluidplaceblockevent
- The event is intended to modify cobblestone-generator results. Its call site is used for fluid block placement in NeoForge.

## Release decision

The previous CI log identified one Fabric compile error in the dashboard close button. That call has been patched to use the `ServerPlayer` public override. Dependency-free validation passes, but this exact patched snapshot is **not yet build-verified or runtime-verified**. Rerun the GitHub Actions workflow before treating this update as build-clean. Part B remains unstarted.
