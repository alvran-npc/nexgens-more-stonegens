#!/usr/bin/env python3
"""Validate the single-branch, NeoForge-only NexGens source for exact targets 1.21.1 and 1.21.11."""
from __future__ import annotations

import json
import re
import stat
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PASS = 0
FAIL = 0


def check(condition: bool | str, message: str | bool) -> None:
    global PASS, FAIL
    # Allow both argument orders, keeping labels readable in the report.
    if isinstance(condition, str) and isinstance(message, bool):
        condition, message = message, condition
    if bool(condition):
        PASS += 1
        print(f"PASS: {message}")
    else:
        FAIL += 1
        print(f"FAIL: {message}")


def read_text(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except OSError as exc:
        check(False, f"read {path.relative_to(ROOT)} ({exc})")
        return ""


def load_json(path: Path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        check(False, f"JSON parses: {path.relative_to(ROOT)} ({exc})")
        return None


EXPECTED = {
    "mc1_21_1": ("1.21.1", "21.1.244", "mc1_21_1"),
    "mc1_21_11": ("1.21.11", "21.11.48", "mc1_21_11"),
}
BANDS = {"mc1_21_1", "mc1_21_11"}
REQUIRED_ADAPTERS = {
    "AutoGenBlock.java",
    "AutoGenBlockEntity.java",
    "AutoGenBlockEntityTypeFactory.java",
    "AutoGenBlockItem.java",
    "NexGensIds.java",
    "NexGensLevel.java",
    "NexGensInteractionResults.java",
    "NexGensPermissions.java",
    "NexGensRegistrations.java",
    "NexGensItemCapabilities.java",
    "NexGensSpawnerItemData.java",
    "NexGensGeneratorItemData.java",
    "NexGensItems.java",
    "mixin/CrafterBlockMixin.java",
    "mixin/NetheriteCraftingMenuMixin.java",
}
EXPECTED_GENERATORS = {
    "stone": ("stone_auto_generator", "minecraft:stone", 20, {
        "minecraft:stone", "minecraft:cobblestone", "minecraft:granite", "minecraft:andesite",
        "minecraft:diorite", "minecraft:cobbled_deepslate", "minecraft:deepslate"}),
    "coal": ("coal_auto_generator", "minecraft:coal_block", 40, {"minecraft:coal"}),
    "copper": ("copper_auto_generator", "minecraft:copper_block", 60, {"minecraft:raw_copper"}),
    "iron": ("iron_auto_generator", "minecraft:iron_block", 80, {"minecraft:raw_iron", "minecraft:iron_nugget"}),
    "lapis": ("lapis_auto_generator", "minecraft:lapis_block", 120, {"minecraft:lapis_lazuli"}),
    "gold": ("gold_auto_generator", "minecraft:gold_block", 160, {"minecraft:raw_gold", "minecraft:gold_nugget"}),
    "amethyst": ("amethyst_auto_generator", "minecraft:amethyst_block", 200, {"minecraft:amethyst_shard"}),
    "diamond": ("diamond_auto_generator", "minecraft:diamond_block", 300, {"minecraft:diamond"}),
    "emerald": ("emerald_auto_generator", "minecraft:emerald_block", 400, {"minecraft:emerald"}),
    "netherite": ("netherite_auto_generator", "minecraft:netherite_block", 1200, {"minecraft:ancient_debris", "minecraft:netherite_scrap"}),
}

# Project identity, source structure, and wrapper.
props = read_text(ROOT / "gradle.properties")
settings = read_text(ROOT / "settings.gradle")
root_build = read_text(ROOT / "build.gradle")
neo_build = read_text(ROOT / "neoforge/build.gradle")
workflow = read_text(ROOT / ".github/workflows/build-all-versions.yml")
check("mod version is 0.0.3", "mod_version=0.0.3" in props)
check("release channel is release", "release_channel=release" in props)
check("default local profile is 1.21.1", "mc_profile=mc1_21_1" in props)
check("one main branch is documented", "one main source branch" in read_text(ROOT / "SOURCE_TARGET.txt"))
check("Gradle includes common and NeoForge only", "include 'common', 'neoforge'" in settings and "fabric" not in settings.lower())
check("no Fabric module exists", not (ROOT / "fabric").exists())
check("Gradle wrapper is stored with Unix executable permission", (ROOT / "gradlew").is_file() and bool((ROOT / "gradlew").stat().st_mode & stat.S_IXUSR))
check('source verification repairs wrapper executable permission', 'chmod +x "$ROOT/gradlew"' in read_text(ROOT / "scripts/verify-source.sh"))
check("CI repairs Gradle wrapper executable permission after checkout", workflow.count("run: chmod +x gradlew") >= 2)
check("CI invokes Gradle wrapper through bash", "run: bash ./gradlew --no-daemon" in workflow)
check("NeoForge ModDev is used", "net.neoforged.moddev" in root_build and "net.neoforged.moddev" in neo_build)
check("Gradle cleans stale version-specific files before compile/resources", "cleanStaleMainCompatibilityFiles" in neo_build)
cleanup_script = read_text(ROOT / "scripts/clean-stale-version-files.sh")
check("source cleanup removes obsolete Netherite recipe classes from both compatibility overlays",
      all(band in cleanup_script for band in ("mc1_21_1", "mc1_21_11"))
      and "NetheriteAutoGeneratorRecipe.java" in cleanup_script)
check("Gradle cleanup removes obsolete Netherite recipe classes from both compatibility overlays",
      all(band in neo_build for band in ("mc1_21_1", "mc1_21_11"))
      and "NetheriteAutoGeneratorRecipe.java" in neo_build)
check("source cleanup removes obsolete glass render adapters from both overlays",
      all(band in cleanup_script for band in ("mc1_21_1", "mc1_21_11"))
      and "ItemBlockRenderTypesAccessor.java" in cleanup_script)
check("Gradle cleanup removes obsolete glass render adapters from both overlays",
      all(band in neo_build for band in ("mc1_21_1", "mc1_21_11"))
      and "ItemBlockRenderTypesAccessor.java" in neo_build)
check("source set selects exactly one compatibility Java overlay", 'sourceSets.main.java.srcDir("src/compat/${compatibilityBand}/java")' in neo_build)
check("source set selects compatibility resource overlay", 'sourceSets.main.resources.srcDir("src/compat/${compatibilityBand}/resources")' in neo_build)
check("resource profile selects version-specific recipe data", 'sourceSets.main.resources.srcDir("src/compat/${resourceBand}/resources")' in neo_build)
check("mixins and recipes are selected per profile without global exclusions", "exclude 'nexgens-neoforge.mixins.json'" not in neo_build and "exclude 'data/nexgens/recipe/*.json'" not in neo_build)
check("JUnit Jupiter test dependency is pinned", "junit-jupiter:5.11.4" in read_text(ROOT / "common/build.gradle"))
check("JUnit Platform launcher is present for Gradle test runtime", "junit-platform-launcher:1.11.4" in read_text(ROOT / "common/build.gradle"))
check("NeoForge annotation processor/refmap is configured", "org.spongepowered:mixin:0.8.7:processor" in neo_build and "outRefMapFile" in neo_build)
check("Mixin refmap is staged after compilation at the JAR resource root",
      "stageMixinRefmap" in neo_build and "stagedMixinRefmapDirectory" in neo_build
      and "dependsOn tasks.named('compileJava')" in neo_build
      and "from(stagedMixinRefmapDirectory)" in neo_build
      and 'from("$buildDir/generated/mixin")' not in neo_build)

# Only two exact profiles must exist. Do not silently include intermediate patches.
profile_files = sorted((ROOT / "build-profiles").glob("mc1_21_*.properties"))
check("there are exactly two Minecraft profiles", len(profile_files) == 2)
check("only profiles 1.21.1 and 1.21.11 exist", {p.stem for p in profile_files} == set(EXPECTED))
for name, (mc, neo, band) in EXPECTED.items():
    p = ROOT / "build-profiles" / f"{name}.properties"
    values = {}
    if p.exists():
        for line in p.read_text(encoding="utf-8").splitlines():
            if line and not line.lstrip().startswith("#") and "=" in line:
                k, v = line.split("=", 1)
                values[k] = v
    check(values.get("minecraft_version") == mc, f"{name} targets exactly Minecraft {mc}")
    check(values.get("java_version") == "21", f"{name} uses Java 21")
    check(values.get("neoforge_version") == neo, f"{name} selects NeoForge {neo}")
    check(values.get("compatibility_band") == band, f"{name} selects adapter band {band}")
    patch = int(mc.rsplit(".", 1)[1])
    check(values.get("minecraft_version_range") == f"[{mc},1.21.{patch + 1})",
          f"{name} restricts metadata to its exact Minecraft patch")
    check(values.get("resource_band") == band, f"{name} selects its own exact resource overlay")
    band_dir = ROOT / "neoforge/src/compat" / band / "java/dev/nexgens/neoforge"
    for rel in REQUIRED_ADAPTERS:
        check((band_dir / rel).is_file(), f"{name} has compatibility adapter {rel}")
    mixin_file = ROOT / "neoforge/src/compat" / band / "resources/nexgens-neoforge.mixins.json"
    mixin_data = load_json(mixin_file)
    if mixin_data:
        check("NetheriteCraftingMenuMixin" in mixin_data.get("mixins", []), f"{name} registers Crafting Table output-count validation")
        check("CrafterBlockMixin" in mixin_data.get("mixins", []), f"{name} registers Crafter exploit protection")
        check("ItemBlockRenderTypesAccessor" not in mixin_data.get("client", []),
              f"{name} does not rely on obsolete imperative glass render-layer accessors")

# Ensure exactly the selected adapter directories remain.
compat_dirs = {p.name for p in (ROOT / "neoforge/src/compat").iterdir() if p.is_dir()}
check(compat_dirs == BANDS, "only 1.21.1 and 1.21.11 compatibility overlays remain")

# Check Java FQCN uniqueness for each selected source set.
main_java = ROOT / "neoforge/src/main/java"
for name, (_, _, band) in EXPECTED.items():
    selected = ROOT / "neoforge/src/compat" / band / "java"
    fqcn_map: dict[str, list[str]] = defaultdict(list)
    for base in (main_java, selected):
        for java in base.rglob("*.java"):
            text = java.read_text(encoding="utf-8")
            pkg = re.search(r"(?m)^\s*package\s+([\w.]+)\s*;", text)
            cls = re.search(r"(?m)^\s*(?:public\s+)?(?:final\s+|abstract\s+)?(?:class|interface|enum|record)\s+(\w+)", text)
            if pkg and cls:
                fqcn_map[f"{pkg.group(1)}.{cls.group(1)}"].append(str(java.relative_to(ROOT)))
    duplicates = {k: v for k, v in fqcn_map.items() if len(v) > 1}
    check(not duplicates, f"{name} main + selected overlay has no duplicate Java classes")
    if duplicates:
        for fqcn, paths in duplicates.items():
            print(f"  DUPLICATE {fqcn}: {' | '.join(paths)}")
    check(not any(selected.glob("*.java")), f"{name} compatibility classes follow package folder structure")

# Version-specific API boundaries and the two reported build failures.
core_text = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java")
main_mod = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java")
mods_toml = read_text(ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml")
cap_1211 = read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensItemCapabilities.java")
cap_12111 = read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensItemCapabilities.java")
check("1.21.1 compatibility block entity provides its legacy extraction handler", "extractionHandler()" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlockEntity.java") and "new InvWrapper(this)" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlockEntity.java"))
check("shared core delegates item capability queries to the selected adapter", "NexGensItemCapabilities.getItemHandler" in core_text)
check("main mod delegates all block capability registration to the selected adapter", "NexGensItemCapabilities.register(event, AUTO_BE_TYPE.get(), POWER_CORE_BE_TYPE.get(), SMART_SPAWNER_BE_TYPE.get())" in main_mod)
check("shared core no longer hardcodes removed Capabilities.ItemHandler field", "Capabilities.ItemHandler" not in core_text and "Capabilities.ItemHandler" not in main_mod)
check("1.21.1 adapter registers legacy Capabilities.ItemHandler.BLOCK", "Capabilities.ItemHandler.BLOCK" in cap_1211)
check("1.21.1 adapter returns extraction-only block entity handler", "blockEntity.extractionHandler()" in cap_1211)
check("1.21.11 adapter registers new Capabilities.Item.BLOCK", "Capabilities.Item.BLOCK" in cap_12111)
check("1.21.11 adapter exposes vanilla Container with VanillaContainerWrapper", "VanillaContainerWrapper.of(blockEntity)" in cap_12111)
check("1.21.11 adapter bridges new ResourceHandler to legacy shared IItemHandler code", "IItemHandler.of(handler)" in cap_12111 and "ResourceHandler<ItemResource>" in cap_12111)
check("1.21.1 retains legacy CustomData item adapter", "CustomData" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlock.java"))
check("1.21.11 uses Identifier adapter", "net.minecraft.resources.Identifier" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensIds.java"))
check("1.21.11 uses permission-set API", "Permissions.COMMANDS_GAMEMASTER" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensPermissions.java"))
check("1.21.11 uses logical-side method API", "level.isClientSide()" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensLevel.java"))
check("main NeoForge entrypoint imports shared machine settings and loader", all(
    item in main_mod for item in (
        "import dev.nexgens.common.NexGensMachineSettings;",
        "import dev.nexgens.common.NexGensMachineSettingsLoader;"
    )))
check("shared Smart Spawner core delegates entity identifier parsing to version adapter",
      "NexGensIds.canonicalEntityTypeId(id)" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlockEntityCore.java")
      and "ResourceLocation" not in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlockEntityCore.java"))
check("1.21.1 identifier adapter validates mob IDs", "canonicalEntityTypeId" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensIds.java"))
check("1.21.11 identifier adapter validates mob IDs", "canonicalEntityTypeId" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensIds.java"))
check("1.21.11 Smart Spawner loot uses Identifier and unwraps registry holder",
      "net.minecraft.resources.Identifier" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensSmartSpawnerLoot.java")
      and "getOptional(id).orElse(null)" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensSmartSpawnerLoot.java")
      and "Holder.Reference" not in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensSmartSpawnerLoot.java"))
check("1.21.11 Smart Spawner renderer imports ModelFeatureRenderer from feature package",
      "net.minecraft.client.renderer.feature.ModelFeatureRenderer" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensSmartSpawnerRenderer.java"))
check("1.21.11 client renderer subscriber relies on automatic mod-bus inference",
      "@EventBusSubscriber(modid = NexGensNeoForge.MOD_ID, value = Dist.CLIENT)" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java")
      and "EventBusSubscriber.Bus" not in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java"))
check("logical-side adapter accepts LevelAccessor for placement events", all(
    "isClientSide(LevelAccessor level)" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensLevel.java")
    and "level.isClientSide()" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensLevel.java")
    for band in BANDS))
check("1.21.1 retains sidedSuccess through the compatibility adapter",
      "InteractionResult.sidedSuccess(clientSide)" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensInteractionResults.java"))
check("1.21.11 preserves sided success with consume-client and success-server results",
      "clientSide ? InteractionResult.CONSUME : InteractionResult.SUCCESS_SERVER" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensInteractionResults.java"))
check("spawner placement updates block entity through a concrete Level",
      "event.getLevel() instanceof Level level" in main_mod and "level.sendBlockUpdated" in main_mod)
check("shared source no longer calls removed InteractionResult.sidedSuccess",
      "InteractionResult.sidedSuccess(" not in main_mod)
check(not (ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/client/NexGensNeoForgeClient.java").exists()
      and not (ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensNeoForgeClient.java").exists()
      and not (ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/mixin/ItemBlockRenderTypesAccessor.java").exists(),
      "glass render layers are declared in model resources instead of version-specific client accessors")
check("1.21.11 stores portable owner UUID as string", 'tag.putString("Owner", generator.ownerId().toString())' in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/AutoGenBlock.java"))

# Shared generator logic, output pools, and rarity intervals.
enum_text = read_text(ROOT / "common/src/main/java/dev/nexgens/common/AutoGeneratorType.java")
for key, (registry_id, core_block, ticks, drops) in EXPECTED_GENERATORS.items():
    pat = rf"(?ms)^\s*{key.upper()}\(.*?(?=^\s*[A-Z_]+\(|^\s*private final)"
    match = re.search(pat, enum_text)
    check(bool(match), f"shared generator enum includes {key}")
    if match:
        body = match.group(0)
        actual = set(re.findall(r'drop\("([^"]+)"', body))
        check(actual == drops, f"{key} output pool matches its design")
        check(re.search(rf",\s*{ticks}\s*,\s*List\.of\(", body) is not None,
              f"{key} production interval is {ticks // 20} seconds")
        check(f'"{registry_id}"' in body, f"{key} has correct registry ID")
        check(f'"{core_block}"' in body, f"{key} has correct crafting core block")
check(bool(re.search(r'(?m)^\s*LEGACY\("auto_cobble_nether_gens"', enum_text)),
      "Auto Cobble Nether Gens remains a separate legacy generator")
check("productionIntervalTicks(config)" in core_text, "production loop uses per-generator intervals")
check("type.isSpecialized() ? type.productionIntervalTicks() : config.intervalTicks()" in core_text,
      "legacy generator keeps server-config interval")
check("intervalSeconds()" in core_text and "Production:" in core_text,
      "generator dashboard displays selected production interval")
check("AUTO_BLOCK = registerBlock(AutoGeneratorType.LEGACY)" in main_mod,
      "Auto Cobble Nether block is registered separately")
check("AUTO_ITEM = registerItem(AutoGeneratorType.LEGACY, AUTO_BLOCK)" in main_mod,
      "Auto Cobble Nether item is registered separately")
check("AUTO_ITEM" in main_mod.split("GENERATOR_ITEMS = List.of(", 1)[-1].split(");", 1)[0],
      "Auto Cobble Nether remains visible in Creative Tab")

# Versioned recipe resources, models, and JSON.
main_resources = ROOT / "neoforge/src/main/resources"
recipe_1211 = ROOT / "neoforge/src/compat/mc1_21_1/resources/data/nexgens/recipe"
recipe_12111 = ROOT / "neoforge/src/compat/mc1_21_11/resources/data/nexgens/recipe"
json_files = list(main_resources.rglob("*.json"))
for band in BANDS:
    json_files.extend((ROOT / "neoforge/src/compat" / band / "resources").rglob("*.json"))
for path in json_files:
    load_json(path)
check(len(json_files) >= 40, "all shared assets and selected version-overlay JSON resources are included")
expected_recipe_names = {v[0] for v in EXPECTED_GENERATORS.values()} | {"auto_cobble_nether_gens", "power_core", "power_linker", "smart_spawner"}
actual_recipe_1211 = {path.stem for path in recipe_1211.glob("*.json")}
actual_recipe_12111 = {path.stem for path in recipe_12111.glob("*.json")}
missing_1211, extra_1211 = sorted(expected_recipe_names - actual_recipe_1211), sorted(actual_recipe_1211 - expected_recipe_names)
missing_12111, extra_12111 = sorted(expected_recipe_names - actual_recipe_12111), sorted(actual_recipe_12111 - expected_recipe_names)
check(not missing_1211 and not extra_1211,
      "1.21.1 recipe overlay contains every dedicated generator and Auto Cobble Nether "
      f"(missing: {missing_1211 or 'none'}; extra: {extra_1211 or 'none'})")
check(not missing_12111 and not extra_12111,
      "1.21.11 recipe overlay contains every dedicated generator and Auto Cobble Nether "
      f"(missing: {missing_12111 or 'none'}; extra: {extra_12111 or 'none'})")
for source_dir, label, want_objects in [(recipe_1211, "1.21.1", True), (recipe_12111, "1.21.11", False)]:
    for path in source_dir.glob("*.json"):
        data = load_json(path)
        if data and data.get("type") == "minecraft:crafting_shaped":
            values = data.get("key", {}).values()
            check(all(isinstance(value, dict if want_objects else str) for value in values),
                  f"{label} recipe {path.name} uses matching ingredient encoding")
for gen in EXPECTED_GENERATORS:
    registry_id = EXPECTED_GENERATORS[gen][0]
    block_model = load_json(main_resources / f"assets/nexgens/models/block/{registry_id}.json")
    if block_model:
        glass = "minecraft:block/tinted_glass" if gen == "netherite" else "minecraft:block/glass"
        check(block_model.get("textures", {}).get("glass") == glass, f"{gen} model uses correct glass texture")
        check(len(block_model.get("elements", [])) >= 12, f"{gen} model has multi-part 3D casing")
        check(block_model.get("render_type") == "minecraft:translucent",
              f"{gen} model declares translucent glass rendering for blocks and block items")

# Minecraft 1.21.11 uses client item definitions under assets/<namespace>/items.
modern_item_dir = ROOT / "neoforge/src/compat/mc1_21_11/resources/assets/nexgens/items"
modern_item_ids = {"auto_cobble_nether_gens", "power_core", "power_linker", "smart_spawner"} | {v[0] for v in EXPECTED_GENERATORS.values()}
actual_modern_item_ids = {path.stem for path in modern_item_dir.glob("*.json")}
missing_modern_items = sorted(modern_item_ids - actual_modern_item_ids)
extra_modern_items = sorted(actual_modern_item_ids - modern_item_ids)
check(not missing_modern_items and not extra_modern_items,
      "1.21.11 has client item definitions for every registered generator item "
      f"(missing: {missing_modern_items or 'none'}; extra: {extra_modern_items or 'none'})")
for item_id in sorted(modern_item_ids):
    definition = load_json(modern_item_dir / f"{item_id}.json")
    expected_model = f"nexgens:item/{item_id}"
    check(bool(definition) and definition.get("model", {}).get("type") == "minecraft:model"
          and definition.get("model", {}).get("model") == expected_model,
          f"1.21.11 client item {item_id} points to its 3D item model")
    check((main_resources / f"assets/nexgens/models/item/{item_id}.json").is_file(),
          f"1.21.11 client item {item_id} has its referenced item model")

# Netherite recipe must be a normal vanilla Shaped Crafting recipe used in a Crafting Table.
recipe_1211_json = load_json(ROOT / "neoforge/src/compat/mc1_21_1/resources/data/nexgens/recipe/netherite_auto_generator.json")
recipe_12111_json = load_json(ROOT / "neoforge/src/compat/mc1_21_11/resources/data/nexgens/recipe/netherite_auto_generator.json")
for label, data, ingredient_type, result_key in (
    ("1.21.1", recipe_1211_json, dict, "id"),
    ("1.21.11", recipe_12111_json, str, "id"),
):
    check(bool(data) and data.get("type") == "minecraft:crafting_shaped",
          f"Netherite {label} recipe uses vanilla minecraft:crafting_shaped for Crafting Table")
    check(bool(data) and data.get("pattern") == ["XXX", "FOF", "DDD"],
          f"Netherite {label} recipe keeps the requested XXX/FOF/DDD pattern")
    key = data.get("key", {}) if data else {}
    check(bool(data) and set(key) == {"X", "F", "O", "D"},
          f"Netherite {label} recipe defines exactly X, F, O and D ingredients")
    check(bool(data) and all(isinstance(value, ingredient_type) for value in key.values()),
          f"Netherite {label} recipe uses the correct ingredient JSON schema")
    expected_items = {
        "X": "minecraft:tinted_glass",
        "F": "minecraft:netherite_block",
        "O": "nexgens:diamond_auto_generator",
        "D": "minecraft:obsidian",
    }
    actual_items = {symbol: (value.get("item") if isinstance(value, dict) else value)
                    for symbol, value in key.items()}
    check(actual_items == expected_items,
          f"Netherite {label} recipe ingredients match tinted glass/netherite block/diamond generator/obsidian")
    result = data.get("result", {}) if data else {}
    check(bool(data) and result.get(result_key) == "nexgens:netherite_auto_generator" and result.get("count", 1) == 1,
          f"Netherite {label} recipe outputs one Netherite Auto Generator")

main_mod = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java")
mods_toml = read_text(ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml")
check(".getRecipeFor(" in main_mod and "getAllRecipesFor(" not in main_mod,
      "startup recipe validation uses the cross-version RecipeManager getRecipeFor API")
check("hasNetheriteCraftingCounts(Container matrix)" in main_mod,
      "shared code validates required Netherite crafting stack counts")
for fragment in (
    "isAtLeast(matrix.getItem(3), Items.NETHERITE_BLOCK, 4)",
    "matrix.getItem(4).is(DIAMOND_ITEM.get())",
    "isAtLeast(matrix.getItem(5), Items.NETHERITE_BLOCK, 4)",
):
    check(fragment in main_mod, f"shared Netherite count guard includes {fragment}")
check("new ItemStack(DIAMOND_ITEM.get())," in main_mod
      and "new ItemStack(DIAMOND_ITEM.get(), 2)" not in main_mod,
      "Netherite recipe startup test requires exactly one Diamond Auto Generator")
check("PlayerEvent.ItemCraftedEvent" in main_mod
      and "matrix.removeItem(3, 3)" in main_mod
      and "matrix.removeItem(5, 3)" in main_mod
      and "matrix.removeItem(4, 1)" not in main_mod,
      "craft event consumes the required extra Netherite Blocks and exactly one Diamond Auto Generator")

for band, level_type in (("mc1_21_1", "Level"), ("mc1_21_11", "ServerLevel")):
    menu_mixin = read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/mixin/NetheriteCraftingMenuMixin.java")
    check("@Mixin(value = CraftingMenu.class, remap = false)" in menu_mixin
          and '@Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"), remap = false)' in menu_mixin,
          f"{band} CraftingMenu mixin uses the vanilla crafting-grid update hook")
    check(f"{level_type} level" in menu_mixin and "hasNetheriteCraftingCounts(craftSlots)" in menu_mixin
          and "resultSlots.setItem(0, ItemStack.EMPTY)" in menu_mixin,
          f"{band} CraftingMenu mixin hides the result until the required quantities are present")
    crafter_mixin = read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/mixin/CrafterBlockMixin.java")
    check('@Mixin(value = CrafterBlock.class, remap = false)' in crafter_mixin
          and '@Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true, remap = false)' in crafter_mixin
          and "NETHERITE_ITEM" in crafter_mixin,
          f"{band} vanilla Crafter is prevented from using the counted Netherite recipe")
    mixin_data = load_json(ROOT / f"neoforge/src/compat/{band}/resources/nexgens-neoforge.mixins.json")
    check(bool(mixin_data) and "NetheriteCraftingMenuMixin" in mixin_data.get("mixins", [])
          and "CrafterBlockMixin" in mixin_data.get("mixins", []),
          f"{band} Mixin config registers Crafting Table validation and Crafter protection")

for band in BANDS:
    check(not (ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/recipe/NetheriteAutoGeneratorRecipe.java").exists(),
          f"{band} no longer contains the obsolete special Netherite recipe class")
check("NetheriteAutoGeneratorRecipe" not in main_mod and "RECIPE_SERIALIZERS" not in main_mod,
      "Netherite recipe no longer depends on a custom serializer registry")
check("Netherite Auto Generator recipe" in read_text(ROOT / "CHANGELOG.md"),
      "CHANGELOG records the Netherite Auto Generator recipe")
readme = read_text(ROOT / "README.md")
check("XXX\nFOF\nDDD" in readme and "4 in each F slot" in readme and "Diamond Auto Generator (1)" in readme,
      "README documents the exact Netherite recipe layout and quantities")
check("normal Crafting Table" in readme and "result appears only when both F slots contain" in readme,
      "README explains the Crafting Table recipe and required Netherite counts")

check('versionRange="${neoforge_version_range}"' in mods_toml
      and 'versionRange="${minecraft_version_range}"' in mods_toml,
      "NeoForge mod metadata follows the selected profile, including Minecraft 1.21.11")
check("Fixed the Netherite Auto Generator crafting recipe on Minecraft 1.21.1." in read_text(ROOT / "CHANGELOG.md"),
      "CHANGELOG records the Minecraft 1.21.1 crafting fix")
readme = read_text(ROOT / "README.md")
check("XXX\nFOF\nDDD" in readme and "4 in each F slot" in readme and "Diamond Auto Generator (1)" in readme,
      "README documents the exact Netherite recipe layout and quantities")

# CI matrix and version-separated release package.
for profile in EXPECTED:
    check(profile in workflow, f"CI matrix includes {profile}")
check(workflow.count("profile: mc1_21_") == 2, "CI matrix contains exactly two build profiles")
check("mc1_21_2" not in workflow and "mc1_21_10" not in workflow,
      "CI matrix excludes Minecraft 1.21.2 through 1.21.10")
check("verify-source:" in workflow and "run: sh scripts/verify-source.sh" in workflow,
      "CI validates shared source before version builds")
check("needs: verify-source" in workflow, "version builds depend on shared source validation")
check("scripts/verify-artifacts.sh" in workflow, "CI inspects each compiled NeoForge JAR")
check("needs: build" in workflow and "scripts/package-release.sh" in workflow,
      "combined ZIP waits until both profile builds succeed")
check("scripts/verify-release-package.sh" in workflow, "CI verifies final version-separated ZIP")
package_script = read_text(ROOT / "scripts/package-release.sh")
check('build-profiles/mc1_21_1.properties build-profiles/mc1_21_11.properties' in package_script,
      "release packager includes only 1.21.1 and 1.21.11")
check('"$STAGING/Minecraft-$mc"' in package_script, "release ZIP separates JARs into Minecraft-version folders")
check('NexGens-${VERSION}-MC${mc}-NeoForge.jar' in package_script,
      "release JAR filenames include exact Minecraft version and NeoForge")
release_verifier = read_text(ROOT / "scripts/verify-release-package.sh")
check("expected_count=2" in release_verifier and 'for version in 1.21.1 1.21.11' in release_verifier,
      "release verifier requires exactly two folders: 1.21.1 and 1.21.11")

# README and changelog must state exact selected versions, not a continuous range.
readme = read_text(ROOT / "README.md")
for section in ["## 1. Mod Description", "## 2. Features", "## 3. Dependencies", "## 4. Recipes", "## 5. Supported Mods and Unsupported Mods", "## 6. Version"]:
    check(section in readme, f"README has required section {section}")
check("NeoForge compatibility profiles for Minecraft 1.21.1 and 1.21.11" in readme and "Fabric is not included" in readme,
      "README lists exactly Minecraft 1.21.1 and 1.21.11 as configured source profiles")
changelog = read_text(ROOT / "CHANGELOG.md")
check("### Supported Minecraft Versions" in changelog
      and "Minecraft 1.21.1 (NeoForge)." in changelog
      and "Minecraft 1.21.11 (NeoForge)." in changelog,
      "CHANGELOG records the exact supported Minecraft versions")
check(changelog.startswith("# Changelog\n\n## 0.0.3"), "CHANGELOG records 0.0.3 at the top and preserves earlier releases")
check("### New Features" in changelog and "### New Textures" in changelog and "### New Recipes" in changelog,
      "CHANGELOG includes the requested feature, texture, and recipe sections")
check("1.21.1 and 1.21.11" in readme and "NeoForge" in readme and "Fabric" in readme,
      "README documents supported Minecraft versions and loaders")
check("Mod version: `0.0.3`." in readme,
      "README records the 0.0.3 release version")
check("NexGens-0.0.3-MC1.21.1-and-1.21.11-NeoForge" in workflow,
      "CI release artifact uses version 0.0.3")
check("NexGens-${VERSION}-MC1.21.1-and-1.21.11-NeoForge.zip" in package_script,
      "release ZIP filename follows mod version")

# 0.0.3 world-interaction features and truthful scope checks.
feature_settings = read_text(ROOT / "common/src/main/java/dev/nexgens/common/NexGensFeatureSettings.java")
feature_loader = read_text(ROOT / "common/src/main/java/dev/nexgens/common/NexGensFeatureSettingsLoader.java")
break_rules = read_text(ROOT / "common/src/main/java/dev/nexgens/common/AutoGeneratorBreakRules.java")
check("0.0.3 feature config includes silk-touch and anvil settings", all(k in feature_loader for k in (
    "silk-touch-spawners", "silk-touch-spawners-drop-experience", "anvil-restore.enabled",
    "anvil-restore.repair-item", "anvil-restore.items-consumed-per-stage")))
check("0.0.3 feature config preserves existing user values when adding missing keys",
      "createOrAppendMissingKeys" in feature_loader and "StandardOpenOption.APPEND" in feature_loader)
check("0.0.3 feature config documents every setting in English",
      all(comment in feature_loader for comment in (
          "Allow a Netherite Pickaxe with Silk Touch", "Keep the vanilla experience drop",
          "Allow damaged and chipped anvils", "Item identifier required to repair an anvil",
          "Number of repair items consumed for each anvil restoration stage")))
check("0.0.3 feature config validates repair item ID and stage cost",
      'matches("[a-z0-9_.-]+:[a-z0-9/._-]+")' in feature_loader and "anvilItemsConsumedPerStage" in feature_settings)
check("legacy Auto Cobble Nether Gens allows iron, diamond and netherite pickaxes",
      all(v in break_rules for v in ("minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe")))
check("legacy generator break rule is applied only to the legacy generator", "generator.generatorType() == AutoGeneratorType.LEGACY" in main_mod)
check("spawner silk touch requires a Netherite Pickaxe and Silk Touch", "tool.is(Items.NETHERITE_PICKAXE)" in main_mod and "Enchantments.SILK_TOUCH" in main_mod)
spawner_item_data_211 = read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensSpawnerItemData.java")
check("spawner drop remains the vanilla spawner item with native mob data only", "new ItemStack(Items.SPAWNER)" in main_mod and "NexGensSpawnerItemData.set" in main_mod and "stack.remove(DataComponents.CUSTOM_DATA)" in spawner_item_data_211 and "stack.remove(DataComponents.LORE)" in spawner_item_data_211)
spawner_item_data_2111 = read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensSpawnerItemData.java")
check("1.21.11 spawner data adapter unwraps Optional<String> from CompoundTag.getString",
      'entity.getString("id")' in spawner_item_data_2111
      and '.orElse("minecraft:pig")' in spawner_item_data_2111
      and 'String id = entity.getString("id")' not in spawner_item_data_2111
      and 'getString("id", "minecraft:pig")' not in spawner_item_data_2111)
check("1.21.11 spawner data adapter safely handles blank or missing mob IDs",
      '.filter(id -> !id.isBlank())' in spawner_item_data_2111
      and '.orElse("minecraft:pig")' in spawner_item_data_2111)
check("1.21.11 item registry adapter unwraps Optional registry references",
      'BuiltInRegistries.ITEM.get(parsed).map(reference -> reference.value()).orElse(Items.AIR)' in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensItems.java"))
check("shared generator core reads machine settings through the central typed holder",
      "NexGensNeoForge.MACHINE_SETTINGS.overheatNetherite()" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java")
      and "NexGensNeoForge.MACHINE_SETTINGS.overheatLegacy()" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java"))
check("Smart Spawner lore explicitly builds a Component list",
      "List<Component> loreLines = new ArrayList<>(lore.length);" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlockEntityCore.java")
      and "new net.minecraft.world.item.component.ItemLore(loreLines)" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlockEntityCore.java"))
nbt_access_211 = read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensNbtAccess.java")
nbt_access_2111 = read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensNbtAccess.java")
check("both profiles provide CompoundTag primitive access adapters",
      "final class NexGensNbtAccess" in nbt_access_211 and "final class NexGensNbtAccess" in nbt_access_2111)
check("1.21.1 NBT adapter reads legacy String and int values",
      "tag.getString(key)" in nbt_access_211 and "tag.getInt(key)" in nbt_access_211)
check("1.21.11 NBT adapter unwraps Optional String and int values",
      "tag.getString(key).filter" in nbt_access_2111 and "tag.getInt(key).orElse(fallback)" in nbt_access_2111)
check("shared Smart Spawner tooltip uses versioned NBT access",
      "NexGensNbtAccess.getString(smartData, \"MobId\", \"minecraft:pig\")" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java")
      and "NexGensNbtAccess.getInt(smartData, \"StackCount\", 1)" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java"))
check("both fuel adapters accept coal only and return no container remainder",
      all("Items.COAL" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensFuel.java")
          and "return ItemStack.EMPTY" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensFuel.java") for band in BANDS))
check("generator portable tooltip reads saved Power Core link through version adapter",
      "NexGensGeneratorItemData.get(stack)" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java")
      and "Power Core link saved" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java"))
generator_data_211 = read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensGeneratorItemData.java")
generator_data_2111 = read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensGeneratorItemData.java")
check("1.21.1 generator data adapter reads CustomData and legacy int values",
      "CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA)" in generator_data_211
      and "tag.getInt(key)" in generator_data_211)
check("1.21.11 generator data adapter reads TypedEntityData and Optional int values",
      "TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA)" in generator_data_2111
      and "tag.getIntOr(key, fallback)" in generator_data_2111)
check("spawner Silk Touch uses the resolved enchantment holder and NeoForge item-stack API",
      "lookupOrThrow(Registries.ENCHANTMENT)" in main_mod
      and "tool.getEnchantmentLevel(silkTouch)" in main_mod
      and "EnchantmentHelper.getItemEnchantmentLevel" not in main_mod)
check("non-operator players can place collected spawners with their mob type preserved",
      "onSpawnerPlaced" in main_mod and "BlockEvent.EntityPlaceEvent" in main_mod
      and "findSpawnerWithMobData" in main_mod and "placedSpawner.setEntityId" in main_mod)
check("spawner placement handler only applies mob type data instead of arbitrary NBT",
      "setEntityId(mobType" in main_mod and "load(" not in main_mod.split("private void onSpawnerPlaced", 1)[-1].split("private void onSpawnerTooltip", 1)[0])
check("unknown spawner item mob IDs fall back safely to a pig with a warning",
      "unknown mob type" in main_mod and "EntityType.PIG" in main_mod)
check("silk-touched spawner experience is configurable", "setDroppedExperience(0)" in main_mod and "silkTouchSpawnerExperience" in main_mod)
check("vanilla spawner tooltip removes legacy duplicate Mob Type lines", 'event.getToolTip().removeIf(line -> line.getString().startsWith("Mob Type:"))' in main_mod and 'tooltip.nexgens.spawner_mob' not in main_mod)
check("anvil restoration intercepts right-click before vanilla interaction", "PlayerInteractEvent.RightClickBlock" in main_mod and "setCancellationResult" in main_mod)
check("anvil restoration preserves facing and consumes configured repair item", "AnvilBlock.FACING" in main_mod and "repairStack.shrink(required)" in main_mod)
check("anvil restoration has vanilla sound and particles", "SoundEvents.ANVIL_USE" in main_mod and "ParticleTypes.CRIT" in main_mod)
check("unknown configured anvil repair items are reported without crashing", "Unknown anvil repair item" in main_mod and "resolveOrAir" in main_mod)
check("0.0.3 config loader and break rules have focused unit tests",
      (ROOT / "common/src/test/java/dev/nexgens/common/NexGensFeatureSettingsLoaderTest.java").is_file()
      and (ROOT / "common/src/test/java/dev/nexgens/common/AutoGeneratorBreakRulesTest.java").is_file())

# Machine-system and Smart Spawner coverage required by the 0.0.3 prompt.
machine_core = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/PowerCoreBlockEntityCore.java")
auto_core = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java")
smart_core = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlockEntityCore.java")
check("Power Core consumes fuel only on a generator power request", "supplyPower(ServerLevel serverLevel, int demand)" in machine_core and "NexGensFuel.burnTime" in machine_core and "requestPower(serverLevel)" in auto_core)
check("Power Core fuel inventory permits hopper insertion but not extraction", "canPlaceItemThroughFace" in machine_core and "canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }" in machine_core)
check("Power Core links persist and do not force-load remote chunks", "linkedGenerators" in machine_core and "serverLevel.hasChunkAt(pos)" in machine_core and "Never force-load" in machine_core)
check("Auto Generators have no durability or repair system", "durability" not in auto_core.lower() and "repairToFull" not in auto_core and "maxGeneratorDurability" not in auto_core)
check("Power Core accepts only coal and consumes it on demand", "stack.is(Items.COAL)" in machine_core and "supplyPower(ServerLevel serverLevel, int demand)" in machine_core)
check("Power Linker establishes both generator and Core endpoints", "powerCorePos = corePos.immutable()" in auto_core and "core.addGenerator(serverLevel, worldPosition)" in auto_core and "isGeneratorLinked" in machine_core)
check("obsolete Netherite Auto Cobble Nether Gens variant is not registered", "NETHERITE_AUTO_BLOCK" not in main_mod and "NETHERITE_AUTO_ITEM" not in main_mod)
check("Power Core and Smart Spawner have original texture assets", all((main_resources / f"assets/nexgens/textures/block/{name}.png").is_file() for name in ("power_core_side", "power_core_front", "power_core_front_lit", "power_core_top", "smart_spawner_frame", "smart_spawner_base", "smart_spawner_core")))
smart_model = load_json(main_resources / "assets/nexgens/models/block/smart_spawner.json")
check("Smart Spawner cage model has visible internal faces", bool(smart_model) and all("cullface" not in face for element in smart_model.get("elements", []) for face in element.get("faces", {}).values()))
check("Power Linker has an original item texture", (main_resources / "assets/nexgens/textures/item/power_linker.png").is_file())
check("all five NexGens menus use registered custom MenuTypes", all(token in main_mod for token in (
    "POWER_CORE_MENU_TYPE", "GENERATOR_DASHBOARD_MENU_TYPE", "GENERATOR_STORAGE_MENU_TYPE",
    "SMART_SPAWNER_MAIN_MENU_TYPE", "SMART_SPAWNER_STORAGE_MENU_TYPE")))
check("Power Core, generator and Smart Spawner screens use original GUI textures", all(
    (main_resources / f"assets/nexgens/textures/gui/{name}").is_file() for name in (
        "power_core.png", "generator_dashboard.png", "generator_storage.png",
        "smart_spawner_main.png", "smart_spawner_storage.png")))
check("both compatibility profiles register the custom NexGens GUI screens", all(
    "NexGensChestScreen::new" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java")
    for band in BANDS))

check("Power Linker supports selection, linking and clearing", "handlePowerLinker" in main_mod and "PowerLinkerData.set" in main_mod and "PowerLinkerData.clear" in main_mod)
check("Smart Spawner runs virtual loot rolls without adding probe entities to the level", "getRandomItems(builder.create(LootContextParamSets.ENTITY))" in smart_core and "addFreshEntity" not in smart_core and "FakePlayerFactory.getMinecraft" in smart_core)
check("Smart Spawner caps loot rolls, scales drops and caps experience", "smartSpawnerMaxLootRolls" in smart_core and "randomized" not in smart_core and "smartSpawnerMaxExperience" in smart_core and "long baseScale" in smart_core)
check("Smart Spawner storage supports pages, filtering and automation extraction", "StorageMenu" in smart_core and "toggleFilterMode" in smart_core and "smartSpawnerAllowAutomationExtract" in smart_core)
check("Smart Spawner portable contents restore when placed", "loadPortableData" in read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlock.java") and "loadPortableData" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/SmartSpawnerBlockEntity.java") and "TagValueInput.create" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/SmartSpawnerBlockEntity.java"))
check("Smart Spawner stacking merges carried loot and experience without loss", "mergePortableContents" in main_mod and "canMergePortableContents" in main_mod and "remainingStackCapacity" in main_mod)
check("Smart Spawner has client-side mob renderers on both profiles", all((ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/client/NexGensSmartSpawnerRenderer.java").is_file() and (ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java").is_file() for band in BANDS))
check("Auto Generator hardness is far below obsidian on both profiles", all(".strength(1.5F, 6.0F)" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensRegistrations.java") for band in BANDS))
check("Smart Spawner hardness is mineable and its blast resistance is modest", all(".strength(3.0F, 6.0F)" in read_text(ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/NexGensRegistrations.java") for band in BANDS))
features_section = readme.split("## 2. Features", 1)[-1].split("## 3. Dependencies", 1)[0]
current_changelog_entry = changelog.split("## 0.0.3", 1)[-1].split("## 0.0.2.1", 1)[0]
check("README documents Power Core, Power Linker, coal fuel and overheating", all(name in features_section for name in ("Power Core", "Power Linker", "Coal", "overheating")))
check("README documents Smart Spawner and removes durability mechanics", "Smart Spawner" in features_section and "no durability or repair" in features_section.lower())
recipe_section = readme.split("## 4. Recipes", 1)[-1].split("## 5. Supported Mods and Unsupported Mods", 1)[0]
check("README lists shipped 0.0.3 recipes", all(name in recipe_section for name in ("Power Core", "Power Linker", "Smart Spawner")) and "Netherite Auto Cobble Nether Gens" not in recipe_section)
check("Fabric is not represented as built or verified", not (ROOT / "fabric").exists()
      and "Fabric is not included in this source package." in readme)

print(f"\nValidation summary: {PASS} passed, {FAIL} failed.")
sys.exit(1 if FAIL else 0)
