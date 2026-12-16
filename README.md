# NexGens

## 1. Mod Description
NexGens adds automated resource generators and configurable machine systems for survival, Skyblock, and OneBlock worlds. It also adds utility features for vanilla spawners and anvils.

## 2. Features
- Ten dedicated resource generators with individual output pools and production intervals.
- Auto Cobble Nether Gens with Cobblestone and Basalt modes, management GUI, Generator Storage, owner/access rules, and hopper output.
- Coal-powered Power Core with demand-based energy conversion, a stored power buffer, and a Power Linker for connecting Auto Cobble Nether Gens.
- Textured industrial GUIs for the Power Core, generator dashboard and storage, and Smart Spawner menus.
- Configurable power cost, fuel multiplier, link distance, generator limit, overheating, cooldown, passive cooling, smoke effects, and heat display.
- All Auto Generators have no durability or repair requirement.
- Auto Cobble Nether Gens can be broken with an Iron Pickaxe or better. Creative mode and operators keep their bypass.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The dropped item remains `minecraft:spawner` and keeps its mob type.
- Chipped and Damaged Anvils can be restored one stage at a time using the configured repair item.
- Smart Spawner uses an original 3D cage model with a client-side rotating mob preview. It simulates mob kills without spawning entities, stores loot and experience, and supports stacking, paginated storage, filtering, and hopper extraction.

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
- Final JAR compilation and in-game testing for the latest source revision are pending; neither profile is claimed as fully tested yet.
