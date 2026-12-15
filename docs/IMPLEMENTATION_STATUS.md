# Implementation Status

- Shared Auto Generator logic, rarity-based intervals, Netherite output pool, and retained Auto Cobble Nether Gens are included.
- NeoForge is the only supported loader.
- The single `main` source tree currently targets exactly Minecraft 1.21.1 and 1.21.11.
- Version-specific item capability adapters bridge the legacy `IItemHandler` API in 1.21.1 and the `ResourceHandler<ItemResource>` capability API in 1.21.11.
- Source validation and common Java compilation can be run locally without downloading Minecraft artifacts.
- Netherite counted crafting recipe fix is included for both profiles: exact stack-count checks, proper extra-item consumption through the crafting container, and Mojang-mapped vanilla Mixin targets configured with `remap = false` to avoid missing legacy SRG mappings in the NeoForge annotation processor.
- The 1.21.11 mod metadata version ranges now expand from the selected build profile.
- Full NeoForge compilation and in-game recipe testing must be verified by the two-profile build matrix. Do not mark an exact version verified until its job succeeds.
