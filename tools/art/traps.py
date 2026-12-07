"""Traps (core/Traps.kt): hidden from raiders, so they sit low in the grass and read as a patch of
leaves or a buried jar from the owner's camera. Each has an armed and a sprung model; the game swaps
to the sprung one when a raider sets it off, until the owner re-arms it.

A trap fills one tile but stays well inside it, under a third of its width high, so it never hides
a wall or a building next to it.
"""
import math

from kit import Model
from parts import INK_NONE, INK_TRIM


def spike(sprung):
    """A pit framed in dark timber. Armed, a mat of leaves on cross sticks covers it; sprung, the mat
    is torn away and the sharpened stakes stand up out of the pit."""
    m = Model("trap_spike_sprung" if sprung else "trap_spike")
    m.block("ash", (0, 0.01, 0), (0.5, 0.02, 0.5), bevel=0.0, ink=INK_NONE)
    for x, z, w, d in ((0, -0.28, 0.66, 0.1), (0, 0.28, 0.66, 0.1), (-0.28, 0, 0.1, 0.46), (0.28, 0, 0.1, 0.46)):
        m.block("oak_dark", (x, 0.035, z), (w, 0.07, d), bevel=0.0)
    if not sprung:
        for a in (25, -25):
            m.block("oak", (0, 0.08, 0), (0.62, 0.03, 0.05), rot=(0, a, 0), bevel=0.0, ink=INK_NONE)
        for i, (x, z, r) in enumerate(((-0.12, -0.1, 0.15), (0.13, -0.08, 0.14), (0.02, 0.12, 0.16), (-0.16, 0.14, 0.1), (0.18, 0.14, 0.1))):
            m.rock("leaf_dark" if i % 2 else "leaf", (x, 0.09, z), r, squash=(1.1, 0.22, 0.9), seed=i, rough=0.12, ink=INK_TRIM)
    else:
        for i, (x, z) in enumerate(((-0.13, -0.12), (0.13, -0.1), (0.0, 0.02), (-0.12, 0.14), (0.14, 0.13))):
            h = 0.26 + 0.05 * (i % 2)
            m.block("oak_pale", (x, h / 2, z), (0.08, h, 0.08), top=(0.15, 0.15), bevel=0.0, ink=INK_TRIM)
        m.rock("leaf_dark", (-0.3, 0.06, 0.22), 0.09, squash=(1.1, 0.3, 0.8), seed=7, rough=0.12, ink=INK_TRIM)
        m.rock("leaf", (0.31, 0.06, -0.2), 0.08, squash=(1.1, 0.3, 0.8), seed=8, rough=0.12, ink=INK_TRIM)
    m.join()
    return m


def fire_jar(sprung):
    """A clay jar buried to its shoulder, a cork and a short fuse showing. Sprung, only a scorched ring
    and shards are left, with a few embers still glowing."""
    m = Model("trap_fire_sprung" if sprung else "trap_fire")
    if not sprung:
        m.lathe("dirt_dark", (0, 0, 0), [(0.27, 0), (0.25, 0.02), (0, 0.02)], n=10, ink=INK_NONE)
        m.lathe("clay", (0, 0.0, 0), [(0.2, 0), (0.2, 0.06), (0.13, 0.15), (0.075, 0.17), (0.075, 0.21), (0, 0.21)], n=8)
        m.lathe("clay_dark", (0, 0.05, 0), [(0.21, 0), (0.205, 0.04)], n=8, ink=INK_NONE)
        m.lathe("oak", (0, 0.2, 0), [(0.06, 0), (0.05, 0.04), (0, 0.04)], n=6, ink=INK_TRIM)
        m.strut("ash", (0.0, 0.23, 0), (0.05, 0.31, 0), 0.03, bevel=0.0, ink=INK_NONE)
        m.rock("ember", (0.055, 0.32, 0), 0.03, squash=(1, 1, 1), seed=1, rough=0.0, ink=INK_NONE)
    else:
        m.lathe("ash", (0, 0, 0), [(0.27, 0), (0.24, 0.02), (0, 0.02)], n=10, ink=INK_NONE)
        for k in range(5):
            a = k * math.tau / 5 + 0.3
            r = 0.15 + 0.06 * (k % 2)
            m.block("clay_dark" if k % 2 else "clay", (math.cos(a) * r, 0.04, math.sin(a) * r), (0.1, 0.05, 0.07), top=(0.5, 0.6),
                    rot=(0, math.degrees(a), 12), bevel=0.0, ink=INK_TRIM)
        for x, z in ((0.04, -0.03), (-0.05, 0.05), (0.0, 0.07)):
            m.rock("ember", (x, 0.035, z), 0.03, squash=(1, 0.8, 1), seed=2, rough=0.0, ink=INK_NONE)
    m.join()
    return m
