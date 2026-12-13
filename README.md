# NexGens

## Mod Description
NexGens is a resource generator mod for Skyblock, OneBlock, and similar Minecraft worlds. It turns natural fluid-based stone generation into level-influenced ore generation and adds a portable automated generator.

## Features
- Overworld Stone and Cobblestone Generators that can produce weighted ores based on the nearest online player's experience level.
- Nether Basalt Generator with its own ore table, including Ancient Debris at the configured level requirement.
- Generator selection works with players in Survival, Creative, and Spectator. Hardcore worlds are supported through their Survival game mode.
- Configurable ore chances, minimum levels, weighted drops, player search radius, and deepslate variants.
- Auto Cobble Nether Gens with Cobble and Nether modes, owner-based level selection, configurable generation interval, and BLOCK or LOOT output.
- A generator dashboard, 27-slot take-only storage, and automatic output to compatible containers below the block.

## Dependencies
- **Fabric:** Fabric Loader and Fabric API.
- **NeoForge:** NeoForge.
- **Java:** Java 21 for Minecraft 1.21.1.
- No additional mods are required.

## Recipes
Auto Cobble Nether Gens:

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

## Supported Mods and Unsupported Mods
- No third-party mods have been verified for compatibility with this release.
- No specific third-party mod incompatibility is claimed.

## Version
- **NexGens:** `0.0.1`
- **Release:** Yes (stable release).
- **Beta Version:** None.
- **Minecraft version:** `1.21.1`.
- **Loaders:** Fabric and NeoForge.
- The project maintainer confirmed successful builds for both loaders on the preceding completed generator revision. The cleaned `0.0.1` release source still requires a fresh CI build after this update.
- Newer Minecraft versions have not been verified and are not claimed as tested.
