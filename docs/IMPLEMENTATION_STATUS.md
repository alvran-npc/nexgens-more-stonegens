# Implementation Status

- Shared Auto Generator logic, rarity-based intervals, Netherite output pool, and retained Auto Cobble Nether Gens are included.
- NeoForge is the only supported loader.
- The single `main` source tree currently targets exactly Minecraft 1.21.1 and 1.21.11.
- Version-specific item capability adapters bridge the legacy `IItemHandler` API in 1.21.1 and the `ResourceHandler<ItemResource>` capability API in 1.21.11.
- Source validation and common Java compilation can be run locally without downloading Minecraft artifacts.
- Full NeoForge compilation must be verified by the two-profile build matrix. Do not mark an exact version verified until its job succeeds.
