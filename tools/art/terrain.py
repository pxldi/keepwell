"""The ground under the village and under every battle: a board of grass tiles with trees round
it, thicker further out, and flowers, tufts and pebbles in the grass. The wild field has a stream.

The tufts and flowers are empties named tuft_<kind>_<n>. Godot plants the small model tuft_<kind>
at each one and sways it in the wind (godot/sway.gdshader), so the ground carries no baked grass.
"""
import math
import random

import bmesh
import bpy

from kit import Model, _object, _place, g2b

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
    ob = _object("ground.tiles", bm, mats[0])
    import kit
    ob.data.materials.clear()
    for name in mats:
        ob.data.materials.append(kit.material(name))
    m.parts.append(ob)


def round_tree(m, x, z, s, rnd, leaf="leaf", dark="leaf_dark", trunk="trunk", lumps=3, fine=False):
    """A lollipop of a tree: one big ball of leaves on a stubby trunk, with smaller balls pressed
    into its shoulders. s is its size; a tree 1 high has s = 1."""
    m.lathe(trunk, (x, 0, z), [(0.1 * s, 0), (0.07 * s, 0.12 * s), (0.065 * s, 0.5 * s)], n=6, plain=True)
    turn = rnd.uniform(0, 2 * math.pi)
    _lump(m, leaf, (x, 0.68 * s, z), 0.34 * s, 1.0, fine)
    for i in range(lumps):
        a = turn + 2 * math.pi * i / lumps + rnd.uniform(-0.3, 0.3)
        r = rnd.uniform(0.19, 0.24) * s
        _lump(m, dark if i % 2 else leaf, (x + math.cos(a) * 0.23 * s, rnd.uniform(0.46, 0.56) * s, z + math.sin(a) * 0.23 * s), r, 0.92, False)


def fir_tree(m, x, z, s, leaf="fir", dark="fir_dark", tiers=3):
    """A fir: fat, round-edged bells stacked on a short trunk, each smaller than the last."""
    m.lathe("trunk", (x, 0, z), [(0.075 * s, 0), (0.065 * s, 0.2 * s)], n=6, plain=True)
    for i in range(tiers):
        k = i / max(1, tiers - 1)
        r, y, h = (0.34 - 0.13 * k) * s, (0.13 + 0.29 * i * 2 / max(2, tiers - 1)) * s, (0.4 + 0.05 * k) * s
        m.lathe(dark if i % 2 == 0 else leaf, (x, y, z),
                [(r * 0.62, 0.0), (r * 0.93, 0.02 * s), (r, 0.07 * s), (r * 0.9, 0.13 * s), (r * 0.52, h * 0.62), (r * 0.22, h * 0.93), (0, h)], n=11, turn=25 * i, plain=True)


def _lump(m, mat, at, r, squash, fine):
    """One ball of leaves. The woods fill most of the screen, so only the big ones are cut finely."""
    bm = bmesh.new()
    bmesh.ops.create_icosphere(bm, subdivisions=2 if fine else 1, radius=r * (1.0 if fine else 1.06))
    _place(bm, m._o(at), (0, 0, 0), (1, squash, 1))
    m._add("lump", bm, mat, soft=False)


def tree(m, x, z, rnd):
    """A round leafy tree or a fir for the edge of the board, a little different every time."""
    s = rnd.uniform(0.95, 1.5)
    if rnd.random() < 0.55:
        round_tree(m, x, z, s, rnd)
    else:
        fir_tree(m, x, z, s)


def _stream(z):
    """Where the middle of the field's stream runs at z."""
    return -4.9 + 0.08 * z + 0.45 * math.sin(z * 0.33) + 0.2 * math.sin(z * 0.81 + 1)


def _ribbon(m, mat, hi, wider, y):
    """The stream's bed or its water: a flat, winding strip, wider by so much on each side."""
    bm = bmesh.new()
    steps = (hi - LO) * 2
    rows = []
    for i in range(steps + 1):
        z = LO + i / 2
        half = 0.72 + 0.1 * math.sin(z * 0.57 + 2) + wider * (1 + 0.35 * math.sin(z * 1.7))
        rows.append([bm.verts.new(g2b(_stream(z) + side * half, y, z)) for side in (-1, 0, 1)])
    for a, b in zip(rows, rows[1:]):
        for k in range(2):
            bm.faces.new((a[k], b[k], b[k + 1], a[k + 1]))
    m._add("ribbon", bm, mat, soft=False)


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
    m.box("soil", ((LO + HI) / 2, -0.3, (LO + HI) / 2), (HI - LO, 0.58, HI - LO))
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
        if not village and abs(x - _stream(z)) < 1.5:
            continue
        tree(m, x, z, rnd)
        placed += 1
    if not village:
        # A stream across one corner of the wild ground, on a bed of sand.
        _ribbon(m, "sand", HI, 0.2, 0.012)
        _ribbon(m, "water", HI, 0.0, 0.022)
        for i in range(14):
            z = LO + 2 + i * 3.8
            m.ball("water_light", (_stream(z) + rnd.uniform(-0.4, 0.4), 0.024, z), 0.08, squash=(1, 0.2, 2.2))
    tufts(n, village, random.Random(seed + 1))
    board = m.parts[:2]
    m.join(f"{m.name}.board", board)
    m.join(f"{m.name}.props", [p for p in m.parts if p.name != f"{m.name}.board"])


# The tufts Godot plants on the ground, by kind: grass in two shapes, and the three flowers.
TUFTS = ("grass_a", "grass_b", "flower", "flower_red", "white")


def _blade(m, mat, foot, tip, r):
    """A fat blade that swells above its foot and curls to a blunt tip."""
    bm = bmesh.new()
    rows = []
    for t, k in ((0.0, 0.6), (0.4, 1.0), (0.8, 0.6)):
        cx, cy, cz = (a + (b - a) * (t if i == 1 else t * t) for i, (a, b) in enumerate(zip(foot, tip)))
        rows.append([bm.verts.new(g2b(cx + math.cos(2 * math.pi * i / 5) * r * k, cy, cz + math.sin(2 * math.pi * i / 5) * r * k)) for i in range(5)])
    end = bm.verts.new(g2b(*tip))
    for lo, hi in zip(rows, rows[1:]):
        for i in range(5):
            bm.faces.new((lo[i], hi[i], hi[(i + 1) % 5], lo[(i + 1) % 5]))
    for i in range(5):
        bm.faces.new((rows[-1][i], end, rows[-1][(i + 1) % 5]))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    m._add("blade", bm, mat, soft=False)


def tuft(kind):
    """One tuft at size 1: a few fat, blunt blades, with a round bloom on a stem for the flowers."""
    rnd = random.Random(TUFTS.index(kind) + 1)
    m = Model(f"tuft_{kind}")
    flower = not kind.startswith("grass")
    blades = 3 if flower or kind == "grass_a" else 4
    for i in range(blades):
        a = 2 * math.pi * i / blades + rnd.uniform(-0.3, 0.3)
        off = rnd.uniform(0.02, 0.04)
        h = rnd.uniform(0.1, 0.17) * (0.7 if flower else 1)
        lean = math.radians(rnd.uniform(16, 30))
        x, z = math.cos(a) * off, math.sin(a) * off
        reach = math.sin(lean) * h
        _blade(m, "leaf" if i % 2 == 0 else "leaf_dark", (x, 0, z), (x + math.cos(a) * reach, h, z + math.sin(a) * reach), 0.03)
    if flower:
        m.capsule("leaf_dark", (0, 0, 0), (0, 0.17, 0), 0.014, n=4)
        for i in range(5):
            a = 2 * math.pi * i / 5
            _lump(m, kind, (math.cos(a) * 0.045, 0.2, math.sin(a) * 0.045), 0.034, 0.7, False)
        _lump(m, "gold" if kind == "white" else "white", (0, 0.215, 0), 0.028, 0.8, False)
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
    """Grass tufts all over the board: about one on every other tile of the plot, where the game is
    played, and fewer on the wild grass round it. Godot hides the ones under a building."""
    hi = n + 20
    spots = [(rnd.uniform(0, n), rnd.uniform(0, n)) for _ in range(n * n // 2)]
    while len(spots) < int(n * n // 2 + ((hi - LO) ** 2 - n * n) * 0.12):
        x, z = rnd.uniform(LO + 1, hi - 1), rnd.uniform(LO + 1, hi - 1)
        if not (0 <= x < n and 0 <= z < n):
            spots.append((x, z))
    for i, (x, z) in enumerate(spots):
        # Not in the field's stream.
        if not village and -14.5 < z < 36.5 and abs(x - (-6 + (z + 14) / 50 * 4)) < 1.1:
            continue
        _plant(f"tuft_grass_{'ab'[i % 2]}_{_count()}", x, z, rnd.random)


# The woods round the village (godot/forest.gd): a broad oak, a fir, a tall birch and a low bush for
# the undergrowth at the edge. The game plants hundreds of them, so a tree is a few hundred
# triangles, and build.py drops the undersides the camera never sees.
FOREST = ("oak", "fir", "birch", "bush")
# Each tree's height at size 1; godot/forest.gd HEIGHT holds the same numbers.
FOREST_HEIGHT = {"oak": 1.22, "fir": 1.42, "birch": 1.27, "bush": 0.42}


def forest(kind):
    """One tree of the woods round the village, standing on the origin."""
    rnd = random.Random(FOREST.index(kind) + 31)
    m = Model(f"forest_{kind}")
    if kind == "oak":
        round_tree(m, 0, 0, 1.2, rnd, lumps=4, fine=True)
    elif kind == "fir":
        fir_tree(m, 0, 0, 1.2)
    elif kind == "birch":
        # A tall egg of light leaves on a pale trunk with two dark bands, the birch's mark.
        m.lathe("birch", (0, 0, 0), [(0.075, 0), (0.055, 0.6)], n=6, plain=True)
        for y in (0.14, 0.3):
            m.lathe("birch_dark", (0, y, 0), [(0.074, 0), (0.07, 0.05)], n=6, plain=True)
        _lump(m, "birch_leaf", (0, 0.86, 0), 0.31, 1.32, True)
        for i in range(2):
            a = 2.2 * i + 0.6
            _lump(m, "birch_leaf_dark", (math.cos(a) * 0.17, 0.62, math.sin(a) * 0.17), 0.18, 1.0, False)
    else:
        _lump(m, "leaf", (0, 0.2, 0), 0.27, 0.9, True)
        _lump(m, "leaf_dark", (0.24, 0.13, 0.08), 0.18, 0.9, False)
        _lump(m, "leaf", (-0.12, 0.12, 0.2), 0.16, 0.9, False)
    ob = m.join()
    # The game caps and fells trees by height (godot/forest.gd HEIGHT), so each is sized to its line.
    k = FOREST_HEIGHT[kind] / max((ob.matrix_world @ v.co).z for v in ob.data.vertices)
    for v in ob.data.vertices:
        v.co *= k


def village_ground():
    ground(True, 7)


def field():
    ground(False, 11)
