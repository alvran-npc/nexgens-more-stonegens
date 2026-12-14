# Changelog

## 0.0.2-BETA

### Mod Changes
- Added dedicated Auto Generators while keeping Auto Cobble Nether Gens as a separate selectable block.
- Added rarity-based production intervals for dedicated generators: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, and Netherite 60s.
- Corrected Netherite Auto Generator outputs to Ancient Debris and Netherite Scrap only.
- Improved glass casing textures and retained Tinted Glass for the Netherite generator.

### New Features
- One main source branch shares gameplay logic and features across supported versions.
- NeoForge-only compatibility profiles and version-specific JAR outputs for Minecraft 1.21.1–1.21.11.

### Minecraft Version Updates
- Minecraft 1.21.1 through 1.21.11 are configured as separate exact-version build profiles.
- Each resulting JAR is restricted to its matching Minecraft patch version.
- The combined release ZIP separates JARs into folders named `Minecraft-<version>`.
