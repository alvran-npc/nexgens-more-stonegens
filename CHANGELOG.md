
## 0.0.2-BETA — Netherite Crafting Table Recipe Correction

### Mod Changes
- Fixed the Netherite Auto Generator recipe so it is available in the Minecraft 1.21.1 Crafting Table.
- Fixed missing generator item model/texture definitions in Minecraft 1.21.11.
- Corrected the translucent glass casing render setup for dedicated generators on both supported versions.
- Replaced the Netherite Auto Generator special recipe with a standard vanilla `minecraft:crafting_shaped` recipe for the normal Crafting Table.
- Kept the exact `XXX / FOF / DDD` layout and required stack counts: 4 Netherite Blocks in each F slot, 1 Diamond Auto Generator in O, 3 Tinted Glass, and 3 Obsidian.
- The Crafting Table result is hidden until all required stack counts are present.
- Additional Netherite Blocks are consumed when the recipe is crafted.
- The vanilla Crafter cannot use this counted recipe.

### Minecraft Version Updates
- Minecraft 1.21.1 NeoForge
- Minecraft 1.21.11 NeoForge

### New Recipes
- Netherite Auto Generator now uses the vanilla `minecraft:crafting_shaped` serializer and is crafted in the normal Crafting Table.

# Changelog

## 0.0.2-BETA

### Mod Changes
- Fixed the Netherite Auto Generator counted crafting recipe for Minecraft 1.21.1 and 1.21.11.
- Fixed the counted Netherite Block consumption so the crafting grid updates and synchronizes correctly; the single Diamond Auto Generator in O is consumed normally.
- Configured vanilla-target Mixin hooks for NeoForge Mojang-mapped names so the build does not require unavailable legacy SRG mappings.
- Updated version metadata so the 1.21.11 build is accepted only by its matching Minecraft/NeoForge profile.
- Added dedicated Auto Generators while keeping Auto Cobble Nether Gens as a separate selectable block.
- Added rarity-based production intervals for dedicated generators: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, and Netherite 60s.
- Corrected Netherite Auto Generator outputs to Ancient Debris and Netherite Scrap only.
- Improved glass casing textures and retained Tinted Glass for the Netherite generator.

### New Features
- One main source branch shares gameplay logic and features across supported versions.
- NeoForge-only compatibility profiles and version-specific JAR outputs.

### Minecraft Version Updates
- This release targets Minecraft **1.21.1 and 1.21.11 only** (NeoForge).
- Minecraft 1.21.2–1.21.10 are intentionally excluded from the build matrix and release ZIP.
- The release ZIP contains separate `Minecraft-1.21.1/` and `Minecraft-1.21.11/` folders, each with its matching JAR.
