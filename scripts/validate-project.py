#!/usr/bin/env python3
"""Validate NexGens 0.0.2-BETA metadata, generator assets, recipes and source wiring."""
from __future__ import annotations
import json
import pathlib
import re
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
    check(props.get("minecraft_version") == "1.21.1", "active root build target is Minecraft 1.21.1")
    check(props.get("java_version") == "21", "active root build uses Java 21")

    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    expected_sections = ["Mod Description", "Features", "Dependencies", "Recipes",
                         "Supported Mods and Unsupported Mods", "Version"]
    actual_sections = [line[3:] for line in readme.splitlines() if line.startswith("## ")]
    check(actual_sections == expected_sections, "README has exactly the required six sections")
    check("0.0.2-BETA" in readme and "26.3 port" in readme,
          "README identifies the beta release and clearly marks the 26.3 port as pending")
    check("not complete or verified" in readme.lower(), "README does not falsely claim the full version range is supported")

    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    check(changelog.startswith("# Changelog\n\n## 0.0.2-BETA"), "CHANGELOG has newest 0.0.2-BETA entry first")
    entries = re.split(r"(?m)^## ", changelog)[1:]
    check(len(entries) >= 2 and entries[1].startswith("0.0.1\n"), "CHANGELOG retains the 0.0.1 history")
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
    check(fabric["depends"]["minecraft"] == "=1.21.1", "Fabric artifact is pinned to Minecraft 1.21.1")
    check(fabric["depends"]["java"] == ">=21" and fabric["depends"]["fabric-api"] == "*",
          "Fabric Java and Fabric API dependencies are declared")

    with (ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml").open("rb") as handle:
        neo = tomllib.load(handle)
    check(neo["mods"][0]["modId"] == "nexgens", "NeoForge mod ID is nexgens")
    check(neo["mods"][0]["version"] == "${mod_version}+mc${minecraft_version}",
          "NeoForge version comes from the root Gradle properties")
    dependencies = neo["dependencies"]["nexgens"]
    mc_dep = next(d for d in dependencies if d["modId"] == "minecraft")
    neo_dep = next(d for d in dependencies if d["modId"] == "neoforge")
    check(mc_dep["versionRange"] == "[1.21.1,1.21.2)", "NeoForge metadata is pinned to Minecraft 1.21.1")
    check(neo_dep["versionRange"] == "[21.1,21.2)", "NeoForge loader range is restricted to 21.1.x")
    neo_mixins = neo.get("mixins", [])
    check(any(entry.get("config") == "nexgens-neoforge.mixins.json" for entry in neo_mixins),
          "NeoForge mixin config is registered in neoforge.mods.toml")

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
        # Common enum declaration + all per-loader assets.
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

            if name != "netherite":
                recipe_path = ROOT / loader / f"src/main/resources/data/nexgens/recipe/{registry_id}.json"
                recipe = load_json(recipe_path)
                check(recipe.get("type") == "minecraft:crafting_shaped", f"{loader} {name} uses a vanilla shaped recipe")
                check(recipe.get("pattern") == ["XXX", "XOX", "DDD"], f"{loader} {name} recipe pattern is correct")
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

    # Counted Netherite recipe must use tinted glass, 4 netherite blocks in each side slot,
    # 2 Diamond Auto Generators in the middle, and obsidian base.
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        recipe_dir = ROOT / loader / "src/main/resources/data/nexgens/recipe"
        recipe = load_json(recipe_dir / "netherite_auto_generator.json")
        check(recipe == {"type": "nexgens:netherite_auto_generator", "category": "misc"},
              f"{loader} Netherite generator uses registered counted recipe serializer")
        java = ROOT / loader / f"src/main/java/dev/nexgens/{package}/recipe/NetheriteAutoGeneratorRecipe.java"
        code = java.read_text(encoding="utf-8")
        check("Items.TINTED_GLASS" in code, f"{loader} Netherite recipe requires tinted glass only")
        check("Items.NETHERITE_BLOCK, 4" in code and "DIAMOND_ITEM" in code and ", 2)" in code,
              f"{loader} Netherite recipe checks 4 Netherite Blocks per side and 2 Diamond Auto Generators")
        mixin_name = "nexgens.mixins.json" if loader == "fabric" else "nexgens-neoforge.mixins.json"
        mixin_config = ROOT / loader / "src/main/resources" / mixin_name
        mixins = load_json(mixin_config)
        check("refmap" in mixins, f"{loader} mixin config declares its runtime refmap")
        check("CraftingResultSlotMixin" in mixins["mixins"], f"{loader} crafting-table extra ingredient consumption mixin is registered")
        check("CrafterBlockMixin" in mixins["mixins"], f"{loader} vanilla Crafter exploit protection mixin is registered")
        result_mixin = ROOT / loader / f"src/main/java/dev/nexgens/{package}/mixin/CraftingResultSlotMixin.java"
        crafter_mixin = ROOT / loader / f"src/main/java/dev/nexgens/{package}/mixin/CrafterBlockMixin.java"
        result_text = result_mixin.read_text(encoding="utf-8")
        crafter_text = crafter_mixin.read_text(encoding="utf-8")
        check("consumeExtra(3, Items.NETHERITE_BLOCK, 3)" in result_text
              and "consumeExtra(5, Items.NETHERITE_BLOCK, 3)" in result_text
              and "consumeExtra(4," in result_text,
              f"{loader} crafting table consumes the additional counted ingredients")
        check("getPotentialResults" in crafter_text and "Optional.empty()" in crafter_text,
              f"{loader} blocks counted Netherite recipe in vanilla Crafter")
        if loader == "neoforge":
            build_text = (ROOT / "neoforge/build.gradle").read_text(encoding="utf-8")
            check("outRefMapFile" in build_text and "org.spongepowered:mixin:0.8.7:processor" in build_text,
                  "NeoForge generates its Mixin refmap with the annotation processor")

    for loader in ("fabric", "neoforge"):
        block_entity = ROOT / loader / f"src/main/java/dev/nexgens/{loader}/AutoGenBlockEntity.java"
        check("generateSpecializedPending" in block_entity.read_text(encoding="utf-8"),
              f"{loader} block entity produces the dedicated type output pools")
        main = ROOT / loader / f"src/main/java/dev/nexgens/{loader}/NexGens{'Fabric' if loader == 'fabric' else 'NeoForge'}.java"
        main_text = main.read_text(encoding="utf-8")
        check("NETHERITE_RECIPE_SERIALIZER" in main_text and "GENERATOR_ITEMS" in main_text,
              f"{loader} registers the special recipe serializer and all generator items")
        check("NexGens 0.0.2-BETA initialized." in main_text,
              f"{loader} startup log matches version 0.0.2-BETA")

    # Ensure discontinued plugin-inspired systems remain removed.
    banned_terms = ("sellwand", "sell system", "sell-prices", "sell-player-multipliers", "EconomySavedData")
    for base in (ROOT / "common/src", ROOT / "fabric/src", ROOT / "neoforge/src", ROOT / "config"):
        for path in base.rglob("*"):
            if path.is_file() and path.suffix in {".java", ".json", ".toml", ".properties"}:
                content = path.read_text(encoding="utf-8", errors="replace").lower()
                for banned in banned_terms:
                    check(banned not in content, f"removed plugin feature reference absent from {path.relative_to(ROOT)} ({banned})")

    # The root metadata must never claim the 26.3 adapter is already supported.
    version_doc = (ROOT / "docs/VERSION_SUPPORT.md").read_text(encoding="utf-8")
    check("26.3: target identified; source port not implemented or compiled" in version_doc,
          "version support doc explicitly marks 26.3 port as pending")
    check("minecraft_version=26.3" not in (ROOT / "gradle.properties").read_text(encoding="utf-8"),
          "26.3 is not incorrectly enabled in the 1.21.1 root build profile")

    print(f"NexGens 0.0.2-BETA validation passed: {CHECKS} checks.")


if __name__ == "__main__":
    main()
