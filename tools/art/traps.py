"""Traps (core/Traps.kt): hidden from raiders, so they sit low in the grass and read as a patch of
leaves or a buried jar from the owner's camera. Each has an armed and a sprung model; the game swaps
to the sprung one when a raider sets it off, until the owner re-arms it.

A trap fills one tile but stays well inside it, under a third of its width high, so it never hides
a wall or a building next to it.
"""
import math

from kit import Model


def spike(sprung):
    """A pit framed in dark timber. Armed, a mat of leaves on cross sticks covers it; sprung, the mat
    is torn away and the sharpened stakes stand up out of the pit."""
    m = Model("trap_spike_sprung" if sprung else "trap_spike")
    # The frame round the pit.
    for i, (x, z, w, d) in enumerate(((0, -0.28, 0.66, 0.1), (0, 0.28, 0.66, 0.1), (-0.28, 0, 0.1, 0.46), (0.28, 0, 0.1, 0.46))):
        m.box("darkwood", (x, 0.035, z), (w, 0.07, d), bevel=0.02)
    m.box("dirt_dark", (0, 0.01, 0), (0.46, 0.02, 0.46), bevel=0.0)
    if not sprung:
        for a in (25, -25):
            m.box("wood", (0, 0.075, 0), (0.62, 0.025, 0.04), rot=(0, a, 0), bevel=0.008)
        for i, (x, z) in enumerate(((-0.14, -0.12), (0.1, -0.15), (0.16, 0.1), (-0.12, 0.14), (0.0, 0.0), (0.2, -0.02), (-0.2, 0.0))):
            m.ball("leaf_dark" if i % 2 else "leaf", (x, 0.09, z), 0.1, squash=(1.1, 0.25, 0.9), detail=1)
    else:
        rows = (-0.15, 0.0, 0.15)
        for i, x in enumerate(rows):
            for j, z in enumerate(rows):
                h = 0.22 + 0.04 * ((i + j) % 2)
                m.cyl("wood", (x, 0.0, z), 0.028, h, n=6, bevel=0.006)
                m.cone("iron", (x, h, z), 0.028, 0.07, n=6)
        # Bits of the torn mat at the edge.
        m.ball("leaf_dark", (-0.3, 0.06, 0.22), 0.08, squash=(1.1, 0.3, 0.8), detail=1)
        m.ball("leaf", (0.31, 0.06, -0.2), 0.07, squash=(1.1, 0.3, 0.8), detail=1)
    m.join()


def fire_jar(sprung):
    """A clay jar buried to its shoulder, a cork and a short fuse showing. Sprung, only a scorched ring
    and shards are left, with a few embers still glowing."""
    m = Model("trap_fire_sprung" if sprung else "trap_fire")
    m.cyl("dirt_dark", (0, 0.0, 0), 0.27, 0.02, n=14, bevel=0.0)
    if not sprung:
        m.ball("clay", (0, 0.06, 0), 0.19, squash=(1, 0.75, 1), detail=2)
        m.cyl("clay_dark", (0, 0.15, 0), 0.075, 0.06, n=10, bevel=0.012)
        m.cyl("wood", (0, 0.2, 0), 0.06, 0.04, n=10, bevel=0.01)
        m.cyl("leather_dark", (0.02, 0.24, 0), 0.012, 0.08, n=5, rot=(0, 0, -20), bevel=0.0)
        m.ball("ember", (0.045, 0.31, 0), 0.02, detail=1)
        m.cyl("clay_dark", (0, 0.1, 0), 0.19, 0.025, n=14, bevel=0.008)
    else:
        m.cyl("black", (0, 0.012, 0), 0.24, 0.012, n=14, bevel=0.0)
        for k in range(6):
            a = k * math.tau / 6 + 0.3
            r = 0.15 + 0.06 * (k % 2)
            m.box("clay_dark" if k % 2 else "clay", (math.cos(a) * r, 0.03, math.sin(a) * r), (0.08, 0.035, 0.05), rot=(0, math.degrees(a), 12), bevel=0.01)
        for (x, z) in ((0.04, -0.03), (-0.05, 0.05), (0.0, 0.07)):
            m.ball("ember", (x, 0.03, z), 0.025, detail=1)
    m.join()
