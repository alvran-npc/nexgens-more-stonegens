#!/usr/bin/env python3
"""Source-only validation for the single-branch, NeoForge-only NexGens project."""
from __future__ import annotations

import json
import re
import stat
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PASS = 0
FAIL = 0


def check(condition: bool | str, message: str | bool) -> None:
    global PASS, FAIL
    # Accept both check(condition, message) and the historical message/condition order.
    if isinstance(condition, str) and isinstance(message, bool):
        condition, message = message, condition
    ok = bool(condition)
    label = str(message)
    if ok:
        PASS += 1
        print(f"PASS: {label}")
    else:
        FAIL += 1
        print(f"FAIL: {label}")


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
    "mc1_21_2": ("1.21.2", "21.2.1-beta", "mc1_21_2_1_21_5"),
    "mc1_21_3": ("1.21.3", "21.3.100", "mc1_21_2_1_21_5"),
    "mc1_21_4": ("1.21.4", "21.4.161", "mc1_21_2_1_21_5"),
    "mc1_21_5": ("1.21.5", "21.5.101", "mc1_21_2_1_21_5"),
    "mc1_21_6": ("1.21.6", "21.6.20-beta", "mc1_21_6_1_21_8"),
    "mc1_21_7": ("1.21.7", "21.7.25-beta", "mc1_21_6_1_21_8"),
    "mc1_21_8": ("1.21.8", "21.8.57", "mc1_21_6_1_21_8"),
    "mc1_21_9": ("1.21.9", "21.9.16-beta", "mc1_21_9_1_21_10"),
    "mc1_21_10": ("1.21.10", "21.10.64", "mc1_21_9_1_21_10"),
    "mc1_21_11": ("1.21.11", "21.11.48", "mc1_21_11"),
}
BANDS = {
    "mc1_21_1",
    "mc1_21_2_1_21_5",
    "mc1_21_6_1_21_8",
    "mc1_21_9_1_21_10",
    "mc1_21_11",
}
REQUIRED_ADAPTERS = {
    "AutoGenBlock.java",
    "AutoGenBlockEntity.java",
    "AutoGenBlockEntityTypeFactory.java",
    "AutoGenBlockItem.java",
    "NexGensIds.java",
    "NexGensLevel.java",
    "NexGensPermissions.java",
    "NexGensRegistrations.java",
    "client/NexGensNeoForgeClient.java",
    "mixin/CrafterBlockMixin.java",
    "recipe/NetheriteAutoGeneratorRecipe.java",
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

# Project identity and loader scope.
props = read_text(ROOT / "gradle.properties")
settings = read_text(ROOT / "settings.gradle")
root_build = read_text(ROOT / "build.gradle")
neo_build = read_text(ROOT / "neoforge/build.gradle")
check("mod version is 0.0.2-BETA", "mod_version=0.0.2-BETA" in props)
check("default local profile is 1.21.1", "mc_profile=mc1_21_1" in props)
check("one main branch is documented", "main (single source branch)" in read_text(ROOT / "SOURCE_TARGET.txt"))
check("Gradle includes common and NeoForge only", "include 'common', 'neoforge'" in settings and "fabric" not in settings.lower())
workflow_for_wrapper = read_text(ROOT / ".github/workflows/build-all-versions.yml")
check("CI repairs Gradle wrapper executable permission after checkout", workflow_for_wrapper.count("run: chmod +x gradlew") >= 2)
check("CI invokes Gradle wrapper through bash to avoid ZIP/Git mode loss", "run: bash ./gradlew --no-daemon" in workflow_for_wrapper)
check("source verification repairs wrapper executable permission before validation", 'chmod +x "$ROOT/gradlew"' in read_text(ROOT / "scripts/verify-source.sh"))
wrapper_path = ROOT / "gradlew"
check("Gradle wrapper is stored with Unix executable permission", wrapper_path.is_file() and bool(wrapper_path.stat().st_mode & stat.S_IXUSR))
check("no Fabric module exists", not (ROOT / "fabric").exists())
stale_main_sources = [
    "AutoGenBlock.java", "AutoGenBlockEntity.java", "AutoGenBlockEntityTypeFactory.java", "AutoGenBlockItem.java",
    "NexGensIds.java", "NexGensLevel.java", "NexGensPermissions.java", "NexGensRegistrations.java",
    "client/NexGensNeoForgeClient.java", "mixin/CrafterBlockMixin.java", "recipe/NetheriteAutoGeneratorRecipe.java",
]
check(all(not (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge" / path).exists() for path in stale_main_sources),
      "version-specific Java classes are not duplicated in main source")
check(not (ROOT / "neoforge/src/main/resources/data/nexgens/recipe").exists()
      and not (ROOT / "neoforge/src/main/resources/nexgens-neoforge.mixins.json").exists(),
      "version-specific recipes and Mixin config exist only in selected resource overlays")
check("NeoForge ModDev is used", "net.neoforged.moddev" in root_build and "net.neoforged.moddev" in neo_build)
check("Gradle cleans stale version-specific files before compile/resources", "cleanStaleMainCompatibilityFiles" in neo_build)
check("source set selects exactly one compatibility Java overlay", 'sourceSets.main.java.srcDir("src/compat/${compatibilityBand}/java")' in neo_build)
check("source set selects compatibility resource overlay", 'sourceSets.main.resources.srcDir("src/compat/${compatibilityBand}/resources")' in neo_build)
check("resource profile selects version-specific recipe data", 'sourceSets.main.resources.srcDir("src/compat/${resourceBand}/resources")' in neo_build)
check("mixins and recipes are selected per profile without global exclusions", "exclude 'nexgens-neoforge.mixins.json'" not in neo_build and "exclude 'data/nexgens/recipe/*.json'" not in neo_build)
check("JUnit Jupiter test dependency is pinned", "junit-jupiter:5.11.4" in read_text(ROOT / "common/build.gradle"))
check("JUnit Platform launcher is present for Gradle test runtime", "junit-platform-launcher:1.11.4" in read_text(ROOT / "common/build.gradle"))
check("NeoForge annotation processor/refmap is configured", "org.spongepowered:mixin:0.8.7:processor" in neo_build and "outRefMapFile" in neo_build)

# Exact version profiles, one JAR per profile.
profile_files = sorted((ROOT / "build-profiles").glob("mc1_21_*.properties"))
check("there are exactly eleven profiles (1.21.1 through 1.21.11)", len(profile_files) == 11)
check("all expected profile names exist", {p.stem for p in profile_files} == set(EXPECTED))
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
    check(values.get("minecraft_version_range") == f"[{mc},{mc.rsplit('.',1)[0]}.{int(mc.rsplit('.',1)[1])+1})",
          f"{name} restricts metadata to its exact Minecraft patch")
    check(values.get("resource_band") == ("mc1_21_1" if mc == "1.21.1" else "mc1_21_2_plus"),
          f"{name} selects the correct data-resource format")
    band_dir = ROOT / "neoforge/src/compat" / band / "java/dev/nexgens/neoforge"
    for rel in REQUIRED_ADAPTERS:
        check((band_dir / rel).is_file(), f"{name} has compatibility adapter {rel}")
    mixin_file = ROOT / "neoforge/src/compat" / band / "resources/nexgens-neoforge.mixins.json"
    mixin_data = load_json(mixin_file)
    if mixin_data:
        check("CraftingResultSlotMixin" in mixin_data.get("mixins", []), f"{name} registers counted crafting-table mixin")
        check("CrafterBlockMixin" in mixin_data.get("mixins", []), f"{name} registers Crafter exploit protection")
        is_modern_render = band in {"mc1_21_6_1_21_8", "mc1_21_9_1_21_10", "mc1_21_11"}
        check(("ItemBlockRenderTypesAccessor" in mixin_data.get("client", [])) == is_modern_render,
              f"{name} uses the matching glass render-layer mixin")

# Check Java FQCN uniqueness for every one of the 11 selected source sets.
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
    # No loose Java files should sit directly under compat/<band>/java or wrong package root.
    check(not any(selected.glob("*.java")), f"{name} compatibility classes follow their package folder structure")

# Required version adapter differences.
check("1.21.1 uses legacy CustomData adapter", "CustomData" in read_text(ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlock.java"))
check("1.21.2-1.21.5 uses registerBlock ID/factory/properties signature", ".registerBlock(type.registryId()," in read_text(ROOT / "neoforge/src/compat/mc1_21_2_1_21_5/java/dev/nexgens/neoforge/NexGensRegistrations.java"))
check("1.21.6-1.21.8 uses ValueInput persistence", "ValueInput" in read_text(ROOT / "neoforge/src/compat/mc1_21_6_1_21_8/java/dev/nexgens/neoforge/AutoGenBlockEntity.java"))
check("1.21.6-1.21.8 retains ResourceLocation adapter", "ResourceLocation" in read_text(ROOT / "neoforge/src/compat/mc1_21_6_1_21_8/java/dev/nexgens/neoforge/NexGensIds.java"))
check("1.21.9-1.21.10 uses TypedEntityData", "TypedEntityData" in read_text(ROOT / "neoforge/src/compat/mc1_21_9_1_21_10/java/dev/nexgens/neoforge/AutoGenBlock.java"))
check("1.21.11 uses Identifier adapter", "net.minecraft.resources.Identifier" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensIds.java"))
check("1.21.11 uses permission-set API", "Permissions.COMMANDS_GAMEMASTER" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensPermissions.java"))
check("1.21.11 uses logical-side method API", "level.isClientSide()" in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/NexGensLevel.java"))
check("1.21.11 no longer uses removed EventBusSubscriber.Bus value", "EventBusSubscriber.Bus" not in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/client/NexGensNeoForgeClient.java"))
check("1.21.11 stores portable owner UUID as string", 'tag.putString("Owner", generator.ownerId().toString())' in read_text(ROOT / "neoforge/src/compat/mc1_21_11/java/dev/nexgens/neoforge/AutoGenBlock.java"))

# Shared generator logic, output pools and rarity intervals.
enum_text = read_text(ROOT / "common/src/main/java/dev/nexgens/common/AutoGeneratorType.java")
for key, (registry_id, core, ticks, drops) in EXPECTED_GENERATORS.items():
    pat = rf"(?ms)^\s*{key.upper()}\(.*?(?=^\s*[A-Z_]+\(|^\s*private final)"
    match = re.search(pat, enum_text)
    check(bool(match), f"shared generator enum includes {key}")
    if match:
        body = match.group(0)
        actual = set(re.findall(r'drop\("([^"]+)"', body))
        check(actual == drops, f"{key} output pool matches its design")
        check(re.search(rf",\s*{ticks}\s*,\s*List\.of\(", body) is not None,
              f"{key} production interval is {ticks//20} seconds")
        check(f'"{registry_id}"' in body, f"{key} has the correct registry ID")
        check(f'"{core}"' in body, f"{key} has the correct crafting core block")
legacy_match = re.search(r'(?m)^\s*LEGACY\("auto_cobble_nether_gens".*$', enum_text)
check(legacy_match is not None, "Auto Cobble Nether Gens remains a separate legacy generator")
core_text = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntityCore.java")
check("productionIntervalTicks(config)" in core_text, "production loop uses per-generator intervals")
check("type.isSpecialized() ? type.productionIntervalTicks() : config.intervalTicks()" in core_text,
      "legacy generator keeps server-config interval")
check("intervalSeconds()" in core_text and "Production:" in core_text,
      "generator dashboard displays the selected production interval")
main_mod = read_text(ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java")
check("AUTO_BLOCK = registerBlock(AutoGeneratorType.LEGACY)" in main_mod,
      "Auto Cobble Nether block is registered separately")
check("AUTO_ITEM = registerItem(AutoGeneratorType.LEGACY, AUTO_BLOCK)" in main_mod,
      "Auto Cobble Nether item is registered separately")
check("AUTO_ITEM" in main_mod.split("GENERATOR_ITEMS = List.of(",1)[-1].split(");",1)[0],
      "Auto Cobble Nether remains visible in the Creative Tab with dedicated generators")

# Recipe and resource checks.
main_resources = ROOT / "neoforge/src/main/resources"
compat_resources = ROOT / "neoforge/src/compat/mc1_21_2_plus/resources"
json_files = list(main_resources.rglob("*.json"))
for resource_band in BANDS | {"mc1_21_2_plus"}:
    json_files.extend((ROOT / "neoforge/src/compat" / resource_band / "resources").rglob("*.json"))
for path in json_files:
    load_json(path)
check(len(json_files) >= 40, "all main and version-overlay JSON resources are included")
recipe_dir = ROOT / "neoforge/src/compat/mc1_21_1/resources/data/nexgens/recipe"
recipe_names = {p.stem for p in recipe_dir.glob("*.json")}
expected_recipe_names = {v[0] for v in EXPECTED_GENERATORS.values()} | {"auto_cobble_nether_gens"}
check(recipe_names == expected_recipe_names, "1.21.1 resource band has one recipe per dedicated generator and legacy Auto Cobble Nether")
recipe_dir_212 = compat_resources / "data/nexgens/recipe"
check({p.stem for p in recipe_dir_212.glob("*.json")} == expected_recipe_names,
      "1.21.2+ recipe overlay contains the same complete recipe set")
for source_dir, label in [(recipe_dir, "1.21.1"), (recipe_dir_212, "1.21.2+")]:
    for path in source_dir.glob("*.json"):
        data = load_json(path)
        if data and data.get("type") == "minecraft:crafting_shaped":
            keys = data.get("key", {})
            if label == "1.21.1":
                check(all(isinstance(value, dict) for value in keys.values()), f"{label} recipe {path.name} uses object ingredient encoding")
            else:
                check(all(isinstance(value, str) for value in keys.values()), f"{label} recipe {path.name} uses string ingredient encoding")

for gen in EXPECTED_GENERATORS:
    registry_id = EXPECTED_GENERATORS[gen][0]
    block_model = load_json(main_resources / f"assets/nexgens/models/block/{registry_id}.json")
    if block_model:
        expected_glass = "minecraft:block/tinted_glass" if gen == "netherite" else "minecraft:block/glass"
        check(block_model.get("textures", {}).get("glass") == expected_glass,
              f"{gen} model uses the correct glass texture")
        check(len(block_model.get("elements", [])) >= 12,
              f"{gen} model has the intended multi-part 3D casing")

# Build/package workflow produces a single ZIP containing per-version directories.
workflow = read_text(ROOT / ".github/workflows/build-all-versions.yml")
for profile in EXPECTED:
    check(profile in workflow, f"CI matrix includes {profile}")
check("verify-source:" in workflow and "run: sh scripts/verify-source.sh" in workflow,
      "CI validates the shared source before starting version builds")
check("needs: verify-source" in workflow,
      "all version builds depend on shared source validation")
check("scripts/verify-artifacts.sh" in workflow,
      "CI inspects each compiled NeoForge JAR before upload")
check("needs: build" in workflow and "scripts/package-release.sh" in workflow,
      "combined ZIP waits until every profile build succeeds")
check("scripts/verify-release-package.sh" in workflow,
      "CI verifies the final version-separated ZIP")
package_script = read_text(ROOT / "scripts/package-release.sh")
check('"$STAGING/Minecraft-$mc"' in package_script,
      "release ZIP separates JARs into Minecraft-version folders")
check('NexGens-${VERSION}-MC${mc}-NeoForge.jar' in package_script,
      "release JAR filenames include exact Minecraft version and NeoForge")
check('Expected exactly one compiled artifact named $expected' in package_script,
      "release packager rejects missing or ambiguous version JARs")
release_verifier = read_text(ROOT / "scripts/verify-release-package.sh")
check("Minecraft-$version" in release_verifier and "expected_count=11" in release_verifier,
      "release package verifier requires eleven separate Minecraft folders")

# Public README/changelog requirements, including Minecraft version update section.
readme = read_text(ROOT / "README.md")
for section in ["## 1. Mod Explanation", "## 2. Features", "## 3. Dependencies", "## 4. Recipes", "## 5. Supported Mods and Unsupported Mods", "## 6. Version"]:
    check(section in readme, f"README has required section {section}")
check("NeoForge only" in readme and "1.21.1 through 1.21.11" in readme,
      "README defines loader and Minecraft range")
changelog = read_text(ROOT / "CHANGELOG.md")
check("### Minecraft Version Updates" in changelog and "1.21.1 through 1.21.11" in changelog,
      "CHANGELOG records the Minecraft version update range")
check("## 0.0.2-BETA" in changelog, "CHANGELOG includes current release")

print(f"\nValidation summary: {PASS} passed, {FAIL} failed.")
sys.exit(1 if FAIL else 0)
