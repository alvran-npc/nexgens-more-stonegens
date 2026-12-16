#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)

# Repair executable mode even when Git/ZIP upload restored the wrapper as mode 100644.
chmod +x "$ROOT/gradlew"
TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM

sh "$ROOT/scripts/clean-stale-version-files.sh"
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
