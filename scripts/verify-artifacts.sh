#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
MC_VERSION=$(awk -F= '/^minecraft_version=/ {print $2; exit}' "$ROOT/gradle.properties")
ARTIFACT="$ROOT/neoforge/build/libs/nexgens-neoforge-${VERSION}+mc${MC_VERSION}.jar"

if [ ! -f "$ARTIFACT" ]; then
    echo "Missing expected NeoForge artifact: $ARTIFACT" >&2
    exit 1
fi

CONTENTS=$(mktemp)
trap 'rm -f "$CONTENTS"' EXIT HUP INT TERM
jar tf "$ARTIFACT" > "$CONTENTS"

require_entry() {
    if ! grep -qx "$1" "$CONTENTS"; then
        echo "Missing expected JAR entry '$1' in $ARTIFACT" >&2
        exit 1
    fi
}

require_entry 'META-INF/neoforge.mods.toml'
require_entry 'nexgens-neoforge.mixins.json'
require_entry 'nexgens-neoforge.refmap.json'
require_entry 'dev/nexgens/neoforge/mixin/CraftingResultSlotMixin.class'
require_entry 'dev/nexgens/neoforge/mixin/CrafterBlockMixin.class'
require_entry 'dev/nexgens/common/GeneratorDecisionEngine.class'
require_entry 'dev/nexgens/common/AutoGeneratorType.class'
require_entry 'dev/nexgens/common/ResourceDropResolver.class'

for name in stone coal iron copper gold diamond emerald lapis amethyst netherite; do
    require_entry "assets/nexgens/models/block/${name}_auto_generator.json"
    require_entry "assets/nexgens/models/item/${name}_auto_generator.json"
    require_entry "data/nexgens/recipe/${name}_auto_generator.json"
done
require_entry 'assets/nexgens/blockstates/auto_cobble_nether_gens.json'
require_entry 'assets/nexgens/models/block/auto_cobble_nether_gens.json'
require_entry 'assets/nexgens/models/item/auto_cobble_nether_gens.json'
require_entry 'data/nexgens/recipe/auto_cobble_nether_gens.json'

if grep -Eiq '(^|/)(economy|sell|sellwand)(/|[^/]*\.class$)|Sellwand|NexGensSell|EconomySavedData' "$CONTENTS"; then
    echo "Unexpected economy/selling classes found in $ARTIFACT" >&2
    exit 1
fi

if grep -Eiq '(^|/)fabric\.mod\.json$|dev/nexgens/fabric/' "$CONTENTS"; then
    echo "Unexpected Fabric metadata/classes found in $ARTIFACT" >&2
    exit 1
fi

echo "NexGens ${VERSION} NeoForge artifact verified for Minecraft ${MC_VERSION}:"
echo " - $ARTIFACT"
