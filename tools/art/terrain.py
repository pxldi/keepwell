"""The ground under the village and under every battle: a board of grass tiles with trees round
it, thicker further out, and flowers, tufts and pebbles in the grass. The wild field has a stream.

The tufts and flowers are empties named tuft_<kind>_<n>. Godot plants the small model tuft_<kind>
at each one and sways it in the wind (godot/sway.gdshader), so the ground carries no baked grass.
"""
import math
import random

import bmesh
import bpy

from kit import Model, _object, g2b

LO = -20
VILLAGE, FIELD = 32, 16  # tiles across: core/Village.kt SIZE and core/Campaign.kt FIELD


def _tiles(m, village, rnd, n, hi):
    """One mesh of square tiles, a material each: the village plot checkered and grass in two shades
    everywhere else."""
    mats = ["turf", "turf_dark", "plot", "plot_dark"]
    bm = bmesh.new()
    for x in range(LO, hi):
        for z in range(LO, hi):
            inside = 0 <= x < n and 0 <= z < n
            edge = village and (x in (-1, n) and -1 <= z <= n or z in (-1, n) and -1 <= x <= n)
            if village and inside:
                k = 2 if (x + z) % 2 == 0 else 3
            elif edge:
                # The ring round the plot draws no random number, so the trees and flowers stand
                # where they stood when it was a dirt path.
                k = 0
            else:
                k = 0 if rnd.random() < 0.55 else 1
            vs = [bm.verts.new(g2b(*p)) for p in ((x, 0, z + 1), (x + 1, 0, z + 1), (x + 1, 0, z), (x, 0, z))]
            f = bm.faces.new(vs)
            f.material_index = k
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    ob = _object("ground.tiles", bm, mats[0], smooth_angle=1)
    import kit
    ob.data.materials.clear()
    for name in mats:
        ob.data.materials.append(kit.material(name))
    m.parts.append(ob)


def tree(m, x, z, rnd):
    """A round leafy tree or a pine, a little different every time."""
    s = rnd.uniform(0.8, 1.25)
    lean = (rnd.uniform(-5, 5), 0, rnd.uniform(-5, 5))
    if rnd.random() < 0.45:
        h = 0.45 * s
        m.cyl("trunk", (x, 0, z), 0.09 * s, h + 0.2 * s, n=7, rot=lean, r_top=0.07 * s, bevel=0.02)
        for i in range(3):
            a = rnd.uniform(0, 2 * math.pi)
            r = rnd.uniform(0.32, 0.42) * s
            off = 0.0 if i == 0 else 0.22 * s
            m.ball("leaf" if i != 1 else "leaf_dark",
                   (x + math.cos(a) * off, h + 0.35 * s + (0.18 * s if i == 0 else 0), z + math.sin(a) * off), r,
                   squash=(1, 0.9, 1), detail=1)
    else:
        m.cyl("trunk", (x, 0, z), 0.07 * s, 0.3 * s, n=6, bevel=0.015)
        for i, (y, r, h) in enumerate(((0.2, 0.42, 0.55), (0.52, 0.33, 0.5), (0.82, 0.22, 0.42))):
            m.cone("pine" if i % 2 == 0 else "pine_dark", (x, y * s, z), r * s, h * s, n=8, rot=lean)


def ground(village, seed):
    rnd = random.Random(seed)
    m = Model("ground" if village else "field")
    n = VILLAGE if village else FIELD
    HI = n + 20
    _tiles(m, village, rnd, n, HI)
    # The flowers' turn and size come from their own draws, so the trees stand where they stood.
    look = random.Random(seed + 2)
    _planted[0] = 0
    # A skirt of earth under the edge, so the square reads as a raised board.
    m.box("soil", ((LO + HI) / 2, -0.3, (LO + HI) / 2), (HI - LO, 0.58, HI - LO), bevel=0.0)
    for _ in range(140 if not village else 200):
        x, z = rnd.uniform(LO + 1, HI - 1), rnd.uniform(LO + 1, HI - 1)
        if -2 < x < n + 2 and -2 < z < n + 2:
            continue
        if rnd.random() < 0.5:
            c = rnd.choice(["flower", "flower_red", "white"])
            _plant(f"tuft_{c}_{_count()}", x, z, look.random)
        else:
            m.rock("rock", (x, 0.02, z), rnd.uniform(0.06, 0.12), seed=rnd.randrange(999))
    placed = 0
    while placed < 150:
        x, z = rnd.uniform(LO + 1, HI - 1), rnd.uniform(LO + 1, HI - 1)
        d = max(-x, x - n, -z, z - n)
        if d < 2.6 or rnd.random() > min(1.0, (d - 1.5) / 5):
            continue
        tree(m, x, z, rnd)
        placed += 1
    if not village:
        # A stream across one corner of the wild ground.
        for i in range(40):
            t = i / 39
            x, z = -6 + t * 4, -14 + t * 50
            m.box("water", (x, 0.01, z), (1.25, 0.03, 1.45), bevel=0.0)
            if i % 3 == 0:
                m.ball("water_light", (x + rnd.uniform(-0.4, 0.4), 0.03, z), 0.08, squash=(1.6, 0.3, 1), detail=1)
    tufts(n, village, random.Random(seed + 1))
    board = m.parts[:2]
    m.join(f"{m.name}.board", board)
    m.join(f"{m.name}.props", [p for p in m.parts if p.name != f"{m.name}.board"])


# The tufts Godot plants on the ground, by kind: grass in two shapes, and the three flowers.
TUFTS = ("grass_a", "grass_b", "flower", "flower_red", "white")


def tuft(kind):
    """One tuft at size 1: a fan of leaning blades, with a bloom on a taller stem for the flowers.
    The blades get no ink, because a rim round a blade this thin would draw it as a black line;
    the bloom keeps its rim like the flowers it replaces."""
    rnd = random.Random(TUFTS.index(kind) + 1)
    m = Model(f"tuft_{kind}")
    flower = not kind.startswith("grass")
    blades = 4 if flower else (5 if kind == "grass_a" else 6)
    for i in range(blades):
        a = 2 * math.pi * i / blades + rnd.uniform(-0.35, 0.35)
        off = rnd.uniform(0.015, 0.05)
        h = rnd.uniform(0.12, 0.2) * (0.8 if flower else 1)
        lean = rnd.uniform(16, 30)
        m.cone("leaf" if i % 2 == 0 else "leaf_dark", (math.cos(a) * off, 0, math.sin(a) * off), 0.032, h, n=3,
               rot=(lean, 90 - math.degrees(a), 0))
    if flower:
        m.cyl("leaf_dark", (0, 0, 0), 0.018, 0.2, n=4, bevel=0)
    m.join(f"tuft_{kind}.blades")
    if flower:
        m.parts = []
        m.ball(kind, (0, 0.22, 0), 0.06, squash=(1, 0.6, 1), detail=1)
        m.join(f"tuft_{kind}")


_planted = [0]


def _count():
    _planted[0] += 1
    return _planted[0]


def _plant(name, x, z, draw):
    """An empty where Godot plants a tuft, turned and sized a little differently each time."""
    ob = bpy.data.objects.new(name, None)
    ob.location = g2b(x, 0, z)
    ob.rotation_euler = (0, 0, draw() * 2 * math.pi)
    k = 0.9 + draw() * 0.6
    ob.scale = (k, k, k)
    bpy.context.scene.collection.objects.link(ob)


def tufts(n, village, rnd):
    """Grass tufts all over the board: about one on every tile of the plot, where the game is
    played, and fewer on the wild grass round it. Godot hides the ones under a building."""
    hi = n + 20
    spots = [(rnd.uniform(0, n), rnd.uniform(0, n)) for _ in range(n * n)]
    while len(spots) < int(n * n + ((hi - LO) ** 2 - n * n) * 0.12):
        x, z = rnd.uniform(LO + 1, hi - 1), rnd.uniform(LO + 1, hi - 1)
        if not (0 <= x < n and 0 <= z < n):
            spots.append((x, z))
    for i, (x, z) in enumerate(spots):
        # Not in the field's stream.
        if not village and -14.5 < z < 36.5 and abs(x - (-6 + (z + 14) / 50 * 4)) < 1.1:
            continue
        _plant(f"tuft_grass_{'ab'[i % 2]}_{_count()}", x, z, rnd.random)


# The woods round the village (godot/forest.gd): a broad oak, a tall fir, a pale birch and a low
# bush for the undergrowth at the edge. Godot plants them 1.2 to 2.2 times their size, like the
# map's trees, so their ink is drawn thinner (build.py).
FOREST = ("oak", "fir", "birch", "bush")


def forest(kind):
    """One tree of the woods round the village, at size 1, standing on the origin."""
    rnd = random.Random(FOREST.index(kind) + 31)
    m = Model(f"forest_{kind}")
    lean = (rnd.uniform(-4, 4), 0, rnd.uniform(-4, 4))
    if kind == "oak":
        m.cyl("trunk", (0, 0, 0), 0.1, 0.62, n=7, rot=lean, r_top=0.07, bevel=0.02)
        # A wide crown of four heaps: a big one on top and three round its shoulders.
        m.ball("leaf", (0.0, 0.86, 0.0), 0.38, squash=(1, 0.85, 1), detail=1)
        for i in range(3):
            a = 2 * math.pi * i / 3 + rnd.uniform(-0.4, 0.4)
            m.ball("leaf_dark" if i == 1 else "leaf", (math.cos(a) * 0.27, 0.66 + rnd.uniform(0, 0.08), math.sin(a) * 0.27),
                   rnd.uniform(0.27, 0.32), squash=(1, 0.85, 1), detail=1)
    elif kind == "fir":
        m.cyl("trunk", (0, 0, 0), 0.06, 0.24, n=6, bevel=0.015)
        # Five tiers, each narrower, so the fir stands tall and dark over the round trees.
        for i, (y, r, h) in enumerate(((0.16, 0.4, 0.5), (0.42, 0.34, 0.46), (0.66, 0.28, 0.42), (0.88, 0.21, 0.38), (1.08, 0.14, 0.34))):
            m.cone("pine_dark" if i % 2 == 0 else "pine", (0, y, 0), r, h, n=7, rot=lean)
    elif kind == "birch":
        m.cyl("birch", (0, 0, 0), 0.055, 0.9, n=6, rot=lean, r_top=0.04, bevel=0.01)
        # Two dark bands on the pale bark, the birch's mark, thick enough to keep their colour.
        for y in (0.22, 0.48):
            m.cyl("birch_dark", (0, y, 0), 0.062, 0.06, n=6, rot=lean, bevel=0)
        for i in range(3):
            a = 2 * math.pi * i / 3 + rnd.uniform(-0.5, 0.5)
            off = 0.0 if i == 0 else 0.15
            m.ball("birch_leaf" if i != 2 else "birch_leaf_dark", (math.cos(a) * off, 0.9 + (0.16 if i == 0 else 0), math.sin(a) * off),
                   rnd.uniform(0.2, 0.25), squash=(1, 1.15, 1), detail=1)
    else:
        # Low and round: three heaps on the ground and no trunk.
        for i in range(3):
            a = 2 * math.pi * i / 3 + rnd.uniform(-0.4, 0.4)
            off = 0.0 if i == 0 else 0.18
            m.ball("leaf_dark" if i == 2 else "leaf", (math.cos(a) * off, 0.16 + (0.06 if i == 0 else 0), math.sin(a) * off),
                   0.24 if i == 0 else 0.19, squash=(1, 0.8, 1), detail=1)
    m.join()


def village_ground():
    ground(True, 7)


def field():
    ground(False, 11)
