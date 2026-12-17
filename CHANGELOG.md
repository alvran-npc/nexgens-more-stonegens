# Changelog

## Unreleased
- Fixed the placed Smart Spawner being invisible (block entity blocks default to an invisible render shape).
- Smart Spawner: right-click with any spawn egg to change its mob (consumes one egg outside creative).
- Generators have a coolant slot that only accepts plain Ice. At 50% heat one Ice is consumed and removes 50% of max heat.
- Generators show a rotating hologram of the block they produce, and the model has a raised window frame, chutes and a projector pad.
- Generator screen: fixed overlapping text, new layout with the Ice slot.
- Removed the Power Core, Power Linker, their recipes, config keys and commands. Generators no longer need power.
- Replaced every chest-based menu with custom screens: one machine screen per generator (status, heat, mode, take-only output) and one Smart Spawner screen (stats, paged storage, filter, XP).
- Fixed broken items on 1.21.1: generator and Smart Spawner items stored block-entity data without the required id. Generator state now uses CUSTOM_DATA. The placing player becomes the owner.
- Generator names come from the language file and description lines from a tooltip event, so lore can no longer be lost.
- New 16x16 matte textures and models (all generators, Smart Spawner); item size in hand, on the ground and in frames reduced. Textures are produced by tools/generate_textures.py.


## 0.0.3

### Mod Changes
- Auto Cobble Nether Gens now require power from a linked Power Core by default.
- Power Core uses Coal as its fuel.
- Auto Cobble Nether Gens can be broken with an Iron Pickaxe or better; Creative mode and operators keep their existing bypass.
- All Auto Generators operate without durability or repair requirements.
- Auto Generator block hardness is kept well below obsidian so the blocks remain practical to mine.
- Collected vanilla spawners remain the normal `minecraft:spawner` item and preserve the mob type without duplicate tooltip lines.

### New Features
- Added Power Core fuel storage and demand-driven power, plus the Power Linker for connecting generators.
- Added configurable overheating, cooldown, smoke effects, and passive cooling.
- Added Silk Touch spawner collection using a Netherite Pickaxe, with the mob type preserved.
- Added one-stage restoration for Chipped and Damaged Anvils.
- Added Smart Spawner, which produces mob loot and experience without spawning mobs. It supports mob-type preservation, stacking, paginated storage, filtering, and hopper extraction.
- Added original industrial Power Core and Power Linker textures and a redesigned visible Smart Spawner cage.
- Added custom industrial GUI textures for Power Core, generator dashboards and storage, and Smart Spawner menus.
- Added NeoForge compatibility profiles for Minecraft 1.21.1 and 1.21.11.

### New Recipes
- Added the Power Core recipe.
- Added the Power Linker recipe.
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
