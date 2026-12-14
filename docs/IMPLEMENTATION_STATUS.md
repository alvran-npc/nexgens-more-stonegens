# Implementation Status

- Shared Auto Generator logic, rarity-based intervals, Netherite output pool, and retained Auto Cobble Nether Gens are included.
- NeoForge is the only supported loader.
- Exact Minecraft profiles 1.21.1–1.21.11 are configured on the single `main` source tree.
- Source validation and common Java compilation can be run locally without downloading Minecraft artifacts.
- Full NeoForge compilation must be verified by the profile build matrix. Do not mark an exact version verified until its job succeeds.
