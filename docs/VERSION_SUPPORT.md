# Minecraft Version Support Plan

## Current build profile

The root Gradle project currently builds the 1.21.1 target only:

| Component | 1.21.1 profile |
|---|---|
| Java | 21 |
| Gradle wrapper | 8.10.2 |
| Fabric Loom | 1.7.4 |
| Fabric Loader | 0.16.10 |
| Fabric API | 0.115.0+1.21.1 |
| NeoForge | 21.1.80 |

The loader metadata is intentionally pinned to Minecraft 1.21.1. It must not be widened just to make a single JAR appear compatible with unrelated Minecraft releases.

## Requested upper target: 26.3

Minecraft 26.3 needs a separate version-specific source/build profile and Java 25. The official Fabric example branch for 26.3 currently lists Fabric Loader 0.20.1, Fabric Loom 1.19-SNAPSHOT, and Fabric API 0.169.0+26.3. The NeoForge 26.3.x source uses ModDevGradle 2.0.148 and Java 25; the official 26.3 MDK currently lists NeoForge 26.3.0.119.

References:

- Fabric 26.3 example: https://github.com/FabricMC/fabric-example-mod/tree/26.3
- Fabric 26.3 porting guide: https://github.com/FabricMC/fabric-docs/blob/main/develop/porting/index.md
- NeoForge 26.3.x build properties: https://github.com/neoforged/NeoForge/blob/26.3.x/gradle.properties
- NeoForge 26.3 MDK: https://github.com/NeoForgeMDKs/MDK-26.3-ModDevGradle

## Support policy for the 1.21.1–26.3 range

The requested range is not a single binary-compatible target. Minecraft updates change registries, menus, rendering, recipes, fluid hooks, loader APIs, mappings, and sometimes the Java baseline. Version-specific build profiles/branches are required. The root source is not automatically compatible with every intervening release.

Current status:

- 1.21.1: configured source target; compile/runtime verification is required for this 0.0.2-BETA update.
- 26.3: target identified; source port not implemented or compiled in this snapshot.
- Intermediate releases between 1.21.1 and 26.3: not yet ported as separate build targets.

Do not claim any version in the requested range as supported until its Fabric and NeoForge artifacts have compiled and its client/server behavior has been tested. The 26.3 port must include version-specific changes to both loader adapters and the Minecraft API usage in common code where necessary.

## Netherite counted recipe safety

The Netherite Auto Generator recipe requires stack counts greater than one in occupied crafting slots. The crafting-table result-slot mixin consumes the additional ingredients after vanilla consumes one item per slot. The recipe is deliberately excluded from the vanilla Crafter block, which consumes only one item per occupied slot. Both protections must be retained when porting the recipe to newer Minecraft versions.
