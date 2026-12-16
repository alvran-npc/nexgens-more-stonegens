# Test Report

## NexGens 0.0.3 source validation

- `sh scripts/verify-source.sh`: passed 355 source, profile, API-boundary, configuration, recipe, resource, documentation, and release-structure checks.
- Common Java production sources compile with Java 21 through the source-verification script.
- The source checks cover the 1.21.1 and 1.21.11 identifier adapters, machine settings imports, registry-holder unwrapping, the 1.21.11 renderer package, and automatic mod-event-bus inference for client renderer registration.
- `scripts/verify-artifacts.sh` shell syntax check passed.
- Artifact-verification logic has previously passed against synthetic test JARs. Those archives are not compiled mod JARs.

## Latest supplied CI diagnostics and source corrections

The user supplied two separate NeoForge CI logs:

- Minecraft 1.21.1: `NexGensMachineSettings` was not imported by the NeoForge entrypoint. The source now imports both `NexGensMachineSettings` and `NexGensMachineSettingsLoader` from the common module.
- Minecraft 1.21.11: `ResourceLocation` has been replaced by `Identifier`. Shared Smart Spawner code now delegates entity-ID parsing/validation to the selected compatibility adapter, and the 1.21.11 loot adapter uses `Identifier` and unwraps registry `Holder.Reference` values.
- Minecraft 1.21.11: `ModelFeatureRenderer` moved to `net.minecraft.client.renderer.feature`; the renderer import now uses that package.
- Minecraft 1.21.11: `EventBusSubscriber` no longer has the `bus` attribute. The client registration subscriber now relies on automatic mod-bus inference for `EntityRenderersEvent.RegisterRenderers`, which is a mod-bus event.

## Build and runtime verification status

- The latest local Gradle attempt could not start because this environment could not resolve `services.gradle.org` while downloading Gradle 9.2.1. This is an environment/network blocker, not a compile result.
- The latest user-provided CI diagnostics predate the source corrections above. Neither NeoForge JAR has been confirmed to compile after those corrections.
- No in-game testing has been performed for the current source package.
- Deprecated `IItemHandler` API warnings remain in the shared generator output path; they were warnings, not the reported compilation errors.

## Implemented in the source

- The legacy Auto Cobble Nether Gens break rule accepts Iron, Diamond, and Netherite Pickaxes; the existing Creative/operator bypass remains.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The dropped item remains `minecraft:spawner`, keeps its mob type, removes legacy duplicate Mob Type tooltip data, and can be placed by a non-operator. Unknown mob IDs fall back to Pig with a warning.
- Chipped and Damaged Anvils can be restored one stage per interaction using a configurable item and item count. Facing is preserved; Creative players do not consume repair items.
- Power Core and Power Linker source includes demand-driven fuel conversion, link validation/persistence, and generator power requests.
- Auto Generator source includes durability, repair, Netherite-tier durability immunity, heat, and overheat cooldown logic.
- Smart Spawner source includes virtual loot/experience production, roll caps, stack count, portable contents, paginated storage, filtering, automation extraction, and client-side mob rendering.
- Auto Generator hardness is lower than obsidian; the source validation checks the configured value for both profiles.
- Machine settings are loaded from the common settings loader; absent keys are appended and existing user values are preserved.

## Known project limitations

- This source tree contains NeoForge only. No Fabric module or Fabric artifact is included.
- The source archive supplied for this update did not contain an economy module; no economy code was available to preserve or update.
- Configured NeoForge profiles target Minecraft 1.21.1 and 1.21.11, but are not considered verified support until their exact JARs compile, pass artifact verification, and receive in-game testing.
