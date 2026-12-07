"""The three spells (core/Spells.kt) as small emblems, for their icons only: the game draws a spell
as an effect, so these are never exported as models. tools/ui/unit_icons.py renders them with the
troops, in the same framing, light and ink.

They are drawn like the village (docs/ART.md): cut in flat faces, chunky, a few parts in the
palette, and colour that says something. The rally horn is bone with hearth-gold bands, the ember
burst the Hearth's amber and gold, the fog lift the raiders' fog parting round a gold arrow.
"""
import math

import bmesh

import kit
from body import Carved
from kit import g2b


def _sweep(m, mat, path, radius, ts, n=6, ink=1.0):
    """One tube along path(t) in the game's x-y plane, radius(t) wide, sampled at ts, with both ends
    capped, turned in n flat sides: a horn or a band cut like the rest of the village."""
    rings = []
    bm = bmesh.new()
    for i, t in enumerate(ts):
        a, b = path(ts[max(i - 1, 0)]), path(ts[min(i + 1, len(ts) - 1)])
        tx, ty = b[0] - a[0], b[1] - a[1]
        k = math.hypot(tx, ty)
        nx, ny = -ty / k, tx / k
        c, r = path(t), radius(t)
        rings.append([bm.verts.new(g2b(c[0] + r * math.cos(q) * nx, c[1] + r * math.cos(q) * ny, r * math.sin(q)))
                      for q in (2 * math.pi * (j + 0.5) / n for j in range(n))])
    for r0, r1 in zip(rings, rings[1:]):
        for j in range(n):
            bm.faces.new((r0[j], r0[(j + 1) % n], r1[(j + 1) % n], r1[j]))
    bm.faces.new(list(reversed(rings[0])))
    bm.faces.new(rings[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    return m._add("sweep", bm, mat, smooth_angle=1, ink=ink)


def _span(a, b, k):
    return [a + (b - a) * i / k for i in range(k + 1)]


def rally_horn():
    """A war horn of bone curved like a smile, mouthpiece up at the left and bell up at the right,
    with three hearth-gold bands and a gold rim round its dark mouth."""
    m = Carved("rallyhorn")

    def path(t):
        a = math.radians(205 + 135 * t)
        return (0.5 * math.cos(a), 0.5 + 0.5 * math.sin(a))

    def r(t):
        return 0.05 + 0.15 * t ** 1.8

    _sweep(m, "bone", path, r, _span(0.0, 1.0, 9))
    for t0 in (0.08, 0.42, 0.7):
        _sweep(m, "hearthgold", path, lambda t: r(t) + 0.018, _span(t0, t0 + 0.07, 1))
    _sweep(m, "hearthgold", path, lambda t: r(t) + 0.022, _span(0.93, 1.0, 1))
    # The dark mouth inside the bell.
    end, before = path(1.0), path(0.97)
    d = (end[0] - before[0], end[1] - before[1])
    k = math.hypot(*d)
    d = (d[0] / k, d[1] / k)
    _sweep(m, "ash", lambda t: (end[0] + d[0] * t, end[1] + d[1] * t), lambda t: r(1.0) * 0.82, [0.0, 0.012], ink=0.0)


def ember_burst():
    """An ember bursting: a faceted coal of the Hearth's amber with a gold heart, and six shards of
    flame thrown out round it, gold and orange by turns."""
    m = Carved("emberburst")
    c = (0, 0.5, 0)
    m.rock("embercloth", c, 0.24, squash=(1, 1, 1), seed=3, rough=0.1)
    m.rock("hearthgold", (c[0] + 0.06, c[1] + 0.06, c[2] + 0.12), 0.15, squash=(1, 1, 1), seed=5, rough=0.08)
    m.rock("flower", (c[0] + 0.1, c[1] + 0.1, c[2] + 0.2), 0.07, squash=(1, 1, 1), seed=7, rough=0.0)
    for i in range(6):
        a = math.radians(90 + 60 * i + 10)
        dx, dy = math.cos(a), math.sin(a)
        base = (c[0] + dx * 0.2, c[1] + dy * 0.2, c[2] - 0.02)
        # A cone's +y turned onto the shard's direction: roll it about the camera's axis.
        roll = -math.degrees(math.atan2(dx, dy))
        m.cone("hearthgold" if i % 2 else "embercloth", base, 0.11, 0.3 if i % 2 else 0.24, n=4, rot=(0, 0, -roll))


def fog_lift():
    """Fog parting: two banks of the raiders' fog pushed apart, and a hearth-gold arrow rising out of
    the gap between them."""
    m = Carved("foglift")
    m.block("hearthgold", (0, 0.38, 0.12), (0.13, 0.5, 0.13), bevel=0.0)
    m.cone("hearthgold", (0, 0.62, 0.12), 0.21, 0.28, n=4, rot=(0, 45, 0))
    for side in (-1, 1):
        # Each bank is a heap of round lumps, the big one in front, so it reads as cloud, not stone.
        for x, y, z, r, mat in ((0.62, 0.16, -0.04, 0.16, "fog_dark"), (0.5, 0.34, -0.02, 0.15, "fog"),
                                (0.36, 0.2, 0.12, 0.2, "fog")):
            m.ball(mat, (side * x, y, z), r, squash=(1.15, 0.9, 1))


SPELLS = {"rallyhorn": rally_horn, "emberburst": ember_burst, "foglift": fog_lift}
