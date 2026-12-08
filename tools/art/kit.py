"""Shared building blocks for Keepwell's models. Runs inside Blender.

Coordinates are the game's: x to the right, y up, z towards the viewer, one unit per tile. The
camera looks from +x/+z, so doors and faces worth seeing point that way. Every shape is bevelled
and smooth-shaded with sharp corners kept, which gives the chunky toy look.
"""
import math
import sys

import bmesh
import bpy
from mathutils import Matrix, Vector

# Every colour in the game. Names say what they are made of, not where they are used.
PALETTE = {
    # Building materials.
    "plaster": "#f1e2bd", "plaster_shade": "#d9c59a", "plaster_rose": "#efcdb9", "plaster_rose_shade": "#d6ad98", "wood": "#a8703e", "cutwood": "#a8703e", "darkwood": "#6b4428", "beam": "#5a3820",
    "thatch": "#e2b356", "thatch_dark": "#b98a3a", "tile": "#d4573c", "tile_dark": "#a63f2c",
    "slate": "#4f6c9a", "slate_dark": "#3b5480", "shingle": "#8a6440", "shingle_dark": "#654528", "smoke": "#4c525c", "smoke_dark": "#363b44", "stone": "#c4bfae", "stone_dark": "#9a9583", "cobble": "#a9a596",
    "rock": "#8f8c80", "rock_dark": "#6e6b61", "window": "#2b3440", "glass": "#ffd977", "door": "#7a4a26",
    "iron": "#7c8790", "steel": "#c9d3db", "gold": "#f4c542", "gold_dark": "#c8962a", "brass": "#d9a441", "bronze_dark": "#7d5424",
    # Living things.
    "skin": "#f2b98f", "skin_dark": "#d99a70", "hair": "#6b3f22", "beard": "#8a5a32", "eye": "#24201c",
    "wolf": "#8d8f96", "wolf_dark": "#5f626b", "wolf_belly": "#c9c6bc", "tongue": "#d9566a",
    # Cloth. The village wears moss and gold; every enemy wears crimson.
    "moss": "#9cc43a", "moss_dark": "#6f9a26", "crimson": "#c0392b", "crimson_dark": "#8e2a20",
    "leather": "#8a5a32", "leather_dark": "#5e3b20", "cloth": "#ece3c8", "hood": "#4d6e2c", "bandit": "#6b5a48",
    # The sleeper's cloak and nightcap (villagers.py).
    "nightcloth": "#4a64b4", "nightcloth_dark": "#34488a",
    # Ground and plants.
    "grass": "#6db33f", "grass_dark": "#5a9c34", "grass_light": "#82c44e", "dirt": "#b48a55", "dirt_dark": "#93693c",
    "turf": "#4c8a34", "turf_dark": "#447f30", "plot": "#5c993b", "plot_dark": "#4f8a34",
    "patch": "#4a7d2f", "patch_dirt": "#7d7238", "patch_rot": "#4f5034",
    "soil": "#7a5232", "ink": "#2b2230", "wheat": "#efc94c", "wheat_dark": "#d0a93a", "leaf": "#4f9a35", "leaf_dark": "#3a7d2b",
    "pine": "#2f7a45", "pine_dark": "#235f36", "trunk": "#6b4428", "water": "#4aa3d8", "water_light": "#8fd0f0",
    "birch": "#ece6d6", "birch_dark": "#3f3a40", "birch_leaf": "#6aa83b", "birch_leaf_dark": "#599537",
    # The firs of the woods round the village. They stand close to the oaks' green, so the woods read as one mass.
    "fir": "#3c8840", "fir_dark": "#327638",
    "flower": "#ffe066", "flower_red": "#f2706a", "fire": "#ff9a3a", "ember": "#ffd27a",
    "hearth_amber": "#ff6a10", "hearth_gold": "#ffb81f", "hearth_white": "#fff1c9", "hearth_flame": "#8fcbff", "granite": "#8d99a8", "granite_dark": "#68748a", "book": "#7a3a8a",
    "white": "#f7f3ea", "black": "#2a2622", "purple": "#7d4fb0", "purple_dark": "#5c3888", "marble": "#ece6d6", "marble_dark": "#c9c1ab",
    # Hearth constructs: what the village makes and wakes with an amber glow.
    "clay": "#c97a4a", "clay_dark": "#9a5636", "clay_light": "#e09a68", "wicker": "#d6ad62", "wicker_dark": "#9c7438",
    "amber": "#ffb43a", "granite": "#a9a69a", "granite_dark": "#7f7c72",
    # Rot and fog: the raiders and everything they hold.
    "rot": "#5b416f", "rot_dark": "#3c2a4c", "rot_light": "#8a68a6", "blight": "#ff4fb4", "fog": "#b3a6c4",
    "fog_dark": "#8d7fa3", "bone": "#e9e1cc", "bog": "#5d6b3c", "bog_dark": "#3f4a28", "fungus": "#c24f7c",
    "fungus_spot": "#f3d9e6", "mire": "#6f7f6a", "mire_dark": "#4d5a4a",
    # The trader and the goal buildings: ember cloth, bell bronze, sand and runes.
    "embercloth": "#d9692e", "embercloth_dark": "#a84a1f", "bronze": "#e3a43c", "bronze_dark": "#a8742a",
    "sand": "#e3c98f", "sand_dark": "#c4a868", "verdigris": "#5fa89a", "verdigris_dark": "#43806f",
    "runestone": "#8e97a0", "runestone_dark": "#6b737c", "rune": "#8ff0d6", "blaze": "#9b6bff", "blaze_white": "#eee4ff",
    # The campaign maps (campaign.py): the Vale's river, the Marsh's dark water and the cloud over
    # places not yet open.
    "river": "#2f6f96", "mere": "#3d6660", "cloud": "#ebe7f3",
    # Dew collectors & gold economy: luminous teal dew, silk strands, and gleaming gold ore.
    "dew": "#4be2ec", "dew_light": "#8bf8ff", "dew_dark": "#2bb5c4", "silk": "#f4efe2",
    "gold_ore": "#f6c83a", "gold_bright": "#fff0a0",
    # The village palette of the new direction (docs/ART.md, Palette): warm and a little greyed, so
    # the roofs' signature colours and the glows are the brightest things in the village.
    "daub": "#f0dfba", "daub_rose": "#eccbb0", "oak": "#9c6b40", "oak_dark": "#5e3d27", "oak_pale": "#cfa672",
    "straw": "#dfb252", "straw_dark": "#b88937", "madder": "#c9573c", "madder_dark": "#a4432f",
    "fieldstone": "#bdb19c", "fieldstone_dark": "#9a8f7c", "ash": "#4b403b", "hearthgold": "#ecb748",
    "hearthgold_dark": "#c18c2f", "lamplight": "#ffcb66", "crag": "#a39a8c", "crag_dark": "#84796c",
    # Roofs of the stores (bark) and of the craft buildings (soot); parts.ROOFS gives every role its roof.
    "bark": "#8a6440", "bark_dark": "#654528", "soot": "#5b5557", "soot_dark": "#403a3e",
    # A door's leaf: oak_dark under its own name, so the stone band, which turns framing to granite, leaves doors wooden.
    "plank": "#5e3d27",
    # The village's small animals (wilds.py): a brown hare and a robin.
    "fur": "#a8825a", "fur_dark": "#6f5039", "fur_light": "#e8dcc4",
}
# Glowing materials: windows at dusk, fire, magic, luminous dew and gleaming gold highlights.
EMISSIVE = {"glass": 0.6, "fire": 2.0, "ember": 2.0, "hearth_amber": 1.1, "hearth_gold": 1.1, "hearth_white": 1.5, "hearth_flame": 1.6, "amber": 2.5, "blight": 2.5, "rune": 1.8, "blaze": 2.0, "blaze_white": 2.0, "dew": 0.65, "dew_light": 1.15, "gold_bright": 0.6,
            "lamplight": 0.9}


def linear(hexstr):
    h = hexstr.lstrip("#")
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    return [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c] + [1.0]


_materials = {}


def material(name):
    if name in _materials and _materials[name].name in bpy.data.materials:
        return _materials[name]
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    p = m.node_tree.nodes["Principled BSDF"]
    p.inputs["Base Color"].default_value = linear(PALETTE[name])
    p.inputs["Roughness"].default_value = 0.85
    p.inputs["Metallic"].default_value = 0.0
    if name in EMISSIVE:
        p.inputs["Emission Color"].default_value = linear(PALETTE[name])
        p.inputs["Emission Strength"].default_value = EMISSIVE[name]
    _materials[name] = m
    return m


def g2b(x, y, z):
    """Game coordinates to Blender's Z-up ones; the glTF exporter turns them back."""
    return Vector((x, -z, y))


def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    _materials.clear()


def _object(name, bm, mat, smooth_angle=40.0):
    me = bpy.data.meshes.new(name)
    # Smooth shading with sharp edges past the angle: bevels catch the light, corners stay crisp.
    for f in bm.faces:
        f.smooth = True
    for e in bm.edges:
        if len(e.link_faces) == 2 and e.calc_face_angle(0) > math.radians(smooth_angle):
            e.smooth = False
    bm.to_mesh(me)
    bm.free()
    me.materials.append(material(mat))
    ob = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(ob)
    return ob


def _bevel(bm, width, segments):
    if width > 0:
        bmesh.ops.bevel(bm, geom=list(bm.edges), offset=width, segments=segments, profile=0.5, affect="EDGES",
                        clamp_overlap=True)


def _place(bm, at, rot, scale=(1, 1, 1)):
    """rot is (pitch, yaw, roll) in degrees: pitch tips +y towards +z, yaw turns about y."""
    rx, ry, rz = (math.radians(a) for a in rot)
    # Game axes in Blender: x -> x, y(up) -> z, z -> -y.
    m = (Matrix.Translation(g2b(*at)) @ Matrix.Rotation(ry, 4, "Z") @ Matrix.Rotation(rx, 4, "X")
         @ Matrix.Rotation(rz, 4, "Y") @ Matrix.Diagonal((scale[0], scale[2], scale[1], 1)))
    bmesh.ops.transform(bm, matrix=m, verts=bm.verts)


class Model:
    """A model under construction: a list of Blender objects in game coordinates."""

    def __init__(self, name):
        self.name = name
        self.parts = []
        # Added to every position, so a group of parts can be built around its own centre.
        self.offset = (0.0, 0.0, 0.0)

    def at(self, x, y, z):
        """with m.at(x, y, z): builds the parts inside around that point."""
        import contextlib

        @contextlib.contextmanager
        def moved():
            old = self.offset
            self.offset = (old[0] + x, old[1] + y, old[2] + z)
            try:
                yield
            finally:
                self.offset = old
        return moved()

    def _o(self, at):
        return (at[0] + self.offset[0], at[1] + self.offset[1], at[2] + self.offset[2])

    def _add(self, name, bm, mat, smooth_angle=40.0, ink=1.0):
        """ink scales the part's outline: 1 is the model's full rim, 0 none (docs/ART.md, Ink)."""
        if ink != 1.0:
            # Stored as what is taken off, so parts without the layer keep the full rim after a join.
            thin = bm.faces.layers.float.new("thin")
            for f in bm.faces:
                f[thin] = 1.0 - ink
        ob = _object(f"{self.name}.{name}", bm, mat, smooth_angle)
        self.parts.append(ob)
        return ob

    def block(self, mat, at, size, top=(1.0, 1.0), rot=(0, 0, 0), bevel=0.04, ink=1.0):
        """A box centred on at whose top is top[0] times as wide and top[1] times as deep as its foot,
        with one chamfer: the tapered, hand-built mass of the new direction."""
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=(size[0], size[2], size[1]), verts=bm.verts)
        for v in bm.verts:
            if v.co.z > 0:
                v.co.x *= top[0]
                v.co.y *= top[1]
        _bevel(bm, min(bevel, min(size) * 0.3), 1)
        _place(bm, self._o(at), rot)
        return self._add("block", bm, mat, ink=ink)

    def hull(self, mat, points, at=(0, 0, 0), rot=(0, 0, 0), bevel=0.0, ink=1.0, flat=False):
        """The convex shape round points, given in game coordinates about at."""
        bm = bmesh.new()
        bmesh.ops.convex_hull(bm, input=[bm.verts.new(g2b(*p)) for p in points])
        bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context="VERTS")
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        if not flat:
            # The hull comes as triangles; flat sides become one face each, so they bevel cleanly.
            bmesh.ops.dissolve_limit(bm, angle_limit=math.radians(1), verts=bm.verts, edges=bm.edges)
        _bevel(bm, bevel, 1)
        _place(bm, self._o(at), rot)
        return self._add("hull", bm, mat, smooth_angle=1 if flat else 40.0, ink=ink)

    def lathe(self, mats, at, profile, n=12, turn=0.0, arc=360.0, ink=1.0):
        """A shape turned about the upright axis through at: profile is (radius, height) points from
        the outside foot upward, and each of the n segments takes the next name in mats, so a ring
        of blocks is one mesh whose blocks differ by colour. arc under 360 gives a closed-ended bow."""
        mats = [mats] if isinstance(mats, str) else list(mats)
        bm = bmesh.new()
        whole = arc >= 360.0
        steps = n if whole else n + 1
        cols = []
        for i in range(steps):
            a = math.radians(turn + arc * i / n)
            cols.append([bm.verts.new(g2b(r * math.cos(a), y, r * math.sin(a))) if r > 1e-6 else None for r, y in profile])
        tips = {j: bm.verts.new(g2b(0, y, 0)) for j, (r, y) in enumerate(profile) if r <= 1e-6}
        for i in range(n):
            a, b = cols[i], cols[(i + 1) % steps]
            for j in range(len(profile) - 1):
                # Wound so a profile that climbs on the outside faces out, and one that runs in faces up.
                quad = [a[j] or tips[j], a[j + 1] or tips[j + 1], b[j + 1] or tips[j + 1], b[j] or tips[j]]
                quad = [v for k, v in enumerate(quad) if v not in quad[:k]]
                if len(quad) >= 3:
                    bm.faces.new(quad).material_index = i % len(mats)
        if not whole:
            for col, sign in ((cols[0], -1), (cols[-1], 1)):
                ring = [v for v in col if v is not None]
                if len(ring) >= 3:
                    f = bm.faces.new(ring)
                    f.normal_update()
                    a = math.radians(turn + (arc if sign > 0 else 0.0))
                    if f.normal.dot(g2b(-math.sin(a), 0, math.cos(a))) * sign < 0:
                        f.normal_flip()
        _place(bm, self._o(at), (0, 0, 0))
        ob = self._add("lathe", bm, mats[0], smooth_angle=1, ink=ink)
        for name in mats[1:]:
            ob.data.materials.append(material(name))
        return ob

    def log(self, a, b, r, bark="oak", cut="oak_pale", n=6, ink=1.0):
        """A log from a to b with pale cut ends, one mesh."""
        a, b = g2b(*self._o(a)), g2b(*self._o(b))
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=n, radius1=r, radius2=r, depth=(b - a).length)
        for f in bm.faces:
            f.material_index = 1 if len(f.verts) == n else 0
        m = Matrix.Translation((a + b) / 2) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()
        bmesh.ops.transform(bm, matrix=m, verts=bm.verts)
        ob = self._add("log", bm, bark, smooth_angle=50, ink=ink)
        ob.data.materials.append(material(cut))
        return ob

    def box(self, mat, at, size, rot=(0, 0, 0), bevel=0.04, seg=2):
        """A box centred on at; size is (width x, height y, depth z)."""
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=(size[0], size[2], size[1]), verts=bm.verts)
        _bevel(bm, min(bevel, min(size) * 0.45), seg)
        _place(bm, self._o(at), rot)
        return self._add("box", bm, mat)

    def cyl(self, mat, at, r, h, n=12, rot=(0, 0, 0), bevel=0.03, seg=2, r_top=None):
        """A cylinder (or frustum with r_top) standing on at."""
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=n, radius1=r,
                              radius2=r if r_top is None else r_top, depth=h)
        bmesh.ops.translate(bm, vec=(0, 0, h / 2), verts=bm.verts)
        if bevel:
            rim = [e for e in bm.edges if len(e.link_faces) == 2 and e.calc_face_angle(0) > math.radians(50)]
            bmesh.ops.bevel(bm, geom=rim, offset=min(bevel, r * 0.4), segments=seg, profile=0.5, affect="EDGES",
                            clamp_overlap=True)
        _place(bm, self._o(at), rot)
        return self._add("cyl", bm, mat, smooth_angle=50)

    def cone(self, mat, at, r, h, n=12, rot=(0, 0, 0)):
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=True, segments=n, radius1=r, radius2=0.0, depth=h)
        bmesh.ops.translate(bm, vec=(0, 0, h / 2), verts=bm.verts)
        _place(bm, self._o(at), rot)
        return self._add("cone", bm, mat, smooth_angle=50)

    def ball(self, mat, at, r, squash=(1, 1, 1), rot=(0, 0, 0), detail=2, smooth=True):
        bm = bmesh.new()
        bmesh.ops.create_icosphere(bm, subdivisions=detail, radius=r)
        _place(bm, self._o(at), rot, squash)
        return self._add("ball", bm, mat, smooth_angle=89 if smooth else 1)

    def ring(self, mat, at, r, tube, n=16, m_tube=8, rot=(0, 0, 0)):
        """A torus standing upright in the x-y plane, centred on at; rot turns it like any part."""
        bm = bmesh.new()
        rows = []
        for i in range(n):
            a = 2 * math.pi * i / n
            ca, sa = math.cos(a), math.sin(a)
            row = []
            for j in range(m_tube):
                b = 2 * math.pi * j / m_tube
                rr = r + tube * math.cos(b)
                row.append(bm.verts.new(g2b(rr * ca, rr * sa, tube * math.sin(b))))
            rows.append(row)
        for i in range(n):
            for j in range(m_tube):
                a, b = rows[i], rows[(i + 1) % n]
                bm.faces.new((a[j], b[j], b[(j + 1) % m_tube], a[(j + 1) % m_tube]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        _place(bm, self._o(at), rot)
        return self._add("ring", bm, mat, smooth_angle=89)

    def rock(self, mat, at, r, squash=(1, 0.7, 1), seed=0, rot=(0, 0, 0), rough=0.18, ink=1.0):
        """A faceted stone: a low icosphere pushed about, flat-shaded."""
        import random
        rnd = random.Random(seed)
        bm = bmesh.new()
        bmesh.ops.create_icosphere(bm, subdivisions=1, radius=r)
        for v in bm.verts:
            v.co *= 1 + rnd.uniform(-rough, rough)
        _place(bm, self._o(at), (rot[0], rot[1] + rnd.uniform(0, 360), rot[2]), squash)
        return self._add("rock", bm, mat, smooth_angle=1, ink=ink)

    def prism(self, mat, at, width, depth, height, rot=(0, 0, 0), overhang=0.0, thick=0.0, bevel=0.03, ridge=0.0):
        """A gable: ridge along x, slopes down to z = +-depth/2. With thick, a slab roof of that thickness."""
        bm = bmesh.new()
        w, d, h = width / 2, depth / 2 + overhang, height
        top = h * (d / (depth / 2)) if overhang else h
        base_y = -(top - h)  # eaves dip below the wall top when the roof overhangs
        if thick:
            # Two slabs meeting at the ridge, so the roof has an edge you can see.
            pts_out = [(-d, base_y), (0, h + ridge), (d, base_y)]
            pts_in = [(-d + thick, base_y), (0, h + ridge - thick * 1.4), (d - thick, base_y)]
            prof = pts_out + pts_in[::-1]
        else:
            prof = [(-d, 0), (0, h), (d, 0)]
        verts_l = [bm.verts.new(g2b(-w, y, z)) for z, y in prof]
        verts_r = [bm.verts.new(g2b(w, y, z)) for z, y in prof]
        bm.faces.new(verts_l[::-1])
        bm.faces.new(verts_r)
        n = len(prof)
        for i in range(n):
            j = (i + 1) % n
            bm.faces.new((verts_l[i], verts_l[j], verts_r[j], verts_r[i]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        _bevel(bm, bevel, 1)
        _place(bm, self._o(at), rot)
        return self._add("prism", bm, mat, smooth_angle=30)

    def pyramid(self, mat, at, width, depth, height, rot=(0, 0, 0), n=4):
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=True, segments=n, radius1=1.0, radius2=0.0, depth=height)
        bmesh.ops.translate(bm, vec=(0, 0, height / 2), verts=bm.verts)
        bmesh.ops.rotate(bm, cent=(0, 0, 0), matrix=Matrix.Rotation(math.pi / 4, 3, "Z"), verts=bm.verts)
        s = math.sqrt(2) / 2
        bmesh.ops.scale(bm, vec=(width * s, depth * s, 1), verts=bm.verts)
        _place(bm, self._o(at), rot)
        return self._add("pyramid", bm, mat, smooth_angle=30)

    def poly(self, mat, at, points, height, rot=(0, 0, 0), bevel=0.02):
        """An extruded flat shape; points are (x, z) pairs in the game plane."""
        bm = bmesh.new()
        lo = [bm.verts.new(g2b(x, 0, z)) for x, z in points]
        hi = [bm.verts.new(g2b(x, height, z)) for x, z in points]
        bm.faces.new(lo)
        bm.faces.new(hi[::-1])
        n = len(points)
        for i in range(n):
            j = (i + 1) % n
            bm.faces.new((lo[i], lo[j], hi[j], hi[i]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        _bevel(bm, bevel, 1)
        _place(bm, self._o(at), rot)
        return self._add("poly", bm, mat)

    def stone_ring(self, at, w, d, h, course=0.16, size=0.26, seed=1, mats=("stone", "stone_dark")):
        """A wall base built from separate rounded stones in courses, around a w x d rectangle."""
        import random
        rnd = random.Random(seed)
        x0, y0, z0 = at
        y = course / 2
        row = 0
        while y < h:
            for side in range(4):
                length = w if side % 2 == 0 else d
                # Odd courses have one stone more, so the joints do not line up.
                k = int(length / size) + 1 + row % 2
                for i in range(k):
                    t = -length / 2 + (i + 0.5) * length / k
                    sw = length / k * 0.96
                    jitter = rnd.uniform(-0.01, 0.01)
                    if side == 0:
                        p, s = (x0 + t, y0 + y, z0 + d / 2), (sw, course * 0.94, 0.12)
                    elif side == 1:
                        p, s = (x0 + w / 2, y0 + y, z0 + t), (0.12, course * 0.94, sw)
                    elif side == 2:
                        p, s = (x0 + t, y0 + y, z0 - d / 2), (sw, course * 0.94, 0.12)
                    else:
                        p, s = (x0 - w / 2, y0 + y, z0 + t), (0.12, course * 0.94, sw)
                    self.box(rnd.choice(mats), (p[0], p[1] + jitter, p[2]), s, bevel=0.03, seg=1)
            y += course
            row += 1

    def strut(self, mat, a, b, w, bevel=0.01, ink=1.0):
        """A square bar of width w from point a to point b, both in game coordinates."""
        a, b = g2b(*self._o(a)), g2b(*self._o(b))
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=(w, w, (b - a).length), verts=bm.verts)
        _bevel(bm, min(bevel, w * 0.45), 2)
        m = Matrix.Translation((a + b) / 2) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()
        bmesh.ops.transform(bm, matrix=m, verts=bm.verts)
        return self._add("strut", bm, mat, ink=ink)

    def fuse(self, parts, name):
        """Unites overlapping parts into one solid mesh with exact booleans, so parts that only touch
        by overlap become one connected surface. Each face keeps its part's material."""
        def box(obs):
            pts = [o.matrix_world @ Vector(c) for o in obs for c in o.bound_box]
            return [min(p[i] for p in pts) for i in range(3)] + [max(p[i] for p in pts) for i in range(3)]

        expect = box(parts)
        base = parts[0]
        for p in parts[1:]:
            mod = base.modifiers.new("fuse", "BOOLEAN")
            mod.operation, mod.solver, mod.object = "UNION", "EXACT", p
            mod.material_mode = "TRANSFER"
            bpy.context.view_layer.objects.active = base
            bpy.ops.object.modifier_apply(modifier=mod.name)
            self.parts.remove(p)
            bpy.data.objects.remove(p)
        base.name = f"{self.name}.{name}"
        # A failed exact boolean can drop whole parts without an error; the bounds show it.
        got = box([base])
        if max(abs(x - y) for x, y in zip(got, expect)) > 1e-3:
            sys.exit(f"fusing {base.name} lost geometry: bounds {got} instead of {expect}")
        return base

    def join(self, name=None, parts=None):
        """Joins parts (all but the ground patch by default) into one object with one primitive per
        material. The patch stays apart because it is lit and the rest is cel."""
        parts = parts or [p for p in self.parts if not p.name.endswith(".patch")]
        joined = {id(p) for p in parts}
        keep = [p for p in self.parts if id(p) not in joined]
        bpy.ops.object.select_all(action="DESELECT")
        for p in parts:
            p.select_set(True)
        bpy.context.view_layer.objects.active = parts[0]
        if len(parts) > 1:
            bpy.ops.object.join()
        ob = bpy.context.view_layer.objects.active
        ob.name = name or self.name
        self.parts = keep + [ob]
        return ob


def islands(ob):
    """How many separate pieces a mesh falls into, after welding vertices that sit on each other."""
    bm = bmesh.new()
    bm.from_mesh(ob.data)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    bm.verts.index_update()
    seen, count = set(), 0
    for v in bm.verts:
        if v.index in seen:
            continue
        count += 1
        stack = [v]
        seen.add(v.index)
        while stack:
            u = stack.pop()
            for e in u.link_edges:
                o = e.other_vert(u)
                if o.index not in seen:
                    seen.add(o.index)
                    stack.append(o)
    bm.free()
    return count


def _cel_material():
    """One unlit material for every non-glowing face, coloured by the mesh's colour attribute, where
    the light is baked in. The renderer ignores vertex colours on lit materials."""
    if "cel" in bpy.data.materials:
        return bpy.data.materials["cel"]
    m = bpy.data.materials.new("cel")
    m.use_nodes = True
    nt = m.node_tree
    col = nt.nodes.new("ShaderNodeVertexColor")
    col.layer_name = "Col"
    out = nt.nodes["Material Output"]
    # A colour wired straight to the output exports as KHR_materials_unlit.
    nt.nodes.remove(nt.nodes["Principled BSDF"])
    nt.links.new(col.outputs["Color"], out.inputs["Surface"])
    return m


# The three light planes of the new direction (docs/ART.md, Light): where a face's turn to the sun
# puts it, how bright it is and how its colour leans. Tops and sun-facing roofs are lit and warm,
# the wall facing +z is half, the wall facing +x is shade and leans to the ink's violet.
PLANES = ((0.7, 1.0, (1.04, 1.0, 0.92)), (0.0, 0.8, (1.0, 0.99, 0.98)), (-2.0, 0.57, (0.9, 0.9, 1.16)))


def cel(upright=False, skip=(), bands=(1.0, 0.78, 0.6), planes=False, flat=False):
    """Bakes cel shading into colour attributes: each face takes one of three light bands from the
    game's sun, and the shade band is cooler. Troops turn, so upright lights them from above and a
    little in front instead of from the sun. Glowing materials keep their own. The launcher icon
    passes harder bands, because at that size the game's soft ones read as flat. planes bakes the
    new direction's three planes instead (PLANES). flat bakes no light at all, for the woods'
    trees, which the game turns and lights itself (godot/forest.gdshader)."""
    to_light = (g2b(0.0, 1.0, 0.35) if upright else g2b(-0.45, 1.0, 0.75)).normalized()
    mat = _cel_material()
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH" and o.name not in skip]:
        me = ob.data
        nm = ob.matrix_world.to_3x3().inverted().transposed()
        attr = me.color_attributes.new("Col", "FLOAT_COLOR", "CORNER")
        if mat.name not in me.materials:
            me.materials.append(mat)
        slot = list(me.materials).index(mat)
        for poly in me.polygons:
            src = me.materials[poly.material_index]
            if src is None or src.name not in PALETTE or src.name in EMISSIVE:
                continue
            base = Vector(linear(PALETTE[src.name])[:3])
            d = (nm @ poly.normal).normalized().dot(to_light)
            if flat:
                c = base
            elif planes:
                # A figure turns, so its planes follow height on the body: the same two cuts the
                # older bands used under the upright light.
                cut = (0.3, -0.1, -2.0) if upright else [p[0] for p in PLANES]
                _, band, lean = next(p for p, c in zip(PLANES, cut) if d > c)
                c = Vector((base.x * band * lean[0], base.y * band * lean[1], base.z * band * lean[2]))
            else:
                band = bands[0] if d > 0.3 else (bands[1] if d > -0.1 else bands[2])
                c = base * band
                if band < 0.7:
                    c = Vector((c.x * 0.88, c.y * 0.93, c.z * 1.12))
            for li in poly.loop_indices:
                attr.data[li].color = (*c, 1.0)
            poly.material_index = slot
        me.color_attributes.active_color = attr


def _thinnest(verts):
    """A loose part's smallest size, measured along its own axes, so a tilted spear counts as thin."""
    import numpy as np
    p = np.array([tuple(v.co) for v in verts])
    if len(p) < 4:
        return 0.0
    p = p - p.mean(axis=0)
    _, axes = np.linalg.eigh(p.T @ p)
    q = p @ axes
    return float(min(q.max(axis=0) - q.min(axis=0)))


def ink(width, skip=()):
    """Gives every mesh an inverted hull: a copy pushed out along its normals, faces turned in and
    drawn in ink with back faces culled, so only a dark rim shows round each shape. Each loose part
    gets at most a third of its smallest size, so small details keep their colour, and glowing parts
    get none."""
    mat = material("ink")
    mat.use_backface_culling = True
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH" and o.name not in skip]:
        bm = bmesh.new()
        bm.from_mesh(ob.data)
        bm.normal_update()
        glowing = {i for i, ms in enumerate(ob.data.materials) if ms and ms.name in EMISSIVE}
        thin = bm.faces.layers.float.get("thin")
        seen, drop = set(), []
        for start in bm.faces:
            if start.index in seen:
                continue
            island, stack = [], [start]
            seen.add(start.index)
            while stack:
                f = stack.pop()
                island.append(f)
                for e in f.edges:
                    for g in e.link_faces:
                        if g.index not in seen:
                            seen.add(g.index)
                            stack.append(g)
            verts = {v for f in island for v in f.verts}
            keep = 1.0 - island[0][thin] if thin else 1.0
            if keep < 0.01 or all(f.material_index in glowing for f in island):
                drop.extend(island)
                continue
            w = min(width * keep, _thinnest(verts) / 3)
            for v in verts:
                v.co += v.normal * w
        if drop:
            bmesh.ops.delete(bm, geom=drop, context="FACES")
        if not bm.faces:
            bm.free()
            continue
        bmesh.ops.reverse_faces(bm, faces=bm.faces)
        for f in bm.faces:
            f.material_index = 0
            f.smooth = True
        me = bpy.data.meshes.new(ob.name + ".ink")
        bm.to_mesh(me)
        bm.free()
        me.materials.append(mat)
        hull = bpy.data.objects.new(ob.name + ".ink", me)
        bpy.context.scene.collection.objects.link(hull)
        hull.parent = ob.parent
        hull.parent_type = ob.parent_type
        if ob.parent_type == "BONE":
            hull.parent_bone = ob.parent_bone
        hull.matrix_parent_inverse = ob.matrix_parent_inverse.copy()
        hull.matrix_basis = ob.matrix_basis.copy()


def drop_undersides(below=-0.5):
    """Deletes the faces that look down more steeply than below from every mesh but the ink hulls.
    The game's camera never sees them. The hulls keep theirs: a hull's underside is what draws the
    outline along a shape's lower edge. Run it after ink()."""
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH" and not o.name.endswith(".ink")]:
        bm = bmesh.new()
        bm.from_mesh(ob.data)
        bm.normal_update()
        up = ob.matrix_world.to_3x3().inverted().transposed()
        bmesh.ops.delete(bm, geom=[f for f in bm.faces if (up @ f.normal).normalized().z < below], context="FACES")
        bm.to_mesh(ob.data)
        bm.free()


def round_normals():
    """Gives every mesh that carries a dome layer (terrain._puff) those normals where the layer is
    set, so a ragged heap of leaves is lit as the round thing it stands for. Run it last: taking
    faces away would shift them."""
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH" and not o.name.endswith(".ink")]:
        me = ob.data
        dome = me.attributes.get("dome")
        if dome is None:
            continue
        own = [n.vector.copy() for n in me.corner_normals]
        want = [dome.data[loop.vertex_index].vector for loop in me.loops]
        me.normals_split_custom_set([w.normalized() if w.length > 0.1 else o for w, o in zip(want, own)])


def export(path, animations=False):
    bpy.ops.export_scene.gltf(
        filepath=str(path), export_format="GLB", export_apply=True, export_yup=True,
        export_animations=animations, export_animation_mode="ACTIONS", export_force_sampling=True,
        export_optimize_animation_size=True, export_def_bones=False, export_materials="EXPORT",
        export_image_format="NONE", export_normals=True, export_texcoords=False, export_cameras=False,
        export_lights=False, export_extras=False, use_selection=False, export_vertex_color="MATERIAL",
    )
