# Changelog

## Unreleased

### New
- Generators light up while working and dim when idle, overheated, full or disabled. Ore windows and the projector pad glow, which also works with shader packs that support emissive block models.
- Generators show a rotating hologram of what they produce. Auto Cobble Nether Gens shows Cobblestone or Netherrack depending on its mode.
- Custom machine sounds: a motor whir while working ("Generator Work"), crackling fire on overheat, and a hiss when Ice cools the generator.
- Coolant slot on every generator. Put regular Ice in it (not Packed or Blue Ice): at 50% heat one Ice is used and removes 50% of the maximum heat.
- Smart Spawner: right-click with a spawn egg to change its mob. The mob shown inside now matches.

### Changed
- Power Core and Power Linker are removed. Generators need no power or fuel.
- New generator and Smart Spawner screens replace the chest menus: status, heat meter, mode button, take-only output and a coolant slot for generators; stats, paged storage, filter and XP collection for the Smart Spawner.
- All generators have new, more detailed 3D models with matte textures. Items are smaller in hand, in item frames and on the ground.
- Smart Spawner has a new cage texture.

### Fixed
- Placed Smart Spawners were invisible.
- Generator and Smart Spawner items could break when saved. Names and descriptions on generator items no longer disappear.
- Overlapping text in the generator screen.

## 0.0.3
- Added the Smart Spawner: simulated mob kills, loot and experience storage, stacking, paged storage, filtering and hopper extraction.
- Added configurable overheating, cooldown and smoke effects.
- Vanilla spawners can be collected with a Netherite Pickaxe with Silk Touch and keep their mob.
- Chipped and Damaged Anvils can be repaired one stage at a time.
- Auto Cobble Nether Gens can be mined with an Iron Pickaxe or better.
- Added support for Minecraft 1.21.1 and 1.21.11 (NeoForge).

## 0.0.2.1
- Added ten resource generators: Stone, Coal, Copper, Iron, Lapis, Gold, Amethyst, Diamond, Emerald and Netherite, each with its own output and speed.
- Added crafting recipes for every generator.
- Fixed the Netherite Auto Generator recipe on 1.21.1 and generator models on 1.21.11.
