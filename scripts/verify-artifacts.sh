#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
MC_VERSION=$(awk -F= '/^minecraft_version=/ {print $2; exit}' "$ROOT/gradle.properties")
FABRIC="$ROOT/fabric/build/libs/nexgens-fabric-${VERSION}+mc${MC_VERSION}.jar"
NEOFORGE="$ROOT/neoforge/build/libs/nexgens-neoforge-${VERSION}+mc${MC_VERSION}.jar"

for file in "$FABRIC" "$NEOFORGE"; do
    if [ ! -f "$file" ]; then
        echo "Missing expected artifact: $file" >&2
        exit 1
    fi
done

verify_common_contents() {
    jar_file=$1
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/GeneratorDecisionEngine.class$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/ResourceDropResolver.class$'
    jar tf "$jar_file" | grep -q '^assets/nexgens/models/block/auto_cobble_nether_gens.json$'
    jar tf "$jar_file" | grep -q '^data/nexgens/recipe/auto_cobble_nether_gens.json$'
    if jar tf "$jar_file" | grep -Eiq '(^|/)(economy|sell|sellwand)(/|[^/]*\.class$)|Sellwand|NexGensSell|EconomySavedData'; then
        echo "Unexpected economy/selling classes found in $jar_file" >&2
        return 1
    fi
}

verify_common_contents "$FABRIC"
verify_common_contents "$NEOFORGE"

echo "NexGens ${VERSION} artifacts verified:"
echo " - $FABRIC"
echo " - $NEOFORGE"
