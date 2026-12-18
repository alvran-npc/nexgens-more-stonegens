#!/usr/bin/env python3
"""Generates every NexGens block texture (16x16, matte pixel art). Re-run to regenerate.

    python3 tools/generate_textures.py

Deterministic: fixed seeds, no external assets. Needs Pillow.
"""
import random
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "neoforge/src/main/resources/assets/nexgens/textures/block"
OUT.mkdir(parents=True, exist_ok=True)


def clamp(v):
    return max(0, min(255, int(round(v))))


def mul(c, f):
    return (clamp(c[0] * f), clamp(c[1] * f), clamp(c[2] * f))


def add(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d))


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 255))


def put(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), (c[0], c[1], c[2], 255))


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(im, x, y, c)


def save(im, name):
    im.save(OUT / name)


# ---------------------------------------------------------------- shared metal
STEEL = (84, 90, 99)
STEEL_HI = (122, 130, 141)
STEEL_LO = (48, 52, 58)
EDGE = (22, 24, 27)


def brushed(im, x0, y0, x1, y1, base, rng, streak=5, grain=2):
    for y in range(y0, y1 + 1):
        row = rng.uniform(-streak, streak)
        for x in range(x0, x1 + 1):
            put(im, x, y, add(base, row + rng.uniform(-grain, grain)))


def gen_trim():
    rng = random.Random(11)
    im = new()
    brushed(im, 0, 0, 15, 15, STEEL, rng)
    for x in range(16):
        put(im, x, 0, STEEL_HI)
        put(im, x, 1, add(STEEL, 10))
        put(im, x, 14, add(STEEL, -16))
        put(im, x, 15, STEEL_LO)
    save(im, "gen_trim.png")


def gen_top():
    rng = random.Random(12)
    im = new()
    brushed(im, 0, 0, 15, 15, STEEL, rng)
    # outer bevel
    for i in range(16):
        put(im, i, 0, STEEL_HI); put(im, 0, i, STEEL_HI)
        put(im, i, 15, STEEL_LO); put(im, 15, i, STEEL_LO)
    # recessed grate
    rect(im, 2, 2, 13, 13, (30, 32, 36))
    for i in range(2, 14):
        put(im, i, 2, EDGE); put(im, 2, i, EDGE)
        put(im, i, 13, (62, 67, 74)); put(im, 13, i, (62, 67, 74))
    for y in range(3, 13):
        for x in range(3, 13):
            if (y % 2) == 1:
                put(im, x, y, (58, 62, 69) if x % 4 else (46, 49, 55))
            else:
                put(im, x, y, (20, 21, 24))
    # centre feed opening
    rect(im, 5, 5, 10, 10, (12, 13, 15))
    for i in range(5, 11):
        put(im, i, 5, EDGE); put(im, 5, i, EDGE)
        put(im, i, 10, (74, 80, 88)); put(im, 10, i, (74, 80, 88))
    rect(im, 6, 6, 9, 9, (8, 9, 10))
    # corner bolts
    for bx, by in ((1, 1), (13, 1), (1, 13), (13, 13)):
        put(im, bx, by, STEEL_LO); put(im, bx + 1, by, STEEL_LO)
        put(im, bx, by + 1, STEEL_LO); put(im, bx + 1, by + 1, STEEL_LO)
        put(im, bx, by, (150, 158, 168))
    save(im, "gen_top.png")


def gen_bottom():
    rng = random.Random(13)
    im = new()
    brushed(im, 0, 0, 15, 15, (50, 53, 59), rng, 3, 2)
    for i in range(16):
        put(im, i, 0, (66, 70, 77)); put(im, 0, i, (66, 70, 77))
        put(im, i, 15, (30, 32, 36)); put(im, 15, i, (30, 32, 36))
    save(im, "gen_bottom.png")


def gen_emitter():
    """Small projector pad on top of each generator: steel plate with a flat teal lens."""
    rng = random.Random(14)
    im = new()
    brushed(im, 0, 0, 15, 15, (58, 62, 70), rng, 3, 2)
    for i in range(16):
        put(im, i, 0, STEEL_HI); put(im, 0, i, STEEL_HI)
        put(im, i, 15, STEEL_LO); put(im, 15, i, STEEL_LO)
    rect(im, 3, 3, 12, 12, EDGE)
    rect(im, 4, 4, 11, 11, (36, 84, 92))
    rect(im, 5, 5, 10, 10, (52, 128, 138))
    rect(im, 6, 6, 9, 9, (92, 182, 190))
    rect(im, 7, 7, 8, 8, (178, 232, 232))
    save(im, "gen_emitter.png")


# ---------------------------------------------------------------- side with ore window
STONE = [(118, 118, 120), (128, 128, 130), (106, 106, 108), (96, 96, 99)]


def stone_fill(im, rng, palette=STONE):
    for y in range(5, 11):
        for x in range(4, 12):
            put(im, x, y, rng.choice(palette))


GLOW = None  # emissive overlay being built for the current side texture
GLOW_SKIP_MAIN = False


def glow(x, y, c):
    if GLOW is not None:
        GLOW.putpixel((x, y), (c[0], c[1], c[2], 255))


def cluster(im, rng, cx, cy, main, light, dark, size=3):
    shape = [(0, 0), (1, 0), (0, 1), (-1, 0), (0, -1), (1, 1)][:size + 2]
    for dx, dy in shape:
        x, y = cx + dx, cy + dy
        if 4 <= x <= 11 and 5 <= y <= 10:
            c = rng.choice([main, main, light, dark])
            put(im, x, y, c)
            if c == light or (c == main and not GLOW_SKIP_MAIN): glow(x, y, c)
    if 4 <= cx <= 11 and 5 <= cy <= 10:
        put(im, cx, cy, light)
        glow(cx, cy, light)


def ore_window(im, kind, rng):
    if kind == "legacy":
        # left: cobblestone, right: basalt, thin lava seam under the divider
        for y in range(5, 11):
            for x in range(4, 8):
                base = (112, 112, 114)
                if (y + (x // 2)) % 3 == 0 or x == 4:
                    base = (84, 84, 87)
                put(im, x, y, add(base, rng.uniform(-6, 6)))
            for x in range(8, 12):
                base = (52, 53, 58) if (x + y) % 3 else (64, 65, 71)
                put(im, x, y, add(base, rng.uniform(-3, 3)))
        for y in range(5, 11):
            put(im, 8, y, (28, 29, 32))
        put(im, 8, 10, (214, 108, 36)); put(im, 8, 9, (170, 78, 28))
        glow(8, 10, (214, 108, 36)); glow(8, 9, (170, 78, 28))
        return
    if kind == "netherite":
        pal = [(88, 62, 52), (100, 72, 60), (76, 54, 46), (68, 48, 42)]
        stone_fill(im, rng, pal)
        for x in range(4, 12):
            if rng.random() < 0.5: put(im, x, 7, (126, 92, 76))
        cluster(im, rng, 6, 6, (150, 104, 66), (196, 140, 88), (104, 70, 44))
        cluster(im, rng, 9, 9, (150, 104, 66), (196, 140, 88), (104, 70, 44))
        return
    stone_fill(im, rng)
    ores = {
        "coal": ((36, 36, 38), (66, 66, 70), (18, 18, 20)),
        "iron": ((216, 175, 147), (240, 212, 190), (170, 128, 100)),
        "copper": ((224, 124, 86), (92, 176, 140), (160, 82, 52)),
        "gold": ((252, 226, 72), (255, 246, 160), (196, 164, 40)),
        "diamond": ((78, 220, 224), (170, 246, 248), (40, 150, 160)),
        "emerald": ((38, 204, 98), (140, 246, 170), (20, 132, 66)),
        "lapis": ((52, 96, 196), (112, 150, 232), (30, 58, 140)),
        "amethyst": ((136, 100, 200), (186, 150, 238), (92, 64, 148)),
    }
    if kind == "stone":
        for _ in range(5):
            put(im, rng.randint(4, 11), rng.randint(5, 10), rng.choice([(140, 140, 142), (90, 90, 93)]))
        return
    main, light, dark = ores[kind]
    if kind == "amethyst":
        for x, h in ((5, 3), (7, 4), (9, 3), (10, 2)):
            for i in range(h):
                put(im, x, 10 - i, dark if i == 0 else main)
                if i: glow(x, 10 - i, main)
            put(im, x, 10 - h + 1, light)
            glow(x, 10 - h + 1, light)
        return
    for cx, cy in ((5, 6), (8, 8), (10, 6), (6, 9)):
        cluster(im, rng, cx, cy, main, light, dark)


ACCENT = {
    "legacy": (232, 138, 48), "stone": (176, 180, 186), "coal": (120, 124, 130),
    "iron": (226, 190, 160), "copper": (232, 128, 86), "gold": (250, 214, 64),
    "diamond": (84, 226, 232), "emerald": (52, 214, 108), "lapis": (74, 120, 220),
    "amethyst": (160, 120, 220), "netherite": (206, 136, 78),
}


def side(kind, name, seed):
    global GLOW, GLOW_SKIP_MAIN
    rng = random.Random(seed)
    im = new()
    GLOW = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    GLOW_SKIP_MAIN = kind == "coal"  # coal ore is black; only its pale flecks glow
    brushed(im, 0, 0, 15, 15, (76, 82, 91), rng, 3, 2)
    # edges where the plate meets posts and cap
    for y in range(2, 14):
        put(im, 1, y, (104, 111, 121)); put(im, 14, y, (52, 56, 63))
    for x in range(1, 15):
        put(im, x, 2, (110, 117, 127)); put(im, x, 13, (46, 50, 56))
    # window frame
    rect(im, 3, 4, 12, 11, EDGE)
    for x in range(3, 13):
        put(im, x, 11, (112, 119, 129))
    for y in range(4, 12):
        put(im, 12, y, (112, 119, 129))
    put(im, 12, 11, (112, 119, 129))
    rect(im, 4, 5, 11, 10, (30, 31, 34))
    ore_window(im, kind, rng)
    # inner shadow (recess) on top and left of the window
    for x in range(4, 12):
        c = im.getpixel((x, 5)); put(im, x, 5, mul(c[:3], 0.68))
    for y in range(5, 11):
        c = im.getpixel((4, y)); put(im, 4, y, mul(c[:3], 0.78))
    # discharge slits
    for x in (4, 5, 7, 8, 10, 11):
        put(im, x, 12, (24, 26, 29))
    # rivets and status lamp
    for rx, ry in ((2, 3), (13, 3), (2, 12)):
        put(im, rx, ry, (140, 148, 159))
    lamp = ACCENT[kind]
    put(im, 13, 12, lamp)
    put(im, 13, 11, mul(lamp, 0.45))
    glow(13, 12, lamp)
    save(im, name)
    save(GLOW, name.replace("_side.png", "_glow.png"))


KINDS = {
    "auto_cobble_nether_gens": "legacy",
    "stone_auto_generator": "stone", "coal_auto_generator": "coal", "iron_auto_generator": "iron",
    "copper_auto_generator": "copper", "gold_auto_generator": "gold", "diamond_auto_generator": "diamond",
    "emerald_auto_generator": "emerald", "lapis_auto_generator": "lapis",
    "amethyst_auto_generator": "amethyst", "netherite_auto_generator": "netherite",
}

# ---------------------------------------------------------------- smart spawner
AMBER = (214, 158, 52)


def spawner_frame():
    rng = random.Random(31)
    im = new()
    brushed(im, 0, 0, 15, 15, (62, 65, 72), rng, 3, 2)
    for y in (3, 12):
        for x in range(16):
            put(im, x, y, AMBER if (x % 4) else mul(AMBER, 0.7))
    for x in range(16):
        put(im, x, 0, (104, 110, 120)); put(im, x, 15, (34, 36, 40))
    save(im, "smart_spawner_frame.png")


def spawner_base():
    rng = random.Random(32)
    im = new()
    brushed(im, 0, 0, 15, 15, (54, 57, 63), rng, 3, 2)
    for i in range(16):
        put(im, i, 14, (96, 102, 112)); put(im, i, 15, (30, 32, 36))
        put(im, i, 0, (100, 106, 116)); put(im, i, 1, (70, 75, 83))
    for i in range(2, 14):
        put(im, i, 2, EDGE); put(im, 2, i, EDGE)
        put(im, i, 13, EDGE); put(im, 13, i, EDGE)
    for i in range(3, 13):
        put(im, i, 3, AMBER if i % 3 else mul(AMBER, .7)); put(im, 3, i, AMBER if i % 3 else mul(AMBER, .7))
        put(im, i, 12, mul(AMBER, .55)); put(im, 12, i, mul(AMBER, .55))
    rect(im, 5, 5, 10, 10, (24, 25, 28))
    rect(im, 6, 6, 9, 9, (16, 17, 19))
    save(im, "smart_spawner_base.png")


def spawner_core():
    im = new()
    rect(im, 0, 0, 15, 15, (30, 31, 35))
    for i in range(16):
        put(im, i, 0, (60, 63, 70)); put(im, 0, i, (60, 63, 70))
        put(im, i, 15, (16, 17, 19)); put(im, 15, i, (16, 17, 19))
    rect(im, 4, 4, 11, 11, mul(AMBER, 0.45))
    rect(im, 5, 5, 10, 10, mul(AMBER, 0.75))
    rect(im, 6, 6, 9, 9, AMBER)
    rect(im, 7, 7, 8, 8, (246, 214, 120))
    save(im, "smart_spawner_core.png")


if __name__ == "__main__":
    gen_trim(); gen_top(); gen_bottom(); gen_emitter()
    for i, (name, kind) in enumerate(KINDS.items()):
        side(kind, f"{name}_side.png", 100 + i)
    spawner_frame(); spawner_base(); spawner_core()
    print("textures written to", OUT)
