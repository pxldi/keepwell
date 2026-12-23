"""Pieces that buildings share: pads, walls, roofs, doors, windows, towers, banners and yard clutter.

Every function takes the Model first and works in its coordinates; doors and windows sit on the
+z or +x face, the two the camera sees. docs/ART.md sets the rules: no part thinner than 0.06,
flat walls with a few large stones, thick roofs.
"""
import math
from types import SimpleNamespace
import random

PAD = 0.02  # height of the worn ground patch every building stands on

# The patch colour for what the old pads were made of: trodden grass, dug earth, raider mud.
PATCH = {"cobble": "patch", "marble": "patch", "dirt": "patch_dirt", "bog_dark": "patch_rot", "rot_dark": "patch_rot"}


def pad(m, tiles, mat="cobble", edge=None):
    """Trodden ground a little darker than the grass, filling the footprint less a hair, so the tiles a
    building covers show without a raised slab joining it to its neighbours. It is named .patch:
    the build leaves it lit, so it takes shadows like the ground."""
    s = tiles - 0.1
    ob = m.box(PATCH.get(mat, mat), (0, PAD / 2, 0), (s, PAD, s))
    ob.name = f"{m.name}.patch"


def door(m, x, y, z, w=0.28, h=0.42, facing="z", wood="door", frame="beam", step=True):
    """An arched plank door in a frame, with a ring handle."""
    along = facing == "z"

    def box(mat, c, size):
        m.box(mat, c if along else (c[2], c[1], c[0]), size if along else (size[2], size[1], size[0]))

    def arch(mat, c, r, t):
        m.cyl(mat, c if along else (c[2], c[1], c[0]), r, t, n=12, rot=(90, 0, 0) if along else (0, 0, 90))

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

    def box(mat, c, size):
        m.box(mat, c if along else (c[2], c[1], c[0]), size if along else (size[2], size[1], size[0]))

    u, v = (x, z) if along else (z, x)
    box("beam", (u, y, v), (w + 0.1, h + 0.1, 0.05))
    box(glass, (u, y, v + 0.015), (w, h, 0.05))
    if shutters:
        for side in (-1, 1):
            box(shutters, (u + side * (w / 2 + 0.1), y, v + 0.02), (0.1, h + 0.06, 0.04))
    if box_flowers:
        box("wood", (u, y - h / 2 - 0.06, v + 0.06), (w + 0.1, 0.07, 0.1))
        rnd = random.Random(int(x * 100 + y * 10 + z))
        for i in range(3):
            o = -w / 3 + i * w / 3
            c = (u + o, y - h / 2 - 0.01, v + 0.07)
            m.ball(rnd.choice(["flower", "flower_red", "leaf"]), c if along else (c[2], c[1], c[0]), 0.05)


def arch_window(m, x, y, z, facing="z", w=0.2, h=0.36, frame="stone_dark", glass="glass"):
    """A tall window with a round top, for stone buildings."""
    if facing == "z":
        m.box(frame, (x, y, z), (w + 0.1, h, 0.05))
        m.cyl(frame, (x, y + h / 2, z - 0.025), w / 2 + 0.05, 0.05, n=12, rot=(90, 0, 0))
        m.box(glass, (x, y, z + 0.015), (w, h - 0.02, 0.05))
        m.cyl(glass, (x, y + h / 2 - 0.01, z - 0.005), w / 2, 0.05, n=12, rot=(90, 0, 0))
    else:
        m.box(frame, (x, y, z), (0.05, h, w + 0.1))
        m.cyl(frame, (x - 0.025, y + h / 2, z), w / 2 + 0.05, 0.05, n=12, rot=(0, 0, 90))
        m.box(glass, (x + 0.015, y, z), (0.05, h - 0.02, w))
        m.cyl(glass, (x - 0.005, y + h / 2 - 0.01, z), w / 2, 0.05, n=12, rot=(0, 0, 90))


def chimney(m, x, y, z, h, seed=3, glow=False, mat="stone", cap="stone_dark"):
    """A square stone chimney with a wider cap; glow puts embers in its mouth."""
    m.box(mat, (x, y + h / 2, z), (0.24, h, 0.24))
    m.box(cap, (x, y + h + 0.04, z), (0.32, 0.08, 0.32))
    if glow:
        m.box("ember", (x, y + h + 0.075, z), (0.16, 0.02, 0.16))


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
                  n=8, rot=(0, 0, 90))


def thatch_roof(m, at, width, depth, height, mat="thatch", edge="thatch_dark", overhang=0.15, bands=1):
    """A thick, soft thatch roof: a fat slab, a rolled band across each slope, rolled eaves and ridge."""
    x, y, z = at
    length = width + overhang * 2
    m.prism(mat, (x, y, z), length, depth, height, overhang=overhang, thick=0.16)
    _rolls(m, edge, at, length, depth, height, overhang, bands, 0.05, 0.03)
    h, d, eave = _slope(depth, height, overhang)
    for side in (-1, 1):
        m.cyl(edge, (x - length / 2, y + eave + 0.05, z + side * (d - 0.05)), 0.08, length, n=10, rot=(0, 0, 90))
    m.cyl(edge, (x - length / 2, y + h - 0.03, z), 0.1, length, n=10, rot=(0, 0, 90))


def tile_roof(m, at, width, depth, height, kind="tile", overhang=0.14, rows=2):
    """A tiled or slate roof: a slab, raised courses across each slope and a ridge cap."""
    x, y, z = at
    length = width + overhang * 2
    m.prism(kind, (x, y, z), length, depth, height, overhang=overhang, thick=0.11)
    _rolls(m, kind + "_dark", at, length, depth, height, overhang, rows, 0.035, 0.05)
    m.cyl(kind + "_dark", (x - length / 2, y + height, z), 0.075, length, n=10, rot=(0, 0, 90))


def roof(m, kind, at, width, depth, height, overhang=0.14, bands=1):
    if kind == "thatch":
        thatch_roof(m, at, width, depth, height, overhang=overhang + 0.01, bands=bands)
    else:
        tile_roof(m, at, width, depth, height, kind=kind, overhang=overhang)


def flag(m, x, z, base, height, cloth="moss", trim="gold"):
    """A pole with a pennant flying towards +x."""
    m.cyl("darkwood", (x, base, z), 0.03, height, n=8)
    m.ball(trim, (x, base + height + 0.03, z), 0.05)
    top = base + height - 0.12
    m.box(cloth, (x + 0.15, top, z), (0.26, 0.18, 0.03))
    m.pyramid(cloth, (x + 0.28, top, z), 0.18, 0.03, 0.1, rot=(0, 0, 90))


def banner(m, x, y, z, facing="z", cloth="moss", trim="gold", h=0.42, w=0.22):
    """A banner hanging from a crossbar, with a diamond emblem and a pointed foot. y is the bar."""
    if facing == "z":
        m.cyl("darkwood", (x - w / 2 - 0.05, y, z), 0.03, w + 0.1, n=8, rot=(0, 0, 90))
        m.box(cloth, (x, y - h / 2, z), (w, h, 0.03))
        m.pyramid(cloth, (x, y - h, z), w, 0.03, 0.1, rot=(180, 0, 0))
        m.box(trim, (x, y - h * 0.45, z + 0.02), (w * 0.42, w * 0.42, 0.03), rot=(0, 0, 45))
    else:
        m.cyl("darkwood", (x, y, z - w / 2 - 0.05), 0.03, w + 0.1, n=8, rot=(90, 0, 0))
        m.box(cloth, (x, y - h / 2, z), (0.03, h, w))
        m.pyramid(cloth, (x, y - h, z), 0.03, w, 0.1, rot=(180, 0, 0))
        m.box(trim, (x + 0.02, y - h * 0.45, z), (0.03, w * 0.42, w * 0.42), rot=(45, 0, 0))


def merlons(m, cx, cz, y, w, d, size=0.16, mat="stone", gap=1.9):
    """Battlements along the edges of a w x d top."""
    for side in range(4):
        length = w if side % 2 == 0 else d
        k = max(2, int(length / (size * gap)))
        for i in range(k):
            t = -length / 2 + size / 2 + i * (length - size) / (k - 1)
            p = [(cx + t, cz + d / 2 - size / 2), (cx + w / 2 - size / 2, cz + t),
                 (cx + t, cz - d / 2 + size / 2), (cx - w / 2 + size / 2, cz + t)][side]
            m.box(mat, (p[0], y + size / 2, p[1]), (size, size, size))


def round_tower(m, x, z, r, h, base=0.0, wall="stone", band="stone_dark", cap="slate", cap_h=None, seed=5,
                windows=True, crown=False, glass="glass"):
    """A round tower with a footing, a band under the top and a conical cap, or battlements when crown is set."""
    m.cyl(band, (x, base, z), r + 0.04, 0.12, n=16)
    m.cyl(wall, (x, base, z), r, h, n=16)
    m.cyl(band, (x, base + h - 0.1, z), r + 0.03, 0.08, n=16)
    if windows:
        m.box(glass, (x + r * 0.68, base + h * 0.55, z + r * 0.68), (0.12, 0.2, 0.12), rot=(0, 45, 0))
    if crown:
        m.cyl(wall, (x, base + h, z), r + 0.06, 0.08, n=16)
        for i in range(6):
            a = i / 6 * 2 * math.pi
            m.box(wall, (x + math.cos(a) * r, base + h + 0.15, z + math.sin(a) * r), (0.14, 0.14, 0.14),
                  rot=(0, -math.degrees(a), 0))
    else:
        ch = cap_h or r * 2.0
        m.cyl(cap + "_dark", (x, base + h, z), r + 0.1, 0.06, n=16)
        m.cone(cap, (x, base + h + 0.05, z), r + 0.11, ch, n=16)
        m.ball("gold", (x, base + h + 0.05 + ch, z), 0.05)


def barrel(m, x, z, y=0.0, wood="wood"):
    m.cyl(wood, (x, y, z), 0.11, 0.24, n=12)
    for yy in (0.03, 0.17):
        m.cyl("iron", (x, y + yy, z), 0.116, 0.04, n=12)


def crate(m, x, z, y=0.0, s=0.22, rot=0):
    m.box("wood", (x, y + s / 2, z), (s, s, s), rot=(0, rot, 0))
    m.box("darkwood", (x, y + s / 2, z), (s * 1.03, s * 0.28, s * 1.03), rot=(0, rot, 0))


def sack(m, x, z, y=0.0, cloth="cloth"):
    m.ball(cloth, (x, y + 0.1, z), 0.11, squash=(1, 1.05, 0.9))
    m.cyl("leather", (x, y + 0.19, z), 0.045, 0.06, n=8)


def log_pile(m, x, z, length=0.45, along="x", rows=(3, 2, 1), r=0.065):
    """Logs stacked in a pyramid, lying along x or z, with pale cut ends."""
    y = r
    for k in rows:
        for i in range(k):
            o = (i - (k - 1) / 2) * r * 2.05
            if along == "x":
                m.cyl("trunk", (x - length / 2, y, z + o), r, length, n=8, rot=(0, 0, 90))
                m.cyl("cutwood", (x + length / 2 - 0.004, y, z + o), r * 0.75, 0.02, n=8, rot=(0, 0, 90))
            else:
                m.cyl("trunk", (x + o, y, z - length / 2), r, length, n=8, rot=(90, 0, 0))
                m.cyl("cutwood", (x + o, y, z + length / 2 - 0.004), r * 0.75, 0.02, n=8, rot=(90, 0, 0))
        y += r * 1.75


def torch(m, x, y, z, flame="fire"):
    m.cyl("darkwood", (x, y, z), 0.03, 0.2, n=8)
    m.ball(flame, (x, y + 0.22, z), 0.05, squash=(1, 1.4, 1))


def fence(m, x0, z0, x1, z1, posts=5, mat="wood", y=0.0):
    for i in range(posts):
        t = i / (posts - 1)
        m.box(mat, (x0 + (x1 - x0) * t, y + 0.13, z0 + (z1 - z0) * t), (0.07, 0.26, 0.07))
    length = math.hypot(x1 - x0, z1 - z0)
    yaw = math.degrees(math.atan2(x1 - x0, z1 - z0))
    m.box(mat, ((x0 + x1) / 2, y + 0.16, (z0 + z1) / 2), (0.05, 0.07, length), rot=(0, yaw, 0))


def timber_walls(m, w, d, y0, h, wall="plaster", beam="beam", posts=2):
    """Plaster between dark beams: corner posts, a top plate and mid posts on the two seen faces."""
    m.box(wall, (0, y0 + h / 2, 0), (w, h, d))
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(beam, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.09, h + 0.02, 0.09))
    m.box(beam, (0, y0 + h - 0.04, d / 2 + 0.005), (w + 0.04, 0.08, 0.07))
    m.box(beam, (w / 2 + 0.005, y0 + h - 0.04, 0), (0.07, 0.08, d + 0.04))
    for i in range(1, posts):
        m.box(beam, (-w / 2 + i * w / posts, y0 + h / 2, d / 2 + 0.005), (0.07, h, 0.06))
        m.box(beam, (w / 2 + 0.005, y0 + h / 2, -d / 2 + i * d / posts), (0.06, h, 0.07))


def plank_walls(m, w, d, y0, h, wood="wood", dark="darkwood"):
    """Plank walls: one mass with two raised dark bands and corner posts."""
    m.box(wood, (0, y0 + h / 2, 0), (w, h, d))
    for t in (0.35, 0.7):
        y = y0 + h * t
        m.box(dark, (0, y, 0), (w + 0.03, 0.06, d + 0.03))
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box(dark, (sx * w / 2, y0 + h / 2, sz * d / 2), (0.09, h + 0.02, 0.09))


def stone_walls(m, w, d, y0, h, seed=1, mats=("stone", "stone_dark"), course=0.15, size=0.26):
    """A flat stone mass with a footing course and large quoins up the corners."""
    m.box(mats[0], (0, y0 + h / 2, 0), (w, h, d))
    m.box(mats[1], (0, y0 + 0.05, 0), (w + 0.05, 0.1, d + 0.05))
    k = max(1, int((h - 0.12) / course))
    for i in range(k):
        y = y0 + 0.12 + (i + 0.5) * (h - 0.12) / k
        long = i % 2 == 0
        for sx in (-1, 1):
            for sz in (-1, 1):
                a, b = (size, size * 0.6) if long else (size * 0.6, size)
                m.box(mats[1], (sx * (w / 2 - a / 2 + 0.02), y, sz * (d / 2 - b / 2 + 0.02)),
                      (a, course * 0.82, b))


# --- The new direction (docs/ART.md): roof first, tapered walls, few large details. ---------------

TAPER = 0.94  # a wall's top is this much of its foot, so every building stands broad at the ground


def _slope_at(t, layers=1):
    """A roof's height over its eave as a share of its rise, at t from the ridge (0) to the eave (1):
    a round back, a straight slope and a slight flare at the foot. layers over 1 lays that many
    fat courses on it, each a roll with a crease under it."""
    e = 0.2
    y = 1 - (math.sqrt(t * t + e * e) - e) / (math.sqrt(1 + e * e) - e)
    y = max(0.0, y) ** 1.12
    if layers > 1:
        y += 0.11 * (abs(math.sin(math.pi * layers * min(t, 1.0))) ** 0.6 - 0.65) * min(1.0, t * 6)
    return max(0.0, y)


def roof_side(d, thick, rise):
    """A roof's outline seen from its end, for z >= 0: (z, y) from the eave's foot to the ridge."""
    return [(d / 2, 0.0), (d / 2, thick), (d * 0.36, thick + rise * _slope_at(0.72)), (0.0, thick + rise)]


# The roof colour of each role, light and dark (docs/ART.md, Palette), so a building's job reads from
# its roof. Every builder takes its pair from here; moving a role to another colour is one line.
ROOFS = {
    "home": ("madder", "madder_dark"),  # the house
    "harvest": ("straw", "straw_dark"),  # dew catcher, gold mine, watermill
    "store": ("bark", "bark_dark"),  # dew basin, gold vault, ember chest
    "army": ("slate", "slate_dark"),  # army camp, workshop, tower, air post, patrol post, mortar, outpost
    "craft": ("soot", "soot_dark"),  # forge, stoneworks, lantern loft
    "goal": ("verdigris", "verdigris_dark"),  # bell tower, training yard, scriptorium, ember shrine
}


def hat_roof(m, mat, dark, at, w, d, rise, hip=0.3, gable=0.45, layers=1, thick=0.09, yaw=0, ridge=0.055):
    """The village's roof: one plump pillow of clay, round at the ridge and at every edge, whose ends
    stand upright to gable of its height and lean back by hip over that, with a fat ridge roll. at
    is the middle of the eave's underside; w and d are the eave's size, overhang included, and rise
    the height from the eave's edge to the ridge. layers over 1 lays that many fat courses on it,
    one per level. The ridge runs along x before yaw."""
    import bmesh
    from kit import _place, g2b
    x, y, z = at
    lip = min(0.075, thick * 0.85)
    # Rows close together at the edges, where the pillow turns down, and at every crease.
    us = sorted({0.0, 1.0} | {k / 2 for k in (0.03, 0.08, 0.18, 0.34, 0.6, 1.0)} | {1 - k / 2 for k in (0.03, 0.08, 0.18, 0.34, 0.6)})
    n = 7 * max(2, layers)
    vs = [k / n for k in range(n)] + [1 - 0.045, 1 - 0.015, 1.0]
    vs = [-v for v in reversed(vs[1:])] + vs

    def fall(gap):
        """How far the pillow's edge has turned down, gap from the edge."""
        g = min(1.0, max(0.0, gap) / lip)
        return lip * (1 - math.sqrt(1 - (1 - g) ** 2))

    def top(u, v):
        out = (0.5 - abs(u - 0.5)) * w  # how far in from the nearer end
        side = _slope_at(abs(v), layers) * rise
        if gable < 1 and hip > 0:
            end = rise * (gable + (1 - gable) * out / hip)
            k = 0.07 * rise
            h = max(0.0, k - abs(side - end)) / k
            side = min(side, end) - h * h * k * 0.25
        return thick + side - fall(out) - fall((1 - abs(v)) * d / 2)

    bm = bmesh.new()
    grid = [[bm.verts.new(g2b((u - 0.5) * w, max(top(u, v), thick * 0.35), v * d / 2)) for v in vs] for u in us]
    for a, b in zip(grid, grid[1:]):
        for k in range(len(vs) - 1):
            bm.faces.new((a[k], a[k + 1], b[k + 1], b[k]))
    rim = [row[0] for row in grid] + grid[-1][1:] + [row[-1] for row in reversed(grid[:-1])] + grid[0][-2:0:-1]
    inset = 0.03
    foot = [bm.verts.new((v.co.x * (1 - 2 * inset / w), v.co.y * (1 - 2 * inset / d), 0.0)) for v in rim]
    for k in range(len(rim)):
        o = (k + 1) % len(rim)
        bm.faces.new((rim[k], rim[o], foot[o], foot[k]))
    bm.faces.new(foot)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _place(bm, m._o(at), (0, yaw, 0))
    m._add("roof", bm, mat, soft=False)
    reach = w / 2 - hip * 0.8
    a, c = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    crest = y + thick + rise - 0.005
    m.capsule(dark, (x - reach * a, crest, z + reach * c), (x + reach * a, crest, z - reach * c), ridge)


def gable_wall(m, mat, x, y, zw, d, thick, rise, gable, keep=0.74):
    """The wall under a hat roof's +x end, at height y of the eave's underside: it runs up into the
    roof's end as far as the hip and leaves the roof's thickness showing along the slopes, so the
    solid roof reads as a slab laid on a wall. zw is half the wall's depth."""
    side = [(zz * keep, yy * keep) for zz, yy in roof_side(d, thick, rise)]
    top = thick + gable * rise - 0.04
    (za, ya), (zb, yb) = side[2], side[3]
    cut = (za + (zb - za) * (top - ya) / (yb - ya), top)
    prof = [(min(zw, side[0][0]), 0.0), (min(zw, side[1][0]), side[1][1]), side[2], cut]
    prof = prof + [(-zz, yy) for zz, yy in reversed(prof)]
    m.hull(mat, [(x + sx, y + yy, zz) for zz, yy in prof for sx in (-0.03, 0.025)])


def daub_walls(m, w, d, y0, h, wall="daub", beam="oak_dark", posts=True):
    """One tapered wall mass with a dark timber post up each corner the camera sees."""
    m.block(wall, (0, y0 + h / 2, 0), (w, h, d), top=(TAPER, TAPER), round=0.11)
    if posts:
        for sx, sz in ((1, 1), (-1, 1), (1, -1)):
            foot = (sx * (w / 2 - 0.035), y0, sz * (d / 2 - 0.035))
            head = (foot[0] * TAPER, y0 + h, foot[2] * TAPER)
            m.capsule(beam, foot, head, 0.062)


def _on(facing, c, size):
    """A centre and a size given for the +z face, turned to the +x face when asked."""
    return (c, size) if facing == "z" else ((c[2], c[1], c[0]), (size[2], size[1], size[0]))


def plank_door(m, x, y, z, w=0.3, h=0.42, facing="z", leaf="plank", frame="oak_pale", step=True):
    """A broad round-topped door in a pale frame with a round knob, and a stone step unless the tile
    has no room for one."""
    def slab(mat, grow, out):
        ww, hh = w + grow, h + grow / 2
        r = ww / 2
        prof = [(-r, 0), (r, 0)] + [(r * math.cos(a), hh - r * 0.8 + r * 0.8 * math.sin(a)) for a in (math.pi * k / 8 for k in range(9))]
        pts = [((u, v, s) if facing == "z" else (s, v, u)) for u, v in prof for s in (-0.03, out)]
        m.hull(mat, pts, at=(x, y, z))

    slab(frame, 0.11, 0.035)
    slab(leaf, 0.0, 0.055)
    c, _ = _on(facing, (w * 0.28 if facing == "z" else -w * 0.28, h * 0.45, 0.065), (0, 0, 0))
    m.ball("hearthgold", (x + c[0], y + c[1], z + c[2]), 0.028)
    if step:
        c, size = _on(facing, (0, 0.03, 0.12), (w + 0.16, 0.06, 0.2))
        m.block("fieldstone_dark", (x + c[0], y + c[1], z + c[2]), size)


def lit_window(m, x, y, z, w=0.22, h=0.24, facing="z", frame="oak_pale", shutters=None):
    """One glowing pane in a plump pale frame with a crossbar; shutters take the roof's colour."""
    c, size = _on(facing, (0, 0, 0), (w + 0.11, h + 0.11, 0.075))
    m.block(frame, (x, y, z), size)
    c, size = _on(facing, (0, 0, 0.018), (w, h, 0.07))
    m.block("lamplight", (x + c[0], y, z + c[2]), size)
    c, size = _on(facing, (0, 0, 0.036), (0.028, h, 0.045))
    m.block(frame, (x + c[0], y, z + c[2]), size)
    if shutters:
        for side in (-1, 1):
            c, size = _on(facing, (side * (w / 2 + 0.115), 0, 0.012), (0.1, h + 0.08, 0.06))
            m.block(shutters, (x + c[0], y, z + c[2]), size)


def stack(m, x, y, z, w, h, mat="fieldstone", cap="fieldstone_dark", pot=None):
    """A tapered chimney stack with a wider cap; pot stands a clay pot on it."""
    m.block(mat, (x, y + h / 2, z), (w, h, w), top=(0.8, 0.8))
    m.block(cap, (x, y + h + 0.035, z), (w * 0.95, 0.07, w * 0.95))
    if pot:
        m.lathe(pot, (x, y + h + 0.07, z), [(0.06, 0), (0.045, 0.1), (0, 0.1)], n=6)


def woodpile(m, x, z, y=0.0, length=0.36, r=0.07, along="x", rows=(2, 1)):
    """Split logs stacked with their pale ends to the camera."""
    yy = y + r
    for k in rows:
        for i in range(k):
            o = (i - (k - 1) / 2) * r * 2.05
            if along == "x":
                m.log((x - length / 2, yy, z + o), (x + length / 2, yy, z + o), r)
            else:
                m.log((x + o, yy, z - length / 2), (x + o, yy, z + length / 2), r)
        yy += r * 1.75


def pennant(m, x, y, z, facing="z", cloth="moss", trim="hearthgold", h=0.34, w=0.2):
    """A banner hung flat from a short bar at y, on a face that looks to +z or +x: cloth with a
    pointed foot and a gold diamond. Banners count the levels of the stone band (docs/ART.md, Levels)."""
    def on(u, v, out):
        return (x + u, y + v, z + out) if facing == "z" else (x + out, y + v, z + u)

    m.strut("oak_dark", on(-w / 2 - 0.04, 0, 0.03), on(w / 2 + 0.04, 0, 0.03), 0.05)
    m.hull(cloth, [on(u, v, o) for u, v in ((-w / 2, 0), (w / 2, 0), (w / 2, -h), (0, -h - 0.1), (-w / 2, -h)) for o in (0.0, 0.04)])
    m.hull(trim, [on(u, v, o) for u, v in ((0, -h * 0.3), (w * 0.24, -h * 0.52), (0, -h * 0.74), (-w * 0.24, -h * 0.52)) for o in (0.04, 0.055)])


def finial(m, x, y, z, mat="hearthgold"):
    """A gold knob on a short stem: the mark of a building's third level, on a ridge end or a cap."""
    m.lathe(mat, (x, y, z), [(0.03, 0), (0.03, 0.07), (0.065, 0.11), (0.05, 0.18), (0, 0.21)], n=6)


def banner_pole(m, x, z, h, facing="z", y=PAD):
    """A pennant on its own pole, for a building with no wall the camera sees to hang one on."""
    m.strut("oak_dark", (x, y, z), (x, y + h, z), 0.07)
    pennant(m, x, y + h - 0.05, z, facing=facing, h=0.26, w=0.18)


def lodge(m, w, d, eave, rise, roof, dark, foot=0.0, jut=0.0, layers=1, wall="daub", stone="fieldstone", gable=0.4, hip=0.3,
          posts=True, attic=True, shutters=None):
    """The village's house shape for any building that is one: a tapered wall under a hat roof whose
    ridge runs along x, with the gable end on +x. foot is how high stone climbs the wall, and jut
    how far the wall over the stone stands out. Returns the sizes the builder hangs its own parts on."""
    over, thick = 0.13, 0.09
    if foot:
        m.block(stone, (0, PAD + foot / 2, 0), (w + 0.07, foot, d + 0.07), top=(0.97, 0.97))
    daub_walls(m, w + jut, d + jut, PAD + foot, eave - PAD - foot, wall=wall, posts=posts)
    rw, rd, y0 = (w + jut) * TAPER + 0.04, (d + jut) * TAPER + over * 2, eave - 0.05
    hat_roof(m, roof, dark, (0, y0, 0), rw, rd, rise, hip=hip, gable=gable, layers=layers, thick=thick)
    gable_wall(m, wall, rw / 2, y0, (d + jut) * TAPER / 2 - 0.02, rd, thick, rise, gable)
    if attic:
        lit_window(m, rw / 2 + 0.03, y0 + 0.2, 0, w=0.17, h=0.19, facing="x", shutters=shutters)
    return SimpleNamespace(rw=rw, rd=rd, y0=y0, top=y0 + thick + rise + (0.03 if layers > 1 else 0.0), gable_x=rw / 2,
                           door_x=(w + 0.07) / 2 - 0.012 if foot >= 0.4 else w / 2 - 0.005,
                           side=(d + jut) * 0.97 / 2 + 0.01, foot_side=(d + 0.07) * 0.985 / 2 + 0.01, ridge=rw / 2 - hip + 0.05)


def cone_roof(m, mat, dark, at, r, rise, n=8, turn=None, layers=1, thick=0.08, knob=True):
    """The same pillow turned about its middle, for a round or a square building, with one more fat
    course per layer. r reaches to the corners, so a square roof (n=4) is 0.7 r from its middle to
    its eave, with its corners rounded off."""
    x, y, z = at
    square = n == 4
    lip = min(0.07, thick * 0.85)
    ts = [k / (6 * max(2, layers)) for k in range(6 * max(2, layers))] + [0.955, 0.985, 1.0]
    half = r * math.sqrt(0.5)

    def reach(a):
        if not square:
            return r
        c, s = abs(math.cos(a)), abs(math.sin(a))
        return half * 1.04 / (c ** 7 + s ** 7) ** (1 / 7)

    import bmesh
    from kit import _place, g2b
    bm = bmesh.new()
    steps = 28
    spin = 0.0 if square and turn is None else math.radians((turn or 0.0) - (45 if square else 0))
    rings = []
    for t in reversed(ts[1:]):
        g = min(1.0, (1 - t) * (half if square else r) / lip)
        h = thick + rise * _slope_at(t, layers) - lip * (1 - math.sqrt(1 - (1 - g) ** 2))
        rings.append([bm.verts.new(g2b(math.cos(a + spin) * reach(a) * t, max(h, thick * 0.35), math.sin(a + spin) * reach(a) * t))
                      for a in (2 * math.pi * i / steps for i in range(steps))])
    foot = [bm.verts.new((v.co.x * 0.95, v.co.y * 0.95, 0.0)) for v in rings[0]]
    tip = bm.verts.new(g2b(0, thick + rise, 0))
    for lo, hi in zip([foot] + rings, rings):
        for i in range(steps):
            k = (i + 1) % steps
            bm.faces.new((lo[i], lo[k], hi[k], hi[i]))
    for i in range(steps):
        bm.faces.new((rings[-1][i], rings[-1][(i + 1) % steps], tip))
    bm.faces.new(foot)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _place(bm, m._o(at), (0, 0, 0))
    m._add("roof", bm, mat, soft=False)
    if knob:
        m.ball(dark, (x, y + thick + rise + 0.015, z), 0.075, squash=(1, 0.85, 1))


def cask(m, x, y, z, s=1.0, fill=None):
    """A stave tub with one dark hoop; fill lays that colour in its top."""
    m.lathe("oak", (x, y, z), [(0.1 * s, 0), (0.12 * s, 0.12 * s), (0.1 * s, 0.24 * s), (0 if not fill else 0.08 * s, 0.24 * s)], n=8)
    m.lathe("oak_dark", (x, y + 0.09 * s, z), [(0.125 * s, 0), (0.125 * s, 0.06 * s)], n=8)
    if fill:
        m.lathe(fill, (x, y + 0.21 * s, z), [(0.085 * s, 0), (0, 0)], n=8)


def sack(m, x, y, z, s=1.0, mat="cloth", seed=1):
    """A full sack: a soft lump with a tied neck."""
    m.rock(mat, (x, y + 0.11 * s, z), 0.13 * s, squash=(1.0, 0.95, 0.9), seed=seed, rough=0.08)
    m.block(mat, (x, y + 0.24 * s, z), (0.07 * s, 0.06 * s, 0.07 * s), top=(1.4, 1.4))


def lamp(m, x, y, z, s=1.0):
    """A lantern hanging at (x, y, z): a dark cap over a block of lamplight, which gets no outline."""
    m.block("oak_dark", (x, y - 0.025 * s, z), (0.12 * s, 0.05 * s, 0.12 * s), top=(0.5, 0.5))
    m.block("lamplight", (x, y - 0.11 * s, z), (0.1 * s, 0.12 * s, 0.1 * s))


def ingots(m, x, y, z, rows=(2, 1), along="x", mat="gold_ore"):
    """Cast bars stacked in rows, the widest at the bottom."""
    for row, k in enumerate(rows):
        for i in range(k):
            o = (i - (k - 1) / 2) * 0.2
            size = (0.18, 0.075, 0.11) if along == "x" else (0.11, 0.075, 0.18)
            m.block(mat, (x + (o if along == "x" else 0), y + 0.04 + 0.075 * row, z + (0 if along == "x" else o)), size,
                    top=(0.82, 0.72) if along == "x" else (0.72, 0.82))
