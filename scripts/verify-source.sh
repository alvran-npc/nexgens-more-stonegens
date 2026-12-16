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
assert_contains() {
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
assert_not_contains() {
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

assert_contains "$MAIN/AutoGenBlockEntityCore.java" "import dev.nexgens.common.NexGensMachineSettings;" "shared generator core imports machine settings"
assert_contains "$MAIN/SmartSpawnerBlockEntityCore.java" "(Component) Component.literal(line)" "Smart Spawner lore uses an explicit Component type"
assert_not_contains "$MAIN/NexGensNeoForge.java" "dimension().location()" "shared entrypoint does not call the removed 1.21.11 dimension API"
assert_not_contains "$MAIN/AutoGenBlockEntityCore.java" "dimension().location()" "shared generator core delegates dimension identifiers to adapters"
assert_not_contains "$MAIN/PowerCoreBlockEntityCore.java" "dimension().location()" "Power Core delegates dimension identifiers to adapters"
assert_contains "$V1211_LEVEL" "level.dimension().identifier().toString()" "1.21.11 dimension adapter uses ResourceKey.identifier"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensLevel.java" "level.dimension().location().toString()" "1.21.1 dimension adapter retains ResourceKey.location"
assert_not_contains "$MAIN/SmartSpawnerBlockEntityCore.java" "owner.serverLevel()" "Smart Spawner uses cross-version entity level access"
assert_not_contains "$MAIN/NexGensNeoForge.java" "getGameProfile().getName()" "give command avoids removed GameProfile name accessor"
assert_contains "$V1211_GENERATOR" "copyTagWithoutId()" "1.21.11 generator data uses TypedEntityData copyTagWithoutId"
assert_contains "$V1211_SMART" "copyTagWithoutId()" "1.21.11 Smart Spawner data uses TypedEntityData copyTagWithoutId"
assert_contains "$V1211_SPAWNER" "TypedEntityData.of(BlockEntityType.MOB_SPAWNER, vanilla)" "1.21.11 vanilla spawner item uses typed block-entity data"
assert_contains "$V1211_SPAWNER" "legacy.copyTag().getString(LEGACY_MOB_ID)" "1.21.11 spawner item migrates legacy mob IDs"
assert_contains "$V1211_LOOT" "import net.minecraft.world.entity.EntitySpawnReason;" "1.21.11 Smart Spawner loot imports the spawn reason enum"
assert_contains "$V1211_RENDERER" "context.entityRenderer()" "1.21.11 renderer uses the record context accessor"
assert_contains "$V1211/NexGensFuel.java" "Items.COAL" "1.21.11 Power Core accepts Coal only"
assert_contains "$V1211/NexGensFuel.java" "return ItemStack.EMPTY" "1.21.11 coal has no fuel container remainder"
assert_contains "$MAIN/PowerCoreBlockEntityCore.java" "isGeneratorLinked(ServerLevel level, BlockPos generatorPos)" "Power Core verifies both sides of each generator link"

# V9 custom GUI and menu wiring guards.
assert_contains "$ROOT/neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java" "MENUS.register(modEventBus)" "custom NexGens menu types are registered"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java" "NexGensChestScreen::new" "1.21.1 registers custom textured container screens"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensChestScreen.java" "RenderPipelines.GUI_TEXTURED" "1.21.11 renders custom GUI textures using the GUI pipeline"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/client/NexGensChestScreen.java" "renderBg(GuiGraphics graphics" "1.21.1 uses the textured screen background hook"
assert_contains "$ROOT/neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java" "public double heat() { return heat; }" "generator core exposes heat for GUI and portable item state"
assert_contains "$ROOT/neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java" "public int overheatTicksRemaining() { return overheatTicksRemaining; }" "generator core exposes overheat cooldown for GUI and portable item state"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlockEntity.java" "extends AutoGenBlockEntityCore" "1.21.1 generator entity inherits shared heat and overheat accessors"
assert_contains "$ROOT/neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java" "public int overheatTicksRemaining() { return overheatTicksRemaining; }" "generator core exposes overheat cooldown for GUI and portable item state"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensChestScreen.java" "import net.minecraft.client.gui.GuiGraphics;" "1.21.11 container screen uses the actual GuiGraphics type"
assert_contains "$ROOT/neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensChestScreen.java" "renderBg(GuiGraphics graphics" "1.21.11 uses the 21.11 AbstractContainerScreen renderBg hook"
assert_not_contains "$ROOT/neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensChestScreen.java" "GuiGraphicsExtractor" "1.21.11 GUI does not use the 26.1-only GuiGraphicsExtractor API"
