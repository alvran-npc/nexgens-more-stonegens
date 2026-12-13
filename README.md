# NexGens

## Mod Description
NexGens is a Minecraft mod designed for economy-focused Skyblock, OneBlock, and similar survival worlds. This is an early development snapshot, not yet a verified playable release.

## Features
No gameplay features are advertised as released in this snapshot. The source currently contains the initial fluid-generator logic and the Auto Cobble Nether Gens feature, but neither loader has yet passed a complete Minecraft runtime test.

## Dependencies
- **Fabric:** Fabric Loader and Fabric API are required.
- **NeoForge:** NeoForge is required. No additional mod dependency is declared.
- **Java:** Java 21 is required for the current Minecraft 1.21.1 development target.

## Recipes
The preview includes the Auto Cobble Nether Gens recipe definition:

```text
Q Q Q
N U E
O O O
```

- `Q` — Smooth Stone
- `N` — Lava Bucket
- `U` — Blue Ice
- `E` — Water Bucket
- `O` — Obsidian

The recipe data has been structurally validated, but in-game crafting and bucket remainder behavior have not yet been runtime-tested.

## Supported Mods and Unsupported Mods
- No third-party mods, pipes, or automation integrations have been runtime-tested.
- No third-party compatibility or incompatibility claims are made.

## Version
- **NexGens:** `0.0.1-BETA`
- **Minecraft development target:** `1.21.1`
- **Runtime-tested Minecraft versions and loaders:** None yet. Fabric and NeoForge have not completed a successful compile-and-launch verification in this environment.
