"""Pieces that buildings share: pads, walls, roofs, doors, windows, towers, banners and yard clutter.

Every function takes the Model first and works in its coordinates; doors and windows sit on the
+z or +x face, the two the camera sees. docs/ART.md sets the rules: no part thinner than 0.06,
flat walls with a few large stones, thick roofs.
"""
import math
import random

PAD = 0.02  # height of the worn ground patch every building stands on

# The patch colour for what the old pads were made of: trodden grass, dug earth, raider mud.
PATCH = {"cobble": "patch", "marble": "patch", "dirt": "patch_dirt", "bog_dark": "patch_rot", "rot_dark": "patch_rot"}


def pad(m, tiles, mat="cobble", edge=None):
    """Trodden ground a little darker than the grass, filling the footprint less a hair, so the tiles a
    building covers show without a raised slab joining it to its neighbours. It is named .patch:
    the build leaves it lit, so it takes shadows like the ground."""
    s = tiles - 0.1
    ob = m.box(PATCH.get(mat, mat), (0, PAD / 2, 0), (s, PAD, s), bevel=0.0)
    ob.name = f"{m.name}.patch"


def door(m, x, y, z, w=0.28, h=0.42, facing="z", wood="door", frame="beam", step=True):
    """An arched plank door in a frame, with a ring handle."""
    along = facing == "z"

    def box(mat, c, size):
        m.box(mat, c if along else (c[2], c[1], c[0]), size if along else (size[2], size[1], size[0]),
              bevel=min(0.02, min(size) * 0.4))

    def arch(mat, c, r, t):
        m.cyl(mat, c if along else (c[2], c[1], c[0]), r, t, n=12, rot=(90, 0, 0) if along else (0, 0, 90),
              bevel=0.012)

    u, v = (x, z) if along else (z, x)
    box(frame, (u, y + h / 2, v), (w + 0.1, h + 0.04, 0.06))
    box(wood, (u, y + h / 2 - 0.02, v + 0.02), (w, h - 0.04, 0.06))
    arch(frame, (u, y + h - 0.03, v - 0.03), w / 2 + 0.05, 0.06)
    arch(wood, (u, y + h - 0.05, v - 0.01), w / 2, 0.06)
    box("beam", (u, y + h / 2 - 0.02, v + 0.05), (0.06, h - 0.1, 0.02))
    m.ball("brass", (x + w * 0.3, y + h * 0.42, z + 0.07) if along else (x + 0.07, y + h * 0.42, z - w * 0.3), 0.035)
    if step:
        box("stone_dark", (u, y - 0.01, v + 0.1), (w + 0.16, 0.06, 0.16))


def window(m, x, y, z, facing="z", w=0.22, h=0.24, shutters="moss_dark", box_flowers=False, glass="glass"):
    """A lit window: glowing glass in a frame, with shutters."""
    along = facing == "z"

    def box(mat, c, size, bevel=0.015):
        m.box(mat, c if along else (c[2], c[1], c[0]), size if along else (size[2], size[1], size[0]), bevel=bevel)

    u, v = (x, z) if along else (z, x)
    box("beam", (u, y, v), (w + 0.1, h + 0.1, 0.05))
    box(glass, (u, y, v + 0.015), (w, h, 0.05), bevel=0.008)
    if shutters:
        for side in (-1, 1):
            box(shutters, (u + side * (w / 2 + 0.1), y, v + 0.02), (0.1, h + 0.06, 0.04))
    if box_flowers:
        box("wood", (u, y - h / 2 - 0.06, v + 0.06), (w + 0.1, 0.07, 0.1))
        rnd = random.Random(int(x * 100 + y * 10 + z))
        for i in range(3):
            o = -w / 3 + i * w / 3
            c = (u + o, y - h / 2 - 0.01, v + 0.07)
            m.ball(rnd.choice(["flower", "flower_red", "leaf"]), c if along else (c[2], c[1], c[0]), 0.05, detail=1)


def arch_window(m, x, y, z, facing="z", w=0.2, h=0.36, frame="stone_dark", glass="glass"):
    """A tall window with a round top, for stone buildings."""
    if facing == "z":
        m.box(frame, (x, y, z), (w + 0.1, h, 0.05), bevel=0.015)
        m.cyl(frame, (x, y + h / 2, z - 0.025), w / 2 + 0.05, 0.05, n=12, rot=(90, 0, 0), bevel=0.01)
        m.box(glass, (x, y, z + 0.015), (w, h - 0.02, 0.05), bevel=0.006)
        m.cyl(glass, (x, y + h / 2 - 0.01, z - 0.005), w / 2, 0.05, n=12, rot=(90, 0, 0), bevel=0.0)
    else:
        m.box(frame, (x, y, z), (0.05, h, w + 0.1), bevel=0.015)
        m.cyl(frame, (x - 0.025, y + h / 2, z), w / 2 + 0.05, 0.05, n=12, rot=(0, 0, 90), bevel=0.01)
        m.box(glass, (x + 0.015, y, z), (0.05, h - 0.02, w), bevel=0.006)
        m.cyl(glass, (x - 0.005, y + h / 2 - 0.01, z), w / 2, 0.05, n=12, rot=(0, 0, 90), bevel=0.0)


def chimney(m, x, y, z, h, seed=3, glow=False, mat="stone", cap="stone_dark"):
    """A square stone chimney with a wider cap; glow puts embers in its mouth."""
    m.box(mat, (x, y + h / 2, z), (0.24, h, 0.24), bevel=0.035)
    m.box(cap, (x, y + h + 0.04, z), (0.32, 0.08, 0.32), bevel=0.025)
    if glow:
        m.box("ember", (x, y + h + 0.075, z), (0.16, 0.02, 0.16), bevel=0.005)


def _slope(depth, height, overhang):
    """Ridge height, eave depth and eave height of a prism roof as kit.prism builds it."""
    d = depth / 2 + overhang
    return height, d, height - height * (d / (depth / 2))


def _rolls(m, mat, at, length, depth, height, overhang, rows, r, lift):
    """Rods lying along x across both slopes of a roof, rows of them evenly down each slope."""
    x, y, z = at
    h, d, eave = _slope(depth, height, overhang)
    n = math.hypot(d, h - eave)
    ny, nz = d / n, (h - eave) / n  # outward normal of the +z slope
    for i in range(1, rows + 1):
        t = i / (rows + 1)
        for side in (-1, 1):
            m.cyl(mat, (x - length / 2, y + h - t * (h - eave) + ny * lift, z + side * (t * d + nz * lift)), r, length,
                  n=8, rot=(0, 0, 90), bevel=0.02)


def thatch_roof(m, at, width, depth, height, mat="thatch", edge="thatch_dark", overhang=0.15, bands=1):
    """A thick, soft thatch roof: a fat slab, a rolled band across each slope, rolled eaves and ridge."""
    x, y, z = at
    length = width + overhang * 2
    m.prism(mat, (x, y, z), length, depth, height, overhang=overhang, thick=0.16, bevel=0.07)
    _rolls(m, edge, at, length, depth, height, overhang, bands, 0.05, 0.03)
    h, d, eave = _slope(depth, height, overhang)
    for side in (-1, 1):
        m.cyl(edge, (x - length / 2, y + eave + 0.05, z + side * (d - 0.05)), 0.08, length, n=10, rot=(0, 0, 90),
              bevel=0.025)
    m.cyl(edge, (x - length / 2, y + h - 0.03, z), 0.1, length, n=10, rot=(0, 0, 90), bevel=0.03)


def tile_roof(m, at, width, depth, height, kind="tile", overhang=0.14, rows=2):
    """A tiled or slate roof: a slab, raised courses across each slope and a ridge cap."""
    x, y, z = at
    length = width + overhang * 2
    m.prism(kind, (x, y, z), length, depth, height, overhang=overhang, thick=0.11, bevel=0.04)
    _rolls(m, kind + "_dark", at, length, depth, height, overhang, rows, 0.035, 0.05)
    m.cyl(kind + "_dark", (x - length / 2, y + height, z), 0.075, length, n=10, rot=(0, 0, 90), bevel=0.025)


def roof(m, kind, at, width, depth, height, overhang=0.14, bands=1):
    if kind == "thatch":
        thatch_roof(m, at, width, depth, height, overhang=overhang + 0.01, bands=bands)
    else:
        tile_roof(m, at, width, depth, height, kind=kind, overhang=overhang)


def flag(m, x, z, base, height, cloth="moss", trim="gold"):
    """A pole with a pennant flying towards +x."""
    m.cyl("darkwood", (x, base, z), 0.03, height, n=8, bevel=0.0)
    m.ball(trim, (x, base + height + 0.03, z), 0.05, detail=1)
    top = base + height - 0.12
    m.box(cloth, (x + 0.15, top, z), (0.26, 0.18, 0.03), bevel=0.01)
    m.pyramid(cloth, (x + 0.28, top, z), 0.18, 0.03, 0.1, rot=(0, 0, 90))


def banner(m, x, y, z, facing="z", cloth="moss", trim="gold", h=0.42, w=0.22):
    """A banner hanging from a crossbar, with a diamond emblem and a pointed foot. y is the bar."""
    if facing == "z":
        m.cyl("darkwood", (x - w / 2 - 0.05, y, z), 0.03, w + 0.1, n=8, rot=(0, 0, 90), bevel=0.0)
        m.box(cloth, (x, y - h / 2, z), (w, h, 0.03), bevel=0.01)
        m.pyramid(cloth, (x, y - h, z), w, 0.03, 0.1, rot=(180, 0, 0))
        m.box(trim, (x, y - h * 0.45, z + 0.02), (w * 0.42, w * 0.42, 0.03), rot=(0, 0, 45), bevel=0.008)
    else:
        m.cyl("darkwood", (x, y, z - w / 2 - 0.05), 0.03, w + 0.1, n=8, rot=(90, 0, 0), bevel=0.0)
        m.box(cloth, (x, y - h / 2, z), (0.03, h, w), bevel=0.01)
        m.pyramid(cloth, (x, y - h, z), 0.03, w, 0.1, rot=(180, 0, 0))
        m.box(trim, (x + 0.02, y - h * 0.45, z), (0.03, w * 0.42, w * 0.42), rot=(45, 0, 0), bevel=0.008)


def merlons(m, cx, cz, y, w, d, size=0.16, mat="stone", gap=1.9):
    """Battlements along the edges of a w x d top."""
    for side in range(4):
        length = w if side % 2 == 0 else d
        k = max(2, int(length / (size * gap)))
        for i in range(k):
            t = -length / 2 + size / 2 + i * (length - size) / (k - 1)
            p = [(cx + t, cz + d / 2 - size / 2), (cx + w / 2 - size / 2, cz + t),
                 (cx + t, cz - d / 2 + size / 2), (cx - w / 2 + size / 2, cz + t)][side]
            m.box(mat, (p[0], y + size / 2, p[1]), (size, size, size), bevel=0.03)


def round_tower(m, x, z, r, h, base=0.0, wall="stone", band="stone_dark", cap="slate", cap_h=None, seed=5,
                windows=True, crown=False, glass="glass"):
    """A round tower with a footing, a band under the top and a conical cap, or battlements when crown is set."""
    m.cyl(band, (x, base, z), r + 0.04, 0.12, n=16, bevel=0.03)
    m.cyl(wall, (x, base, z), r, h, n=16, bevel=0.03)
    m.cyl(band, (x, base + h - 0.1, z), r + 0.03, 0.08, n=16, bevel=0.02)
    if windows:
        m.box(glass, (x + r * 0.68, base + h * 0.55, z + r * 0.68), (0.12, 0.2, 0.12), rot=(0, 45, 0), bevel=0.015)
    if crown:
        m.cyl(wall, (x, base + h, z), r + 0.06, 0.08, n=16, bevel=0.02)
        for i in range(6):
            a = i / 6 * 2 * math.pi
            m.box(wall, (x + math.cos(a) * r, base + h + 0.15, z + math.sin(a) * r), (0.14, 0.14, 0.14),
                  rot=(0, -math.degrees(a), 0), bevel=0.025)
    else:
        ch = cap_h or r * 2.0
        m.cyl(cap + "_dark", (x, base + h, z), r + 0.1, 0.06, n=16, bevel=0.02)
        m.cone(cap, (x, base + h + 0.05, z), r + 0.11, ch, n=16)
        m.ball("gold", (x, base + h + 0.05 + ch, z), 0.05, detail=1)


def barrel(m, x, z, y=0.0, wood="wood"):
    m.cyl(wood, (x, y, z), 0.11, 0.24, n=12, bevel=0.035)
    for yy in (0.03, 0.17):
        m.cyl("iron", (x, y + yy, z), 0.116, 0.04, n=12, bevel=0.0)


def crate(m, x, z, y=0.0, s=0.22, rot=0):
    m.box("wood", (x, y + s / 2, z), (s, s, s), rot=(0, rot, 0), bevel=0.025)
    m.box("darkwood", (x, y + s / 2, z), (s * 1.03, s * 0.28, s * 1.03), rot=(0, rot, 0), bevel=0.012)


def sack(m, x, z, y=0.0, cloth="cloth"):
    m.ball(cloth, (x, y + 0.1, z), 0.11, squash=(1, 1.05, 0.9), detail=1)
    m.cyl("leather", (x, y + 0.19, z), 0.045, 0.06, n=8, bevel=0.0)


def log_pile(m, x, z, length=0.45, along="x", rows=(3, 2, 1), r=0.065):
    """Logs stacked in a pyramid, lying along x or z, with pale cut ends."""
    y = r
    for k in rows:
        for i in range(k):
            o = (i - (k - 1) / 2) * r * 2.05
            if along == "x":
                m.cyl("trunk", (x - length / 2, y, z + o), r, length, n=8, rot=(0, 0, 90), bevel=0.015)
                m.cyl("cutwood", (x + length / 2 - 0.004, y, z + o), r * 0.75, 0.02, n=8, rot=(0, 0, 90), bevel=0.0)
            else:
                m.cyl("trunk", (x + o, y, z - length / 2), r, length, n=8, rot=(90, 0, 0), bevel=0.015)
                m.cyl("cutwood", (x + o, y, z + length / 2 - 0.004), r * 0.75, 0.02, n=8, rot=(90, 0, 0), bevel=0.0)
        y += r * 1.75


def torch(m, x, y, z, flame="fire"):
    m.cyl("darkwood", (x, y, z), 0.03, 0.2, n=8, bevel=0.0)
    m.ball(flame, (x, y + 0.22, z), 0.05, squash=(1, 1.4, 1), detail=1)


def fence(m, x0, z0, x1, z1, posts=5, mat="wood", y=0.0):
    for i in range(posts):
        t = i / (posts - 1)
        m.box(mat, (x0 + (x1 - x0) * t, y + 0.13, z0 + (z1 - z0) * t), (0.07, 0.26, 0.07), bevel=0.02)
    length = math.hypot(x1 - x0, z1 - z0)
    yaw = math.degrees(math.atan2(x1 - x0, z1 - z0))
    m.box(mat, ((x0 + x1) / 2, y + 0.16, (z0 + z1) / 2), (0.05, 0.07, length), rot=(0, yaw, 0), bevel=0.015)


def timber_walls(m, w, d, y0, h, wall="plaster", beam="beam", posts=2):
    """Plaster between dark beams: corner posts, a top plate and mid posts on the two seen faces."""
    m.box(wall, (0, y0 + h / 2, 0), (w, h, d), bevel=0.04)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(beam, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.09, h + 0.02, 0.09), bevel=0.025)
    m.box(beam, (0, y0 + h - 0.04, d / 2 + 0.005), (w + 0.04, 0.08, 0.07), bevel=0.02)
    m.box(beam, (w / 2 + 0.005, y0 + h - 0.04, 0), (0.07, 0.08, d + 0.04), bevel=0.02)
    for i in range(1, posts):
        m.box(beam, (-w / 2 + i * w / posts, y0 + h / 2, d / 2 + 0.005), (0.07, h, 0.06), bevel=0.02)
        m.box(beam, (w / 2 + 0.005, y0 + h / 2, -d / 2 + i * d / posts), (0.06, h, 0.07), bevel=0.02)


def plank_walls(m, w, d, y0, h, wood="wood", dark="darkwood"):
    """Plank walls: one mass with two raised dark bands and corner posts."""
    m.box(wood, (0, y0 + h / 2, 0), (w, h, d), bevel=0.035)
    for t in (0.35, 0.7):
        y = y0 + h * t
        m.box(dark, (0, y, 0), (w + 0.03, 0.06, d + 0.03), bevel=0.015)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(dark, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.09, h + 0.02, 0.09), bevel=0.025)


def stone_walls(m, w, d, y0, h, seed=1, mats=("stone", "stone_dark"), course=0.15, size=0.26):
    """A flat stone mass with a footing course and large quoins up the corners."""
    m.box(mats[0], (0, y0 + h / 2, 0), (w, h, d), bevel=0.045)
    m.box(mats[1], (0, y0 + 0.05, 0), (w + 0.05, 0.1, d + 0.05), bevel=0.03)
    k = max(1, int((h - 0.12) / course))
    for i in range(k):
        y = y0 + 0.12 + (i + 0.5) * (h - 0.12) / k
        long = i % 2 == 0
        for sx in (-1, 1):
            for sz in (-1, 1):
                a, b = (size, size * 0.6) if long else (size * 0.6, size)
                m.box(mats[1], (sx * (w / 2 - a / 2 + 0.02), y, sz * (d / 2 - b / 2 + 0.02)),
                      (a, course * 0.82, b), bevel=0.025, seg=1)
