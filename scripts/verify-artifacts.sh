#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
PROFILE=${1:-$(awk -F= '/^mc_profile=/ {print $2; exit}' "$ROOT/gradle.properties")}
PROFILE_FILE="$ROOT/build-profiles/$PROFILE.properties"
if [ ! -f "$PROFILE_FILE" ]; then
    echo "FAIL: Unknown Minecraft profile: $PROFILE" >&2
    exit 2
fi
MC_VERSION=$(awk -F= '/^minecraft_version=/ {print $2; exit}' "$PROFILE_FILE")
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
JAR_FILE="$ROOT/neoforge/build/libs/NexGens-${VERSION}-MC${MC_VERSION}-NeoForge.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "FAIL: Missing expected NeoForge artifact: $JAR_FILE" >&2
    echo "Available JARs in neoforge/build/libs:" >&2
    if [ -d "$ROOT/neoforge/build/libs" ]; then
        find "$ROOT/neoforge/build/libs" -maxdepth 1 -type f -name '*.jar' -printf '  %f\n' >&2
    else
        echo "  (directory does not exist)" >&2
    fi
    exit 1
fi

TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM
ENTRY_LIST="$TMP_DIR/jar-entries.txt"
if ! jar tf "$JAR_FILE" > "$ENTRY_LIST"; then
    echo "FAIL: Could not read JAR archive: $JAR_FILE" >&2
    exit 1
fi

require_entry() {
    if ! grep -Fqx -- "$1" "$ENTRY_LIST"; then
        echo "FAIL: Missing JAR entry: $1" >&2
        exit 1
    fi
}

require_entry 'dev/nexgens/common/AutoGeneratorType.class'
require_entry 'dev/nexgens/common/AutoGeneratorBreakRules.class'
require_entry 'dev/nexgens/common/NexGensFeatureSettings.class'
require_entry 'dev/nexgens/common/NexGensFeatureSettingsLoader.class'
require_entry 'dev/nexgens/neoforge/NexGensNeoForge.class'
require_entry 'dev/nexgens/neoforge/AutoGenBlockEntityCore.class'
require_entry 'dev/nexgens/neoforge/NexGensSpawnerItemData.class'
require_entry 'dev/nexgens/neoforge/NexGensItems.class'
require_entry 'META-INF/neoforge.mods.toml'
require_entry 'nexgens-neoforge.mixins.json'
require_entry 'nexgens-neoforge.refmap.json'
require_entry 'assets/nexgens/lang/en_us.json'
require_entry 'dev/nexgens/neoforge/mixin/CrafterBlockMixin.class'
require_entry 'dev/nexgens/neoforge/mixin/NetheriteCraftingMenuMixin.class'

for name in stone coal iron copper gold diamond emerald lapis amethyst netherite; do
    require_entry "assets/nexgens/blockstates/${name}_auto_generator.json"
    require_entry "assets/nexgens/models/block/${name}_auto_generator.json"
    require_entry "assets/nexgens/models/item/${name}_auto_generator.json"
    require_entry "data/nexgens/recipe/${name}_auto_generator.json"
done
require_entry 'assets/nexgens/blockstates/auto_cobble_nether_gens.json'
require_entry 'assets/nexgens/models/block/auto_cobble_nether_gens.json'
require_entry 'assets/nexgens/models/item/auto_cobble_nether_gens.json'
require_entry 'data/nexgens/recipe/auto_cobble_nether_gens.json'

if [ "$PROFILE" = 'mc1_21_11' ]; then
    for name in auto_cobble_nether_gens stone_auto_generator coal_auto_generator iron_auto_generator copper_auto_generator gold_auto_generator diamond_auto_generator emerald_auto_generator lapis_auto_generator amethyst_auto_generator netherite_auto_generator; do
        require_entry "assets/nexgens/items/${name}.json"
    done
fi

if grep -Eiq '(^|/)(fabric\.mod\.json|dev/nexgens/fabric/)' "$ENTRY_LIST"; then
    echo "FAIL: Unexpected Fabric metadata/classes found in NeoForge-only artifact." >&2
    exit 1
fi
echo "PASS: NeoForge artifact verified for Minecraft $MC_VERSION: $JAR_FILE"
