# Test Report

## Netherite Auto Generator recipe fix

- Both supported compatibility adapters validate the exact 3x3 layout: three Tinted Glass, four Netherite Blocks in each of the two `F` slots, two Diamond Auto Generators in the center `O` slot, and three Obsidian.
- Minecraft 1.21.1 now supplies a non-empty ingredient list for the custom recipe.
- Minecraft 1.21.11 explicitly marks the stack-count recipe as not auto-placeable because ordinary recipe placement cannot express the extra stack quantities.
- The extra six Netherite Blocks and one Diamond Auto Generator are removed through `CraftingContainer.removeItem`, allowing inventory change notifications and synchronization.
- Vanilla Mixin targets use normal mapping/remapping rather than `remap = false`.
- NeoForge and Minecraft dependency ranges in `neoforge.mods.toml` expand from the selected build profile, so the 1.21.11 JAR is not declared as 1.21.1-only.

## Validation

`sh scripts/verify-source.sh` passes 223 source/profile/recipe checks, compiles all shared Java sources with Java 21, and validates the artifact verification script syntax.

A full NeoForge Gradle build and in-game crafting test have not been completed in this environment. The Gradle 9.2.1 distribution download is blocked because `services.gradle.org` cannot be resolved. Do not treat source validation as proof that either JAR or the in-game recipe has passed runtime testing.
