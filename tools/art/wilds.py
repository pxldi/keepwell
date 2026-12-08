"""Finds (core/Wilds.kt) and the small animals of the village.

A find is something wild that grew into the village from the forest. Each stands on one tile, well
inside it and low, so it never hides a building, and its glow says what it gives, as on the
buildings (docs/ART.md, Palette): teal berries give dew, gold in a log gives gold, ember-lit
mushrooms give embers, dark ore in a boulder gives iron, and a chest gives a little of each.

The animals are a hare and a robin. The game turns and moves them (ui/Critters.kt), so they have
no bones or clips; a hop is the whole model rising and tipping.
"""
import math

from kit import Model
from parts import INK_NONE, INK_TRIM


def berries():
    """A low bush of three leaf heaps, hung with clusters of glowing teal dew berries on the sides
    the camera sees."""
    m = Model("find_berries")
    m.lathe("dirt_dark", (0, 0, 0), [(0.33, 0), (0.31, 0.015), (0, 0.015)], n=10, ink=INK_NONE)
    for i, (x, z, r, y) in enumerate(((-0.07, -0.06, 0.22, 0.24), (0.1, 0.03, 0.19, 0.2), (-0.03, 0.13, 0.17, 0.17))):
        m.rock("leaf_dark" if i == 0 else "leaf", (x, y, z), r, squash=(1.0, 0.95, 1.0), seed=11 + i, rough=0.1)
    clusters = ((0.24, 0.24, 0.07), (0.07, 0.21, 0.26), (-0.17, 0.34, 0.12), (0.18, 0.36, -0.12), (-0.02, 0.43, 0.02))
    for i, (x, y, z) in enumerate(clusters):
        for j, (dx, dy, dz) in enumerate(((0, 0, 0), (0.045, -0.04, 0.02), (-0.035, -0.045, 0.03))):
            m.rock("dew_light" if j == 0 else "dew", (x + dx, y + dy, z + dz), 0.042, squash=(1, 1, 1), seed=i * 3 + j, rough=0.0, ink=INK_NONE)
    m.join()
    return m


def log():
    """A fallen log, moss on its back, its near end cut pale toward the camera and a few lumps of
    gold spilled in the grass in front of it."""
    m = Model("find_log")
    m.log((-0.2, 0.15, -0.08), (0.19, 0.15, 0.07), 0.15, n=7)
    m.strut("oak", (-0.04, 0.22, -0.04), (0.0, 0.36, -0.12), 0.07, ink=INK_TRIM)
    for i, (x, z, r) in enumerate(((-0.1, -0.04, 0.1), (0.07, 0.02, 0.085))):
        m.rock("turf", (x, 0.28, z), r, squash=(1.2, 0.35, 0.9), seed=21 + i, rough=0.1, ink=INK_TRIM)
    for i, (x, z, r) in enumerate(((0.12, 0.2, 0.07), (0.24, 0.2, 0.055), (0.02, 0.24, 0.05))):
        m.rock("gold_ore", (x, r * 0.6, z), r, squash=(1, 0.75, 1), seed=31 + i, rough=0.12, ink=INK_TRIM)
    m.rock("gold_bright", (0.13, 0.085, 0.21), 0.028, squash=(1, 1, 1), seed=34, rough=0.0, ink=INK_NONE)
    m.join()
    return m


def _mushroom(m, x, z, h, cap, seed):
    m.cyl("daub", (x, 0, z), 0.04, h, n=6, bevel=0.01, r_top=0.032)
    m.lathe("embercloth", (x, h - 0.012, z), [(cap, 0), (cap * 0.92, cap * 0.38), (cap * 0.55, cap * 0.72), (0, cap * 0.82)], n=8)
    m.lathe("ember", (x, h - 0.018, z), [(cap * 0.96, 0.006), (0.03, 0.006)], n=8, ink=INK_NONE)
    a = seed * 1.7
    m.rock("ember", (x + math.cos(a) * cap * 0.45, h + cap * 0.6, z + math.sin(a) * cap * 0.45), 0.018, squash=(1, 0.6, 1),
           seed=seed, rough=0.0, ink=INK_NONE)


def mushrooms():
    """A ring of seven mushrooms in a darker ring of grass, their caps ember red with a glow under
    the rim, the tallest at the back."""
    m = Model("find_mushrooms")
    m.lathe("grass_dark", (0, 0, 0), [(0.33, 0), (0.31, 0.012), (0.2, 0.012), (0.19, 0)], n=14, ink=INK_NONE)
    for i in range(7):
        a = i * math.tau / 7 + 0.4
        x, z = math.cos(a) * 0.22, math.sin(a) * 0.22
        back = (1 - (x + z) / 0.31) / 2
        _mushroom(m, x, z, 0.15 + 0.1 * back + 0.03 * (i % 2), 0.085 + 0.03 * back, i + 1)
    m.join()
    return m


def boulder():
    """A grey boulder sunk in the grass with a cap of moss, dark iron ore breaking through its
    face toward the camera."""
    m = Model("find_boulder")
    m.rock("crag", (0, 0.2, 0), 0.27, squash=(1.05, 0.95, 0.95), seed=41, rough=0.1)
    m.rock("crag_dark", (-0.16, 0.1, -0.15), 0.14, squash=(1.05, 0.8, 1), seed=42, rough=0.12)
    m.rock("turf", (-0.04, 0.43, -0.04), 0.17, squash=(1.3, 0.3, 1.1), seed=43, rough=0.12, ink=INK_TRIM)
    for i, (x, y, z, r) in enumerate(((0.19, 0.2, 0.14, 0.08), (0.1, 0.31, 0.2, 0.06), (0.24, 0.09, 0.03, 0.06))):
        m.rock("granite_dark", (x, y, z), r, squash=(1, 0.9, 1), seed=44 + i, rough=0.15, ink=INK_TRIM)
    m.rock("steel", (0.215, 0.24, 0.17), 0.028, squash=(1, 1, 1), seed=48, rough=0.0, ink=INK_NONE)
    m.join()
    return m


def chest():
    """An oak chest half sunk in a mound of earth, its lid ajar on a gold glow, banded and locked in
    gold."""
    m = Model("find_chest")
    m.lathe("dirt_dark", (0, 0, 0), [(0.33, 0), (0.27, 0.05), (0.1, 0.07), (0, 0.07)], n=10, ink=INK_TRIM)
    with m.at(0.0, 0.0, 0.0):
        m.block("oak", (0, 0.16, 0), (0.46, 0.22, 0.32), top=(0.96, 0.96), rot=(0, -20, 6), bevel=0.02)
        m.block("lamplight", (0.0, 0.275, 0.0), (0.4, 0.02, 0.26), rot=(0, -20, 6), bevel=0.0, ink=INK_NONE)
        m.block("oak_dark", (0.0, 0.34, -0.08), (0.48, 0.07, 0.28), rot=(-26, -20, 6), bevel=0.02, ink=INK_TRIM)
        for dx in (-0.15, 0.15):
            c, s = math.cos(math.radians(20)), math.sin(math.radians(20))
            m.block("gold", (dx * c, 0.17 + dx * 0.1, -dx * s), (0.05, 0.24, 0.34), rot=(0, -20, 6), bevel=0.0, ink=INK_TRIM)
        m.block("gold_bright", (0.06, 0.2, 0.16), (0.08, 0.09, 0.035), rot=(0, -20, 6), bevel=0.01, ink=INK_TRIM)
    m.join()
    return m


def hare():
    """A brown hare sitting up, facing +z: a round body, a head with two long ears and a white
    scut. About a third of a tile long, so it reads beside a villager."""
    m = Model("critter_hare")
    m.ball("fur", (0, 0.1, -0.03), 0.11, squash=(0.85, 0.85, 1.15), detail=1)
    m.ball("fur", (0, 0.19, 0.09), 0.068, squash=(0.9, 0.95, 1.1), detail=1)
    m.ball("fur_light", (0, 0.07, 0.04), 0.07, squash=(0.8, 0.7, 1.0), detail=1)
    for side in (-1, 1):
        m.block("fur_dark", (side * 0.03, 0.29, 0.07), (0.04, 0.15, 0.03), top=(0.8, 0.8), rot=(-14, 0, side * 10), bevel=0.012, ink=0.8)
        m.rock("eye", (side * 0.045, 0.21, 0.135), 0.014, squash=(1, 1, 1), seed=50, rough=0.0, ink=INK_NONE)
        m.block("fur_dark", (side * 0.06, 0.03, 0.06), (0.045, 0.05, 0.08), bevel=0.012, ink=INK_TRIM)
    m.ball("white", (0, 0.1, -0.15), 0.04, detail=1)
    m.join()
    return m


def robin():
    """A robin standing, facing +z: a round brown body with an orange breast, a short tail and a
    pointed beak."""
    m = Model("critter_robin")
    m.ball("fur_dark", (0, 0.07, -0.01), 0.055, squash=(0.9, 0.9, 1.2), detail=1)
    m.ball("embercloth", (0, 0.07, 0.03), 0.045, squash=(0.85, 0.95, 0.8), detail=1)
    m.ball("fur_dark", (0, 0.12, 0.045), 0.038, detail=1)
    m.block("fur_dark", (0, 0.09, -0.08), (0.04, 0.015, 0.06), rot=(-20, 0, 0), bevel=0.005, ink=INK_TRIM)
    m.cone("oak_pale", (0, 0.118, 0.08), 0.012, 0.03, n=5, rot=(90, 0, 0))
    for side in (-1, 1):
        m.rock("eye", (side * 0.026, 0.13, 0.07), 0.009, squash=(1, 1, 1), seed=60, rough=0.0, ink=INK_NONE)
        m.strut("oak_dark", (side * 0.015, 0.0, 0.0), (side * 0.015, 0.03, 0.0), 0.012, ink=INK_NONE)
    m.join()
    return m


FINDS = {"find_berries": berries, "find_log": log, "find_mushrooms": mushrooms, "find_boulder": boulder, "find_chest": chest}
CRITTERS = {"critter_hare": hare, "critter_robin": robin}
