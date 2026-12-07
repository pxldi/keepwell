"""Keepsakes (core/Keepsakes.kt): decorations that mark a milestone in a habit or in focus. They are
ornaments, not working buildings, so they stay lower than the buildings round them and wear the
village's warm stone, gold and ember cloth. Each stands on the trodden patch every building has.
"""
import math

from kit import Model
from parts import INK_NONE, INK_TRIM, PAD, lamp, pad


def statue():
    """A habit kept 30 days: a robed figure on a plinth holding a lantern high, a gold plaque on the
    plinth's front where the habit's name is carved (the game shows the name in its sheet)."""
    m = Model("keepsake_statue")
    pad(m, 1)
    m.block("fieldstone_dark", (0, PAD + 0.05, 0), (0.64, 0.1, 0.64), top=(0.95, 0.95), bevel=0.0)
    m.block("fieldstone", (0, PAD + 0.26, 0), (0.5, 0.34, 0.5), top=(0.9, 0.9), bevel=0.02)
    m.block("hearthgold", (0, PAD + 0.27, 0.235), (0.26, 0.14, 0.04), bevel=0.0, ink=INK_TRIM)
    y = PAD + 0.43
    # The figure: a robe, shoulders and a hooded head, all of one pale stone.
    m.lathe("marble", (0, y, 0), [(0.17, 0), (0.12, 0.34), (0.15, 0.4), (0.06, 0.46), (0, 0.46)], n=8)
    m.rock("marble", (0, y + 0.53, 0.01), 0.1, squash=(1, 1.05, 1), seed=5, rough=0.05)
    m.strut("marble", (0.1, y + 0.36, 0.04), (0.2, y + 0.62, 0.1), 0.085, bevel=0.0)
    lamp(m, 0.2, y + 0.8, 0.1, s=0.9)
    m.join()
    return m


def fountain():
    """A week with every habit kept: a round stone basin of dew-bright water with a column in the
    middle, water spilling from its bowl."""
    m = Model("keepsake_fountain")
    pad(m, 2)
    m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, 0), [(0.7, 0), (0.67, 0.2), (0.54, 0.2), (0.54, 0.12)], n=12)
    m.lathe("water", (0, PAD + 0.13, 0), [(0.54, 0), (0, 0)], n=12, ink=INK_NONE)
    m.lathe("water_light", (0.1, PAD + 0.135, 0.1), [(0.26, 0), (0, 0)], n=10, ink=INK_NONE)
    m.lathe("fieldstone", (0, PAD + 0.1, 0), [(0.14, 0), (0.09, 0.34), (0.3, 0.46), (0.3, 0.52), (0.2, 0.52), (0.2, 0.47)], n=8)
    m.lathe("water", (0, PAD + 0.58, 0), [(0.2, 0), (0, 0)], n=8, ink=INK_NONE)
    m.lathe("fieldstone", (0, PAD + 0.57, 0), [(0.06, 0), (0.05, 0.16), (0, 0.2)], n=6, ink=INK_TRIM)
    # Water falling from the bowl's lip, where the camera sees it.
    for a in (20, 70):
        x, z = math.cos(math.radians(a)) * 0.3, math.sin(math.radians(a)) * 0.3
        m.strut("water_light", (x, PAD + 0.56, z), (x * 1.06, PAD + 0.14, z * 1.06), 0.06, bevel=0.0, ink=INK_NONE)
    for i, a in enumerate((35, 150, 250)):
        m.rock("flower_red" if i % 2 else "flower", (math.cos(math.radians(a)) * 0.82, PAD + 0.04, math.sin(math.radians(a)) * 0.82), 0.06,
               squash=(1, 0.7, 1), seed=i, rough=0.1, ink=INK_TRIM)
    m.join()
    return m


def banner():
    """A hundred focus sessions: a tall pole on a stone foot flying a long ember-cloth banner with
    a gold flame on it, the flag of the village's effort."""
    m = Model("keepsake_banner")
    pad(m, 1)
    m.block("fieldstone", (0, PAD + 0.08, 0), (0.44, 0.16, 0.44), top=(0.7, 0.7), bevel=0.02)
    m.strut("oak_dark", (0, PAD + 0.1, 0), (0, PAD + 1.42, 0), 0.07, bevel=0.0)
    m.lathe("hearthgold", (0, PAD + 1.4, 0), [(0.06, 0), (0.05, 0.08), (0, 0.11)], n=6, ink=INK_TRIM)
    m.strut("oak_dark", (-0.02, PAD + 1.32, 0.03), (0.3, PAD + 1.32, 0.03), 0.05, bevel=0.0, ink=INK_TRIM)
    # The cloth hangs flat towards the camera, forked at its foot.
    x0, x1, top, low = 0.04, 0.3, PAD + 1.3, PAD + 0.62
    prof = [(x0, top), (x1, top), (x1, low), ((x0 + x1) / 2, low + 0.1), (x0, low)]
    for a, b in ((0, 3), (3, 2)):
        pass
    m.hull("embercloth", [(x, y, z) for x, y in (prof[0], prof[1], prof[2], prof[4]) for z in (0.03, 0.07)], ink=INK_TRIM)
    m.hull("embercloth_dark", [(x, y, z) for x, y in ((x0, low), (x1, low), ((x0 + x1) / 2, low - 0.02)) for z in (0.035, 0.065)] +
           [(x0, low - 0.1, 0.05), (x1, low - 0.1, 0.05)], ink=INK_TRIM)
    cx, cy = (x0 + x1) / 2, (top + low) / 2 + 0.04
    m.hull("hearthgold", [(cx + u, cy + v, z) for u, v in ((0, 0.14), (0.07, -0.02), (0, -0.1), (-0.07, -0.02)) for z in (0.07, 0.085)], ink=INK_NONE)
    m.join()
    return m


def arch():
    """A routine kept whole on 14 days: two stone pillars joined by a timber arch, lanterns glowing
    on the pillars and one hanging under the crown."""
    m = Model("keepsake_arch")
    pad(m, 2)
    for sx in (-1, 1):
        x = sx * 0.56
        m.block("fieldstone_dark", (x, PAD + 0.05, 0), (0.36, 0.1, 0.36), bevel=0.0)
        m.block("fieldstone", (x, PAD + 0.48, 0), (0.28, 0.8, 0.28), top=(0.85, 0.85), bevel=0.02)
        m.block("fieldstone_dark", (x, PAD + 0.9, 0), (0.3, 0.06, 0.3), bevel=0.0, ink=INK_TRIM)
        lamp(m, x, PAD + 1.08, 0)
    # The arch: five oak pieces from pillar to pillar.
    pts = [(math.cos(math.radians(a)) * 0.56, PAD + 0.92 + math.sin(math.radians(a)) * 0.4) for a in range(180, -1, -36)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        m.strut("oak", (x0, y0, 0), (x1, y1, 0), 0.12, bevel=0.0)
    lamp(m, 0, PAD + 1.24, 0)
    m.join()
    return m
