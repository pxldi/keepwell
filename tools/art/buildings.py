"""The village's buildings. Each stands on its footprint centre at y = 0 and fits its tiles:
a 1-tile building within about 0.9 x 0.9, a 2-tile one within 1.8, a 3-tile one within 2.8.
The village flies moss and gold; its glow is the amber of the hearth.
"""
import math
import random

from kit import Model
from parts import (arch_window, banner, barrel, chimney, crate, door, fence, flag, log_pile, merlons, plank_walls,
                   roof, round_tower, sack, stone_walls, thatch_roof, timber_walls, torch, window)


def house(level):
    m = Model(f"house_{level}")
    w, d = 1.3, 1.05
    if level == 1:
        # Stone footing, plaster walls with a timber frame, a fat thatch roof.
        m.stone_ring((0, 0, 0), w + 0.06, d + 0.06, 0.22, course=0.11, size=0.22, seed=11)
        m.box("plaster", (0, 0.55, 0), (w, 0.66, d), bevel=0.03)
        top = 0.88
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("beam", (sx * w / 2, 0.55, sz * d / 2), (0.08, 0.68, 0.08), bevel=0.02)
        m.box("beam", (0, top - 0.08, d / 2), (w + 0.04, 0.07, 0.07), bevel=0.02)
        m.box("beam", (w / 2, 0.55, 0), (0.05, 0.6, 0.05), bevel=0.015)
        m.prism("plaster_shade", (0, top, 0), w - 0.02, d, 0.5, bevel=0.0)
        thatch_roof(m, (0, top, 0), w, d, 0.55)
        door(m, -0.28, 0.22, d / 2 + 0.01)
        window(m, 0.28, 0.6, d / 2 + 0.01, box_flowers=True)
        window(m, w / 2 + 0.01, 0.6, 0.0, facing="x")
        chimney(m, 0.38, 0.6, -0.28, 0.75)
        barrel(m, -0.7, 0.62)
        log_pile(m, 0.62, 0.66, length=0.3, rows=(2, 1))
    else:
        # Two floors: stone below, a jettied timber floor above, a tiled roof.
        stone_walls(m, w, d, 0.0, 0.5, seed=12, size=0.24, course=0.125)
        timber_walls(m, w + 0.12, d + 0.12, 0.5, 0.56)
        top = 1.06
        m.prism("plaster_shade", (0, top, 0), w + 0.1, d + 0.12, 0.52, bevel=0.0)
        roof(m, "tile", (0, top, 0), w + 0.12, d + 0.12, 0.58)
        door(m, 0.3, 0.0, d / 2 + 0.01, h=0.38)
        window(m, -0.3, 0.27, d / 2 + 0.01, w=0.16, h=0.16)
        window(m, -0.3, 0.78, d / 2 + 0.07, box_flowers=True)
        window(m, 0.3, 0.78, d / 2 + 0.07)
        window(m, w / 2 + 0.07, 0.78, 0.0, facing="x")
        chimney(m, -0.4, 0.9, -0.3, 0.85, seed=4)
        barrel(m, 0.72, 0.6)
        crate(m, 0.72, 0.2, rot=20)
    m.join()
    return m


def hall(level):
    m = Model(f"hall_{level}")
    if level == 1:
        # A longhouse: low stone base, plank walls, a huge thatch roof, braziers at the door.
        w, d = 2.2, 1.7
        m.stone_ring((0, 0, 0), w + 0.08, d + 0.08, 0.24, course=0.12, size=0.26, seed=21)
        plank_walls(m, w, d, 0.24, 0.72)
        top = 0.96
        m.prism("wood", (0, top, 0), w - 0.04, d, 0.8, bevel=0.0)
        thatch_roof(m, (0, top, 0), w, d, 0.85, overhang=0.2, bands=3)
        # Crossed horns on both gable ends.
        for sx in (-1, 1):
            for side in (-1, 1):
                m.box("darkwood", (sx * (w / 2 + 0.16), top + 0.92, side * 0.07), (0.06, 0.34, 0.06),
                      rot=(side * 32, 0, 0), bevel=0.015)
        door(m, -0.17, 0.24, d / 2 + 0.01, w=0.26, h=0.48, step=False)
        door(m, 0.17, 0.24, d / 2 + 0.01, w=0.26, h=0.48, step=False)
        m.box("stone_dark", (0, 0.1, d / 2 + 0.16), (0.8, 0.2, 0.24), bevel=0.03)
        banner(m, -0.62, 0.92, d / 2 + 0.03, h=0.4)
        banner(m, 0.62, 0.92, d / 2 + 0.03, h=0.4)
        window(m, w / 2 + 0.01, 0.6, -0.4, facing="x")
        window(m, w / 2 + 0.01, 0.6, 0.4, facing="x")
        for x in (-0.6, 0.6):
            m.cyl("stone_dark", (x, 0, d / 2 + 0.36), 0.07, 0.22, n=8, r_top=0.11, bevel=0.02)
            m.ball("fire", (x, 0.27, d / 2 + 0.36), 0.07, squash=(1, 1.5, 1))
        flag(m, w / 2 + 0.1, -d / 2 - 0.05, 0, 2.05)
        barrel(m, w / 2 + 0.22, 0.65)
    elif level == 2:
        # A manor: stone ground floor, a timber upper floor, a tiled roof and a round corner tower.
        w, d = 2.0, 1.55
        stone_walls(m, w, d, 0.0, 0.66, seed=22)
        timber_walls(m, w + 0.14, d + 0.14, 0.66, 0.7, posts=4)
        top = 1.36
        m.prism("plaster_shade", (0, top, 0), w + 0.12, d + 0.14, 0.75, bevel=0.0)
        roof(m, "tile", (0, top, 0), w + 0.14, d + 0.14, 0.8, overhang=0.16)
        round_tower(m, -w / 2 - 0.05, -d / 2 - 0.05, 0.38, 1.85, cap="tile", seed=7, glass="glass")
        door(m, 0.0, 0.0, d / 2 + 0.01, w=0.34, h=0.5)
        for x in (-0.62, 0.62):
            window(m, x, 0.36, d / 2 + 0.01, w=0.16, h=0.2)
            torch(m, x * 0.5, 0.36, d / 2 + 0.05)
        for x in (-0.62, 0.0, 0.62):
            window(m, x, 1.0, d / 2 + 0.08, box_flowers=x != 0)
        window(m, w / 2 + 0.08, 1.0, -0.4, facing="x")
        window(m, w / 2 + 0.08, 1.0, 0.4, facing="x")
        banner(m, w / 2 + 0.02, 0.6, 0.0, facing="x", h=0.42)
        chimney(m, 0.7, 1.3, -0.4, 0.9, seed=9)
        flag(m, -w / 2 - 0.05, -d / 2 - 0.05, 2.75, 0.6)
    else:
        # A stone keep: battlements, four corner towers, a gate, banners down the walls, a gold crown.
        w = 1.85
        m.stone_ring((0, 0, 0), w + 0.6, w + 0.6, 0.26, course=0.13, size=0.3, seed=23, mats=("stone_dark", "rock"))
        m.box("cobble", (0, 0.12, 0), (w + 0.5, 0.24, w + 0.5), bevel=0.03)
        stone_walls(m, w, w, 0.26, 1.8, seed=24, course=0.15, size=0.32)
        merlons(m, 0, 0, 2.06, w, w, size=0.16)
        m.box("stone", (0, 2.41, 0), (1.0, 0.7, 1.0), bevel=0.04)
        m.pyramid("slate", (0, 2.76, 0), 1.3, 1.3, 0.75)
        m.cyl("gold", (0, 3.48, 0), 0.09, 0.1, n=8, bevel=0.01)
        for i in range(5):
            a = i / 5 * 2 * math.pi
            m.cone("gold", (math.cos(a) * 0.09, 3.56, math.sin(a) * 0.09), 0.04, 0.12, n=6)
        for sx in (-1, 1):
            for sz in (-1, 1):
                round_tower(m, sx * w / 2, sz * w / 2, 0.36, 2.35, base=0.26, cap="slate", seed=30 + sx + sz * 2,
                            glass="glass")
        # Gate with a portcullis.
        m.box("stone_dark", (0, 0.64, w / 2 + 0.03), (0.66, 0.76, 0.08), bevel=0.02)
        m.cyl("stone_dark", (0, 1.02, w / 2 - 0.01), 0.33, 0.08, n=12, rot=(90, 0, 0), bevel=0.01)
        m.box("window", (0, 0.62, w / 2 + 0.06), (0.48, 0.72, 0.03), bevel=0.0)
        for x in (-0.16, -0.05, 0.05, 0.16):
            m.box("iron", (x, 0.64, w / 2 + 0.09), (0.025, 0.72, 0.025), bevel=0.004)
        for y in (0.66, 0.96):
            m.box("iron", (0, y, w / 2 + 0.09), (0.46, 0.025, 0.025), bevel=0.004)
        for x in (-0.55, 0.55):
            banner(m, x, 1.9, w / 2 + 0.03, h=0.8, w=0.26)
        banner(m, w / 2 + 0.03, 1.9, 0.0, facing="x", h=0.8, w=0.26)
        for z in (-0.5, 0.5):
            arch_window(m, w / 2 + 0.02, 1.0, z, facing="x")
        flag(m, 0, 0, 3.6, 0.6)
    m.join()
    return m


def farm():
    """A fenced wheat field with a scarecrow, a hay bale and a little shed."""
    rnd = random.Random(31)
    m = Model("farm")
    m.box("soil", (0, 0.03, 0), (1.8, 0.06, 1.8), bevel=0.03)
    for i in range(5):
        x = -0.62 + i * 0.27
        m.box("dirt_dark", (x, 0.07, 0.2), (0.18, 0.04, 1.2), bevel=0.02)
        for j in range(5):
            z = -0.3 + j * 0.25
            px, pz = x + rnd.uniform(-0.03, 0.03), z + rnd.uniform(-0.03, 0.03)
            # A sheaf: three leaning stalks with heavy heads.
            for k in range(3):
                a = k / 3 * 2 * math.pi + rnd.uniform(0, 1)
                lean = rnd.uniform(8, 16)
                h = rnd.uniform(0.22, 0.3)
                ox, oz = math.cos(a) * 0.03, math.sin(a) * 0.03
                m.cyl("wheat_dark", (px + ox, 0.08, pz + oz), 0.012, h, n=4, rot=(lean * math.sin(a), 0, -lean * math.cos(a)),
                      bevel=0.0)
                m.ball("wheat", (px + ox * 2.2, 0.08 + h, pz + oz * 2.2), 0.04, squash=(0.8, 1.6, 0.8), detail=1)
    fence(m, -0.86, 0.86, 0.86, 0.86, posts=7)
    fence(m, 0.86, 0.86, 0.86, -0.86, posts=7)
    fence(m, -0.86, -0.86, 0.86, -0.86, posts=7)
    fence(m, -0.86, 0.86, -0.86, 0.3, posts=3)
    # Scarecrow.
    m.cyl("darkwood", (0.0, 0.06, 0.1), 0.02, 0.62, n=6, bevel=0.0)
    m.box("darkwood", (0.0, 0.52, 0.1), (0.42, 0.03, 0.03), bevel=0.008)
    m.box("moss_dark", (0.0, 0.45, 0.1), (0.18, 0.2, 0.1), bevel=0.03)
    m.ball("wicker", (0.0, 0.67, 0.1), 0.08)
    m.cone("thatch_dark", (0.0, 0.72, 0.1), 0.13, 0.1, n=8)
    # A shed in the back corner and a hay bale.
    with m.at(-0.5, 0, -0.55):
        plank_walls(m, 0.6, 0.45, 0.06, 0.36)
        thatch_roof(m, (0, 0.42, 0), 0.6, 0.45, 0.28, overhang=0.08, bands=1)
        door(m, 0.1, 0.06, 0.23, w=0.18, h=0.28, step=False)
    m.cyl("wheat", (0.55, 0.14, -0.7), 0.13, 0.3, n=10, rot=(90, 0, 0), bevel=0.04)
    sack(m, 0.25, -0.7)
    m.join()
    return m


def lumber():
    """An open shed over stacked logs, a chopping block with an axe, a sawhorse and stumps."""
    m = Model("lumber")
    m.box("dirt", (0, 0.02, 0), (1.75, 0.04, 1.75), bevel=0.02)
    # The shed: four posts and a sloping plank roof.
    for x in (-0.65, 0.35):
        for z in (-0.7, 0.0):
            h = 0.85 if z < -0.3 else 0.7
            m.box("darkwood", (x, h / 2, z), (0.08, h, 0.08), bevel=0.02)
    m.box("wood", (-0.15, 0.82, -0.35), (1.25, 0.06, 0.95), rot=(9, 0, 0), bevel=0.02)
    for i in range(6):
        m.box("darkwood", (-0.72 + i * 0.23, 0.86, -0.35), (0.03, 0.02, 0.96), rot=(9, 0, 0), bevel=0.0)
    log_pile(m, -0.15, -0.38, length=0.9, along="x", rows=(5, 4, 3, 2), r=0.07)
    # Chopping block, axe, wood chips.
    m.cyl("trunk", (0.45, 0, 0.45), 0.15, 0.2, n=10, bevel=0.03)
    m.cyl("wood", (0.45, 0.2, 0.45), 0.13, 0.01, n=10, bevel=0.0)
    m.box("darkwood", (0.45, 0.32, 0.47), (0.03, 0.3, 0.03), rot=(25, 30, 0), bevel=0.008)
    m.box("steel", (0.45, 0.22, 0.43), (0.12, 0.07, 0.02), rot=(25, 30, 0), bevel=0.01)
    for i, (x, z) in enumerate([(0.2, 0.62), (0.68, 0.3), (0.7, 0.62), (0.3, 0.25)]):
        m.box("wood", (x, 0.05, z), (0.06, 0.02, 0.03), rot=(0, i * 47, 0), bevel=0.005)
    # Sawhorse with a log.
    with m.at(-0.45, 0, 0.5):
        for x in (-0.2, 0.2):
            for side in (-1, 1):
                m.box("darkwood", (x, 0.15, side * 0.05), (0.03, 0.32, 0.03), rot=(side * 18, 0, 0), bevel=0.006)
        m.box("darkwood", (0, 0.28, 0), (0.5, 0.04, 0.04), bevel=0.008)
        m.cyl("trunk", (-0.3, 0.36, 0), 0.06, 0.6, n=8, rot=(0, 0, 90), bevel=0.012)
    m.cyl("trunk", (0.75, 0, -0.65), 0.12, 0.12, n=9, bevel=0.03)
    m.cyl("wood", (0.75, 0.12, -0.65), 0.1, 0.01, n=9, bevel=0.0)
    banner(m, 0.39, 0.66, 0.05, h=0.3, w=0.16)
    m.join()
    return m


def quarry():
    """A rock face with cut steps, stacked blocks, a wooden crane and a cart."""
    m = Model("quarry")
    m.box("dirt", (0, 0.02, 0), (1.75, 0.04, 1.75), bevel=0.02)
    for i, (x, z, r, sq) in enumerate([(-0.4, -0.45, 0.5, 0.85), (0.25, -0.55, 0.42, 0.75), (-0.62, 0.15, 0.36, 0.7),
                                       (0.05, -0.15, 0.3, 0.6)]):
        m.rock("rock" if i % 2 else "rock_dark", (x, r * sq * 0.6, z), r, squash=(1, sq, 1), seed=40 + i)
    # Cut steps in the face, pale where stone was taken.
    m.box("stone", (-0.1, 0.36, -0.15), (0.5, 0.06, 0.4), bevel=0.02)
    m.box("stone", (-0.15, 0.2, 0.05), (0.55, 0.06, 0.35), bevel=0.02)
    # Stacked blocks ready to haul.
    for i, (x, y, z) in enumerate([(0.45, 0.08, 0.35), (0.65, 0.08, 0.35), (0.55, 0.24, 0.35), (0.45, 0.08, 0.6),
                                   (0.65, 0.08, 0.6)]):
        m.box("stone" if i % 2 else "cobble", (x, y, z), (0.19, 0.15, 0.22), bevel=0.025)
    # Crane: an A-frame, a boom and a block on a rope.
    with m.at(0.5, 0, -0.35):
        for side in (-1, 1):
            m.box("darkwood", (side * 0.1, 0.45, 0), (0.05, 0.92, 0.05), rot=(0, 0, side * -10), bevel=0.012)
        m.box("darkwood", (0, 0.9, 0.2), (0.05, 0.05, 0.75), rot=(-15, 0, 0), bevel=0.012)
        m.cyl("cloth", (0, 0.55, 0.52), 0.008, 0.42, n=4, bevel=0.0)
        m.box("stone", (0, 0.48, 0.52), (0.16, 0.13, 0.16), bevel=0.02)
        m.cyl("wood", (-0.08, 0.3, 0), 0.08, 0.16, n=10, rot=(0, 0, 90), bevel=0.02)
    # A cart.
    with m.at(-0.3, 0, 0.55):
        m.box("wood", (0, 0.22, 0), (0.42, 0.14, 0.3), bevel=0.02)
        for side in (-1, 1):
            m.cyl("darkwood", (side * 0.1, 0.11, 0.16), 0.11, 0.04, n=10, rot=(90, 0, 0), bevel=0.01)
            m.cyl("darkwood", (side * 0.1, 0.11, -0.2), 0.11, 0.04, n=10, rot=(90, 0, 0), bevel=0.01)
        m.rock("stone", (0, 0.32, 0), 0.1, seed=4)
    # A pick leaning on the rocks.
    m.box("darkwood", (-0.85, 0.2, 0.55), (0.03, 0.38, 0.03), rot=(0, 0, 18), bevel=0.006)
    m.box("steel", (-0.8, 0.37, 0.55), (0.22, 0.035, 0.035), rot=(0, 0, 18), bevel=0.01)
    m.join()
    return m


def library():
    """A stone hall of learning: tall arched windows, a slate roof and a reading tower with a violet cap."""
    m = Model("library")
    w, d = 1.35, 1.15
    stone_walls(m, w, d, 0.0, 1.05, seed=51, mats=("stone", "marble_dark"), course=0.15, size=0.3)
    m.box("marble", (0, 1.07, 0), (w + 0.08, 0.06, d + 0.08), bevel=0.02)
    m.prism("stone", (0, 1.1, 0), w - 0.02, d, 0.6, bevel=0.0)
    roof(m, "slate", (0, 1.1, 0), w, d, 0.65)
    round_tower(m, -0.55, -0.45, 0.32, 1.65, cap="purple", cap_h=0.7, seed=52, glass="glass")
    for x in (-0.3, 0.3):
        arch_window(m, x, 0.62, d / 2 + 0.01, h=0.42)
    arch_window(m, w / 2 + 0.01, 0.62, 0.15, facing="x", h=0.42)
    door(m, w / 2 + 0.01, 0.0, -0.3, facing="x", w=0.24, h=0.42)
    # A lectern with an open book, and a stack of books.
    with m.at(0.15, 0, d / 2 + 0.3):
        m.cyl("darkwood", (0, 0, 0), 0.03, 0.28, n=6, bevel=0.0)
        m.box("darkwood", (0, 0.3, 0), (0.22, 0.03, 0.16), rot=(-25, 0, 0), bevel=0.008)
        m.box("white", (0, 0.32, 0), (0.24, 0.02, 0.17), rot=(-25, 0, 0), bevel=0.006)
    for i, c in enumerate(["book", "moss_dark", "tile_dark"]):
        m.box(c, (-0.45, 0.04 + i * 0.06, d / 2 + 0.25), (0.18, 0.055, 0.13), rot=(0, i * 17, 0), bevel=0.012)
    banner(m, w / 2 + 0.02, 1.0, 0.42, facing="x", cloth="book", h=0.36, w=0.16)
    m.join()
    return m


def barracks():
    """The workshop where the village makes its troops: a timber shop, a glowing kiln and a wicker frame."""
    m = Model("barracks")
    w, d = 1.15, 0.95
    with m.at(-0.2, 0, -0.25):
        stone_walls(m, w, d, 0.0, 0.3, seed=61, size=0.24, course=0.12)
        timber_walls(m, w, d, 0.3, 0.62, wall="wood")
        m.prism("wood", (0, 0.92, 0), w - 0.02, d, 0.45, bevel=0.0)
        roof(m, "tile", (0, 0.92, 0), w, d, 0.5)
        door(m, 0.2, 0.3, d / 2 + 0.01, w=0.3, h=0.46, step=False)
        window(m, -0.25, 0.65, d / 2 + 0.01)
        window(m, w / 2 + 0.01, 0.65, 0.0, facing="x")
        m.box("stone_dark", (0.2, 0.15, d / 2 + 0.12), (0.4, 0.3, 0.2), bevel=0.03)
    # The kiln: a beehive dome of stone with a glowing mouth.
    with m.at(0.58, 0, 0.2):
        m.ball("clay_dark", (0, 0.2, 0), 0.34, squash=(1, 1.15, 1))
        for i in range(3):
            m.cyl("stone_dark", (0, 0.02 + i * 0.14, 0), 0.35 - i * 0.04, 0.04, n=14, bevel=0.0)
        m.box("clay_dark", (0.0, 0.14, 0.26), (0.24, 0.28, 0.2), bevel=0.04)
        m.box("amber", (0.0, 0.13, 0.35), (0.14, 0.16, 0.04), bevel=0.02)
        m.cyl("clay_dark", (0, 0.55, 0), 0.07, 0.22, n=8, bevel=0.02)
        m.ball("amber", (0, 0.8, 0), 0.05)
    # A half-made wicker figure on its frame, and clay to work.
    with m.at(-0.45, 0, 0.6):
        m.box("darkwood", (0, 0.3, -0.06), (0.04, 0.6, 0.04), bevel=0.01)
        for y in range(5):
            m.cyl("wicker" if y % 2 else "wicker_dark", (0, 0.1 + y * 0.07, 0), 0.11 - abs(y - 2) * 0.015, 0.06, n=10,
                  bevel=0.015)
        m.ball("wicker", (0, 0.5, 0), 0.08)
    m.rock("clay", (0.1, 0.08, 0.72), 0.12, squash=(1.2, 0.6, 1), seed=62)
    m.rock("clay_light", (0.27, 0.06, 0.65), 0.08, squash=(1.2, 0.6, 1), seed=63)
    banner(m, 0.37, 0.88, 0.0, facing="x", h=0.36, w=0.18)
    m.join()
    return m


def tower():
    """A watch tower on one tile: a tapering stone shaft, a timber lookout, a pointed roof."""
    m = Model("tower")
    m.cyl("stone_dark", (0, 0, 0), 0.42, 0.18, n=12, bevel=0.03)
    m.cyl("stone", (0, 0.18, 0), 0.36, 1.2, n=12, r_top=0.3, bevel=0.03)
    for y in (0.5, 0.9):
        m.cyl("stone_dark", (0, y, 0), 0.345 - (y - 0.18) * 0.05, 0.04, n=12, bevel=0.0)
    door(m, 0.0, 0.18, 0.34, w=0.18, h=0.3, step=False)
    # Lookout: a plank floor on brackets, a railing, corner posts and a roof.
    m.cyl("wood", (0, 1.38, 0), 0.44, 0.07, n=8, bevel=0.02)
    for i in range(8):
        a = i / 8 * 2 * math.pi + math.pi / 8
        m.box("darkwood", (math.cos(a) * 0.32, 1.3, math.sin(a) * 0.32), (0.05, 0.14, 0.05), bevel=0.01)
    for i in range(16):
        a = i / 16 * 2 * math.pi
        m.box("wood", (math.cos(a) * 0.4, 1.53, math.sin(a) * 0.4), (0.06, 0.24, 0.06), rot=(0, -math.degrees(a), 0),
              bevel=0.012)
    m.cyl("darkwood", (0, 1.64, 0), 0.42, 0.04, n=16, bevel=0.0)
    for i in range(4):
        a = i / 4 * 2 * math.pi + math.pi / 4
        m.box("darkwood", (math.cos(a) * 0.38, 1.75, math.sin(a) * 0.38), (0.05, 0.6, 0.05), bevel=0.012)
    m.cyl("tile_dark", (0, 2.02, 0), 0.52, 0.05, n=8, bevel=0.015)
    m.cone("tile", (0, 2.05, 0), 0.52, 0.72, n=8)
    m.ball("amber", (0, 1.55, 0), 0.08)
    flag(m, 0, 0, 2.7, 0.35)
    m.join()
    return m


def forge():
    """A stone smithy: an open front under a slate roof, an anvil, a glowing hearth and a tall chimney."""
    m = Model("forge")
    w, d = 1.35, 1.1
    with m.at(0, 0, -0.15):
        stone_walls(m, w, d * 0.7, 0.0, 0.75, seed=71)
        m.prism("stone", (0, 0.75, 0), w - 0.02, d * 0.7, 0.4, bevel=0.0)
        roof(m, "slate", (0, 0.75, 0), w, d * 0.7, 0.45)
        window(m, w / 2 + 0.01, 0.45, 0.0, facing="x", shutters=None)
    # The open front: posts and a lean-to roof over the hearth.
    for x in (-0.6, 0.6):
        m.box("darkwood", (x, 0.35, 0.55), (0.08, 0.7, 0.08), bevel=0.02)
    m.box("slate", (0, 0.72, 0.38), (1.35, 0.06, 0.48), rot=(-14, 0, 0), bevel=0.02)
    m.box("slate_dark", (0, 0.66, 0.6), (1.38, 0.05, 0.06), bevel=0.01)
    # Hearth against the wall, glowing.
    m.box("stone_dark", (-0.3, 0.2, 0.3), (0.5, 0.4, 0.32), bevel=0.04)
    m.box("fire", (-0.3, 0.42, 0.3), (0.36, 0.06, 0.22), bevel=0.02)
    m.ball("ember", (-0.3, 0.45, 0.3), 0.1, squash=(1.4, 0.6, 1))
    chimney(m, -0.45, 0.75, -0.3, 1.0, seed=72, glow=True)
    # Anvil on a stump, a water trough, tools.
    m.cyl("trunk", (0.25, 0, 0.42), 0.1, 0.2, n=8, bevel=0.02)
    m.box("iron", (0.25, 0.25, 0.42), (0.24, 0.1, 0.1), bevel=0.02)
    m.box("iron", (0.25, 0.32, 0.42), (0.3, 0.06, 0.12), bevel=0.02)
    m.cone("iron", (0.4, 0.32, 0.42), 0.05, 0.12, n=6, rot=(0, 0, 90))
    m.box("wood", (0.55, 0.1, 0.7), (0.4, 0.2, 0.2), bevel=0.02)
    m.box("water", (0.55, 0.19, 0.7), (0.34, 0.02, 0.14), bevel=0.0)
    m.box("darkwood", (0.62, 0.3, 0.42), (0.03, 0.26, 0.03), rot=(0, 0, 12), bevel=0.006)
    m.box("iron", (0.6, 0.43, 0.42), (0.1, 0.05, 0.05), rot=(0, 0, 12), bevel=0.01)
    m.join()
    return m


def watermill():
    """A mill house with a thatch roof, a big water wheel turned by a stream, and flour sacks."""
    m = Model("watermill")
    w, d = 1.05, 1.0
    with m.at(-0.3, 0, 0):
        stone_walls(m, w, d, 0.0, 0.3, seed=81, size=0.24, course=0.12)
        timber_walls(m, w, d, 0.3, 0.55)
        m.prism("plaster_shade", (0, 0.85, 0), w - 0.02, d, 0.48, bevel=0.0)
        thatch_roof(m, (0, 0.85, 0), w, d, 0.52)
        door(m, -0.15, 0.0, d / 2 + 0.01, h=0.4)
        window(m, 0.22, 0.6, d / 2 + 0.01)
    # The stream along +x, in a stone channel.
    m.box("stone_dark", (0.6, 0.06, 0), (0.48, 0.12, 1.8), bevel=0.02)
    m.box("water", (0.6, 0.1, 0), (0.36, 0.04, 1.8), bevel=0.0)
    for z in (-0.5, 0.1, 0.6):
        m.box("water_light", (0.6, 0.125, z), (0.2, 0.01, 0.05), bevel=0.0)
    # The wheel: rim, spokes and paddles, on an axle into the house.
    with m.at(0.6, 0.55, 0.0):
        m.cyl("darkwood", (-0.25, 0, 0), 0.05, 0.4, n=8, rot=(0, 0, 90), bevel=0.01)
        for side in (-0.07, 0.07):
            m.cyl("wood", (side - 0.025, 0, 0), 0.48, 0.05, n=16, rot=(0, 0, 90), bevel=0.012)
            m.cyl("plaster", (side - 0.03, 0, 0), 0.4, 0.06, n=16, rot=(0, 0, 90), bevel=0.0)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box("darkwood", (0, math.sin(a) * 0.22, math.cos(a) * 0.22), (0.04, 0.04, 0.44),
                  rot=(math.degrees(a), 0, 0), bevel=0.008)
            m.box("wood", (0, math.sin(a) * 0.46, math.cos(a) * 0.46), (0.2, 0.06, 0.12),
                  rot=(math.degrees(a), 0, 0), bevel=0.012)
        m.cyl("darkwood", (-0.05, 0, 0), 0.08, 0.1, n=8, rot=(0, 0, 90), bevel=0.02)
    sack(m, -0.1, 0.72)
    sack(m, 0.08, 0.75)
    sack(m, -0.02, 0.62, y=0.12)
    m.join()
    return m


def wonder():
    """The work of a lifetime: a stepped plinth, a ring of columns, a gold dome and the hearth flame on top."""
    m = Model("wonder")
    for i, (s, h) in enumerate([(2.75, 0.14), (2.45, 0.14), (2.15, 0.14)]):
        m.box("marble_dark" if i % 2 == 0 else "marble", (0, i * 0.14 + h / 2, 0), (s, h, s), bevel=0.03)
    base = 0.42
    m.cyl("marble", (0, base, 0), 0.95, 0.08, n=24, bevel=0.02)
    for i in range(10):
        a = i / 10 * 2 * math.pi
        x, z = math.cos(a) * 0.82, math.sin(a) * 0.82
        m.cyl("marble_dark", (x, base + 0.08, z), 0.1, 0.06, n=8, bevel=0.01)
        m.cyl("marble", (x, base + 0.14, z), 0.075, 1.0, n=10, bevel=0.0)
        m.cyl("marble_dark", (x, base + 1.14, z), 0.1, 0.06, n=8, bevel=0.01)
    m.cyl("marble", (0, base + 0.08, 0), 0.55, 1.12, n=20, bevel=0.0)
    for i in range(4):
        a = i / 4 * 2 * math.pi + math.pi / 4
        m.box("amber", (math.cos(a) * 0.54, base + 0.55, math.sin(a) * 0.54), (0.12, 0.4, 0.12),
              rot=(0, -math.degrees(a), 0), bevel=0.02)
    m.cyl("gold_dark", (0, base + 1.2, 0), 1.0, 0.1, n=24, bevel=0.03)
    m.ball("gold", (0, base + 1.3, 0), 0.78, squash=(1, 0.75, 1), detail=3)
    m.cyl("gold_dark", (0, base + 1.85, 0), 0.16, 0.18, n=10, bevel=0.03)
    # The hearth flame: an amber crystal held in gold prongs.
    m.ball("amber", (0, base + 2.2, 0), 0.2, squash=(0.8, 1.5, 0.8), detail=1, smooth=False)
    for i in range(4):
        a = i / 4 * 2 * math.pi
        m.box("gold", (math.cos(a) * 0.14, base + 2.07, math.sin(a) * 0.14), (0.04, 0.26, 0.04),
              rot=(0, -math.degrees(a), 18), bevel=0.01)
    # Steps up the front and banners at the corners.
    m.box("marble", (0, 0.07, 1.42), (0.7, 0.14, 0.2), bevel=0.02)
    for x, z in [(-1.2, 1.2), (1.2, 1.2), (1.2, -1.2)]:
        m.cyl("marble_dark", (x, 0.42, z), 0.08, 0.1, n=8, bevel=0.02)
        flag(m, x, z, 0.5, 1.4)
    m.join()
    return m
