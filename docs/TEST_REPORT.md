# Test Report

## NexGens 0.0.3 source validation

- `sh scripts/verify-source.sh`: passed 309 source, profile, configuration, recipe, resource, documentation, and release-structure checks.
- Common Java production sources compile with Java 21 through the source-verification script.
- A Java 21 smoke test passed for feature-setting defaults, English comments, config migration without overwriting user values, invalid-value fallbacks, and Iron-tier pickaxe break rules.
- `scripts/verify-artifacts.sh` shell syntax check passed.
- Artifact-verification logic passed against synthetic test JARs for the 1.21.1 and 1.21.11 resource/class-entry lists. These were test archives, not compiled mod JARs.

## NeoForge build status

- An actual Gradle build was attempted with `-Pmc_profile=mc1_21_1 :common:test :neoforge:build`.
- The build did not reach project compilation because the environment could not resolve `services.gradle.org` while downloading Gradle 9.2.1.
- The Minecraft 1.21.11 Gradle build has not been verified in this environment.
- No NeoForge JAR was produced or verified here. No in-game tests were run.

## Implemented in this source update

- The legacy Auto Cobble Nether Gens break rule now accepts Iron, Diamond, and Netherite Pickaxes; the existing Creative/operator bypass remains.
- Vanilla spawners can be collected using a Netherite Pickaxe with Silk Touch. The mob type is stored on the vanilla spawner item, displayed in its tooltip, and reapplied when the item is placed by a non-operator. Unknown mob IDs fall back to Pig with a warning.
- Chipped and Damaged Anvils can be restored one stage per interaction using a configurable item and item count. Facing is preserved; Creative players do not consume repair items.
- Feature settings are added to `config/nexgens/features.properties`, missing keys are appended without replacing existing edits, and values are validated.

## Not implemented in this source update

- Power Core and Power Linker, demand-driven generator power, link persistence, and linked-generator GUI/status changes.
- Auto Generator durability, repair item workflow, Netherite Auto Cobble Nether Gens smithing upgrade, and overheating.
- Smart Spawner block/item, virtual loot and experience production, stacking, storage GUI, filtering, automation extraction, and custom mob renderer.
- Fabric loader module and Fabric artifacts.
- Economy modules mentioned in the update brief were not present in the supplied 0.0.2.1 source archive, so no economy code was available to preserve or update.

Configured NeoForge profiles are not considered verified until their exact JARs compile and pass in-game testing.
