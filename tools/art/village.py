"""The village's buildings in the new direction (docs/ART.md): roof first, tapered walls, few large
details, stone that climbs the wall with the level. The pilots live here; build.py takes a model
from this file when it is listed in its PILOTS, and from buildings.py otherwise.
"""
import math
import random

from buildings import flame_mark
from kit import Model
from parts import (INK_NONE, INK_TRIM, PAD, TAPER, banner_pole, cask, cone_roof, daub_walls, finial, gable_wall, hat_roof, ingots, lamp,
                   lit_window, lodge, pad, pennant, plank_door, sack, stack, woodpile)

def house(level):
    """A cottage under a madder-red roof, its door and a lit attic window in the gable end the
    camera sees. Level 1 is daub on a timber frame with a clay chimney pot and a woodpile; level 2
    stands on a fieldstone footing, with one more course on the roof, shutters, a lit window in the
    long wall and a stone stack. Level 3 has a ground floor of stone under a daub upper floor that
    juts out over it, three courses, a gold finial and a lantern by the door. Level 4 keeps that
    shape, takes the stone band's colours in build.py and hangs a banner."""
    tier = min(level, 3)
    m = Model(f"house_{level}")
    pad(m, 2)
    w, d = ((1.28, 0.98), (1.36, 1.02), (1.36, 1.02))[tier - 1]
    foot = (0.0, 0.2, 0.42)[tier - 1]
    eave = (0.5, 0.66, 0.77)[tier - 1]
    rise = (0.64, 0.66, 0.64)[tier - 1]
    jut = 0.05 if tier == 3 else 0.0  # the upper floor's overhang
    over, thick = 0.13, 0.09
    # The door's step lies in front of the +x wall, so the house stands back from that edge.
    m.offset = ((-0.04, -0.08, -0.08)[tier - 1], 0.0, 0.0)
    if foot:
        # Stone climbs the wall with the level: none, a footing, then the whole ground floor.
        m.block("fieldstone", (0, PAD + foot / 2, 0), (w + 0.07, foot, d + 0.07), top=(0.97, 0.97))
    daub_walls(m, w + jut, d + jut, PAD + foot, eave - PAD - foot)
    rw, rd, y0 = (w + jut) * TAPER + 0.04, (d + jut) * TAPER + over * 2, eave - 0.05
    hat_roof(m, "madder", "madder_dark", (0, y0, 0), rw, rd, rise, hip=0.3, gable=0.4, layers=tier, thick=thick)
    gable_wall(m, "daub", rw / 2, y0, (d + jut) * TAPER / 2 - 0.02, rd, thick, rise, 0.4)
    lit_window(m, rw / 2 + 0.03, y0 + 0.2, 0, w=0.17, h=0.19, facing="x", shutters="madder_dark" if tier > 1 else None)
    door_x = (w + 0.07) / 2 - 0.012 if tier == 3 else w / 2 - 0.005
    plank_door(m, door_x, PAD, 0.1, h=0.34 if tier == 1 else 0.42, facing="x")
    side = (d + jut) * 0.97 / 2 + 0.01  # the long wall the camera sees
    if tier == 1:
        stack(m, -0.2, 0.98, 0, 0.2, 0.34, mat="daub", cap="oak_dark", pot="madder_dark")
        woodpile(m, -0.1, d / 2 + 0.17, y=PAD, length=0.42)
    elif tier == 2:
        lit_window(m, -0.2, PAD + foot + 0.19, side, w=0.2, h=0.18, shutters="madder_dark")
        stack(m, -0.22, 1.16, 0, 0.27, 0.36)
    else:
        lit_window(m, -0.3, PAD + 0.25, (d + 0.07) * 0.985 / 2 + 0.01, w=0.18, h=0.17, frame="fieldstone_dark")
        lit_window(m, -0.06, PAD + foot + 0.19, side, w=0.2, h=0.17, shutters="madder_dark")
        stack(m, -0.24, 1.22, 0, 0.3, 0.42)
        finial(m, rw / 2 - 0.27, y0 + thick + rise + 0.07, 0)
        # A lantern on a bracket by the door.
        m.strut("oak_dark", (door_x, PAD + 0.56, -0.26), (door_x + 0.13, PAD + 0.56, -0.26), 0.05, bevel=0.0, ink=INK_TRIM)
        m.block("lamplight", (door_x + 0.11, PAD + 0.46, -0.26), (0.09, 0.12, 0.09), bevel=0.0, ink=INK_NONE)
    if tier > 1:
        with m.at(0.3, PAD, d / 2 + 0.2):
            m.lathe("oak", (0, 0, 0), [(0.1, 0), (0.12, 0.12), (0.1, 0.24), (0, 0.24)], n=8, ink=INK_TRIM)
            m.lathe("oak_dark", (0, 0.09, 0), [(0.125, 0), (0.125, 0.06)], n=8, ink=INK_NONE)
    if level > 3:
        pennant(m, 0.46, eave - 0.09, (d + jut) * 0.95 / 2 + 0.01, h=0.24, w=0.17)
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
    stones with split-log seats and a woodpile. Kindling (2) has a bigger ring on a paved step and
    a third seat. Ember (3) is a dressed ring on a broad stone step, with a hearth-gold coping,
    four gold-capped posts and two stone seats. Flame (4) is wider and taller with eight posts and
    a banner, and build.py turns it to granite. Blaze (5) stands on marble, burns violet in bowls
    on its posts, has a marble gate on the corner the camera faces and hangs a second banner. The
    ring stays under HEARTH_TOP and the game draws the flame at the empty named flame."""
    rnd = random.Random(60 + level)
    m = Model(f"hall_{level}")
    pad(m, 3)
    if level < 3:
        r = 0.62 if level == 1 else 0.7
        y = PAD
        if level == 2:
            m.lathe(["fieldstone_dark"], (0, PAD, 0), [(1.14, 0), (1.11, 0.06), (0.4, 0.06)], n=14)
            y += 0.06
        _fire_bed(m, y, r - 0.08, level + 1, 0.065)
        n = 8 if level == 1 else 10
        for i in range(n):
            a = (i + rnd.uniform(-0.12, 0.12)) / n * 2 * math.pi
            size = rnd.uniform(0.19, 0.23) + 0.03 * (level - 1)
            m.rock("fieldstone" if i % 3 else "fieldstone_dark", (math.cos(a) * r, y + size * 0.5, math.sin(a) * r), size,
                   squash=(1.2, 0.8, 1.0), seed=rnd.randrange(999), rot=(0, -math.degrees(a), 0), rough=0.14)
        # Seats on the far sides, so the fire stays open to the camera.
        for a in ((180, 270) if level == 1 else (165, 225, 285)):
            _bench(m, a, 1.08 if level == 1 else 1.2, 0.8 if level == 1 else 0.66)
        woodpile(m, -0.86, 0.92, y=PAD, length=0.4, r=0.075, along="x", rows=(3, 2) if level == 1 else (3, 2, 1))
        bed = y
    else:
        grand = level > 3
        step, r, wall = (0.1, 0.78, 0.3) if not grand else (0.12, 0.86, 0.36)
        floor = "marble_dark" if level == 5 else "fieldstone_dark"
        m.lathe([floor], (0, PAD, 0), [(1.3, 0), (1.27, step), (0.5, step)], n=16)
        y = PAD + step
        # The ring is one mesh; its twelve blocks differ by colour, not by outline.
        m.lathe(["fieldstone", "fieldstone", "fieldstone_dark"], (0, y, 0),
                [(r + 0.02, 0), (r, wall), (r - 0.2, wall), (r - 0.2, 0.1)], n=12, turn=15)
        m.lathe(["hearthgold", "hearthgold_dark"], (0, y + wall - 0.04, 0),
                [(r + 0.05, 0), (r + 0.05, 0.09), (r - 0.07, 0.09), (r - 0.07, 0.04)], n=12)
        bed = y + (0.08 if level < 5 else 0.16)
        if level == 5:
            m.lathe(["marble"], (0, y, 0), [(r - 0.2, 0), (r - 0.2, 0.16), (0, 0.16)], n=12, ink=INK_NONE)
        _fire_bed(m, bed, r - (0.2 if level < 5 else 0.3), 3, 0.08)
        posts = 8 if grand else 4
        for i in range(posts):
            a = (i + 0.5) / posts * 2 * math.pi
            x, z = math.cos(a) * (r + 0.29), math.sin(a) * (r + 0.29)
            m.block("fieldstone", (x, y + 0.23, z), (0.22, 0.46, 0.22), top=(0.82, 0.82), rot=(0, 45, 0), bevel=0.03)
            if level == 5:
                # Blaze burns in a gold bowl on every post; the fire glows, so it gets no outline.
                m.lathe("hearthgold", (x, y + 0.46, z), [(0.06, 0), (0.12, 0.07), (0.09, 0.07), (0, 0.04)], n=6, turn=30)
                m.rock("blaze", (x, y + 0.53, z), 0.065, squash=(1, 1.1, 1), seed=i, rough=0.1, ink=INK_NONE)
            else:
                m.lathe("hearthgold", (x, y + 0.46, z), [(0.1, 0), (0.1, 0.05), (0.05, 0.12), (0, 0.12)], n=6, turn=30)
        for a in (180, 270):
            # A stone seat with an oak top, bowed round the far side of the ring.
            half = 22 if not grand else 26
            m.lathe(["fieldstone_dark"], (0, y, 0), [(1.22, 0), (1.22, 0.15), (0.98, 0.15), (0.98, 0)], n=3, turn=a - half, arc=half * 2)
            m.lathe(["oak"], (0, y + 0.15, 0), [(1.24, 0), (1.24, 0.05), (0.96, 0.05), (0.96, 0)], n=3, turn=a - half - 1, arc=half * 2 + 2,
                    ink=INK_TRIM)
        if level == 5:
            # A marble gate on the corner the camera faces, between two posts.
            a = math.pi / 4
            cx, cz, tx, tz = math.cos(a) * (r + 0.2), math.sin(a) * (r + 0.2), -math.sin(a), math.cos(a)
            for side in (-1, 1):
                m.block("marble", (cx + tx * 0.25 * side, y + 0.25, cz + tz * 0.25 * side), (0.13, 0.5, 0.13), top=(0.9, 0.9), rot=(0, -45, 0), bevel=0.02)
            m.block("marble", (cx, y + 0.535, cz), (0.15, 0.07, 0.7), rot=(0, -45, 0), bevel=0.02)
            m.block("hearthgold", (cx, y + 0.545, cz), (0.17, 0.09, 0.12), rot=(0, -45, 0), bevel=0.0, ink=INK_TRIM)
        # Inside the stone band one banner more per level, hung on the ring where the camera sees it.
        for i in range(level - 3):
            if i == 0:
                pennant(m, 0, y + wall - 0.03, r + 0.05, h=0.2, w=0.18)
            else:
                pennant(m, r + 0.05, y + wall - 0.03, 0, facing="x", h=0.2, w=0.18)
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
    a second ring in the web, one more course of thatch and a wider basin. Level 3 is taller again
    on stone piers, with a third course, a gold finial, a fuller web and a cask of dew. Level 4
    keeps that shape, takes the stone band's colours in build.py and hangs a banner."""
    tier = min(level, 3)
    m = Model(f"farm_{level}")
    pad(m, 2)
    big = tier > 1
    post, span = ((0.74, 0.56), (0.9, 0.6), (1.07, 0.6))[tier - 1]
    br = (0.44, 0.5, 0.53)[tier - 1]
    rim = (0.2, 0.24, 0.27)[tier - 1]
    pier = (0.0, 0.18, 0.4)[tier - 1]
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
            m.block("fieldstone", (side * span, PAD + pier / 2, back), (0.24, pier, 0.24), top=(0.85, 0.85), bevel=0.03)
        m.strut("oak_dark", (side * span, PAD, back), (side * (span - 0.07), PAD + post, back), 0.12, bevel=0.0)
        m.strut("oak_dark", (side * (span + 0.02), PAD, front), (side * (span + 0.02), PAD + 0.26, front - 0.03), 0.1, bevel=0.0, ink=INK_TRIM)
    m.strut("oak_dark", (-span + 0.02, PAD + post - 0.05, back), (span - 0.02, PAD + post - 0.05, back), 0.1, bevel=0.0, ink=INK_TRIM)
    # The hood: the village's roof in thatch, hipped at both ends like a straw hat.
    hat_roof(m, "straw", "straw_dark", (0, PAD + post - 0.03, back - 0.03), span * 2 + 0.34, 0.62, 0.4 if not big else 0.42, hip=0.3, gable=0.0,
             layers=tier, thick=0.08, skirt=(0.12, 0.06))
    if tier == 3:
        finial(m, 0, PAD + post + 0.5, back - 0.03)

    def on(s, t):
        """A point on the web: s along the frame, t from the beam (0) down to the stakes (1)."""
        return (s, PAD + post - 0.08 + (0.24 - post + 0.08) * t, back + 0.04 + (front - 0.04 - back - 0.04) * t)

    # The web: six spokes from a hub and one or two rings, in silk with no outline, so they stay white.
    reach = span - 0.06
    hub = (0.0, 0.56)
    ends = [(-reach, 1.0), (-reach + 0.1, 0.0), (0.0, 0.0), (reach - 0.1, 0.0), (reach, 1.0), (0.0, 1.0)]
    for e in ends:
        m.strut("silk", on(*hub), on(*e), 0.036, bevel=0.0, ink=INK_NONE)
    for t in ((0.42, 0.8), (0.3, 0.58, 0.86), (0.24, 0.46, 0.68, 0.9))[tier - 1]:
        ring = [(hub[0] + (s_ - hub[0]) * t, hub[1] + (v - hub[1]) * t) for s_, v in ends]
        for a, b in zip(ring, ring[1:] + ring[:1]):
            m.strut("silk", on(*a), on(*b), 0.03, bevel=0.0, ink=INK_NONE)

    def bead(s_, v, r):
        x, y, z = on(s_, v)
        _drop(m, x, y - r * 0.6, z, r)

    bead(hub[0], hub[1], (0.08, 0.09, 0.1)[tier - 1])
    for i in ((0, 1, 3, 4) if big else (0, 4)):
        bead(hub[0] + (ends[i][0] - hub[0]) * 0.8, hub[1] + (ends[i][1] - hub[1]) * 0.8, 0.065)
    # A pail of dew by the basin; level 2 keeps two, and level 3 a cask in place of the second.
    for k in range(2 if big else 1):
        cask = 1.5 if tier == 3 and k else 1.0
        with m.at(0.66 - 1.32 * k, PAD, 0.1 + 0.4 * (cask - 1)):
            m.lathe("oak", (0, 0, 0), [(0.085 * cask, 0), (0.105 * cask, 0.16 * cask), (0.08 * cask, 0.16 * cask), (0.08 * cask, 0.12 * cask)], n=8,
                    ink=INK_TRIM)
            m.lathe("dew", (0, 0.13 * cask, 0), [(0.08 * cask, 0), (0, 0)], n=8)
    if level > 3:
        pennant(m, span + 0.04, PAD + post - 0.14, back + 0.16, facing="x", h=0.26, w=0.17)
    m.join()
    return m


def _bed(m, mat, outline, y0, y1, shrink=0.86, lean=(0.0, 0.0), tilt=0.0, turf=None):
    """One bed of a crag: the flat-sided rock between the outline (x, z) at y0 and the same outline
    drawn in by shrink about its middle at y1, moved by lean and tilted up to the back. The outline
    must bulge everywhere. turf lays a sod of that colour on the top. Returns where a point lies on
    side i: s along it, t up it."""
    n = len(outline)
    cx, cz = sum(x for x, _ in outline) / n, sum(z for _, z in outline) / n
    foot = [(x, y0, z) for x, z in outline]
    top = [(cx + (x - cx) * shrink + lean[0], y1 - tilt * (z - cz) * shrink, cz + (z - cz) * shrink + lean[1]) for x, z in outline]
    m.hull(mat, foot + top)
    if turf:
        tx, tz = cx + lean[0], cz + lean[1]
        m.hull(turf, [(tx + (x - tx) * f, y + dy, tz + (z - tz) * f) for x, y, z in top for f, dy in ((0.9, -0.02), (0.72, 0.05))], ink=INK_TRIM)

    def on(i, s, t):
        low = [a + (b - a) * s for a, b in zip(foot[i], foot[(i + 1) % n])]
        high = [a + (b - a) * s for a, b in zip(top[i], top[(i + 1) % n])]
        return tuple(a + (b - a) * t for a, b in zip(low, high))

    return on


def _ore(m, at, r, seed):
    """Gold showing in a stone: a lump half sunk in the face, with a bright core towards the camera.
    The core glows, so it gets no outline."""
    m.rock("gold_ore", at, r, squash=(1.0, 0.9, 1.0), seed=seed, rough=0.2, ink=INK_TRIM)
    m.rock("gold_bright", (at[0] + r * 0.4, at[1] + r * 0.3, at[2] + r * 0.4), r * 0.45, squash=(1, 1, 1), seed=seed + 1, rough=0.1, ink=INK_NONE)


def _seam(m, on, side, path, w, seed):
    """A seam of gold across one side of a bed: lumps half sunk in the rock along path, points (s, t)
    on that side, fattest in the middle. One lump glows, so it gets no outline."""
    rnd = random.Random(seed)
    pts = [on(side, s, t) for s, t in path]
    lumps = []
    for a, b in zip(pts, pts[1:]):
        n = max(1, round(math.dist(a, b) / (w * 1.3)))
        lumps += [tuple(p + (q - p) * k / n for p, q in zip(a, b)) for k in range(n)]
    lumps.append(pts[-1])
    for i, at in enumerate(lumps):
        f = 1.0 - abs(i / (len(lumps) - 1) - 0.5) * 0.9
        m.rock("gold_ore", at, w * rnd.uniform(0.8, 1.05) * f, squash=(1, 0.9, 1), seed=seed + i, rough=0.22, ink=INK_TRIM)
    x, y, z = lumps[len(lumps) // 2]
    m.rock("gold_bright", (x + w * 0.5, y + w * 0.4, z + w * 0.5), w * 0.6, squash=(1, 1, 1), seed=seed + 9, rough=0.1, ink=INK_NONE)


# The crag's foot, the same at every level: the rock grows up, not out. Side 1 faces +z and holds
# the mouth, side 2 faces the camera and side 3 faces +x.
CRAG = [(-0.8, -0.2), (-0.62, 0.2), (0.3, 0.2), (0.7, 0.0), (0.78, -0.42), (0.36, -0.78), (-0.56, -0.76)]
SHELF = [(-0.6, -0.26), (-0.44, 0.08), (0.22, 0.1), (0.6, -0.1), (0.66, -0.46), (0.26, -0.74), (-0.44, -0.7)]
CROWN = [(-0.42, -0.3), (-0.3, -0.02), (0.2, 0.0), (0.52, -0.2), (0.56, -0.5), (0.2, -0.7), (-0.3, -0.64)]


def mine(level):
    """The gold mine (lumber in code): a timbered mouth in a grey crag with seams of gold in the
    rock, rails out of the dark, a cart heaped with gold and a pile of nuggets beside it. Level 1 is
    two beds of rock and a bare frame of posts under a log lintel. Level 2 has a taller crown, a
    third seam and stone feet under the posts. Level 3 stands a bed higher, and its mouth is a
    timbered porch on stone feet under a straw roof, with more seams, a bigger cart and cast
    ingots. Level 4 keeps that shape, takes the stone band's colours in build.py and hangs a banner."""
    m = Model(f"lumber_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    big = level >= 3
    mx, face = -0.16, 0.2  # the mouth's middle and the rock face it opens in
    base = (0.7, 0.78, 0.84, 0.84)[level - 1]
    beds = [_bed(m, "crag_dark", CRAG, PAD, base, shrink=0.86)]
    if big:
        beds.append(_bed(m, "crag", SHELF, base - 0.06, 1.22, shrink=0.84, lean=(0.0, -0.03)))
        beds.append(_bed(m, "crag", [(x * 0.85 + 0.02, z * 0.85 - 0.06) for x, z in CROWN], 1.16, 1.54, shrink=0.6, lean=(0.02, -0.04), tilt=0.5,
                         turf="grass_dark"))
    else:
        beds.append(_bed(m, "crag", CROWN, base - 0.06, 1.16 if level == 1 else 1.36, shrink=0.62 if level == 1 else 0.56, lean=(0.02, -0.04), tilt=0.5,
                         turf="grass_dark"))
    _seam(m, beds[0], 2, [(0.12, 0.22), (0.4, 0.42), (0.62, 0.5), (0.88, 0.8)], 0.075, 70)
    _seam(m, beds[0], 3, [(0.15, 0.6), (0.5, 0.42), (0.85, 0.3)], 0.065, 74)
    _seam(m, beds[1], 2, [(0.15, 0.3), (0.5, 0.5), (0.85, 0.56)], 0.07, 78)
    if level == 2:
        _seam(m, beds[1], 3, [(0.2, 0.25), (0.55, 0.45), (0.85, 0.5)], 0.06, 82)
    if big:
        _seam(m, beds[1], 3, [(0.2, 0.3), (0.55, 0.55), (0.85, 0.7)], 0.065, 82)
        _seam(m, beds[2], 2, [(0.15, 0.25), (0.5, 0.45), (0.85, 0.5)], 0.065, 86)
    # The mouth is black with no outline, so it reads as a hole and not as a dark thing.
    mh = 0.56 if not big else 0.62
    post = mh + 0.1
    front = face + (0.07 if not big else 0.22)
    m.block("black", (mx, PAD + mh / 2 + 0.03, (face - 0.09 + front - 0.04) / 2), (0.62, mh + 0.06, front - 0.04 - face + 0.09), top=(0.84, 1.0), bevel=0.0,
            ink=INK_NONE)
    for side in (-1, 1):
        if level > 1:
            # Stone climbs with the level here too: the posts stand on dressed feet.
            m.block("fieldstone", (mx + side * 0.36, PAD + 0.08, front), (0.24, 0.16, 0.22), top=(0.85, 0.85), bevel=0.03)
        m.strut("oak_dark", (mx + side * 0.36, PAD, front), (mx + side * 0.31, PAD + post, front), 0.14, bevel=0.0)
    m.log((mx - 0.5, PAD + post + 0.06, front), (mx + 0.5, PAD + post + 0.06, front), 0.095)
    if big:
        # The porch: a plank wall on the side the camera sees and a straw roof falling to the front.
        m.block("oak", (mx + 0.33, PAD + 0.42, (face + front) / 2), (0.07, 0.84, front - face + 0.02), bevel=0.0, ink=INK_TRIM)
        z0, z1, w, t = 0.08, front + 0.13, 1.0, 0.09
        y1 = PAD + post + 0.1
        y0 = y1 + (z1 - z0) * 0.5
        m.hull("straw", [(mx + sx * w / 2, y + dy, z) for sx in (-1, 1) for z, y in ((z0, y0), (z1, y1)) for dy in (0, t)])
        m.hull("straw", [(mx + sx * (w / 2 + 0.02), y + dy, z) for sx in (-1, 1) for z, y in ((z0, y0 + 0.02), ((z0 + z1) / 2, (y0 + y1) / 2 + 0.02))
                         for dy in (0, t + 0.03)])
        m.log((mx - w / 2 - 0.04, y0 + t + 0.03, z0 + 0.03), (mx + w / 2 + 0.04, y0 + t + 0.03, z0 + 0.03), 0.055, bark="straw_dark", cut="straw_dark")
    if level > 3:
        banner_pole(m, 0.66, 0.2, 0.72)
    # A lantern under the lintel: the mine is lit from inside the dark.
    m.block("oak_dark", (mx, PAD + post - 0.05, front), (0.12, 0.05, 0.12), top=(0.5, 0.5), bevel=0.0, ink=INK_TRIM)
    m.block("lamplight", (mx, PAD + post - 0.14, front), (0.1, 0.12, 0.1), bevel=0.0, ink=INK_NONE)
    # Rails and sleepers are colour only: an outline would turn them into a ladder.
    for z in (0.34, 0.5, 0.66, 0.8):
        m.block("oak_dark", (mx, PAD + 0.02, z), (0.46, 0.04, 0.08), bevel=0.0, ink=INK_NONE)
    for side in (-1, 1):
        m.strut("iron", (mx + side * 0.15, PAD + 0.06, face), (mx + side * 0.15, PAD + 0.06, 0.84), 0.055, bevel=0.0, ink=INK_NONE)
    # The cart: a hopper wider at the lip than at the wheels, heaped over the lip with gold.
    cw, ch, cd = (0.4, 0.2, 0.32) if not big else (0.44, 0.23, 0.32)
    # It stands half in the mouth, so the rails show in front of it.
    with m.at(mx, PAD + 0.07, 0.43 if not big else 0.5):
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.cyl("iron", (sx * 0.15 + 0.025, 0.075, sz * cd * 0.3), 0.075, 0.05, n=8, rot=(0, 0, 90), bevel=0.0)
        m.block("oak", (0, 0.09 + ch / 2, 0), (cw * 0.86, ch, cd * 0.9), top=(1.16, 1.11), bevel=0.02)
        m.block("oak_dark", (0, 0.09 + ch, 0), (cw + 0.03, 0.05, cd + 0.03), bevel=0.0, ink=INK_TRIM)
        m.rock("gold_ore", (0, 0.09 + ch + 0.04, 0), cw * 0.42, squash=(1.05, 0.62, 0.85), seed=91, rough=0.14, ink=INK_TRIM)
        for i, (x, y, z) in enumerate([(-0.07, 0.1, 0.06), (0.08, 0.11, 0.02), (0.0, 0.14, -0.05)]):
            m.rock("gold_bright", (x, 0.09 + ch + y, z), 0.06, squash=(1, 0.9, 1), seed=93 + i, rough=0.15, ink=INK_NONE)
    # The pile beside the rails: nuggets at level 1, a bigger heap and cast ingots at level 3.
    px, pz = 0.44, 0.56
    heap = [(0.0, 0.06, 0.0, 0.11), (0.14, 0.04, 0.08, 0.075), (-0.06, 0.04, 0.13, 0.065)]
    if big:
        heap = [(0.0, 0.08, 0.0, 0.14), (0.16, 0.05, 0.06, 0.09), (-0.08, 0.05, 0.14, 0.08), (0.08, 0.04, 0.17, 0.065)]
    for i, (x, y, z, r) in enumerate(heap):
        m.rock("gold_ore", (px + x, PAD + y, pz + z), r, squash=(1.05, 0.8, 1.0), seed=80 + i, rough=0.16, ink=INK_TRIM)
    m.rock("gold_bright", (px + 0.03, PAD + heap[0][1] + heap[0][3] * 0.6, pz + 0.03), heap[0][3] * 0.45, squash=(1, 0.9, 1), seed=88, rough=0.12, ink=INK_NONE)
    if big:
        for x, y in ((-0.11, 0), (0.11, 0), (0, 1)):
            m.block("gold_ore", (0.6 + x, PAD + 0.04 + 0.075 * y, 0.3), (0.2, 0.075, 0.11), top=(0.82, 0.72), bevel=0.0, ink=INK_TRIM)
    # A loose stone with ore in it on the other side, so the gold is not all on one side of the rails.
    stone = _bed(m, "crag", [(-0.76, 0.5), (-0.62, 0.68), (-0.5, 0.62), (-0.48, 0.46), (-0.64, 0.38)], PAD, 0.24, shrink=0.6, tilt=0.3)
    _ore(m, stone(2, 0.4, 0.6), 0.06, 99)
    m.join()
    return m


def watermill():
    """The watermill: a mill house under straw with a big wheel turning in a stone race of blue
    water along the wall the camera sees, and sacks of flour by the door."""
    m = Model("watermill")
    pad(m, 2)
    with m.at(-0.14, 0, -0.22):
        b = lodge(m, 1.0, 0.8, 0.74, 0.62, "straw", "straw_dark", foot=0.3, layers=2, shutters="straw_dark")
        plank_door(m, b.door_x, PAD, 0.0, h=0.4, facing="x")
        stack(m, -0.24, 1.2, -0.05, 0.24, 0.3)
    # The race: a stone trough with water in it. Water is colour only, like every glow.
    wz = 0.44
    m.block("fieldstone_dark", (-0.14, PAD + 0.05, wz), (1.36, 0.1, 0.4), bevel=0.0)
    m.block("water", (-0.14, PAD + 0.09, wz), (1.3, 0.05, 0.28), bevel=0.0, ink=INK_NONE)
    m.block("water_light", (0.2, PAD + 0.095, wz + 0.03), (0.46, 0.05, 0.09), bevel=0.0, ink=INK_NONE)
    # The wheel: a dark rim, a paler face, a hub and eight paddles.
    wx, wy, r = -0.2, PAD + 0.47, 0.42
    m.cyl("oak_dark", (wx, wy, wz), r, 0.16, n=12, rot=(90, 0, 0), bevel=0.0)
    m.cyl("oak", (wx, wy, wz), r - 0.09, 0.19, n=12, rot=(90, 0, 0), bevel=0.0)
    m.cyl("oak_dark", (wx, wy, wz), 0.09, 0.26, n=8, rot=(90, 0, 0), bevel=0.0)
    for i in range(8):
        a = math.radians(i * 45 + 22.5)
        m.block("oak_pale", (wx + math.cos(a) * r, wy + math.sin(a) * r, wz), (0.1, 0.06, 0.22), rot=(0, 0, math.degrees(a)), bevel=0.0, ink=INK_TRIM)
    sack(m, 0.56, PAD, 0.02, seed=3)
    sack(m, 0.62, PAD, -0.44, s=0.9, seed=5)
    m.join()
    return m


def granary(level):
    """The dew basin (granary in code): a round tank brim-full of glowing dew under a straw cap on
    four posts. Level 1 is a stave tub. Level 2 stands it on a stone foot and adds a spout and a
    bowl. Level 3 is a stone tank with a gold rim on stone piers, with a third course and a gold
    finial. Level 4 keeps that shape, takes the stone band's colours in build.py and flies a banner."""
    tier = min(level, 3)
    m = Model(f"granary_{level}")
    pad(m, 2)
    r = (0.5, 0.53, 0.56)[tier - 1]
    h = (0.36, 0.44, 0.52)[tier - 1]
    eave = (0.74, 0.93, 1.1)[tier - 1]
    y = PAD
    if tier == 2:
        m.lathe(["fieldstone_dark"], (0, PAD, 0), [(r + 0.1, 0), (r + 0.08, 0.14), (r, 0.14)], n=8)
        y += 0.12
    mats = ["oak"] if tier < 3 else ["fieldstone", "fieldstone_dark"]
    m.lathe(mats, (0, y, 0), [(r + 0.03, 0), (r, h - y), (r - 0.09, h - y), (r - 0.09, h - y - 0.08)], n=8)
    if tier < 3:
        for hy in (y + 0.07, h - 0.12):
            m.lathe("oak_dark", (0, hy, 0), [(r + 0.045, 0), (r + 0.04, 0.07)], n=8, ink=INK_NONE)
    else:
        m.lathe(["hearthgold", "hearthgold_dark"], (0, h - 0.03, 0), [(r + 0.03, 0), (r + 0.03, 0.06), (r - 0.1, 0.06)], n=8, ink=INK_TRIM)
    m.lathe("dew", (0, h - 0.06, 0), [(r - 0.09, 0), (0, 0)], n=8, ink=INK_NONE)
    m.lathe("dew_light", (0.12, h - 0.055, 0.12), [(r * 0.36, 0), (0, 0)], n=8, ink=INK_NONE)
    for i in range(4):
        a = math.radians(90 * i)
        x, z = math.cos(a) * (r + 0.1), math.sin(a) * (r + 0.1)
        if tier == 3:
            m.block("fieldstone", (x, PAD + 0.24, z), (0.2, 0.48, 0.2), top=(0.85, 0.85), bevel=0.03)
        m.strut("oak_dark", (x, PAD, z), (x * 0.96, eave + 0.04, z * 0.96), 0.1, bevel=0.0, ink=INK_TRIM)
    cone_roof(m, "straw", "straw_dark", (0, eave, 0), r + 0.2, 0.44, n=8, layers=tier, knob=tier < 3)
    if tier == 3:
        finial(m, 0, eave + 0.5, 0)
    if tier > 1:
        # A spout over a stone bowl on the corner the camera faces.
        bx = (r + 0.2) * 0.72
        m.strut("hearthgold_dark", (bx - 0.2, h - 0.04, bx - 0.2), (bx, PAD + 0.2, bx), 0.07, bevel=0.0, ink=INK_TRIM)
        m.lathe(["fieldstone"], (bx, PAD, bx), [(0.15, 0), (0.16, 0.11), (0.1, 0.11), (0.1, 0.07)], n=8, ink=INK_TRIM)
        m.lathe("dew", (bx, PAD + 0.08, bx), [(0.1, 0), (0, 0)], n=8, ink=INK_NONE)
    if level > 3:
        banner_pole(m, -0.62, 0.62, 0.7)
    m.join()
    return m


def timberyard(level):
    """The gold vault (timberyard in code): a strongroom under straw with a round gold door in the
    gable end and a gold disc over it, and bars of gold stacked outside. Level 1 is oak on a low
    stone foot, level 2 stands on stone to the sill, and level 3 is stone throughout with a third
    course and a gold finial. Level 4 keeps that shape, takes the stone band's colours in build.py
    and hangs a banner."""
    tier = min(level, 3)
    m = Model(f"timberyard_{level}")
    pad(m, 2)
    eave = (0.5, 0.66, 0.77)[tier - 1]
    foot = (0.12, 0.34, 0.0)[tier - 1]
    m.offset = (-0.1, 0.0, -0.08)
    b = lodge(m, 1.2, 0.94, eave, (0.62, 0.64, 0.64)[tier - 1], "straw", "straw_dark", foot=foot, layers=tier,
              wall="oak" if tier < 3 else "fieldstone", posts=tier < 3, attic=False)
    dx = (1.2 + (0.07 if foot else 0.0)) / 2
    dr = (0.19, 0.22, 0.24)[tier - 1]
    m.cyl("fieldstone_dark", (dx, PAD + dr + 0.07, 0.06), dr + 0.06, 0.07, n=10, rot=(0, 0, 90), bevel=0.0)
    m.cyl("hearthgold", (dx + 0.03, PAD + dr + 0.07, 0.06), dr, 0.06, n=10, rot=(0, 0, 90), bevel=0.0)
    m.cyl("iron", (dx + 0.06, PAD + dr + 0.07, 0.06), 0.07, 0.05, n=8, rot=(0, 0, 90), bevel=0.0)
    m.block("fieldstone_dark", (dx + 0.12, PAD + 0.025, 0.06), (0.2, 0.05, 0.5), bevel=0.0, ink=INK_TRIM)
    m.cyl("hearthgold", (b.gable_x + 0.035, b.y0 + 0.24, 0), 0.1, 0.05, n=8, rot=(0, 0, 90), bevel=0.0)
    # The hoard outside, on the side the camera sees.
    z = 0.94 / 2 + 0.2
    ingots(m, -0.2, PAD, z, rows=((2,), (2, 1), (3, 2, 1))[tier - 1])
    if tier > 1:
        ingots(m, 0.32, PAD, z + 0.02, rows=(1,) if tier == 2 else (2, 1), along="z")
    m.rock("gold_bright", (-0.2, PAD + (0.12, 0.2, 0.27)[tier - 1], z), 0.05, squash=(1, 0.8, 1), seed=4, rough=0.1, ink=INK_NONE)
    if tier == 3:
        finial(m, b.ridge - 0.02, b.top + 0.04, 0)
    if level > 3:
        pennant(m, 0.3, eave - 0.1, b.side, h=0.24, w=0.17)
    m.join()
    return m


def emberchest(level):
    """The ember chest on one tile: an oak chest bound in gold, glowing at its seam, on a stone
    step under a small straw cap on four posts. Level 2 hangs lanterns from the posts, level 3 has
    stone posts, a third course and a gold finial. Level 4 keeps that shape, takes the stone band's
    colours in build.py and hangs a banner."""
    tier = min(level, 3)
    m = Model(f"emberchest_{level}")
    pad(m, 1)
    m.block("fieldstone_dark", (0, PAD + 0.04, 0), (0.66, 0.08, 0.66), top=(0.95, 0.95), bevel=0.0)
    y = PAD + 0.08
    eave = (0.74, 0.93, 1.1)[tier - 1]
    m.block("oak", (0, y + 0.1, 0.02), (0.36, 0.2, 0.26), bevel=0.02)
    m.block("ember", (0, y + 0.205, 0.02), (0.37, 0.03, 0.27), bevel=0.0, ink=INK_NONE)
    m.block("oak_dark", (0, y + 0.26, 0.02), (0.38, 0.09, 0.28), top=(0.86, 0.7), bevel=0.0)
    for sx in (-0.11, 0.11):
        m.block("hearthgold", (sx, y + 0.155, 0.02), (0.06, 0.32, 0.29), top=(1.0, 0.76), bevel=0.0, ink=INK_NONE)
    m.block("hearthgold_dark", (0, y + 0.17, 0.165), (0.08, 0.1, 0.04), bevel=0.0, ink=INK_TRIM)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        x, z = sx * 0.26, sz * 0.26
        if tier == 3:
            m.block("fieldstone", (x, y + (eave - y) / 2, z), (0.13, eave - y, 0.13), top=(0.8, 0.8), bevel=0.02)
        else:
            m.strut("oak_dark", (x, y, z), (x * 0.94, eave + 0.03, z * 0.94), 0.085, bevel=0.0, ink=INK_TRIM)
        if tier > 1 and sz > 0:
            lamp(m, x * 0.9, eave - 0.06, z + 0.03, s=0.7)
    cone_roof(m, "straw", "straw_dark", (0, eave, 0), 0.485, 0.42, n=4, layers=tier, skirt=(0.12, 0.06), knob=tier < 3)
    if tier == 3:
        finial(m, 0, eave + 0.48, 0)
    if level > 3:
        pennant(m, 0.29, eave - 0.03, 0.0, facing="x", h=0.2, w=0.13)
    m.join()
    return m


def quarry(level):
    """The quarry of older saves: a rock face cut into steps, with dressed blocks stacked in front.
    Level 2 has a crane, level 3 a higher face and a cart, and level 4 keeps that shape, takes the
    stone band's colours in build.py and flies a banner."""
    tier = min(level, 3)
    m = Model(f"quarry_{level}")
    pad(m, 2, mat="dirt", edge="dirt_dark")
    top = (1.2, 1.4, 1.58)[tier - 1]
    foot = [(-0.8, -0.3), (-0.6, 0.12), (0.2, 0.1), (0.7, -0.3), (0.66, -0.78), (-0.6, -0.8)]
    _bed(m, "crag_dark", foot, PAD, 0.62, shrink=0.88)
    _bed(m, "crag", [(x * 0.8 - 0.06, z * 0.8 - 0.1) for x, z in foot], 0.56, top, shrink=0.74, lean=(-0.05, -0.05), tilt=0.22)
    # The cut steps in the face, paler than the weathered rock.
    m.block("fieldstone", (0.3, PAD + 0.2, 0.02), (0.6, 0.4, 0.42), bevel=0.02)
    m.block("fieldstone", (-0.2, PAD + 0.1, 0.2), (0.5, 0.2, 0.3), bevel=0.02)
    # Dressed blocks waiting in front.
    for i, (x, yy, z) in enumerate([(0.3, 0, 0.62), (0.55, 0, 0.56), (0.42, 1, 0.6)][:tier + 1]):
        m.block("fieldstone", (x, PAD + 0.1 + 0.2 * yy, z), (0.22, 0.2, 0.22), rot=(0, 8 * i, 0), bevel=0.02)
    if tier > 1:
        # The crane: a post, a jib and a block on its rope.
        m.strut("oak_dark", (-0.5, PAD, 0.5), (-0.5, PAD + 0.95, 0.5), 0.11, bevel=0.0)
        m.strut("oak_dark", (-0.56, PAD + 0.9, 0.5), (-0.02, PAD + 1.02, 0.5), 0.09, bevel=0.0, ink=INK_TRIM)
        m.strut("oak_dark", (-0.5, PAD + 0.5, 0.5), (-0.2, PAD + 0.96, 0.5), 0.07, bevel=0.0, ink=INK_TRIM)
        m.strut("oak_pale", (-0.06, PAD + 1.0, 0.5), (-0.06, PAD + 0.5, 0.5), 0.04, bevel=0.0, ink=INK_NONE)
        m.block("fieldstone", (-0.06, PAD + 0.4, 0.5), (0.2, 0.2, 0.2), bevel=0.02)
    if tier > 2:
        cask(m, 0.66, PAD, 0.2, s=0.9)
    if level > 3:
        banner_pole(m, 0.7, 0.72, 0.66)
    m.join()
    return m


def library(level):
    """The library of older saves: a stone hall of learning with tall lit windows, under the
    verdigris roof the scriptorium wears. Level 2 adds a round reading tower, level 3 a third course
    and a gold finial, and level 4 keeps that shape, takes the stone band's colours in build.py and
    hangs a banner."""
    tier = min(level, 3)
    m = Model(f"library_{level}")
    pad(m, 2)
    eave = (0.5, 0.66, 0.77)[tier - 1]
    m.offset = (-0.08, 0.0, 0.0)
    b = lodge(m, 1.3, 0.98, eave, 0.64, "verdigris", "verdigris_dark", layers=tier, wall="fieldstone", posts=False, shutters=None)
    plank_door(m, b.door_x, PAD, 0.1, h=0.4, facing="x")
    for x in (-0.36, 0.0, 0.36):
        lit_window(m, x, PAD + eave * 0.5, b.side + 0.01, w=0.13, h=eave * 0.5, frame="fieldstone_dark")
    if tier > 1:
        with m.at(-0.42, 0, -0.42):
            m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, 0), [(0.25, 0), (0.22, eave + 0.3)], n=8)
            cone_roof(m, "verdigris", "verdigris_dark", (0, PAD + eave + 0.27, 0), 0.32, 0.4, n=8, knob=tier < 3)
            if tier == 3:
                finial(m, 0, PAD + eave + 0.72, 0)
    if level > 3:
        pennant(m, 0.52, eave - 0.1, b.side, h=0.22, w=0.15)
    m.join()
    return m
