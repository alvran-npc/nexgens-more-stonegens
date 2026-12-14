#!/bin/sh
set -eu
ZIP_FILE=${1:-release-package/NexGens-0.0.2-BETA-MC1.21.1-1.21.11-NeoForge.zip}
if [ ! -f "$ZIP_FILE" ]; then
    echo "Missing release ZIP: $ZIP_FILE" >&2
    exit 1
fi
TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT HUP INT TERM
unzip -q "$ZIP_FILE" -d "$TMP_DIR"
expected_count=11
actual_count=$(find "$TMP_DIR" -mindepth 1 -maxdepth 1 -type d -name 'Minecraft-*' | wc -l | tr -d ' ')
if [ "$actual_count" -ne "$expected_count" ]; then
    echo "Expected $expected_count Minecraft version folders, found $actual_count" >&2
    exit 1
fi
for minor in $(seq 1 11); do
    version="1.21.$minor"
    folder="$TMP_DIR/Minecraft-$version"
    expected="NexGens-0.0.2-BETA-MC${version}-NeoForge.jar"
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
echo "PASS: release ZIP contains 11 version folders with one correctly named NeoForge JAR each"
