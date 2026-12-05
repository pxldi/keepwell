"""Models that come from habits rather than from the build list: the trader's cart that stands by
the Hearth while a timed habit's window is open. Built to docs/ART.md like the buildings.
"""
from kit import Model
from parts import barrel, crate, sack


def trader_cart():
    """A two-wheeled covered cart under ember-orange cloth, with a lantern and a chest of glowing embers.
    It is a visitor, not a building, so it has no patch and stays within one tile and under a house."""
    m = Model("trader_cart")
    # The bed and its rails, shafts towards +x.
    m.box("wood", (0, 0.34, 0), (0.62, 0.1, 0.42), bevel=0.03)
    for z in (-0.19, 0.19):
        m.box("darkwood", (0, 0.43, z), (0.64, 0.08, 0.06), bevel=0.02)
    for x in (-0.28, 0.28):
        for z in (-0.19, 0.19):
            m.box("darkwood", (x, 0.52, z), (0.06, 0.3, 0.06), bevel=0.015)
    for z in (-0.13, 0.13):
        m.box("darkwood", (0.42, 0.3, z), (0.3, 0.06, 0.06), rot=(0, 0, -12), bevel=0.015)
    m.box("darkwood", (0.56, 0.26, 0), (0.06, 0.06, 0.32), bevel=0.015)
    # Two big wheels, one each side, on an iron axle.
    m.cyl("iron", (-0.04, 0.22, -0.27), 0.04, 0.54, n=8, rot=(90, 0, 0), bevel=0.0)
    for z in (-0.27, 0.21):
        m.cyl("darkwood", (-0.04, 0.22, z), 0.22, 0.07, n=14, rot=(90, 0, 0), bevel=0.02)
        m.cyl("wood", (-0.04, 0.22, z + (0.01 if z > 0 else -0.01)), 0.15, 0.07, n=14, rot=(90, 0, 0), bevel=0.015)
        m.cyl("iron", (-0.04, 0.22, z + (0.03 if z > 0 else -0.03)), 0.06, 0.07, n=8, rot=(90, 0, 0), bevel=0.01)
    # The cover: a thick ember cloth gable over the back half, so the goods at the front show.
    m.prism("embercloth", (-0.1, 0.66, 0), 0.46, 0.46, 0.24, overhang=0.04, thick=0.06, bevel=0.025)
    m.cyl("cloth", (-0.33, 0.9, 0), 0.05, 0.46, n=10, rot=(0, 0, 90), bevel=0.015)
    m.box("embercloth_dark", (0.13, 0.62, 0), (0.06, 0.08, 0.5), bevel=0.015)
    # A lantern on a post at the front corner: the ember glow that says the trader is here.
    m.box("darkwood", (0.3, 0.72, 0.19), (0.06, 0.62, 0.06), bevel=0.012)
    m.box("darkwood", (0.36, 1.0, 0.19), (0.18, 0.06, 0.06), bevel=0.012)
    m.box("iron", (0.42, 0.9, 0.19), (0.11, 0.13, 0.11), bevel=0.02)
    m.ball("ember", (0.42, 0.9, 0.25), 0.045, detail=1)
    # Goods at the open front: a chest of embers, a crate, a sack.
    with m.at(0.16, 0.39, 0.0):
        m.box("bronze_dark", (0, 0.07, 0), (0.22, 0.14, 0.16), bevel=0.025)
        m.box("bronze", (0, 0.15, 0), (0.24, 0.04, 0.18), bevel=0.015)
        m.ball("ember", (-0.04, 0.17, 0.02), 0.04, detail=1)
        m.ball("ember", (0.05, 0.18, -0.02), 0.035, detail=1)
    crate(m, -0.14, 0.04, y=0.39, s=0.17, rot=15)
    sack(m, 0.12, 0.34, y=0.0)
    barrel(m, -0.36, 0.32)
    m.join()
    return m


# Goal buildings. Each goal a habit can have gives the village one of these (core/Goals.kt). They
# follow the shared height scale: three levels, the highest at the cap.

def bell_tower(level):
    """Sleep and waking: a slim square tower with an open belfry and a bronze bell, beside a ringer's
    lodge. Timber at level 1, a stone footing at 2, dressed stone and gold at 3."""
    from buildings import EAVE_BY_TIER, finial
    from parts import PAD, banner, door, pad, plank_walls, stone_walls, thatch_roof, tile_roof, timber_walls, window
    m = Model(f"belltower_{level}")
    pad(m, 2)
    roof_at = 0.94 + 0.2 * (level - 1)  # the belfry roof's eave; its slopes are the main mass
    wall_top = roof_at - 0.54  # a tall open belfry, so the bell shows under the eave
    s = 0.62  # shaft width
    with m.at(0.3, 0, -0.3):
        if level == 1:
            plank_walls(m, s, s, PAD, wall_top - PAD)
        elif level == 2:
            stone_walls(m, s, s, PAD, 0.3, seed=91)
            timber_walls(m, s, s, PAD + 0.3, wall_top - PAD - 0.3)
        else:
            stone_walls(m, s, s, PAD, wall_top - PAD, seed=92, course=0.17, size=0.26)
            m.box("gold_dark", (0, wall_top - 0.04, s / 2 + 0.02), (s + 0.04, 0.07, 0.05), bevel=0.02)
        # The belfry: a floor, four corner posts, a beam and the bell under it.
        m.box("darkwood", (0, wall_top + 0.03, 0), (s + 0.08, 0.06, s + 0.08), bevel=0.02)
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("darkwood", (sx * (s / 2 - 0.02), (wall_top + roof_at) / 2, sz * (s / 2 - 0.02)), (0.08, roof_at - wall_top, 0.08), bevel=0.02)
        m.box("darkwood", (0, roof_at - 0.06, 0), (s, 0.07, 0.07), bevel=0.015)
        m.cyl("bronze", (0, wall_top + 0.14, 0), 0.19, 0.26, n=14, r_top=0.1, bevel=0.025)
        m.cyl("bronze_dark", (0, wall_top + 0.12, 0), 0.205, 0.05, n=14, bevel=0.01)
        m.ball("bronze_dark", (0, wall_top + 0.41, 0), 0.07, detail=1)
        m.pyramid("shingle", (0, roof_at, 0), s + 0.14, s + 0.14, 0.4)
        m.box("shingle_dark", (0, roof_at + 0.01, 0), (s + 0.16, 0.05, s + 0.16), bevel=0.015)
        if level == 3:
            finial(m, 0, roof_at + 0.34, 0)
        else:
            m.cyl("bronze", (0, roof_at + 0.38, 0), 0.03, 0.14, n=8, bevel=0.0)
        window(m, 0.0, wall_top - 0.24, s / 2 + 0.01, w=0.16, h=0.2, shutters=None)
        if level >= 2:
            banner(m, s / 2 + 0.03, wall_top - 0.08, 0.0, facing="x", h=0.28, w=0.16)
    # The ringer's lodge to the side, low, with its door on the seen face.
    eave = EAVE_BY_TIER[1] - 0.14
    with m.at(-0.36, 0, 0.34):
        w, d = 0.8, 0.6
        if level == 1:
            plank_walls(m, w, d, PAD, eave - PAD)
            thatch_roof(m, (0, eave, 0), w, d, 0.3, overhang=0.08)
        else:
            stone_walls(m, w, d, PAD, eave - PAD, seed=93 + level)
            tile_roof(m, (0, eave, 0), w, d, 0.3, kind="shingle", overhang=0.08, rows=1)
        door(m, 0.0, PAD, d / 2 + 0.04, w=0.22, h=0.32, step=False)
    if level == 3:
        banner(m, 0.3, wall_top - 0.08, -0.3 + s / 2 + 0.03, h=0.28, w=0.16)
    m.join()
    return m


def dummy(m, x, z, turn=0):
    """A straw training dummy on a post, with a crossbar for arms and a sack head."""
    m.box("darkwood", (x, 0.3, z), (0.07, 0.6, 0.07), bevel=0.015)
    m.cyl("wicker", (x, 0.24, z), 0.12, 0.3, n=10, bevel=0.03)
    m.cyl("wicker_dark", (x, 0.34, z), 0.13, 0.05, n=10, bevel=0.01)
    m.box("darkwood", (x, 0.46, z), (0.42, 0.06, 0.06), rot=(0, turn, 0), bevel=0.015)
    m.ball("cloth", (x, 0.62, z), 0.09, detail=1)


def training_yard(level):
    """Exercise: a sand ring with straw dummies in front of an open shed with a weapon rack. Level 2
    puts the shed on stone and adds a dummy, level 3 an archery butt, a banner and gold."""
    from parts import PAD, banner, fence, pad, thatch_roof, tile_roof
    from buildings import finial
    m = Model(f"trainingyard_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    with m.at(0.1, PAD, 0.22):
        m.cyl("sand_dark", (0, 0, 0), 0.62, 0.03, n=20, bevel=0.0)
        m.cyl("sand", (0, 0.02, 0), 0.56, 0.02, n=20, bevel=0.0)
        spots = [(-0.25, 0.1, 20), (0.25, -0.12, -15), (0.18, 0.32, 40)][: 2 if level == 1 else 3]
        for x, z, turn in spots:
            dummy(m, x, z, turn)
    fence(m, -0.72, 0.78, 0.5, 0.78, posts=5)
    fence(m, 0.78, 0.7, 0.78, -0.1, posts=4)
    # The shed at the back: its roof is the yard's height, as a roof is for a house.
    eave = 0.76 + 0.18 * (level - 1)
    rh = 0.42
    with m.at(0, 0, -0.44):
        for x in (-0.6, 0.0, 0.6):
            if level >= 2:
                m.box("stone_dark", (x, PAD + 0.07, 0.16), (0.15, 0.14, 0.15), bevel=0.03)
            m.box("darkwood", (x, (eave + PAD) / 2, 0.16), (0.09, eave - PAD, 0.09), bevel=0.02)
        m.box("wood", (0, eave * 0.5, -0.14), (1.3, eave - 0.05, 0.08), bevel=0.02)
        m.box("darkwood", (0, eave - 0.04, 0.16), (1.32, 0.08, 0.08), bevel=0.02)
        # The rack: spears and shields against the back wall.
        for i, x in enumerate((-0.42, -0.3, -0.18)):
            m.box("darkwood", (x, 0.34, -0.06), (0.05, 0.6, 0.05), rot=(-6, 0, 0), bevel=0.012)
            m.cone("steel", (x, 0.64, -0.08), 0.04, 0.1, n=6)
        for x, c in ((0.18, "moss"), (0.42, "tile")):
            m.cyl(c, (x, 0.32, -0.08), 0.12, 0.05, n=12, rot=(90, 0, 0), bevel=0.015)
            m.ball("gold" if level == 3 else "iron", (x, 0.32, -0.02), 0.035, detail=1)
        if level == 1:
            thatch_roof(m, (0, eave, 0), 1.3, 0.5, rh, overhang=0.08)
        else:
            tile_roof(m, (0, eave, 0), 1.3, 0.5, rh, kind="shingle" if level == 2 else "tile", overhang=0.1)
        if level == 3:
            finial(m, 0, eave + rh + 0.04, 0)
            banner(m, 0.68, eave - 0.06, 0.2, facing="x", h=0.3, w=0.16)
    if level == 3:
        with m.at(-0.6, PAD, 0.2):
            for side in (-1, 1):
                m.box("darkwood", (side * 0.1, 0.22, -0.05), (0.05, 0.46, 0.05), rot=(12, 0, side * 8), bevel=0.012)
            m.cyl("wicker", (0, 0.34, 0), 0.17, 0.08, n=14, rot=(90, 0, 0), bevel=0.02)
            m.cyl("crimson", (0, 0.34, 0.06), 0.1, 0.03, n=14, rot=(90, 0, 0), bevel=0.0)
            m.cyl("gold", (0, 0.34, 0.08), 0.04, 0.02, n=10, rot=(90, 0, 0), bevel=0.0)
    m.join()
    return m


def scriptorium(level):
    """Study and reading: a copying house under a verdigris copper roof with tall lit windows and a
    writing desk outside. Level 2 adds a lantern cupola, level 3 dressed stone and gold."""
    from buildings import EAVE_BY_TIER, ROOF_BY_TIER, finial, tier
    from parts import PAD, arch_window, banner, door, pad, stone_walls, tile_roof, timber_walls
    m = Model(f"scriptorium_{level}")
    pad(m, 2)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    w, d = 1.3, 1.0
    with m.at(0, 0, -0.1):
        if level == 1:
            timber_walls(m, w, d, PAD, eave - PAD, posts=3)
        elif level == 2:
            stone_walls(m, w, d, PAD, 0.3, seed=111)
            timber_walls(m, w, d, PAD + 0.3, eave - PAD - 0.3, posts=3)
        else:
            stone_walls(m, w, d, PAD, eave - PAD, seed=112, mats=("marble", "marble_dark"), course=0.17, size=0.28)
            m.box("gold_dark", (0, eave - 0.04, d / 2 + 0.02), (w + 0.04, 0.07, 0.06), bevel=0.02)
        m.prism("plaster_shade", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
        tile_roof(m, (0, eave, 0), w, d, rh, kind="verdigris")
        wh = {1: 0.26, 2: 0.3, 3: 0.34}[level]
        for x in (-0.36, 0.0, 0.36):
            arch_window(m, x, PAD + 0.1 + wh / 2 + 0.04, d / 2 + 0.01, h=wh)
        door(m, w / 2 + 0.03, PAD, 0.18, facing="x", w=0.24, h=0.36, step=False)
        if level >= 2:
            # A small lantern cupola on the ridge: the light the scribes copy by.
            with m.at(-0.3, eave + rh - 0.06, 0):
                m.box("verdigris_dark", (0, 0.04, 0), (0.24, 0.08, 0.24), bevel=0.02)
                m.box("glass", (0, 0.14, 0), (0.16, 0.14, 0.16), bevel=0.02)
                m.pyramid("verdigris", (0, 0.21, 0), 0.26, 0.26, 0.14)
        if level == 3:
            finial(m, 0.36, eave + rh + 0.05, 0)
            banner(m, w / 2 + 0.03, eave - 0.06, -0.3, facing="x", cloth="verdigris", h=0.32, w=0.18)
    # The desk outside: an open book, an inkpot and a stack of finished pages that grows with the level.
    with m.at(-0.38, PAD, 0.62):
        m.box("darkwood", (0, 0.14, 0), (0.06, 0.28, 0.06), bevel=0.012)
        m.box("darkwood", (0, 0.3, 0), (0.3, 0.05, 0.2), rot=(-20, 0, 0), bevel=0.015)
        m.box("white", (0, 0.335, 0), (0.28, 0.03, 0.18), rot=(-20, 0, 0), bevel=0.01)
        m.cyl("black", (0.18, 0, 0.05), 0.04, 0.07, n=8, bevel=0.01)
    for i in range(level):
        m.box("white" if i % 2 == 0 else "cloth", (0.3, PAD + 0.04 + i * 0.06, 0.62), (0.22, 0.05, 0.16), rot=(0, i * 14, 0), bevel=0.012)
    m.join()
    return m


def standing_stone(level):
    """Any other goal: a tall grey stone carved with glowing runes. More runes, a ring of smaller
    stones and at level 3 a gold band show the level."""
    from parts import PAD, pad
    m = Model(f"standingstone_{level}")
    pad(m, 1)
    h = 1.12 + 0.2 * (level - 1)  # where the stone's tip ends, near the level's cap
    m.box("runestone_dark", (0, PAD + 0.06, 0), (0.46, 0.12, 0.36), bevel=0.04)
    # The stone in three courses that narrow upwards, so it reads as one stone with a weathered top.
    courses = [(0.0, 0.5, 0.34, 0.24), (0.5, 0.8, 0.3, 0.22), (0.8, 1.0, 0.24, 0.18)]
    for i, (a, b, wd, dp) in enumerate(courses):
        y0, y1 = PAD + 0.12 + (h - 0.12) * a, PAD + 0.12 + (h - 0.12) * b
        m.box("runestone" if i % 2 == 0 else "runestone_dark", (0, (y0 + y1) / 2, 0), (wd, y1 - y0 + 0.02, dp), rot=(0, 4 * i, 0), bevel=0.05)
    m.pyramid("runestone", (0, PAD + h, 0), 0.22, 0.16, 0.12, rot=(0, 8, 0))
    runes = [(0.3, 0.0), (0.5, 0.05), (0.7, -0.04)][:level]
    for t, dx in runes:
        y = PAD + 0.12 + (h - 0.12) * t
        m.box("rune", (dx, y, 0.12), (0.12, 0.06, 0.03), rot=(0, 0, 30), bevel=0.005)
        m.box("rune", (0.16, y + 0.04, dx), (0.03, 0.06, 0.1), rot=(-30, 0, 0), bevel=0.005)
    if level >= 2:
        for i, (x, z) in enumerate([(-0.24, 0.22), (0.24, 0.22), (0.24, -0.22)][: level]):
            m.rock("runestone_dark" if i % 2 else "runestone", (x, PAD + 0.09, z), 0.1, squash=(0.8, 1.6, 0.8), seed=120 + i)
    if level == 3:
        m.box("gold_dark", (0, PAD + 0.12 + (h - 0.12) * 0.5, 0), (0.34, 0.06, 0.26), bevel=0.015)
    m.join()
    return m
