"""The ground under the village and under every battle: a board of grass tiles with trees round
it, thicker further out, and flowers and pebbles in the grass. The wild field has a stream."""
import math
import random

import bmesh

from kit import Model, _object, g2b

LO = -20
VILLAGE, FIELD = 32, 16  # tiles across: core/Village.kt SIZE and core/Campaign.kt FIELD
FOG = (20, 22, 24)  # open tiles across at each Hearth level: core/Village.kt OPEN


def _tiles(m, village, rnd, n, hi):
    """One mesh of square tiles, a material each: the village plot checkered, a dirt path round
    it, and grass in two shades everywhere else."""
    mats = ["turf", "turf_dark", "plot", "plot_dark", "path"]
    bm = bmesh.new()
    for x in range(LO, hi):
        for z in range(LO, hi):
            inside = 0 <= x < n and 0 <= z < n
            edge = village and (x in (-1, n) and -1 <= z <= n or z in (-1, n) and -1 <= x <= n)
            if village and inside:
                k = 2 if (x + z) % 2 == 0 else 3
            elif edge:
                k = 4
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
    # A skirt of earth under the edge, so the square reads as a raised board.
    m.box("soil", ((LO + HI) / 2, -0.3, (LO + HI) / 2), (HI - LO, 0.58, HI - LO), bevel=0.0)
    for _ in range(140 if not village else 200):
        x, z = rnd.uniform(LO + 1, HI - 1), rnd.uniform(LO + 1, HI - 1)
        if -2 < x < n + 2 and -2 < z < n + 2:
            continue
        if rnd.random() < 0.5:
            c = rnd.choice(["flower", "flower_red", "white"])
            m.ball(c, (x, 0.05, z), 0.06, squash=(1, 0.6, 1), detail=1)
            m.ball("leaf", (x + 0.06, 0.02, z + 0.04), 0.05, squash=(1, 0.4, 1), detail=1)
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
    board = m.parts[:2]
    m.join(f"{m.name}.board", board)
    m.join(f"{m.name}.props", [p for p in m.parts if p.name != f"{m.name}.board"])


def fog(open_):
    """The blight fog round the open ground: a grey blanket over every tile of the plot outside the
    open square, a bank of puffs along its inner edge, and a few puffs drifting further out."""
    rnd = random.Random(open_)
    m = Model(f"fog_{open_}")
    n = VILLAGE
    lo, hi = (n - open_) / 2, (n + open_) / 2
    out = -1.2, n + 1.2  # past the plot's edge, over its dirt border
    for x0, x1, z0, z1 in ((out[0], out[1], out[0], lo), (out[0], out[1], hi, out[1]), (out[0], lo, lo, hi), (hi, out[1], lo, hi)):
        m.box("mist", ((x0 + x1) / 2, 0.03, (z0 + z1) / 2), (x1 - x0, 0.06, z1 - z0), bevel=0.0)

    def puff(x, z, r, detail):
        # Round enough that the ink does not show facets, so a puff reads as cloud and not as stone.
        m.ball("mist_light", (x, r * 0.3, z), r, squash=(1, 0.7, 1), detail=detail)

    # The bank: big overlapping puffs about a tile apart along each side, just outside the open square.
    steps = int(open_ / 1.1)
    for i in range(steps + 1):
        t = lo + open_ * i / steps
        for x, z, dx, dz in ((t, lo, 0, -1), (t, hi, 0, 1), (lo, t, -1, 0), (hi, t, 1, 0)):
            d = rnd.uniform(0.5, 0.8)
            puff(x + dx * d + rnd.uniform(-0.15, 0.15), z + dz * d + rnd.uniform(-0.15, 0.15), rnd.uniform(0.6, 0.8), 2)
    # Drifting puffs over the rest of the blanket.
    for _ in range(int((n * n - open_ * open_) / 14)):
        x, z = rnd.uniform(out[0], out[1]), rnd.uniform(out[0], out[1])
        if lo - 0.8 < x < hi + 0.8 and lo - 0.8 < z < hi + 0.8:
            continue
        puff(x, z, rnd.uniform(0.35, 0.55), 2)
    # The blanket is lit like the grass, so it keeps its grey under the cel bands and takes shadows.
    m.join(f"{m.name}.board", m.parts[:4])
    m.join(f"{m.name}.props", [p for p in m.parts if p.name != f"{m.name}.board"])


PATH_W = 0.55  # a path is narrower than a tile, so grass shows on both sides


def path_tile():
    """The patch of trodden dirt at the middle of a path tile. Lit like the ground, so it takes shadows."""
    m = Model("path")
    m.box("path", (0, 0.005, 0), (PATH_W, 0.01, PATH_W), bevel=0.0)
    m.join("path.board")


def path_link():
    """Dirt from the middle of one path tile to the middle of the next along x; the game turns it for z."""
    m = Model("path_link")
    m.box("path", (0, 0.005, 0), (1.0, 0.01, PATH_W), bevel=0.0)
    m.join("path_link.board")


def village_ground():
    ground(True, 7)


def field():
    ground(False, 11)
