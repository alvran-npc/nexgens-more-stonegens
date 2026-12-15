# NexGens

## 1. Mod Explanation
NexGens adds automated resource generators for survival, Skyblock, and OneBlock worlds. The mod provides dedicated generators for common resources and a retained Auto Cobble Nether generator.

## 2. Features
- Ten dedicated Auto Generators and the separate Auto Cobble Nether Gens.
- Resource-specific output pools, including Ancient Debris and Netherite Scrap for the Netherite Auto Generator.
- Rarer resources take longer to produce: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, Netherite 60s.
- Generator storage, portable owner data, dashboard, and server configuration.
- The same gameplay features are shared by both supported Minecraft versions.

## 3. Dependencies
- Minecraft Java Edition 1.21.1 or 1.21.11.
- NeoForge for the matching Minecraft version.
- Java 21.

## 4. Recipes
Each dedicated generator has its own crafting recipe.

**Netherite Auto Generator (3×3 Crafting Table)**
```text
XXX
FOF
DDD
```
- `X` = Tinted Glass (1 per slot)
- `F` = Netherite Block (4 in each of the two `F` slots; 8 total)
- `O` = Diamond Auto Generator (1 in the center slot)
- `D` = Obsidian (1 per slot; 3 total)

This uses the normal vanilla Crafting Table Shaped Crafting recipe. Put the required stack sizes manually into the two F slots; the center O slot uses one Diamond Auto Generator; the result stays hidden until every required count is present. The vanilla Crafter cannot craft this recipe. Auto Cobble Nether Gens retains its separate recipe.

## 5. Supported Mods and Unsupported Mods
- Supported loader: NeoForge only.
- Supported Minecraft versions: **1.21.1 and 1.21.11 only**. Versions 1.21.2–1.21.10 are not included in this release.
- Fabric is not supported by this project.

## 6. Version
- Mod version: 0.0.2-BETA.
- Main development branch: `main` (one shared source tree for both supported versions).
- Build Minecraft 1.21.1 with `-Pmc_profile=mc1_21_1`.
- Build Minecraft 1.21.11 with `-Pmc_profile=mc1_21_11`.
- The combined release ZIP stores each compiled JAR in its own `Minecraft-<version>/` folder.
