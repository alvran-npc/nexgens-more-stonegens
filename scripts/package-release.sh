#!/usr/bin/env bash
set -euo pipefail
ARTIFACTS_DIR="${1:-build-artifacts}"
OUTPUT_DIR="${2:-release-package}"
STAGING="$OUTPUT_DIR/staging"
VERSION="$(grep '^mod_version=' gradle.properties | cut -d= -f2-)"
ZIP="$OUTPUT_DIR/NexGens-${VERSION}-MC1.21.1-and-1.21.11-NeoForge.zip"
rm -rf "$STAGING"
mkdir -p "$STAGING"
for profile in build-profiles/mc1_21_1.properties build-profiles/mc1_21_11.properties; do
  name="$(basename "$profile" .properties)"
  mc="$(grep '^minecraft_version=' "$profile" | cut -d= -f2-)"
  artifact_dir="$ARTIFACTS_DIR/jar-$name"
  expected="NexGens-${VERSION}-MC${mc}-NeoForge.jar"
  matches="$(find "$artifact_dir" -maxdepth 3 -type f -name "$expected" -print 2>/dev/null || true)"
  count="$(printf '%s\n' "$matches" | awk 'NF {n++} END {print n+0}')"
  if [[ "$count" -ne 1 ]]; then
    echo "Expected exactly one compiled artifact named $expected for $mc ($name); found $count in $artifact_dir" >&2
    if [[ -n "$matches" ]]; then printf '%s\n' "$matches" >&2; fi
    exit 1
  fi
  jar="$matches"
  dest="$STAGING/Minecraft-$mc"
  mkdir -p "$dest"
  cp "$jar" "$dest/NexGens-${VERSION}-MC${mc}-NeoForge.jar"
done
mkdir -p "$OUTPUT_DIR"
rm -f "$ZIP"
(
  cd "$STAGING"
  zip -qr "../$(basename "$ZIP")" .
)
rm -rf "$STAGING"
echo "Created $ZIP"
