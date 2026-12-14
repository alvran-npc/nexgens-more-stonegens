# NexGens

## 1. Mod Explanation
NexGens adds automated resource generators for survival, Skyblock, and OneBlock worlds. The mod provides dedicated generators for common resources and a retained Auto Cobble Nether generator.

## 2. Features
- Ten dedicated Auto Generators and the separate Auto Cobble Nether Gens.
- Resource-specific output pools, including Ancient Debris and Netherite Scrap for the Netherite Auto Generator.
- Rarer resources take longer to produce: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, Netherite 60s.
- Generator storage, portable owner data, dashboard, and server configuration.
- Shared gameplay features across every supported Minecraft profile.

## 3. Dependencies
- Minecraft Java Edition.
- NeoForge for the selected Minecraft version.
- Java 21.

## 4. Recipes
Each dedicated generator has its own crafting recipe. The Netherite Auto Generator uses a counted custom recipe and requires Tinted Glass, Netherite Blocks, Diamond Auto Generators, and Obsidian. Auto Cobble Nether Gens retains its separate recipe.

## 5. Supported Mods and Unsupported Mods
- Supported loader: NeoForge only.
- Supported Minecraft profiles in this source: 1.21.1 through 1.21.11 (one exact-version NeoForge JAR per profile; the release ZIP stores each JAR in its own Minecraft-<version> folder after that profile builds successfully).
- Fabric is not supported by this project.

## 6. Version
- Mod version: 0.0.2-BETA.
- Main development branch: `main` (one shared source tree for every supported version).
- Build one exact Minecraft version with `-Pmc_profile=mc1_21_x`.
- The combined release ZIP stores each compiled JAR in its own `Minecraft-<version>/` folder.
