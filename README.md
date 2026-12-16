# NexGens

## 1. Mod Description
NexGens adds automated resource generators for survival, Skyblock, and OneBlock worlds, alongside quality-of-life interactions for spawners and anvils.

## 2. Features
- Ten dedicated resource generators with individual output pools and production intervals.
- Auto Cobble Nether Gens with Overworld Cobblestone and Nether Basalt modes, owner/access controls, a generator GUI and storage, and hopper extraction.
- Auto Cobble Nether Gens can be broken with an Iron Pickaxe or better; Creative mode and operators retain their bypass.
- Vanilla spawners can be collected with a Netherite Pickaxe enchanted with Silk Touch and placed again with the same mob type preserved.
- Chipped and Damaged Anvils can be restored one stage at a time using the configured repair item.

## 3. Dependencies
- Minecraft Java Edition.
- NeoForge for the matching Minecraft profile.
- Java 21.
- No additional mods are required by the shipped NeoForge implementation.

## 4. Recipes
**Auto Cobble Nether Gens**

See the in-game recipe book for the existing Auto Cobble Nether Gens recipe.

**Dedicated Auto Generators**

Each dedicated generator has its own Crafting Table recipe.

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

The result is crafted in a normal Crafting Table. The result appears only when both F slots contain the required four Netherite Blocks.


## 5. Supported Mods and Unsupported Mods
- Loader included in this source: NeoForge.
- Fabric is not included in this source package.
- Configured Minecraft profiles: 1.21.1 and 1.21.11.
- No third-party mod compatibility has been verified for this update.

## 6. Version
- Mod version: `0.0.3`.
- Configured Minecraft profiles: `1.21.1` and `1.21.11` (NeoForge).
- 0.0.3 compilation and in-game verification are pending for both profiles; these targets are not yet claimed as tested support.
