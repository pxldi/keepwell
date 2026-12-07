"""The trader's cart and the goal buildings (core/Trader.kt, core/Goals.kt) in the new direction
(docs/ART.md): one building per kind of habit, under verdigris, each with the thing its habit is
about standing where the camera sees it.
"""
import math

from kit import Model
from parts import (INK_NONE, INK_TRIM, PAD, banner_pole, cask, cone_roof, daub_walls, finial, hat_roof, lamp, lit_window, lodge, pad, pennant,
                   plank_door, sack)


def trader_cart():
    """A two-wheeled covered cart under ember-orange cloth, with a lantern and a chest of glowing
    embers. It is a visitor, not a building, so it has no patch and stays within one tile and
    under a house."""
    m = Model("trader_cart")
    m.block("oak", (0, 0.26, 0), (0.62, 0.1, 0.42), bevel=0.0)
    for sz in (-1, 1):
        m.cyl("oak_dark", (-0.04, 0.17, sz * 0.25), 0.17, 0.07, n=10, rot=(90, 0, 0), bevel=0.0)
        m.cyl("oak_pale", (-0.04, 0.17, sz * 0.27), 0.05, 0.06, n=6, rot=(90, 0, 0), bevel=0.0)
        m.strut("oak_dark", (0.3, 0.26, sz * 0.15), (0.48, 0.03, sz * 0.15), 0.06, bevel=0.0, ink=INK_TRIM)
    # The cover: a tilt of ember cloth, open at the end the camera sees.
    arc = [(0.31 + 0.19 * math.sin(math.radians(a)), 0.21 * math.cos(math.radians(a))) for a in range(-90, 91, 30)]
    m.hull("embercloth", [(x, y, z) for y, z in arc for x in (-0.3, 0.26)])
    m.hull("embercloth_dark", [(x, y - 0.31 + 0.31, z) for y, z in arc for x in (0.24, 0.3)], ink=INK_TRIM)
    m.hull("ash", [(0.305, 0.31 + (y - 0.31) * 0.78, z * 0.78) for y, z in arc] + [(0.29, 0.4, 0)], ink=INK_NONE)
    # The chest of embers and the lantern, at the open end.
    m.block("oak_dark", (0.36, 0.06, 0.3), (0.2, 0.12, 0.16), bevel=0.0)
    m.block("ember", (0.36, 0.125, 0.3), (0.18, 0.03, 0.14), bevel=0.0, ink=INK_NONE)
    m.strut("oak_dark", (0.3, 0.3, -0.2), (0.4, 0.62, -0.26), 0.05, bevel=0.0, ink=INK_TRIM)
    lamp(m, 0.4, 0.6, -0.26, s=0.9)
    cask(m, -0.36, 0, 0.34, s=0.8)
    sack(m, 0.1, 0, 0.38, s=0.8, seed=2)
    m.join()
    return m


def _banners(m, level, spots):
    """Inside the stone band a goal building hangs one banner per level past 3 (docs/ART.md, Levels)."""
    for x, y, z, facing in spots[:max(0, level - 3)]:
        pennant(m, x, y, z, facing=facing, h=0.22, w=0.15)


def bell_tower(level):
    """Sleep and waking: a slim square tower with a bronze bell in an open belfry under a verdigris
    cap, beside a ringer's lodge. Planks at level 1, stone to half the tower's height at 2, and at
    3 a stone tower with a gold band and a gold knob. Levels 4 and 5 keep that shape, take the stone
    band's colours in build.py and hang a banner each."""
    tier = min(level, 3)
    m = Model(f"belltower_{level}")
    pad(m, 2)
    with m.at(-0.36, 0, -0.26):
        b = lodge(m, 0.8, 0.74, (0.4, 0.48, 0.56)[tier - 1], 0.46, "verdigris", "verdigris_dark", foot=(0.0, 0.14, 0.28)[tier - 1], attic=False)
        plank_door(m, -0.06, PAD, 0.74 / 2 + (0.03 if tier > 1 else 0.0), w=0.24, h=0.3, facing="z", step=False)
    # The tower stands on the corner the camera faces, so the bell is never hidden.
    tx, tz, w = 0.38, 0.3, 0.56
    floor = (0.6, 0.8, 0.98)[tier - 1]
    stone = (0.0, floor * 0.5, floor)[tier - 1]
    k = 1 - 0.2 * stone / floor
    if stone:
        m.block("fieldstone", (tx, PAD + stone / 2, tz), (w, stone, w), top=(k, k), bevel=0.02)
    if tier < 3:
        m.block("oak", (tx, PAD + stone + (floor - stone) / 2, tz), (w * k - 0.02, floor - stone, w * k - 0.02), top=(0.8 / k, 0.8 / k), bevel=0.02)
    else:
        m.block("hearthgold", (tx, PAD + floor * 0.72, tz), (w * 0.87, 0.06, w * 0.87), bevel=0.0, ink=INK_NONE)
    lit_window(m, tx, PAD + floor * 0.42, tz + w * 0.46, w=0.1, h=0.16, frame="oak_dark" if tier < 3 else "fieldstone_dark")
    y = PAD + floor
    m.block("oak_dark", (tx, y + 0.03, tz), (w * 0.86, 0.07, w * 0.86), bevel=0.0)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        m.strut("oak_dark", (tx + sx * 0.2, y, tz + sz * 0.2), (tx + sx * 0.2, y + 0.44, tz + sz * 0.2), 0.08, bevel=0.0, ink=INK_TRIM)
    m.lathe("bronze", (tx, y + 0.07, tz), [(0.17, 0), (0.15, 0.05), (0.09, 0.2), (0, 0.23)], n=8)
    m.strut("oak_dark", (tx, y + 0.28, tz), (tx, y + 0.44, tz), 0.05, bevel=0.0, ink=INK_NONE)
    cone_roof(m, "verdigris", "hearthgold" if tier == 3 else "verdigris_dark", (tx, y + 0.41, tz), 0.38, 0.3, n=4, skirt=(0.08, 0.04))
    _banners(m, level, [(tx, PAD + floor - 0.14, tz + w * 0.42, "z"), (tx + w * 0.42, PAD + floor - 0.14, tz, "x")])
    m.join()
    return m


def dummy(m, x, z, turn=0):
    """A straw training dummy on a post, with a crossbar for arms and a sack head."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    m.strut("oak_dark", (x, PAD, z), (x, PAD + 0.5, z), 0.07, bevel=0.0, ink=INK_TRIM)
    m.lathe("straw", (x, PAD + 0.2, z), [(0.1, 0), (0.13, 0.12), (0.1, 0.28), (0, 0.28)], n=6)
    m.strut("oak_dark", (x - c * 0.2, PAD + 0.4, z + s * 0.2), (x + c * 0.2, PAD + 0.4, z - s * 0.2), 0.06, bevel=0.0, ink=INK_TRIM)
    m.rock("cloth", (x, PAD + 0.57, z), 0.085, squash=(1, 1, 1), seed=int(x * 100) % 50, rough=0.08, ink=INK_TRIM)


def training_yard(level):
    """Exercise: a sand ring with straw dummies in front of an open shed under verdigris with a
    weapon rack. Level 2 stands the shed on stone feet and adds a dummy, level 3 an archery butt
    and a gold finial. Levels 4 and 5 keep that shape, take the stone band's colours in build.py
    and fly a banner each."""
    tier = min(level, 3)
    m = Model(f"trainingyard_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    post = (0.78, 0.96, 1.12)[tier - 1]
    sx0, back = 0.56, -0.5
    # The shed: a plank back wall, two posts in front and the village's roof as a hood.
    m.block("oak", (-0.1, PAD + post * 0.4, back - 0.12), (sx0 * 2, post * 0.8, 0.08), bevel=0.0)
    for side in (-1, 1):
        x = -0.1 + side * sx0
        if tier > 1:
            m.block("fieldstone", (x, PAD + 0.1, back + 0.14), (0.22, 0.2 * (tier - 1) + 0.0, 0.22), top=(0.85, 0.85), bevel=0.03)
        m.strut("oak_dark", (x, PAD, back + 0.14), (x, PAD + post, back + 0.1), 0.11, bevel=0.0)
        m.strut("oak_dark", (x, PAD, back - 0.12), (x, PAD + post, back - 0.1), 0.1, bevel=0.0, ink=INK_TRIM)
    hat_roof(m, "verdigris", "verdigris_dark", (-0.1, PAD + post - 0.03, back), sx0 * 2 + 0.3, 0.62, 0.42, hip=0.3, gable=0.0, layers=tier, thick=0.08,
             skirt=(0.12, 0.06))
    if tier == 3:
        finial(m, -0.1, PAD + post + 0.5, back)
    # The weapon rack under it: spears leaning on a rail.
    m.strut("oak_dark", (-0.5, PAD + 0.34, back - 0.04), (0.3, PAD + 0.34, back - 0.04), 0.06, bevel=0.0, ink=INK_TRIM)
    for x in (-0.36, -0.1, 0.16):
        m.strut("oak_pale", (x, PAD, back + 0.06), (x, PAD + 0.6, back - 0.06), 0.045, bevel=0.0, ink=INK_NONE)
        m.block("steel", (x, PAD + 0.65, back - 0.07), (0.06, 0.12, 0.06), top=(0.2, 0.2), bevel=0.0, ink=INK_TRIM)
    # The ring of sand and the dummies in it.
    m.lathe(["sand_dark"], (0.06, PAD, 0.28), [(0.56, 0), (0.54, 0.03), (0, 0.03)], n=12, ink=INK_TRIM)
    m.lathe(["sand"], (0.06, PAD + 0.03, 0.28), [(0.46, 0), (0, 0.004)], n=12, ink=INK_NONE)
    for x, z, turn in [(-0.14, 0.2, 20), (0.3, 0.42, -30), (0.02, 0.6, 60)][:min(tier + 1, 3)]:
        dummy(m, x, z, turn)
    if tier == 3:
        # The archery butt: a straw round with a red middle, facing the camera's left.
        m.strut("oak_dark", (0.66, PAD, -0.06), (0.66, PAD + 0.4, -0.06), 0.07, bevel=0.0, ink=INK_TRIM)
        m.cyl("straw", (0.66, PAD + 0.44, -0.04), 0.17, 0.08, n=10, rot=(90, 0, 0), bevel=0.0)
        m.cyl("madder", (0.66, PAD + 0.44, 0.005), 0.07, 0.02, n=8, rot=(90, 0, 0), bevel=0.0)
    for i in range(max(0, level - 3)):
        banner_pole(m, (-0.72, 0.72)[i], (0.7, 0.74)[i], 0.7)
    m.join()
    return m


def scriptorium(level):
    """Study and reading: a copying house under a verdigris roof with tall lit windows, and a
    writing desk outside. Level 2 stands on a stone foot and gains a lantern on the ridge, level 3
    has a stone ground floor and a gold knob on the lantern. Levels 4 and 5 keep that shape, take the
    stone band's colours in build.py and hang a banner each."""
    tier = min(level, 3)
    m = Model(f"scriptorium_{level}")
    pad(m, 2)
    eave = (0.5, 0.66, 0.77)[tier - 1]
    foot = (0.0, 0.2, 0.42)[tier - 1]
    with m.at(-0.1, 0, -0.14):
        b = lodge(m, 1.28, 0.9, eave, 0.62, "verdigris", "verdigris_dark", foot=foot, layers=tier, shutters="verdigris_dark" if tier > 1 else None)
        plank_door(m, b.door_x, PAD, 0.08, h=0.36 if tier == 1 else 0.42, facing="x")
        side = b.side if tier < 3 else b.foot_side
        for x in (-0.38, -0.04, 0.3):
            lit_window(m, x, PAD + eave * 0.52, side + (0.012 if tier == 2 else 0.0), w=0.13, h=eave * 0.46)
        if tier > 1:
            # The lantern on the ridge: a lit box under its own small cap.
            m.block("oak_dark", (-0.1, b.top + 0.04, 0), (0.22, 0.16, 0.22), bevel=0.0)
            m.block("lamplight", (-0.1, b.top + 0.05, 0.1), (0.12, 0.09, 0.03), bevel=0.0, ink=INK_NONE)
            m.block("lamplight", (0.0, b.top + 0.05, 0.0), (0.03, 0.09, 0.12), bevel=0.0, ink=INK_NONE)
            cone_roof(m, "verdigris", "hearthgold" if tier == 3 else "verdigris_dark", (-0.1, b.top + 0.09, 0), 0.24, 0.14, n=4, thick=0.05,
                      skirt=(0.06, 0.03))
        _banners(m, level, [(0.44, eave - 0.08, b.side, "z"), (b.gable_x - 0.02, eave - 0.1, -0.3, "x")])
    # The writing desk: a sloped top with a white page on it, and a stool.
    dx, dz = 0.2, 0.62
    m.block("oak", (dx, PAD + 0.13, dz), (0.34, 0.26, 0.2), top=(1.1, 1.0), bevel=0.0)
    m.hull("oak_dark", [(dx + sx * 0.2, PAD + 0.26 + (0.08 if sz < 0 else 0.0) + dy, dz + sz * 0.12) for sx in (-1, 1) for sz in (-1, 1) for dy in (0, 0.04)],
           ink=INK_TRIM)
    m.hull("white", [(dx + sx * 0.09, PAD + 0.305 + (0.045 if sz < 0 else 0.012), dz + sz * 0.07) for sx in (-1, 1) for sz in (-1, 1)]
           + [(dx, PAD + 0.3, dz)], ink=INK_NONE)
    m.lathe("oak", (dx - 0.36, PAD, dz + 0.04), [(0.08, 0), (0.07, 0.14), (0, 0.14)], n=6, ink=INK_TRIM)
    m.join()
    return m


def standing_stone(level):
    """Any other goal: a tall grey stone on one tile, carved with glowing runes. More runes at
    level 2 and smaller stones round its foot, and at level 3 a gold band. At levels 4 and 5 the
    small stones light up too, one pair a level."""
    tier = min(level, 3)
    m = Model(f"standingstone_{level}")
    pad(m, 1)
    h = (1.16, 1.36, 1.58)[tier - 1]
    w, d = 0.4, 0.3
    sections = [(0.0, 1.0), (0.38, 0.86), (0.74, 0.72), (1.0, 0.42)]
    for i, ((t0, k0), (t1, k1)) in enumerate(zip(sections, sections[1:])):
        m.block("runestone" if i != 1 else "runestone_dark", (0.02 * i, PAD + h * (t0 + t1) / 2, -0.01 * i), (w * k0, h * (t1 - t0), d * k0),
                top=(k1 / k0, k1 / k0), rot=(0, 6 * i, 0), bevel=0.02)
    # The runes glow, so they get no outline.
    runes = [(0.0, 0.2, 0.09, 0.1), (0.03, 0.5, 0.07, 0.12), (-0.03, 0.34, 0.06, 0.06), (0.02, 0.66, 0.06, 0.07)][:tier + 1]
    for x, t, rw, rh in runes:
        k = 1.0 - 0.3 * t
        m.block("rune", (x, PAD + h * t, d * k / 2 + 0.0), (rw, rh, 0.04), rot=(0, 0, 14 if x > 0 else -12), bevel=0.0, ink=INK_NONE)
    m.block("rune", (w * 0.43, PAD + h * 0.27, 0.0), (0.04, 0.12, 0.07), bevel=0.0, ink=INK_NONE)
    if tier == 3:
        m.block("hearthgold", (0.02, PAD + h * 0.36, -0.01), (w * 0.9, 0.06, d * 0.9), rot=(0, 6, 0), bevel=0.0, ink=INK_TRIM)
    if tier > 1:
        spots = [(0.24, 0.22), (-0.24, 0.2), (0.25, -0.2), (-0.22, -0.22)]
        for i, (x, z) in enumerate(spots):
            m.block("runestone_dark", (x, PAD + 0.09, z), (0.14, 0.18, 0.12), top=(0.6, 0.6), rot=(0, 20 * i, 0), bevel=0.02)
            if i < 2 * (level - 3):
                m.block("rune", (x, PAD + 0.1, z + 0.055), (0.05, 0.07, 0.03), bevel=0.0, ink=INK_NONE)
    m.join()
    return m
