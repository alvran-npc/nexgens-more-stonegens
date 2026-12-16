# Implementation Status

- The existing specialized Auto Generators and legacy Auto Cobble Nether Gens remain in the project, including their production logic, GUI, storage, hopper extraction, modes, owner/access rules, and recipes.
- Implemented for 0.0.3: Iron-tier-or-higher pickaxe breaking for the legacy generator, Netherite Silk Touch spawner collection and re-placement with mob type preserved, and staged anvil restoration.
- New feature settings are loaded from `config/nexgens/features.properties`; missing keys are appended without overwriting user settings and invalid values fall back to safe defaults.
- NeoForge is the only loader present in this source tree. No Fabric module or Fabric artifacts were supplied.
- The supplied source archive contains no identifiable economy module/source. No economy implementation was removed or rewritten as part of this update.
- NeoForge compatibility profiles are configured for Minecraft 1.21.1 and 1.21.11, but neither 0.0.3 target has been confirmed by a full Gradle build or in-game testing in this environment.
- Power Core/Linker, durability and repair, Netherite Auto Cobble Nether Gens, generator overheating, Smart Spawner, and the associated recipes and GUIs remain unimplemented.
