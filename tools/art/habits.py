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
