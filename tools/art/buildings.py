"""The village's buildings, built to docs/ART.md: each stands on a pad that fills its footprint,
walls end near 0.82 and roofs near 1.5 whatever the footprint, and every part is thick enough to
survive its ink outline. The village flies moss and gold; its glow is the amber of the hearth.
"""
import math
import random

from kit import Model
from parts import (PAD, arch_window, banner, barrel, chimney, crate, door, fence, flag, log_pile, pad, plank_walls,
                   roof, round_tower, sack, stone_walls, thatch_roof, tile_roof, timber_walls, torch, window)

EAVE = 0.82  # wall top of every building


def crest(m, x, y, z):
    """The town hall's gold crest: a sun disc standing on the ridge."""
    m.cyl("gold_dark", (x, y + 0.13, z - 0.04), 0.17, 0.08, n=16, rot=(90, 0, 0), bevel=0.02)
    m.cyl("gold", (x, y + 0.13, z - 0.02), 0.12, 0.08, n=16, rot=(90, 0, 0), bevel=0.02)
    m.box("gold_dark", (x, y + 0.02, z), (0.1, 0.12, 0.1), bevel=0.02)


def house(level):
    m = Model(f"house_{level}")
    pad(m, 2)
    w, d = 1.3, 1.05
    if level == 1:
        # Stone footing, plaster walls in a timber frame, a fat thatch roof.
        m.box("stone_dark", (0, PAD + 0.08, 0), (w + 0.08, 0.16, d + 0.08), bevel=0.04)
        timber_walls(m, w, d, PAD + 0.16, EAVE - PAD - 0.16)
        m.prism("plaster_shade", (0, EAVE, 0), w - 0.02, d, 0.55, bevel=0.0)
        thatch_roof(m, (0, EAVE, 0), w, d, 0.6)
        door(m, -0.3, PAD, d / 2 + 0.05)
        window(m, 0.3, 0.55, d / 2 + 0.01, box_flowers=True)
        window(m, w / 2 + 0.01, 0.55, 0.0, facing="x")
        chimney(m, 0.38, 1.0, -0.25, 0.62)
        with m.at(0, PAD, 0):
            barrel(m, -0.74, 0.62)
            log_pile(m, 0.6, 0.72, length=0.36, rows=(2, 1))
    else:
        # Two floors: stone below, a jettied timber floor above, a red tile roof.
        stone_walls(m, w, d, PAD, 0.38, seed=12)
        timber_walls(m, w + 0.1, d + 0.1, PAD + 0.38, EAVE - PAD - 0.38)
        m.prism("plaster_shade", (0, EAVE, 0), w + 0.08, d + 0.1, 0.55, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w + 0.1, d + 0.1, 0.6)
        door(m, 0.3, PAD, d / 2 + 0.03, h=0.34, step=False)
        window(m, -0.3, 0.3, d / 2 + 0.01, w=0.18, h=0.16, shutters=None)
        window(m, -0.3, 0.64, d / 2 + 0.06, box_flowers=True)
        window(m, w / 2 + 0.06, 0.64, 0.0, facing="x")
        chimney(m, -0.4, 1.0, -0.28, 0.62)
        with m.at(0, PAD, 0):
            barrel(m, 0.76, 0.6)
            crate(m, 0.76, 0.18, rot=20)
    m.join()
    return m


def hall(level):
    """The town hall: as tall as a house, three tiles wide. Thatch, then tile, then stone and slate."""
    m = Model(f"hall_{level}")
    pad(m, 3)
    w, d = 2.1, 1.55
    ridge = EAVE + 0.66
    if level == 1:
        # A longhouse: stone footing, plank walls, a long thatch roof, braziers at the doors.
        m.box("stone_dark", (0, PAD + 0.08, 0), (w + 0.08, 0.16, d + 0.08), bevel=0.04)
        plank_walls(m, w, d, PAD + 0.16, EAVE - PAD - 0.16)
        m.prism("wood", (0, EAVE, 0), w - 0.04, d, 0.62, bevel=0.0)
        thatch_roof(m, (0, EAVE, 0), w, d, 0.66, bands=2)
        door(m, -0.18, PAD, d / 2 + 0.05, w=0.28, h=0.46, step=False)
        door(m, 0.18, PAD, d / 2 + 0.05, w=0.28, h=0.46, step=False)
        for x in (-0.66, 0.66):
            banner(m, x, 0.74, d / 2 + 0.04, h=0.38)
        for z in (-0.4, 0.4):
            window(m, w / 2 + 0.01, 0.5, z, facing="x")
        with m.at(0, PAD, 0):
            for x in (-0.5, 0.5):
                m.cyl("stone_dark", (x, 0, d / 2 + 0.36), 0.08, 0.22, n=10, r_top=0.12, bevel=0.025)
                m.ball("fire", (x, 0.28, d / 2 + 0.36), 0.08, squash=(1, 1.5, 1), detail=1)
            barrel(m, w / 2 + 0.22, 0.62)
            barrel(m, w / 2 + 0.24, 0.36)
    elif level == 2:
        # A manor: a stone ground floor, a timber floor above, a tile roof and a porch over the door.
        stone_walls(m, w, d, PAD, 0.4, seed=22)
        timber_walls(m, w + 0.1, d + 0.1, PAD + 0.4, EAVE - PAD - 0.4, posts=3)
        m.prism("plaster_shade", (0, EAVE, 0), w + 0.08, d + 0.1, 0.62, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w + 0.1, d + 0.1, 0.66, overhang=0.15)
        with m.at(0, 0, d / 2 + 0.3):
            for x in (-0.36, 0.36):
                m.box("beam", (x, PAD + 0.33, 0.12), (0.09, 0.66, 0.09), bevel=0.025)
            tile_roof(m, (0, PAD + 0.66, -0.02), 0.82, 0.5, 0.24, overhang=0.08, rows=1)
        door(m, 0.0, PAD, d / 2 + 0.03, w=0.34, h=0.48)
        for x in (-0.66, 0.66):
            window(m, x, 0.32, d / 2 + 0.01, w=0.18, h=0.18, shutters=None)
            window(m, x, 0.66, d / 2 + 0.06, box_flowers=True)
            banner(m, x * 0.68, 0.74, d / 2 + 0.06, h=0.32, w=0.18)
        for z in (-0.4, 0.4):
            window(m, w / 2 + 0.06, 0.66, z, facing="x")
        chimney(m, 0.7, 1.05, -0.4, 0.45)
    else:
        # A stone hall: dressed stone, a slate roof trimmed in gold, two squat towers at the front.
        stone_walls(m, w, d, PAD, EAVE - PAD, seed=24, mats=("stone", "stone_dark"), course=0.17, size=0.3)
        m.box("gold_dark", (0, EAVE - 0.04, d / 2 + 0.02), (w + 0.04, 0.07, 0.06), bevel=0.02)
        m.box("gold_dark", (w / 2 + 0.02, EAVE - 0.04, 0), (0.06, 0.07, d + 0.04), bevel=0.02)
        m.prism("stone", (0, EAVE, 0), w - 0.02, d, 0.62, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w, d, 0.66, kind="slate", overhang=0.15)
        for x in (-1, 1):
            round_tower(m, x * w / 2, d / 2, 0.3, 0.95, base=PAD, cap="slate", cap_h=0.5)
        # A gate with an iron grille.
        m.box("stone_dark", (0, PAD + 0.3, d / 2 + 0.03), (0.62, 0.6, 0.08), bevel=0.025)
        m.cyl("stone_dark", (0, PAD + 0.6, d / 2 - 0.01), 0.31, 0.08, n=14, rot=(90, 0, 0), bevel=0.015)
        m.box("window", (0, PAD + 0.28, d / 2 + 0.06), (0.44, 0.56, 0.04), bevel=0.0)
        for x in (-0.12, 0.0, 0.12):
            m.box("iron", (x, PAD + 0.28, d / 2 + 0.09), (0.05, 0.56, 0.04), bevel=0.01)
        m.box("iron", (0, PAD + 0.36, d / 2 + 0.09), (0.42, 0.05, 0.04), bevel=0.01)
        for x in (-0.52, 0.52):
            banner(m, x, 0.78, d / 2 + 0.04, h=0.5, w=0.24)
        banner(m, w / 2 + 0.04, 0.78, 0.0, facing="x", h=0.5, w=0.24)
        for z in (-0.45, 0.45):
            arch_window(m, w / 2 + 0.02, 0.45, z, facing="x")
    crest(m, 0, ridge, 0)
    m.join()
    return m


def farm():
    """A wheat field in two blocks, a fence along the seen edges, a scarecrow and a granary."""
    m = Model("farm")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    rnd = random.Random(31)
    with m.at(0, PAD, 0):
        # Rows of wheat: chunky sheaves on dark furrows.
        rows = [(x, -0.78, 0.78) for x in (-0.72, -0.48, -0.24)] + [(x, 0.1, 0.78) for x in (0.02, 0.26, 0.5, 0.74)]
        for x, z0, z1 in rows:
            m.box("dirt_dark", (x, 0.02, (z0 + z1) / 2), (0.18, 0.04, z1 - z0 + 0.06), bevel=0.02)
            n = round((z1 - z0) / 0.22) + 1
            for j in range(n):
                z = z0 + j * (z1 - z0) / (n - 1)
                h = rnd.uniform(0.9, 1.1)
                m.ball("wheat_dark", (x, 0.1, z), 0.08, squash=(1, 0.9, 1), detail=1)
                m.ball("wheat", (x + rnd.uniform(-0.02, 0.02), 0.2 * h, z), 0.085, squash=(0.9, 1.5 * h, 0.9), detail=1)
        fence(m, -0.88, 0.88, 0.88, 0.88, posts=6)
        fence(m, 0.88, 0.88, 0.88, 0.0, posts=4)
        # Scarecrow.
        with m.at(-0.1, 0, 0.45):
            m.cyl("darkwood", (0, 0, 0), 0.035, 0.66, n=8, bevel=0.0)
            m.box("darkwood", (0, 0.52, 0), (0.44, 0.05, 0.05), bevel=0.015)
            m.box("moss_dark", (0, 0.44, 0), (0.2, 0.22, 0.12), bevel=0.04)
            m.ball("wicker", (0, 0.68, 0), 0.09, detail=1)
            m.cone("thatch_dark", (0, 0.74, 0), 0.15, 0.12, n=10)
        sack(m, 0.62, -0.02)
    # A granary in the back corner, raised on stones, as tall as a house.
    with m.at(0.42, 0, -0.44):
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("stone_dark", (sx * 0.3, PAD + 0.06, sz * 0.26), (0.14, 0.12, 0.14), bevel=0.03)
        plank_walls(m, 0.78, 0.68, PAD + 0.12, EAVE - PAD - 0.12)
        thatch_roof(m, (0, EAVE, 0), 0.78, 0.68, 0.56, overhang=0.12)
        door(m, 0.0, PAD + 0.14, 0.36, w=0.26, h=0.36, step=False)
    m.join()
    return m


def lumber():
    """An open shed with a gable roof over a big log stack, a chopping block, a sawhorse and stumps."""
    m = Model("lumber")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    with m.at(0, PAD, 0):
        # The shed: four posts and a plank gable roof over the logs.
        for x in (-0.62, 0.62):
            for z in (-0.78, -0.08):
                m.box("darkwood", (x, (EAVE - PAD) / 2, z), (0.1, EAVE - PAD, 0.1), bevel=0.025)
        m.box("darkwood", (0, EAVE - PAD - 0.05, -0.08), (1.34, 0.1, 0.1), bevel=0.025)
        log_pile(m, 0.0, -0.43, length=1.1, along="x", rows=(5, 4, 3, 2), r=0.075)
        # Chopping block and axe.
        m.cyl("trunk", (0.45, 0, 0.45), 0.16, 0.22, n=12, bevel=0.035)
        m.cyl("wood", (0.45, 0.22, 0.45), 0.13, 0.02, n=12, bevel=0.0)
        m.box("darkwood", (0.42, 0.36, 0.47), (0.06, 0.34, 0.06), rot=(22, 30, 0), bevel=0.015)
        m.box("steel", (0.45, 0.25, 0.43), (0.16, 0.1, 0.05), rot=(22, 30, 0), bevel=0.015)
        # Sawhorse with a log on it.
        with m.at(-0.42, 0, 0.5):
            for x in (-0.2, 0.2):
                for side in (-1, 1):
                    m.box("darkwood", (x, 0.15, side * 0.06), (0.06, 0.34, 0.06), rot=(side * 18, 0, 0), bevel=0.015)
            m.box("darkwood", (0, 0.3, 0), (0.52, 0.07, 0.07), bevel=0.015)
            m.cyl("trunk", (-0.32, 0.41, 0), 0.075, 0.64, n=10, rot=(0, 0, 90), bevel=0.02)
        m.cyl("trunk", (0.72, 0, -0.02), 0.13, 0.14, n=10, bevel=0.035)
        m.cyl("wood", (0.72, 0.14, -0.02), 0.1, 0.02, n=10, bevel=0.0)
    m.prism("wood", (0, EAVE, -0.43), 1.44, 0.9, 0.6, overhang=0.14, thick=0.1, bevel=0.035)
    m.cyl("darkwood", (-0.72, EAVE + 0.6, -0.43), 0.07, 1.44, n=10, rot=(0, 0, 90), bevel=0.02)
    m.join()
    return m


def quarry():
    """A rock face at the back with cut steps, stacked blocks, a wooden crane and a cart."""
    m = Model("quarry")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    with m.at(0, PAD, 0):
        for i, (x, z, r, sq) in enumerate([(-0.38, -0.42, 0.52, 1.05), (0.28, -0.52, 0.44, 0.95),
                                           (-0.66, 0.18, 0.34, 0.85)]):
            m.rock("rock" if i % 2 else "rock_dark", (x, r * sq * 0.55, z), r, squash=(1, sq, 1), seed=40 + i)
        m.box("stone", (-0.12, 0.42, -0.06), (0.52, 0.08, 0.36), bevel=0.025)
        m.box("stone", (-0.16, 0.22, 0.12), (0.56, 0.08, 0.32), bevel=0.025)
        for i, (x, y, z) in enumerate([(0.42, 0.09, 0.36), (0.66, 0.09, 0.36), (0.54, 0.27, 0.36), (0.42, 0.09, 0.62),
                                       (0.66, 0.09, 0.62)]):
            m.box("stone" if i % 2 else "cobble", (x, y, z), (0.21, 0.17, 0.23), bevel=0.03)
        # Crane: an A-frame, a boom, a rope and a block.
        with m.at(0.52, 0, -0.32):
            for side in (-1, 1):
                m.box("darkwood", (side * 0.12, 0.6, 0), (0.07, 1.2, 0.07), rot=(0, 0, side * -9), bevel=0.02)
            m.box("darkwood", (0, 1.16, 0.22), (0.07, 0.07, 0.78), rot=(-12, 0, 0), bevel=0.02)
            m.cyl("cloth", (0, 0.66, 0.54), 0.03, 0.46, n=6, bevel=0.0)
            m.box("stone", (0, 0.58, 0.54), (0.18, 0.15, 0.18), bevel=0.03)
            m.cyl("wood", (-0.1, 0.36, 0), 0.09, 0.2, n=10, rot=(0, 0, 90), bevel=0.025)
        with m.at(-0.3, 0, 0.56):
            m.box("wood", (0, 0.24, 0), (0.44, 0.16, 0.32), bevel=0.03)
            for side in (-1, 1):
                for zz in (0.17, -0.21):
                    m.cyl("darkwood", (side * 0.12, 0.12, zz), 0.12, 0.06, n=12, rot=(90, 0, 0), bevel=0.015)
            m.rock("stone", (0, 0.36, 0), 0.11, seed=4)
    m.join()
    return m


def library():
    """A stone hall of learning under a violet roof, with a reading tower and a lectern at the door."""
    m = Model("library")
    pad(m, 2)
    w, d = 1.35, 1.1
    stone_walls(m, w, d, PAD, EAVE - PAD, seed=51, mats=("stone", "marble_dark"), course=0.17, size=0.28)
    m.prism("stone", (0, EAVE, 0), w - 0.02, d, 0.56, bevel=0.0)
    tile_roof(m, (0, EAVE, 0), w, d, 0.6, kind="purple")
    round_tower(m, -0.56, -0.44, 0.3, 1.0, base=PAD, wall="marble", band="marble_dark", cap="purple", cap_h=0.48)
    for x in (-0.3, 0.3):
        arch_window(m, x, 0.48, d / 2 + 0.01, h=0.38)
    arch_window(m, w / 2 + 0.01, 0.48, 0.15, facing="x", h=0.38)
    door(m, w / 2 + 0.03, PAD, -0.3, facing="x", w=0.26, h=0.42)
    with m.at(0.15, PAD, d / 2 + 0.3):
        m.cyl("darkwood", (0, 0, 0), 0.04, 0.3, n=8, bevel=0.0)
        m.box("darkwood", (0, 0.32, 0), (0.24, 0.06, 0.18), rot=(-25, 0, 0), bevel=0.015)
        m.box("white", (0, 0.36, 0), (0.26, 0.04, 0.19), rot=(-25, 0, 0), bevel=0.012)
    for i, c in enumerate(["book", "moss_dark", "tile_dark"]):
        m.box(c, (-0.45, PAD + 0.04 + i * 0.075, d / 2 + 0.26), (0.2, 0.07, 0.15), rot=(0, i * 17, 0), bevel=0.018)
    banner(m, w / 2 + 0.03, 0.78, 0.42, facing="x", cloth="book", h=0.34, w=0.18)
    m.join()
    return m


def barracks():
    """The workshop where the village wakes its troops: clay walls, a shingle roof and the amber kiln."""
    m = Model("barracks")
    pad(m, 2)
    w, d = 1.1, 0.92
    with m.at(-0.24, 0, -0.28):
        m.box("stone_dark", (0, PAD + 0.07, 0), (w + 0.08, 0.14, d + 0.08), bevel=0.035)
        timber_walls(m, w, d, PAD + 0.14, EAVE - PAD - 0.14, wall="clay", beam="darkwood")
        m.prism("clay_dark", (0, EAVE, 0), w - 0.02, d, 0.58, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w, d, 0.62, kind="shingle")
        door(m, 0.2, PAD + 0.02, d / 2 + 0.05, w=0.3, h=0.44, step=False)
        window(m, -0.24, 0.52, d / 2 + 0.01)
        window(m, w / 2 + 0.01, 0.52, 0.0, facing="x")
    with m.at(0.52, PAD, 0.34):
        # The kiln: a clay dome with a glowing mouth and a stack that glows at the top.
        m.ball("clay_dark", (0, 0.18, 0), 0.34, squash=(1, 1.1, 1))
        m.cyl("stone_dark", (0, 0, 0), 0.37, 0.1, n=16, bevel=0.025)
        m.box("clay_dark", (0, 0.15, 0.26), (0.26, 0.3, 0.2), bevel=0.05)
        m.box("amber", (0, 0.14, 0.36), (0.15, 0.17, 0.04), bevel=0.02)
        m.cyl("clay_dark", (0, 0.45, 0), 0.08, 0.42, n=10, bevel=0.025)
        m.cyl("amber", (0, 0.86, 0), 0.06, 0.03, n=10, bevel=0.0)
    with m.at(-0.5, PAD, 0.56):
        # A half-made wicker figure on its frame.
        m.box("darkwood", (0, 0.32, -0.08), (0.06, 0.64, 0.06), bevel=0.015)
        for y in range(4):
            m.cyl("wicker" if y % 2 else "wicker_dark", (0, 0.08 + y * 0.09, 0), 0.12 - abs(y - 1.5) * 0.02, 0.08, n=10,
                  bevel=0.02)
        m.ball("wicker", (0, 0.52, 0), 0.09, detail=1)
    m.rock("clay", (0.02, PAD + 0.08, 0.74), 0.13, squash=(1.2, 0.6, 1), seed=62)
    banner(m, w / 2 - 0.24 + 0.03, 0.76, -0.28, facing="x", h=0.34, w=0.18)
    m.join()
    return m


def tower():
    """A watch tower on one tile: a narrow stone shaft, a timber lookout and a slate-blue cap."""
    m = Model("tower")
    pad(m, 1)
    m.cyl("stone_dark", (0, PAD, 0), 0.33, 0.14, n=14, bevel=0.03)
    m.cyl("stone", (0, PAD, 0), 0.29, 0.82, n=14, r_top=0.25, bevel=0.03)
    m.cyl("stone_dark", (0, 0.5, 0), 0.285, 0.07, n=14, bevel=0.015)
    door(m, 0.0, PAD + 0.1, 0.27, w=0.18, h=0.28, step=False)
    # Lookout: a plank floor on brackets, a solid rail, corner posts and the cap.
    floor = 0.9
    m.cyl("wood", (0, floor, 0), 0.4, 0.08, n=10, bevel=0.025)
    for i in range(6):
        a = i / 6 * 2 * math.pi + math.pi / 6
        m.box("darkwood", (math.cos(a) * 0.28, floor - 0.06, math.sin(a) * 0.28), (0.07, 0.14, 0.07), bevel=0.02)
    m.cyl("darkwood", (0, floor + 0.08, 0), 0.4, 0.14, n=10, bevel=0.025)
    m.ball("amber", (0, floor + 0.2, 0), 0.09, detail=1)
    for i in range(4):
        a = i / 4 * 2 * math.pi + math.pi / 4
        m.box("darkwood", (math.cos(a) * 0.33, floor + 0.24, math.sin(a) * 0.33), (0.07, 0.32, 0.07), bevel=0.02)
    m.cyl("slate_dark", (0, floor + 0.38, 0), 0.47, 0.06, n=10, bevel=0.02)
    m.cone("slate", (0, floor + 0.42, 0), 0.47, 0.28, n=10)
    flag(m, 0, 0, floor + 0.66, 0.2)
    m.join()
    return m


def forge():
    """A stone smithy: a slate roof, an open front over a glowing hearth, an anvil and the ember chimney."""
    m = Model("forge")
    pad(m, 2)
    w, d = 1.35, 0.76
    with m.at(0, 0, -0.3):
        stone_walls(m, w, d, PAD, EAVE - PAD, seed=71, mats=("stone_dark", "rock_dark"))
        m.prism("stone_dark", (0, EAVE, 0), w - 0.02, d, 0.46, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w, d, 0.5, kind="smoke")
        window(m, w / 2 + 0.01, 0.5, 0.0, facing="x", shutters=None)
    chimney(m, -0.45, 0.9, -0.36, 0.66, glow=True, mat="stone_dark", cap="rock_dark")
    # The open front: posts and a lean-to slate roof over the hearth.
    for x in (-0.6, 0.6):
        m.box("darkwood", (x, (0.7 + PAD) / 2, 0.52), (0.1, 0.7 - PAD, 0.1), bevel=0.025)
    m.box("smoke", (0, 0.72, 0.3), (1.38, 0.08, 0.56), rot=(-14, 0, 0), bevel=0.03)
    m.box("smoke_dark", (0, 0.66, 0.56), (1.4, 0.07, 0.08), bevel=0.02)
    with m.at(0, PAD, 0):
        m.box("rock_dark", (-0.3, 0.2, 0.22), (0.52, 0.4, 0.34), bevel=0.05)
        m.box("fire", (-0.3, 0.41, 0.22), (0.38, 0.05, 0.24), bevel=0.02)
        m.ball("ember", (-0.3, 0.44, 0.22), 0.11, squash=(1.4, 0.6, 1), detail=1)
        m.cyl("trunk", (0.25, 0, 0.44), 0.11, 0.2, n=10, bevel=0.03)
        m.box("iron", (0.25, 0.25, 0.44), (0.24, 0.1, 0.12), bevel=0.025)
        m.box("iron", (0.25, 0.33, 0.44), (0.32, 0.07, 0.14), bevel=0.025)
        m.cone("iron", (0.41, 0.33, 0.44), 0.06, 0.13, n=8, rot=(0, 0, 90))
        m.box("wood", (0.6, 0.11, 0.72), (0.42, 0.22, 0.22), bevel=0.03)
        m.box("water", (0.6, 0.21, 0.72), (0.34, 0.02, 0.14), bevel=0.0)
    m.join()
    return m


def watermill():
    """A mill house with a thatch roof, a big wheel in a stone channel of blue water, and flour sacks."""
    m = Model("watermill")
    pad(m, 2)
    w, d = 1.0, 1.0
    with m.at(-0.32, 0, 0):
        stone_walls(m, w, d, PAD, 0.26, seed=81)
        timber_walls(m, w, d, PAD + 0.26, EAVE - PAD - 0.26)
        m.prism("plaster_shade", (0, EAVE, 0), w - 0.02, d, 0.54, bevel=0.0)
        thatch_roof(m, (0, EAVE, 0), w, d, 0.58)
        door(m, -0.15, PAD, d / 2 + 0.03, h=0.38)
        window(m, 0.22, 0.56, d / 2 + 0.01)
    with m.at(0.62, PAD, 0):
        m.box("stone_dark", (0, 0.07, 0), (0.5, 0.14, 1.82), bevel=0.03)
        m.box("water", (0, 0.12, 0), (0.36, 0.04, 1.82), bevel=0.0)
        for z in (-0.55, 0.15, 0.6):
            m.box("water_light", (0, 0.145, z), (0.2, 0.02, 0.07), bevel=0.0)
    # The wheel: two rims, spokes and paddles, on an axle into the house.
    with m.at(0.62, 0.62, 0.0):
        m.cyl("darkwood", (-0.3, 0, 0), 0.06, 0.4, n=10, rot=(0, 0, 90), bevel=0.015)
        for side in (-0.08, 0.08):
            for i in range(16):
                a = (i + 0.5) / 16 * 2 * math.pi
                m.box("wood", (side, math.sin(a) * 0.42, math.cos(a) * 0.42), (0.06, 0.08, 0.18),
                      rot=(90 - math.degrees(a), 0, 0), bevel=0.015)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box("darkwood", (0, math.sin(a) * 0.22, math.cos(a) * 0.22), (0.06, 0.06, 0.44),
                  rot=(-math.degrees(a), 0, 0), bevel=0.015)
            m.box("wood", (0, math.sin(a) * 0.44, math.cos(a) * 0.44), (0.24, 0.07, 0.13),
                  rot=(-math.degrees(a), 0, 0), bevel=0.02)
        m.cyl("darkwood", (-0.06, 0, 0), 0.09, 0.12, n=10, rot=(0, 0, 90), bevel=0.025)
    with m.at(0, PAD, 0):
        sack(m, -0.12, 0.74)
        sack(m, 0.1, 0.76)
        sack(m, -0.02, 0.64, y=0.13)
    m.join()
    return m


def wonder():
    """The work of a lifetime: a stepped marble plinth, a ring of columns, a gold dome and the hearth flame."""
    m = Model("wonder")
    pad(m, 3, mat="marble", edge="marble_dark")
    for i, s in enumerate((2.5, 2.2)):
        m.box("marble_dark" if i == 0 else "marble", (0, PAD + i * 0.12 + 0.06, 0), (s, 0.12, s), bevel=0.035)
    base = PAD + 0.24
    m.cyl("marble", (0, base, 0), 0.98, 0.07, n=24, bevel=0.025)
    for i in range(10):
        a = i / 10 * 2 * math.pi
        x, z = math.cos(a) * 0.84, math.sin(a) * 0.84
        m.cyl("marble_dark", (x, base + 0.07, z), 0.11, 0.06, n=10, bevel=0.015)
        m.cyl("marble", (x, base + 0.13, z), 0.085, 0.5, n=12, bevel=0.0)
        m.cyl("marble_dark", (x, base + 0.63, z), 0.11, 0.06, n=10, bevel=0.015)
    m.cyl("marble", (0, base + 0.07, 0), 0.58, 0.62, n=20, bevel=0.0)
    for i in range(4):
        a = i / 4 * 2 * math.pi + math.pi / 4
        m.box("amber", (math.cos(a) * 0.57, base + 0.36, math.sin(a) * 0.57), (0.14, 0.32, 0.14),
              rot=(0, -math.degrees(a), 0), bevel=0.025)
    m.cyl("gold_dark", (0, base + 0.69, 0), 1.0, 0.1, n=24, bevel=0.03)
    m.ball("gold", (0, base + 0.79, 0), 0.76, squash=(1, 0.58, 1), detail=3)
    m.cyl("gold_dark", (0, base + 1.2, 0), 0.13, 0.1, n=12, bevel=0.03)
    # The hearth flame: an amber crystal held in gold prongs.
    m.ball("amber", (0, base + 1.42, 0), 0.1, squash=(0.8, 1.6, 0.8), detail=1, smooth=False)
    for i in range(4):
        a = i / 4 * 2 * math.pi
        m.box("gold", (math.cos(a) * 0.1, base + 1.33, math.sin(a) * 0.1), (0.05, 0.2, 0.05),
              rot=(0, -math.degrees(a), 16), bevel=0.012)
    m.box("marble", (0, PAD + 0.06, 1.33), (0.7, 0.12, 0.22), bevel=0.025)
    for x, z in [(-1.12, 1.12), (1.12, 1.12), (1.12, -1.12)]:
        m.cyl("marble_dark", (x, base, z), 0.09, 0.1, n=10, bevel=0.025)
        flag(m, x, z, base + 0.1, 0.9)
    m.join()
    return m
