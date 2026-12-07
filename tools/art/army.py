"""The village's army, craft and magic buildings in the new direction (docs/ART.md): the camp, the
workshop, the stoneworks, the lantern loft, the ember shrine and the forge. Each wears its role's
roof (parts.ROOFS) and differs from its neighbours by the one big thing that stands in front of it.
"""
import math

from kit import Model
from parts import (INK_NONE, INK_TRIM, PAD, ROOFS, banner_pole, cask, cone_roof, finial, lamp, lit_window, lodge, pad, pennant, plank_door, stack,
                   woodpile)


def _fire(m, x, y, z, r):
    """A small fire that is part of the model: stones, ash and a flame. The flame glows, so it gets no outline."""
    for i in range(6):
        a = math.radians(i * 60 + 10)
        m.rock("fieldstone" if i % 2 else "fieldstone_dark", (x + math.cos(a) * r, y + r * 0.2, z + math.sin(a) * r), r * 0.42,
               squash=(1.1, 0.8, 1.0), seed=20 + i, rough=0.14, ink=INK_TRIM)
    m.lathe("ash", (x, y, z), [(r * 0.8, 0), (r * 0.7, 0.04), (0, 0.04)], n=8, ink=INK_NONE)
    m.rock("fire", (x, y + r * 0.6, z), r * 0.5, squash=(1, 1.5, 1), seed=3, rough=0.12, ink=INK_NONE)
    m.rock("ember", (x + 0.01, y + r * 0.5, z + 0.01), r * 0.26, squash=(1, 1.4, 1), seed=4, rough=0.1, ink=INK_NONE)


def camp(level):
    """The army camp, three tiles wide: a cream pavilion under a slate roof in the far corner, and
    an open yard of trodden dirt round a fire, where the troops wander (core/Camps.kt keeps them in
    it). Level 2 puts the pavilion on a stone foot and stands a palisade along the far edges;
    level 3 adds a third course, a gold finial and banners."""
    m = Model(f"camp_{level}")
    pad(m, 3, mat="dirt", edge="dirt_dark")
    eave = (0.6, 0.76, 0.9)[level - 1]
    foot = (0.0, 0.16, 0.16)[level - 1]
    with m.at(-0.66, 0, -0.7):
        b = lodge(m, 0.98, 0.86, eave, 0.68, *ROOFS["army"], foot=foot, stone="fieldstone_dark", layers=level, wall="cloth", attic=False)
        # The entrance in the gable end: a dark opening with a flap tied back on each side.
        dx, dh = 0.98 / 2 - 0.01, 0.42
        m.block("black", (dx, PAD + foot + dh / 2, 0), (0.06, dh, 0.3), top=(1.0, 0.7), bevel=0.0, ink=INK_NONE)
        for s in (-1, 1):
            m.hull("moss", [(dx + o, PAD + foot + v, s * u) for u, v in ((0.12, 0), (0.24, 0), (0.17, dh), (0.1, dh)) for o in (0.0, 0.05)], ink=INK_NONE)
        if level == 3:
            finial(m, b.ridge - 0.02, b.top + 0.04, 0)
            pennant(m, 0.0, eave - 0.1, b.side, h=0.24, w=0.17)
    # The fire the troops gather round (core/Camps.kt puts it here).
    _fire(m, 0.25, PAD, 0.25, 0.2)
    # A spear rack and split-log seats on the side edges, clear of the yard.
    with m.at(1.1, PAD, -0.74):
        for z in (-0.3, 0.3):
            m.strut("oak_dark", (0, 0, z), (0, 0.44, z), 0.08, bevel=0.0, ink=INK_TRIM)
        m.strut("oak_dark", (0, 0.36, -0.38), (0, 0.36, 0.38), 0.07, bevel=0.0, ink=INK_TRIM)
        for z in (-0.18, 0.0, 0.18):
            m.strut("oak_pale", (0.1, 0, z), (-0.03, 0.62, z), 0.045, bevel=0.0, ink=INK_NONE)
            m.block("steel", (-0.04, 0.67, z), (0.06, 0.13, 0.06), top=(0.2, 0.2), bevel=0.0, ink=INK_TRIM)
    m.log((-1.0, PAD + 0.09, 0.62), (-1.0, PAD + 0.09, 1.16), 0.09)
    if level > 1:
        m.log((-0.52, PAD + 0.09, 1.12), (0.02, PAD + 0.09, 1.12), 0.09)
        cask(m, 1.08, PAD, 0.3)
        # A short palisade along the two far edges, beside the pavilion.
        for i in range(7):
            t = 0.0 + i * 0.2
            for x, z in ((t, -1.27), (-1.27, t)):
                m.log((x, PAD, z), (x, PAD + 0.36 + 0.05 * (i % 2), z), 0.075, n=5, ink=INK_TRIM)
    if level == 3:
        woodpile(m, 0.9, 1.08, y=PAD, length=0.4)
        banner_pole(m, 1.2, 1.2, 0.8)
        banner_pole(m, -1.2, 1.2, 0.8)
    m.join()
    return m


def barracks(level):
    """The workshop (barracks in code), where the village wakes its troops of clay: a daub house
    under slate with a clay kiln in front, its mouth glowing amber and its stack taller with every
    level. Level 2 stands on a stone foot, level 3 on a stone ground floor with a gold finial and a
    banner."""
    m = Model(f"barracks_{level}")
    pad(m, 2)
    eave = (0.5, 0.66, 0.77)[level - 1]
    with m.at(-0.14, 0, -0.2):
        b = lodge(m, 1.1, 0.84, eave, (0.62, 0.64, 0.64)[level - 1], *ROOFS["army"], foot=(0.0, 0.2, 0.42)[level - 1], layers=level,
                  shutters=ROOFS["army"][1] if level > 1 else None)
        plank_door(m, b.door_x, PAD, -0.04, h=0.36 if level == 1 else 0.42, facing="x")
        if level == 3:
            finial(m, b.ridge - 0.02, b.top + 0.04, 0)
            pennant(m, -0.34, eave - 0.08, b.side, h=0.22, w=0.16)
    # The kiln: a clay dome with a stack, and the fire showing in its mouth.
    kx, kz, kr = 0.3, 0.5, 0.29
    rise = (0.12, 0.3, 0.46)[level - 1]
    m.lathe("clay", (kx, PAD, kz), [(kr, 0), (kr, 0.16), (kr * 0.76, 0.34), (0.11, 0.44), (0.1, 0.44 + rise), (0, 0.44 + rise)], n=8)
    m.lathe("clay_dark", (kx, PAD + 0.42 + rise, kz), [(0.13, 0), (0.13, 0.06), (0.06, 0.06)], n=8, ink=INK_TRIM)
    m.block("clay_dark", (kx, PAD + 0.12, kz + kr * 0.9), (0.26, 0.24, 0.08), top=(0.7, 1.0), bevel=0.0, ink=INK_TRIM)
    m.block("amber", (kx, PAD + 0.1, kz + kr * 0.9 + 0.03), (0.16, 0.16, 0.05), top=(0.7, 1.0), bevel=0.0, ink=INK_NONE)
    # Pots drying beside it.
    for i, (x, z, s) in enumerate([(-0.3, 0.52, 1.0), (-0.52, 0.42, 0.8), (-0.1, 0.62, 0.7)][:level]):
        m.lathe("clay_light" if i % 2 == 0 else "clay", (x, PAD, z), [(0.07 * s, 0), (0.11 * s, 0.1 * s), (0.06 * s, 0.2 * s), (0.08 * s, 0.24 * s), (0, 0.24 * s)],
                n=8, ink=INK_TRIM)
    m.join()
    return m


def stoneworks(level):
    """The stoneworks, where moss colossi and stone rams are raised: a mason's shed of field stone
    under soot at the back, and in front a great turf-topped block on rollers under a timber hoist.
    Level 2 is taller, carves a ram's head with amber eyes into the block and hangs a banner."""
    m = Model(f"stoneworks_{level}")
    pad(m, 2)
    eave = (0.72, 0.84)[level - 1]
    with m.at(-0.16, 0, -0.4):
        b = lodge(m, 1.04, 0.62, eave, 0.6, *ROOFS["craft"], layers=level, wall="fieldstone", posts=False, attic=False)
        m.block("black", (1.04 / 2 - 0.01, PAD + 0.2, 0), (0.06, 0.4, 0.26), top=(1.0, 0.7), bevel=0.0, ink=INK_NONE)
    # The block on its rollers.
    bx, bz, bw, bh, bd = -0.12, 0.34, 0.72, 0.42 + 0.06 * level, 0.46
    for x in (bx - 0.22, bx + 0.22):
        m.log((x, PAD + 0.06, bz - bd / 2 - 0.06), (x, PAD + 0.06, bz + bd / 2 + 0.06), 0.06, ink=INK_TRIM)
    y = PAD + 0.12
    m.block("crag", (bx, y + bh / 2, bz), (bw, bh, bd), top=(0.9, 0.88), bevel=0.03)
    m.block("grass_dark", (bx - 0.06, y + bh + 0.02, bz - 0.03), (bw * 0.6, 0.06, bd * 0.6), top=(0.8, 0.8), bevel=0.0, ink=INK_TRIM)
    if level == 2:
        # The ram wakes in the stone: a snout, two horns and amber eyes on the end the camera sees.
        hx = bx + bw / 2
        m.block("crag", (hx + 0.06, y + bh * 0.45, bz), (0.2, bh * 0.5, 0.28), top=(0.7, 0.8), bevel=0.02)
        for s in (-1, 1):
            m.lathe("crag_dark", (hx - 0.06, y + bh * 0.62, bz + s * 0.2), [(0.1, 0), (0.1, 0.1), (0.05, 0.16), (0, 0.16)], n=6, ink=INK_TRIM)
            m.block("amber", (hx + 0.165, y + bh * 0.56, bz + s * 0.08), (0.03, 0.06, 0.06), bevel=0.0, ink=INK_NONE)
    # The hoist: two posts, a beam and a rope down to the block.
    top = y + bh + 0.5
    for x in (bx - bw / 2 - 0.14, bx + bw / 2 + 0.14):
        m.strut("oak_dark", (x, PAD, bz + 0.12), (x, top, bz), 0.1, bevel=0.0)
    m.log((bx - bw / 2 - 0.24, top + 0.03, bz), (bx + bw / 2 + 0.24, top + 0.03, bz), 0.075)
    m.strut("oak_pale", (bx, top, bz), (bx, y + bh, bz), 0.045, bevel=0.0, ink=INK_NONE)
    if level == 2:
        pennant(m, bx + 0.28, top - 0.04, bz + 0.02, h=0.2, w=0.15)
    m.join()
    return m


def loft():
    """The lantern loft, where the wisps are lit: a round daub tower on a stone foot under a soot
    cone, with an open gallery at the top where lanterns hang glowing, and a lantern post by the door."""
    m = Model("loft")
    pad(m, 2)
    r, flat = 0.42, math.cos(math.radians(22.5))
    m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, 0), [(r + 0.07, 0), (r + 0.04, 0.34), (r, 0.34)], n=8, turn=22.5)
    m.lathe("daub", (0, PAD + 0.32, 0), [(r, 0), (r * 0.86, 0.44), (0, 0.44)], n=8, turn=22.5)
    gy = PAD + 0.76
    m.lathe("oak_dark", (0, gy - 0.02, 0), [(r + 0.06, 0), (r + 0.06, 0.08), (0, 0.08)], n=8, turn=22.5)
    for i in range(8):
        a = math.radians(45 * i + 22.5)
        m.strut("oak_dark", (math.cos(a) * r, gy, math.sin(a) * r), (math.cos(a) * r, gy + 0.36, math.sin(a) * r), 0.07, bevel=0.0, ink=INK_TRIM)
        b = math.radians(45 * i)
        m.block("lamplight", (math.cos(b) * r * 0.8, gy + 0.2, math.sin(b) * r * 0.8), (0.1, 0.13, 0.1), bevel=0.0, ink=INK_NONE)
    cone_roof(m, *ROOFS["craft"], (0, gy + 0.32, 0), r + 0.16, 0.5, n=8, turn=22.5, layers=2, knob=False)
    finial(m, 0, gy + 0.9, 0)
    plank_door(m, (r + 0.055) * flat, PAD, 0, w=0.24, h=0.36, facing="x")
    lit_window(m, 0, PAD + 0.56, r * 0.93 * flat, w=0.1, h=0.16)
    # The lantern post by the door.
    m.strut("oak_dark", (0.6, PAD, 0.52), (0.6, PAD + 0.62, 0.52), 0.08, bevel=0.0)
    m.strut("oak_dark", (0.6, PAD + 0.58, 0.52), (0.46, PAD + 0.58, 0.52), 0.06, bevel=0.0, ink=INK_TRIM)
    lamp(m, 0.46, PAD + 0.55, 0.52)
    m.join()
    return m


def shrine(level):
    """The ember shrine: a gold brazier of hearth fire out in the open on a stepped stone plinth,
    in front of a small verdigris canopy over a rune altar, where embers are brewed into spells. The
    canopy stands at the back corner so the camera always sees the fire. Level 2 hangs lanterns on
    the canopy; level 3 has stone posts, a gold finial and rune stones at the plinth's corners."""
    m = Model(f"shrine_{level}")
    pad(m, 2)
    m.block("fieldstone_dark", (0, PAD + 0.04, 0), (1.58, 0.08, 1.58), top=(0.97, 0.97), bevel=0.0)
    m.block("fieldstone", (0, PAD + 0.12, 0), (1.32, 0.08, 1.32), top=(0.97, 0.97), bevel=0.0)
    y = PAD + 0.16
    eave = (0.74, 0.92, 1.08)[level - 1]
    with m.at(-0.24, 0, -0.24):
        for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            x, z = sx * 0.3, sz * 0.3
            if level == 3:
                m.block("fieldstone", (x, y + (eave - y) / 2, z), (0.14, eave - y, 0.14), top=(0.8, 0.8), bevel=0.02)
            else:
                m.strut("oak_dark", (x, y, z), (x * 0.95, eave + 0.03, z * 0.95), 0.09, bevel=0.0, ink=INK_TRIM)
            if level > 1 and sx + sz >= 0 and sx != sz:
                lamp(m, x + 0.07 * sx, eave - 0.06, z + 0.07 * sz, s=0.8)
        # The altar: a rune stone with its runes alight.
        m.block("runestone", (0, y + 0.14, 0), (0.34, 0.28, 0.26), top=(0.85, 0.85), bevel=0.02)
        m.block("rune", (0.0, y + 0.16, 0.125), (0.14, 0.12, 0.03), bevel=0.0, ink=INK_NONE)
        m.block("rune", (0.165, y + 0.16, 0.0), (0.03, 0.12, 0.12), bevel=0.0, ink=INK_NONE)
        cone_roof(m, *ROOFS["goal"], (0, eave, 0), 0.58, 0.5, n=4, layers=level, knob=level < 3)
        if level == 3:
            finial(m, 0, eave + 0.56, 0)
    # The brazier, on the corner the camera faces.
    bx = 0.36
    m.lathe("hearthgold_dark", (bx, y, bx), [(0.12, 0), (0.05, 0.1), (0.05, 0.22)], n=6)
    m.lathe("hearthgold", (bx, y + 0.2, bx), [(0.07, 0), (0.23, 0.12), (0.17, 0.12), (0, 0.07)], n=8)
    m.rock("fire", (bx, y + 0.36, bx), 0.13, squash=(1, 1.15, 1), seed=6, rough=0.12, ink=INK_NONE)
    m.rock("ember", (bx + 0.02, y + 0.36, bx + 0.02), 0.07, squash=(1, 1.2, 1), seed=7, rough=0.1, ink=INK_NONE)
    if level == 3:
        for x, z in ((0.6, -0.56), (-0.56, 0.6)):
            m.block("runestone", (x, y + 0.12, z), (0.14, 0.24, 0.12), top=(0.6, 0.7), bevel=0.02)
            m.block("rune", (x + 0.02, y + 0.13, z + 0.055), (0.05, 0.1, 0.03), bevel=0.0, ink=INK_NONE)
    m.join()
    return m


def forge(level):
    """The forge: a smithy of field stone under soot whose gable end stands open on the glowing
    hearth, with an anvil outside and a big stack burning at its top. Level 2 is taller and has a
    water trough."""
    m = Model(f"forge_{level}")
    pad(m, 2)
    eave = (0.6, 0.78)[level - 1]
    with m.at(-0.14, 0, -0.14):
        b = lodge(m, 1.14, 0.9, eave, 0.62, *ROOFS["craft"], layers=level, wall="fieldstone", posts=False, attic=False)
        dx, dh = 1.14 / 2 - 0.01, 0.44 + 0.06 * level
        m.block("black", (dx, PAD + dh / 2, 0), (0.06, dh, 0.56), top=(1.0, 0.8), bevel=0.0, ink=INK_NONE)
        m.block("ember", (dx + 0.01, PAD + 0.09, 0), (0.06, 0.16, 0.3), top=(1.0, 0.7), bevel=0.0, ink=INK_NONE)
        m.strut("oak_dark", (dx + 0.02, PAD + dh + 0.04, -0.33), (dx + 0.02, PAD + dh + 0.04, 0.33), 0.1, bevel=0.0, ink=INK_TRIM)
        stack(m, -0.26, b.top - 0.36, 0.06, 0.27, 0.42)
        m.block("ember", (-0.26, b.top + 0.135, 0.06), (0.15, 0.04, 0.15), bevel=0.0, ink=INK_NONE)
    # The anvil on its stump.
    ax, az = 0.62, 0.42
    m.lathe("oak", (ax, PAD, az), [(0.11, 0), (0.1, 0.16), (0, 0.16)], n=6, ink=INK_TRIM)
    m.block("iron", (ax, PAD + 0.2, az), (0.12, 0.08, 0.1), top=(1.9, 1.3), bevel=0.0)
    if level == 2:
        m.block("oak", (-0.3, PAD + 0.09, 0.56), (0.5, 0.18, 0.22), top=(1.08, 1.12), bevel=0.02)
        m.block("water", (-0.3, PAD + 0.18, 0.56), (0.46, 0.02, 0.18), bevel=0.0, ink=INK_NONE)
    m.join()
    return m
