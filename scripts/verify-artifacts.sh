#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
PROFILE=${1:-$(awk -F= '/^mc_profile=/ {print $2; exit}' "$ROOT/gradle.properties")}
PROFILE_FILE="$ROOT/build-profiles/$PROFILE.properties"
if [ ! -f "$PROFILE_FILE" ]; then
    echo "Unknown Minecraft profile: $PROFILE" >&2
    exit 2
fi
MC_VERSION=$(awk -F= '/^minecraft_version=/ {print $2; exit}' "$PROFILE_FILE")
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
JAR_FILE="$ROOT/neoforge/build/libs/NexGens-${VERSION}-MC${MC_VERSION}-NeoForge.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "Missing expected NeoForge artifact: $JAR_FILE" >&2
    exit 1
fi

jar tf "$JAR_FILE" | grep -q '^dev/nexgens/common/AutoGeneratorType.class$'
jar tf "$JAR_FILE" | grep -q '^dev/nexgens/neoforge/NexGensNeoForge.class$'
jar tf "$JAR_FILE" | grep -q '^dev/nexgens/neoforge/AutoGenBlockEntityCore.class$'
jar tf "$JAR_FILE" | grep -q '^META-INF/neoforge.mods.toml$'
jar tf "$JAR_FILE" | grep -q '^nexgens-neoforge.mixins.json$'
jar tf "$JAR_FILE" | grep -q '^nexgens-neoforge.refmap.json$'
jar tf "$JAR_FILE" | grep -q '^dev/nexgens/neoforge/mixin/CrafterBlockMixin.class$'
for name in stone coal iron copper gold diamond emerald lapis amethyst netherite; do
    jar tf "$JAR_FILE" | grep -q "^assets/nexgens/models/block/${name}_auto_generator.json$"
    jar tf "$JAR_FILE" | grep -q "^data/nexgens/recipe/${name}_auto_generator.json$"
done
jar tf "$JAR_FILE" | grep -q '^data/nexgens/recipe/auto_cobble_nether_gens.json$'
if jar tf "$JAR_FILE" | grep -Eiq '(^|/)(fabric\.mod\.json|dev/nexgens/fabric/)'; then
    echo "Unexpected Fabric metadata/classes found in NeoForge-only artifact." >&2
    exit 1
fi
echo "PASS: NeoForge artifact verified for Minecraft $MC_VERSION: $JAR_FILE"
