#!/usr/bin/env python3
"""Validate the NexGens 0.0.2-BETA Minecraft 1.21.2 NeoForge branch."""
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
        raise SystemExit(f"FAIL: {message}")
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
    check(props.get("mod_version") == "0.0.2-BETA", "release version is 0.0.2-BETA")
    check(props.get("release_channel") == "beta", "release channel is beta")
    check(props.get("minecraft_version") == "1.21.2", "Minecraft target is pinned to 1.21.2")
    check(props.get("java_version") == "21", "Java target is 21")
    check(props.get("neoforge_version") == "21.2.1-beta", "NeoForge build dependency is pinned to 21.2.1-beta")
    check(not any(k.startswith("fabric_") for k in props), "no Fabric loader/API properties remain")

    settings = (ROOT / "settings.gradle").read_text(encoding="utf-8")
    check("include 'common', 'neoforge'" in settings, "Gradle includes only common and NeoForge modules")
    check("fabric" not in settings.lower(), "settings contain no Fabric plugin repository or module")
    root_build = (ROOT / "build.gradle").read_text(encoding="utf-8")
    check("net.neoforged.moddev" in root_build and "fabric-loom" not in root_build,
          "root build configures NeoForge ModDev only")
    check("':common:build', ':neoforge:build'" in root_build,
          "buildAll builds common logic and the NeoForge artifact only")
    check(not (ROOT / "fabric").exists(), "Fabric module has been removed from the source project")

    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    expected_sections = ["Mod Explanation", "Features", "Dependencies", "Recipes",
                         "Supported Mods and Unsupported Mods", "Version"]
    actual_sections = [line[3:] for line in readme.splitlines() if line.startswith("## ")]
    check(actual_sections == expected_sections, "README has exactly the six required sections")
    check("1.21.2" in readme and "only" in readme.lower(), "README states Minecraft 1.21.2 only")
    check("NeoForge only" in readme, "README states NeoForge only")
    check("Fabric" in readme and "Unsupported" in readme,
          "README explicitly identifies Fabric as unsupported")

    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    check(changelog.startswith("# Changelog\n\n## 0.0.2-BETA"), "CHANGELOG starts with 0.0.2-BETA")
    check("Minecraft version update: this `mc1.21.2` branch targets Minecraft 1.21.2 only" in changelog,
          "CHANGELOG explicitly records the Minecraft 1.21.2 branch target")
    check("Stone 1s, Coal 2s, Copper 3s, Iron 4s" in changelog and "Netherite 60s" in changelog,
          "CHANGELOG lists the new rarity-based generator production times")
    entries = re.split(r"(?m)^## ", changelog)[1:]
    check(len(entries) >= 2 and entries[1].startswith("0.0.1\n"), "CHANGELOG retains 0.0.1 history")
    for entry in entries:
        headings = [line[4:] for line in entry.splitlines() if line.startswith("### ")]
        check(headings == ["Mod Changes", "New Features", "New Recipes"],
              f"CHANGELOG entry {entry.splitlines()[0]} has only the three user-facing sections")

    json_files = sorted(ROOT.rglob("*.json"))
    for path in json_files:
        load_json(path)
    check(bool(json_files), f"all {len(json_files)} JSON resources parse")

    with (ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml").open("rb") as handle:
        neo = tomllib.load(handle)
    check(neo["mods"][0]["modId"] == "nexgens", "NeoForge mod ID is nexgens")
    check(neo["mods"][0]["version"] == "${mod_version}+mc${minecraft_version}",
          "NeoForge metadata version comes from Gradle properties")
    deps = neo["dependencies"]["nexgens"]
    mc_dep = next(d for d in deps if d["modId"] == "minecraft")
    neo_dep = next(d for d in deps if d["modId"] == "neoforge")
    check(mc_dep["versionRange"] == "[1.21.2,1.21.3)", "NeoForge metadata accepts Minecraft 1.21.2 only")
    check(neo_dep["versionRange"] == "[21.2,21.3)", "NeoForge metadata requires the 21.2 loader line")
    check(any(m.get("config") == "nexgens-neoforge.mixins.json" for m in neo.get("mixins", [])),
          "NeoForge metadata registers the mixin config")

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
            "minecraft:ancient_debris", "minecraft:netherite_scrap"}),
    }
    common_enum = (ROOT / "common/src/main/java/dev/nexgens/common/AutoGeneratorType.java").read_text(encoding="utf-8")
    check("NETHERITE(" in common_enum and "0.0.2-BETA" in common_enum,
          "common AutoGeneratorType contains the dedicated generator set")
    production_times = {
        "STONE": 20, "COAL": 40, "COPPER": 60, "IRON": 80, "LAPIS": 120,
        "GOLD": 160, "AMETHYST": 200, "DIAMOND": 300, "EMERALD": 400, "NETHERITE": 1200
    }
    time_positions = []
    for generator_name, expected_ticks in production_times.items():
        match = re.search(rf"(?m)^    {generator_name}\([^\n]*, (\d+), List\.of\(", common_enum)
        check(match is not None and int(match.group(1)) == expected_ticks,
              f"{generator_name} generator production interval is {expected_ticks} ticks")
        time_positions.append(expected_ticks)
    check(all(left < right for left, right in zip(time_positions, time_positions[1:])),
          "specialized generator intervals strictly increase by rarity tier")
    check(re.search(r"LEGACY\([^\n]*, 0, List\.of\(\)\)", common_enum) is not None,
          "legacy Auto Cobble Nether Gens keeps the server-configured interval")
    assets = ROOT / "neoforge/src/main/resources/assets/nexgens"
    recipes_dir = ROOT / "neoforge/src/main/resources/data/nexgens/recipe"

    for name, (registry_id, core_id, expected_drops) in expected_types.items():
        check(f'"{registry_id}"' in common_enum, f"common enum contains {name} generator ID")
        enum_match = re.search(rf"(?ms)^    {name.upper()}\(.*?(?=^    [A-Z_]+\(|^    private final)", common_enum)
        check(enum_match is not None, f"common enum has a complete {name} generator constant")
        if enum_match:
            actual_drops = set(re.findall(r'drop\("([^"]+)"', enum_match.group(0)))
            check(actual_drops == expected_drops, f"{name} output pool matches the requested items")

        blockstate = load_json(assets / f"blockstates/{registry_id}.json")
        block_model = load_json(assets / f"models/block/{registry_id}.json")
        item_model = load_json(assets / f"models/item/{registry_id}.json")
        check(blockstate["variants"][""]["model"] == f"nexgens:block/{registry_id}",
              f"NeoForge {name} blockstate points to its model")
        check(block_model["textures"]["base"] == "minecraft:block/obsidian",
              f"NeoForge {name} model has an obsidian base")
        expected_glass = "minecraft:block/tinted_glass" if name == "netherite" else "minecraft:block/glass"
        check(block_model["textures"]["glass"] == expected_glass,
              f"NeoForge {name} model has the correct glass casing texture")
        glass_faces = [face for element in block_model["elements"]
                       for face in element.get("faces", {}).values() if face.get("texture") == "#glass"]
        check(bool(glass_faces) and all(face.get("uv") == [0, 0, 16, 16] for face in glass_faces),
              f"NeoForge {name} glass faces display the full glass texture")
        check(block_model["textures"]["core"] == core_id.replace("minecraft:", "minecraft:block/"),
              f"NeoForge {name} model core matches its material")
        check(len(block_model["elements"]) >= 12, f"NeoForge {name} model is a multi-part 3D block")
        check(item_model["parent"] == f"nexgens:block/{registry_id}",
              f"NeoForge {name} item uses its block model")
        check(item_model["display"]["gui"]["scale"][0] < 1.0
              and item_model["display"]["firstperson_righthand"]["scale"][0] < 1.0,
              f"NeoForge {name} item display is reduced in GUI and hand")

        if name != "netherite":
            recipe = load_json(recipes_dir / f"{registry_id}.json")
            check(recipe.get("type") == "minecraft:crafting_shaped", f"NeoForge {name} uses a shaped recipe")
            check(recipe.get("pattern") == ["XXX", "XOX", "DDD"], f"NeoForge {name} recipe pattern is correct")
            check(recipe.get("key", {}).get("O") == core_id,
                  f"NeoForge {name} recipe uses its matching core block in 1.21.2 string format")
            check(recipe.get("key", {}).get("D") == "minecraft:obsidian",
                  f"NeoForge {name} recipe uses obsidian in 1.21.2 string format")
            check(recipe.get("key", {}).get("X") == "#nexgens:auto_generator_glass",
                  f"NeoForge {name} recipe uses the shared glass tag in 1.21.2 string format")
            check(recipe.get("result", {}).get("id") == f"nexgens:{registry_id}",
                  f"NeoForge {name} recipe outputs the correct generator")

    legacy_type = re.search(r'(?m)^    LEGACY\("auto_cobble_nether_gens"', common_enum)
    check(legacy_type is not None, "original Auto Cobble Nether Gens type remains registered")
    legacy_recipe = load_json(recipes_dir / "auto_cobble_nether_gens.json")
    check(legacy_recipe.get("result", {}).get("id") == "nexgens:auto_cobble_nether_gens",
          "original Auto Cobble Nether Gens crafting recipe remains available")
    check(legacy_recipe.get("pattern") == ["QQQ", "NUE", "OOO"],
          "original Auto Cobble Nether Gens keeps its original crafting pattern")
    check(legacy_recipe.get("key", {}).get("Q") == "minecraft:smooth_stone"
          and legacy_recipe.get("key", {}).get("O") == "minecraft:obsidian",
          "legacy recipe ingredients use the 1.21.2 string format")
    legacy_blockstate = load_json(assets / "blockstates/auto_cobble_nether_gens.json")
    legacy_block_model = load_json(assets / "models/block/auto_cobble_nether_gens.json")
    legacy_item_model = load_json(assets / "models/item/auto_cobble_nether_gens.json")
    check(legacy_blockstate["variants"][""]["model"] == "nexgens:block/auto_cobble_nether_gens",
          "original Auto Cobble Nether Gens blockstate remains linked to its model")
    check(bool(legacy_block_model.get("elements")) and legacy_item_model.get("parent") == "nexgens:block/auto_cobble_nether_gens",
          "original Auto Cobble Nether Gens retains its 3D block and item models")
    main_registration = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8")
    check(re.search(r'GENERATOR_ITEMS\s*=\s*List\.of\(AUTO_ITEM,', main_registration) is not None,
          "original Auto Cobble Nether Gens item remains in the creative tab as a separate choice")
    check("AUTO_BLOCK" in main_registration and "AUTO_ITEM" in main_registration,
          "original Auto Cobble Nether Gens block and item remain registered")

    glass_tag = load_json(ROOT / "neoforge/src/main/resources/data/nexgens/tags/item/auto_generator_glass.json")
    check("minecraft:glass" in glass_tag["values"] and "minecraft:tinted_glass" in glass_tag["values"],
          "glass tag includes regular and tinted glass")
    colors = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
              "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
    check(all(f"minecraft:{color}_stained_glass" in glass_tag["values"] for color in colors),
          "glass tag includes all stained-glass colors")

    special_recipe = load_json(recipes_dir / "netherite_auto_generator.json")
    check(special_recipe == {"type": "nexgens:netherite_auto_generator", "category": "misc"},
          "Netherite recipe uses the registered special recipe serializer")
    recipe_java = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/recipe/NetheriteAutoGeneratorRecipe.java").read_text(encoding="utf-8")
    check("Items.TINTED_GLASS" in recipe_java, "Netherite recipe requires tinted glass")
    check("Items.NETHERITE_BLOCK, 4" in recipe_java and "DIAMOND_ITEM" in recipe_java and ", 2)" in recipe_java,
          "Netherite recipe checks four Netherite Blocks per side and two Diamond Auto Generators")

    mixin_config = load_json(ROOT / "neoforge/src/main/resources/nexgens-neoforge.mixins.json")
    check("refmap" in mixin_config, "NeoForge mixin config declares its refmap")
    check("CraftingResultSlotMixin" in mixin_config["mixins"], "counted recipe ingredient-consumption mixin is registered")
    check("CrafterBlockMixin" in mixin_config["mixins"], "vanilla Crafter protection mixin is registered")
    result_mixin = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/mixin/CraftingResultSlotMixin.java").read_text(encoding="utf-8")
    crafter_mixin = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/mixin/CrafterBlockMixin.java").read_text(encoding="utf-8")
    check("consumeExtra(3, Items.NETHERITE_BLOCK, 3)" in result_mixin
          and "consumeExtra(5, Items.NETHERITE_BLOCK, 3)" in result_mixin
          and "consumeExtra(4," in result_mixin,
          "crafting-table result consumes counted Netherite ingredients")
    check("getPotentialResults" in crafter_mixin and "Optional.empty()" in crafter_mixin
          and "ServerLevel level" in crafter_mixin,
          "vanilla Crafter hook uses the 1.21.2 ServerLevel signature")

    neoforge_build = (ROOT / "neoforge/build.gradle").read_text(encoding="utf-8")
    check("outRefMapFile" in neoforge_build and "org.spongepowered:mixin:0.8.7:processor" in neoforge_build,
          "NeoForge build generates the Mixin refmap")
    block_entity = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntity.java").read_text(encoding="utf-8")
    check("generateSpecializedPending" in block_entity, "NeoForge block entity generates dedicated output pools")
    check("type.productionIntervalTicks()" in block_entity and "config.intervalTicks()" in block_entity,
          "NeoForge ticking applies per-type intervals and keeps the legacy config interval")
    check("generator.intervalSeconds()" in block_entity,
          "generator dashboard displays the active production time in seconds")
    item_lore = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockItem.java").read_text(encoding="utf-8")
    check('case NETHERITE -> "Produces Ancient Debris and Netherite Scrap."' in item_lore,
          "Netherite Auto Generator lore matches its Ancient Debris and Netherite Scrap output")
    check('case LEGACY -> "Switches between Overworld Cobble and Nether Basalt generation modes."' in item_lore,
          "Auto Cobble Nether Gens lore describes the retained Cobble and Nether modes")
    check("Production time: %.0f seconds per output." in item_lore,
          "generator item lore displays the rarity-based production time")
    main = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8")
    check("NETHERITE_RECIPE_SERIALIZER" in main and "GENERATOR_ITEMS" in main,
          "NeoForge registers the special serializer and all generator items")
    check("BLOCKS.registerBlock" in main and "ITEMS.registerItem" in main,
          "1.21.2 registry helpers assign mandatory block and item ids")
    block_registration = re.search(
        r"(?s)private static Supplier<AutoGenBlock> registerBlock\(AutoGeneratorType type\) \{(.*?)\n    \}", main
    )
    check(block_registration is not None
          and "BlockBehaviour.Properties.of().strength(50.0F, 1200.0F)" in block_registration.group(1)
          and "properties -> properties.strength" not in block_registration.group(1),
          "NeoForge 21.2 block registration passes a concrete Properties instance")
    check("new BlockEntityType<>(AutoGenBlockEntity::new" in main and "BlockEntityType.Builder" not in main,
          "block entity type uses the direct 1.21.2 constructor")
    block_java = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlock.java").read_text(encoding="utf-8")
    check("protected InteractionResult useItemOn" in block_java and "ItemInteractionResult" not in block_java
          and ".withoutItem()" in block_java,
          "block item interaction uses the unified 1.21.2 InteractionResult API")
    check("new CustomRecipe.Serializer<>" in recipe_java and "SimpleCraftingRecipeSerializer" not in recipe_java,
          "Netherite recipe uses the 1.21.2 CustomRecipe serializer")
    check("getResultItem(" not in recipe_java and "canCraftInDimensions(" not in recipe_java,
          "Netherite recipe removes methods replaced by the 1.21.2 recipe display API")
    all_shaped_recipes = [load_json(path) for path in recipes_dir.glob("*.json")
                          if load_json(path).get("type") == "minecraft:crafting_shaped"]
    check(bool(all_shaped_recipes) and all(
        isinstance(value, str) for recipe in all_shaped_recipes
        for value in recipe.get("key", {}).values()),
        "all shaped recipe ingredients use the 1.21.2 string-based format")
    check("NexGens 0.0.2-BETA initialized." in main, "NeoForge startup log matches release version")
    check("AUTO_ITEM" in main and "GENERATOR_ITEMS" in main,
          "creative tab registration includes the legacy Auto Cobble Nether Gens item")

    # Ensure the loader-only source package and configs do not contain Fabric code.
    source_roots = [ROOT / "common/src", ROOT / "neoforge/src"]
    fabric_refs = []
    banned_terms = ("sellwand", "sell system", "sell-prices", "sell-player-multipliers", "EconomySavedData")
    banned_hits = []
    for base in source_roots:
        for path in base.rglob("*"):
            if not path.is_file() or path.suffix not in {".java", ".json", ".toml", ".properties"}:
                continue
            content = path.read_text(encoding="utf-8", errors="replace")
            relative = str(path.relative_to(ROOT))
            if "net.fabricmc" in content or "dev.nexgens.fabric" in content:
                fabric_refs.append(relative)
            lower = content.lower()
            for banned in banned_terms:
                if banned.lower() in lower:
                    banned_hits.append(f"{relative}: {banned}")
    check(not fabric_refs, "no Fabric imports or source references remain")
    check(not banned_hits, "removed economy and selling systems are absent from source/resources")

    workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
    check(":neoforge:build" in workflow and ":fabric:build" not in workflow,
          "CI builds NeoForge only")
    check("neoforge/build/libs/*.jar" in workflow and "fabric/build/libs" not in workflow,
          "CI uploads NeoForge artifact only")
    print(f"NexGens 0.0.2-BETA Minecraft 1.21.2 NeoForge validation passed: {CHECKS} checks.")


if __name__ == "__main__":
    main()
