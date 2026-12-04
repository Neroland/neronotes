#!/usr/bin/env python3
"""Generate NeroNotes' colony building for NeroColonies: the Bandstand (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0 or later) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroNotes ships one chain there, the Bandstand, levels I to III, and a building morale file
(``data/neronotes/nerocolonies/morale/bandstand.json``) that raises the morale target of a colony with a finished
Bandstand, more for each level. Both are data only: NeroNotes never depends on NeroColonies, and nothing here
gates a NeroNotes block, item, recipe or channel.

What it is: an open-air stage where the colony's Nerans gather in the evening (the ``social`` role). Level I is a
small raised stage on a starsteel plaza, with void-crystal footlights and two lamp posts. Level II is a wider stage
under a plasma-glass canopy on nero-alloy posts, with two rows of benches either side of a centre aisle. Level III
is the full bandstand: a rounded stage under a stepped canopy crowned with a void crystal, a glowing plasma-glass
aisle, three rows of benches, six lamp posts and, in an arc at the back of the stage, one Resonant Block of each of
the seven voice families, from Deep Bass on the left to High Lead on the right, with Percussion in the middle.

Safe by construction. Apart from Neroland Core's plain blocks (no block entity, nothing that moves or ticks), the
only NeroNotes blocks placed are the seven Resonant Blocks. A Resonant Block's block entity holds one thing, its
pitch; placing one records nothing about anyone, and anyone may tap it, exactly as anyone may tap a vanilla note
block (a tap is a local one-shot note on no channel). Never placed:

- the Resonator: its owner is recorded only by ``setPlacedBy`` when a player places it, so a colony-built one has
  no owner and no channel. It would sit dark and answer every player "denied" or "no disk";
- the Harmonic Gate (it moves players into the Soundforge, and colony power could charge it);
- the Disk Exchanger (a player's library machine, not a stage fitting);
- the transport lectern, pattern walls, voice pedestals, Disk Press and Publish Lectern (they refuse to work
  outside the Soundforge).

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``neronotes:`` and
``nerolandcore:`` blocks plus air here, materials only ``neronotes:`` and ``nerolandcore:`` items, at least one
material, never ``"stage": "founding"``, ``upgrade_to`` only inside ``neronotes``); every NeroNotes block a registered
block with an item and on the safe list, every material a registered item; NeroColonies' default size limits; a full
floor; a south entrance; every cell of the plaza, the benches and the stage reachable on foot from it, and every
Resonant Block beside such a cell; steady block light of at least 1 on every cell a mob could stand on, open or
roofed (a Resonant Block's flare is not counted); no floating block; upgrades never shrink; a lower level's Resonant
Blocks on the same plot cells in every higher level; all seven families in level III; a bill that rises per level;
the ``social`` role on every level; display names in ``en_us``; and the building morale file, one entry per level
with a rising ``bonus`` of 1 to 10. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the entrance
is; the stage stands at the north end. Layer 0 is the floor. The plot of the chain is its top level's footprint; a
lower level stands centred on X and flush with the plot's south edge, as NeroColonies places an upgrade. Standard
library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "neronotes", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE_FILE = os.path.join(DATA, "morale", "bandstand.json")
LANG = os.path.join(RES, "assets", "neronotes", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "neronotes", "blockstates")
ITEMS = os.path.join(RES, "assets", "neronotes", "items")

OWN = "neronotes"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
LEVELS = (1, 2, 3)
SOCIAL = "social"


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


# --------------------------------------------------------------------------- blocks

# Building blocks: Neroland Core's plain full cubes, no block entity, nothing that moves, spreads or ticks.
FLOOR = core("starsteel_block")
KERB = core("nero_alloy_block")        # the plaza's edge
STAGE = core("starsteel_block")        # the raised stage
BENCH = core("nero_alloy_block")       # benches: one-high runs a Neran or a player can sit up on
POST = core("nero_alloy_block")        # lamp posts and canopy posts
TRIM = core("starsteel_block")         # the canopy's rim
GLASS = core("plasma_glass_block")     # canopy panes and the glowing aisle: a steady block light of 4
LAMP = core("void_crystal_block")      # lamps, footlights and the crown: a steady block light of 6

# The seven Resonant Blocks, one per voice family, as they stand in the arc (west -> east).
FAMILIES = ("deep_bass", "sub_pad", "low_drone", "percussion", "synth_texture", "glassy_pluck", "high_lead")
RESONANT = {f: ns("resonant_block_" + f) for f in FAMILIES}
SAFE_FITTINGS = set(RESONANT.values())
FIXTURES = SAFE_FITTINGS       # priced one for one, never move between levels, and reachable on foot
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block"}

# Steady block light (from Neroland Core's block properties). A Resonant Block lights only while it flares, so it
# never counts towards the light rule.
LIGHTS = {GLASS: 4, LAMP: 6}

# NeroNotes goods on the bill beyond the blocks: Blank Resonant Disks, the Bandstand's repertoire (craftable in
# survival from copper, plasma glass and amethyst).
EXTRAS = {
    1: [(ns("blank_disk"), 2)],
    2: [(ns("blank_disk"), 4)],
    3: [(ns("blank_disk"), 8)],
}

# --------------------------------------------------------------------------- the chain

PLOT = (15, 13)
CX = 7                          # the centre column of the plot
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge (z = 12).
FOOTPRINTS = {1: (3, 6, 11, 12), 2: (1, 3, 13, 12), 3: (0, 0, 14, 12)}
HEIGHT = {1: 4, 2: 6, 3: 8}

# The stage of each level: rows of (plot z, x from, x to), raised one block.
STAGES = {
    1: [(6, 4, 10), (7, 4, 10), (8, 5, 9)],
    2: [(3, 3, 11), (4, 3, 11), (5, 3, 11), (6, 4, 10)],
    3: [(1, 4, 10), (2, 3, 11), (3, 3, 11), (4, 3, 11), (5, 3, 11), (6, 4, 10)],
}
# Footlights set into the stage's front row (plot x, plot z).
FOOTLIGHTS = {1: [(5, 8), (9, 8)], 2: [(4, 6), (7, 6), (10, 6)], 3: [(4, 6), (7, 6), (10, 6)]}
# Lamp posts: two posts of nero alloy under a void crystal.
POSTS = {
    1: [(3, 12), (11, 12)],
    2: [(1, 12), (13, 12), (1, 7), (13, 7)],
    3: [(0, 12), (14, 12), (0, 7), (14, 7), (0, 1), (14, 1)],
}
# Canopy: corner posts standing on the stage, and the roof layers (y, x from, x to, z from, z to, rim?).
CANOPY_POSTS = {2: [(3, 3), (11, 3), (3, 5), (11, 5)], 3: [(3, 2), (11, 2), (3, 5), (11, 5)]}
CANOPY = {
    2: [(5, 3, 11, 3, 5)],
    3: [(5, 3, 11, 1, 6), (6, 5, 9, 2, 5)],
}
CROWN = {3: (CX, 7, 3)}
# Benches: (plot z, x from, x to), one block high, either side of the centre aisle.
BENCHES = {
    1: [],
    2: [(9, 3, 5), (9, 9, 11), (11, 3, 5), (11, 9, 11)],
    3: [(8, 2, 5), (8, 9, 12), (10, 2, 5), (10, 9, 12)],
}
# The glowing aisle down the middle of the plaza (plot x, z from, z to).
AISLE = {3: (CX, 8, 12)}
# The Resonant Block arc at the back of the stage, standing on it (plot x, plot z), west -> east.
ARC = [(4, 3), (5, 2), (6, 2), (CX, 1), (8, 2), (9, 2), (10, 3)]
RESONANT_LEVEL = 3              # only the full bandstand carries instruments

NAMES = {1: "Bandstand I", 2: "Bandstand II", 3: "Bandstand III"}
STAGE_OF = {1: "settled", 2: "growing", 3: "thriving"}
MORALE = {1: 2, 2: 3, 3: 4}
MAX_MORALE_BONUS = 10          # NeroColonies' MoraleBonusRules.MAX_BONUS
MAX_PER_COLONY = 1


def bid_of(level):
    return "bandstand_%d" % level


class B:
    """A voxel grid in plot coordinates. Every unset cell of the footprint is air up to the top layer, so an upgrade
    clears what the smaller level below stood."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.h = HEIGHT[level]
        self.c = {}

    def inside(self, x, z):
        return self.x0 <= x <= self.x1 and self.z0 <= z <= self.z1

    def set(self, x, y, z, s):
        if not self.inside(x, z) or y < 0 or y >= self.h:
            raise SystemExit("%s: cell (%d,%d,%d) outside the level" % (bid_of(self.level), x, y, z))
        self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))


def bandstand(level):
    """One level of the Bandstand, in plot coordinates."""
    b = B(level)
    for x in rng(b.x0, b.x1):
        for z in rng(b.z0, b.z1):
            edge = x in (b.x0, b.x1) or z in (b.z0, b.z1)
            b.set(x, 0, z, KERB if edge else FLOOR)
            for y in range(1, b.h):
                b.set(x, y, z, AIR)
    for z, a, c in STAGES[level]:
        for x in rng(a, c):
            b.set(x, 1, z, STAGE)
    for x, z in FOOTLIGHTS[level]:
        b.set(x, 1, z, LAMP)
    for x, z in POSTS[level]:
        b.set(x, 1, z, POST)
        b.set(x, 2, z, POST)
        b.set(x, 3, z, LAMP)
    for x, z in CANOPY_POSTS.get(level, []):
        for y in range(2, 5):
            b.set(x, y, z, POST)
    for (y, xa, xb, za, zb) in CANOPY.get(level, []):
        for x in rng(xa, xb):
            for z in rng(za, zb):
                rim = x in (xa, xb) or z in (za, zb)
                b.set(x, y, z, TRIM if rim else GLASS)
    if level in CROWN:
        b.set(*CROWN[level], LAMP)
    for z, a, c in BENCHES[level]:
        for x in rng(a, c):
            b.set(x, 1, z, BENCH)
    if level in AISLE:
        x, za, zb = AISLE[level]
        for z in rng(za, zb):
            b.set(x, 0, z, GLASS)
    if level >= RESONANT_LEVEL:
        for (x, z), family in zip(ARC, FAMILIES):
            if b.get(x, 1, z) != STAGE:
                raise SystemExit("%s: the %s Resonant Block at %d,%d is not on the stage" % (
                    bid_of(level), family, x, z))
            b.set(x, 2, z, RESONANT[family])
    return b


# --------------------------------------------------------------------------- materials

def materials_for(level, states, lower_states):
    """The bill. Resonant Blocks are priced for what this level adds over the level below, one for one (the
    standing ones are kept, never re-laid). Lamps and glass one for one; bulk building blocks at 45 % (rounded up),
    as NeroColonies prices its own; then the level's Blank Disks. Largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid != AIR:
            counts[bid] = counts.get(bid, 0) + 1
    before = {}
    for s in lower_states:
        bid = block_id(s)
        if bid in FIXTURES:
            before[bid] = before.get(bid, 0) + 1
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in LIGHTS:
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.extend(EXTRAS[level])
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def to_doc(level, b, lower_states):
    W, D, H = b.x1 - b.x0 + 1, b.z1 - b.z0 + 1, b.h
    grid = {(x - b.x0, y, z - b.z0): s for (x, y, z), s in b.c.items()}
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.neronotes.%s" % bid_of(level), "category": "civic", "stage": STAGE_OF[level],
           "priority": 55 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "neronotes:%s" % bid_of(level + 1)
    doc["roles"] = [SOCIAL]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(level, grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_doc():
    return {"buildings": [{"building": "%s:%s" % (OWN, bid_of(level)), "bonus": MORALE[level]}
                          for level in LEVELS]}


def morale_dumps(doc):
    lines = ["{", '  "buildings": [']
    entries = doc["buildings"]
    for i, entry in enumerate(entries):
        lines.append("    %s%s" % (json.dumps(entry), "," if i < len(entries) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGE_NAMES = ("settled", "growing", "thriving")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest steady light less its Manhattan distance (occlusion ignored; the
    Bandstand is open on every side)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every cell a mob could stand on, open or roofed, whose feet get no steady block light."""
    lights = lights_of(g)
    return [c for c in standing_cells(doc, g) if light_at(lights, *c) < 1]


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGE_NAMES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != [SOCIAL]:
        problems.append("roles %r, not %s" % (doc.get("roles"), SOCIAL))
    if doc.get("unlocks"):
        problems.append("unlocks %r: the Bandstand opens no trade" % doc.get("unlocks"))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        if "[" in s:
            problems.append("%s is given properties; the Bandstand places default states only" % b)
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN and not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                                 and os.path.exists(os.path.join(ITEMS, name + ".json"))):
            problems.append("unknown NeroNotes block or block without an item: %s" % b)
        elif nsp == OWN and b not in SAFE_FITTINGS:
            problems.append("NeroNotes block %s is not safe for a colony to place" % b)
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no NeroNotes material on the bill")
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    # The plaza (y 1), the benches and the stage (y 2): every cell a Neran gathers on is reachable on foot.
    cut_off = [c for c in standing_cells(doc, g) if c[1] <= 2 and c not in seen]
    if cut_off:
        problems.append("%d gathering cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    for (x, y, z), s in g.items():
        if block_id(s) not in FIXTURES:
            continue
        near = any((x + dx, y + dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   for dy in (-1, 0, 1))
        if not near:
            problems.append("%s at %d,%d,%d cannot be reached on foot" % (block_id(s), x, y, z))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fitted_cells(doc, plot_w, plot_d):
    """Every fitted cell as (state, plot x, y, plot z): the level centred on X, flush with the south edge."""
    W, D, _ = dims(doc)
    x0, z0 = (plot_w - W) // 2, plot_d - D
    return {(s, x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def check_chain(docs):
    """A lower level's Resonant Blocks stand, in the same state, in every higher level; the top level has all seven
    families; the footprint grows; the bill rises."""
    problems = []
    top = docs[bid_of(3)]
    pw, pd, _ = dims(top)
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for lower in LEVELS:
        for upper in LEVELS:
            if upper <= lower:
                continue
            a = fitted_cells(docs[bid_of(lower)], pw, pd)
            b = fitted_cells(docs[bid_of(upper)], pw, pd)
            if not a <= b:
                problems.append("%s: Resonant Blocks move in %s: %s" % (bid_of(lower), bid_of(upper), sorted(a - b)))
    families = {block_id(s) for s in grid_of(top).values() if block_id(s) in FIXTURES}
    if families != SAFE_FITTINGS:
        problems.append("%s: not one Resonant Block of each family: %s" % (bid_of(3), sorted(families)))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def check_morale(doc, docs):
    problems = []
    entries = doc.get("buildings", [])
    named = [e.get("building") for e in entries]
    if named != ["%s:%s" % (OWN, bid_of(level)) for level in LEVELS]:
        problems.append("building morale names %s, not each Bandstand level once in order" % named)
    last = 0
    for entry in entries:
        bonus = entry.get("bonus")
        if not isinstance(bonus, int) or isinstance(bonus, bool) or bonus < 1 or bonus > MAX_MORALE_BONUS:
            problems.append("building morale %s: bonus must be 1 to %d" % (entry.get("building"), MAX_MORALE_BONUS))
        elif bonus <= last:
            problems.append("building morale %s: bonus does not rise" % entry.get("building"))
        else:
            last = bonus
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-12s %-6s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "instruments / lights"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        g = grid_of(d)
        lights = lights_of(g)
        low = min((light_at(lights, *c) for c in standing_cells(d, g)), default=0)
        print("%-12s %-6s %-9s %-8s %5d %d Resonant Blocks, %d lights, darkest standing cell %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            count(d, FIXTURES), len(lights), low))


def light_up(level, b, lower_states):
    """Sets void-crystal lamps into the floor until no standing cell is dark, each time under the open floor cell
    nearest the darkest one and its mirror across the centre column (never under a block, never in the aisle)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c[1], c[2], c[0]))
        x, z = x + b.x0, z + b.z0
        spots = [(abs(fx - x) + abs(fz - z), fz, fx) for fx in rng(b.x0, b.x1) for fz in rng(b.z0, b.z1)
                 if b.get(fx, 1, fz) == AIR and b.get(fx, 0, fz) in (FLOOR, KERB)]
        if not spots:
            break
        _, fz, fx = min(spots)
        for lx in {fx, 2 * CX - fx}:          # in mirrored pairs, so the plaza stays symmetric
            if b.inside(lx, fz) and b.get(lx, 1, fz) == AIR and b.get(lx, 0, fz) in (FLOOR, KERB):
                b.set(lx, 0, fz, LAMP)
    raise SystemExit("%s: could not light every standing cell" % bid_of(level))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, bandstand(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale_text = morale_dumps(morale_doc())
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + [(MORALE_FILE, morale_text)]):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        os.makedirs(os.path.dirname(MORALE_FILE), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + [(MORALE_FILE, morale_text)]:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and the building morale file" % len(docs))
    for path in list(texts) + [MORALE_FILE]:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    missing = 0
    for level in LEVELS:
        k = "blueprint.neronotes.%s" % bid_of(level)
        if lang.get(k) != NAMES[level]:
            print("LANG en_us needs %s: %s" % (json.dumps(k), json.dumps(NAMES[level])))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale_doc(), docs):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
