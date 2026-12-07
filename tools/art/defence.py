"""The village's defences in the new direction (docs/ART.md): the tower, the air post, the ember
mortar and the outpost. They wear slate blue, on the cap or on the trim of one with no roof.
"""
import math

from kit import Model
from parts import INK_NONE, INK_TRIM, PAD, banner_pole, cone_roof, finial, lamp, lit_window, lodge, pad, pennant, plank_door

FLAT = math.cos(math.radians(22.5))  # an eight-sided shaft's flat face is this much of its corner radius from the middle


def tower(level):
    """A watch tower on one tile under a slate-blue cap, with a lit lookout under it. Level 1 is a
    plank shaft, level 2 stands on stone to half its height, and level 3 is stone with a gold band
    and a gold finial. Level 4 keeps that shape, takes the stone band's colours in build.py and
    hangs a banner."""
    tier = min(level, 3)
    m = Model(f"tower_{level}")
    pad(m, 1)
    floor = (0.6, 0.8, 0.98)[tier - 1]
    stone = (0.0, floor * 0.5, floor)[tier - 1]
    if stone:
        m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, 0), [(0.3, 0), (0.3 - 0.06 * stone / floor, stone), (0, stone)], n=8, turn=22.5)
    if tier < 3:
        r0 = 0.3 - 0.06 * stone / floor - (0.02 if stone else 0.0)
        m.lathe("oak", (0, PAD + stone, 0), [(r0, 0), (0.23, floor - stone), (0, floor - stone)], n=8, turn=22.5)
        m.lathe("oak_dark", (0, PAD + stone + (floor - stone) * 0.45, 0), [(0.27, 0), (0.265, 0.06)], n=8, turn=22.5, ink=INK_NONE)
    else:
        m.lathe(["hearthgold", "hearthgold_dark"], (0, PAD + floor * 0.62, 0), [(0.275, 0), (0.27, 0.06)], n=8, turn=22.5, ink=INK_NONE)
    # The lookout juts out over the shaft, with a lit slit on each face the camera sees.
    look = "oak_dark" if tier < 3 else "fieldstone_dark"
    m.lathe(look, (0, PAD + floor - 0.02, 0), [(0.23, 0), (0.31, 0.08), (0.31, 0.26), (0, 0.26)], n=8, turn=22.5)
    m.block("lamplight", (0, PAD + floor + 0.15, 0.31 * FLAT), (0.11, 0.1, 0.03), bevel=0.0, ink=INK_NONE)
    m.block("lamplight", (0.31 * FLAT, PAD + floor + 0.15, 0), (0.03, 0.1, 0.11), bevel=0.0, ink=INK_NONE)
    cone_roof(m, "slate", "slate_dark", (0, PAD + floor + 0.22, 0), 0.345, 0.38, n=8, turn=22.5, skirt=(0.08, 0.04), knob=tier < 3)
    if tier == 3:
        finial(m, 0, PAD + floor + 0.64, 0)
    plank_door(m, 0.29 * FLAT, PAD, 0, w=0.16, h=0.3, facing="x", step=False)
    if level > 3:
        pennant(m, 0, PAD + floor - 0.12, 0.275 * FLAT, h=0.2, w=0.13)
    m.join()
    return m


def airpost(level):
    """The air post on one tile: an open deck with a great crossbow tilted at the sky, for bats and
    other fliers, its bow painted slate blue. Timber legs at level 1, a stone base at 2, and stone
    with a gold band and a banner at 3."""
    m = Model(f"airpost_{level}")
    pad(m, 1)
    floor = (0.68, 0.88, 1.08)[level - 1]
    if level == 1:
        for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            m.strut("oak_dark", (sx * 0.27, PAD, sz * 0.27), (sx * 0.22, PAD + floor, sz * 0.22), 0.1, bevel=0.0)
        m.strut("oak_dark", (-0.25, PAD + 0.12, 0.27), (0.22, PAD + floor - 0.12, 0.25), 0.07, bevel=0.0, ink=INK_TRIM)
        m.strut("oak_dark", (0.27, PAD + 0.12, 0.25), (0.25, PAD + floor - 0.12, -0.22), 0.07, bevel=0.0, ink=INK_TRIM)
    else:
        m.block("fieldstone", (0, PAD + floor / 2, 0), (0.6, floor, 0.6), top=(0.8, 0.8), bevel=0.03)
        if level == 3:
            m.block("hearthgold", (0, PAD + floor * 0.7, 0), (0.54, 0.06, 0.54), bevel=0.0, ink=INK_NONE)
            pennant(m, 0, PAD + floor * 0.62, 0.28, h=0.22, w=0.14)
        plank_door(m, 0.29, PAD, 0, w=0.16, h=0.28, facing="x", step=False)
    y = PAD + floor
    m.block("slate_dark", (0, y, 0), (0.69, 0.07, 0.69), bevel=0.0)
    m.block("oak", (0, y + 0.06, 0), (0.62, 0.06, 0.62), bevel=0.0, ink=INK_TRIM)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        m.block("oak_dark", (sx * 0.27, y + 0.17, sz * 0.27), (0.1, 0.18, 0.1), top=(0.7, 0.7), bevel=0.0, ink=INK_TRIM)
    # The crossbow: a stock aimed up towards the camera's right, a bow across it and a bolt on it.
    y += 0.09
    m.lathe("oak_dark", (0, y, 0), [(0.11, 0), (0.07, 0.14), (0, 0.14)], n=6, ink=INK_TRIM)
    a, b = (-0.16, y + 0.1, 0.1), (0.2, y + 0.44, -0.12)
    m.strut("oak", a, b, 0.1, bevel=0.0)
    cx, cy, cz = (a[0] * 0.3 + b[0] * 0.7, a[1] * 0.3 + b[1] * 0.7, a[2] * 0.3 + b[2] * 0.7)
    m.strut("slate", (cx - 0.12, cy - 0.02, cz - 0.22), (cx + 0.12, cy + 0.02, cz + 0.22), 0.085, bevel=0.0)
    m.block("steel", (b[0] + 0.03, b[1] + 0.04, b[2] - 0.02), (0.07, 0.12, 0.07), top=(0.2, 0.2), rot=(25, 0, -40), bevel=0.0, ink=INK_TRIM)
    m.join()
    return m


def mortar():
    """The ember mortar, two tiles, built in the stone band it opens in: a round granite drum under
    a slate coping, a fat iron barrel tilted at the sky with embers glowing in its mouth, a stack
    of shot beside it and one banner."""
    m = Model("mortar")
    pad(m, 2)
    m.lathe(["granite", "granite", "granite_dark"], (0, PAD, 0), [(0.76, 0), (0.7, 0.4), (0.4, 0.4)], n=12)
    m.lathe(["slate", "slate_dark"], (0, PAD + 0.37, 0), [(0.73, 0), (0.73, 0.08), (0.52, 0.08)], n=12, ink=INK_TRIM)
    foot, tip = (-0.08, PAD + 0.36, -0.08), (0.22, PAD + 1.02, 0.22)
    m.log(foot, tip, 0.27, bark="iron", cut="iron", n=10)
    band = [f + (t - f) * 0.86 for f, t in zip(foot, tip)]
    m.log(band, [f + (t - f) * 1.02 for f, t in zip(foot, tip)], 0.32, bark="iron", cut="black", n=10, ink=INK_TRIM)
    m.log([f + (t - f) * 0.99 for f, t in zip(foot, tip)], [f + (t - f) * 1.035 for f, t in zip(foot, tip)], 0.2, bark="ember", cut="ember", n=10, ink=INK_NONE)
    for sx in (-1, 1):
        m.block("oak_dark", (0.08 + sx * 0.3, PAD + 0.56, 0.08 - sx * 0.3), (0.16, 0.36, 0.3), top=(0.7, 0.7), rot=(0, 45, 0), bevel=0.0, ink=INK_TRIM)
    # Ember shot stacked where the camera sees it.
    for i, (x, y, z) in enumerate(((0.56, 0.08, 0.6), (0.72, 0.08, 0.5), (0.63, 0.2, 0.55))):
        m.rock("iron", (x, PAD + y, z), 0.09, squash=(1, 1, 1), seed=40 + i, rough=0.06, ink=INK_TRIM)
    m.rock("ember", (0.66, PAD + 0.23, 0.58), 0.035, squash=(1, 1, 1), seed=44, rough=0.0, ink=INK_NONE)
    banner_pole(m, -0.62, 0.66, 0.74)
    m.join()
    return m


def outpost():
    """A built-up campaign place on three tiles, in the stone band of Blaze: a granite watch house
    under slate, a round lookout at its corner under the tower's cap, banners and a lantern."""
    m = Model("outpost")
    pad(m, 3)
    with m.at(-0.3, 0, -0.3):
        b = lodge(m, 1.5, 1.04, 0.8, 0.68, "slate", "slate_dark", layers=2, wall="granite", posts=False, shutters="slate_dark")
        plank_door(m, b.door_x, PAD, -0.1, h=0.44, facing="x")
        for x in (-0.44, -0.04):
            lit_window(m, x, PAD + 0.42, b.side, w=0.18, h=0.2, frame="granite_dark", shutters="slate_dark")
        pennant(m, -0.24, 0.7, b.side, h=0.2, w=0.15)
    # The lookout on the corner the camera faces.
    lx, lz, r, h = 0.56, 0.44, 0.34, 0.98
    m.lathe(["granite", "granite_dark"], (lx, PAD, lz), [(r + 0.04, 0), (r - 0.04, h), (0, h)], n=8, turn=22.5)
    m.lathe("granite_dark", (lx, PAD + h - 0.02, lz), [(r - 0.04, 0), (r + 0.05, 0.08), (r + 0.05, 0.22), (0, 0.22)], n=8, turn=22.5)
    m.block("lamplight", (lx, PAD + h + 0.12, lz + (r + 0.05) * FLAT), (0.12, 0.1, 0.03), bevel=0.0, ink=INK_NONE)
    m.block("lamplight", (lx + (r + 0.05) * FLAT, PAD + h + 0.12, lz), (0.03, 0.1, 0.12), bevel=0.0, ink=INK_NONE)
    cone_roof(m, "slate", "slate_dark", (lx, PAD + h + 0.18, lz), r + 0.1, 0.44, n=8, turn=22.5, knob=False)
    finial(m, lx, PAD + h + 0.66, lz)
    m.strut("oak_dark", (1.1, PAD, -0.5), (1.1, PAD + 0.6, -0.5), 0.08, bevel=0.0)
    lamp(m, 1.1, PAD + 0.74, -0.5)
    banner_pole(m, -1.0, 1.05, 0.8)
    banner_pole(m, 1.08, 1.0, 0.8)
    m.join()
    return m
