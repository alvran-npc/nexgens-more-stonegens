# Implementation Status

## Implemented in source for 0.0.3

- Existing specialized Auto Generators and legacy Auto Cobble Nether Gens are retained, including production logic, GUI, storage, hopper extraction, modes, owner/access rules, and existing recipes.
- Power Core with coal-only demand-driven fuel conversion, power buffering, hopper fuel insertion, and persisted core state.
- Power Linker with selection, linking, replacement, removal, distance/dimension checks, and persisted generator links.
- Iron-tier-or-higher pickaxe breaking for the legacy Auto Cobble Nether Gens.
- Netherite Pickaxe + Silk Touch collection of vanilla spawners with mob type preservation and non-operator placement.
- One-stage restoration of Chipped and Damaged Anvils.
- Smart Spawner virtual loot and experience production, mob blacklist, bounded loot rolls, stacking, portable contents, paginated storage, filtering, automation extraction, and client mob preview.
- All Auto Generators no longer use durability or generator repair; the obsolete Netherite Auto Cobble Nether Gens durability upgrade was removed.
- All Auto Generators use a low hardness value; the legacy generators use hardness 1.5 and blast resistance 6.
- Original NexGens industrial GUI textures are registered for the Power Core, generator dashboard/storage, and Smart Spawner main/storage screens.
- Machine settings are loaded from `config/nexgens/machines.properties`; missing keys are appended without overwriting existing edits and values are validated.

## Build and compatibility status

- The source tree contains NeoForge profiles for Minecraft 1.21.1 and 1.21.11.
- The source tree does not contain a Fabric module or Fabric artifacts.
- Latest source validation: 374 checks passed and 0 failed. Common Java production sources compile with Java 21.
- GUI model/resource references were checked for missing textures and missing block models; none were found.
- A fresh NeoForge build could not be run in this environment because `services.gradle.org` failed DNS resolution. The latest source revision has not been compiled into NeoForge JARs yet.
- No current-revision in-game tests have been completed. The previous user-supplied build logs apply to earlier V6/V7/V8 revisions, not this source revision.

## Project input limitation

- The supplied 0.0.2.1 source archive did not contain an identifiable economy module/source. No economy implementation was available to preserve or update.
