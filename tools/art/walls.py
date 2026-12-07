"""Wall pieces. A wall tile is a post at the tile's centre; links join posts on neighbouring tiles.
The game draws a link from each post to the next one in +x (wall_N_x) and in +z (wall_N_z). Light
is baked into the colours, so the z link is its own model rather than the x link turned.

Walls stay low next to buildings, under half a level-1 house, so they read as lines on the grass.
Level 1 is a timber palisade, level 2 field stone, level 3 dressed stone under a gold coping.
Raider walls lean.
"""
from kit import Model
from parts import INK_NONE, INK_TRIM

HEIGHT = {1: 0.44, 2: 0.4, 3: 0.46, 0: 0.46}  # the link's top; posts stand a little higher


def _run(m, alongx, mat, c, size, top=(1.0, 1.0), ink=1.0):
    """A block laid out along x, or turned to run along z."""
    if alongx:
        m.block(mat, c, size, top=top, bevel=0.0, ink=ink)
    else:
        m.block(mat, (c[2], c[1], c[0]), (size[2], size[1], size[0]), top=(top[1], top[0]), bevel=0.0, ink=ink)


def _stake(m, x, z, h, r, mat="oak"):
    """A sharpened stake, turned in one piece."""
    m.lathe(mat, (x, 0, z), [(r, 0), (r, h), (r * 0.3, h + 0.12), (0, h + 0.12)], n=6)


def post(level):
    m = Model("rotwall" if level == 0 else f"wall_{level}")
    h = HEIGHT[level]
    if level == 1:
        _stake(m, 0, 0, h + 0.06, 0.12)
        m.lathe("oak_dark", (0, h * 0.5, 0), [(0.135, 0), (0.135, 0.07)], n=6, ink=INK_NONE)
    elif level in (2, 3):
        m.block("fieldstone", (0, (h + 0.08) / 2, 0), (0.36, h + 0.08, 0.36), top=(0.86, 0.86), bevel=0.02)
        if level == 2:
            m.block("fieldstone_dark", (0, h + 0.11, 0), (0.36, 0.07, 0.36), bevel=0.0, ink=INK_TRIM)
        else:
            m.block("hearthgold_dark", (0, h + 0.1, 0), (0.37, 0.06, 0.37), bevel=0.0, ink=INK_TRIM)
            m.lathe("hearthgold", (0, h + 0.13, 0), [(0.17, 0), (0, 0.13)], n=4, turn=45, ink=INK_TRIM)
    else:
        m.block("bog_dark", (0.02, (h + 0.14) / 2, 0.03), (0.2, h + 0.14, 0.2), top=(0.3, 0.3), rot=(8, 0, -6), bevel=0.0)
        m.block("rot", (0.01, 0.14, 0.015), (0.22, 0.07, 0.22), rot=(8, 0, -6), bevel=0.0, ink=INK_NONE)
    m.join()
    return m


def link(level, alongx):
    m = Model(("rotwall" if level == 0 else f"wall_{level}") + ("_x" if alongx else "_z"))
    h = HEIGHT[level]
    if level == 1:
        for i, u in enumerate((-0.27, 0.0, 0.27)):
            x, z = (u, 0) if alongx else (0, u)
            _stake(m, x, z, h - 0.04 * (i % 2), 0.1)
        _run(m, alongx, "oak_dark", (0, h * 0.5, 0.0), (1.0, 0.07, 0.07), ink=INK_TRIM)
    elif level in (2, 3):
        _run(m, alongx, "fieldstone", (0, h / 2, 0), (1.0, h, 0.26), top=(1.0, 0.86))
        _run(m, alongx, "fieldstone_dark" if level == 2 else "hearthgold_dark", (0, h + 0.02, 0), (1.0, 0.06, 0.27), ink=INK_TRIM)
    else:
        for i, u in enumerate((-0.28, -0.05, 0.2)):
            x, z = (u, 0) if alongx else (0, u)
            lean = (10 * (1 if i % 2 else -1), 0, 0) if alongx else (0, 0, 10 * (1 if i % 2 else -1))
            hh = h - 0.05 * (i % 2) + 0.1
            m.block("bog_dark", (x, hh / 2, z), (0.16, hh, 0.16), top=(0.3, 0.3), rot=lean, bevel=0.0)
        _run(m, alongx, "bog", (0, h * 0.45, 0.0), (1.0, 0.07, 0.07), ink=INK_TRIM)
    m.join()
    return m


def models():
    """Every wall piece, as build.py's MODELS entries."""
    out = {}
    for level in (0, 1, 2, 3):
        name = "rotwall" if level == 0 else f"wall_{level}"
        out[name] = lambda level=level: post(level)
        out[name + "_x"] = lambda level=level: link(level, True)
        out[name + "_z"] = lambda level=level: link(level, False)
    return out
