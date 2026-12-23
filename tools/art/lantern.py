"""The Hearth's lantern, which is the app icon and the lamp by a habit's home, and the mark that says
where the game draws the Hearth's own flame."""
import math

from kit import Model
from parts import cone_roof


def flame_mark(m, y):
    """An empty named flame where the game lights the Hearth's fire (godot/fire.gd)."""
    import bpy
    from kit import g2b
    ob = bpy.data.objects.new("flame", None)
    ob.location = g2b(0, y, 0)
    bpy.context.scene.collection.objects.link(ob)


# The flame of the Hearth and of the flame icon, as an outline in units of its half-width (u) and
# height (v): a tall middle tongue and a shorter one on each side, all round.
_TONGUES_RIGHT = [(0.0, 0.0), (0.32, 0.01), (0.62, 0.07), (0.86, 0.19), (0.98, 0.35), (0.98, 0.5), (0.9, 0.62),
                  (0.8, 0.68), (0.7, 0.66), (0.6, 0.6), (0.5, 0.6), (0.4, 0.68), (0.28, 0.82), (0.16, 0.94), (0.07, 0.99), (0.0, 1.0)]
TONGUES = _TONGUES_RIGHT[:-1] + [(-u, v) for u, v in reversed(_TONGUES_RIGHT[1:])]


def _slab(m, mat, pts, at, depth, rot):
    """A flat plate cut to the outline pts (x, y pairs), depth thick, placed like any part."""
    import bmesh
    from kit import _place, g2b
    bm = bmesh.new()
    face = bm.faces.new([bm.verts.new(g2b(x, y, 0)) for x, y in pts])
    top = bmesh.ops.extrude_face_region(bm, geom=[face])["geom"]
    bmesh.ops.translate(bm, vec=g2b(0, 0, depth), verts=[v for v in top if isinstance(v, bmesh.types.BMVert)])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _place(bm, m._o(at), rot)
    return m._add("flame", bm, mat, soft=False)


def lantern_flame(m, y, w, h, facing=45, tilt=30):
    """The three-tongue flame standing at height y, w wide and h tall: amber, gold and a white core,
    layered towards the viewer. It is flat and turned to face the game camera (game angle facing,
    looking down by tilt), so it reads like the flame icon."""
    def shape(sx, sy, lift=0.0):
        return [(u * w / 2 * sx, lift + v * h * sy) for u, v in TONGUES]
    rot = (-tilt, 90 - facing, 0)
    for mat, pts, dz in (("hearth_amber", shape(1, 1), 0.0), ("hearth_gold", shape(0.68, 0.74, 0.012), 0.012),
                         ("hearth_white", shape(0.38, 0.46, 0.02), 0.024)):
        _slab(m, mat, pts, (0, y, 0), 0.01, rot)
        m.parts[-1].location += _toward(facing, tilt) * dz  # each layer a little nearer the camera


def _toward(facing, tilt):
    """A unit vector in Blender axes from the lantern towards the camera."""
    from kit import g2b
    f, t = math.radians(facing), math.radians(tilt)
    return g2b(math.cos(t) * math.cos(f), math.sin(t), math.cos(t) * math.sin(f))


def lantern():
    """A plump round lantern with the Hearth's flame inside: the app icon, and the lamp the game
    stands by a habit's home (godot/lamps.gd). A fat foot, four stubby posts and a mushroom of a
    roof with a gold knob and a ring to carry it by. Two posts frame the flame for the camera. The
    flame's three tongues are the model's only glowing surfaces, in order outer to inner, as
    lamps.gd finds them."""
    m = Model("lantern")
    r, y0, y1 = 0.27, 0.15, 0.68  # the glass's radius, its bottom and its top
    m.lathe("madder", (0, 0, 0), [(r + 0.07, 0), (r + 0.1, 0.05), (r + 0.06, 0.12), (0, 0.13)], n=48)
    m.lathe("hearthgold", (0, 0.1, 0), [(r + 0.03, 0), (r + 0.03, 0.06), (0, 0.06)], n=48)
    # A dark back, so the flame is the brightest thing inside.
    m.lathe("ash", (0, y0, 0), [(r - 0.04, 0), (r - 0.04, y1 - y0), (r - 0.08, y1 - y0), (r - 0.08, 0)], n=48, turn=135, arc=180)
    for a in (0, 90, 180, 270):
        x, z = math.cos(math.radians(a)) * (r - 0.005), math.sin(math.radians(a)) * (r - 0.005)
        m.capsule("hearthgold_dark", (x, y0 - 0.01, z), (x, y1 + 0.03, z), 0.04)
    m.lathe("hearthgold", (0, y1, 0), [(r + 0.03, 0), (r + 0.03, 0.06), (0, 0.06)], n=48)
    cone_roof(m, "madder", "hearthgold", (0, y1 + 0.03, 0), r + 0.13, 0.27, n=48, thick=0.09)
    m.ring("hearthgold", (0, y1 + 0.5, 0), 0.07, 0.024, n=18, rot=(0, 45, 0))
    lantern_flame(m, y0 + 0.02, 0.46, y1 - y0 - 0.06)
    m.join()
    return m
