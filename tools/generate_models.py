#!/usr/bin/env python3
"""Generates the shared 3D generator model. Run after editing, then regenerate previews."""
import json
from pathlib import Path

A = Path(__file__).resolve().parent.parent / "neoforge/src/main/resources/assets/nexgens"
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.58, 0.58, 0.58]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.22, 0.22, 0.22]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.36, 0.36, 0.36]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.26, 0.26, 0.26]},
    "thirdperson_lefthand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [0.26, 0.26, 0.26]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 1, 0], "scale": [0.26, 0.26, 0.26]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 1, 0], "scale": [0.26, 0.26, 0.26]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 13, 0], "scale": [0.6, 0.6, 0.6]},
}
SIDES = ["north", "south", "east", "west"]


def face(tex, uv=None):
    d = {"texture": tex}
    if uv: d["uv"] = uv
    return d


def box(frm, to, faces):
    return {"from": frm, "to": to, "faces": faces}


def all_faces(tex):
    return {f: face(tex) for f in ["north", "south", "east", "west", "up", "down"]}


def transform(frm, to, side):
    """Template is the south (+z) face; rotate/mirror it onto the other three."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    if side == "south": a, b = (x0, z0), (x1, z1)
    elif side == "north": a, b = (16 - x0, 16 - z0), (16 - x1, 16 - z1)
    elif side == "east": a, b = (z0, x0), (z1, x1)
    else: a, b = (16 - z0, 16 - x0), (16 - z1, 16 - x1)
    lo = [min(a[0], b[0]), y0, min(a[1], b[1])]
    hi = [max(a[0], b[0]), y1, max(a[1], b[1])]
    return lo, hi


elements = [
    # base plate
    box([0, 0, 0], [16, 2, 16], {"down": face("#bottom"), "up": face("#trim"), **{s: face("#trim", [0, 0, 16, 2]) for s in SIDES}}),
    # body; the ore window is painted on all four sides
    box([1, 2, 1], [15, 14, 15], {s: face("#side", [1, 2, 15, 14]) for s in SIDES}),
]
# raised window frame (1px proud of the body) so the window reads as recessed
for side in SIDES:
    for frm, to in (([3, 11, 15], [13, 12, 16]), ([3, 4, 15], [13, 5, 16]),
                    ([3, 5, 15], [4, 11, 16]), ([12, 5, 15], [13, 11, 16])):
        lo, hi = transform(frm, to, side)
        elements.append(box(lo, hi, all_faces("#trim")))
    # discharge chute under the window
    lo, hi = transform([6, 2, 15], [10, 4, 16.5], side)
    elements.append(box(lo, hi, all_faces("#bottom")))
# emissive ore overlay: a flat quad just in front of each side, sparse texture (ore pixels only)
for side in SIDES:
    lo, hi = transform([1, 2, 15.01], [15, 14, 15.01], side)
    glow_face = face("#glow", [1, 2, 15, 14])
    glow_face["light_emission"] = 15                                   # vanilla (1.21.5+)
    glow_face["neoforge_data"] = {"block_light": 15, "sky_light": 15}  # NeoForge 1.21.1
    el = box(lo, hi, {side: glow_face})
    el["shade"] = False
    elements.append(el)
# corner posts
for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
    elements.append(box([x, 2, z], [x + 2, 14, z + 2], {**{s: face("#trim", [0, 2, 2, 14]) for s in SIDES}, "up": face("#trim", [0, 0, 2, 2])}))
# cap with corner studs and a projector pad for the hologram
elements.append(box([0, 14, 0], [16, 16, 16], {"up": face("#top"), "down": face("#trim"), **{s: face("#trim", [0, 0, 16, 2]) for s in SIDES}}))
for x, z in ((1, 1), (12, 1), (1, 12), (12, 12)):
    elements.append(box([x, 16, z], [x + 3, 17, z + 3], all_faces("#trim")))
emit_top = face("#emitter", [5, 5, 11, 11])
emit_top["light_emission"] = 15
emit_top["neoforge_data"] = {"block_light": 15, "sky_light": 15}
elements.append(box([5, 16, 5], [11, 17, 11], {"up": emit_top, **{f: face("#trim") for f in SIDES}, "down": face("#trim")}))

base = {
    "credit": "Original NexGens generator model.", "ambientocclusion": True, "parent": "minecraft:block/block",
    "textures": {"particle": "nexgens:block/gen_trim", "trim": "nexgens:block/gen_trim", "top": "nexgens:block/gen_top",
                 "bottom": "nexgens:block/gen_bottom", "emitter": "nexgens:block/gen_emitter"},
    "display": DISPLAY, "elements": elements,
    "render_type": "minecraft:cutout",
}
json.dump(base, open(A / "models/block/generator_base.json", "w"), indent=2)
print(len(elements), "elements")

NAMES = ["auto_cobble_nether_gens"] + [n + "_auto_generator" for n in
         "stone coal iron copper gold diamond emerald lapis amethyst netherite".split()]
for n in NAMES:
    json.dump({"parent": "nexgens:block/generator_base",
               "textures": {"side": f"nexgens:block/{n}_side", "glow": f"nexgens:block/{n}_glow"}},
              open(A / f"models/block/{n}.json", "w"), indent=2)
