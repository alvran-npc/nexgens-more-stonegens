# Changelog

## 0.0.3

### Mod Changes
- Auto Cobble Nether Gens now require power from a linked Power Core by default.
- Auto Cobble Nether Gens can now be broken with an Iron Pickaxe or better; Creative mode and operators keep their existing bypass.
- Auto Generators now wear out after production cycles, can be repaired, and can overheat.
- The Netherite Auto Cobble Nether Gens upgrade does not lose durability.
- Existing Auto Cobble Nether Gens from older worlds start with full durability, no heat, and no Power Core link. Link them to a Power Core before production.
- Auto Generator block hardness has been reduced so the generators are not as slow to mine as obsidian.
- Collected vanilla spawners remain the normal `minecraft:spawner` item and show the mob type only once.

### New Features
- Added Power Core fuel storage and demand-driven power, plus the Power Linker for connecting generators.
- Added configurable generator durability, repair, overheating, cooldown, and passive cooling.
- Added Netherite Auto Cobble Nether Gens as a Smithing Table upgrade.
- Added Silk Touch spawner collection using a Netherite Pickaxe, with the mob type preserved.
- Added one-stage restoration for Chipped and Damaged Anvils.
- Added Smart Spawner, which produces mob loot and experience without spawning mobs. It supports mob-type preservation, stacking, paginated storage, filtering, and hopper extraction.
- Added a Smart Spawner cage model with a rotating client-side mob preview.
- Added NeoForge compatibility profiles for Minecraft 1.21.1 and 1.21.11.

### New Recipes
- Added the Power Core recipe.
- Added the Power Linker recipe.
- Added the Netherite Auto Cobble Nether Gens Smithing Table upgrade.
- Added the Smart Spawner recipe.

## 0.0.2.1

### Fixes
- Fixed the Netherite Auto Generator crafting recipe on Minecraft 1.21.1.
- Fixed generator textures and item models on Minecraft 1.21.11.

### New Features
- Added ten specialized resource generators: Stone, Coal, Copper, Iron, Lapis, Gold, Amethyst, Diamond, Emerald, and Netherite.
- Each specialized generator has its own resource output and production interval.

### Supported Minecraft Versions
- Minecraft 1.21.1 (NeoForge).
- Minecraft 1.21.11 (NeoForge).

### New Textures
- Added 3D generator models with obsidian bases, glass casings, and resource-specific core blocks.

### New Recipes
- Added crafting recipes for all ten specialized Auto Generators and Auto Cobble Nether Gens.
- Added the Netherite Auto Generator recipe: `XXX / FOF / DDD`, using 4 Netherite Blocks in each F slot, 1 Diamond Auto Generator in O, 3 Tinted Glass, and 3 Obsidian.
