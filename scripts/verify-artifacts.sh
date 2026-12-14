#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
TARGET=${1:-all}
PROFILE=${2:-$(awk -F= '/^mc_profile=/ {print $2; exit}' "$ROOT/gradle.properties")}
PROFILE_FILE="$ROOT/build-profiles/$PROFILE.properties"

if [ "$TARGET" != "all" ] && [ "$TARGET" != "fabric" ] && [ "$TARGET" != "neoforge" ]; then
    echo "Usage: $0 [fabric|neoforge|all] [mc1_21_x]" >&2
    exit 2
fi
if [ ! -f "$PROFILE_FILE" ]; then
    echo "Unknown Minecraft profile: $PROFILE" >&2
    exit 2
fi
MC_VERSION=$(awk -F= '/^minecraft_version=/ {print $2; exit}' "$PROFILE_FILE")
if [ -z "$MC_VERSION" ]; then
    echo "Minecraft profile has no minecraft_version: $PROFILE_FILE" >&2
    exit 2
fi

verify_common_contents() {
    jar_file=$1
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/GeneratorDecisionEngine.class$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/AutoGeneratorType.class$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/common/ResourceDropResolver.class$'
    for name in stone coal iron copper gold diamond emerald lapis amethyst netherite; do
        jar tf "$jar_file" | grep -q "^assets/nexgens/models/block/${name}_auto_generator.json$"
        jar tf "$jar_file" | grep -q "^assets/nexgens/models/item/${name}_auto_generator.json$"
        jar tf "$jar_file" | grep -q "^assets/nexgens/items/${name}_auto_generator.json$"
        jar tf "$jar_file" | grep -q "^data/nexgens/recipe/${name}_auto_generator.json$"
    done
    if jar tf "$jar_file" | grep -Eiq '(^|/)(economy|sell|sellwand)(/|[^/]*\.class$)|Sellwand|NexGensSell|EconomySavedData'; then
        echo "Unexpected economy/selling classes found in $jar_file" >&2
        return 1
    fi
}

verify_fabric() {
    jar_file="$ROOT/fabric/build/libs/nexgens-fabric-${VERSION}+mc${MC_VERSION}.jar"
    [ -f "$jar_file" ] || { echo "Missing expected Fabric artifact: $jar_file" >&2; return 1; }
    verify_common_contents "$jar_file"
    jar tf "$jar_file" | grep -q '^fabric\.mod\.json$'
    jar tf "$jar_file" | grep -q '^nexgens\.mixins\.json$'
    jar tf "$jar_file" | grep -q '^nexgens\.refmap\.json$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/fabric/mixin/CrafterBlockMixin.class$'
    echo "PASS: Fabric artifact verified for Minecraft $MC_VERSION: $jar_file"
}

verify_neoforge() {
    jar_file="$ROOT/neoforge/build/libs/nexgens-neoforge-${VERSION}+mc${MC_VERSION}.jar"
    [ -f "$jar_file" ] || { echo "Missing expected NeoForge artifact: $jar_file" >&2; return 1; }
    verify_common_contents "$jar_file"
    jar tf "$jar_file" | grep -q '^META-INF/neoforge\.mods\.toml$'
    jar tf "$jar_file" | grep -q '^nexgens-neoforge\.mixins\.json$'
    jar tf "$jar_file" | grep -q '^nexgens-neoforge\.refmap\.json$'
    jar tf "$jar_file" | grep -q '^dev/nexgens/neoforge/mixin/CrafterBlockMixin.class$'
    echo "PASS: NeoForge artifact verified for Minecraft $MC_VERSION: $jar_file"
}

case "$TARGET" in
    fabric) verify_fabric ;;
    neoforge) verify_neoforge ;;
    all) verify_fabric; verify_neoforge ;;
esac
