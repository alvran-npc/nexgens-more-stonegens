# NexGens Implementation Status

- Mod version: `0.0.1` (stable release; no beta suffix)
- Minecraft version target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Included Features

- Overworld fluid-based Cobblestone and Stone generation with level-based weighted ore selection.
- Nether fluid-based Basalt generation with an independent level-based weighted ore table.
- Ancient Debris is forbidden in the Overworld table and allowed only in the Nether table.
- Nearest-player XP selection includes all online game modes, including Creative and Spectator. Hardcore worlds use Survival players and are included.
- Portable Auto Cobble Nether Gens with Cobble and Nether modes, owner XP, offline-owner fallback, BLOCK/LOOT output, 27-slot storage, and below-block container output.
- Operator reload command and shared generator configuration.

## Intentionally Excluded

This release is intentionally limited to the three generator features described above.

## Verification Boundary

The project maintainer confirmed that the preceding generator revision built successfully on Fabric and NeoForge. This release cleanup changes player eligibility to all game modes and sets the stable version to `0.0.1`. The exact cleaned release source still requires a fresh CI build and runtime validation before its new artifact files can be considered verified.
