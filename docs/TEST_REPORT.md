# Test Report

## NexGens 0.0.3 source validation — latest source revision

- `sh scripts/verify-source.sh`: the project validator reported 374 passed checks and 0 failed checks.
- The same script then ran focused compatibility and custom-GUI regression guards; all passed.
- Common Java production sources compile with Java 21 through the source-verification script.
- Artifact-verification shell syntax passed.
- Artifact-verification logic has previously been exercised against synthetic test JARs. Those archives are not compiled mod JARs.

## Corrections applied after the latest supplied CI logs

### Minecraft 1.21.1 diagnostics

- `AutoGenBlockEntityCore` now imports the shared `NexGensMachineSettings` type used by the generator core.
- Smart Spawner item-lore construction explicitly uses `Component`, avoiding `List<MutableComponent>` inference where `List<Component>` is required.

### Minecraft 1.21.11 diagnostics

- Dimension identifiers are read through the per-version `NexGensLevel.dimensionId` adapter: 1.21.1 uses `ResourceKey.location()`, while 1.21.11 uses `ResourceKey.identifier()`.
- Shared code no longer calls `ServerPlayer.serverLevel()` or the old `GameProfile.getName()` accessor; it uses the cross-version entity-level and player-name components.
- Portable generator and Smart Spawner items read `TypedEntityData` through `copyTagWithoutId()`.
- Vanilla spawner items store their block-entity payload as `TypedEntityData.of(BlockEntityType.MOB_SPAWNER, ...)`, rather than the old `CustomData` component type. Legacy NexGens mob IDs are still read once during migration before the item is normalized.
- The Smart Spawner loot adapter imports the 1.21.11 `EntitySpawnReason` enum.
- The 1.21.11 block-entity renderer uses the record accessor `BlockEntityRendererProvider.Context.entityRenderer()`.
- Both fuel adapters reject every item except Coal; Coal is consumed on demand and has no container remainder.

## Build and runtime verification status

- A fresh local NeoForge build could not start because this environment could not resolve `services.gradle.org` while downloading Gradle 9.2.1 (`curl: (6) Could not resolve host`).
- Neither NeoForge JAR has been confirmed to compile after the latest V9 source changes. Run the exact `:common:test :neoforge:build` task for both configured profiles in GitHub Actions.
- No in-game testing has been performed for this source revision.
- Deprecated `IItemHandler` API warnings remain in the shared generator output path; they were warnings, not the compilation errors in the supplied logs.

## Implemented in source

- The legacy Auto Cobble Nether Gens break rule accepts Iron, Diamond, and Netherite Pickaxes; the existing Creative/operator bypass remains.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The dropped item remains `minecraft:spawner`, keeps its mob type, removes legacy duplicate Mob Type tooltip data, and can be placed by a non-operator. Unknown mob IDs fall back to Pig with a warning.
- Chipped and Damaged Anvils can be restored one stage per interaction using a configurable item and item count. Facing is preserved; Creative players do not consume repair items.
- Power Core and Power Linker source includes coal-only demand-driven fuel conversion, link validation/persistence, and generator power requests.
- Power Core, generator dashboard/storage, and Smart Spawner main/storage screens use original textured industrial backgrounds on both compatibility profiles.
- Smart Spawner source includes virtual loot/experience production, roll caps, stack count, portable contents, paginated storage, filtering, automation extraction, and client-side mob rendering.
- Auto Generator hardness is lower than obsidian; the source validation checks the configured value for both profiles.
- Machine settings are loaded from the common settings loader; absent keys are appended and existing user values are preserved.

## Known project limitations

- This source tree contains NeoForge only. No Fabric module or Fabric artifact is included.
- The supplied 0.0.2.1 source archive did not contain an identifiable economy module; no economy implementation was available to preserve or update.
- Configured NeoForge profiles target Minecraft 1.21.1 and 1.21.11, but are not considered verified support until their exact JARs compile, pass artifact verification, and receive in-game testing.
