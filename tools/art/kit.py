"""Shared building blocks for Keepwell's models. Runs inside Blender.

Coordinates are the game's: x to the right, y up, z towards the viewer, one unit per tile. The
camera looks from +x/+z, so doors and faces worth seeing point that way. Every part is a lump of
clay: its edges are rounded, its shading is smooth and nothing has an outline (docs/ART.md).
"""
import math
import sys

import bmesh
import bpy
from mathutils import Matrix, Vector

# Every colour in the game. Names say what they are made of, not where they are used.
PALETTE = {
    # Building materials.
    "plaster": "#fbe9d0", "plaster_shade": "#ead7ad", "plaster_rose": "#f9d2c3", "plaster_rose_shade": "#ecc4b0", "wood": "#d29a6a", "cutwood": "#d29a6a", "darkwood": "#a87b5c", "beam": "#98735b",
    "thatch": "#f6c973", "thatch_dark": "#dbad64", "tile": "#fe8367", "tile_dark": "#db745f",
    "slate": "#7f9fe3", "slate_dark": "#607fc8", "shingle": "#b99370", "shingle_dark": "#9f7d60", "smoke": "#828893", "smoke_dark": "#727881", "stone": "#d8d3c3", "stone_dark": "#bcb7a5", "cobble": "#c6c2b3",
    "rock": "#b4b1a5", "rock_dark": "#9d9a90", "window": "#697380", "glass": "#ffe5a5", "door": "#b1805d",
    "iron": "#aab4c4", "steel": "#d7e1e9", "gold": "#ffd05e", "gold_dark": "#e6ab42", "brass": "#f2bf64", "bronze_dark": "#d19d5b",
    # Living things.
    "skin": "#ffd0b0", "skin_dark": "#efb08c", "hair": "#a9704c", "beard": "#bc8b65", "eye": "#43353b",
    "wolf": "#b1b3ba", "wolf_dark": "#90949d", "wolf_belly": "#dbd8ce", "tongue": "#fe8391",
    # Cloth. The village wears moss and gold; every enemy wears crimson.
    "moss": "#a5d65c", "moss_dark": "#83b944", "crimson": "#ee7261", "crimson_dark": "#cb6659",
    "leather": "#c79468", "leather_dark": "#a8795c", "cloth": "#f4ebd1", "hood": "#7fa061", "bandit": "#9e8d7b",
    # The sleeper's cloak and nightcap (villagers.py).
    "nightcloth": "#7f9df0", "nightcloth_dark": "#6b86d8",
    # Ground and plants.
    "grass": "#8fd267", "grass_dark": "#82c362", "grass_light": "#9ede6f", "dirt": "#d7ad7a", "dirt_dark": "#c0966b",
    "turf": "#93c47c", "turf_dark": "#8fc078", "plot": "#9ac984", "plot_dark": "#96c680",
    "patch": "#83c069", "patch_dirt": "#c9a273", "patch_rot": "#9c93a8",
    "soil": "#bd9170", "ink": "#3a3140", "wheat": "#fdd967", "wheat_dark": "#e9c35f", "leaf": "#7fc86c", "leaf_dark": "#66b05c",
    "pine": "#5aa97d", "pine_dark": "#48916a", "trunk": "#b07f5c", "water": "#7ccbf0", "water_light": "#b9e6fa",
    "birch": "#f3edde", "birch_dark": "#7b767d", "birch_leaf": "#a9d66f", "birch_leaf_dark": "#92c35e",
    # The firs of the woods round the village. They stand close to the oaks' green, so the woods read as one mass.
    "fir": "#5fb283", "fir_dark": "#4c9a70",
    "blush": "#f79a8c", "flower": "#ffea99", "flower_red": "#ff9f98", "fire": "#ffa24a", "ember": "#ffd27a",
    "hearth_amber": "#ff8a3a", "hearth_gold": "#ffc13d", "hearth_white": "#fff4d5", "hearth_flame": "#a3d5ff", "granite": "#b9c3d6", "granite_dark": "#98a4bd", "book": "#b071c0",
    "white": "#f9f5ed", "black": "#40363c", "purple": "#b48ce6", "purple_dark": "#9a7bd0", "marble": "#f6f0e6", "marble_dark": "#dcd2c4",
    # Hearth constructs: what the village makes and wakes with an amber glow.
    "clay": "#e59a6c", "clay_dark": "#c17a52", "clay_light": "#f6bb90", "wicker": "#efca88", "wicker_dark": "#d0a566",
    "amber": "#ffbe54", "granite": "#b9c3d6", "granite_dark": "#98a4bd",
    # Rot and fog: the raiders and everything they hold.
    "rot": "#a48ad2", "rot_dark": "#8670b8", "rot_light": "#cbb4ea", "blight": "#ff74c4", "fog": "#e0d7ee",
    "fog_dark": "#c0b4d6", "bone": "#f8efdc", "bog": "#a9ba7c", "bog_dark": "#8b9c66", "fungus": "#f58aae",
    "fungus_spot": "#fbe2ee", "mire": "#a9b8a6", "mire_dark": "#8d9c8d",
    # The trader and the goal buildings: ember cloth, bell bronze, sand and runes.
    "embercloth": "#ff8f5c", "embercloth_dark": "#e87848", "bronze": "#fbbe60", "bronze_dark": "#d19d5b",
    "sand": "#f2d9a2", "sand_dark": "#dec386", "verdigris": "#72ccb7", "verdigris_dark": "#50ab97",
    "runestone": "#b0b9c1", "runestone_dark": "#98a0a9", "rune": "#9ffae1", "blaze": "#b08bff", "blaze_white": "#f2ebff",
    # The campaign maps (campaign.py): the Vale's river, the Marsh's dark water and the cloud over
    # places not yet open.
    "river": "#7cc4e8", "mere": "#7fb9b0", "cloud": "#fbf8ff",
    # Dew collectors & gold economy: luminous teal dew, silk strands, and gleaming gold ore.
    "dew": "#6af2fb", "dew_light": "#b1faff", "dew_dark": "#5dd3e1", "silk": "#f8f3e6",
    "gold_ore": "#ffd35a", "gold_bright": "#fff4ba",
    # The village palette of the new direction (docs/ART.md, Palette): warm and a little greyed, so
    # the roofs' signature colours and the glows are the brightest things in the village.
    "daub": "#fbe9d0", "daub_rose": "#f9d2c3", "oak": "#c58f63", "oak_dark": "#a06f50", "oak_pale": "#ecd0a6",
    "straw": "#f8cb66", "straw_dark": "#e2a94a", "madder": "#f1826b", "madder_dark": "#d9644f",
    "fieldstone": "#dcd3c8", "fieldstone_dark": "#bfb4a7", "ash": "#7a6a66", "hearthgold": "#ffcb5e",
    "hearthgold_dark": "#eba940", "lamplight": "#ffd982", "crag": "#c6bbb2", "crag_dark": "#a89c92",
    # Roofs of the stores (bark) and of the craft buildings (soot); parts.ROOFS gives every role its roof.
    "bark": "#c99167", "bark_dark": "#a8734e", "soot": "#948a9b", "soot_dark": "#766c7f",
    # A door's leaf: oak_dark under its own name, so the stone band, which turns framing to granite, leaves doors wooden.
    "plank": "#ad7350",
    # The village's small animals (wilds.py): a brown hare and a robin.
    "fur": "#cda881", "fur_dark": "#a5856e", "fur_light": "#f1e6cf",
    # The animals that move in with the gifts (friends.py).
    "cream": "#fdf0dc", "spine": "#a07860", "spine_tip": "#c79c7c", "squirrel": "#e08a55", "squirrel_tip": "#f7b483",
    "fox": "#ff9a58", "fox_sock": "#7d5748", "duck": "#ffdf6b", "duck_dark": "#f7c84e", "bill": "#ff9d42",
    "cat": "#a7a3c4", "cat_dark": "#837fa5", "owl": "#c69a78", "owl_dark": "#a67c5e", "badger": "#a3a4b4", "badger_dark": "#5b566b",
    "wool": "#fff8ec", "lamb_face": "#f3d3bd", "lamb_leg": "#d9b19b", "fawn": "#d99e6c", "bear": "#b98763", "bear_light": "#f0d2b2",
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


# How far a hard edge is rounded, in tiles, and the most of a part's thickness that takes.
ROUND = 0.06
ROUND_SHARE = 0.34
# A part thinner than this is a flat patch or a strand and keeps its edges.
FLAT = 0.024


def soften(bm, width=ROUND):
    """Rounds every hard edge, as a thumb rounds clay. A small part is rounded by a share of its own
    thickness, so it keeps its shape."""
    thin = _thinnest(bm.verts)
    offset = min(width, thin * ROUND_SHARE)
    if thin < FLAT or offset < 0.004:
        return
    hard = [e for e in bm.edges if len(e.link_faces) == 2 and e.calc_face_angle(0) > math.radians(34)]
    if hard:
        bmesh.ops.bevel(bm, geom=hard, offset=offset, segments=4 if offset > 0.08 else 3 if offset > 0.045 else 2, profile=0.5, affect="EDGES",
                        clamp_overlap=True)


def _object(name, bm, mat):
    me = bpy.data.meshes.new(name)
    for f in bm.faces:
        f.smooth = True
    bm.to_mesh(me)
    bm.free()
    me.materials.append(material(mat))
    ob = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(ob)
    return ob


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

    def _add(self, name, bm, mat, soft=ROUND):
        """Every part goes through here, so every part is rounded alike. A part that comes round
        already passes soft=False."""
        if soft:
            soften(bm, soft)
        ob = _object(f"{self.name}.{name}", bm, mat)
        self.parts.append(ob)
        return ob

    def block(self, mat, at, size, top=(1.0, 1.0), rot=(0, 0, 0), round=ROUND):
        """A box centred on at whose top is top[0] times as wide and top[1] times as deep as its foot.
        round is how far its edges are rounded, at most a third of its thickness."""
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=(size[0], size[2], size[1]), verts=bm.verts)
        for v in bm.verts:
            if v.co.z > 0:
                v.co.x *= top[0]
                v.co.y *= top[1]
        _place(bm, self._o(at), rot)
        return self._add("block", bm, mat, soft=round)

    def hull(self, mat, points, at=(0, 0, 0), rot=(0, 0, 0)):
        """The convex shape round points, given in game coordinates about at."""
        bm = bmesh.new()
        bmesh.ops.convex_hull(bm, input=[bm.verts.new(g2b(*p)) for p in points])
        bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context="VERTS")
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        # The hull comes as triangles; flat sides become one face each, so they round cleanly.
        bmesh.ops.dissolve_limit(bm, angle_limit=math.radians(1), verts=bm.verts, edges=bm.edges)
        _place(bm, self._o(at), rot)
        return self._add("hull", bm, mat)

    def lathe(self, mats, at, profile, n=12, turn=0.0, arc=360.0, plain=False):
        """A shape turned about the upright axis through at: profile is (radius, height) points from
        the outside foot upward, and each of the n segments takes the next name in mats, so a ring
        of blocks is one mesh whose blocks differ by colour. arc under 360 gives a closed-ended bow.
        Anything rounder than a square is turned finely enough to look thrown on a wheel, unless
        plain keeps it at n sides and unrounded, for the trees that are planted by the hundred."""
        mats = [mats] if isinstance(mats, str) else list(mats)
        if n > 4 and not plain:
            wide = max(r for r, _ in profile)
            fine = 1 if n >= 20 else 2 if n >= 10 or wide < 0.12 else 3
            n *= fine
            mats = [mat for mat in mats for _ in range(fine)] if len(set(mats)) > 1 else mats[:1]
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
        ob = self._add("lathe", bm, mats[0], soft=False if plain else ROUND)
        for name in mats[1:]:
            ob.data.materials.append(material(name))
        return ob

    def log(self, a, b, r, bark="oak", cut="oak_pale", n=10):
        """A log from a to b with pale cut ends, one mesh."""
        a, b = g2b(*self._o(a)), g2b(*self._o(b))
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=n, radius1=r, radius2=r, depth=(b - a).length)
        for f in bm.faces:
            f.material_index = 1 if len(f.verts) == n else 0
        m = Matrix.Translation((a + b) / 2) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()
        bmesh.ops.transform(bm, matrix=m, verts=bm.verts)
        ob = self._add("log", bm, bark)
        ob.data.materials.append(material(cut))
        return ob

    def capsule(self, mat, a, b, r, n=10):
        """A roll of clay from a to b with round ends."""
        a, b = g2b(*self._o(a)), g2b(*self._o(b))
        length = (b - a).length
        bm = bmesh.new()
        prof = [(math.cos(e) * r, -math.sin(e) * r) for e in (math.radians(k) for k in (68, 40, 12))]
        prof += [(q, length - y) for q, y in reversed(prof)]
        rings = [[bm.verts.new((q * math.cos(2 * math.pi * i / n), q * math.sin(2 * math.pi * i / n), y)) for i in range(n)] for q, y in prof]
        ends = bm.verts.new((0, 0, -r)), bm.verts.new((0, 0, length + r))
        for lo, hi in zip(rings, rings[1:]):
            for i in range(n):
                bm.faces.new((lo[i], lo[(i + 1) % n], hi[(i + 1) % n], hi[i]))
        for i in range(n):
            bm.faces.new((rings[0][(i + 1) % n], rings[0][i], ends[0]))
            bm.faces.new((rings[-1][i], rings[-1][(i + 1) % n], ends[1]))
        m = Matrix.Translation(a) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()
        bmesh.ops.transform(bm, matrix=m, verts=bm.verts)
        return self._add("capsule", bm, mat, soft=False)

    def box(self, mat, at, size, rot=(0, 0, 0)):
        """A box centred on at; size is (width x, height y, depth z)."""
        return self.block(mat, at, size, rot=rot)

    def cyl(self, mat, at, r, h, n=12, rot=(0, 0, 0), r_top=None):
        """A cylinder (or frustum with r_top) standing on at."""
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=max(n, 10 if r < 0.06 else 14 if r < 0.2 else 20), radius1=r,
                              radius2=r if r_top is None else r_top, depth=h)
        bmesh.ops.translate(bm, vec=(0, 0, h / 2), verts=bm.verts)
        _place(bm, self._o(at), rot)
        return self._add("cyl", bm, mat)

    def cone(self, mat, at, r, h, n=12, rot=(0, 0, 0)):
        """A cone with a blunt, rounded tip."""
        n = max(n, 10 if r < 0.08 else 16)
        prof = [(1.0, 0.0), (0.3, 0.7), (0.17, 0.86), (0.08, 0.92), (0.0, 0.94)]
        bm = bmesh.new()
        rings = [[bm.verts.new((k * r * math.cos(2 * math.pi * i / n), k * r * math.sin(2 * math.pi * i / n), y * h)) for i in range(n)]
                 for k, y in prof[:-1]]
        tip = bm.verts.new((0, 0, prof[-1][1] * h))
        bm.faces.new(rings[0][::-1])
        for lo, hi in zip(rings, rings[1:]):
            for i in range(n):
                bm.faces.new((lo[i], lo[(i + 1) % n], hi[(i + 1) % n], hi[i]))
        for i in range(n):
            bm.faces.new((rings[-1][i], rings[-1][(i + 1) % n], tip))
        _place(bm, self._o(at), rot)
        return self._add("cone", bm, mat)

    def ball(self, mat, at, r, squash=(1, 1, 1), rot=(0, 0, 0), fine=False):
        """A ball, pressed flat or long by squash. fine rounds a small one for a close look."""
        bm = bmesh.new()
        bmesh.ops.create_icosphere(bm, subdivisions=3 if fine or r >= 0.2 else 2, radius=r)
        _place(bm, self._o(at), rot, squash)
        return self._add("ball", bm, mat, soft=False)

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
        return self._add("ring", bm, mat, soft=False)

    def rock(self, mat, at, r, squash=(1, 0.7, 1), seed=0, rot=(0, 0, 0), rough=0.18):
        """A pebble: a ball pressed about by a thumb a few times, smooth all over."""
        import random
        rnd = random.Random(seed)
        bm = bmesh.new()
        bmesh.ops.create_icosphere(bm, subdivisions=2 if r < 0.3 else 3, radius=r)
        dents = [(Vector((rnd.gauss(0, 1), rnd.gauss(0, 1), rnd.gauss(0, 1))).normalized(), rnd.uniform(-rough, rough)) for _ in range(9)]
        for v in bm.verts:
            u = v.co.normalized()
            v.co *= 1 + sum(k * max(0.0, u.dot(d)) ** 3 for d, k in dents)
        _place(bm, self._o(at), (rot[0], rot[1] + rnd.uniform(0, 360), rot[2]), squash)
        return self._add("rock", bm, mat, soft=False)

    def prism(self, mat, at, width, depth, height, rot=(0, 0, 0), overhang=0.0, thick=0.0, ridge=0.0):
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
        _place(bm, self._o(at), rot)
        return self._add("prism", bm, mat)

    def pyramid(self, mat, at, width, depth, height, rot=(0, 0, 0), n=4):
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=True, segments=n, radius1=1.0, radius2=0.0, depth=height)
        bmesh.ops.translate(bm, vec=(0, 0, height / 2), verts=bm.verts)
        bmesh.ops.rotate(bm, cent=(0, 0, 0), matrix=Matrix.Rotation(math.pi / 4, 3, "Z"), verts=bm.verts)
        s = math.sqrt(2) / 2
        bmesh.ops.scale(bm, vec=(width * s, depth * s, 1), verts=bm.verts)
        _place(bm, self._o(at), rot)
        return self._add("pyramid", bm, mat)

    def poly(self, mat, at, points, height, rot=(0, 0, 0)):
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
                    self.box(rnd.choice(mats), (p[0], p[1] + jitter, p[2]), s)
            y += course
            row += 1

    def strut(self, mat, a, b, w):
        """A bar of width w from point a to point b, both in game coordinates."""
        a, b = g2b(*self._o(a)), g2b(*self._o(b))
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=(w, w, (b - a).length), verts=bm.verts)
        m = Matrix.Translation((a + b) / 2) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()
        bmesh.ops.transform(bm, matrix=m, verts=bm.verts)
        return self._add("strut", bm, mat)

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


def _clay_material():
    """One unlit material for every part that does not glow, coloured by the mesh's colour attribute.
    The game's own shader lights it (godot/clay.gdshader)."""
    if "clay_body" in bpy.data.materials:
        return bpy.data.materials["clay_body"]
    m = bpy.data.materials.new("clay_body")
    m.use_nodes = True
    nt = m.node_tree
    col = nt.nodes.new("ShaderNodeVertexColor")
    col.layer_name = "Col"
    out = nt.nodes["Material Output"]
    # A colour wired straight to the output exports as KHR_materials_unlit.
    nt.nodes.remove(nt.nodes["Principled BSDF"])
    nt.links.new(col.outputs["Color"], out.inputs["Surface"])
    return m


# What a corner that sees no sky at all is multiplied by: a warm plum, never grey.
CREVICE = Vector((0.46, 0.31, 0.33))
RAYS = 28


def _sky_dirs():
    """Directions spread evenly over the half sphere round +z, more of them near its middle."""
    out = []
    for i in range(RAYS):
        z = math.sqrt(1 - (i + 0.5) / RAYS)
        a = i * 2.399963
        r = math.sqrt(1 - z * z)
        out.append(Vector((r * math.cos(a), r * math.sin(a), z)))
    return out


def clay(skip=(), reach=0.55, fine=0.3, shade=1.0):
    """Finishes every mesh as clay. Normals are smoothed over the whole of each part, weighted by the
    faces' size, so flat sides stay flat and the rounded edges carry the turn. Soft contact shade,
    where parts meet each other and the ground, is measured with rays up to reach long and baked
    into the colour attribute. fine splits long edges so that shade has somewhere to fall."""
    from mathutils.bvhtree import BVHTree
    mat = _clay_material()
    obs = [o for o in bpy.context.scene.objects if o.type == "MESH" and o.name not in skip]
    verts, polys = [], []
    for ob in obs:
        me = ob.data
        bm = bmesh.new()
        bm.from_mesh(me)
        bmesh.ops.triangulate(bm, faces=[f for f in bm.faces if len(f.verts) > 4])
        if fine:
            for _ in range(3):
                long = [e for e in bm.edges if e.calc_length() > fine]
                if not long:
                    break
                bmesh.ops.subdivide_edges(bm, edges=long, cuts=1, use_grid_fill=True)
        bmesh.ops.triangulate(bm, faces=bm.faces)
        for f in bm.faces:
            f.smooth = True
        for e in bm.edges:
            e.smooth = True
        bm.to_mesh(me)
        bm.free()
        base = len(verts)
        verts += [ob.matrix_world @ v.co for v in me.vertices]
        polys += [[base + i for i in p.vertices] for p in me.polygons]
    tree = BVHTree.FromPolygons(verts, polys) if polys else None
    dirs = _sky_dirs()
    for ob in obs:
        me = ob.data
        soft = [Vector() for _ in me.vertices]
        for p in me.polygons:
            for i in p.vertices:
                soft[i] += p.normal * p.area
        soft = [n.normalized() if n.length > 1e-12 else Vector((0, 0, 1)) for n in soft]
        nm = ob.matrix_world.to_3x3().inverted().transposed()
        open_ = []
        for v, n in zip(me.vertices, soft):
            w = (nm @ n).normalized()
            at = ob.matrix_world @ v.co + w * 0.012
            turn = w.to_track_quat("Z", "Y").to_matrix()
            shut = 0.0
            for d in dirs:
                d = turn @ d
                hit = tree.ray_cast(at, d, reach)[3]
                if hit is not None:
                    shut += 1 - (hit / reach) ** 2 * 0.75
                elif d.z < 0 and at.z > 0 and at.z / -d.z < reach:
                    # The ground lies at 0 and throws some light back.
                    shut += 0.55 * (1 - at.z / -d.z / reach)
            open_.append(max(0.0, 1 - shade * shut / RAYS))
        attr = me.color_attributes.new("Col", "FLOAT_COLOR", "CORNER")
        if mat.name not in me.materials:
            me.materials.append(mat)
        slot = list(me.materials).index(mat)
        for poly in me.polygons:
            src = me.materials[poly.material_index]
            if src is None or src.name not in PALETTE or src.name in EMISSIVE:
                continue
            base = linear(PALETTE[src.name])[:3]
            for li, vi in zip(poly.loop_indices, poly.vertices):
                k = open_[vi]
                attr.data[li].color = (*[c * (s + (1 - s) * k) for c, s in zip(base, CREVICE)], 1.0)
            poly.material_index = slot
        me.color_attributes.active_color = attr
        me.normals_split_custom_set_from_vertices(soft)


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


def drop_undersides(below=-0.5):
    """Deletes the faces that look down more steeply than below from every mesh, since the game's
    camera never sees them."""
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH"]:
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
    for ob in [o for o in bpy.context.scene.objects if o.type == "MESH"]:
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
