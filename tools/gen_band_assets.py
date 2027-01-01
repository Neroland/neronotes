#!/usr/bin/env python3
"""Write the instruments and the stage: item and block models, textures, block states, recipes and loot tables.

Needs Pillow. Every texture is painted here from the colours of the seven voice families, every model is built here from
boxes, so edit this file and never what it writes.

Usage, from anywhere:
    python3 tools/gen_band_assets.py            # write everything
    python3 tools/gen_band_assets.py --check    # exit 1 if a file is missing or differs (writes nothing)
"""

import argparse
import io
import json
import random
import sys
import tempfile
from pathlib import Path

from PIL import Image

TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))

import neroland_style  # noqa: E402

RESOURCES = TOOLS.parent / "common" / "src" / "main" / "resources"
ASSETS = RESOURCES / "assets" / "neronotes"
DATA = RESOURCES / "data" / "neronotes"
SHEET = 32

# ---------------------------------------------------------------- materials

#: Name to place on the sheet: eight swatches of 16 by 8 pixels.
SWATCHES = {"shell": (0, 0), "panel": (16, 0), "metal": (0, 8), "glow": (16, 8),
            "keys": (0, 16), "grille": (16, 16), "tint": (0, 24), "glass": (16, 24)}


def mix(a, b, t):
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def swatch(img, name, paint, seed):
    left, top = SWATCHES[name]
    rng = random.Random(seed + name)
    for y in range(8):
        for x in range(16):
            img.putpixel((left + x, top + y), paint(x, y, rng) + (255,))


def sheet(accent, seed):
    """The sheet of one instrument: the same dark family look, with its own light."""
    img = Image.new("RGBA", (SHEET, SHEET), (0, 0, 0, 255))
    white = (255, 255, 255)

    def grain(base, amount):
        def paint(x, y, rng):
            edge = 1.22 if y == 0 or x == 0 else 0.8 if y == 7 or x == 15 else 1.0
            k = edge + rng.uniform(-amount, amount)
            return tuple(max(0, min(255, int(c * k))) for c in base)
        return paint

    def glow(x, y, rng):
        middle = 1 - abs(y - 3.5) / 4
        return mix(accent, white, 0.15 + 0.45 * middle * (0.8 + 0.2 * rng.random()))

    def keys(x, y, rng):
        if x % 2 == 1:
            return (150, 160, 176)
        return mix((236, 240, 248), (196, 204, 220), y / 7)

    def grille(x, y, rng):
        return (18, 20, 27) if (x + y) % 2 else (60, 66, 82)

    def glass(x, y, rng):
        streak = (x + y) % 7 < 2
        return mix(accent, white, 0.62 if streak else 0.22 + 0.08 * rng.random())

    swatch(img, "shell", grain((34, 36, 47), 0.07), seed)
    swatch(img, "panel", grain((62, 68, 86), 0.06), seed)
    swatch(img, "metal", grain((150, 160, 178), 0.06), seed)
    swatch(img, "glow", glow, seed)
    swatch(img, "keys", keys, seed)
    swatch(img, "grille", grille, seed)
    swatch(img, "tint", grain(mix((26, 27, 36), accent, 0.36), 0.08), seed)
    swatch(img, "glass", glass, seed)
    return img


# ---------------------------------------------------------------- boxes

#: The two sizes of a face: across and up.
SPANS = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}


def face(material, across, up):
    left, top = SWATCHES[material]
    face_json = {"texture": "#sheet"}
    turned = up > 8 and up > across
    if turned:
        across, up = up, across
    w, h = max(1, min(16, across)), max(1, min(8, up))
    u, v = left / 2, top / 2
    face_json["uv"] = [round(n, 3) for n in (u, v, u + w / 2, v + h / 2)]
    if turned:
        face_json["rotation"] = 90
    return face_json


def box(start, end, material, turn=None, **faces):
    """One box. ``turn`` is (axis, degrees) about its own middle; ``faces`` names another material for a side."""
    size = [b - a for a, b in zip(start, end)]
    element = {"from": list(start), "to": list(end)}
    if turn:
        axis, angle = turn[0], turn[1]
        origin = list(turn[2]) if len(turn) > 2 else [round((a + b) / 2, 3) for a, b in zip(start, end)]
        element["rotation"] = {"angle": angle, "axis": axis, "origin": origin}
    element["faces"] = {side: face(faces.get(side, material), size[a], size[b]) for side, (a, b) in SPANS.items()}
    return element


def void_bass():
    parts = [
        box((5, -4, 7), (11, 5, 9), "shell"),
        box((3, 2, 7.2), (5, 9, 8.8), "tint"), box((11, 1, 7.2), (13, 6, 8.8), "tint"),
        box((3.5, -3, 7.2), (5, 1, 8.8), "tint"), box((11, -4, 7.2), (12.5, 0, 8.8), "tint"),
        box((5, -5, 7.4), (11, -4, 8.6), "glow"), box((2.5, 3, 7.4), (3, 8, 8.6), "glow"),
        box((7, 5, 7.3), (9, 21, 8.8), "panel"),
        box((6.5, 21, 7), (9.5, 25, 8.8), "shell"), box((6.5, 25, 7.3), (9.5, 25.5, 8.5), "glow"),
        box((6, 0, 9), (10, 1, 9.4), "metal"), box((6, 2.5, 9), (10, 3.5, 9.4), "metal"), box((6, -3, 9), (10, -2, 9.5), "metal"),
    ]
    for i, y in enumerate((22, 23.5)):
        parts += [box((5.5, y, 7.4), (6.5, y + .8, 8.2), "metal"), box((9.5, y + .3, 7.4), (10.5, y + 1.1, 8.2), "metal")]
    parts += [box((x, -2.5, 9.2), (x + .25, 22, 9.45), "glow") for x in (7.15, 7.75, 8.0 + .2, 8.6)]
    return parts


def pulse_keytar():
    parts = [
        box((4, -5, 7), (11, 12, 9), "shell"), box((11, -5, 7.2), (12.5, 4, 8.8), "tint"), box((12.5, -4, 7.4), (13, 3, 8.6), "glow"),
        box((3.5, -4.5, 7.3), (4, 11.5, 8.7), "glow"),
        box((6, 12, 7.2), (9.5, 22, 8.8), "panel"), box((6, 22, 7), (9.5, 24, 9), "shell"), box((6.5, 24, 7.3), (9, 24.5, 8.7), "glow"),
        box((8.7, -4, 9), (10.3, 11, 9.3), "grille"),
    ]
    for i in range(8):
        y = -4 + i * 1.9
        parts.append(box((4.6, y, 9), (8.4, y + 1.7, 9.7), "keys"))
        if i % 4 != 3:
            parts.append(box((4.6, y + 1.45, 9.6), (6.6, y + 2.15, 10.1), "shell"))
    parts += [box((6.8, 13.2 + i * 2.1, 8.8), (8.7, 14.4 + i * 2.1, 9.2), "glow" if i % 2 else "glass") for i in range(4)]
    return parts


def crystal_harp():
    tops = (16.5, 15.5, 13.8, 12.1, 10.6)
    parts = [
        box((2, -2, 7), (4, 18, 9), "shell"), box((1.6, 2, 7.6), (2, 15, 8.4), "glow"),
        box((2, -4, 6.6), (14, -2, 9.4), "shell"), box((3, -2, 7.4), (13, -1.5, 8.6), "glow"),
        box((4, 16, 7.1), (7, 18, 8.9), "tint"), box((7, 14.5, 7.1), (10, 16.5, 8.9), "tint"), box((10, 12, 7.1), (12.5, 14.5, 8.9), "tint"),
        box((12, -2, 7.2), (13.5, 12.5, 8.8), "panel"),
        box((1.8, 18, 6.8), (4.2, 22, 9.2), "glass", ("y", 45)), box((2.3, 22, 7.3), (3.7, 24, 8.7), "glass", ("y", 45)),
        box((12.1, 12.5, 7.1), (13.9, 15, 8.9), "glass", ("y", 45)),
    ]
    parts += [box((4.9 + i * 1.5, -1.5, 7.75), (5.3 + i * 1.5, top, 8.25), "glass") for i, top in enumerate(tops)]
    return parts


def plasma_drums():
    parts = [
        box((-1, 5, 2), (17, 7, 14), "shell"), box((-1.5, 5.4, 3), (-1, 6.6, 13), "glow"), box((17, 5.4, 3), (17.5, 6.6, 13), "glow"),
        box((1, 4, 4), (15, 5, 12), "tint"), box((-1, 5.5, 1.4), (17, 6.5, 2), "grille"), box((-1, 5.5, 14), (17, 6.5, 14.6), "panel"),
    ]
    for row in range(2):
        for column in range(4):
            x, z = .2 + column * 4, 2.8 + row * 5.3
            parts.append(box((x, 7, z), (x + 3.6, 7.5, z + 4.8), "metal"))
            parts.append(box((x + .4, 7.4, z + .4), (x + 3.2, 8, z + 4.4), "glow" if (row + column) % 2 else "glass"))
    return parts


def grav_pad():
    parts = [
        box((3, 5, 3), (13, 6.6, 13), "shell"), box((1, 5, 5), (3, 6.4, 11), "tint"), box((13, 5, 5), (15, 6.4, 11), "tint"),
        box((5, 5, 1), (11, 6.4, 3), "tint"), box((5, 5, 13), (11, 6.4, 15), "tint"),
        box((5, 4, 5), (11, 5, 11), "glow"),
        box((4, 6.6, 4), (12, 7, 12), "panel"),
        box((6.3, 9.3, 6.3), (9.7, 12.7, 9.7), "glass", ("y", 45)), box((7, 8.7, 7), (9, 13.3, 9), "glass", ("y", 22.5)),
        box((3.4, 10.6, 3.4), (4.2, 11.4, 12.6), "glow"), box((11.8, 10.6, 3.4), (12.6, 11.4, 12.6), "glow"),
        box((4.2, 10.6, 3.4), (11.8, 11.4, 4.2), "glow"), box((4.2, 10.6, 11.8), (11.8, 11.4, 12.6), "glow"),
    ]
    for x in (4.5, 10.3):
        for z in (4.5, 10.3):
            parts.append(box((x, 7, z), (x + 1.2, 8, z + 1.2), "metal"))
    return parts


def reactor_horn():
    parts = [
        box((7, -6, 7), (9, -4.5, 9), "metal"), box((7.3, -4.5, 7.3), (8.7, 4, 8.7), "metal"),
        box((5.5, 4, 5.5), (10.5, 10, 10.5), "shell"), box((5.2, 5, 6.5), (10.8, 9, 9.5), "glow"), box((6.5, 5, 5.2), (9.5, 9, 10.8), "glow"),
        box((5, 3.6, 5), (11, 4.4, 11), "panel"), box((5, 9.6, 5), (11, 10.4, 11), "panel"),
        box((6.5, 10.4, 6.5), (9.5, 13, 9.5), "metal"),
        box((5.5, 13, 5.5), (10.5, 15, 10.5), "tint"), box((4, 15, 4), (12, 17, 12), "tint"),
        box((2.5, 17, 2.5), (13.5, 18.5, 13.5), "shell"), box((3.5, 18.5, 3.5), (12.5, 18.7, 12.5), "glow"), box((6, 18.7, 6), (10, 18.9, 10), "shell"),
        box((3.5, 0, 7.4), (4.7, 6, 8.6), "metal"), box((3.5, -1, 7.4), (7.4, 0, 8.6), "metal"), box((4.7, 5, 7.4), (5.6, 6, 8.6), "metal"),
    ]
    parts += [box((8.7, -3 + i * 2, 7.5), (10, -2 + i * 2, 8.5), "glass") for i in range(3)]
    return parts


def nebula_synth():
    parts = [
        box((-1, 4, 4), (17, 7, 13), "shell"), box((-1.6, 3.6, 3.6), (-1, 7.6, 13.4), "tint"), box((17, 3.6, 3.6), (17.6, 7.6, 13.4), "tint"),
        box((-1, 5, 3.6), (17, 5.6, 4), "glow"),
        box((0, 7, 9.5), (16, 8, 13), "panel"), box((1, 8, 12), (9, 11.5, 12.8), "shell", ("x", 22.5), north="glow"),
        box((13, 8, 10.7), (13.8, 13, 11.5), "metal"), box((12.2, 13, 9.9), (14.6, 15.4, 12.3), "glass", ("y", 45)),
    ]
    for i in range(10):
        x = -.6 + i * 1.72
        parts.append(box((x, 7, 4.4), (x + 1.55, 7.6, 9), "keys"))
        if i % 7 not in (2, 6):
            parts.append(box((x + 1.2, 7.5, 6.2), (x + 2.0, 8.1, 9), "shell"))
    parts += [box((1 + i * 2, 8, 10), (2.1 + i * 2, 8.8, 11.1), "metal" if i % 2 else "glass") for i in range(5)]
    return parts


def display(third, first, gui, ground, fixed):
    def view(rotation, translation, size):
        return {"rotation": rotation, "translation": translation, "scale": [size] * 3}
    left = {"thirdperson_lefthand": third, "firstperson_lefthand": first}
    views = {"thirdperson_righthand": third, "firstperson_righthand": first, **left, "gui": gui, "ground": ground, "fixed": fixed}
    return {name: view(*value) for name, value in views.items()}


#: Long instruments are held across the body, boards are carried flat in front, the horn points ahead.
ACROSS = display(([-90, 0, 110], [-5, 4, 4], .62), ([0, 0, 52], [-3, 1.5, 0], .48), ([0, 0, -45], [-1.2, -1.2, 0], .56),
                 ([0, 0, 90], [0, 2, 0], .5), ([0, 180, 45], [1, -1, 0], .6))
UPRIGHT = display(([-90, 0, 180], [-4, 5, 4], .6), ([0, -20, 8], [-2, 1, 0], .48), ([12, 25, 0], [0, -1.2, 0], .58),
                  ([0, 0, 0], [0, 3, 0], .5), ([0, 180, 0], [0, -1, 0], .6))
BOARD = display(([-90, 0, 180], [-5, 7, 4], .62), ([38, 180, 0], [-3, 4, 0], .5), ([30, 225, 0], [0, .5, 0], .6),
                ([0, 0, 0], [0, 2, 0], .5), ([-90, 0, 0], [0, 0, -3], .7))
AHEAD = display(([20, 0, 0], [-3, 6, 3], .6), ([-65, 0, 12], [-1, 2.5, -2], .42), ([25, 0, -45], [-1, -1, 0], .6),
                ([0, 0, 90], [0, 2, 0], .5), ([0, 180, 45], [1, -1, 0], .6))

DEEP, PAD, DRONE, LEAD = (139, 0, 255), (46, 107, 255), (0, 179, 164), (57, 255, 20)
PLUCK, DRUM, SYNTH = (0, 229, 255), (255, 41, 117), (255, 140, 0)

#: Id, colour, boxes, how it is held, voice family, pattern, and its own ingredients.
INSTRUMENTS = (
    ("void_bass", DEEP, void_bass, ACROSS, "deep_bass", ("  N", "SF ", "PS "), {"S": "minecraft:string", "N": "minecraft:obsidian"}),
    ("pulse_keytar", LEAD, pulse_keytar, ACROSS, "high_lead", ("  N", "QF ", "PQ "), {"Q": "minecraft:quartz", "N": "minecraft:redstone"}),
    ("crystal_harp", PLUCK, crystal_harp, UPRIGHT, "glassy_pluck", ("AAP", "SSF", "PPP"),
     {"A": "minecraft:amethyst_shard", "S": "minecraft:string"}),
    ("plasma_drums", DRUM, plasma_drums, BOARD, "percussion", ("LLL", "GFG", "PPP"),
     {"L": "minecraft:leather", "G": "#nerolandcore:materials/plasma_glass"}),
    ("grav_pad", PAD, grav_pad, BOARD, "sub_pad", (" E ", "GFG", "PPP"),
     {"E": "minecraft:ender_pearl", "G": "#nerolandcore:materials/plasma_glass"}),
    ("reactor_horn", DRONE, reactor_horn, AHEAD, "low_drone", ("C  ", "CFP", "  P"), {"C": "minecraft:copper_ingot"}),
    ("nebula_synth", SYNTH, nebula_synth, BOARD, "synth_texture", ("RGR", "QFQ", "PPP"),
     {"R": "minecraft:redstone", "Q": "minecraft:quartz", "G": "#nerolandcore:materials/plasma_glass"}),
)


# ---------------------------------------------------------------- output

class Output:
    """What this script writes, collected first so ``--check`` compares the very same bytes."""

    def __init__(self):
        self.files = {}

    def json(self, path, value):
        self.files[path] = (json.dumps(value, indent=2) + "\n").encode()

    def item_texture(self, name, img):
        data = io.BytesIO()
        img.save(data, "PNG")
        self.files[ASSETS / "textures" / "item" / (name + ".png")] = data.getvalue()

    def block_texture(self, name, img):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / (name + ".png")
            neroland_style.save_block(img, str(path), "neronotes")
            self.files[ASSETS / "textures" / "block" / (name + ".png")] = path.read_bytes()

    def recipe(self, name, pattern, key, count=1, category="misc"):
        result = {"id": "neronotes:" + name}
        if count > 1:
            result["count"] = count
        self.json(DATA / "recipe" / (name + ".json"), {"type": "minecraft:crafting_shaped", "category": category,
                                                       "key": key, "pattern": list(pattern), "result": result})

    def item(self, name, model):
        self.json(ASSETS / "items" / (name + ".json"), {"model": {"type": "minecraft:model", "model": model}})


def instruments(out):
    for name, accent, boxes, held, family, pattern, own in INSTRUMENTS:
        out.item_texture(name, sheet(accent, name))
        texture = "neronotes:item/" + name
        out.json(ASSETS / "models" / "item" / (name + ".json"), {
            "gui_light": "front" if held is ACROSS or held is AHEAD else "side",
            "textures": {"sheet": texture, "particle": texture}, "elements": boxes(), "display": held})
        out.item(name, "neronotes:item/" + name)
        out.recipe(name, pattern, {"P": "#c:plates/nero_alloy", "F": "neronotes:resonant_block_" + family, **own}, category="equipment")


# ---------------------------------------------------------------- stage blocks

DYES = {"white": (236, 240, 244), "orange": (255, 138, 24), "magenta": (226, 74, 214), "light_blue": (74, 196, 255),
        "yellow": (255, 218, 42), "lime": (138, 240, 40), "pink": (255, 140, 190), "gray": (116, 126, 138),
        "light_gray": (178, 188, 196), "cyan": (0, 214, 214), "purple": (156, 58, 238), "blue": (58, 92, 255),
        "brown": (168, 102, 52), "green": (70, 186, 52), "red": (255, 46, 50), "black": (58, 58, 72)}
PARTS = ((255, 41, 117), (0, 229, 255), (57, 255, 20), (255, 140, 0))
DIGITS = {1: ("010", "110", "010", "010", "111"), 2: ("111", "001", "111", "100", "111"),
          3: ("111", "001", "011", "001", "111"), 4: ("101", "101", "111", "001", "001")}
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}
SIX = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
       "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}


def canvas(base, seed, amount=5):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = rng.randint(-amount, amount)
            img.putpixel((x, y), tuple(max(0, min(255, c + k)) for c in base) + (255,))
    return img


def rect(img, left, top, right, bottom, colour):
    for y in range(top, bottom + 1):
        for x in range(left, right + 1):
            img.putpixel((x, y), tuple(colour) + (255,))


def frame(img, colour, low):
    rect(img, 0, 0, 15, 0, colour)
    rect(img, 0, 0, 0, 15, colour)
    rect(img, 0, 15, 15, 15, low)
    rect(img, 15, 0, 15, 15, low)


def stage_shell():
    img = canvas((36, 38, 50), "stage shell")
    frame(img, (58, 62, 80), (18, 19, 26))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rect(img, x, y, x, y, (96, 104, 126))
    rect(img, 3, 7, 12, 7, (22, 23, 31))
    rect(img, 3, 8, 12, 8, (52, 56, 72))
    return img


def stage_metal():
    img = canvas((118, 126, 144), "stage metal", 7)
    for y in range(0, 16, 4):
        rect(img, 0, y, 15, y, (146, 154, 172))
        rect(img, 0, y + 3, 15, y + 3, (90, 96, 114))
    return img


def console(playing):
    """The desk seen from above, its low edge at the bottom: a level display over four channels of faders."""
    img = canvas((30, 32, 43), "stage console", 3)
    frame(img, (70, 76, 96), (16, 17, 23))
    rect(img, 2, 1, 13, 5, (9, 12, 18))
    for part, colour in enumerate(PARTS):
        left = 2 + part * 3
        for bar in range(2):
            high = (3, 4, 2, 4, 3, 2, 4, 3)[part * 2 + bar] if playing else 1
            for y in range(high):
                rect(img, left + bar, 5 - y, left + bar, 5 - y, mix(colour, (255, 255, 255), 0.35 if y == high - 1 else 0))
        rect(img, left, 7, left + 1, 7, colour if playing else mix(colour, (20, 20, 28), 0.55))
        rect(img, left, 9, left, 13, (12, 13, 18))
        at = (10, 12, 9, 11)[part]
        rect(img, left - (1 if part else 0), at, left + 1, at, (206, 214, 228))
    return img


def desk_front(playing):
    img = stage_shell()
    rect(img, 2, 4, 13, 11, (16, 17, 23))
    for x in range(3, 13):
        rect(img, x, 5, x, 10, PARTS[(x - 3) * 4 // 10] if playing and (x * 7) % 5 > 1 else (44, 48, 62))
        rect(img, x, 5, x, 5 + (x * 5) % 4, (24, 26, 34))
    return img


def monitor_front(part):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), ((22, 24, 32) if (x + y) % 2 else (58, 64, 80)) + (255,))
    frame(img, (84, 92, 112), (34, 37, 48))
    colour = PARTS[part - 1]
    rect(img, 5, 4, 10, 12, (12, 13, 18))
    for y, row in enumerate(DIGITS[part]):
        for x, bit in enumerate(row):
            if bit == "1":
                rect(img, 6 + x, 6 + y, 6 + x, 6 + y, mix(colour, (255, 255, 255), 0.25))
    rect(img, 2, 14, 13, 14, colour)
    return img


def lens(colour, lit):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            far = min(1.0, ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 9)
            ring = 0.08 if int(far * 9) % 3 == 0 else 0
            tone = mix(colour, (255, 255, 255), max(0, 0.75 - far) + ring) if lit else mix(mix(colour, (16, 17, 23), 0.62), (255, 255, 255), ring)
            img.putpixel((x, y), tone + (255,))
    return img


def cue_front(powered):
    img = stage_shell()
    rect(img, 2, 3, 13, 9, (10, 12, 18))
    light = (255, 64, 64) if powered else (112, 26, 32)
    for beat in range(4):
        left = 3 + beat * 3
        on = powered and beat == 0
        rect(img, left, 4, left, 8, (255, 232, 232) if on else light)
        rect(img, left + 1, 6, left + 1, 6, light)
    rect(img, 6, 11, 9, 13, (20, 21, 28))
    rect(img, 7, 11, 8, 12, light)
    return img


def cue_side(powered):
    img = stage_shell()
    rect(img, 6, 5, 9, 10, (16, 17, 23))
    rect(img, 7, 6, 8, 9, (255, 64, 64) if powered else (112, 26, 32))
    return img


def part_box(start, end, texture, turn=None, hide=(), **faces):
    """A box of a block model: every face shows the piece of its 16 by 16 texture that lies there."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    spots = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
             "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0),
             "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    element = {"from": list(start), "to": list(end)}
    if turn:
        element["rotation"] = {"angle": turn[1], "axis": turn[0], "origin": list(turn[2])}
    element["faces"] = {}
    for side, uv in spots.items():
        if side in hide:
            continue
        chosen = faces.get(side, texture)
        if isinstance(chosen, dict):
            element["faces"][side] = chosen
        else:
            element["faces"][side] = {"uv": list(uv), "texture": "#" + chosen}
    return element


def block_model(out, name, boxes, particle="stage_shell", **textures):
    named = {key: "neronotes:block/" + value for key, value in textures.items()}
    named["particle"] = "neronotes:block/" + particle
    out.json(ASSETS / "models" / "block" / (name + ".json"), {"parent": "minecraft:block/block", "textures": named, "elements": boxes})


def block_files(out, name, variants, pattern, key, count=1):
    out.json(ASSETS / "blockstates" / (name + ".json"), {"variants": variants})
    entry = [{"type": "minecraft:item", "name": "neronotes:" + name}]
    sequence = "neronotes:blocks/" + name
    path = Path("data") / "neronotes" / "loot_table" / "blocks" / (name + ".json")
    out.json(RESOURCES / path, {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:survives_explosion"}], "entries": entry}],
        "random_sequence": sequence})
    out.json(RESOURCES.parent / "resources-26.3" / path, {"type": "minecraft:block", "pools": [{
        "condition": {"type": "minecraft:survives_explosion"}, "entries": entry, "rolls": 1}], "random_sequence": sequence})
    out.recipe(name, pattern, key, count)


def turned(model, turn):
    variant = {"model": "neronotes:block/" + model}
    variant.update({axis: degrees for axis, degrees in turn.items() if degrees})
    return variant


def stage_blocks(out):
    plate, glass = "#c:plates/nero_alloy", "#nerolandcore:materials/plasma_glass"
    out.block_texture("stage_shell", stage_shell())
    out.block_texture("stage_metal", stage_metal())
    top = {"uv": [0, 0, 16, 16], "texture": "#top", "rotation": 180}

    variants = {}
    for playing in (False, True):
        tail = "_playing" if playing else ""
        out.block_texture("stage_desk_top" + tail, console(playing))
        out.block_texture("stage_desk_front" + tail, desk_front(playing))
        tilt = ("x", -22.5, (8, 10, 8))
        block_model(out, "stage_desk" + tail, [
            part_box((1, 0, 3), (4, 7, 14), "metal"), part_box((12, 0, 3), (15, 7, 14), "metal"),
            part_box((4, 2, 11), (12, 7, 13), "shell"),
            part_box((0.5, 5.5, 2), (15.5, 9, 14), "shell", north="front"),
            part_box((0, 9, 0.5), (16, 11, 15.5), "shell", turn=tilt, up=top),
            part_box((1, 9, 10), (15, 11.5, 14), "shell"),
        ], shell="stage_shell", metal="stage_metal", top="stage_desk_top" + tail, front="stage_desk_front" + tail)
        for side, degrees in TURNS.items():
            variants[f"facing={side},playing={str(playing).lower()}"] = turned("stage_desk" + tail, {"y": degrees})
    block_files(out, "stage_desk", variants, ("GGG", "PRP", "P P"), {"P": plate, "G": glass, "R": "neronotes:resonator"})
    out.item("stage_desk", "neronotes:block/stage_desk")
    out.json(ASSETS / "models" / "item" / "stage_desk.json", {"parent": "neronotes:block/stage_desk"})

    variants = {}
    for part in range(1, 5):
        out.block_texture(f"stage_monitor_{part}", monitor_front(part))
        block_model(out, f"stage_monitor_{part}", [
            part_box((1, 0, 4.8), (15, 2, 14), "shell"), part_box((1.5, 2, 6.8), (14.5, 4, 14), "shell"),
            part_box((1.5, 4, 8.8), (14.5, 6, 14), "shell"), part_box((1.5, 6, 10.8), (14.5, 8, 14), "shell"),
            part_box((1, 0, 13), (15, 9, 15), "shell"),
            part_box((1, 4.5, 1.5), (15, 5.5, 12.5), "metal", turn=("x", -45, (8, 5, 7)), up=top),
        ], shell="stage_shell", metal="stage_metal", top=f"stage_monitor_{part}")
        for side, degrees in TURNS.items():
            variants[f"facing={side},part={part}"] = turned(f"stage_monitor_{part}", {"y": degrees})
    block_files(out, "stage_monitor", variants, ("PGP", "PNP"), {"P": plate, "G": glass, "N": "minecraft:note_block"}, 2)
    out.item("stage_monitor", "neronotes:block/stage_monitor_1")
    out.json(ASSETS / "models" / "item" / "stage_monitor.json", {"parent": "neronotes:block/stage_monitor_1"})

    variants = {}
    for dye, colour in DYES.items():
        for lit in (False, True):
            name = f"beat_light_{'glow' if lit else 'lens'}_{dye}"
            out.block_texture(name, lens(colour, lit))
            model = f"beat_light_{dye}" + ("_lit" if lit else "")
            block_model(out, model, [
                part_box((3, 0, 3), (13, 2, 13), "metal"), part_box((4, 2, 4), (12, 5, 12), "shell"),
                part_box((3, 5, 3), (13, 6, 13), "metal"),
                part_box((4, 6, 4), (12, 9, 12), "lens", hide=("down",)),
                part_box((5, 9, 5), (11, 10, 11), "lens", hide=("down",)),
            ], shell="stage_shell", metal="stage_metal", lens=name)
            for side, turn in SIX.items():
                variants[f"color={dye},facing={side},lit={str(lit).lower()}"] = turned(model, turn)
    block_files(out, "beat_light", variants, (" G ", "GLG", " P "), {"P": plate, "G": glass, "L": "minecraft:redstone_lamp"}, 4)
    out.item("beat_light", "neronotes:block/beat_light_cyan_lit")
    out.json(ASSETS / "models" / "item" / "beat_light.json", {"parent": "neronotes:block/beat_light_cyan_lit"})

    variants = {}
    for powered in (False, True):
        tail = "_on" if powered else ""
        out.block_texture("cue_box_front" + tail, cue_front(powered))
        out.block_texture("cue_box_side" + tail, cue_side(powered))
        block_model(out, "cue_box" + tail, [
            part_box((1, 0, 1), (15, 2, 15), "metal"), part_box((2, 2, 2), (14, 11, 14), "side", north="front", up="shell"),
            part_box((1, 11, 1), (15, 12, 15), "metal"), part_box((6, 12, 6), (10, 14, 10), "side"),
        ], shell="stage_shell", metal="stage_metal", front="cue_box_front" + tail, side="cue_box_side" + tail)
        for side, degrees in TURNS.items():
            variants[f"facing={side},powered={str(powered).lower()}"] = turned("cue_box" + tail, {"y": degrees})
    block_files(out, "cue_box", variants, ("PGP", "RNR", "PCP"), {
        "P": plate, "G": glass, "R": "minecraft:redstone", "N": "minecraft:note_block", "C": "minecraft:comparator"})
    out.item("cue_box", "neronotes:block/cue_box")
    out.json(ASSETS / "models" / "item" / "cue_box.json", {"parent": "neronotes:block/cue_box"})


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare instead of writing")
    arguments = parser.parse_args()
    out = Output()
    instruments(out)
    stage_blocks(out)
    stale = [path for path, data in out.files.items() if not path.is_file() or path.read_bytes() != data]
    if arguments.check:
        for path in stale:
            print("stale or missing:", path.relative_to(TOOLS.parent))
        return 1 if stale else 0
    for path in stale:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(out.files[path])
    print(f"{len(stale)} of {len(out.files)} files written")
    return 0


if __name__ == "__main__":
    sys.exit(main())
