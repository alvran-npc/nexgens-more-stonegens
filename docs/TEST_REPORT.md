# Test Report

## NexGens 0.0.3 source validation

- `sh scripts/verify-source.sh`: passed 320 source, profile, configuration, recipe, resource, documentation, and release-structure checks.
- Common Java production sources compile with Java 21 through the source-verification script.
- A Java 21 smoke test passed for feature-setting defaults, English comments, config migration without overwriting user values, invalid-value fallbacks, and Iron-tier pickaxe break rules.
- `scripts/verify-artifacts.sh` shell syntax check passed.
- Artifact-verification logic passed against synthetic test JARs for both profiles. The test archives included `nexgens-neoforge.refmap.json` at the JAR root, matching the mixin config reference. These were test archives, not compiled mod JARs.

## NeoForge build status

- The supplied CI logs showed NeoForge compilation failures in the shared spawner-placement handler: `EntityPlaceEvent#getLevel()` is a `LevelAccessor`, `sendBlockUpdated` belongs to `Level`, and `InteractionResult.sidedSuccess` was removed from the 1.21.11 API.
- The source accepts `LevelAccessor` for logical-side checks, narrows the live placement level to `Level` before sending the block update, and selects the correct interaction result through per-version adapters.
- The supplied 1.21.11 CI log then identified two additional adapter errors: `CompoundTag#getString` was called with an unsupported fallback argument, and `BuiltInRegistries.ITEM#get` returns `Optional<Reference<Item>>` in that profile.
- The 1.21.11 spawner-data adapter now handles the `Optional<String>` returned by `CompoundTag#getString`, applying the Pig fallback when the value is missing or blank.
- The 1.21.11 item lookup adapter now unwraps the optional registry reference and falls back to `Items.AIR` when the ID is invalid or unregistered.
- The Mixin refmap is now staged by a task that runs after `compileJava`, checks that the annotation processor produced it, and places it at the JAR root where `nexgens-neoforge.mixins.json` expects it.
- After applying these fixes, `sh scripts/verify-source.sh` passed 320 checks and common Java production sources compiled with Java 21.
- The latest local Gradle build could not be completed because this environment could not resolve `services.gradle.org`; it did not reach Minecraft compilation. The user-provided CI logs are the authoritative build diagnostics.
- Neither NeoForge JAR has been compiled or verified after the latest fix. No in-game tests were run.

## Implemented in this source update

- The legacy Auto Cobble Nether Gens break rule now accepts Iron, Diamond, and Netherite Pickaxes; the existing Creative/operator bypass remains.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The mob type is stored on the vanilla spawner item, displayed in its tooltip, and reapplied when the item is placed by a non-operator. Unknown mob IDs fall back to Pig with a warning.
- Chipped and Damaged Anvils can be restored one stage per interaction using a configurable item and item count. Facing is preserved; Creative players do not consume repair items.
- Feature settings are added to `config/nexgens/features.properties`, missing keys are appended without replacing existing edits, and values are validated.
- Version-specific interaction-result adapters preserve the prior client/server behavior while using the appropriate 1.21.1 and 1.21.11 APIs.

## Not implemented in this source update

- Power Core and Power Linker, demand-driven generator power, link persistence, and linked-generator GUI/status changes.
- Auto Generator durability, repair item workflow, Netherite Auto Cobble Nether Gens smithing upgrade, and overheating.
- Smart Spawner block/item, virtual loot and experience production, stacking, storage GUI, filtering, automation extraction, and custom mob renderer.
- Fabric loader module and Fabric artifacts.
- Economy modules mentioned in the update brief were not present in the supplied 0.0.2.1 source archive, so no economy code was available to preserve or update.

Configured NeoForge profiles are not considered verified until their exact JARs compile and pass in-game testing.
