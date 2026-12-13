#!/usr/bin/env sh
set -eu

MOD_VERSION=$(sed -n 's/^mod_version=//p' gradle.properties | head -n 1)
MINECRAFT_VERSION=$(sed -n 's/^minecraft_version=//p' gradle.properties | head -n 1)
if [ -z "$MOD_VERSION" ] || [ -z "$MINECRAFT_VERSION" ]; then
  echo "Could not read mod_version and minecraft_version from gradle.properties." >&2
  exit 1
fi

VERSION="${MOD_VERSION}+mc${MINECRAFT_VERSION}"
FABRIC="fabric/build/libs/nexgens-fabric-${VERSION}.jar"
NEOFORGE="neoforge/build/libs/nexgens-neoforge-${VERSION}.jar"

[ -f "$FABRIC" ] || { echo "Missing Fabric artifact: $FABRIC" >&2; exit 1; }
[ -f "$NEOFORGE" ] || { echo "Missing NeoForge artifact: $NEOFORGE" >&2; exit 1; }
jar tf "$FABRIC" | grep -q '^fabric.mod.json$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/common/OreRoller.class$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/common/economy/NexGensEconomyApi.class$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/common/sell/NexGensSellApi.class$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/fabric/FabricSell.class$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/fabric/EconomySavedData.class$'
jar tf "$FABRIC" | grep -q '^dev/nexgens/fabric/AutoGenBlockEntity.class$'
jar tf "$FABRIC" | grep -q '^nexgens.mixins.json$'
jar tf "$FABRIC" | grep -q '^data/nexgens/recipe/auto_cobble_nether_gens.json$'
jar tf "$NEOFORGE" | grep -q '^META-INF/neoforge.mods.toml$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/common/OreRoller.class$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/common/economy/NexGensEconomyApi.class$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/common/sell/NexGensSellApi.class$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/neoforge/NeoForgeSell.class$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/neoforge/EconomySavedData.class$'
jar tf "$NEOFORGE" | grep -q '^dev/nexgens/neoforge/AutoGenBlockEntity.class$'
jar tf "$NEOFORGE" | grep -q '^data/nexgens/recipe/auto_cobble_nether_gens.json$'

echo "Both NexGens loader artifacts passed basic archive checks for ${VERSION}."
