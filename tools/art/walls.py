"""Wall pieces. A wall tile is a post at the tile's centre; links join posts on neighbouring tiles.
The game draws a link from each post to the next one in +x (wall_N_x) and in +z (wall_N_z). Light
is baked into the colours, so the z link is its own model rather than the x link turned.

Walls stay low next to buildings, under half a level-1 house, so they read as lines on the grass.
Level 1 is a timber palisade, level 2 stone, level 3 dressed stone with gold. Raider walls lean.
"""
import math

from kit import Model

HEIGHT = {1: 0.44, 2: 0.4, 3: 0.46, 0: 0.46}  # the link's top; posts stand a little higher


def _along(m, alongx, mat, c, size, rot=(0, 0, 0), bevel=0.03):
    """A box laid out along x, or turned to run along z."""
    if alongx:
        m.box(mat, c, size, rot=rot, bevel=bevel)
    else:
        m.box(mat, (c[2], c[1], c[0]), (size[2], size[1], size[0]), rot=(rot[2], rot[1], rot[0]), bevel=bevel)


def _stake(m, x, z, h, r, wood, lean=None):
    """A sharpened stake. A leaning one is a single tapered piece, so its point leans with it."""
    if lean:
        m.cyl(wood, (x, 0, z), r, h + 0.1, n=8, rot=lean, r_top=r * 0.3, bevel=0.012)
        return
    m.cyl(wood, (x, 0, z), r, h, n=8, bevel=0.015)
    m.cone(wood, (x, h, z), r, 0.12, n=8)


def post(level):
    m = Model("rotwall" if level == 0 else f"wall_{level}")
    h = HEIGHT[level]
    if level == 1:
        m.box("stone_dark", (0, 0.04, 0), (0.3, 0.08, 0.3), bevel=0.03)
        _stake(m, 0, 0, h + 0.06, 0.11, "wood")
        m.cyl("darkwood", (0, h * 0.55, 0), 0.125, 0.07, n=10, bevel=0.015)
    elif level == 2:
        m.box("stone_dark", (0, 0.05, 0), (0.36, 0.1, 0.36), bevel=0.03)
        m.box("cobble", (0, (h + 0.08) / 2, 0), (0.3, h + 0.08, 0.3), bevel=0.04)
        m.box("stone_dark", (0, h + 0.1, 0), (0.36, 0.07, 0.36), bevel=0.025)
    elif level == 3:
        m.box("stone_dark", (0, 0.05, 0), (0.38, 0.1, 0.38), bevel=0.03)
        m.box("stone", (0, (h + 0.06) / 2, 0), (0.32, h + 0.06, 0.32), bevel=0.04)
        m.box("gold_dark", (0, h + 0.08, 0), (0.37, 0.06, 0.37), bevel=0.02)
        m.pyramid("gold", (0, h + 0.11, 0), 0.24, 0.24, 0.12)
    else:
        lean = (8, 0, -6)
        _stake(m, 0, 0, h + 0.08, 0.11, "darkwood", lean)
        m.cyl("rot", (0, 0.12, 0), 0.12, 0.07, n=8, rot=lean, bevel=0.012)
    m.join()


def link(level, alongx):
    m = Model(("rotwall" if level == 0 else f"wall_{level}") + ("_x" if alongx else "_z"))
    h = HEIGHT[level]
    if level == 1:
        for i, u in enumerate((-0.25, 0.0, 0.25)):
            x, z = (u, 0) if alongx else (0, u)
            _stake(m, x, z, h - 0.04 * (i % 2), 0.085, "wood")
        _along(m, alongx, "darkwood", (0, h * 0.55, 0.0), (1.0, 0.07, 0.07), bevel=0.02)
    elif level == 2:
        _along(m, alongx, "stone_dark", (0, 0.04, 0), (1.0, 0.08, 0.28), bevel=0.02)
        _along(m, alongx, "cobble", (0, h / 2, 0), (1.0, h - 0.04, 0.22), bevel=0.035)
        _along(m, alongx, "stone_dark", (0, h, 0), (1.0, 0.06, 0.26), bevel=0.02)
    elif level == 3:
        _along(m, alongx, "stone_dark", (0, 0.04, 0), (1.0, 0.08, 0.3), bevel=0.02)
        _along(m, alongx, "stone", (0, h / 2, 0), (1.0, h - 0.04, 0.24), bevel=0.035)
        _along(m, alongx, "gold_dark", (0, h, 0), (1.0, 0.06, 0.28), bevel=0.02)
    else:
        for i, u in enumerate((-0.28, -0.05, 0.2)):
            x, z = (u, 0) if alongx else (0, u)
            lean = (10 * (1 if i % 2 else -1), 0, 0) if alongx else (0, 0, 10 * (1 if i % 2 else -1))
            _stake(m, x, z, h - 0.05 * (i % 2), 0.085, "darkwood", lean)
        _along(m, alongx, "bog_dark", (0, h * 0.45, 0.0), (1.0, 0.07, 0.07), rot=(0, 0, 4), bevel=0.02)
    m.join()


def models():
    """Every wall piece, as build.py's MODELS entries."""
    out = {}
    for level in (0, 1, 2, 3):
        name = "rotwall" if level == 0 else f"wall_{level}"
        out[name] = lambda level=level: post(level)
        out[name + "_x"] = lambda level=level: link(level, True)
        out[name + "_z"] = lambda level=level: link(level, False)
    return out
