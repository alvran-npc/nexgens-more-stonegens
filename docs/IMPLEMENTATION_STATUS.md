# Implementation Status

## Implemented in source for 0.0.3

- Existing specialized Auto Generators and legacy Auto Cobble Nether Gens are retained, including production logic, GUI, storage, hopper extraction, modes, owner/access rules, and existing recipes.
- Power Core with demand-driven fuel conversion, power buffering, hopper fuel insertion, and persisted core state.
- Power Linker with selection, linking, replacement, removal, distance/dimension checks, and persisted generator links.
- Generator durability, portable durability data, repair-item handling, overheating, cooldown, and passive cooling.
- Netherite Auto Cobble Nether Gens smithing upgrade with preserved portable generator data and durability immunity.
- Iron-tier-or-higher pickaxe breaking for the legacy Auto Cobble Nether Gens.
- Netherite Pickaxe + Silk Touch collection of vanilla spawners with mob type preservation and non-operator placement.
- One-stage restoration of Chipped and Damaged Anvils.
- Smart Spawner virtual loot and experience production, mob blacklist, bounded loot rolls, stacking, portable contents, paginated storage, filtering, automation extraction, and client mob preview.
- Machine settings are loaded from `config/nexgens/machines.properties`; missing keys are appended without overwriting existing edits and values are validated.
- Auto Generator hardness has been reduced below obsidian.

## Build and compatibility status

- The source tree contains NeoForge profiles for Minecraft 1.21.1 and 1.21.11.
- The source tree does not contain a Fabric module or Fabric artifacts.
- Latest source validation: the project validator reports 367 passed checks and 0 failed checks; 16 additional V8 API-regression guards also pass. Common Java production sources compile with Java 21.
- The latest user-supplied NeoForge logs exposed version API issues around dimension identifiers, TypedEntityData, player level access, renderer context accessors, spawn reason imports, and shared settings/lore typing. Source corrections and focused regression guards for those diagnostics are included in this revision, but a fresh NeoForge build after those corrections has not yet been confirmed.
- No current-version in-game tests have been completed.

## Project input limitation

- The supplied 0.0.2.1 source archive did not contain an identifiable economy module/source. No economy implementation was available to preserve or update.
