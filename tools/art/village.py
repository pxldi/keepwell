"""The village's buildings in the new direction (docs/ART.md): roof first, tapered walls, few large
details, stone that climbs the wall with the level. The pilots live here; build.py takes a model
from this file when it is listed in its PILOTS, and from buildings.py otherwise.
"""
import math
import random

from buildings import flame_mark
from kit import Model
from parts import (INK_NONE, INK_TRIM, PAD, TAPER, daub_walls, gable_wall, hat_roof, lit_window, pad, plank_door, stack, woodpile)

def house(level):
    """A cottage under a madder-red roof, its door and a lit attic window in the gable end the
    camera sees. Level 1 is daub on a timber frame with a clay chimney pot and a woodpile; level 2
    stands on a fieldstone footing, with one more course on the roof, shutters, a lit window in the
    long wall and a stone stack."""
    m = Model(f"house_{level}")
    pad(m, 2)
    w, d = (1.28, 0.98) if level == 1 else (1.36, 1.02)
    foot = 0.0 if level == 1 else 0.2
    eave = 0.5 if level == 1 else 0.66
    rise = 0.64 if level == 1 else 0.66
    over, thick = 0.13, 0.09
    # The door's step lies in front of the +x wall, so the house stands back from that edge.
    m.offset = (-0.04 if level == 1 else -0.08, 0.0, 0.0)
    if foot:
        # Stone climbs the wall with the level: none, a footing, then the whole ground floor.
        m.block("fieldstone", (0, PAD + foot / 2, 0), (w + 0.07, foot, d + 0.07), top=(0.97, 0.97))
    daub_walls(m, w, d, PAD + foot, eave - PAD - foot)
    rw, rd, y0 = w * TAPER + 0.04, d * TAPER + over * 2, eave - 0.05
    hat_roof(m, "madder", "madder_dark", (0, y0, 0), rw, rd, rise, hip=0.3, gable=0.4, layers=level, thick=thick)
    gable_wall(m, "daub", rw / 2, y0, d * TAPER / 2 - 0.02, rd, thick, rise, 0.4)
    lit_window(m, rw / 2 + 0.03, y0 + 0.2, 0, w=0.17, h=0.19, facing="x", shutters="madder_dark" if level > 1 else None)
    plank_door(m, w / 2 - 0.005, PAD, 0.1, h=0.34 if level == 1 else 0.42, facing="x")
    if level == 1:
        stack(m, -0.2, 0.98, 0, 0.2, 0.34, mat="daub", cap="oak_dark", pot="madder_dark")
        woodpile(m, -0.1, d / 2 + 0.17, y=PAD, length=0.42)
    else:
        lit_window(m, -0.2, PAD + foot + 0.19, d * 0.97 / 2 + 0.01, w=0.2, h=0.18, shutters="madder_dark")
        stack(m, -0.22, 1.16, 0, 0.27, 0.36)
        with m.at(0.3, PAD, d / 2 + 0.2):
            m.lathe("oak", (0, 0, 0), [(0.1, 0), (0.12, 0.12), (0.1, 0.24), (0, 0.24)], n=8, ink=INK_TRIM)
            m.lathe("oak_dark", (0, 0.09, 0), [(0.125, 0), (0.125, 0.06)], n=8, ink=INK_NONE)
    m.join()
    return m


def _fire_bed(m, y, r, logs, log_r):
    """Ash, embers and logs laid across them; the game draws the flame over it (godot/fire.gd)."""
    m.lathe("ash", (0, y, 0), [(r, 0), (r - 0.03, 0.05), (0, 0.05)], n=10, ink=INK_TRIM)
    m.lathe("ember", (0, y + 0.05, 0), [(r * 0.45, 0), (r * 0.4, 0.03), (0, 0.03)], n=8)
    for i in range(logs):
        a = math.radians(i * 180 / logs + 20)
        run = r * 0.8
        m.log((-math.cos(a) * run, y + 0.05 + log_r, -math.sin(a) * run), (math.cos(a) * run, y + 0.05 + log_r, math.sin(a) * run),
              log_r, ink=INK_TRIM)


def _bench(m, a, r, length, seat=0.11):
    """A split log to sit on, lying across the direction a (degrees) at r from the fire."""
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
    x, z = c * r, s * r
    m.log((x + s * length / 2, PAD + seat, z - c * length / 2), (x - s * length / 2, PAD + seat, z + c * length / 2), seat)


def hall(level):
    """The Hearth: the village's fire and the place round it. Spark (1) is a ring of big field
    stones with split-log seats and a woodpile. Ember (3) is a dressed ring on a broad stone step,
    with a hearth-gold coping, four gold-capped posts and two stone seats. The ring stays under
    HEARTH_TOP and the game draws the flame at the empty named flame."""
    rnd = random.Random(60 + level)
    m = Model(f"hall_{level}")
    pad(m, 3)
    if level < 3:
        r = 0.62
        _fire_bed(m, PAD, r - 0.08, 2, 0.065)
        for i in range(8):
            a = (i + rnd.uniform(-0.12, 0.12)) / 8 * 2 * math.pi
            size = rnd.uniform(0.19, 0.23)
            m.rock("fieldstone" if i % 3 else "fieldstone_dark", (math.cos(a) * r, PAD + size * 0.5, math.sin(a) * r), size,
                   squash=(1.2, 0.8, 1.0), seed=rnd.randrange(999), rot=(0, -math.degrees(a), 0), rough=0.14)
        # Seats on the two far sides, so the fire stays open to the camera.
        _bench(m, 180, 1.08, 0.8)
        _bench(m, 270, 1.08, 0.8)
        woodpile(m, -0.86, 0.92, y=PAD, length=0.4, r=0.075, along="x", rows=(3, 2))
        bed = PAD
    else:
        step, r, wall = 0.1, 0.78, 0.3
        m.lathe(["fieldstone_dark"], (0, PAD, 0), [(1.3, 0), (1.27, step), (0.5, step)], n=16)
        y = PAD + step
        # The ring is one mesh; its twelve blocks differ by colour, not by outline.
        m.lathe(["fieldstone", "fieldstone", "fieldstone_dark"], (0, y, 0),
                [(r + 0.02, 0), (r, wall), (r - 0.2, wall), (r - 0.2, 0.1)], n=12, turn=15)
        m.lathe(["hearthgold", "hearthgold_dark"], (0, y + wall - 0.04, 0),
                [(r + 0.05, 0), (r + 0.05, 0.09), (r - 0.07, 0.09), (r - 0.07, 0.04)], n=12)
        bed = y + 0.08
        _fire_bed(m, bed, r - 0.2, 3, 0.08)
        for i in range(4):
            a = (i + 0.5) / 4 * 2 * math.pi
            x, z = math.cos(a) * 1.08, math.sin(a) * 1.08
            m.block("fieldstone", (x, y + 0.23, z), (0.22, 0.46, 0.22), top=(0.82, 0.82), rot=(0, 45, 0), bevel=0.03)
            m.lathe("hearthgold", (x, y + 0.46, z), [(0.1, 0), (0.1, 0.05), (0.05, 0.12), (0, 0.12)], n=6, turn=30)
        for a in (180, 270):
            # A stone seat with an oak top, bowed round the far side of the ring.
            m.lathe(["fieldstone_dark"], (0, y, 0), [(1.22, 0), (1.22, 0.15), (0.98, 0.15), (0.98, 0)], n=3, turn=a - 22, arc=44)
            m.lathe(["oak"], (0, y + 0.15, 0), [(1.24, 0), (1.24, 0.05), (0.96, 0.05), (0.96, 0)], n=3, turn=a - 23, arc=46, ink=INK_TRIM)
    m.join()
    flame_mark(m, bed + 0.12)
    return m


def _drop(m, x, y, z, r):
    """A dew drop hanging from the silk: it glows, so it gets no outline."""
    m.rock("dew", (x, y, z), r, squash=(0.85, 1.25, 0.85), seed=int(r * 1000), rough=0.0)
    m.rock("dew_light", (x + r * 0.3, y + r * 0.2, z + r * 0.3), r * 0.4, squash=(1, 1, 1), seed=1, rough=0.0)


def farm(level):
    """The dew catcher: a silk web strung from a timber frame under a thatch hood down to two stakes,
    over a stone basin of glowing dew. The web leans towards the camera, because anything hung
    straight under a roof is hidden from above. Level 2 is taller, with stone feet under the posts,
    a second ring in the web, one more course of thatch and a wider basin."""
    m = Model(f"farm_{level}")
    pad(m, 2)
    big = level > 1
    post, span = (0.74, 0.56) if not big else (0.9, 0.6)
    br = 0.44 if not big else 0.5
    rim = 0.2 if not big else 0.24
    back, front, bz = -0.34, 0.6, 0.14  # the frame's line, the stakes' line and the basin's middle
    # The basin: one turned mesh of stone blocks, and the dew in it.
    if big:
        m.lathe(["fieldstone_dark"], (0, PAD, bz), [(br + 0.13, 0), (br + 0.11, 0.08), (br, 0.08)], n=10)
    m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, bz), [(br + 0.06, 0), (br + 0.04, rim), (br - 0.08, rim), (br - 0.08, rim - 0.08)], n=10)
    m.lathe("dew", (0, PAD + rim - 0.07, bz), [(br - 0.08, 0), (0, 0)], n=10)
    m.lathe("dew_light", (0.1, PAD + rim - 0.065, bz + 0.1), [(br * 0.34, 0), (0, 0)], n=8)
    # The frame: two posts that lean in, and a beam across their heads.
    for side in (-1, 1):
        if big:
            m.block("fieldstone", (side * span, PAD + 0.09, back), (0.24, 0.18, 0.24), top=(0.85, 0.85), bevel=0.03)
        m.strut("oak_dark", (side * span, PAD, back), (side * (span - 0.07), PAD + post, back), 0.12, bevel=0.0)
        m.strut("oak_dark", (side * (span + 0.02), PAD, front), (side * (span + 0.02), PAD + 0.26, front - 0.03), 0.1, bevel=0.0, ink=INK_TRIM)
    m.strut("oak_dark", (-span + 0.02, PAD + post - 0.05, back), (span - 0.02, PAD + post - 0.05, back), 0.1, bevel=0.0, ink=INK_TRIM)
    # The hood: the village's roof in thatch, hipped at both ends like a straw hat.
    hat_roof(m, "straw", "straw_dark", (0, PAD + post - 0.03, back - 0.03), span * 2 + 0.34, 0.62, 0.4 if not big else 0.42, hip=0.3, gable=0.0,
             layers=level, thick=0.08, skirt=(0.12, 0.06))

    def on(s, t):
        """A point on the web: s along the frame, t from the beam (0) down to the stakes (1)."""
        return (s, PAD + post - 0.08 + (0.24 - post + 0.08) * t, back + 0.04 + (front - 0.04 - back - 0.04) * t)

    # The web: six spokes from a hub and one or two rings, in silk with no outline, so they stay white.
    reach = span - 0.06
    hub = (0.0, 0.56)
    ends = [(-reach, 1.0), (-reach + 0.1, 0.0), (0.0, 0.0), (reach - 0.1, 0.0), (reach, 1.0), (0.0, 1.0)]
    for e in ends:
        m.strut("silk", on(*hub), on(*e), 0.036, bevel=0.0, ink=INK_NONE)
    for t in ((0.3, 0.58, 0.86) if big else (0.42, 0.8)):
        ring = [(hub[0] + (s_ - hub[0]) * t, hub[1] + (v - hub[1]) * t) for s_, v in ends]
        for a, b in zip(ring, ring[1:] + ring[:1]):
            m.strut("silk", on(*a), on(*b), 0.03, bevel=0.0, ink=INK_NONE)

    def bead(s_, v, r):
        x, y, z = on(s_, v)
        _drop(m, x, y - r * 0.6, z, r)

    bead(hub[0], hub[1], 0.09 if big else 0.08)
    for i in ((0, 1, 3, 4) if big else (0, 4)):
        bead(hub[0] + (ends[i][0] - hub[0]) * 0.8, hub[1] + (ends[i][1] - hub[1]) * 0.8, 0.065)
    # A pail of dew by the basin; level 2 keeps two.
    for k in range(2 if big else 1):
        with m.at(0.64 - 1.28 * k, PAD, 0.1):
            m.lathe("oak", (0, 0, 0), [(0.085, 0), (0.105, 0.16), (0.08, 0.16), (0.08, 0.12)], n=8, ink=INK_TRIM)
            m.lathe("dew", (0, 0.13, 0), [(0.08, 0), (0, 0)], n=8)
    m.join()
    return m
