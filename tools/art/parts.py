"""Pieces that buildings share: doors, windows, roofs, towers, banners and yard clutter.

Every function takes the Model first and works in its coordinates; doors and windows sit on the
+z or +x face, the two the camera sees.
"""
import math
import random


def door(m, x, y, z, w=0.26, h=0.4, facing="z", wood="door", frame="beam", step=True):
    """An arched plank door with a frame and a ring handle."""
    if facing == "z":
        m.box(frame, (x, y + h / 2, z), (w + 0.08, h + 0.04, 0.05), bevel=0.015)
        m.box(wood, (x, y + h / 2 - 0.01, z + 0.02), (w, h - 0.02, 0.04), bevel=0.012)
        m.cyl(wood, (x, y + h - 0.03, z + 0.02), w / 2, 0.04, n=10, rot=(90, 0, 0), bevel=0.01)
        m.cyl(frame, (x, y + h - 0.03, z), w / 2 + 0.04, 0.05, n=10, rot=(90, 0, 0), bevel=0.01)
        for i in (-1, 1):
            m.box("beam", (x + i * w / 4, y + h / 2, z + 0.045), (0.012, h * 0.9, 0.01), bevel=0.003)
        m.ball("brass", (x + w * 0.3, y + h * 0.45, z + 0.05), 0.022)
        if step:
            m.box("stone_dark", (x, y - 0.02, z + 0.1), (w + 0.12, 0.05, 0.14), bevel=0.02)
    else:
        m.box(frame, (x, y + h / 2, z), (0.05, h + 0.04, w + 0.08), bevel=0.015)
        m.box(wood, (x + 0.02, y + h / 2 - 0.01, z), (0.04, h - 0.02, w), bevel=0.012)
        m.cyl(wood, (x + 0.02, y + h - 0.03, z), w / 2, 0.04, n=10, rot=(0, 0, 90), bevel=0.01)
        m.cyl(frame, (x, y + h - 0.03, z), w / 2 + 0.04, 0.05, n=10, rot=(0, 0, 90), bevel=0.01)
        m.ball("brass", (x + 0.05, y + h * 0.45, z - w * 0.3), 0.022)
        if step:
            m.box("stone_dark", (x + 0.1, y - 0.02, z), (0.14, 0.05, w + 0.12), bevel=0.02)


def window(m, x, y, z, facing="z", w=0.2, h=0.22, shutters="moss_dark", box_flowers=False, glass="glass"):
    """A lit window: glowing glass, a cross bar, a frame and two shutters."""
    if facing == "z":
        m.box("beam", (x, y, z), (w + 0.06, h + 0.06, 0.04), bevel=0.012)
        m.box(glass, (x, y, z + 0.012), (w, h, 0.03), bevel=0.005)
        m.box("beam", (x, y, z + 0.03), (w, 0.02, 0.012), bevel=0.003)
        m.box("beam", (x, y, z + 0.03), (0.02, h, 0.012), bevel=0.003)
        if shutters:
            for side in (-1, 1):
                m.box(shutters, (x + side * (w / 2 + 0.07), y, z + 0.02), (0.085, h + 0.02, 0.025), bevel=0.01)
        if box_flowers:
            m.box("wood", (x, y - h / 2 - 0.04, z + 0.05), (w + 0.06, 0.06, 0.08), bevel=0.012)
            rnd = random.Random(int(x * 100 + y * 10))
            for i in range(4):
                m.ball(rnd.choice(["flower", "flower_red", "leaf"]), (x - w / 2 + 0.02 + i * w / 3.2, y - h / 2, z + 0.05),
                       0.035)
    else:
        m.box("beam", (x, y, z), (0.04, h + 0.06, w + 0.06), bevel=0.012)
        m.box(glass, (x + 0.012, y, z), (0.03, h, w), bevel=0.005)
        m.box("beam", (x + 0.03, y, z), (0.012, 0.02, w), bevel=0.003)
        m.box("beam", (x + 0.03, y, z), (0.012, h, 0.02), bevel=0.003)
        if shutters:
            for side in (-1, 1):
                m.box(shutters, (x + 0.02, y, z + side * (w / 2 + 0.07)), (0.025, h + 0.02, 0.085), bevel=0.01)


def arch_window(m, x, y, z, facing="z", w=0.18, h=0.36, frame="stone_dark", glass="glass"):
    """A tall window with a round top, for stone buildings."""
    if facing == "z":
        m.box(frame, (x, y, z), (w + 0.07, h, 0.05), bevel=0.012)
        m.cyl(frame, (x, y + h / 2, z - 0.025), w / 2 + 0.035, 0.05, n=10, rot=(90, 0, 0), bevel=0.008)
        m.box(glass, (x, y, z + 0.012), (w, h - 0.02, 0.04), bevel=0.004)
        m.cyl(glass, (x, y + h / 2 - 0.01, z - 0.008), w / 2, 0.04, n=10, rot=(90, 0, 0), bevel=0.0)
        m.box("beam", (x, y + 0.02, z + 0.035), (0.018, h, 0.01), bevel=0.0)
    else:
        m.box(frame, (x, y, z), (0.05, h, w + 0.07), bevel=0.012)
        m.cyl(frame, (x - 0.025, y + h / 2, z), w / 2 + 0.035, 0.05, n=10, rot=(0, 0, 90), bevel=0.008)
        m.box(glass, (x + 0.012, y, z), (0.04, h - 0.02, w), bevel=0.004)
        m.cyl(glass, (x - 0.008, y + h / 2 - 0.01, z), w / 2, 0.04, n=10, rot=(0, 0, 90), bevel=0.0)
        m.box("beam", (x + 0.035, y + 0.02, z), (0.01, h, 0.018), bevel=0.0)


def chimney(m, x, y, z, h, seed=3, glow=False):
    rnd = random.Random(seed)
    yy = y
    while yy < y + h:
        m.box(rnd.choice(["stone", "stone_dark"]), (x, yy + 0.06, z), (0.24, 0.12, 0.24), bevel=0.025, seg=1)
        yy += 0.12
    m.box("stone_dark", (x, yy + 0.03, z), (0.29, 0.06, 0.29), bevel=0.02)
    if glow:
        m.box("ember", (x, yy + 0.05, z), (0.14, 0.04, 0.14), bevel=0.01)


def _slope(depth, height, overhang):
    """Ridge height, eave depth and eave height of a prism roof as kit.prism builds it."""
    d = depth / 2 + overhang
    return height, d, height - height * (d / (depth / 2))


def thatch_roof(m, at, width, depth, height, mat="thatch", edge="thatch_dark", overhang=0.16, bands=2):
    """A thick, soft thatch roof: a slab, rolled layers across each slope, a rolled ridge and eaves."""
    x, y, z = at
    m.prism(mat, (x, y, z), width + overhang * 2, depth, height, overhang=overhang, thick=0.14, bevel=0.06)
    length = width + overhang * 2
    h, d, eave = _slope(depth, height, overhang)
    n = math.hypot(d, h - eave)
    ny, nz = d / n, (h - eave) / n  # outward normal of the +z slope
    for i in range(1, bands + 1):
        t = i / (bands + 1)
        for side in (-1, 1):
            m.cyl(mat if i % 2 else edge, (x - length / 2, y + h - t * (h - eave) + ny * 0.02,
                                           z + side * (t * d + nz * 0.02)), 0.05, length, n=8, rot=(0, 0, 90), bevel=0.02)
    for side in (-1, 1):
        m.cyl(edge, (x - length / 2, y + eave + 0.04, z + side * (d - 0.04)), 0.07, length, n=8, rot=(0, 0, 90),
              bevel=0.02)
    m.cyl(edge, (x - length / 2, y + h - 0.02, z), 0.09, length, n=10, rot=(0, 0, 90), bevel=0.03)


def tile_roof(m, at, width, depth, height, kind="tile", overhang=0.14, rows=4):
    """A tiled or slate roof: a slab, ridges across each slope for the tile courses, a ridge cap."""
    mat, edge = (kind, kind + "_dark")
    x, y, z = at
    length = width + overhang * 2
    m.prism(mat, (x, y, z), length, depth, height, overhang=overhang, thick=0.09, bevel=0.03)
    h, d, eave = _slope(depth, height, overhang)
    n = math.hypot(d, h - eave)
    ny, nz = d / n, (h - eave) / n
    for i in range(1, rows + 1):
        t = i / (rows + 1)
        for side in (-1, 1):
            m.cyl(edge, (x - length / 2, y + h - t * (h - eave) + ny * 0.03, z + side * (t * d + nz * 0.03)), 0.028,
                  length, n=6, rot=(0, 0, 90), bevel=0.0)
    m.cyl(edge, (x - length / 2, y + h + 0.005, z), 0.06, length, n=8, rot=(0, 0, 90), bevel=0.02)


def roof(m, kind, at, width, depth, height, overhang=0.14, bands=2):
    if kind == "thatch":
        thatch_roof(m, at, width, depth, height, overhang=overhang + 0.02, bands=bands)
    else:
        tile_roof(m, at, width, depth, height, kind=kind, overhang=overhang)


def flag(m, x, z, base, height, cloth="moss", trim="gold"):
    """A pole with a pennant flying towards +x."""
    m.cyl("darkwood", (x, base, z), 0.025, height, n=6, bevel=0.0)
    m.ball(trim, (x, base + height + 0.02, z), 0.04)
    m.box(cloth, (x + 0.15, base + height - 0.1, z), (0.26, 0.16, 0.015), bevel=0.006)
    m.pyramid(cloth, (x + 0.28, base + height - 0.1, z), 0.16, 0.015, 0.1, rot=(0, 0, 90))
    m.box(trim, (x + 0.03, base + height - 0.1, z), (0.03, 0.17, 0.02), bevel=0.004)


def banner(m, x, y, z, facing="z", cloth="moss", trim="gold", h=0.42, w=0.2):
    """A banner hanging from a crossbar, with a diamond emblem and a pointed foot. y is the bar."""
    if facing == "z":
        m.cyl("darkwood", (x - w / 2 - 0.04, y, z), 0.018, w + 0.08, n=6, rot=(0, 0, 90), bevel=0.0)
        m.box(cloth, (x, y - h / 2, z), (w, h, 0.02), bevel=0.006)
        m.pyramid(cloth, (x, y - h, z), w, 0.02, 0.1, rot=(180, 0, 0))
        m.box(trim, (x, y - h * 0.45, z + 0.014), (w * 0.4, w * 0.4, 0.012), rot=(0, 0, 45), bevel=0.004)
    else:
        m.cyl("darkwood", (x, y, z - w / 2 - 0.04), 0.018, w + 0.08, n=6, rot=(90, 0, 0), bevel=0.0)
        m.box(cloth, (x, y - h / 2, z), (0.02, h, w), bevel=0.006)
        m.pyramid(cloth, (x, y - h, z), 0.02, w, 0.1, rot=(180, 0, 0))
        m.box(trim, (x + 0.014, y - h * 0.45, z), (0.012, w * 0.4, w * 0.4), rot=(45, 0, 0), bevel=0.004)


def merlons(m, cx, cz, y, w, d, size=0.14, mat="stone", gap=1.9):
    """Battlements along the edges of a w x d top."""
    for side in range(4):
        length = w if side % 2 == 0 else d
        k = max(2, int(length / (size * gap)))
        for i in range(k):
            t = -length / 2 + size / 2 + i * (length - size) / (k - 1)
            p = [(cx + t, cz + d / 2 - size / 2), (cx + w / 2 - size / 2, cz + t),
                 (cx + t, cz - d / 2 + size / 2), (cx - w / 2 + size / 2, cz + t)][side]
            m.box(mat, (p[0], y + size / 2, p[1]), (size, size, size), bevel=0.025)


def round_tower(m, x, z, r, h, base=0.0, wall="stone", band="stone_dark", cap="slate", cap_h=None, seed=5,
                windows=True, crown=False, glass="window"):
    """A round stone tower with a conical cap, or with battlements when crown is set."""
    rnd = random.Random(seed)
    m.cyl(wall, (x, base, z), r, h, n=14, bevel=0.03)
    yy = base + 0.18
    while yy < base + h - 0.1:
        m.cyl(band, (x, yy, z), r + 0.012, 0.035, n=14, bevel=0.0)
        yy += rnd.uniform(0.32, 0.42)
    if windows:
        m.box(glass, (x + r * 0.7, base + h * 0.62, z + r * 0.7), (0.08, 0.17, 0.08), rot=(0, 45, 0), bevel=0.01)
    if crown:
        m.cyl(wall, (x, base + h, z), r + 0.06, 0.08, n=14, bevel=0.02)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box(wall, (x + math.cos(a) * r, base + h + 0.14, z + math.sin(a) * r), (0.12, 0.12, 0.12),
                  rot=(0, -math.degrees(a), 0), bevel=0.02)
    else:
        ch = cap_h or r * 2.4
        m.cyl(cap + "_dark", (x, base + h, z), r + 0.09, 0.05, n=14, bevel=0.015)
        m.cone(cap, (x, base + h + 0.04, z), r + 0.1, ch, n=14)
        m.ball("gold", (x, base + h + 0.04 + ch, z), 0.04)


def barrel(m, x, z, y=0.0, wood="wood"):
    m.cyl(wood, (x, y, z), 0.1, 0.22, n=10, bevel=0.03)
    for yy in (0.04, 0.17):
        m.cyl("iron", (x, y + yy, z), 0.104, 0.022, n=10, bevel=0.0)


def crate(m, x, z, y=0.0, s=0.2, rot=0):
    m.box("wood", (x, y + s / 2, z), (s, s, s), rot=(0, rot, 0), bevel=0.02)
    m.box("darkwood", (x, y + s / 2, z), (s * 1.02, s * 0.2, s * 1.02), rot=(0, rot, 0), bevel=0.01)


def sack(m, x, z, y=0.0, cloth="cloth"):
    m.ball(cloth, (x, y + 0.09, z), 0.1, squash=(1, 1.1, 0.9))
    m.cyl("leather", (x, y + 0.18, z), 0.04, 0.05, n=6, bevel=0.0)


def log_pile(m, x, z, length=0.45, along="x", rows=(3, 2, 1), r=0.055):
    """Logs stacked in a pyramid, lying along x or z, with pale cut ends."""
    y = r
    for k in rows:
        for i in range(k):
            o = (i - (k - 1) / 2) * r * 2.05
            if along == "x":
                m.cyl("trunk", (x - length / 2, y, z + o), r, length, n=8, rot=(0, 0, 90), bevel=0.012)
                m.cyl("wood", (x + length / 2 - 0.004, y, z + o), r * 0.8, 0.012, n=8, rot=(0, 0, 90), bevel=0.0)
            else:
                m.cyl("trunk", (x + o, y, z - length / 2), r, length, n=8, rot=(90, 0, 0), bevel=0.012)
                m.cyl("wood", (x + o, y, z + length / 2 - 0.004), r * 0.8, 0.012, n=8, rot=(90, 0, 0), bevel=0.0)
        y += r * 1.75


def torch(m, x, y, z, flame="fire"):
    m.cyl("darkwood", (x, y, z), 0.02, 0.18, n=6, bevel=0.0)
    m.ball(flame, (x, y + 0.2, z), 0.04, squash=(1, 1.4, 1))


def fence(m, x0, z0, x1, z1, posts=5, mat="wood"):
    for i in range(posts):
        t = i / (posts - 1)
        m.box(mat, (x0 + (x1 - x0) * t, 0.11, z0 + (z1 - z0) * t), (0.05, 0.22, 0.05), bevel=0.012)
    length = math.hypot(x1 - x0, z1 - z0)
    yaw = math.degrees(math.atan2(x1 - x0, z1 - z0))
    for y in (0.08, 0.17):
        m.box(mat, ((x0 + x1) / 2, y, (z0 + z1) / 2), (0.025, 0.035, length), rot=(0, yaw, 0), bevel=0.008)


def timber_walls(m, w, d, y0, h, wall="plaster", beam="beam", posts=3):
    """Plaster panels between dark beams: corner posts, sill and top plate, mid posts on the seen faces."""
    m.box(wall, (0, y0 + h / 2, 0), (w, h, d), bevel=0.03)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(beam, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.08, h + 0.02, 0.08), bevel=0.02)
    for y in (y0 + 0.03, y0 + h - 0.03):
        m.box(beam, (0, y, d / 2 + 0.005), (w + 0.04, 0.06, 0.06), bevel=0.015)
        m.box(beam, (w / 2 + 0.005, y, 0), (0.06, 0.06, d + 0.04), bevel=0.015)
    for i in range(1, posts):
        m.box(beam, (-w / 2 + i * w / posts, y0 + h / 2, d / 2 + 0.005), (0.05, h, 0.05), bevel=0.012)
        m.box(beam, (w / 2 + 0.005, y0 + h / 2, -d / 2 + i * d / posts), (0.05, h, 0.05), bevel=0.012)


def plank_walls(m, w, d, y0, h, wood="wood", dark="darkwood"):
    """Walls of horizontal planks with corner posts."""
    m.box(wood, (0, y0 + h / 2, 0), (w, h, d), bevel=0.02)
    k = max(2, int(h / 0.1))
    for i in range(1, k):
        y = y0 + i * h / k
        m.box(dark, (0, y, d / 2 + 0.004), (w, 0.012, 0.01), bevel=0.0)
        m.box(dark, (w / 2 + 0.004, y, 0), (0.01, 0.012, d), bevel=0.0)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(dark, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.08, h + 0.02, 0.08), bevel=0.02)


def stone_walls(m, w, d, y0, h, seed=1, mats=("stone", "stone_dark"), course=0.13, size=0.28):
    """A solid stone block of w x d built of courses of stones, with a core so no gaps show."""
    # The ring's stones are 0.12 thick and centred on its edge, so it is drawn 0.12 smaller: the
    # outer face then lies on w x d, where doors and banners are placed.
    m.box(mats[1], (0, y0 + h / 2, 0), (w - 0.2, h, d - 0.2), bevel=0.0)
    with m.at(0, y0, 0):
        m.stone_ring((0, 0, 0), w - 0.12, d - 0.12, h, course=course, size=size, seed=seed, mats=mats)
