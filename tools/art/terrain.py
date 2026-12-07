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
    """A round leafy tree or a pine, a little different every time, in the shapes of the map's
    trees (campaign.map_tree): rough heaps on a trunk, or three tiers each a cone over a short
    skirt. It draws the same random numbers as the trees it replaces, so each stands where it stood."""
    s = rnd.uniform(0.8, 1.25)
    lx, lz = rnd.uniform(-5, 5) * 0.012 * s, rnd.uniform(-5, 5) * 0.012 * s
    if rnd.random() < 0.45:
        h = 0.45 * s
        m.log((x, 0, z), (x + lx, h + 0.2 * s, z + lz), 0.085 * s, bark="trunk", cut="trunk", n=5)
        for i in range(3):
            a = rnd.uniform(0, 2 * math.pi)
            r = rnd.uniform(0.32, 0.42) * s
            off = 0.0 if i == 0 else 0.22 * s
            m.rock("leaf" if i != 1 else "leaf_dark",
                   (x + lx + math.cos(a) * off, h + 0.35 * s + (0.18 * s if i == 0 else 0), z + lz + math.sin(a) * off), r,
                   squash=(1, 0.9, 1), seed=int(a * 1000) + i, rough=0.14, ink=0.8)
    else:
        m.log((x, 0, z), (x, 0.3 * s, z), 0.07 * s, bark="trunk", cut="trunk", n=5)
        for i, (y, r, h) in enumerate(((0.2, 0.42, 0.55), (0.52, 0.33, 0.5), (0.82, 0.22, 0.42))):
            m.lathe("pine" if i % 2 == 0 else "pine_dark", (x + lx * i, y * s, z + lz * i),
                    [(r * s * 0.86, 0), (r * s, 0.07 * s), (0, h * s)], n=6, turn=25 * i, ink=0.8)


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
# map's trees, so their ink is drawn thinner (build.py). The woods fill most of the screen, so a
# tree is a few dozen triangles: the crowns are rough lumps, build.py drops the undersides the
# camera never sees, and the leaves are a pattern the game lays over them (leaves below,
# godot/forest.gdshader).
FOREST = ("oak", "fir", "birch", "bush")
# Each tree's height at size 1; godot/forest.gd HEIGHT holds the same numbers.
FOREST_HEIGHT = {"oak": 1.22, "fir": 1.42, "birch": 1.27, "bush": 0.42}


# The woods' shader cuts a crown's leafy edge out of the mesh a little inside its outline
# (godot/forest.gdshader FRAY), so the heaps and tiers are built this much larger than they show.
LEAF_GROW = 1.3


def _puff(m, mat, at, r, n, rnd, squash=0.9):
    """One heap of leaves: a rough ball of three rings. Each point also carries the plain ball's
    normal (dome), which the build writes over the mesh's own, so the light rounds the heap however
    few sides it has, and the shader knows how far out from the heap's middle a pixel lies. It gets
    no ink: the shader cuts and draws its edge."""
    bm = bmesh.new()
    dome = bm.verts.layers.float_vector.new("dome")
    x, y, z = at
    r *= LEAF_GROW

    def vert(el, a, out):
        c, s = math.cos(math.radians(el)), math.sin(math.radians(el))
        v = bm.verts.new(g2b(x + math.cos(a) * c * r * out, y + s * r * squash * out, z + math.sin(a) * c * r * out))
        v[dome] = g2b(math.cos(a) * c, s, math.sin(a) * c)
        return v

    turn = rnd.uniform(0, 2 * math.pi)
    top = vert(90, 0, 1.0)
    rings = []
    for k, el in enumerate((44, 4, -40)):
        # Each ring's points stand between the last one's, so no side is a straight run of edges.
        rings.append([vert(el + rnd.uniform(-4, 4), turn + 2 * math.pi * (i + k * 0.5) / n, rnd.uniform(0.95, 1.05))
                      for i in range(n)])
    for i in range(n):
        bm.faces.new((top, rings[0][i], rings[0][(i + 1) % n]))
        for upper, lower in zip(rings, rings[1:]):
            bm.faces.new((upper[i], lower[i], lower[(i + 1) % n], upper[(i + 1) % n]))
    bm.faces.new(rings[-1])
    bmesh.ops.triangulate(bm, faces=[f for f in bm.faces if len(f.verts) == 4])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    m._add("puff", bm, mat, smooth_angle=180, ink=0.0)


def _boughs(m, mat, y, r, h, n, rnd):
    """One tier of a fir: a cone on a short skirt that turns in under it. Its dome normals (as
    _puff) are a cone's on the slope and turn down over the skirt, so the tier is shaded under its
    edge and the shader cuts its outline in the skirt, as bough tips, and never at the mesh's edge.
    Each side has its own tip point, because a cone's tip has no one normal, and a ring half way
    up keeps that break in the light to the tip."""
    bm = bmesh.new()
    dome = bm.verts.layers.float_vector.new("dome")
    r *= LEAF_GROW
    turn = rnd.uniform(0, 2 * math.pi)

    def ring(out, yy, el):
        c, s = math.cos(math.radians(el)), math.sin(math.radians(el))
        vs = []
        for i in range(n):
            a = turn + 2 * math.pi * i / n
            k = out * rnd.uniform(0.94, 1.06)
            vs.append(bm.verts.new(g2b(math.cos(a) * k, yy, math.sin(a) * k)))
            vs[-1][dome] = g2b(math.cos(a) * c, s, math.sin(a) * c)
        return vs

    lip = 0.22 * r
    mid, rim, foot = ring(r * 0.5, y + lip + (h - lip) * 0.5, 40), ring(r, y + lip, 8), ring(r * 0.86, y, -50)
    for i in range(n):
        tip = bm.verts.new(g2b(0, y + h, 0))
        a = turn + 2 * math.pi * (i + 0.5) / n
        tip[dome] = g2b(math.cos(a) * 0.77, 0.64, math.sin(a) * 0.77)
        bm.faces.new((tip, mid[(i + 1) % n], mid[i]))
        for upper, lower in ((mid, rim), (rim, foot)):
            bm.faces.new((upper[i], upper[(i + 1) % n], lower[(i + 1) % n], lower[i]))
    bm.faces.new(foot)
    bmesh.ops.triangulate(bm, faces=[f for f in bm.faces if len(f.verts) == 4])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    m._add("boughs", bm, mat, smooth_angle=180, ink=0.0)


def forest(kind):
    """One tree of the woods round the village, at size 1, standing on the origin."""
    rnd = random.Random(FOREST.index(kind) + 31)
    m = Model(f"forest_{kind}")

    if kind == "oak":
        m.lathe("trunk", (0, 0, 0), [(0.11, 0), (0.075, 0.62)], n=5)
        # A wide crown: one big heap and four smaller ones round its shoulders.
        _puff(m, "leaf", (0.0, 0.88, 0.0), 0.4, 8, rnd)
        for i in range(4):
            a = 2 * math.pi * i / 4 + rnd.uniform(-0.3, 0.3)
            _puff(m, "leaf_dark" if i % 2 else "leaf", (math.cos(a) * 0.32, 0.66 + rnd.uniform(0, 0.08), math.sin(a) * 0.32),
                  rnd.uniform(0.25, 0.3), 7, rnd)
    elif kind == "fir":
        m.lathe("trunk", (0, 0, 0), [(0.065, 0), (0.05, 0.3)], n=5)
        # Three tiers, each narrower, so the fir stands tall over the round trees. Its shape tells
        # it apart; its green stays near the oak's.
        for i, (y, r, h) in enumerate(((0.16, 0.4, 0.56), (0.5, 0.32, 0.5), (0.82, 0.23, 0.6))):
            _boughs(m, "fir_dark" if i % 2 == 0 else "fir", y, r, h, 8, rnd)
    elif kind == "birch":
        m.lathe("birch", (0, 0, 0), [(0.055, 0), (0.04, 0.94)], n=5)
        # Two dark bands on the pale bark, the birch's mark, drawn without a rim so they stay bands.
        for y in (0.22, 0.5):
            m.lathe("birch_dark", (0, y, 0), [(0.06, 0), (0.058, 0.07)], n=5, ink=0.0)
        for i in range(3):
            a = 2 * math.pi * i / 3 + rnd.uniform(-0.5, 0.5)
            off = 0.0 if i == 0 else 0.19
            _puff(m, "birch_leaf" if i != 2 else "birch_leaf_dark", (math.cos(a) * off, 0.9 + (0.2 if i == 0 else 0), math.sin(a) * off),
                  0.26 if i == 0 else 0.22, 8 if i == 0 else 7, rnd, squash=1.1)
    else:
        # Low and round, with no trunk: two heaps that stand just clear of the ground, so the shader
        # cuts their lower edge into leaves too. A heap sunk in the ground ends in a straight line.
        a = rnd.uniform(0, 2 * math.pi)
        _puff(m, "leaf", (0, 0.2, 0), 0.32, 7, rnd, squash=0.95)
        _puff(m, "leaf_dark", (math.cos(a) * 0.27, 0.15, math.sin(a) * 0.27), 0.25, 6, rnd, squash=0.95)
    ob = m.join()
    # The game caps and fells trees by height (godot/forest.gd HEIGHT), so each is sized to its line.
    k = FOREST_HEIGHT[kind] / max((ob.matrix_world @ v.co).z for v in ob.data.vertices)
    for v in ob.data.vertices:
        v.co *= k


def _discs(p, cells, rnd, reach=0.8, jitter=0.25):
    """Round discs laid over one another like scales, one to a jittered grid cell, repeating over
    0..1. For every point of p: where it lies on the topmost disc that covers it, from the middle
    (0, 0) to the edge (length 1), that disc's number, and how deep it lies in the discs together,
    from 0 outside them all to 1 at a disc's middle.
    Discs and not the cells of the nearest middle, because cells meet along straight lines and a
    crown drawn with them looks cut from facets."""
    import numpy as np
    centre = rnd.uniform(-jitter, jitter, (cells, cells, 2)) + 0.5
    over = rnd.uniform(0.0, 1.0, (cells, cells))
    size = rnd.uniform(0.85, 1.0, (cells, cells)) * reach
    q = p * cells
    home = np.floor(q).astype(int)
    top = np.full(p.shape[:-1], -1.0)
    deep = np.zeros(p.shape[:-1])
    at = np.zeros_like(p)
    ident = np.zeros(p.shape[:-1], int)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            g = home + (dx, dy)
            i, j = g[..., 0] % cells, g[..., 1] % cells
            v = (q - (g + centre[i, j])) / size[i, j][..., None]
            far = np.hypot(v[..., 0], v[..., 1])
            deep = np.maximum(deep, 1.0 - far)
            wins = (far < 1.0) & (over[i, j] > top)
            top = np.where(wins, over[i, j], top)
            at = np.where(wins[..., None], v, at)
            ident = np.where(wins, i * cells + j, ident)
    return at, ident, deep


def leaves(path, size=384, cells=8, seed=7):
    """Writes the leaf pattern the woods' shader lays over the crowns (godot/forest.gdshader): a
    tiling picture of round leaf clumps that overlap like scales, each made of leaves a third its
    size. Red is the light on a clump and on its leaves, from the shaded lower right (0) to the lit
    upper left (1); the light alone parts a clump from the next, and no dark seam runs round it.
    Green is one tone per clump. Blue is 1 at a clump's middle and falls to 0 between clumps: the
    shader fills the low parts with ink where a heap turns away, so its edge is drawn clump by
    clump. The shader cuts red into flat tones, so the edges stay sharp at any zoom, and a phone
    never has to work the clumps out per pixel."""
    import struct
    import zlib

    import numpy as np
    rnd = np.random.default_rng(seed)
    u = (np.arange(size) + 0.5) / size
    p = np.stack(np.meshgrid(u, u, indexing="xy"), -1)  # p[row, column] = (u, v)
    light = np.array([-0.52, 0.66, 0.54])
    light /= np.linalg.norm(light)

    def dome(at, deep):
        # A gap between discs is a hole into the shade.
        v = at * 0.9
        n = np.concatenate([v, np.sqrt(1.0 - (v ** 2).sum(-1))[..., None]], -1)
        return np.where(deep > 0.0, 0.5 + 0.5 * n @ light, 0.0)

    at, clump, deep = _discs(p, cells, rnd)
    small, leaf, some = _discs(p, cells * 3, rnd)
    grain = rnd.uniform(0.0, 1.0, cells * cells * 9)[leaf]
    red = 0.72 * dome(at, deep) + 0.28 * dome(small, some) + 0.08 * (grain - 0.5)
    lo, hi = np.percentile(red, (2, 98))
    red = np.clip((red - lo) / (hi - lo), 0.0, 1.0)
    tone = np.where(deep > 0.0, rnd.uniform(0.0, 1.0, cells * cells)[clump], 0.5)
    img = np.stack([red, tone, deep], -1)
    rows = (img[::-1] * 255.0 + 0.5).astype(np.uint8)  # PNG rows run top down; v runs up

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data))

    raw = b"".join(b"\x00" + row.tobytes() for row in rows)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0))
    path.write_bytes(png + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def village_ground():
    ground(True, 7)


def field():
    ground(False, 11)
