#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)

# Repair executable mode even when Git/ZIP upload restored the wrapper as mode 100644.
chmod +x "$ROOT/gradlew"
TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM

sh "$ROOT/scripts/clean-stale-version-files.sh"
python "$ROOT/scripts/validate-project.py"
# The removed Netherite Auto Cobble variant must never survive an in-place source update.
for band in mc1_21_1 mc1_21_11; do
    stale_recipe="$ROOT/neoforge/src/compat/$band/resources/data/nexgens/recipe/netherite_auto_cobble_nether_gens.json"
    if [ -e "$stale_recipe" ]; then
        echo "FAIL: obsolete Netherite Auto Cobble recipe remains in $band" >&2
        exit 1
    fi
done
stale_item="$ROOT/neoforge/src/compat/mc1_21_11/resources/assets/nexgens/items/netherite_auto_cobble_nether_gens.json"
if [ -e "$stale_item" ]; then
    echo "FAIL: obsolete Netherite Auto Cobble client item remains in 1.21.11" >&2
    exit 1
fi
echo "PASS: obsolete Netherite Auto Cobble recipes and client item are removed from upgraded source trees"

# Compile the loader-independent logic without downloading Gradle or Minecraft artifacts.
find "$ROOT/common/src/main/java" -name '*.java' -print > "$TMP_DIR/common-sources.txt"
if [ ! -s "$TMP_DIR/common-sources.txt" ]; then
    echo "No common Java sources found." >&2
    exit 1
fi
javac --release 21 -encoding UTF-8 -d "$TMP_DIR/classes" @"$TMP_DIR/common-sources.txt"
echo "PASS: common Java sources compile with Java 21"

sh -n "$ROOT/scripts/verify-artifacts.sh"
echo "PASS: artifact verification script syntax"


# V9 compatibility and GUI regression guards: keep APIs behind the correct version adapters.
    file=$1
    pattern=$2
    description=$3
    if grep -Fq "$pattern" "$file"; then
        echo "PASS: $description"
    else
        echo "FAIL: $description" >&2
        exit 1
    fi
}
    file=$1
    pattern=$2
    description=$3
    if grep -Fq "$pattern" "$file"; then
        echo "FAIL: $description" >&2
        exit 1
    else
        echo "PASS: $description"
    fi
}
MAIN="$ROOT/neoforge/src/main/java/dev/nexgens/neoforge"
V1211="$ROOT/neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge"
V1211_CLIENT="$V1211/client"
V1211_LEVEL="$V1211/NexGensLevel.java"
V1211_GENERATOR="$V1211/NexGensGeneratorItemData.java"
V1211_SMART="$V1211/NexGensSmartSpawnerItemData.java"
V1211_SPAWNER="$V1211/NexGensSpawnerItemData.java"
V1211_LOOT="$V1211/NexGensSmartSpawnerLoot.java"
V1211_RENDERER="$V1211_CLIENT/NexGensSmartSpawnerRenderer.java"


# V9 custom GUI and menu wiring guards.
