#!/usr/bin/env python3
"""Validate the generator-only NexGens 0.0.1 release resources and source layout."""
from __future__ import annotations
import json
import pathlib
import tomllib

ROOT = pathlib.Path(__file__).resolve().parents[1]

def check(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(f"VALIDATION FAILED: {message}")
    print(f"PASS: {message}")

def parse_properties(path: pathlib.Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if line and not line.startswith(("#", "!")) and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values

def main() -> None:
    props = parse_properties(ROOT / "gradle.properties")
    check(props.get("mod_version") == "0.0.1", "single source of truth sets release version to 0.0.1")
    check(props.get("release_channel") == "release", "release channel is stable release")
    check(props.get("minecraft_version") == "1.21.1", "Minecraft build target is 1.21.1")

    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    expected = ["Mod Description", "Features", "Dependencies", "Recipes",
                "Supported Mods and Unsupported Mods", "Version"]
    actual = [line[3:] for line in readme.splitlines() if line.startswith("## ")]
    check(actual == expected, "README contains exactly the required six sections in order")
    check("Beta Version:** None" in readme and "Release:** Yes" in readme,
          "README identifies a stable release with no beta version")

    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    check("## 0.0.1\n" in changelog and "0.0.1-BETA" not in changelog,
          "CHANGELOG uses release version 0.0.1 without beta suffix")
    sections = [line[4:] for line in changelog.splitlines() if line.startswith("### ")]
    check(sections == ["Mod Changes", "New Features", "New Recipes"],
          "CHANGELOG follows the three required player-facing sections")

    # All JSON resources must parse.
    json_files = sorted(ROOT.rglob("*.json"))
    for path in json_files:
        json.loads(path.read_text(encoding="utf-8"))
    check(bool(json_files), f"all {len(json_files)} JSON resources parse")

    fabric = json.loads((ROOT / "fabric/src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))
    check(fabric["id"] == "nexgens", "Fabric mod ID is nexgens")
    check(fabric["depends"]["minecraft"] == ">=1.21.1", "Fabric metadata declares Minecraft >=1.21.1")
    check(fabric["depends"]["fabric-api"] == "*", "Fabric API is a required Fabric dependency")
    check(fabric["version"] == "${version}", "Fabric metadata gets version from Gradle")

    with (ROOT / "neoforge/src/main/resources/META-INF/neoforge.mods.toml").open("rb") as handle:
        neo = tomllib.load(handle)
    check(neo["mods"][0]["modId"] == "nexgens", "NeoForge mod ID is nexgens")
    check(neo["mods"][0]["version"] == "${mod_version}+mc${minecraft_version}",
          "NeoForge metadata gets version from Gradle")
    mc_dep = next(dep for dep in neo["dependencies"]["nexgens"] if dep["modId"] == "minecraft")
    check(mc_dep["versionRange"] == "[1.21.1,)", "NeoForge metadata declares Minecraft 1.21.1+")

    # All-mode player selection: iterate all ServerLevel players rather than vanilla nearest-player filtering.
    for loader, package in (("fabric", "fabric"), ("neoforge", "neoforge")):
        hook = ROOT / loader / f"src/main/java/dev/nexgens/{package}/GeneratorHooks.java"
        text = hook.read_text(encoding="utf-8")
        check("for (ServerPlayer candidate : level.players())" in text,
              f"{loader} searches every online player, including spectators")
        check("nearestPlayerIncludingAllGameModes" in text,
              f"{loader} exposes all-game-mode player selection for generators")
        auto = ROOT / loader / f"src/main/java/dev/nexgens/{package}/AutoGenBlockEntity.java"
        check("nearestPlayerIncludingAllGameModes" in auto.read_text(encoding="utf-8"),
              f"{loader} offline-owner fallback uses all-game-mode player selection")

    fabric_main = (ROOT / "fabric/src/main/java/dev/nexgens/fabric/NexGensFabric.java").read_text(encoding="utf-8")
    neo_main = (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/NexGensNeoForge.java").read_text(encoding="utf-8")
    check('output.accept(AUTO_ITEM)' in fabric_main and 'SELLWAND' not in fabric_main,
          "Fabric creative tab contains only the Auto Cobble Nether Gens item")
    check('output.accept(AUTO_ITEM.get())' in neo_main and 'SELLWAND' not in neo_main,
          "NeoForge creative tab contains only the Auto Cobble Nether Gens item")
    check('Commands.literal("nexgens")' in fabric_main and 'Commands.literal("reload")' in fabric_main,
          "Fabric retains only the NexGens reload command")
    check('Commands.literal("nexgens")' in neo_main and 'Commands.literal("reload")' in neo_main,
          "NeoForge retains only the NexGens reload command")

    # Ensure plugin-inspired modules have been removed, not merely disabled.
    banned = ("sellwand", "economy", "sell system", "sell-prices", "sell-player-multipliers")
    scan_roots = [ROOT / "common/src", ROOT / "fabric/src", ROOT / "neoforge/src", ROOT / "config"]
    hits = []
    for base in scan_roots:
        for path in base.rglob("*"):
            if path.is_file() and path.suffix in {".java", ".json", ".toml", ".properties"}:
                content = path.read_text(encoding="utf-8", errors="replace").lower()
                for term in banned:
                    if term in content:
                        hits.append(f"{path.relative_to(ROOT)} contains {term}")
    check(not hits, "all Economy, Sell, and Sellwand sources/configurations/resources are removed" if not hits else "; ".join(hits))

    config_names = sorted(p.name for p in (ROOT / "config/nexgens").glob("*.properties"))
    check(config_names == ["auto-generator.properties", "generator.properties"],
          "only generator configuration files remain")

    recipe_path = ROOT / "fabric/src/main/resources/data/nexgens/recipe/auto_cobble_nether_gens.json"
    recipe = json.loads(recipe_path.read_text(encoding="utf-8"))
    check(recipe.get("pattern") == ["QQQ", "NUE", "OOO"], "Auto Cobble Nether Gens recipe pattern is correct")
    check(recipe.get("key", {}).get("N", {}).get("item") == "minecraft:lava_bucket",
          "recipe retains the lava bucket ingredient")
    check((ROOT / "neoforge/src/main/resources/data/nexgens/recipe/auto_cobble_nether_gens.json").is_file(),
          "recipe is present for both loaders")
    check((ROOT / "fabric/src/main/resources/assets/nexgens/models/block/auto_cobble_nether_gens.json").is_file(),
          "custom 3D block model is present")

    # All generator IDs and the README are release-only: no plugin feature wording.
    check("economy" not in readme.lower() and "sellwand" not in readme.lower(),
          "player-facing README contains only generator features")
    check("economy" not in changelog.lower() and "sellwand" not in changelog.lower(),
          "player-facing CHANGELOG contains only generator changes")

    print("NexGens release validation passed.")

if __name__ == "__main__":
    main()
