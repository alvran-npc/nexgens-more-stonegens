# Test Report

## Netherite Auto Generator recipe fix

- Both supported compatibility adapters validate the exact 3x3 layout: three Tinted Glass, four Netherite Blocks in each of the two `F` slots, two Diamond Auto Generators in the center `O` slot, and three Obsidian.
- Minecraft 1.21.1 now supplies a non-empty ingredient list for the custom recipe.
- Minecraft 1.21.11 explicitly marks the stack-count recipe as not auto-placeable because ordinary recipe placement cannot express the extra stack quantities.
- The extra six Netherite Blocks and one Diamond Auto Generator are removed through `CraftingContainer.removeItem`, allowing inventory change notifications and synchronization.
- Vanilla-target Mixin annotations (`ResultSlot.onTake` and `CrafterBlock.getPotentialResults`) explicitly use `remap = false`, because NeoForge ModDev compiles/runs against Mojang-mapped names while the bundled legacy Mixin AP only advertises SRG/Notch obfuscation services. This prevents the annotation processor from failing on unavailable legacy mapping entries.
- NeoForge and Minecraft dependency ranges in `neoforge.mods.toml` expand from the selected build profile, so the 1.21.11 JAR is not declared as 1.21.1-only.

## Validation

`sh scripts/verify-source.sh` passes 223 source/profile/recipe checks, compiles all shared Java sources with Java 21, and validates the artifact verification script syntax.

The updated source validation passes after the Mixin remapping change. A full NeoForge Gradle build and in-game crafting test have not been completed in this environment: the Gradle 9.2.1 distribution download is blocked because `services.gradle.org` cannot be resolved. CI must confirm that the annotation-processor errors are gone before either JAR or the in-game recipe is considered verified.
