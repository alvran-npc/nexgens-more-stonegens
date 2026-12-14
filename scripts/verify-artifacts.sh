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
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/AutoGeneratorType.class$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/ResourceDropResolver.class$'
    for name in stone coal iron copper gold diamond emerald lapis amethyst netherite; do
        jar tf "$jar_file" | grep -q "^assets/nexgens/models/block/${name}_auto_generator.json$"
        jar tf "$jar_file" | grep -q "^assets/nexgens/models/item/${name}_auto_generator.json$"
        jar tf "$jar_file" | grep -q "^data/nexgens/recipe/${name}_auto_generator.json$"
    done
    jar tf "$jar_file" | grep -q '^data/nexgens/recipe/netherite_auto_generator.json$'
    if jar tf "$jar_file" | grep -Eiq '(^|/)(economy|sell|sellwand)(/|[^/]*\.class$)|Sellwand|NexGensSell|EconomySavedData'; then
        echo "Unexpected economy/selling classes found in $jar_file" >&2
        return 1
    fi
}

verify_loader_metadata() {
    jar_file=$1
    expected=$2
    jar tf "$jar_file" | grep -q "$expected"
}

verify_common_contents "$FABRIC"
verify_common_contents "$NEOFORGE"
verify_loader_metadata "$FABRIC" '^fabric\.mod\.json$'
verify_loader_metadata "$FABRIC" '^nexgens\.mixins\.json$'
verify_loader_metadata "$FABRIC" '^nexgens\.refmap\.json$'
verify_loader_metadata "$FABRIC" '^dev/nexgens/fabric/mixin/CrafterBlockMixin.class$'
verify_loader_metadata "$NEOFORGE" '^META-INF/neoforge\.mods\.toml$'
verify_loader_metadata "$NEOFORGE" '^nexgens-neoforge\.mixins\.json$'
verify_loader_metadata "$NEOFORGE" '^nexgens-neoforge\.refmap\.json$'
verify_loader_metadata "$NEOFORGE" '^dev/nexgens/neoforge/mixin/CrafterBlockMixin.class$'

echo "NexGens ${VERSION} artifacts verified for configured Minecraft ${MC_VERSION}:"
echo " - $FABRIC"
echo " - $NEOFORGE"
