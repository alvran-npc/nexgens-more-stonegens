#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
MAIN_JAVA="$ROOT/neoforge/src/main/java/dev/nexgens/neoforge"
MAIN_RES="$ROOT/neoforge/src/main/resources"

# These classes now live only in the selected src/compat/<band> overlay.
# Remove them if a new source ZIP was extracted over an older project folder.
for relative in \
    AutoGenBlock.java \
    AutoGenBlockEntity.java \
    AutoGenBlockEntityTypeFactory.java \
    AutoGenBlockItem.java \
    NexGensIds.java \
    NexGensLevel.java \
    NexGensPermissions.java \
    NexGensRegistrations.java \
    client/NexGensNeoForgeClient.java \
    mixin/CrafterBlockMixin.java \
    mixin/CraftingResultSlotMixin.java \
    mixin/NetheriteCraftingMenuMixin.java
do
    target="$MAIN_JAVA/$relative"
    if [ -f "$target" ]; then
        echo "Removing stale version-specific source: ${target#"$ROOT/"}"
        rm -f "$target"
    fi
done

# Remove the retired custom Netherite recipe class from both old compatibility overlays.
# The recipe now uses the vanilla minecraft:crafting_shaped serializer.
for band in mc1_21_1 mc1_21_11; do
    target="$ROOT/neoforge/src/compat/$band/java/dev/nexgens/neoforge/recipe/NetheriteAutoGeneratorRecipe.java"
    if [ -f "$target" ]; then
        echo "Removing obsolete Netherite recipe source: ${target#"$ROOT/"}"
        rm -f "$target"
    fi
done

# The glass render layer is now declared in model JSON; remove obsolete client hooks
# from earlier source ZIPs so stale classes cannot re-enter compilation.
for band in mc1_21_1 mc1_21_11; do
    for relative in \
        client/NexGensNeoForgeClient.java \
        mixin/ItemBlockRenderTypesAccessor.java
    do
        target="$ROOT/neoforge/src/compat/$band/java/dev/nexgens/neoforge/$relative"
        if [ -f "$target" ]; then
            echo "Removing obsolete render-layer adapter: ${target#"$ROOT/"}"
            rm -f "$target"
        fi
    done
done

# The infinite-durability Netherite Auto Cobble Nether Gens variant was retired.
# Remove its recipe and modern client-item definition when a source archive is
# extracted over an older checkout; otherwise exact resource-set validation fails.
for band in mc1_21_1 mc1_21_11; do
    target="$ROOT/neoforge/src/compat/$band/resources/data/nexgens/recipe/netherite_auto_cobble_nether_gens.json"
    if [ -f "$target" ]; then
        echo "Removing obsolete Netherite Auto Cobble recipe: ${target#"$ROOT/"}"
        rm -f "$target"
    fi
done
modern_item="$ROOT/neoforge/src/compat/mc1_21_11/resources/assets/nexgens/items/netherite_auto_cobble_nether_gens.json"
if [ -f "$modern_item" ]; then
    echo "Removing obsolete Netherite Auto Cobble client item: ${modern_item#"$ROOT/"}"
    rm -f "$modern_item"
fi

# Recipe JSON and mixin configs are version-specific resources and live in overlays.
if [ -d "$MAIN_RES/data/nexgens/recipe" ]; then
    echo "Removing stale main recipe resource directory."
    rm -rf "$MAIN_RES/data/nexgens/recipe"
fi
if [ -f "$MAIN_RES/nexgens-neoforge.mixins.json" ]; then
    echo "Removing stale main Mixin config."
    rm -f "$MAIN_RES/nexgens-neoforge.mixins.json"
fi
