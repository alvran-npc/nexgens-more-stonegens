# NexGens

Automatic resource generators and a Smart Spawner for survival, Skyblock and OneBlock worlds. Built for NeoForge on Minecraft 1.21.1 and 1.21.11 (Java 21). No other mods are required.

## Generators
- **Auto Cobble Nether Gens** produces Cobblestone or Basalt. Switch the mode in its screen.
- **Ten resource generators**: Stone, Coal, Copper, Iron, Lapis, Gold, Amethyst, Diamond, Emerald and Netherite. Each has its own output and speed.

Place a generator and it starts working. Right-click it to open its screen, where you can see its status and heat, take the output or switch the mode. Hoppers can pull items out of it. Generators glow while working and show a hologram of what they produce.

**Overheating:** heat builds up as a generator works. If it gets too hot it shuts down for a while. Put regular Ice in the coolant slot to cool it: at 50% heat one Ice is used and removes half of the maximum heat. Packed Ice and Blue Ice do not work.

## Smart Spawner
Gives mob loot and experience without spawning any mobs.
- Right-click it to open the screen: stored loot (paged), experience, stack size and filter.
- Right-click with a spawn egg to change its mob.
- Right-click with another Smart Spawner to stack them.
- Filter mode keeps only the items you allow.
- Hoppers can pull loot out of it.

Vanilla spawners can be picked up with a Netherite Pickaxe with Silk Touch and keep their mob. Chipped and Damaged Anvils can be repaired one stage at a time with the configured repair item.

## Recipes
**Auto Cobble Nether Gens**
```text
QQQ
NUE
OOO
```
Q = Smooth Stone, N = Lava Bucket, U = Blue Ice, E = Water Bucket, O = Obsidian

**Smart Spawner**
```text
AAA
DCD
XXX
```
A = Smooth Stone, D = Nether Star, C = Vanilla Monster Spawner (its mob is kept), X = Obsidian

**Resource generators** each have their own crafting table recipe. The Netherite Auto Generator needs a Diamond Auto Generator, 8 Netherite Blocks, 3 Tinted Glass and 3 Obsidian:
```text
XXX
FOF
DDD
```
X = Tinted Glass, F = 4 Netherite Blocks each, O = Diamond Auto Generator, D = Obsidian

## Configuration
Settings are in the `config/nexgens` folder: generator speeds and outputs, overheating and Smart Spawner limits.

## Status
Version 0.0.3 (in development). The latest changes have not been fully tested in game yet.
