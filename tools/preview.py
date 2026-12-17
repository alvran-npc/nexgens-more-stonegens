#!/usr/bin/env python3
"""Isometric preview of block models (approximates the in-game inventory view)."""
import json, math, sys
from pathlib import Path
from PIL import Image, ImageDraw
A = Path(__file__).resolve().parent.parent / "neoforge/src/main/resources/assets/nexgens"
def load(ref):
    p = A / "models" / (ref.split(":")[1] + ".json")
    m = json.load(open(p)); par = m.get("parent", "")
    if par.startswith("nexgens:"):
        b = load(par); b["textures"].update(m.get("textures", {}))
        if "elements" in m: b["elements"] = m["elements"]
        return b
    return {"textures": m.get("textures", {}), "elements": m.get("elements", [])}
def tex(t, T):
    while t.startswith("#"): t = T[t[1:]]
    return Image.open(A / "textures" / (t.split(":")[1] + ".png")).convert("RGBA")
def render(ref, S=10):
    m = load(ref); T = m["textures"]; W = 16 * S * 2; im = Image.new("RGBA", (W, W), (70, 74, 80, 255)); d = ImageDraw.Draw(im)
    def P(x, y, z): return (W / 2 + (x - z) * 0.866 * S, W * .62 + (x + z) * 0.5 * S - y * S)
    els = sorted(m["elements"], key=lambda e: sum(e["from"]) + sum(e["to"]))
    for e in els:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        defs = {"up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1), (16 - 0, 0), 0.0, 1.0),}
        for f, fd in e["faces"].items():
            if f not in ("up", "south", "east"): continue
            img = tex(fd["texture"], T)
            if f == "up": o, u, v, w, h = (x0, y1, z0), (1, 0, 0), (0, 0, 1), x1 - x0, z1 - z0; dflt = [x0, z0, x1, z1]; shade = 1.0
            elif f == "south": o, u, v, w, h = (x0, y1, z1), (1, 0, 0), (0, -1, 0), x1 - x0, y1 - y0; dflt = [x0, 16 - y1, x1, 16 - y0]; shade = 0.8
            else: o, u, v, w, h = (x1, y1, z1), (0, 0, -1), (0, -1, 0), z1 - z0, y1 - y0; dflt = [16 - z1, 16 - y1, 16 - z0, 16 - y0]; shade = 0.62
            uv = fd.get("uv", dflt); n = 4
            for i in range(int(w * n)):
                for j in range(int(h * n)):
                    a, b = (i + .5) / n, (j + .5) / n
                    tx = uv[0] + (uv[2] - uv[0]) * a / w; ty = uv[1] + (uv[3] - uv[1]) * b / h
                    c = img.getpixel((min(15, int(tx)), min(15, int(ty))))
                    c = tuple(int(k * shade) for k in c[:3])
                    def pt(aa, bb): return P(*(o[k] + u[k] * aa + v[k] * bb for k in range(3)))
                    d.polygon([pt(i / n, j / n), pt((i + 1) / n, j / n), pt((i + 1) / n, (j + 1) / n), pt(i / n, (j + 1) / n)], fill=c)
    return im
if __name__ == "__main__":
    names = sys.argv[2:]; sheet = Image.new("RGBA", (320 * min(4, len(names)), 320 * ((len(names) + 3) // 4)))
    for i, n in enumerate(names): sheet.paste(render("nexgens:block/" + n), (320 * (i % 4), 320 * (i // 4)))
    sheet.save(sys.argv[1])
