"""Keepsakes (core/Keepsakes.kt): decorations that mark a milestone in a habit or in focus. They are
ornaments, not working buildings, so they stay lower than the buildings round them and wear the
village's warm stone, gold and ember cloth. Each stands on the trodden patch every building has.
"""
import math

from kit import Model
from parts import PAD, pad


def statue():
    """A habit kept 30 days: a robed figure on a plinth holding a lantern high, a gold plaque on the
    plinth's front where the habit's name is carved (the game shows the name in its sheet)."""
    m = Model("keepsake_statue")
    pad(m, 1)
    m.box("stone_dark", (0, PAD + 0.05, 0), (0.56, 0.1, 0.56), bevel=0.03)
    m.box("stone", (0, PAD + 0.24, 0), (0.44, 0.3, 0.44), bevel=0.035)
    m.box("stone_dark", (0, PAD + 0.42, 0), (0.5, 0.06, 0.5), bevel=0.02)
    m.box("gold", (0, PAD + 0.24, 0.225), (0.26, 0.1, 0.02), bevel=0.008)
    base = PAD + 0.45
    # The figure: a robe that flares to the plinth, shoulders, a hooded head.
    m.cyl("marble", (0, base, 0), 0.15, 0.42, n=12, bevel=0.03, r_top=0.1)
    m.cyl("marble_dark", (0, base, 0), 0.16, 0.05, n=12, bevel=0.015)
    m.ball("marble", (0, base + 0.46, 0), 0.12, squash=(1.25, 0.6, 1.0), detail=2)
    m.ball("marble", (0, base + 0.58, 0), 0.085, detail=2)
    m.ball("marble_dark", (0, base + 0.61, -0.015), 0.095, squash=(1.0, 0.9, 1.05), detail=2)
    # One arm raised, holding a lantern with an ember in it; the other at the side.
    m.strut("marble", (0.1, base + 0.5, 0), (0.2, base + 0.72, 0), 0.07)
    m.cyl("marble", (-0.13, base + 0.25, 0.02), 0.04, 0.22, n=8, rot=(0, 0, 8), bevel=0.01)
    lx, ly = 0.2, base + 0.74
    m.box("bronze_dark", (lx, ly + 0.11, 0), (0.1, 0.025, 0.1), bevel=0.008)
    m.box("glass", (lx, ly + 0.04, 0), (0.07, 0.11, 0.07), bevel=0.01)
    m.box("bronze_dark", (lx, ly - 0.03, 0), (0.1, 0.025, 0.1), bevel=0.008)
    m.ball("ember", (lx, ly + 0.04, 0), 0.025, detail=1)
    m.join()


def fountain():
    """A week with every habit kept: a round stone basin of dew-bright water with a two-tier column
    in the middle, water spilling from the upper bowl."""
    m = Model("keepsake_fountain")
    pad(m, 2)
    m.cyl("stone_dark", (0, PAD, 0), 0.8, 0.08, n=20, bevel=0.02)
    # The basin's rim: two courses of dressed stones round a circle, the upper one offset.
    for course, (y, off) in enumerate(((PAD + 0.13, 0.0), (PAD + 0.25, 0.5))):
        for k in range(14):
            a = (k + off) * math.tau / 14
            mat = "stone_dark" if (k + course) % 2 else "stone"
            m.box(mat, (math.cos(a) * 0.66, y, math.sin(a) * 0.66), (0.17, 0.12, 0.31), rot=(0, -math.degrees(a), 0), bevel=0.03)
    m.cyl("water", (0, PAD + 0.06, 0), 0.6, 0.16, n=20, bevel=0.0)
    m.cyl("dew", (0, PAD + 0.2, 0), 0.52, 0.02, n=20, bevel=0.0)
    # The column and its two bowls.
    m.cyl("stone", (0, PAD + 0.2, 0), 0.11, 0.38, n=12, bevel=0.02)
    m.cyl("stone_dark", (0, PAD + 0.56, 0), 0.34, 0.06, n=16, bevel=0.02, r_top=0.38)
    m.cyl("dew", (0, PAD + 0.61, 0), 0.32, 0.02, n=16, bevel=0.0)
    m.cyl("stone", (0, PAD + 0.6, 0), 0.07, 0.26, n=10, bevel=0.015)
    m.cyl("stone_dark", (0, PAD + 0.84, 0), 0.18, 0.05, n=14, bevel=0.015, r_top=0.2)
    m.ball("dew_light", (0, PAD + 0.93, 0), 0.07, squash=(1, 1.4, 1), detail=2)
    # Streams falling from the upper bowl into the basin.
    for k in range(4):
        a = k * math.tau / 4 + math.pi / 4
        x, z = math.cos(a) * 0.35, math.sin(a) * 0.35
        m.cyl("dew_light", (x, PAD + 0.22, z), 0.022, 0.36, n=6, bevel=0.0)
        m.ball("dew_light", (x, PAD + 0.22, z), 0.05, squash=(1.2, 0.4, 1.2), detail=1)
    # A few flowers at the foot of the basin.
    for i, (x, z) in enumerate(((0.7, 0.45), (-0.55, 0.62), (0.62, -0.55))):
        m.ball("leaf", (x, PAD + 0.05, z), 0.07, squash=(1.2, 0.6, 1.2), detail=1)
        m.ball("flower" if i % 2 else "flower_red", (x, PAD + 0.1, z), 0.035, detail=1)
    m.join()


def banner():
    """A hundred focus sessions: a tall pole on a stone foot flying a long ember-cloth banner with a
    gold flame on it, the flag of the village's effort."""
    m = Model("keepsake_banner")
    pad(m, 1)
    m.box("stone_dark", (0, PAD + 0.06, 0), (0.4, 0.12, 0.4), bevel=0.03)
    m.box("stone", (0, PAD + 0.16, 0), (0.28, 0.1, 0.28), bevel=0.025)
    m.cyl("darkwood", (-0.12, PAD + 0.2, 0), 0.035, 1.2, n=8, bevel=0.01)
    m.ball("gold", (-0.12, PAD + 1.43, 0), 0.05, detail=1)
    # The crossbar and the cloth hanging from it, ending in a swallowtail.
    m.box("darkwood", (0.04, PAD + 1.3, 0), (0.38, 0.04, 0.04), bevel=0.01)
    m.box("embercloth", (0.06, PAD + 0.98, 0), (0.3, 0.6, 0.025), bevel=0.01)
    m.box("embercloth_dark", (-0.02, PAD + 0.62, 0), (0.14, 0.14, 0.025), rot=(0, 0, 20), bevel=0.008)
    m.box("embercloth_dark", (0.14, PAD + 0.62, 0), (0.14, 0.14, 0.025), rot=(0, 0, -20), bevel=0.008)
    # The flame on the cloth, on both faces.
    for side in (1, -1):
        zf = side * 0.02
        m.ball("gold", (0.06, PAD + 0.96, zf), 0.07, squash=(0.8, 1.1, 0.25), detail=1)
        m.cone("gold", (0.06, PAD + 1.0, zf), 0.05, 0.14, n=6, rot=(0, 0, 0))
        m.ball("ember", (0.06, PAD + 0.95, zf * 1.4), 0.03, squash=(1, 1, 0.4), detail=1)
    m.join()


def arch():
    """A routine kept whole on 14 days: two stone pillars joined by a timber arch, lanterns glowing
    on the pillars and one hanging under the crown."""
    m = Model("keepsake_arch")
    pad(m, 2)
    for x in (-0.58, 0.58):
        m.box("stone_dark", (x, PAD + 0.06, 0), (0.3, 0.12, 0.3), bevel=0.03)
        m.box("stone", (x, PAD + 0.52, 0), (0.22, 0.82, 0.22), bevel=0.03)
        m.box("stone_dark", (x, PAD + 0.96, 0), (0.28, 0.06, 0.28), bevel=0.02)
        # A lantern on each pillar.
        m.box("bronze_dark", (x, PAD + 1.01, 0), (0.12, 0.03, 0.12), bevel=0.008)
        m.box("glass", (x, PAD + 1.1, 0), (0.09, 0.14, 0.09), bevel=0.01)
        m.pyramid("bronze_dark", (x, PAD + 1.17, 0), 0.14, 0.14, 0.08)
    # The arch: timber beams from point to point along a curve from pillar to pillar.
    n = 6
    pts = [(0.58 * math.cos(math.pi * (1 - i / n)), PAD + 1.0 + 0.3 * math.sin(math.pi * i / n)) for i in range(n + 1)]
    for i in range(n):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        for z in (-0.05, 0.05):
            m.strut("wood" if i % 2 else "darkwood", (x0, y0, z), (x1, y1, z), 0.09)
    # The lantern under the crown on a short chain.
    m.cyl("iron", (0, PAD + 1.12, 0), 0.01, 0.14, n=5, bevel=0.0)
    m.box("bronze_dark", (0, PAD + 1.1, 0), (0.1, 0.025, 0.1), bevel=0.008)
    m.box("glass", (0, PAD + 1.03, 0), (0.08, 0.11, 0.08), bevel=0.01)
    m.box("bronze_dark", (0, PAD + 0.96, 0), (0.1, 0.025, 0.1), bevel=0.008)
    # Ivy climbing the pillars.
    for i, (x, y) in enumerate(((-0.47, 0.3), (-0.48, 0.62), (0.47, 0.45), (0.48, 0.78))):
        m.ball("leaf_dark" if i % 2 else "leaf", (x, PAD + y, 0.08), 0.07, squash=(0.7, 1.2, 0.6), detail=1)
    m.join()
