# Minecraft Version Support

## Build policy

NexGens targets each Minecraft patch with a version-specific dependency profile and produces independent Fabric and NeoForge artifacts. The shared generator logic remains common; API differences are isolated in loader/version compatibility source overlays.

A configured build profile means the dependency versions and source overlay are selected. It does not mean an artifact has passed compilation or in-game testing. The GitHub Actions matrix compiles both loaders for every listed target and uploads each JAR independently.

## 1.21.x target matrix

| Minecraft | Java | Fabric API | NeoForge | Source overlay | Status |
|---|---:|---|---|---|---|
| 1.21.1 | 21 | 0.116.12+1.21.1 | 21.1.244 | mc1_21_1 | Profile configured; CI build pending. |
| 1.21.2 | 21 | 0.106.1+1.21.2 | 21.2.1-beta | mc1_21_2_1_21_5 | Port overlay added; CI build pending. |
| 1.21.3 | 21 | 0.114.1+1.21.3 | 21.3.100 | mc1_21_2_1_21_5 | Port overlay added; CI build pending. |
| 1.21.4 | 21 | 0.119.4+1.21.4 | 21.4.161 | mc1_21_2_1_21_5 | Port overlay added; CI build pending. |
| 1.21.5 | 21 | 0.128.2+1.21.5 | 21.5.101 | mc1_21_2_1_21_5 | Port overlay added; CI build pending. |
| 1.21.6 | 21 | 0.128.2+1.21.6 | 21.6.20-beta | mc1_21_6_1_21_10 + shared | Value I/O persistence overlay added; CI build pending. |
| 1.21.7 | 21 | 0.129.0+1.21.7 | 21.7.25-beta | mc1_21_6_1_21_10 + shared | Value I/O persistence overlay added; CI build pending. |
| 1.21.8 | 21 | 0.136.1+1.21.8 | 21.8.57 | mc1_21_6_1_21_10 + shared | Value I/O persistence overlay added; CI build pending. |
| 1.21.9 | 21 | 0.134.1+1.21.9 | 21.9.16-beta | mc1_21_6_1_21_10 + shared | Value I/O persistence overlay added; CI build pending. |
| 1.21.10 | 21 | 0.138.4+1.21.10 | 21.10.64 | mc1_21_6_1_21_10 + shared | Value I/O persistence overlay added; CI build pending. |
| 1.21.11 | 21 | 0.141.7+1.21.11 | 21.11.48 | mc1_21_11 | Dedicated 1.21.11 adapter for renamed identifiers, permission sets, Value I/O, block lifecycle, custom recipe serializer, and NeoForge event subscriber; CI build pending. |

NeoForge 1.21.2, 1.21.6, 1.21.7, and 1.21.9 profiles use beta loader releases. The build matrix intentionally does not hide that status.

## Compatibility boundaries implemented in source

- 1.21.1 keeps the original `ItemInteractionResult`, `InteractionResult.sidedSuccess`, and legacy Block Entity persistence methods.
- 1.21.2–1.21.5 use the unified `InteractionResult` API and the updated Block Entity type creation APIs; CompoundTag/HolderLookup persistence remains available for this band. The counted-recipe Crafter mixin also switches to the `ServerLevel` method signature introduced in 1.21.2.
- 1.21.6–1.21.10 use `ValueInput`/`ValueOutput` for Block Entity persistence and the modern ContainerHelper serialization methods. Fabric uses the relocated static `BlockRenderLayerMap` API with `ChunkSectionLayer.TRANSLUCENT`; NeoForge maps the blocks to `ChunkSectionLayer.TRANSLUCENT` through a client-only mixin accessor because the old `RenderType` setter no longer applies to chunk layers.
- 1.21.11 has a complete dedicated overlay instead of compiling the 1.21.6–1.21.10 shared classes directly. It uses `Identifier`, the permission-set API, `Level.isClientSide()`, `affectNeighborsAfterRemoval`, the 1.21.11 custom-recipe serializer, and the updated NeoForge event-subscriber annotation. It retains the 1.21.6+ Value I/O and translucent chunk-layer implementations with 1.21.11-specific source copies.
- Fabric and NeoForge Block Entity type construction are handled separately because their loader APIs differ.

## Build profiles

The default build is Minecraft 1.21.1. Select another patch with:

```sh
gradle --no-daemon -Pmc_profile=mc1_21_11 :fabric:build
```

Use `:neoforge:build` for the NeoForge artifact. Profiles live in `build-profiles/`. The Gradle wrapper targets 9.2.1, Fabric Loom uses the remapping plugin ID for obfuscated 1.21.x versions, and NeoForge uses ModDevGradle 2.0.150.

## 26.x

26.x is not part of this 1.21.x source pass. Starting with 26.1, Minecraft uses the non-obfuscated toolchain path and Fabric Loom requires the non-remapping plugin ID. It should remain a distinct compatibility build/source set (and may need additional source adapters), while still sharing loader-independent NexGens logic where practical.

## Verification boundary

- The shared `common` Java sources are checked with `javac --release 21`. The source verifier also checks all 11 profile definitions, duplicate source classes, loader resources, recipes, and compatibility adapter declarations.
- Static resource and profile validation runs without fetching Minecraft dependencies.
- The source package is not marked as fully supported until all 22 loader/version build jobs pass and each resulting client/server JAR is tested in game.
- This packaging environment has no installed Gradle executable, the included Gradle wrapper JAR is absent, and the Gradle distribution host is not reachable. Therefore loader compilation and JUnit execution could not be performed here.
- Runtime tests still required: client and dedicated server launch, rendering, crafting consumption, Crafter exclusion, fluid interactions, storage, hopper output, and world persistence.

## Netherite counted recipe safety

The Netherite Auto Generator recipe requires stack counts greater than one in occupied crafting slots. The crafting-table result-slot mixin consumes additional ingredients after vanilla consumes one item per slot. The recipe is excluded from the vanilla Crafter block, which consumes only one item per occupied slot. Both protections must be retained and tested on every target.
