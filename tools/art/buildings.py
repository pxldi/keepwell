"""The village's buildings, built to docs/ART.md: each stands on a pad that fills its footprint,
grows with its level up to one cap shared by every building whatever its footprint, and every
part is thick enough to survive its ink outline. The village flies moss and gold; its glow is the amber of the hearth.
"""
import math
import sys
import random

from kit import Model, islands
from parts import (PAD, _rolls, arch_window, banner, barrel, chimney, crate, door, fence, flag, log_pile, pad, plank_walls,
                   roof, round_tower, sack, stone_walls, thatch_roof, tile_roof, timber_walls, torch, window)

EAVE = 0.82  # wall top of a building at its highest level
EAVE_BY_TIER = {1: 0.6, 2: 0.72, 3: 0.82}  # wall top for the lowest, middle and highest level
ROOF_BY_TIER = {1: 0.48, 2: 0.55, 3: 0.62}  # roof height over the wall top


def tier(level, top=3):
    """Where a level sits on the shared height scale: the highest level of any building is tier 3."""
    return level + 3 - top


def finial(m, x, y, z):
    """A gold ball on a short post: level 3 trim on a ridge or a cap."""
    m.cyl("gold_dark", (x, y, z), 0.035, 0.12, n=8, bevel=0.0)
    m.ball("gold", (x, y + 0.14, z), 0.06, detail=1)


def house(level):
    """A cottage that grows: a thatch hut, a stone-footed house with a tile roof, a two-floor house."""
    m = Model(f"house_{level}")
    pad(m, 2)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    if level == 1:
        w, d = 1.2, 0.98
        m.box("stone_dark", (0, PAD + 0.07, 0), (w + 0.08, 0.14, d + 0.08), bevel=0.04)
        timber_walls(m, w, d, PAD + 0.14, eave - PAD - 0.14)
        m.prism("plaster_shade", (0, eave, 0), w - 0.02, d, rh - 0.05, bevel=0.0)
        thatch_roof(m, (0, eave, 0), w, d, rh)
        door(m, -0.28, PAD, d / 2 + 0.05, h=0.36)
        window(m, 0.28, 0.42, d / 2 + 0.01, h=0.2)
        chimney(m, 0.36, eave + 0.1, -0.24, 0.62)
        with m.at(0, PAD, 0):
            barrel(m, -0.72, 0.6)
            log_pile(m, 0.6, 0.7, length=0.34, rows=(2, 1))
    elif level == 2:
        w, d = 1.3, 1.05
        stone_walls(m, w, d, PAD, 0.3, seed=12)
        timber_walls(m, w, d, PAD + 0.3, eave - PAD - 0.3)
        m.prism("plaster_shade", (0, eave, 0), w - 0.02, d, rh - 0.05, bevel=0.0)
        tile_roof(m, (0, eave, 0), w, d, rh)
        door(m, 0.3, PAD, d / 2 + 0.04, h=0.38, step=False)
        window(m, -0.3, 0.5, d / 2 + 0.01, box_flowers=True)
        window(m, w / 2 + 0.01, 0.5, 0.0, facing="x")
        chimney(m, -0.4, eave + 0.1, -0.28, 0.62)
        with m.at(0, PAD, 0):
            barrel(m, 0.7, 0.6)
    else:
        # Two floors: stone below, a jettied timber floor above, a tile roof with a gold finial.
        w, d = 1.36, 1.08
        stone_walls(m, w, d, PAD, 0.38, seed=13)
        timber_walls(m, w + 0.08, d + 0.08, PAD + 0.38, eave - PAD - 0.38)
        m.prism("plaster_shade", (0, eave, 0), w + 0.06, d + 0.08, rh - 0.05, bevel=0.0)
        tile_roof(m, (0, eave, 0), w + 0.06, d + 0.06, rh)
        door(m, 0.3, PAD, d / 2 + 0.03, h=0.34, step=False)
        window(m, -0.3, 0.3, d / 2 + 0.01, w=0.18, h=0.16, shutters=None)
        window(m, -0.3, 0.64, d / 2 + 0.06, box_flowers=True)
        window(m, 0.3, 0.64, d / 2 + 0.06)
        window(m, w / 2 + 0.06, 0.64, 0.0, facing="x")
        chimney(m, -0.42, 1.0, -0.3, 0.5)
        finial(m, 0.6, eave + rh + 0.05, 0)
        with m.at(0, PAD, 0):
            barrel(m, 0.68, 0.62)
            crate(m, 0.7, 0.2, rot=20)
    m.join()
    return m


# The Hearth's ring by level: radius of the ring's centre line, stones round it, courses of stone.
RING = {1: (0.5, 9, 1), 2: (0.68, 12, 2), 3: (0.86, 12, 2), 4: (1.0, 12, 3), 5: (1.0, 12, 4)}


def flame_mark(m, y):
    """An empty named flame where the game lights the Hearth's fire (godot/fire.gd)."""
    import bpy
    from kit import g2b
    ob = bpy.data.objects.new("flame", None)
    ob.location = g2b(0, y, 0)
    bpy.context.scene.collection.objects.link(ob)


def hall(level):
    """The Hearth: a fire on a ring of hearth stones, as on the app icon. The ring grows wider and
    taller with the level, rough stones at Spark, a double course at Kindling, dressed stone with a
    gold band at Ember, and at Flame a wider ring three courses high with eight gold-capped posts,
    which build.py turns to granite. Blaze (5) packs four thinner courses into the same height, raises
    the fire on a marble dais, sets violet braziers on taller posts, adds a marble gateway on the
    face the camera sees and hangs a second banner. The flame is not part of the model: the game draws it
    and it grows and turns from amber to gold to white, pale blue, then violet, with the level
    (docs/ART.md, docs/CONTENT.md)."""
    rnd = random.Random(30 + level)
    m = Model(f"hall_{level}")
    pad(m, 3)
    r, n, courses = RING[level]
    # The fire bed: dark ash with embers, and logs laid across it.
    bed = PAD + (0.22 if level >= 5 else 0.08 if level >= 3 else 0.0)
    if level >= 5:
        # A marble dais in two steps lifts the fire bed, so Blaze reads as grander without the flame.
        m.cyl("marble_dark", (0, PAD, 0), r - 0.1, 0.12, n=24, bevel=0.02)
        m.cyl("marble", (0, PAD + 0.12, 0), 0.58, 0.1, n=20, bevel=0.02)
        m.cyl("soil", (0, bed, 0), 0.46, 0.03, n=16, bevel=0.01)
    else:
        m.cyl("soil", (0, PAD, 0), r - 0.06, bed - PAD + 0.05, n=16, bevel=0.02)
    m.cyl("ember", (0, bed + 0.03, 0), 0.26, 0.04, n=12, bevel=0.0)
    logs = 2 if level == 1 else 3
    for i in range(logs):
        yaw = i * 180 / logs + 20
        # Two halves from the middle out, so the log is centred whichever way the turn goes.
        for half in (0, 180):
            m.cyl("trunk", (0, bed + 0.1, 0), 0.06 + 0.01 * level, 0.3 + 0.04 * level, n=8, rot=(90, yaw + half, 0), bevel=0.0)
    if level < 3:
        # Rough round stones, each a little different, packed round the bed.
        y = PAD
        for c in range(courses):
            k = n + c
            size = 0.15 + 0.04 * level - 0.02 * c
            for i in range(k):
                a = (i + 0.5 * c) / k * 2 * math.pi + rnd.uniform(-0.05, 0.05)
                rr = r - 0.03 * c
                m.rock("stone" if (i + c) % 3 else "stone_dark", (math.cos(a) * rr, y + size * 0.55, math.sin(a) * rr),
                       size, squash=(1.15, 0.8, 1.0), seed=rnd.randrange(999), rot=(0, -math.degrees(a), 0))
            y += size * 1.05
        top = y
    else:
        # Dressed stone: a plinth step, cut blocks in courses, a gold band and gold caps on four posts.
        m.cyl("stone_dark", (0, PAD, 0), r + 0.26, 0.08, n=16, bevel=0.03)
        y = PAD + 0.08
        # Blaze's four courses are thinner so the ring stays under HEARTH_TOP.
        ch = 0.12 if level >= 5 else 0.15
        for c in range(courses):
            k = 12
            for i in range(k):
                a = (i + 0.5 * (c % 2)) / k * 2 * math.pi
                m.box("stone" if (i + c) % 4 else "stone_dark", (math.cos(a) * r, y + ch / 2, math.sin(a) * r),
                      (0.17, ch - 0.01, 2 * math.pi * r / k * 0.95), rot=(0, -math.degrees(a), 0), bevel=0.03, seg=1)
            y += ch
        # The gold band: a coping of gold blocks round the rim.
        k = 16
        for i in range(k):
            a = (i + 0.5) / k * 2 * math.pi
            m.box("gold" if i % 2 else "gold_dark", (math.cos(a) * r, y + 0.035, math.sin(a) * r),
                  (0.2, 0.07, 2 * math.pi * r / k * 0.97), rot=(0, -math.degrees(a), 0), bevel=0.02, seg=1)
        top = y + 0.07
        posts = 8 if level >= 4 else 4
        for i in range(posts):
            a = (i + 0.5) / posts * 2 * math.pi
            x, z = math.cos(a) * (r + 0.27), math.sin(a) * (r + 0.27)
            if level >= 5:
                # Blaze lights taller posts: a gold bowl on each with a small violet fire.
                m.box("stone", (x, PAD + 0.25, z), (0.16, 0.5, 0.16), bevel=0.03)
                m.cyl("gold_dark", (x, PAD + 0.5, z), 0.07, 0.08, n=10, r_top=0.11, bevel=0.015)
                m.ball("blaze", (x, PAD + 0.6, z), 0.075, squash=(1, 0.8, 1), detail=1)
                m.cone("blaze_white", (x, PAD + 0.6, z), 0.04, 0.11, n=8)
            else:
                m.box("stone", (x, PAD + 0.2, z), (0.16, 0.4, 0.16), bevel=0.03)
                m.ball("gold", (x, PAD + 0.46, z), 0.08, detail=1)
        if level >= 5:
            # A marble gateway on the corner the camera faces, between two posts.
            a = math.pi / 4
            cx, cz, tx, tz = math.cos(a) * (r + 0.12), math.sin(a) * (r + 0.12), -math.sin(a), math.cos(a)
            for side in (-1, 1):
                px, pz = cx + tx * 0.27 * side, cz + tz * 0.27 * side
                m.box("marble_dark", (px, PAD + 0.03, pz), (0.2, 0.06, 0.2), rot=(0, -math.degrees(a), 0), bevel=0.02, seg=1)
                m.box("marble", (px, PAD + 0.33, pz), (0.13, 0.6, 0.13), rot=(0, -math.degrees(a), 0), bevel=0.03, seg=1)
            m.box("marble", (cx, PAD + 0.67, cz), (0.17, 0.08, 0.72), rot=(0, -math.degrees(a), 0), bevel=0.025, seg=1)
            m.box("gold", (cx, PAD + 0.68, cz), (0.19, 0.1, 0.12), rot=(0, -math.degrees(a), 0), bevel=0.02, seg=1)
        # Inside the stone band one banner more per level: Blaze hangs two on the faces the camera sees.
        for i in range(level - 3):
            a = math.pi / 2 * (1 - i)
            facing = "z" if i == 0 else "x"
            banner(m, math.cos(a) * (r + 0.1), top - 0.02, math.sin(a) * (r + 0.1), facing=facing, h=0.32, w=0.2)
    if level == 2:
        # A short pile of firewood beside the ring.
        log_pile(m, r + 0.45, r * 0.2 + 0.35, length=0.34, along="z", rows=(2, 1), r=0.05)
    m.join()
    flame_mark(m, bed + 0.12)
    return m


def farm(level):
    """A wheat field and a granary that grows with the farm; level 3 fences the field all round.
    Level 4 opens the stone band: a slate roof and one banner (the build turns timber to stone)."""
    m = Model(f"farm_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    rnd = random.Random(31)
    band, level = level, min(level, 3)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t] - 0.04
    with m.at(0, PAD, 0):
        rows = [(x, -0.68, 0.68) for x in (-0.66, -0.43, -0.2)] + [(x, 0.14, 0.68) for x in (0.04, 0.26, 0.47, 0.68)]
        for x, z0, z1 in rows:
            m.box("dirt_dark", (x, 0.02, (z0 + z1) / 2), (0.18, 0.04, z1 - z0 + 0.06), bevel=0.02)
            n = round((z1 - z0) / 0.22) + 1
            for j in range(n):
                z = z0 + j * (z1 - z0) / (n - 1)
                h = rnd.uniform(0.9, 1.1) * (0.8 + 0.1 * level)
                m.ball("wheat_dark", (x, 0.1, z), 0.08, squash=(1, 0.9, 1), detail=1)
                m.ball("wheat", (x + rnd.uniform(-0.02, 0.02), 0.2 * h, z), 0.085, squash=(0.9, 1.5 * h, 0.9), detail=1)
        fence(m, -0.79, 0.79, 0.79, 0.79, posts=6)
        fence(m, 0.79, 0.79, 0.79, 0.04, posts=4)
        if level == 3:
            fence(m, -0.79, 0.79, -0.79, -0.72, posts=7)
        if level >= 2:
            with m.at(-0.1, 0, 0.45):
                m.cyl("darkwood", (0, 0, 0), 0.035, 0.66, n=8, bevel=0.0)
                m.box("darkwood", (0, 0.52, 0), (0.44, 0.05, 0.05), bevel=0.015)
                m.box("moss_dark", (0, 0.44, 0), (0.2, 0.22, 0.12), bevel=0.04)
                m.ball("wicker", (0, 0.68, 0), 0.09, detail=1)
                m.cone("thatch_dark", (0, 0.74, 0), 0.15, 0.12, n=10)
        sack(m, 0.58, 0.0)
    with m.at(0.33, 0, -0.34):
        footing = 0.12 if level >= 2 else 0.0
        if footing:
            for sx in (-1, 1):
                for sz in (-1, 1):
                    m.box("stone_dark", (sx * 0.3, PAD + 0.06, sz * 0.26), (0.14, 0.12, 0.14), bevel=0.03)
        plank_walls(m, 0.78, 0.68, PAD + footing, eave - PAD - footing)
        if band >= 4:
            tile_roof(m, (0, eave, 0), 0.78, 0.68, rh, kind="slate", overhang=0.12)
            banner(m, 0.4, eave - 0.1, 0.05, facing="x", h=0.3, w=0.16)
        else:
            thatch_roof(m, (0, eave, 0), 0.78, 0.68, rh, overhang=0.12)
        door(m, 0.0, PAD + footing + 0.02, 0.36, w=0.26, h=min(0.36, eave - PAD - footing - 0.1), step=False)
        if level == 3:
            finial(m, 0, eave + rh + 0.04, 0)
    m.join()
    return m


def lumber(level):
    """An open shed over a log stack that grows, a chopping block, and a sawhorse from level 2.
    Level 4 opens the stone band: stone posts under a slate roof. The logs stay wood."""
    m = Model(f"lumber_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    band, level = level, min(level, 3)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    rows = {1: (4, 3, 2), 2: (5, 4, 3, 2), 3: (5, 4, 3, 2, 1)}[level]
    with m.at(0, PAD, 0):
        post = "stone_dark" if level == 3 else "darkwood"
        for x in (-0.62, 0.62):
            for z in (-0.66, 0.0):
                if level == 3:
                    m.box(post, (x, 0.07, z), (0.16, 0.14, 0.16), bevel=0.03)
                m.box("darkwood", (x, (eave - PAD) / 2, z), (0.1, eave - PAD, 0.1), bevel=0.025)
        m.box("darkwood", (0, eave - PAD - 0.05, 0.0), (1.34, 0.1, 0.1), bevel=0.025)
        log_pile(m, 0.0, -0.33, length=1.1, along="x", rows=rows, r=0.075)
        m.cyl("trunk", (0.45, 0, 0.45), 0.16, 0.22, n=12, bevel=0.035)
        m.cyl("cutwood", (0.45, 0.22, 0.45), 0.13, 0.02, n=12, bevel=0.0)
        m.box("darkwood", (0.42, 0.36, 0.47), (0.06, 0.34, 0.06), rot=(22, 30, 0), bevel=0.015)
        m.box("steel", (0.45, 0.25, 0.43), (0.16, 0.1, 0.05), rot=(22, 30, 0), bevel=0.015)
        if level >= 2:
            with m.at(-0.42, 0, 0.5):
                for x in (-0.2, 0.2):
                    for side in (-1, 1):
                        m.box("darkwood", (x, 0.15, side * 0.06), (0.06, 0.34, 0.06), rot=(side * 18, 0, 0),
                              bevel=0.015)
                m.box("darkwood", (0, 0.3, 0), (0.52, 0.07, 0.07), bevel=0.015)
                m.cyl("trunk", (-0.32, 0.41, 0), 0.075, 0.64, n=10, rot=(0, 0, 90), bevel=0.02)
        if level == 3:
            m.cyl("trunk", (0.72, 0, -0.02), 0.13, 0.14, n=10, bevel=0.035)
            m.cyl("cutwood", (0.72, 0.14, -0.02), 0.1, 0.02, n=10, bevel=0.0)
            banner(m, 0.68, eave - PAD - 0.1, 0.0, facing="x", h=0.3, w=0.16)
    roof, ridge = ("slate", "slate_dark") if band >= 4 else ("wood", "darkwood")
    m.prism(roof, (0, eave, -0.33), 1.44, 0.84, rh, overhang=0.1, thick=0.1, bevel=0.035)
    m.cyl(ridge, (-0.72, eave + rh, -0.33), 0.07, 1.44, n=10, rot=(0, 0, 90), bevel=0.02)
    m.join()
    return m


def quarry(level):
    """A rock face at the back with cut steps and stacked blocks; a crane from level 2, a cart at 3.
    Level 4 opens the stone band: dressed blocks and one banner on the crane."""
    m = Model(f"quarry_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    band, level = level, min(level, 3)
    s, v = {1: (0.76, 0.88), 2: (0.84, 1.07), 3: (0.9, 1.22)}[level]  # rock width and height by level
    with m.at(0, PAD, 0):
        # The rock face is the quarry's height: it grows with the level like a roof does.
        for i, (x, z, r, sq) in enumerate([(-0.34, -0.34, 0.52, 1.75), (0.26, -0.42, 0.44, 1.5),
                                           (-0.56, 0.18, 0.34, 0.85)]):
            m.rock("rock" if i % 2 else "rock_dark", (x, r * v * sq * 0.55, z), r * s, squash=(1, sq * v / s, 1),
                   seed=40 + i)
        m.box("stone", (-0.12, 0.42 * v, -0.06), (0.52, 0.08, 0.36), bevel=0.025)
        m.box("stone", (-0.16, 0.22 * v, 0.12), (0.56, 0.08, 0.32), bevel=0.025)
        blocks = [(0.42, 0.09, 0.36), (0.66, 0.09, 0.36), (0.42, 0.09, 0.62)]
        if level >= 2:
            blocks += [(0.66, 0.09, 0.62), (0.54, 0.27, 0.36)]
        if level == 3:
            blocks += [(0.54, 0.27, 0.62), (0.54, 0.45, 0.49)]
        for i, (x, y, z) in enumerate(blocks):
            m.box(("marble" if band >= 4 else "stone") if i % 2 else "cobble", (x, y, z), (0.21, 0.17, 0.23), bevel=0.03)
        if level >= 2:
            ch = {2: 0.95, 3: 1.2}[level]
            with m.at(0.52, 0, -0.32):
                for side in (-1, 1):
                    m.box("darkwood", (side * 0.12, ch / 2, 0), (0.07, ch, 0.07), rot=(0, 0, side * -9), bevel=0.02)
                m.box("darkwood", (0, ch - 0.04, 0.22), (0.07, 0.07, 0.78), rot=(-12, 0, 0), bevel=0.02)
                m.cyl("cloth", (0, ch - 0.54, 0.54), 0.03, 0.46, n=6, bevel=0.0)
                m.box("stone", (0, ch - 0.62, 0.54), (0.18, 0.15, 0.18), bevel=0.03)
                m.cyl("wood", (-0.1, 0.36, 0), 0.09, 0.2, n=10, rot=(0, 0, 90), bevel=0.025)
                if band >= 4:
                    banner(m, 0.0, ch - 0.12, 0.05, h=0.3, w=0.16)
        if level == 3:
            with m.at(-0.3, 0, 0.56):
                m.box("wood", (0, 0.24, 0), (0.44, 0.16, 0.32), bevel=0.03)
                for side in (-1, 1):
                    for zz in (0.17, -0.21):
                        m.cyl("darkwood", (side * 0.12, 0.12, zz), 0.12, 0.06, n=12, rot=(90, 0, 0), bevel=0.015)
                m.rock("stone", (0, 0.36, 0), 0.11, seed=4)
    m.join()
    return m


def library(level):
    """A stone hall of learning under a violet roof; a reading tower from level 2, gold trim at 3.
    Level 4 opens the stone band: the build turns its stone to granite, and the tower flies a banner."""
    m = Model(f"library_{level}")
    pad(m, 2)
    band, level = level, min(level, 3)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t] - 0.02
    w, d = 1.35, 1.1
    stone_walls(m, w, d, PAD, eave - PAD, seed=51, mats=("stone", "marble_dark"), course=0.17, size=0.28)
    m.prism("stone", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
    tile_roof(m, (0, eave, 0), w, d, rh, kind="purple")
    if level >= 2:
        th = {2: 0.8, 3: 1.0}[level]
        round_tower(m, -0.46, -0.36, 0.27, th, base=PAD, wall="marble", band="marble_dark", cap="purple", cap_h=0.46)
    wh = {1: 0.28, 2: 0.32, 3: 0.38}[level]
    for x in (-0.3, 0.3):
        arch_window(m, x, PAD + 0.12 + wh / 2 + 0.04, d / 2 + 0.01, h=wh)
    arch_window(m, w / 2 + 0.01, PAD + 0.12 + wh / 2 + 0.04, 0.15, facing="x", h=wh)
    door(m, w / 2 + 0.03, PAD, -0.3, facing="x", w=0.26, h=0.4, step=False)
    with m.at(0.15, PAD, d / 2 + 0.18):
        m.cyl("darkwood", (0, 0, 0), 0.04, 0.3, n=8, bevel=0.0)
        m.box("darkwood", (0, 0.32, 0), (0.24, 0.06, 0.18), rot=(-25, 0, 0), bevel=0.015)
        m.box("white", (0, 0.36, 0), (0.26, 0.04, 0.19), rot=(-25, 0, 0), bevel=0.012)
    for i, c in enumerate(["book", "moss_dark", "tile_dark"][:level]):
        m.box(c, (-0.45, PAD + 0.04 + i * 0.075, d / 2 + 0.17), (0.2, 0.07, 0.15), rot=(0, i * 17, 0), bevel=0.018)
    if level == 3:
        banner(m, w / 2 + 0.03, 0.78, 0.42, facing="x", cloth="book", h=0.34, w=0.18)
    if band >= 4:
        banner(m, -0.46, PAD + 0.62, -0.08, cloth="moss", h=0.28, w=0.16)
        m.box("gold_dark", (0, eave - 0.04, d / 2 + 0.02), (w + 0.04, 0.07, 0.06), bevel=0.02)
    m.join()
    return m


def barracks(level):
    """The workshop where the village wakes its troops: clay walls, a shingle roof and the amber kiln.
    Level 2 is taller, on a stone footing, with a taller kiln stack; level 3 is taller again, flies the
    village's banner and wears a gold finial."""
    m = Model(f"barracks_{level}")
    pad(m, 2)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    w, d = 1.1, 0.92
    with m.at(-0.15, 0, -0.19):
        foot = 0.14 if level >= 2 else 0.06
        m.box("stone_dark", (0, PAD + foot / 2, 0), (w + 0.08, foot, d + 0.08), bevel=0.03)
        timber_walls(m, w, d, PAD + foot, eave - PAD - foot, wall="clay", beam="darkwood")
        m.prism("clay_dark", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
        tile_roof(m, (0, eave, 0), w, d, rh, kind="shingle")
        door(m, 0.2, PAD + foot - 0.04, d / 2 + 0.05, w=0.3, h=0.42, step=False)
        window(m, -0.24, eave - 0.3, d / 2 + 0.01)
        window(m, w / 2 + 0.01, eave - 0.3, 0.0, facing="x")
    with m.at(0.46, PAD, 0.34):
        stack = {1: 0.26, 2: 0.36, 3: 0.46}[level]
        m.ball("clay_dark", (0, 0.18, 0), 0.34, squash=(1, 1.1, 1))
        m.cyl("stone_dark", (0, 0, 0), 0.37, 0.1, n=16, bevel=0.025)
        m.box("clay_dark", (0, 0.15, 0.26), (0.26, 0.3, 0.2), bevel=0.05)
        m.box("amber", (0, 0.14, 0.36), (0.15, 0.17, 0.04), bevel=0.02)
        m.cyl("clay_dark", (0, 0.45, 0), 0.08, stack, n=10, bevel=0.025)
        m.cyl("amber", (0, 0.45 + stack + 0.02, 0), 0.06, 0.03, n=10, bevel=0.0)
    with m.at(-0.5, PAD, 0.56):
        m.box("darkwood", (0, 0.32, -0.08), (0.06, 0.64, 0.06), bevel=0.015)
        for y in range(4):
            m.cyl("wicker" if y % 2 else "wicker_dark", (0, 0.08 + y * 0.09, 0), 0.12 - abs(y - 1.5) * 0.02, 0.08, n=10,
                  bevel=0.02)
        m.ball("wicker", (0, 0.52, 0), 0.09, detail=1)
    m.rock("clay", (0.02, PAD + 0.08, 0.7), 0.13, squash=(1.2, 0.6, 1), seed=62)
    if level >= 2:
        banner(m, w / 2 - 0.15 + 0.03, eave - 0.06, -0.19, facing="x", h=0.34, w=0.18)
    if level == 3:
        finial(m, -0.15, eave + rh + 0.04, -0.19)
    m.join()
    return m


def tower(level):
    """A watch tower on one tile under a slate-blue cap: a timber shaft, then stone, then stone with gold."""
    m = Model(f"tower_{level}")
    pad(m, 1)
    floor = {1: 0.5, 2: 0.68, 3: 0.86}[level]
    if level == 1:
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("darkwood", (sx * 0.2, (floor + PAD) / 2, sz * 0.2), (0.09, floor - PAD, 0.09), bevel=0.025)
        m.box("wood", (0, (floor + PAD) / 2 + 0.05, 0), (0.36, floor - PAD - 0.1, 0.36), bevel=0.03)
        door(m, 0.0, PAD, 0.19, w=0.16, h=0.26, step=False)
    else:
        wall = "stone" if level == 3 else "cobble"
        m.cyl("stone_dark", (0, PAD, 0), 0.33, 0.14, n=14, bevel=0.03)
        m.cyl(wall, (0, PAD, 0), 0.29, floor - PAD, n=14, r_top=0.25, bevel=0.03)
        m.cyl("stone_dark", (0, PAD + (floor - PAD) * 0.55, 0), 0.28, 0.07, n=14, bevel=0.015)
        door(m, 0.0, PAD + 0.1, 0.22, w=0.18, h=0.28, step=False)
    m.cyl("wood", (0, floor, 0), 0.33, 0.08, n=10, bevel=0.025)
    for i in range(6):
        a = i / 6 * 2 * math.pi + math.pi / 6
        m.box("darkwood", (math.cos(a) * 0.24, floor - 0.06, math.sin(a) * 0.24), (0.07, 0.14, 0.07), bevel=0.02)
    m.cyl("darkwood", (0, floor + 0.08, 0), 0.33, 0.14, n=10, bevel=0.025)
    m.ball("amber", (0, floor + 0.2, 0), 0.09, detail=1)
    for i in range(4):
        a = i / 4 * 2 * math.pi + math.pi / 4
        m.box("darkwood", (math.cos(a) * 0.27, floor + 0.24, math.sin(a) * 0.27), (0.07, 0.32, 0.07), bevel=0.02)
    m.cyl("slate_dark", (0, floor + 0.38, 0), 0.35, 0.06, n=10, bevel=0.02)
    m.cone("slate", (0, floor + 0.42, 0), 0.35, 0.28, n=10)
    if level == 3:
        finial(m, 0, floor + 0.68, 0)
        banner(m, 0.0, floor - 0.12, 0.27, h=0.3, w=0.16)
    else:
        flag(m, -0.05, 0, floor + 0.66, 0.2)
    m.join()
    return m


def airpost(level):
    """The air post on one tile: an open platform with a great crossbow tilted at the sky, for bats
    and other fliers. Timber at level 1, a stone base at 2, stone with gold and a banner at 3."""
    m = Model(f"airpost_{level}")
    pad(m, 1)
    floor = {1: 0.66, 2: 0.86, 3: 1.06}[level]
    if level == 1:
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("darkwood", (sx * 0.22, (floor + PAD) / 2, sz * 0.22), (0.08, floor - PAD, 0.08), bevel=0.02)
        for sz in (-1, 1):
            m.box("wood", (0, (floor + PAD) / 2, sz * 0.22), (0.5, 0.05, 0.04), rot=(0, 0, 50 * sz), bevel=0.01)
        m.box("wood", (0, floor * 0.45, 0), (0.44, 0.24, 0.44), bevel=0.03)
    else:
        wall = "stone" if level == 3 else "cobble"
        m.box("stone_dark", (0, PAD + 0.06, 0), (0.58, 0.12, 0.58), bevel=0.03)
        m.box(wall, (0, (floor + PAD) / 2 + 0.04, 0), (0.5, floor - PAD - 0.08, 0.5), bevel=0.03)
        door(m, 0.0, PAD + 0.1, 0.22, w=0.16, h=0.24, step=False)
    m.box("wood", (0, floor, 0), (0.6, 0.06, 0.6), bevel=0.02)
    for sx, sz in ((-1, -1), (-1, 1), (1, -1)):
        m.box("darkwood", (sx * 0.26, floor + 0.08, sz * 0.26), (0.06, 0.12, 0.06), bevel=0.015)
    # The crossbow on a turning post, aimed up towards the camera's side of the sky.
    with m.at(0, floor + 0.03, 0):
        m.cyl("darkwood", (0, 0, 0), 0.08, 0.14, n=10, bevel=0.015)
        m.cyl("bronze", (0, 0.14, 0), 0.09, 0.03, n=10, bevel=0.008)
        # The stock points out over the camera's corner, raised 25 degrees; the bow spans across its tip.
        m.box("darkwood", (0.05, 0.27, 0.05), (0.09, 0.08, 0.5), rot=(-25, 45, 0), bevel=0.018)
        m.box("bronze_dark", (-0.08, 0.22, -0.08), (0.11, 0.1, 0.1), rot=(-25, 45, 0), bevel=0.015)
        # The bow is kept short enough to stay inside the one tile's margin.
        m.box("wood", (0.12, 0.34, 0.12), (0.46, 0.06, 0.07), rot=(0, 45, 0), bevel=0.015)
        for sx in (1, -1):
            m.ball("bronze", (0.12 + sx * 0.155, 0.34, 0.12 - sx * 0.155), 0.035)
        m.cone("bronze", (0.2, 0.38, 0.2), 0.035, 0.1, rot=(-25, 45, 0))
    if level >= 2:
        torch(m, -0.26, floor + 0.04, 0.26, flame="ember")
    if level == 3:
        banner(m, 0.0, floor - 0.1, 0.27, h=0.26, w=0.14)
        finial(m, -0.26, floor + 0.16, -0.26)
    else:
        flag(m, -0.26, -0.26, floor + 0.1, 0.18)
    m.join()
    return m


def forge(level):
    """A stone smithy: a smoke-grey roof, an open front over a glowing hearth, an anvil and the ember
    chimney. Level 2 is taller and adds a water trough."""
    m = Model(f"forge_{level}")
    pad(m, 2)
    t = tier(level, 2)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t] - 0.08
    w, d = 1.35, 0.76
    with m.at(0, 0, -0.3):
        stone_walls(m, w, d, PAD, eave - PAD, seed=71, mats=("stone_dark", "rock_dark"))
        m.prism("stone_dark", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
        tile_roof(m, (0, eave, 0), w, d, rh, kind="smoke")
        window(m, w / 2 + 0.01, eave - 0.32, 0.0, facing="x", shutters=None)
    chimney(m, -0.45, eave + 0.08, -0.36, rh + 0.12, glow=True, mat="stone_dark", cap="rock_dark")
    front = eave - 0.12
    for x in (-0.6, 0.6):
        m.box("darkwood", (x, (front + PAD) / 2, 0.52), (0.1, front - PAD, 0.1), bevel=0.025)
    m.box("smoke", (0, front + 0.02, 0.3), (1.38, 0.08, 0.56), rot=(-14, 0, 0), bevel=0.03)
    m.box("smoke_dark", (0, front - 0.04, 0.56), (1.4, 0.07, 0.08), bevel=0.02)
    with m.at(0, PAD, 0):
        m.box("rock_dark", (-0.3, 0.2, 0.22), (0.52, 0.4, 0.34), bevel=0.05)
        m.box("fire", (-0.3, 0.41, 0.22), (0.38, 0.05, 0.24), bevel=0.02)
        m.ball("ember", (-0.3, 0.44, 0.22), 0.11, squash=(1.4, 0.6, 1), detail=1)
        m.cyl("trunk", (0.25, 0, 0.44), 0.11, 0.2, n=10, bevel=0.03)
        m.box("iron", (0.25, 0.25, 0.44), (0.24, 0.1, 0.12), bevel=0.025)
        m.box("iron", (0.25, 0.33, 0.44), (0.32, 0.07, 0.14), bevel=0.025)
        m.cone("iron", (0.41, 0.33, 0.44), 0.06, 0.13, n=8, rot=(0, 0, 90))
        if level == 2:
            m.box("wood", (0.6, 0.11, 0.72), (0.42, 0.22, 0.22), bevel=0.03)
            m.box("water", (0.6, 0.21, 0.72), (0.34, 0.02, 0.14), bevel=0.0)
    m.join()
    return m


def shrine(level):
    """The ember shrine: a bronze brazier of hearth fire out in the open on a stepped stone plinth, in
    front of a small tiled canopy over a rune altar, where embers are brewed into spells. The canopy
    stands at the back corner so the camera always sees the fire. Level 2 adds lanterns at the
    canopy's front posts; level 3 has stone posts, a gold finial and runestones at the corners."""
    m = Model(f"shrine_{level}")
    pad(m, 2)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    m.box("stone", (0, PAD + 0.05, 0), (1.32, 0.1, 1.32), bevel=0.03)
    m.box("stone_dark", (0, PAD + 0.14, 0), (1.04, 0.08, 1.04), bevel=0.025)
    base = PAD + 0.18
    post = "stone_dark" if level >= 3 else "darkwood"
    # The canopy over the back corner, away from the camera.
    cx, cz, half = -0.24, -0.24, 0.26
    for x in (cx - half, cx + half):
        for z in (cz - half, cz + half):
            m.box(post, (x, (eave + base) / 2, z), (0.09, eave - base, 0.09), bevel=0.025)
    m.box("beam", (cx, eave - 0.035, cz), (2 * half + 0.08, 0.07, 2 * half + 0.08), bevel=0.02)
    tile_roof(m, (cx, eave, cz), 2 * half + 0.04, 2 * half + 0.1, rh, kind="tile", overhang=0.08)
    m.box("stone", (cx, base + 0.1, cz), (0.3, 0.2, 0.3), bevel=0.02)
    m.box("runestone", (cx, base + 0.22, cz), (0.22, 0.04, 0.22), bevel=0.01)
    # The brazier: a bronze bowl on a short stem, full of the hearth's fire, at the front corner.
    bx, bz = 0.24, 0.24
    m.cyl("bronze_dark", (bx, base, bz), 0.07, 0.18, n=10, bevel=0.01)
    m.cyl("bronze", (bx, base + 0.18, bz), 0.2, 0.1, r_top=0.25, n=14, bevel=0.02)
    m.ball("fire", (bx, base + 0.3, bz), 0.17, squash=(1.2, 0.9, 1.2), detail=1)
    m.ball("ember", (bx + 0.05, base + 0.38, bz + 0.03), 0.08, detail=1)
    if level >= 2:
        for x, z in ((cx + half, cz - half), (cx - half, cz + half)):
            torch(m, x, eave - 0.32, z + 0.06, flame="ember")
    if level >= 3:
        for x in (-0.62, 0.62):
            for z in (-0.62, 0.62):
                m.box("runestone", (x, PAD + 0.13, z), (0.1, 0.22, 0.1), rot=(0, 30, 0), bevel=0.02)
        finial(m, cx, eave + rh + 0.02, cz)
    m.join()
    return m


def watermill():
    """A mill house with a thatch roof, a big wheel in a stone channel of blue water, and flour sacks."""
    m = Model("watermill")
    pad(m, 2)
    w, d = 0.94, 0.96
    with m.at(-0.22, 0, 0):
        stone_walls(m, w, d, PAD, 0.26, seed=81)
        timber_walls(m, w, d, PAD + 0.26, EAVE - PAD - 0.26)
        m.prism("plaster_shade", (0, EAVE, 0), w - 0.02, d, 0.54, bevel=0.0)
        thatch_roof(m, (0, EAVE, 0), w, d, 0.58)
        door(m, -0.15, PAD, d / 2 + 0.03, h=0.38)
        window(m, 0.22, 0.56, d / 2 + 0.01)
    with m.at(0.58, PAD, 0):
        m.box("stone_dark", (0, 0.07, 0), (0.46, 0.14, 1.64), bevel=0.03)
        m.box("water", (0, 0.12, 0), (0.32, 0.04, 1.64), bevel=0.0)
        for z in (-0.55, 0.15, 0.6):
            m.box("water_light", (0, 0.145, z), (0.2, 0.02, 0.07), bevel=0.0)
    # The wheel: two rims, spokes and paddles, on an axle into the house.
    with m.at(0.58, 0.62, 0.0):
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


# The heraldic flame of the Hearth and the flame icon, as an outline in units of its half-width
# (u) and height (v): a tall middle tongue and a shorter one on each side.
_TONGUES_RIGHT = [(0.0, 0.0), (0.4, 0.02), (0.72, 0.12), (0.92, 0.3), (0.97, 0.48), (0.9, 0.64),
                  (0.72, 0.86), (0.6, 0.66), (0.42, 0.54), (0.3, 0.66), (0.16, 0.82), (0.0, 1.0)]
TONGUES = _TONGUES_RIGHT[:-1] + [(-u, v) for u, v in reversed(_TONGUES_RIGHT[1:])]


def _slab(m, mat, pts, at, depth, rot):
    """A flat plate cut to the outline pts (x, y pairs), depth thick, placed like any part."""
    import bmesh
    from kit import _place, g2b
    bm = bmesh.new()
    face = bm.faces.new([bm.verts.new(g2b(x, y, 0)) for x, y in pts])
    top = bmesh.ops.extrude_face_region(bm, geom=[face])["geom"]
    bmesh.ops.translate(bm, vec=g2b(0, 0, depth), verts=[v for v in top if isinstance(v, bmesh.types.BMVert)])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _place(bm, m._o(at), rot)
    return m._add("flame", bm, mat, smooth_angle=1)


def lantern_flame(m, y, w, h, facing=45, tilt=30):
    """The heraldic three-tongue flame standing at height y, w wide and h tall: an ink rim, amber,
    gold and a white core, layered towards the viewer. It is flat and turned to face the game
    camera (game angle facing, looking down by tilt), so it reads like the flame icon."""
    def shape(sx, sy, lift=0.0):
        return [(u * w / 2 * sx, lift + v * h * sy) for u, v in TONGUES]
    rot = (-tilt, 90 - facing, 0)
    layers = [("ink", shape(1.1, 1.06, -0.012), -0.012), ("hearth_amber", shape(1, 1), 0.0),
              ("hearth_gold", shape(0.68, 0.74, 0.012), 0.012), ("hearth_white", shape(0.36, 0.44, 0.02), 0.024)]
    for mat, pts, dz in layers:
        _slab(m, mat, pts, (0, y, 0), 0.01, rot)
        m.parts[-1].location += _toward(facing, tilt) * dz  # each layer a little nearer the camera


def _toward(facing, tilt):
    """A unit vector in Blender axes from the lantern towards the camera."""
    from kit import g2b
    f, t = math.radians(facing), math.radians(tilt)
    return g2b(math.cos(t) * math.cos(f), math.sin(t), math.cos(t) * math.sin(f))


def lantern():
    """A square bronze lantern with the hearth's flame inside: the app icon, and a prop for the
    Hearth. From the bottom: base plate, bottom collar, the glass box, top collar, a lipped pyramid
    roof, a knob and the hanging ring. Four corner posts and one thin bar per face run from collar to
    collar and sink into both, and every metal part is fused into one solid, which the build checks.
    A corner post faces the camera, so two faces show equally and the roof reads from its corner."""
    m = Model("lantern")
    F = 0  # game angle of a face normal; the camera looks from 45, at the corner post
    half, post, bar = 0.2, 0.065, 0.026  # glass half-width, post and bar thickness
    yb, y0, y1 = 0.05, 0.13, 0.72  # top of the base plate, bottom and top of the glass
    collar = 0.085

    def polar(deg, r):
        a = math.radians(deg)
        return r * math.cos(a), r * math.sin(a)

    sq = (0, -F, 0)  # turns a box so its faces point at F + 90k
    metal = [
        m.box("bronze_dark", (0, yb / 2, 0), (2 * half + 0.13, yb, 2 * half + 0.13), rot=sq, bevel=0.015),
        m.box("brass", (0, y0 - collar / 2 + 0.005, 0), (2 * half + 0.1, collar, 2 * half + 0.1), rot=sq, bevel=0.02),
        m.box("brass", (0, y1 + collar / 2 - 0.005, 0), (2 * half + 0.1, collar, 2 * half + 0.1), rot=sq, bevel=0.02),
    ]
    sink = post  # how far each post and bar runs into each collar
    h = y1 - y0 + 2 * sink
    for k in range(4):
        x, z = polar(F + 45 + 90 * k, half * math.sqrt(2))
        metal.append(m.box("smoke_dark", (x, (y0 + y1) / 2, z), (post, h, post), rot=sq, bevel=0.012))
        x, z = polar(F + 90 * k, half)
        metal.append(m.box("smoke_dark", (x, (y0 + y1) / 2, z), (bar, h, bar), rot=sq, bevel=0.008))
    ytop = y1 + collar - 0.005
    metal.append(m.box("bronze_dark", (0, ytop + 0.015, 0), (2 * half + 0.1, 0.035, 2 * half + 0.1), rot=sq, bevel=0.012))
    roof_h = 0.3
    metal.append(m.cone("bronze_dark", (0, ytop + 0.025, 0), (half + 0.0) * math.sqrt(2), roof_h, n=4, rot=(0, -(F + 45), 0)))
    # Brass ribs down the four hips, so the pyramid reads as one from the front.
    rc = half * math.sqrt(2)
    for k in range(4):
        x, z = polar(F + 45 + 90 * k, rc)
        # The ends stop short of the corner and the apex: four struts meeting in one point
        # leave the exact boolean with a degenerate case it drops geometry on.
        lo, hi = 0.04, 0.86
        metal.append(m.strut("brass", (x * (1 - lo), ytop + 0.025 + roof_h * lo, z * (1 - lo)),
                             (x * (1 - hi), ytop + 0.025 + roof_h * hi, z * (1 - hi)), 0.032))
    yk = ytop + 0.025 + roof_h - 0.01
    metal.append(m.ball("brass", (0, yk, 0), 0.05, detail=2))
    ring_r, tube = 0.068, 0.028
    metal.append(m.ring("brass", (0, yk + 0.05 + ring_r + tube - 0.035, 0), ring_r, tube, rot=(0, 45, 0)))
    frame = m.fuse(metal, "frame")
    n = islands(frame)
    print(f"lantern frame islands: {n}")
    if n > 1:
        sys.exit(f"lantern frame falls into {n} pieces; every metal part must overlap the next")

    # Dark panes on the two back faces, so the flame is the brightest thing inside.
    for k in (2, 3):
        a = F + 90 * k
        x, z = polar(a, half - 0.01)
        m.box("leather_dark", (x, (y0 + y1) / 2, z), (2 * half - 0.02, y1 - y0, 0.015), rot=(0, -(a + 90), 0), bevel=0.0)
    # A dark floor inside the glass, so the bottom collar shows only as a ledge round the posts.
    m.box("leather_dark", (0, y0 + 0.01, 0), (2 * half - 0.01, 0.012, 2 * half - 0.01), rot=sq, bevel=0.0)
    # The flame stands in the middle of the box, where it can be widest. Looking down, the top
    # collar's front corner hides its very tip, which leaves the three tongues showing.
    lantern_flame(m, y0 + 0.01, 0.54, y1 - y0 - 0.12)
    m.join()
    return m


# Wall top and roof height of the camp's pavilion by level; the roof's slopes carry its main mass.
CAMP_EAVE = {1: 0.8, 2: 0.96, 3: 1.14}
CAMP_ROOF = {1: 0.38, 2: 0.42, 3: 0.44}


def camp(level):
    """An army camp, three tiles wide. A striped pavilion stands in the far corner and the rest is an
    open yard round a fire pit, where the troops wander (core/Camps.kt keeps them in it). Level 2
    puts the pavilion on a stone footing behind a short palisade; level 3 adds gold trim and banners."""
    m = Model(f"camp_{level}")
    pad(m, 3, mat="dirt")
    eave, rh = CAMP_EAVE[level], CAMP_ROOF[level]
    w, d = 0.96, 0.84
    px, pz = -0.68, -0.72
    with m.at(px, 0, pz):
        foot = 0.12 if level >= 2 else 0.0
        if foot:
            m.box("stone_dark", (0, PAD + foot / 2, 0), (w + 0.1, foot, d + 0.1), bevel=0.03)
        # Canvas walls with a post at each corner, open at the front.
        m.box("cloth", (0, PAD + foot + (eave - PAD - foot) / 2, 0), (w, eave - PAD - foot, d), bevel=0.04)
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.box("darkwood", (sx * (w / 2 - 0.02), PAD + foot + (eave - PAD - foot) / 2, sz * (d / 2 - 0.02)),
                      (0.07, eave - PAD - foot, 0.07), bevel=0.02)
        # The entrance: a dark opening with its two flaps tied back.
        dh = min(0.5, eave - PAD - foot - 0.08)
        m.box("window", (0.1, PAD + foot + dh / 2, d / 2 + 0.01), (0.3, dh, 0.04), bevel=0.012)
        for sx in (-1, 1):
            m.box("moss", (0.1 + sx * 0.2, PAD + foot + dh / 2, d / 2 + 0.04), (0.1, dh, 0.06), rot=(0, 0, sx * 6), bevel=0.02)
        m.prism("cloth", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
        length = w + 0.24
        m.prism("cloth", (0, eave, 0), length, d, rh, overhang=0.13, thick=0.09, bevel=0.035)
        # Moss stripes down both slopes and a moss ridge: the camp's signature.
        _rolls(m, "moss", (0, eave, 0), length, d, rh, 0.13, 2, 0.04, 0.045)
        m.cyl("moss_dark", (-length / 2, eave + rh, 0), 0.07, length, n=10, rot=(0, 0, 90), bevel=0.02)
        if level == 3:
            finial(m, 0, eave + rh + 0.05, 0)
            banner(m, w / 2 + 0.02, eave - 0.05, 0.0, facing="x", h=0.34, w=0.18)
        else:
            flag(m, 0.0, 0.0, eave + rh, 0.22)
    # The fire pit the troops gather round, a ring of stones with logs and flame.
    fx, fz = 0.25, 0.25
    for i in range(7):
        a = i / 7 * 2 * math.pi
        m.rock("stone_dark" if i % 2 else "stone", (fx + math.cos(a) * 0.2, PAD + 0.04, fz + math.sin(a) * 0.2), 0.07,
               squash=(1, 0.6, 1), seed=80 + i)
    for a in (20, 110):
        m.cyl("darkwood", (fx, PAD + 0.05, fz), 0.035, 0.3, n=8, rot=(0, a, 90), bevel=0.01)
    m.ball("fire", (fx, PAD + 0.13, fz), 0.09, squash=(1, 1.5, 1), detail=2)
    m.ball("ember", (fx, PAD + 0.2, fz), 0.045, squash=(1, 1.6, 1), detail=1)
    # A spear rack and bedrolls on the side edges, clear of the yard.
    with m.at(1.12, PAD, -0.78):
        m.box("darkwood", (0, 0.06, 0), (0.08, 0.12, 0.5), bevel=0.02)
        for i in range(3 if level == 1 else 4):
            z = -0.18 + i * (0.36 / (2 if level == 1 else 3))
            m.cyl("wood", (0, 0.0, z), 0.032, 0.62, n=6, bevel=0.0)
            m.cone("steel" if level >= 2 else "iron", (0, 0.62, z), 0.05, 0.12, n=6)
    for i, (x, z) in enumerate(((-1.05, 0.5), (-1.05, 1.0)) if level >= 2 else ((-1.05, 0.7),)):
        m.box("leather", (x, PAD + 0.05, z), (0.36, 0.1, 0.22), bevel=0.04)
        m.cyl("cloth", (x - 0.12, PAD + 0.09, z), 0.07, 0.24, n=10, rot=(90, 0, 0), bevel=0.02)
    if level >= 2:
        # A short palisade along the two far edges, behind the pavilion.
        for i in range(5):
            m.cyl("wood", (-1.25 + i * 0.3, PAD, -1.25), 0.05, 0.46 + (i % 2) * 0.06, n=7, bevel=0.012)
            m.cyl("wood", (-1.25, PAD, -0.95 + i * 0.3), 0.05, 0.46 + ((i + 1) % 2) * 0.06, n=7, bevel=0.012)
    if level == 3:
        m.box("gold_dark", (1.12, PAD + 0.13, -0.78), (0.1, 0.03, 0.52), bevel=0.01)
        barrel(m, 1.08, 1.05, y=PAD)
        crate(m, 0.7, 1.12, y=PAD, rot=15)
    elif level == 2:
        barrel(m, 1.08, 1.05, y=PAD)
    m.join()
    return m


def mortar():
    """The ember mortar, two tiles, built in the stone band it opens in: a round granite drum, a fat
    iron mortar tilted at the sky with embers glowing in its mouth, a stack of ember shot beside it
    and one moss banner. It has one level, so it stands at the full cap like a raider site."""
    m = Model("mortar")
    pad(m, 2)
    with m.at(0, PAD, 0):
        m.cyl("stone_dark", (0, 0, 0), 0.66, 0.14, n=16, bevel=0.04)
        m.cyl("stone", (0, 0.14, 0), 0.6, 0.36, n=16, r_top=0.56, bevel=0.05)
        m.cyl("stone_dark", (0, 0.5, 0), 0.6, 0.08, n=16, bevel=0.025)
        # Four big quoins round the drum, not a field of stones.
        for i in range(4):
            a = i / 4 * 2 * math.pi + math.pi / 4
            m.box("stone_dark", (math.cos(a) * 0.55, 0.3, math.sin(a) * 0.55), (0.16, 0.24, 0.16), rot=(0, -math.degrees(a), 0), bevel=0.03)
        # The cradle and the barrel, tipped 40 degrees towards the +x, +z corner the camera sees.
        tilt = (40, 45, 0)
        ax = (math.sin(math.radians(40)) * math.sqrt(0.5), math.cos(math.radians(40)), math.sin(math.radians(40)) * math.sqrt(0.5))
        with m.at(0, 0.58, 0):
            for sx in (-1, 1):
                m.box("iron", (sx * 0.2, 0.12, -sx * 0.2), (0.08, 0.3, 0.3), rot=(0, 45, 0), bevel=0.02)
            m.cyl("iron", (-0.08, 0.0, -0.08), 0.24, 0.6, n=14, rot=tilt, r_top=0.29, bevel=0.04)
            m.cyl("gold_dark", tuple(-0.08 + 0.25 * a if i != 1 else 0.25 * a for i, a in enumerate(ax)), 0.27, 0.07, n=14, rot=tilt, bevel=0.015)
            mouth = tuple((-0.08 if i != 1 else 0.0) + 0.6 * a for i, a in enumerate(ax))
            m.cyl("smoke_dark", mouth, 0.3, 0.06, n=14, rot=tilt, bevel=0.02)
            m.ball("ember", mouth, 0.2, squash=(1, 0.45, 1), rot=tilt, detail=2)
            m.ball("fire", tuple(c + 0.06 * a for c, a in zip(mouth, ax)), 0.1, squash=(1, 0.8, 1), detail=1)
        # Ember shot stacked by the drum, ready to load.
        for (x, y, z) in [(-0.5, 0.06, 0.5), (-0.36, 0.06, 0.56), (-0.44, 0.17, 0.52)]:
            m.ball("clay_dark", (x, y + 0.0, z), 0.075, detail=1)
            m.ball("ember", (x + 0.02, y + 0.03, z + 0.05), 0.03, detail=1)
        banner(m, -0.36, 0.95, -0.5, h=0.34, w=0.18)
        m.cyl("darkwood", (-0.36, 0.0, -0.53), 0.035, 1.1, n=8, bevel=0.0)
    m.join()
    return m


def outpost():
    """A built-up campaign place: a granite watch house under a slate roof, a round lookout at its
    corner with the tower's slate-blue cap, the village's moss banners and an amber lantern. Three
    tiles, like the places it stands on, in the stone band of Blaze."""
    m = Model("outpost")
    pad(m, 3)
    w, d, eave = 1.7, 1.3, 0.82
    stone_walls(m, w, d, PAD, eave - PAD, seed=61, mats=("granite", "granite_dark"), course=0.17, size=0.3)
    m.prism("granite", (0, eave, 0), w - 0.02, d, 0.58, bevel=0.0)
    tile_roof(m, (0, eave, 0), w, d, 0.62, kind="slate", overhang=0.15)
    door(m, -0.3, PAD, d / 2 + 0.03, w=0.32, h=0.44)
    window(m, 0.38, 0.5, d / 2 + 0.01, h=0.22)
    window(m, w / 2 + 0.01, 0.5, 0.0, facing="x", h=0.22)
    for x in (-0.66, 0.05):
        banner(m, x, 0.72, d / 2 + 0.04, h=0.36, w=0.2)
    round_tower(m, w / 2 - 0.14, d / 2 - 0.1, 0.3, 1.1, base=PAD, wall="granite", band="granite_dark", cap="slate", cap_h=0.42)
    with m.at(-0.55, PAD, d / 2 + 0.42):
        m.cyl("granite_dark", (0, 0, 0), 0.09, 0.3, n=8, bevel=0.02)
        m.ball("amber", (0, 0.4, 0), 0.08, detail=1)
        m.cyl("iron", (0, 0.32, 0), 0.1, 0.04, n=8, bevel=0.0)
    crate(m, 0.62, d / 2 + 0.3)
    barrel(m, 0.85, d / 2 + 0.05)
    m.join()
    return m


def granary(level):
    """The granary that holds the village's food: a round crib on staddle stones under a cone of thatch,
    with sacks and a grain bin at its foot. Level 2 stands on a stone footing and is wider; level 3 is
    a stone-footed plaster silo under a tiled cone with a gold finial and a second crib."""
    m = Model(f"granary_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t] + {1: 0.1, 2: 0.1, 3: 0.02}[level]
    r = {1: 0.4, 2: 0.46, 3: 0.5}[level]
    with m.at(-0.18, PAD, -0.18):
        foot = 0.16 if level >= 2 else 0.12
        for a in range(5):
            ang = a / 5 * 2 * math.pi + 0.3
            m.cyl("stone_dark", (math.cos(ang) * r * 0.7, 0, math.sin(ang) * r * 0.7), 0.07, foot, n=8, bevel=0.02)
        m.cyl("stone" if level >= 2 else "darkwood", (0, foot, 0), r + 0.04, 0.06, n=16, bevel=0.02)
        wall = "plaster" if level == 3 else "wicker"
        m.cyl(wall, (0, foot + 0.06, 0), r, eave - foot - 0.06 - PAD + {1: 0.16, 2: 0.22, 3: 0.3}[level], n=16, bevel=0.03)
        for y in (0.3, 0.55):
            if foot + y < eave - PAD - 0.08:
                m.cyl("wicker_dark" if level < 3 else "plaster_shade", (0, foot + y, 0), r + 0.015, 0.05, n=16, bevel=0.0)
        top = eave - PAD + {1: 0.16, 2: 0.22, 3: 0.3}[level]
        cap = "tile" if level == 3 else "thatch"
        m.cyl(cap + "_dark", (0, top, 0), r + 0.12, 0.08, n=16, bevel=0.03)
        m.cone(cap, (0, top + 0.06, 0), r + 0.14, rh, n=16)
        if level == 3:
            m.ball("gold", (0, top + 0.06 + rh + 0.02, 0), 0.06, detail=1)
        else:
            m.ball(cap + "_dark", (0, top + 0.06 + rh - 0.03, 0), 0.07, detail=1)
        door(m, 0.0, foot + 0.04, r + 0.02, w=0.24, h=min(0.34, top - foot - 0.12), step=False)
    with m.at(0, PAD, 0):
        sack(m, 0.42, 0.5, cloth="cloth")
        sack(m, 0.6, 0.36, cloth="cloth")
        if level >= 2:
            sack(m, 0.52, 0.44, y=0.16, cloth="cloth")
            m.box("wood", (-0.55, 0.12, 0.55), (0.34, 0.24, 0.26), bevel=0.03)
            m.ball("wheat", (-0.55, 0.26, 0.55), 0.13, squash=(1.2, 0.5, 0.9), detail=1)
        if level == 3:
            with m.at(0.5, 0, -0.5):
                for sx in (-1, 1):
                    for sz in (-1, 1):
                        m.cyl("stone_dark", (sx * 0.14, 0, sz * 0.14), 0.05, 0.12, n=8, bevel=0.015)
                m.box("wood", (0, 0.32, 0), (0.42, 0.4, 0.42), bevel=0.03)
                m.pyramid("thatch", (0, 0.52, 0), 0.6, 0.6, 0.3)
            banner(m, 0.28, 0.5, 0.2, facing="z", h=0.3, w=0.16)
    m.join()
    return m


def timberyard(level):
    """The timber yard that holds the village's timber: sawn planks stacked in a covered rack. Level 2
    sets the rack on stone footings and adds a second stack under the sky; level 3 adds a hoist with a
    hanging bundle and the village's banner."""
    m = Model(f"timberyard_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    w, d = 1.3, 0.72
    with m.at(0, PAD, -0.32):
        for x in (-w / 2 + 0.05, 0, w / 2 - 0.05):
            for z in (-d / 2 + 0.05, d / 2 - 0.05):
                if level >= 2:
                    m.box("stone_dark", (x, 0.06, z), (0.15, 0.12, 0.15), bevel=0.03)
                m.box("darkwood", (x, (eave - PAD) / 2, z), (0.09, eave - PAD, 0.09), bevel=0.02)
        m.box("darkwood", (0, eave - PAD - 0.05, d / 2 - 0.05), (w + 0.04, 0.09, 0.09), bevel=0.02)
        # Plank stacks: boards laid in courses, each a little offset, pale ends to the camera.
        rows = {1: 4, 2: 5, 3: 6}[level]
        for side in (-1, 1):
            for i in range(rows):
                y = 0.04 + i * 0.075
                m.box("wood" if i % 2 else "cutwood", (side * 0.31 + (i % 2) * 0.02, y, 0.0), (0.5, 0.06, 0.5), bevel=0.015)
            m.box("darkwood", (side * 0.31, 0.02, 0), (0.56, 0.04, 0.08), bevel=0.01)
    tile_roof(m, (0, eave, -0.32), w + 0.06, d + 0.04, rh, kind="shingle", overhang=0.1)
    with m.at(0, PAD, 0):
        if level >= 2:
            for i in range(3):
                m.box("cutwood" if i % 2 else "wood", (-0.42, 0.04 + i * 0.075, 0.5), (0.5, 0.06, 0.3), rot=(0, 8, 0), bevel=0.015)
        m.cyl("trunk", (0.5, 0, 0.52), 0.12, 0.18, n=10, bevel=0.03)
        m.cyl("cutwood", (0.5, 0.18, 0.52), 0.1, 0.02, n=10, bevel=0.0)
        m.box("steel", (0.5, 0.24, 0.52), (0.18, 0.05, 0.06), rot=(0, 30, 0), bevel=0.012)
        if level == 3:
            with m.at(0.66, 0, 0.1):
                m.box("darkwood", (0, 0.5, 0), (0.09, 1.0, 0.09), bevel=0.02)
                m.box("darkwood", (-0.12, 0.96, 0.0), (0.4, 0.08, 0.08), bevel=0.02)
                m.cyl("leather", (-0.28, 0.66, 0), 0.015 + 0.02, 0.3, n=6, bevel=0.0)
                m.box("wood", (-0.28, 0.58, 0), (0.12, 0.12, 0.34), bevel=0.02)
            banner(m, 0.0, eave - 0.12, d / 2 - 0.32 + 0.06, facing="z", h=0.3, w=0.16)
    m.join()
    return m


def emberchest(level):
    """The ember chest that holds the village's embers: a bronze-bound chest glowing at its seams on a
    stone step, under a small pyramid roof on four posts. Level 2 hangs ember lanterns from the posts;
    level 3 has stone posts, a gold finial and runestones at its corners."""
    m = Model(f"emberchest_{level}")
    pad(m, 1)
    t = tier(level)
    eave, rh = EAVE_BY_TIER[t] + {1: 0.3, 2: 0.36, 3: 0.37}[level], ROOF_BY_TIER[t]
    half = 0.27
    post = "stone_dark" if level == 3 else "darkwood"
    m.box("stone", (0, PAD + 0.04, 0), (0.62, 0.08, 0.62), bevel=0.02)
    for x in (-half, half):
        for z in (-half, half):
            m.box(post, (x, (eave + PAD) / 2, z), (0.08, eave - PAD, 0.08), bevel=0.02)
    m.box("beam", (0, eave - 0.035, 0), (2 * half + 0.08, 0.07, 2 * half + 0.08), bevel=0.02)
    m.pyramid("tile", (0, eave, 0), 0.66, 0.66, rh)
    m.box("tile_dark", (0, eave + 0.02, 0), (0.56, 0.05, 0.56), bevel=0.02)
    with m.at(0, PAD + 0.08, 0):
        s = {1: 0.3, 2: 0.34, 3: 0.36}[level]
        m.box("wood", (0, s * 0.3, 0), (s, s * 0.6, s * 0.72), bevel=0.03)
        m.prism("wood", (0, s * 0.6, 0), s, s * 0.72, s * 0.22, bevel=0.02)
        for x in (-s * 0.36, s * 0.36):
            m.box("bronze", (x, s * 0.42, 0), (0.06, s * 0.88, s * 0.76), bevel=0.012)
        m.box("ember", (0, s * 0.6, s * 0.36), (s * 0.7, 0.04, 0.03), bevel=0.0)
        m.box("brass", (0, s * 0.42, s * 0.37), (0.07, 0.08, 0.03), bevel=0.01)
    if level >= 2:
        for x, z in ((half, half), (-half, half)):
            m.cyl("iron", (x, eave - 0.2, z), 0.035, 0.14, n=6, bevel=0.0)
            m.ball("ember", (x, eave - 0.26, z), 0.05, detail=1)
    if level == 3:
        m.ball("gold", (0, eave + rh + 0.02, 0), 0.05, detail=1)
        for x, z in ((0.38, 0.38), (-0.38, 0.38), (0.38, -0.38)):
            m.box("runestone", (x * 0.78, PAD + 0.09, z * 0.78), (0.08, 0.16, 0.08), rot=(0, 30, 0), bevel=0.015)
    m.join()
    return m


def stoneworks(level):
    """The stoneworks where moss colossi and stone rams are raised: a mason's shed of rough stone under
    slate at the back, and in front a great moss-grown block on rollers under a timber hoist. Level 2
    is taller, carves a ram's head into the block and flies the village's banner."""
    m = Model(f"stoneworks_{level}")
    pad(m, 2)
    t = tier(level, 2)
    eave, rh = EAVE_BY_TIER[t], ROOF_BY_TIER[t]
    w, d = 1.0, 0.66
    with m.at(-0.14, 0, -0.36):
        stone_walls(m, w, d, PAD, eave - PAD, seed=83, mats=("rock", "rock_dark"))
        m.prism("rock_dark", (0, eave, 0), w - 0.02, d, rh - 0.04, bevel=0.0)
        tile_roof(m, (0, eave, 0), w, d, rh, kind="slate")
        door(m, 0.22, PAD, d / 2 + 0.03, w=0.3, h=0.4, step=False)
        window(m, w / 2 + 0.01, eave - 0.3, 0.0, facing="x", shutters=None)
    with m.at(0.2, PAD, 0.42):
        for x in (-0.22, 0.22):
            m.cyl("trunk", (x, 0.06, -0.2), 0.06, 0.4, n=8, rot=(90, 0, 0), bevel=0.015)
        bs = 0.42 if level == 1 else 0.48
        m.rock("rock", (0, 0.12 + bs / 2, 0), bs * 0.62, squash=(1.1, 0.85, 1), seed=91)
        m.ball("moss", (0.0, 0.12 + bs * 0.88, -0.02), bs * 0.36, squash=(1.2, 0.35, 1.1), detail=1)
        m.ball("moss_dark", (-0.16, 0.12 + bs * 0.5, 0.12), bs * 0.2, squash=(1, 0.6, 1), detail=1)
        if level == 2:
            m.box("rock_dark", (0.0, 0.12 + bs * 0.45, bs * 0.5), (0.24, 0.2, 0.14), bevel=0.04)
            for sx in (-1, 1):
                m.cone("bone", (sx * 0.14, 0.12 + bs * 0.55, bs * 0.5), 0.06, 0.16, n=8, rot=(0, 0, sx * -70))
    # The hoist: two legs and a beam over the block, a rope down to it.
    hy = eave + 0.18
    with m.at(0.2, PAD, 0.42):
        for x in (-0.42, 0.42):
            m.box("darkwood", (x, hy / 2, 0), (0.08, hy, 0.08), bevel=0.02)
        m.box("darkwood", (0, hy - 0.04, 0), (0.92, 0.08, 0.08), bevel=0.02)
        m.cyl("leather", (0.0, 0.62, 0), 0.03, hy - 0.66, n=6, bevel=0.0)
    m.box("iron", (0.62, PAD + 0.04, -0.05), (0.2, 0.08, 0.1), bevel=0.02)
    m.box("darkwood", (0.62, PAD + 0.16, -0.05), (0.05, 0.22, 0.05), rot=(20, 0, 0), bevel=0.012)
    if level == 2:
        banner(m, -0.14 - w / 2 + 0.12, eave - 0.08, -0.36 + d / 2 + 0.04, h=0.34, w=0.18)
    m.join()
    return m


def loft():
    """The lantern loft where the wisps are lit: a tall timber tower on a stone footing under a cone of
    shingles, with an open gallery at the top where lanterns hang glowing, and a lantern post by the door."""
    m = Model("loft")
    pad(m, 2)
    x, z, r = -0.12, -0.12, 0.42
    m.cyl("stone_dark", (x, PAD, z), r + 0.06, 0.16, n=12, bevel=0.03)
    m.cyl("plaster", (x, PAD + 0.16, z), r, 0.66, n=12, bevel=0.03)
    for y in (0.32, 0.6):
        m.cyl("beam", (x, PAD + 0.16 + y, z), r + 0.015, 0.05, n=12, bevel=0.0)
    gy = PAD + 0.82
    m.cyl("darkwood", (x, gy, z), r + 0.1, 0.06, n=12, bevel=0.02)
    for i in range(6):
        a = i / 6 * 2 * math.pi + 0.26
        m.box("darkwood", (x + math.cos(a) * r, gy + 0.2, z + math.sin(a) * r), (0.07, 0.4, 0.07), bevel=0.015)
    m.cyl("embercloth", (x, gy + 0.06, z), r - 0.08, 0.32, n=12, bevel=0.02)
    for i in range(3):
        a = i / 3 * 2 * math.pi + math.pi / 4
        lx, lz = x + math.cos(a) * (r + 0.02), z + math.sin(a) * (r + 0.02)
        m.cyl("iron", (lx, gy + 0.24, lz), 0.03, 0.1, n=6, bevel=0.0)
        m.ball("amber", (lx, gy + 0.18, lz), 0.07, squash=(1, 1.2, 1), detail=1)
    m.cyl("shingle_dark", (x, gy + 0.4, z), r + 0.16, 0.07, n=12, bevel=0.02)
    m.cone("shingle", (x, gy + 0.45, z), r + 0.17, 0.36, n=12)
    m.ball("gold", (x, gy + 0.83, z), 0.05, detail=1)
    door(m, x + 0.12, PAD + 0.12, z + r + 0.02, w=0.24, h=0.36, step=False)
    with m.at(0.52, PAD, 0.5):
        m.cyl("darkwood", (0, 0, 0), 0.04, 0.5, n=8, bevel=0.015)
        m.box("darkwood", (-0.08, 0.48, 0), (0.2, 0.05, 0.05), bevel=0.012)
        m.ball("amber", (-0.15, 0.38, 0), 0.07, squash=(1, 1.2, 1), detail=1)
    crate(m, 0.55, -0.45)
    m.join()
    return m
