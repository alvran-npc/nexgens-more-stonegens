# Minecraft Version Support

This source directory is the NexGens `0.0.2-BETA` main branch. It builds only for Minecraft 1.21.1 with NeoForge.

| Branch | Minecraft | Loader | Java |
|---|---|---|---:|
| `main` / `mc1.21.1` | 1.21.1 only | NeoForge 21.1.x | 21 |
| `mc1.21.2` | 1.21.2 only | NeoForge 21.2.1-beta | 21 |

Both branches contain the same user-facing features and generator timings. Only version-specific build dependencies, metadata, recipe serialization/format, and Minecraft/NeoForge API adapters differ. Do not merge one branch's compiled JAR into the other Minecraft version.

Fabric is not supported. Other Minecraft versions are not configured or claimed as supported by these branches.
