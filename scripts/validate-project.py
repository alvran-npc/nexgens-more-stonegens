#!/usr/bin/env python3
"""Validate NexGens 0.0.2-BETA metadata, resources, compatibility overlays and build matrix."""
from __future__ import annotations

import json
import pathlib
import re
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parents[1]
CHECKS = 0


def check(condition: bool, message: str) -> None:
    global CHECKS
    CHECKS += 1
    if not condition:
        raise SystemExit(f"VALIDATION FAILED: {message}")
    print(f"PASS: {message}")


def properties(path: pathlib.Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if line and not line.startswith(("#", "!")) and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def load_json(path: pathlib.Path):
    return json.loads(path.read_text(encoding="utf-8"))


def main() -> None:
    props = properties(ROOT / "gradle.properties")
    check(props.get("mod_version") == "0.0.2-BETA", "single version source is 0.0.2-BETA")
    check(props.get("release_channel") == "beta", "release channel is beta")
    check(props.get("mc_profile") == "mc1_21_1", "default local profile remains Minecraft 1.21.1")
    wrapper_properties = properties(ROOT / "gradle/wrapper/gradle-wrapper.properties")
    check(wrapper_properties.get("distributionUrl", "").endswith("gradle-9.2.1-bin.zip"),
          "Gradle wrapper distribution is pinned to 9.2.1")
    wrapper_script = (ROOT / "gradlew").read_text(encoding="utf-8")
    check("WRAPPER_PROPERTIES" in wrapper_script and "DISTRIBUTION_URL" in wrapper_script,
          "custom Gradle bootstrap reads the configured wrapper distribution")
    check(not any(key in props for key in ("minecraft_version", "fabric_api_version", "neoforge_version")),
          "loader/version dependencies live in separate profiles, not root properties")
    common_build = (ROOT / "common/build.gradle").read_text(encoding="utf-8")
    check("useJUnitPlatform()" in common_build,
          "common tests are configured to use JUnit Platform")
    check("org.junit.jupiter:junit-jupiter:5.11.4" in common_build,
          "common tests use the pinned JUnit Jupiter dependency")
    check("testRuntimeOnly 'org.junit.platform:junit-platform-launcher:1.11.4'" in common_build,
          "common test runtime includes the JUnit Platform launcher required by Gradle 9")
    verify_script = (ROOT / "scripts/verify-source.sh").read_text(encoding="utf-8")
    check('rm -f "$obsolete"' in verify_script and 'CLEANUP: removed obsolete source:' in verify_script,
          "source verification removes only the known stale version-sensitive recipe files from older extractions")

    expected_versions = [f"1.21.{minor}" for minor in range(1, 12)]
    expected_profiles = [f"mc1_21_{minor}" for minor in range(1, 12)]
    profile_paths = sorted((ROOT / "build-profiles").glob("mc1_21_*.properties"),
                           key=lambda path: int(path.stem.rsplit("_", 1)[1]))
    check([path.stem for path in profile_paths] == expected_profiles,
          "there is one build profile for every Minecraft 1.21.1 through 1.21.11")

    expected_bands = {
        1: "mc1_21_1",
        2: "mc1_21_2_1_21_5", 3: "mc1_21_2_1_21_5", 4: "mc1_21_2_1_21_5",
        5: "mc1_21_2_1_21_5",
        6: "mc1_21_6_1_21_10", 7: "mc1_21_6_1_21_10", 8: "mc1_21_6_1_21_10",
        9: "mc1_21_6_1_21_10", 10: "mc1_21_6_1_21_10", 11: "mc1_21_11",
    }
    for minor, profile_path in enumerate(profile_paths, start=1):
        profile = properties(profile_path)
        expected_mc = expected_versions[minor - 1]
        check(profile.get("minecraft_version") == expected_mc,
              f"{profile_path.name} targets Minecraft {expected_mc}")
        check(profile.get("java_version") == "21", f"{profile_path.name} uses Java 21")
        check(profile.get("fabric_loader_version") and profile.get("fabric_api_version"),
              f"{profile_path.name} declares Fabric loader and API versions")
        check(profile.get("neoforge_version"), f"{profile_path.name} declares a NeoForge version")
        check(profile.get("compatibility_band") == expected_bands[minor],
              f"{profile_path.name} selects the correct compatibility source overlay")
        check(profile.get("minecraft_version_range") == f"[{expected_mc},{'1.21.' + str(minor + 1)})",
              f"{profile_path.name} restricts Minecraft metadata to its exact patch")
        check(profile.get("neoforge_version_range"),
              f"{profile_path.name} declares a NeoForge metadata version range")

    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    expected_sections = ["Mod Description", "Features", "Dependencies", "Recipes",
                         "Supported Mods and Unsupported Mods", "Version"]
    actual_sections = [line[3:] for line in readme.splitlines() if line.startswith("## ")]
    check(actual_sections == expected_sections, "README has exactly the required six sections")
    check("0.0.2-BETA" in readme and "1.21.1` through `1.21.11" in readme,
          "README identifies the beta release and the configured 1.21.x version range")
    check("26.x" in readme and "Not included" in readme,
          "README clearly keeps 26.x outside this source pass")
    check("must compile successfully" in readme,
          "README distinguishes configured profiles from verified support")

    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    check(changelog.startswith("# Changelog\n\n## 0.0.2-BETA"),
          "CHANGELOG has newest 0.0.2-BETA entry first")
    entries = re.split(r"(?m)^## ", changelog)[1:]
    check(len(entries) >= 2 and entries[1].startswith("0.0.1\n"),
          "CHANGELOG retains the 0.0.1 history")
    for entry in entries:
        section_names = [line[4:] for line in entry.splitlines() if line.startswith("### ")]
        check(section_names == ["Mod Changes", "New Features", "New Recipes"],
              f"CHANGELOG entry {entry.splitlines()[0]} uses the three required sections")

    json_files = sorted(ROOT.rglob("*.json"))
    for path in json_files:
        load_json(path)
    check(bool(json_files), f"all {len(json_files)} JSON resources parse")

    fabric = load_json(ROOT / "fabric/src/main/resources/fabric.mod.json")
    check(fabric["id"] == "nexgens", "Fabric mod ID is nexgens")
    check(fabric["version"] == "${version}", "Fabric metadata version comes from Gradle")
    check(fabric["depends"]["minecraft"] == "=${minecraft_version}",
          "Fabric Minecraft dependency is selected from the active profile")
    check(fabric["depends"]["java"] == ">=21"
          and fabric["depends"]["fabric-api"] == ">=${fabric_api_version}"
          and fabric["depends"]["fabricloader"] == ">=${fabric_loader_version}",
          "Fabric Java, loader, and API dependencies are profile-aware")

    with (ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml").open("rb") as handle:
        neo = tomllib.load(handle)
    check(neo["mods"][0]["modId"] == "nexgens", "NeoForge mod ID is nexgens")
    check(neo["mods"][0]["version"] == "${mod_version}+mc${minecraft_version}",
          "NeoForge artifact version is profile-aware")
    dependencies = neo["dependencies"]["nexgens"]
    mc_dep = next(d for d in dependencies if d["modId"] == "minecraft")
    neo_dep = next(d for d in dependencies if d["modId"] == "neoforge")
    check(mc_dep["versionRange"] == "${minecraft_version_range}",
          "NeoForge Minecraft metadata range comes from the active profile")
    check(neo_dep["versionRange"] == "${neoforge_version_range}",
          "NeoForge loader metadata range comes from the active profile")
    check(any(entry.get("config") == "nexgens-neoforge.mixins.json" for entry in neo.get("mixins", [])),
          "NeoForge mixin config is registered in neoforge.mods.toml")

    neo_mixin_config = load_json(ROOT / "neoforge/src/main/resources/nexgens-neoforge.mixins.json")
    check("ItemBlockRenderTypesAccessor" in neo_mixin_config.get("client", []),
          "NeoForge 1.21.6+ layer accessor is registered as a client-only mixin")

    # The ten dedicated variants and their fixed output pools.
    expected_types = {
        "stone": ("stone_auto_generator", "minecraft:stone", {
            "minecraft:stone", "minecraft:cobblestone", "minecraft:granite", "minecraft:andesite",
            "minecraft:diorite", "minecraft:cobbled_deepslate", "minecraft:deepslate"}),
        "coal": ("coal_auto_generator", "minecraft:coal_block", {"minecraft:coal"}),
        "iron": ("iron_auto_generator", "minecraft:iron_block", {"minecraft:raw_iron", "minecraft:iron_nugget"}),
        "copper": ("copper_auto_generator", "minecraft:copper_block", {"minecraft:raw_copper"}),
        "gold": ("gold_auto_generator", "minecraft:gold_block", {"minecraft:raw_gold", "minecraft:gold_nugget"}),
        "diamond": ("diamond_auto_generator", "minecraft:diamond_block", {"minecraft:diamond"}),
        "emerald": ("emerald_auto_generator", "minecraft:emerald_block", {"minecraft:emerald"}),
        "lapis": ("lapis_auto_generator", "minecraft:lapis_block", {"minecraft:lapis_lazuli"}),
        "amethyst": ("amethyst_auto_generator", "minecraft:amethyst_block", {"minecraft:amethyst_shard"}),
        "netherite": ("netherite_auto_generator", "minecraft:netherite_block", {
            "minecraft:stone", "minecraft:cobblestone", "minecraft:granite", "minecraft:andesite",
            "minecraft:diorite", "minecraft:cobbled_deepslate", "minecraft:deepslate"}),
    }
    common_enum = (ROOT / "common/src/main/java/dev/nexgens/common/AutoGeneratorType.java").read_text(encoding="utf-8")
    check("NETHERITE(" in common_enum and "0.0.2-BETA" in common_enum,
          "common AutoGeneratorType declares the current dedicated generator system")

    for name, (registry_id, core_id, expected_drops) in expected_types.items():
        check(f'"{registry_id}"' in common_enum, f"common enum contains {name} generator ID")
        enum_constant = name.upper()
        match = re.search(rf"(?ms)^    {enum_constant}\(.*?(?=^    [A-Z_]+\(|^    private final)", common_enum)
        check(match is not None, f"common enum has a complete {name} generator constant")
        if match:
            actual_drop_ids = set(re.findall(r'drop\("([^"]+)"', match.group(0)))
            check(actual_drop_ids == expected_drops,
                  f"common {name} output pool exactly matches the requested item list")
        for loader in ("fabric", "neoforge"):
            assets = ROOT / loader / "src/main/resources/assets/nexgens"
            blockstate = load_json(assets / f"blockstates/{registry_id}.json")
            block_model = load_json(assets / f"models/block/{registry_id}.json")
            item_model = load_json(assets / f"models/item/{registry_id}.json")
            item_definition = load_json(assets / f"items/{registry_id}.json")
            check(blockstate["variants"][""]["model"] == f"nexgens:block/{registry_id}",
                  f"{loader} {name} blockstate points to its custom model")
            check(block_model["textures"]["base"] == "minecraft:block/obsidian",
                  f"{loader} {name} model uses an obsidian base")
            check(block_model["textures"]["glass"] == "minecraft:block/glass",
                  f"{loader} {name} model uses a glass casing")
            check(block_model["textures"]["core"] == core_id.replace("minecraft:", "minecraft:block/"),
                  f"{loader} {name} model core matches its generator material")
            check(len(block_model["elements"]) >= 12,
                  f"{loader} {name} block model has a multi-part 3D structure")
            check(item_model["parent"] == f"nexgens:block/{registry_id}",
                  f"{loader} {name} item uses its block model")
            check(item_model["display"]["gui"]["scale"][0] < 1.0
                  and item_model["display"]["firstperson_righthand"]["scale"][0] < 1.0,
                  f"{loader} {name} item display is scaled down in GUI and hand")
            check(item_definition["model"]["type"] == "minecraft:model"
                  and item_definition["model"]["model"] == f"nexgens:item/{registry_id}",
                  f"{loader} {name} has the 1.21.4+ item model definition")

            if name != "netherite":
                recipe_path = ROOT / loader / f"src/main/resources/data/nexgens/recipe/{registry_id}.json"
                recipe = load_json(recipe_path)
                check(recipe.get("type") == "minecraft:crafting_shaped",
                      f"{loader} {name} uses a vanilla shaped recipe")
                check(recipe.get("pattern") == ["XXX", "XOX", "DDD"],
                      f"{loader} {name} recipe pattern is correct")
                check(recipe.get("key", {}).get("O", {}).get("item") == core_id,
                      f"{loader} {name} recipe uses its matching core block")
                check(recipe.get("key", {}).get("D", {}).get("item") == "minecraft:obsidian",
                      f"{loader} {name} recipe uses obsidian as its base")
                check(recipe.get("key", {}).get("X", {}).get("tag") == "nexgens:auto_generator_glass",
                      f"{loader} {name} recipe accepts the shared full-glass tag")
                check(recipe.get("result", {}).get("id") == f"nexgens:{registry_id}",
                      f"{loader} {name} recipe produces the correct generator")

    # Both item tags support normal/stained glass and tinted glass.
    for loader in ("fabric", "neoforge"):
        tag = load_json(ROOT / loader / "src/main/resources/data/nexgens/tags/item/auto_generator_glass.json")
        check("minecraft:glass" in tag["values"] and "minecraft:tinted_glass" in tag["values"],
              f"{loader} general generator glass tag includes plain and tinted glass")
        check(all(f"minecraft:{color}_stained_glass" in tag["values"] for color in (
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")),
            f"{loader} general glass tag includes all stained-glass colors")

    # Counted Netherite recipe must use tinted glass, 4 netherite blocks per side,
    # 2 Diamond Auto Generators in the middle, and obsidian base.
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        recipe_dir = ROOT / loader / "src/main/resources/data/nexgens/recipe"
        recipe = load_json(recipe_dir / "netherite_auto_generator.json")
        check(recipe == {"type": "nexgens:netherite_auto_generator", "category": "misc"},
              f"{loader} Netherite generator uses registered counted recipe serializer")
        java = ROOT / loader / f"src/compat/mc1_21_11/java/dev/nexgens/{package}/recipe/NetheriteAutoGeneratorRecipe.java"
        code = java.read_text(encoding="utf-8")
        check("Items.TINTED_GLASS" in code, f"{loader} Netherite recipe requires tinted glass only")
        check("Items.NETHERITE_BLOCK, 4" in code and "DIAMOND_ITEM" in code and ", 2)" in code,
              f"{loader} Netherite recipe checks 4 Netherite Blocks per side and 2 Diamond Auto Generators")
        mixin_name = "nexgens.mixins.json" if loader == "fabric" else "nexgens-neoforge.mixins.json"
        mixins = load_json(ROOT / loader / "src/main/resources" / mixin_name)
        check("refmap" in mixins, f"{loader} mixin config declares its runtime refmap")
        check("CraftingResultSlotMixin" in mixins["mixins"],
              f"{loader} crafting-table extra ingredient consumption mixin is registered")
        check("CrafterBlockMixin" in mixins["mixins"],
              f"{loader} vanilla Crafter exploit protection mixin is registered")
        result_mixin = ROOT / loader / f"src/main/java/dev/nexgens/{package}/mixin/CraftingResultSlotMixin.java"
        result_text = result_mixin.read_text(encoding="utf-8")
        check("consumeExtra(3, Items.NETHERITE_BLOCK, 3)" in result_text
              and "consumeExtra(5, Items.NETHERITE_BLOCK, 3)" in result_text
              and "consumeExtra(4," in result_text,
              f"{loader} crafting table consumes the additional counted ingredients")
        if loader == "neoforge":
            build_text = (ROOT / "neoforge/build.gradle").read_text(encoding="utf-8")
            check("outRefMapFile" in build_text and "org.spongepowered:mixin:0.8.7:processor" in build_text,
                  "NeoForge generates its Mixin refmap with the annotation processor")

    for loader in ("fabric", "neoforge"):
        core = ROOT / loader / f"src/main/java/dev/nexgens/{loader}/AutoGenBlockEntityCore.java"
        check("generateSpecializedPending" in core.read_text(encoding="utf-8"),
              f"{loader} shared block-entity core produces the dedicated type output pools")
        main_name = "NexGensFabric.java" if loader == "fabric" else "NexGensNeoForge.java"
        main = ROOT / loader / f"src/main/java/dev/nexgens/{loader}/{main_name}"
        main_text = main.read_text(encoding="utf-8")
        check("NETHERITE_RECIPE_SERIALIZER" in main_text and "GENERATOR_ITEMS" in main_text,
              f"{loader} registers the special recipe serializer and all generator items")
        check("NexGens 0.0.2-BETA initialized." in main_text,
              f"{loader} startup log matches version 0.0.2-BETA")

    # Recipe serializers are version-scoped because 1.21.11 replaced the legacy serializer.
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        for band in ("mc1_21_1", "mc1_21_2_1_21_5", "mc1_21_6_1_21_10", "mc1_21_11"):
            recipe_java = ROOT / loader / f"src/compat/{band}/java/dev/nexgens/{package}/recipe/NetheriteAutoGeneratorRecipe.java"
            check(recipe_java.is_file(), f"{loader} has a dedicated Netherite recipe adapter for {band}")
        obsolete_recipe = ROOT / loader / f"src/main/java/dev/nexgens/{package}/recipe/NetheriteAutoGeneratorRecipe.java"
        if obsolete_recipe.exists():
            print(
                f"DETAIL: obsolete shared recipe class found: {obsolete_recipe.relative_to(ROOT)}",
                file=sys.stderr,
            )
            print(
                "DETAIL: this class must exist only under src/compat/<version-band>/java. "
                "Use a fresh extraction of the latest source ZIP or delete this stale file.",
                file=sys.stderr,
            )
        check(not obsolete_recipe.exists(),
              f"{loader} has no stale version-sensitive Netherite recipe class in src/main/java")

    # Compatibility adapters are kept thin; the production pools remain in the loader core.
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        base = ROOT / loader / "src/compat"
        legacy_be = (base / "mc1_21_1" / "java" / f"dev/nexgens/{package}/AutoGenBlockEntity.java").read_text(encoding="utf-8")
        middle_be = (base / "mc1_21_2_1_21_5" / "java" / f"dev/nexgens/{package}/AutoGenBlockEntity.java").read_text(encoding="utf-8")
        modern_be = (base / "mc1_21_6_shared" / "java" / f"dev/nexgens/{package}/AutoGenBlockEntity.java").read_text(encoding="utf-8")
        latest_ids = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/NexGensIds.java").read_text(encoding="utf-8")
        legacy_crafter = (base / "mc1_21_1" / "java" / f"dev/nexgens/{package}/mixin/CrafterBlockMixin.java").read_text(encoding="utf-8")
        middle_crafter = (base / "mc1_21_2_1_21_5" / "java" / f"dev/nexgens/{package}/mixin/CrafterBlockMixin.java").read_text(encoding="utf-8")
        modern_crafter = (base / "mc1_21_6_shared" / "java" / f"dev/nexgens/{package}/mixin/CrafterBlockMixin.java").read_text(encoding="utf-8")
        check("saveAdditional(CompoundTag" in legacy_be and "loadAdditional(CompoundTag" in legacy_be,
              f"{loader} 1.21.1 adapter retains legacy CompoundTag persistence")
        check("saveAdditional(CompoundTag" in middle_be and "loadAdditional(CompoundTag" in middle_be,
              f"{loader} 1.21.2-1.21.5 adapter retains legacy CompoundTag persistence")
        check("ValueOutput" in modern_be and "ValueInput" in modern_be,
              f"{loader} 1.21.6+ shared adapter uses Value I/O persistence")
        check("net.minecraft.resources.Identifier" in latest_ids and "Identifier.tryParse" in latest_ids,
              f"{loader} 1.21.11 adapter uses the renamed Identifier class")
        check("ItemInteractionResult" in (base / "mc1_21_1" / "java" / f"dev/nexgens/{package}/AutoGenBlock.java").read_text(encoding="utf-8")
              if (base / "mc1_21_1" / "java" / f"dev/nexgens/{package}/AutoGenBlock.java").exists()
              else "ItemInteractionResult" in (ROOT / loader / f"src/main/java/dev/nexgens/{package}/AutoGenBlock.java").read_text(encoding="utf-8"),
              f"{loader} 1.21.1 keeps the legacy item-interaction result method")
        check("InteractionResult.SUCCESS_SERVER" in (base / "mc1_21_2_1_21_5" / "java" / f"dev/nexgens/{package}/AutoGenBlock.java").read_text(encoding="utf-8"),
              f"{loader} 1.21.2-1.21.5 adapter uses the unified InteractionResult API")
        check((base / "mc1_21_6_shared" / "java" / f"dev/nexgens/{package}/AutoGenBlock.java").is_file(),
              f"{loader} 1.21.6+ uses the shared modern block interaction adapter")
        build_text = (ROOT / loader / "build.gradle").read_text(encoding="utf-8")
        check("src/compat/${compatibilityBand}/java" in build_text,
              f"{loader} Gradle source set selects the version compatibility overlay")
        check("obsoleteRecipeSource.canonicalFile" in build_text,
              f"{loader} Gradle excludes the exact stale main-source Netherite recipe")
        check("mc1_21_6_shared/java" in build_text,
              f"{loader} 1.21.6-1.21.10 builds include shared modern adapters")
        latest_block = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/AutoGenBlock.java").read_text(encoding="utf-8")
        latest_permissions = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/NexGensPermissions.java").read_text(encoding="utf-8")
        latest_side = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/NexGensLevelUtil.java").read_text(encoding="utf-8")
        latest_recipe = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/recipe/NetheriteAutoGeneratorRecipe.java").read_text(encoding="utf-8")
        check("affectNeighborsAfterRemoval" in latest_block and "onRemove(" not in latest_block,
              f"{loader} 1.21.11 uses the replacement block-removal lifecycle hook")
        check("Permission.HasCommandLevel" in latest_permissions and ".permissions().hasPermission(" in latest_permissions,
              f"{loader} 1.21.11 uses the permission-set API")
        check("level.isClientSide()" in latest_side,
              f"{loader} 1.21.11 uses the logical-side accessor method")
        check("CustomRecipe.Serializer" in latest_recipe and "SimpleCraftingRecipeSerializer" not in latest_recipe,
              f"{loader} 1.21.11 uses the updated custom recipe serializer")
        latest_client = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/client" / ("NexGensFabricClient.java" if loader == "fabric" else "NexGensNeoForgeClient.java"))
        latest_item = (ROOT / loader / f"src/main/java/dev/nexgens/{package}/AutoGenBlockItem.java").read_text(encoding="utf-8")
        latest_core = (ROOT / loader / f"src/main/java/dev/nexgens/{package}/AutoGenBlockEntityCore.java").read_text(encoding="utf-8")
        check("DataComponents.CUSTOM_DATA" in latest_item and "BLOCK_ENTITY_DATA" not in latest_item,
              f"{loader} stores portable generator data in the custom-data item component")
        check("applyPortableDataFields" in latest_core and "readPortableOwnerId" not in latest_core,
              f"{loader} delegates portable item data parsing to the version adapter")
        latest_be = (base / "mc1_21_11" / "java" / f"dev/nexgens/{package}/AutoGenBlockEntity.java").read_text(encoding="utf-8")
        check('tag.getString("Mode").orElse("COBBLE")' in latest_be
              and 'tag.getIntArray("Owner").orElse(new int[0])' in latest_be,
              f"{loader} 1.21.11 uses Optional-aware portable CompoundTag reads")
        check("private final AutoGenBlockEntityCore generator;" in latest_core,
              f"{loader} dashboard and storage containers accept the shared block-entity core")
        build_text = (ROOT / loader / "build.gradle").read_text(encoding="utf-8")
        check("obsoleteRecipeSource.canonicalFile" in build_text,
              f"{loader} Gradle excludes the exact stale main-source recipe file")
        check('player.getName().getString()' in latest_core,
              f"{loader} resolves owner names through the current entity name component API")
        if loader == "neoforge":
            subscriber = latest_client.read_text(encoding="utf-8")
            check("EventBusSubscriber.Bus" not in subscriber and "value = Dist.CLIENT" in subscriber,
                  "NeoForge 1.21.11 uses the simplified client event subscriber annotation")


    # Each selected source set must contain exactly one definition for version-sensitive classes.
    for minor in range(1, 12):
        profile = properties(ROOT / "build-profiles" / f"mc1_21_{minor}.properties")
        band = profile["compatibility_band"]
        for loader in ("fabric", "neoforge"):
            source_roots = [ROOT / loader / "src/main/java", ROOT / loader / "src/compat" / band / "java"]
            if band == "mc1_21_6_1_21_10":
                source_roots.append(ROOT / loader / "src/compat/mc1_21_6_shared/java")
            source_locations: dict[str, list[pathlib.Path]] = {}
            for source_root in source_roots:
                if not source_root.is_dir():
                    continue
                for java_file in source_root.rglob("*.java"):
                    relative = java_file.relative_to(source_root).as_posix()
                    # Gradle source roots are merged into one output directory. Compare paths
                    # case-insensitively as well, because Windows checkouts cannot keep two
                    # files whose paths differ only by letter case.
                    source_locations.setdefault(relative.casefold(), []).append(java_file)
            duplicate_locations = {
                key: paths for key, paths in source_locations.items() if len(paths) > 1
            }
            if duplicate_locations:
                print(
                    f"DETAIL: duplicate Java source paths for {loader} Minecraft 1.21.{minor}:",
                    file=sys.stderr,
                )
                for paths in duplicate_locations.values():
                    for java_file in paths:
                        print(f"  - {java_file.relative_to(ROOT)}", file=sys.stderr)
                print(
                    "DETAIL: remove stale version-specific classes from src/main/java; "
                    "keep them only in the selected src/compat/<band>/java overlay.",
                    file=sys.stderr,
                )
            check(not duplicate_locations,
                  f"{loader} Minecraft 1.21.{minor} source set has no duplicate Java classes")
            for required in (
                f"dev/nexgens/{loader}/AutoGenBlock.java",
                f"dev/nexgens/{loader}/AutoGenBlockEntity.java",
                f"dev/nexgens/{loader}/client/" + ("NexGensFabricClient.java" if loader == "fabric" else "NexGensNeoForgeClient.java"),
                f"dev/nexgens/{loader}/NexGensIds.java",
                f"dev/nexgens/{loader}/mixin/CrafterBlockMixin.java",
            ):
                count = sum((root / required).is_file() for root in source_roots)
                check(count == 1,
                      f"{loader} Minecraft 1.21.{minor} source set has exactly one {required.rsplit('/', 1)[-1]}")

    # The shared block-entity core delegates portable item parsing to version adapters.
    for loader in ("fabric", "neoforge"):
        package = f"dev/nexgens/{loader}"
        for band in ("mc1_21_1", "mc1_21_2_1_21_5", "mc1_21_6_shared", "mc1_21_11"):
            adapter = ROOT / loader / f"src/compat/{band}/java/{package}/AutoGenBlockEntity.java"
            adapter_text = adapter.read_text(encoding="utf-8")
            check("applyPortableDataFields(CompoundTag tag)" in adapter_text,
                  f"{loader} {band} block-entity adapter handles portable item data")
            if band == "mc1_21_11":
                check('tag.getString("OwnerName").orElse("Unknown")' in adapter_text
                      and 'tag.getIntArray("Owner").orElse(new int[0])' in adapter_text,
                      f"{loader} {band} handles Optional-returning CompoundTag methods")

    fabric_modern_client = (ROOT / "fabric/src/compat/mc1_21_6_shared/java/dev/nexgens/fabric/client/NexGensFabricClient.java").read_text(encoding="utf-8")
    check("net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap" in fabric_modern_client
          and "BlockRenderLayerMap.putBlocks" in fabric_modern_client
          and "ChunkSectionLayer.TRANSLUCENT" in fabric_modern_client,
          "Fabric 1.21.6+ uses the relocated static translucent block-layer API")
    neo_modern_client = (ROOT / "neoforge/src/compat/mc1_21_6_shared/java/dev/nexgens/neoforge/client/NexGensNeoForgeClient.java").read_text(encoding="utf-8")
    neo_layer_accessor = (ROOT / "neoforge/src/compat/mc1_21_6_shared/java/dev/nexgens/neoforge/mixin/ItemBlockRenderTypesAccessor.java").read_text(encoding="utf-8")
    check("ItemBlockRenderTypesAccessor.nexgens$getTypeByBlock()" in neo_modern_client
          and "ChunkSectionLayer.TRANSLUCENT" in neo_modern_client,
          "NeoForge 1.21.6+ assigns translucent chunk layers during client setup")
    check("TYPE_BY_BLOCK" in neo_layer_accessor
          and "Map<Block, ChunkSectionLayer>" in neo_layer_accessor,
          "NeoForge modern client accessor targets the version-correct block layer map type")

    # Loader-specific block-entity type registration changed in NeoForge 1.21.2.
    neo_old_factory = (ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/AutoGenBlockEntityTypeFactory.java").read_text(encoding="utf-8")
    neo_new_factory = (ROOT / "neoforge/src/compat/mc1_21_2_1_21_5/java/dev/nexgens/neoforge/AutoGenBlockEntityTypeFactory.java").read_text(encoding="utf-8")
    check("BlockEntityType.Builder" in neo_old_factory,
          "NeoForge 1.21.1 uses the builder-based BlockEntityType factory")
    check("new BlockEntityType<>" in neo_new_factory,
          "NeoForge 1.21.2+ uses the direct BlockEntityType constructor")
    fabric_main = (ROOT / "fabric/src/main/java/dev/nexgens/fabric/NexGensFabric.java").read_text(encoding="utf-8")
    check("FabricBlockEntityTypeBuilder.create" in fabric_main,
          "Fabric uses its public FabricBlockEntityTypeBuilder for all 1.21.x versions")

    # Ensure discontinued plugin-inspired systems remain removed.
    banned_terms = ("sellwand", "sell system", "sell-prices", "sell-player-multipliers", "economysaveddata")
    for base in (ROOT / "common/src", ROOT / "fabric/src", ROOT / "neoforge/src", ROOT / "config"):
        for path in base.rglob("*"):
            if path.is_file() and path.suffix in {".java", ".json", ".toml", ".properties"}:
                content = path.read_text(encoding="utf-8", errors="replace").lower()
                for banned in banned_terms:
                    check(banned not in content,
                          f"removed plugin feature reference absent from {path.relative_to(ROOT)} ({banned})")

    version_doc = (ROOT / "docs/VERSION_SUPPORT.md").read_text(encoding="utf-8")
    check("| 1.21.1 | 21 |" in version_doc and "| 1.21.11 | 21 |" in version_doc,
          "version support doc contains the start and end of the 1.21.x matrix")
    check("26.x is not part of this 1.21.x source pass" in version_doc,
          "version support doc keeps 26.x outside this source pass")
    check("all 22 loader/version build jobs pass" in version_doc,
          "version support doc requires all 22 loader/version builds to pass")

    workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
    check("build-loader:" in workflow and "loader: [fabric, neoforge]" in workflow,
          "CI builds Fabric and NeoForge as separate loader jobs")
    for minor in range(1, 12):
        check(f"minecraft: '1.21.{minor}'" in workflow and f"profile: 'mc1_21_{minor}'" in workflow,
              f"CI matrix contains both loaders for Minecraft 1.21.{minor}")
    check("scripts/verify-artifacts.sh ${{ matrix.loader }} ${{ matrix.profile }}" in workflow,
          "CI verifies the correct selected Minecraft profile for every loader artifact")
    check("net.fabricmc.fabric-loom-remap" in (ROOT / "build.gradle").read_text(encoding="utf-8"),
          "build uses the Fabric Loom remapping plugin for obfuscated 1.21.x versions")

    print(f"NexGens 0.0.2-BETA validation passed: {CHECKS} checks.")


if __name__ == "__main__":
    main()
