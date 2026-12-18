#!/usr/bin/env python3
"""Static checks for resources and removed features. Exits non-zero on failure."""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "neoforge/src/main/resources/assets/nexgens"
fails = []
def check(name, ok):
    print(("PASS: " if ok else "FAIL: ") + name)
    if not ok: fails.append(name)

# every json parses
bad = []
for p in (ROOT / "neoforge/src").rglob("*.json"):
    try: json.load(open(p))
    except Exception as e: bad.append(f"{p}: {e}")
check("all JSON files parse " + "; ".join(bad), not bad)

# every model texture resolves to a file (or vanilla)
missing = []
for p in (A / "models").rglob("*.json"):
    for ref in json.load(open(p)).get("textures", {}).values():
        if ref.startswith("nexgens:") and not (A / "textures" / (ref.split(":")[1] + ".png")).is_file():
            missing.append(ref)
check("model textures exist " + ", ".join(sorted(set(missing))), not missing)

# every model parent resolves
badp = []
for p in (A / "models").rglob("*.json"):
    par = json.load(open(p)).get("parent", "")
    if par.startswith("nexgens:") and not (A / "models" / (par.split(":")[1] + ".json")).is_file(): badp.append(par)
check("model parents exist " + ", ".join(badp), not badp)

# textures are 16x16
try:
    from PIL import Image
    wrong = [p.name for p in (A / "textures").rglob("*.png") if Image.open(p).size != (16, 16)]
    check("block textures are 16x16 " + ", ".join(wrong), not wrong)
except ImportError:
    print("SKIP: Pillow missing")

# power system and chest GUIs are gone
src = "\n".join(p.read_text() for p in (ROOT / "neoforge/src").rglob("*.java"))
check("no Power Core / Linker code", not re.search(r"PowerCore|PowerLinker|POWER_CORE|POWER_LINKER", src))
check("no ChestMenu based GUIs", "ChestMenu" not in src)
check("generator items do not use BLOCK_ENTITY_DATA without id", "NexGensGeneratorItemData.write" in src)
check("1.21.1 spawner item data carries block-entity id", '"nexgens:smart_spawner"' in
      (ROOT / "neoforge/src/compat/mc1_21_1/java/dev/nexgens/neoforge/NexGensSmartSpawnerItemData.java").read_text())
for band in ("mc1_21_1", "mc1_21_11"):
    reg = (ROOT / f"neoforge/src/compat/{band}/java/dev/nexgens/neoforge/client/NexGensClientRenderRegistration.java").read_text()
    check(f"{band} registers generator hologram renderer", "NexGensGeneratorRenderer::new" in reg)
    check(f"{band} registers custom screens", "GeneratorScreen::new" in reg and "SpawnerScreen::new" in reg)

check("Smart Spawner block is rendered as a model",
      "RenderShape.MODEL" in (ROOT / "neoforge/src/main/java/dev/nexgens/neoforge/SmartSpawnerBlock.java").read_text())
check("Smart Spawner mob changes with spawn eggs", "handleSpawnEgg" in src)
check("generator coolant accepts plain Ice only", "Items.ICE" in src and "PACKED_ICE" not in src and "BLUE_ICE" not in src)

sounds = json.load(open(A / "sounds.json"))
check("every sound event has an .ogg file", all(v["sounds"][0]["name"].startswith("minecraft:") or (A / "sounds" / (v["sounds"][0]["name"].split(":")[1] + ".ogg")).is_file() for v in sounds.values()))
lang = json.load(open(A / "lang/en_us.json"))
check("every sound has a subtitle", all(v["subtitle"] in lang for v in sounds.values()))

print(f"\n{len(fails)} failure(s)")
sys.exit(1 if fails else 0)
