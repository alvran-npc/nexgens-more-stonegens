#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM

# Give a direct, actionable message when an older extracted project still contains
# the pre-overlay recipe implementations. Do not delete user files automatically.
for loader in fabric neoforge; do
    obsolete="$ROOT/$loader/src/main/java/dev/nexgens/$loader/recipe/NetheriteAutoGeneratorRecipe.java"
    if [ -f "$obsolete" ]; then
        echo "FAIL: stale version-sensitive recipe source found: ${obsolete#"$ROOT"/}" >&2
        echo "Remove that stale file or extract the latest ZIP into a new, empty folder." >&2
        exit 1
    fi
done

python "$ROOT/scripts/validate-project.py"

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
