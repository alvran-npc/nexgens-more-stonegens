#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
VERSION=$(awk -F= '/^mod_version=/ {print $2; exit}' "$ROOT/gradle.properties")
ZIP_FILE=${1:-"$ROOT/release-package/NexGens-${VERSION}-MC1.21.1-and-1.21.11-NeoForge.zip"}
if [ ! -f "$ZIP_FILE" ]; then
    echo "Missing release ZIP: $ZIP_FILE" >&2
    exit 1
fi
TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM
unzip -q "$ZIP_FILE" -d "$TMP_DIR"
expected_count=2
actual_count=$(find "$TMP_DIR" -mindepth 1 -maxdepth 1 -type d -name 'Minecraft-*' | wc -l | tr -d ' ')
if [ "$actual_count" -ne "$expected_count" ]; then
    echo "Expected exactly $expected_count Minecraft version folders (1.21.1 and 1.21.11), found $actual_count" >&2
    exit 1
fi
for version in 1.21.1 1.21.11; do
    folder="$TMP_DIR/Minecraft-$version"
    expected="NexGens-${VERSION}-MC${version}-NeoForge.jar"
    if [ ! -d "$folder" ]; then
        echo "Missing version folder: Minecraft-$version" >&2
        exit 1
    fi
    count=$(find "$folder" -maxdepth 1 -type f -name '*.jar' | wc -l | tr -d ' ')
    if [ "$count" -ne 1 ] || [ ! -f "$folder/$expected" ]; then
        echo "Expected exactly $expected in Minecraft-$version (found $count JARs)" >&2
        exit 1
    fi
done
extra=$(find "$TMP_DIR" -mindepth 1 -maxdepth 1 ! -type d | wc -l | tr -d ' ')
if [ "$extra" -ne 0 ]; then
    echo "Unexpected files at release ZIP root" >&2
    exit 1
fi
echo "PASS: release ZIP contains exactly Minecraft 1.21.1 and 1.21.11 folders, one NeoForge JAR each"
