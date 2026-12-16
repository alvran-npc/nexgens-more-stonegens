# NexGens

## 1. Mod Description
NexGens adds automated resource generators and configurable machine systems for survival, Skyblock, and OneBlock worlds. It also adds utility features for vanilla spawners and anvils.

## 2. Features
- Ten dedicated resource generators with individual output pools and production intervals.
- Auto Cobble Nether Gens with Cobblestone and Basalt modes, a management GUI, Generator Storage, owner/access rules, and hopper output.
- Power Core fuel storage and a Power Linker. Linked Auto Cobble Nether Gens consume power only when a production cycle is requested.
- Configurable power buffer, link distance, maximum linked generators, fuel multiplier, and per-cycle power cost.
- Generator durability, repair using a configurable repair item, and a Netherite Auto Cobble Nether Gens upgrade that does not lose durability.
- Configurable generator overheating, cooldown, smoke effects, passive cooling, and a heat display.
- Auto Cobble Nether Gens can be broken with an Iron Pickaxe or better. Creative mode and operators keep their bypass.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The dropped item remains `minecraft:spawner` and keeps its mob type.
- Chipped and Damaged Anvils can be restored one stage at a time using the configured repair item.
- Smart Spawner simulates mob kills without spawning entities. It stores the mob's loot and experience, supports stacking, paginated storage, item filtering, and hopper extraction.
- Smart Spawner storage, stack count, owner, mob type, and stored experience are preserved when the block is carried as an item.

## 3. Dependencies
- Minecraft Java Edition.
- NeoForge for the matching Minecraft profile.
- Java 21.
- No additional mods are required by the included NeoForge source.

## 4. Recipes
**Auto Cobble Nether Gens**

```text
QQQ
NUE
OOO
```
- `Q` = Smooth Stone
- `N` = Lava Bucket
- `U` = Blue Ice
- `E` = Water Bucket
- `O` = Obsidian

**Netherite Auto Cobble Nether Gens**

Use a Smithing Table with:
- Netherite Upgrade Smithing Template
- Auto Cobble Nether Gens
- Netherite Ingot

The upgrade keeps the original generator's portable settings.

**Power Core**

```text
III
IFI
RRR
```
- `I` = Iron Ingot
- `F` = Furnace
- `R` = Redstone Block

**Power Linker**

```text
.R.
.C.
.I.
```
- `R` = Redstone
- `C` = Copper Ingot
- `I` = Iron Ingot

**Smart Spawner**

```text
AAA
DCD
XXX
```
- `A` = Smooth Stone
- `D` = Nether Star
- `C` = Vanilla Monster Spawner
- `X` = Obsidian

The crafted Smart Spawner keeps the mob type of the vanilla spawner used in the center slot.

**Dedicated Auto Generators**

Stone, Coal, Copper, Iron, Lapis, Gold, Amethyst, Diamond, Emerald, and Netherite Auto Generators each have an individual Crafting Table recipe.

**Netherite Auto Generator**

```text
XXX
FOF
DDD
```
- `X` = Tinted Glass (1 per slot)
- `F` = Netherite Block (4 in each F slot; 8 total)
- `O` = Diamond Auto Generator (1)
- `D` = Obsidian (1 per slot)

The result is crafted in a normal Crafting Table. The result appears only when both F slots contain four Netherite Blocks each.

## 5. Supported Mods and Unsupported Mods
- This source package contains NeoForge compatibility profiles for Minecraft 1.21.1 and 1.21.11.
- Fabric is not included in this source package.
- No third-party mod compatibility has been verified for this update.

## 6. Version
- Mod version: `0.0.3`.
- Configured NeoForge Minecraft profiles: `1.21.1` and `1.21.11`.
- Final JAR compilation and in-game testing for this complete update are pending; neither profile is claimed as fully tested yet.
