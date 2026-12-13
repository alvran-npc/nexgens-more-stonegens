#!/usr/bin/env python3
"""Validate NexGens resource structure and version declarations without Gradle."""
from __future__ import annotations

import json
import pathlib
import tomllib

ROOT = pathlib.Path(__file__).resolve().parents[1]


def read_properties(path: pathlib.Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith(("#", "!")) or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def check(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(f"VALIDATION FAILED: {message}")
    print(f"PASS: {message}")


def main() -> None:
    readme_text = (ROOT / "README.md").read_text(encoding="utf-8")
    expected_readme_sections = ["Mod Description", "Features", "Dependencies", "Recipes",
                                "Supported Mods and Unsupported Mods", "Version"]
    actual_readme_sections = [line[3:] for line in readme_text.splitlines() if line.startswith("## ")]
    check(actual_readme_sections == expected_readme_sections,
          "player-facing README keeps the required six-section order")

    props = read_properties(ROOT / "gradle.properties")
    mod_version = props.get("mod_version")
    mc_version = props.get("minecraft_version")
    check(mod_version == "0.0.1-BETA", "mod version is centralized as 0.0.1-BETA")
    check(mc_version == "1.21.1", "Minecraft build target is centralized as 1.21.1")

    json_files = sorted(ROOT.rglob("*.json"))
    for path in json_files:
        json.loads(path.read_text(encoding="utf-8"))
    print(f"PASS: parsed {len(json_files)} JSON resources")

    toml_path = ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml"
    with toml_path.open("rb") as handle:
        toml_data = tomllib.load(handle)
    check(toml_data["mods"][0]["modId"] == "nexgens", "NeoForge mod ID is nexgens")
    check(toml_data["mods"][0]["version"] == "${mod_version}+mc${minecraft_version}",
          "NeoForge metadata uses centralized version placeholders")
    minecraft_dependency = next(dep for dep in toml_data["dependencies"]["nexgens"]
                                if dep["modId"] == "minecraft")
    check(minecraft_dependency["versionRange"] == "[1.21.1,)",
          "NeoForge metadata declares Minecraft 1.21.1 and newer as the loader range")

    fabric = json.loads((ROOT / "fabric/src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))
    check(fabric["id"] == "nexgens", "Fabric mod ID is nexgens")
    check(fabric["depends"]["minecraft"] == ">=1.21.1", "Fabric metadata declares Minecraft >=1.21.1")
    check(fabric["depends"]["fabric-api"] == "*", "Fabric API is a required Fabric dependency")
    check("ServerLifecycleEvents.SERVER_STARTED" in
          (ROOT / "fabric/src/main/java/dev/nexgens/fabric/NexGensFabric.java").read_text(encoding="utf-8"),
          "Fabric validates configured ore IDs after server registries are ready")
    check("ServerStartedEvent" in
          (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8"),
          "NeoForge validates configured ore IDs after server registries are ready")
    check("PlayerBlockBreakEvents.BEFORE" in
          (ROOT / "fabric/src/main/java/dev/nexgens/fabric/NexGensFabric.java").read_text(encoding="utf-8"),
          "Fabric has a server-side break enforcement hook")
    check("BlockEvent.BreakEvent" in
          (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8"),
          "NeoForge has a server-side break enforcement hook")
    check("ItemStorage.SIDED.find" in
          (ROOT / "fabric/src/main/java/dev/nexgens/fabric/AutoGenBlockEntity.java").read_text(encoding="utf-8"),
          "Fabric generator uses sided item storage lookup")
    check("Capabilities.ItemHandler.BLOCK" in
          (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntity.java").read_text(encoding="utf-8"),
          "NeoForge generator uses the block item-handler capability")

    recipe_rel = pathlib.Path("src/main/resources/data/nexgens/recipe/auto_cobble_nether_gens.json")
    recipes = []
    for loader in ("fabric", "neoforge"):
        recipe = json.loads((ROOT / loader / recipe_rel).read_text(encoding="utf-8"))
        check(recipe["pattern"] == ["QQQ", "NUE", "OOO"], f"{loader} recipe pattern is exact")
        check(recipe["result"] == {"id": "nexgens:auto_cobble_nether_gens", "count": 1},
              f"{loader} recipe result is one Auto Cobble Nether Gens")
        check({key: value["item"] for key, value in recipe["key"].items()} == {
            "Q": "minecraft:smooth_stone",
            "N": "minecraft:lava_bucket",
            "U": "minecraft:blue_ice",
            "E": "minecraft:water_bucket",
            "O": "minecraft:obsidian",
        }, f"{loader} recipe ingredients are exact")
        recipes.append(recipe)
    check(recipes[0] == recipes[1], "Fabric and NeoForge recipe definitions match")

    asset_paths = [
        "assets/nexgens/blockstates/auto_cobble_nether_gens.json",
        "assets/nexgens/lang/en_us.json",
        "assets/nexgens/models/block/auto_cobble_nether_gens.json",
        "assets/nexgens/models/item/auto_cobble_nether_gens.json",
        "assets/nexgens/textures/block/auto_cobble_nether_gens.png",
    ]
    for relative in asset_paths:
        fabric_path = ROOT / "fabric/src/main/resources" / relative
        neo_path = ROOT / "neoforge/src/main/resources" / relative
        check(fabric_path.is_file() and neo_path.is_file(), f"both loaders contain {relative}")
        check(fabric_path.read_bytes() == neo_path.read_bytes(), f"both loader copies match: {relative}")
    png = (ROOT / "fabric/src/main/resources/assets/nexgens/textures/block/auto_cobble_nether_gens.png").read_bytes()
    check(png.startswith(b"\x89PNG\r\n\x1a\n"), "generator texture is a valid PNG file")

    for path in (ROOT / "config/nexgens/generator.properties", ROOT / "config/nexgens/auto-generator.properties"):
        check(path.is_file(), f"example config exists: {path.relative_to(ROOT)}")


    # Fluid hooks must inspect the final vanilla result so both stone and cobblestone paths are handled.
    liquid_mixin = (ROOT / "fabric/src/main/java/dev/nexgens/fabric/mixin/LiquidBlockMixin.java").read_text(encoding="utf-8")
    lava_mixin = (ROOT / "fabric/src/main/java/dev/nexgens/fabric/mixin/LavaFluidMixin.java").read_text(encoding="utf-8")
    check('method = "shouldSpreadLiquid"' in liquid_mixin and 'at = @At("RETURN")' in liquid_mixin,
          "Fabric intercepts completed LiquidBlock fluid conversions")
    check('method = "spreadTo"' in lava_mixin and 'at = @At("RETURN")' in lava_mixin,
          "Fabric intercepts completed downward lava conversions")
    neoforge_entry = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8")
    check("FluidPlaceBlockEvent" in neoforge_entry and "GeneratorHooks.transform" in neoforge_entry,
          "NeoForge fluid-place event routes generated blocks through shared selection")

    # BLOCK-mode resource mapping is shared and loader implementations both use it.
    resolver = ROOT / "common/src/main/java/dev/nexgens/common/ResourceDropResolver.java"
    check(resolver.is_file(), "common raw-resource resolver exists")
    resolver_text = resolver.read_text(encoding="utf-8")
    for token in ("minecraft:raw_iron", "minecraft:raw_copper", "minecraft:raw_gold", "minecraft:coal"):
        check(token in resolver_text, f"resource output mapping includes {token}")
    for loader in ("fabric", "neoforge"):
        entity = ROOT / loader / "src/main/java/dev/nexgens" / loader / "AutoGenBlockEntity.java"
        entity_text = entity.read_text(encoding="utf-8")
        check("ResourceDropResolver.resolve" in entity_text, f"{loader} Auto Generator uses shared raw-resource mapping")

    # Both loaders must carry the complete model texture set and a multi-element cuboid model.
    texture_names = ("auto_cobble_nether_gens_side.png", "auto_cobble_nether_gens_top.png",
                     "auto_cobble_nether_gens_front.png", "auto_cobble_nether_gens_trim.png")
    for name in texture_names:
        left = ROOT / "fabric/src/main/resources/assets/nexgens/textures/block" / name
        right = ROOT / "neoforge/src/main/resources/assets/nexgens/textures/block" / name
        check(left.is_file() and right.is_file(), f"both loaders contain 3D model texture {name}")
        check(left.read_bytes() == right.read_bytes(), f"both loader copies match for {name}")
        check(left.read_bytes().startswith(b"\x89PNG\r\n\x1a\n"), f"{name} is a valid PNG")
    model = json.loads((ROOT / "fabric/src/main/resources/assets/nexgens/models/block/auto_cobble_nether_gens.json").read_text(encoding="utf-8"))
    check(len(model.get("elements", [])) >= 8, "generator block model uses layered 3D cuboid elements")
    gui_fabric = (ROOT / "fabric/src/main/java/dev/nexgens/fabric/AutoGenBlockEntity.java").read_text(encoding="utf-8")
    gui_neo = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/AutoGenBlockEntity.java").read_text(encoding="utf-8")
    check('Component.literal("Auto Generator")' in gui_fabric and "MenuType.GENERIC_9x6" in gui_fabric,
          "Fabric Auto Generator dashboard uses a six-row console layout and natural title")
    check('Component.literal("Auto Generator")' in gui_neo and "MenuType.GENERIC_9x6" in gui_neo,
          "NeoForge Auto Generator dashboard uses a six-row console layout and natural title")
    for text, loader in ((gui_fabric, "Fabric"), (gui_neo, "NeoForge")):
        check("case 47 ->" in text and "case 49 ->" in text and "case 51 ->" in text,
              f"{loader} dashboard has separated mode, storage and close controls")
        check("withItalic(false).withBold(false)" in text,
              f"{loader} GUI custom labels explicitly avoid italic and bold styling")

    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        block = (ROOT / loader / "src/main/java/dev/nexgens" / package / "AutoGenBlock.java").read_text(encoding="utf-8")
        item = (ROOT / loader / "src/main/java/dev/nexgens" / package / "AutoGenBlockItem.java").read_text(encoding="utf-8")
        item_model = json.loads((ROOT / loader / "src/main/resources/assets/nexgens/models/item/auto_cobble_nether_gens.json").read_text(encoding="utf-8"))
        check("RenderShape.MODEL" in block, f"{loader} block entity explicitly renders its 3D block model")
        check("DataComponents.LORE" in item and "Auto Cobble Nether Gens" in item,
              f"{loader} generator item has a normal display name and descriptive lore")
        gui_scale = item_model.get("display", {}).get("gui", {}).get("scale", [1, 1, 1])[0]
        hand_scale = item_model.get("display", {}).get("firstperson_righthand", {}).get("scale", [1, 1, 1])[0]
        check(gui_scale <= 0.6 and hand_scale <= 0.4,
              f"{loader} item display is scaled down in inventory and in hand")

    economy_files = [
        ROOT / "common/src/main/java/dev/nexgens/common/economy/EconomySettings.java",
        ROOT / "common/src/main/java/dev/nexgens/common/economy/EconomyConfigLoader.java",
        ROOT / "common/src/main/java/dev/nexgens/common/economy/EconomyMoney.java",
        ROOT / "common/src/main/java/dev/nexgens/common/economy/EconomyLedger.java",
        ROOT / "common/src/main/java/dev/nexgens/common/economy/NexGensEconomyApi.java",
        ROOT / "common/src/main/java/dev/nexgens/common/economy/NexGensEconomy.java",
        ROOT / "config/nexgens/economy.properties",
    ]
    check(all(path.is_file() for path in economy_files), "Economy Core classes and default config exist")
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        saved_data = ROOT / loader / "src/main/java/dev/nexgens" / package / "EconomySavedData.java"
        adapter = ROOT / loader / "src/main/java/dev/nexgens" / package / ("FabricEconomy.java" if loader == "fabric" else "NeoForgeEconomy.java")
        adapter_text = adapter.read_text(encoding="utf-8")
        check(saved_data.is_file(), f"{loader} persists economy accounts in world SavedData")
        check('Commands.literal("balance")' in adapter_text and 'Commands.literal("pay")' in adapter_text,
              f"{loader} provides balance and pay commands")
        check('Commands.literal("eco")' in adapter_text and '"give"' in adapter_text and '"take"' in adapter_text and '"set"' in adapter_text,
              f"{loader} provides operator economy commands")
        check("NexGensEconomy.bind" in adapter_text and "NexGensEconomy.unbind" in adapter_text,
              f"{loader} exposes and clears the public API with server lifecycle")
        saved_text = saved_data.read_text(encoding="utf-8")
        check('getDataStorage().save()' in saved_text and 'setDirty()' in saved_text,
              f"{loader} flushes completed economy transactions to world data storage")


    # Sell System files and both loader command adapters.
    sell_files = [
        ROOT / "common/src/main/java/dev/nexgens/common/sell/SellSettings.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/SellPriceTable.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/SellMultiplierService.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/SellEngine.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/SellConfigLoader.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/NexGensSellApi.java",
        ROOT / "common/src/main/java/dev/nexgens/common/sell/NexGensSell.java",
        ROOT / "config/nexgens/sell.properties",
        ROOT / "config/nexgens/sell-prices.properties",
        ROOT / "config/nexgens/sell-player-multipliers.properties",
        ROOT / "config/nexgens/sell-dimension-multipliers.properties",
        ROOT / "docs/SELL_SYSTEM.md",
        ROOT / "docs/SELL_API.md",
    ]
    check(all(path.is_file() for path in sell_files), "Sell System core classes, default configs and API docs exist")
    price_lines = [line.strip() for line in (ROOT / "config/nexgens/sell-prices.properties").read_text(encoding="utf-8").splitlines()
                   if line.strip() and not line.strip().startswith("#")]
    check(all("=" in line and ":" in line.split("=", 1)[0] for line in price_lines),
          "sell price config supports fully namespaced item IDs")
    multiplier_source = (ROOT / "common/src/main/java/dev/nexgens/common/sell/SellMultiplierService.java").read_text(encoding="utf-8")
    check("setPlayerMultiplier" in multiplier_source and "setDimensionMultiplier" in multiplier_source
          and "setEventMultiplier" in multiplier_source, "player, dimension and event multipliers are supported")
    check("result.min(cap)" in multiplier_source, "combined sell multiplier is capped after all factors are applied")
    engine_source = (ROOT / "common/src/main/java/dev/nexgens/common/sell/SellEngine.java").read_text(encoding="utf-8")
    check("RoundingMode.DOWN" in engine_source and "longValueExact" in engine_source,
          "sell payouts use bounded integer minor-unit calculations")
    for loader, package, adapter_class, economy_class in (
            ("fabric", "fabric", "FabricSell.java", "NexGensFabric.java"),
            ("neoforge", "neoforge", "NeoForgeSell.java", "NexGensNeoForge.java")):
        adapter = ROOT / loader / "src/main/java/dev/nexgens" / package / adapter_class
        adapter_text = adapter.read_text(encoding="utf-8")
        entry = ROOT / loader / "src/main/java/dev/nexgens" / package / economy_class
        entry_text = entry.read_text(encoding="utf-8")
        check('Commands.literal("sell")' in adapter_text and 'Commands.literal("hand")' in adapter_text
              and 'Commands.literal("all")' in adapter_text and 'Commands.literal("worth")' in adapter_text,
              f"{loader} registers sell hand, sell all and worth commands")
        check("SellEngine.quote" in adapter_text and "commitSale" in adapter_text
              and "data.beginSale" in adapter_text and "data.completeSale" in adapter_text,
              f"{loader} prices inventory items through a journaled sale transaction")
        saved_text = (ROOT / loader / "src/main/java/dev/nexgens" / package / "EconomySavedData.java").read_text(encoding="utf-8")
        check('"PendingSales"' in saved_text and "pendingInventory" in saved_text
              and "completeSale" in saved_text and '"InventoryAfter"' in saved_text,
              f"{loader} persists and recovers pending sale inventory snapshots")
        check("requireServerThread(server)" in saved_text,
              f"{loader} restricts sale journal access to the server thread")
        check("onPlayerJoin" in adapter_text and ("FabricSell.onPlayerJoin" if loader == "fabric" else "NeoForgeSell.onPlayerJoin") in entry_text,
              f"{loader} recovers unfinished sale transactions on player login")
        check("SellSystem.reload" not in entry_text and ("FabricSell.reload" if loader == "fabric" else "NeoForgeSell.reload") in entry_text,
              f"{loader} reloads Sell System configuration")
        check(("FabricSell.registerCommands" if loader == "fabric" else "NeoForgeSell.registerCommands") in entry_text,
              f"{loader} registers Sell System commands")

    print("NEXGENS_STATIC_VALIDATION=PASS")


if __name__ == "__main__":
    main()
