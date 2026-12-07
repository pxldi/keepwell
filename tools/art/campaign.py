"""The campaign maps: each is a board of land with height, water, roads and woods, one landmark per
place (landmarks.py) and a bank of cloud over every place not yet open. godot/main.gd draws them;
ui/CampaignScene.kt holds the same place positions for the taps, from print_places.

Each map is three models and a picture: <map>_ground (the land and the water, lit) with
<map>_ground.png (the land's colours and how far each point lies from a road, land()), <map>_trees (the bridge, and an empty per tree and per tuft of grass) and <map>_clouds (an empty per place,
named cloud_<place>, with an empty per puff under it, which the game hides when that place
opens). Godot draws the trees, tufts and puffs from the small shared models map_tree_<kind>,
tuft_<kind> (terrain.py) and map_puff, so no map carries a baked forest or meadow. Each map also
keeps a flat spot east of home for the raider camp that besieges the Hearth (SIEGE).

The Vale is campaign 1 and the Drowned Marsh campaign 2. They are two maps, not one long one,
because the campaign screen already shows one campaign at a time and the marsh has its own land.
"""
import math
import random

import bmesh
import bpy
from mathutils import Vector, noise

import kit
from kit import Model, g2b

X0, X1, Z0, Z1 = -30, 30, -46, 62
STEP = 0.5
WATER = -0.2


def smooth(e0, e1, x):
    t = max(0.0, min(1.0, (x - e0) / (e1 - e0)))
    return t * t * (3 - 2 * t)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return [a[i] * (1 - t) + b[i] * t for i in range(len(a))]


def seg_dist(p, a, b):
    (ax, az), (bx, bz), (px, pz) = a, b, p
    dx, dz = bx - ax, bz - az
    t = max(0, min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)))
    return math.hypot(px - ax - t * dx, pz - az - t * dz)


def line_dist(p, pts):
    return min(seg_dist(p, pts[i], pts[i + 1]) for i in range(len(pts) - 1))


def bump(x, z, cx, cz, h, r):
    d = math.hypot(x - cx, z - cz) / r
    return h * max(0, 1 - d * d) ** 2


def n2(x, z, s, k):
    return noise.noise(Vector((x * s, z * s, k)))


class Vale:
    """Campaign 1: meadows and woods, a river with a bridge, a mesa for the hill fort and the
    mountains behind Varn. Home sits at the bottom of the screen."""
    name = "vale"
    PLACES = {
        "home": (0, 29.5), "den": (-6.5, 16), "mill": (6, 9.5), "camp": (8.5, 19),
        "ford": (-3, -6), "hill": (-6, -13), "abbey": (5.5, -20.5), "varn": (-0.5, -30),
    }
    RIVER = [(26, 13), (15, 11.5), (8, 7.2), (3, 2.5), (-1.5, -1), (-9, -3.5), (-17, -6), (-28, -9)]
    RIVER_WIDTH = 2.4
    ROADS = [
        [(0, 29.5), (0, 26), (-2.5, 21), (-5, 18), (-6.5, 16)],
        [(0, 26), (2.5, 20), (4.5, 14), (6, 9.5)],
        [(4.5, 14), (6.8, 16.8), (8.5, 19)],
        # Along the south bank, over the bridge, then up the hill.
        [(6, 9.5), (2, 7), (-1, 3.5), (-1.5, -1), (-3, -6), (-4.6, -9.2), (-6, -13)],
        [(-6, -13), (-3, -15.5), (1.5, -17), (5.5, -20.5), (4.5, -24.5), (1.5, -27), (-0.5, -30)],
    ]
    BRIDGE = ((-1.15, 2.2), (-1.85, -3.6))
    # The raider camp that besieges the Hearth while a defence is open (ui/CampaignScene.kt), east
    # of home and clear of its roads, the imp camp and the fog-edge camps.
    SIEGE = (5.0, 29.0)
    # The village's greens, warm stone and dirt (docs/ART.md, Palette): the meadow is the village's
    # turf a step lighter for the distance, the rock is crag and the roads are trodden dirt.
    COLOURS = {"g1": "#5c9a3c", "g2": "#4c8a34", "g3": "#79ab48", "road": "#c39a66", "road_edge": "#8a6440",
               "bed": "#3e6670", "rock": "#84796c", "cliff": "#a39a8c", "snow": "#f2ece0", "sand": "#d8c091",
               "haze": "#b9c6d6"}
    HOME_FLAT = 7
    WATER_COLOUR = "river"

    def height_raw(self, x, z):
        h = 0.4 + n2(x, z, 0.09, 0.3) * 0.9 + n2(x, z, 0.25, 1.7) * 0.25
        # The hill fort stands on a mesa: a flat top for the keep and steep rocky sides.
        d = math.hypot(x + 6, z + 13)
        h += 4.2 * (1 - smooth(3.4, 6.8, d)) + 0.6 * (1 - smooth(6.8, 9.5, d))
        # Ridges along the far sides and the mountains behind Varn.
        h += bump(x, z, -19, -20, 6.5, 11) + bump(x, z, 18, -12, 5.5, 9) + bump(x, z, 17, -33, 10, 12)
        h += bump(x, z, -15, -37, 11, 12) + bump(x, z, 2, -45, 14, 13) + bump(x, z, -24, -46, 12, 10) + bump(x, z, 26, -46, 12, 11)
        h += bump(x, z, -22, 6, 2.5, 8) + bump(x, z, 20, 30, 2, 9)
        return h

    def wet(self, x, z):
        """How far the point is into water: 1 in the channel, 0 on dry land."""
        rd = line_dist((x, z), self.RIVER)
        return 1 - smooth(1.0, self.RIVER_WIDTH, rd)

    def trees_here(self, x, z, rnd):
        dens = n2(x, z, 0.12, 9.0)
        # Forest round the wolf den and along the ridges, open meadow elsewhere.
        dens += 0.9 * math.exp(-((x + 12) ** 2 + (z - 14) ** 2) / 60)
        dens += 0.5 if abs(x) > 18 else 0
        return dens >= 0.25 and rnd.random() < 0.55


class Marsh(Vale):
    """Campaign 2: low wet ground full of pools, reed beds, a band of deep water the causeway
    crosses, and few trees. The road starts at the Hearth at the bottom of the screen."""
    name = "marsh"
    PLACES = {
        "home": (0, 29), "reeds": (-5, 17), "bogcamp": (7.5, 20), "farmstead": (6, 8),
        "causeway": (-1, -3), "chapel": (-7.5, -13), "stilts": (5, -21), "nest": (-0.5, -31),
    }
    RIVER = [(30, -1.5), (16, -1), (6, -2.5), (-1, -3), (-9, -5), (-18, -4), (-30, -6)]
    RIVER_WIDTH = 3.6
    ROADS = [
        [(0, 29), (-3, 21), (-5, 17)],
        [(-5, 17), (1, 19.5), (7.5, 20)],
        [(-5, 17), (0, 12), (6, 8)],
        [(6, 8), (2.5, 3), (-1, -3)],
        [(-1, -3), (-4.5, -8), (-7.5, -13)],
        [(-7.5, -13), (-1.5, -17.5), (5, -21)],
        [(5, -21), (3.5, -26.5), (-0.5, -31)],
    ]
    BRIDGE = ((-0.6, 0.6), (-1.4, -6.6))
    SIEGE = (5.0, 28.5)
    COLOURS = {"g1": "#5d8540", "g2": "#4b7136", "g3": "#7a9050", "road": "#a8875a", "road_edge": "#654528",
               "bed": "#2f5352", "rock": "#776d61", "cliff": "#948a7b", "snow": "#ece6da", "sand": "#a39c5c",
               "haze": "#b4b8c8"}
    HOME_FLAT = 3
    WATER_COLOUR = "mere"

    def height_raw(self, x, z):
        h = 0.15 + n2(x, z, 0.11, 5.3) * 0.45 + n2(x, z, 0.3, 2.1) * 0.15
        # Low wooded rises along the sides and old hills far beyond the nest.
        h += bump(x, z, -21, 8, 2.2, 9) + bump(x, z, 21, -14, 2.5, 9) + bump(x, z, -20, -30, 4, 10)
        h += bump(x, z, 4, -46, 8, 13) + bump(x, z, -22, -46, 7, 10) + bump(x, z, 24, -44, 7, 11)
        return h

    def wet(self, x, z):
        rd = line_dist((x, z), self.RIVER)
        deep = 1 - smooth(1.4, self.RIVER_WIDTH, rd)
        # Pools all over the marsh, where the noise dips, but not on the roads or the places.
        pool = smooth(-0.26, -0.4, n2(x, z, 0.16, 7.7))
        pool *= smooth(0.9, 2.2, road_dist(self, (x, z)))
        pool *= smooth(3.5, 5.0, min(math.hypot(x - px, z - pz) for px, pz in list(self.PLACES.values()) + [self.SIEGE]))
        return max(deep, pool)

    def trees_here(self, x, z, rnd):
        dens = n2(x, z, 0.12, 3.0) + (0.5 if abs(x) > 17 else 0)
        return dens >= 0.2 and rnd.random() < 0.4


MAPS = {"vale": Vale(), "marsh": Marsh()}


# How far round the raider camp the ground lies flat.
SIEGE_FLAT = 2.4


def _flat(mp, x, z):
    """The land with every place on flat ground."""
    h = mp.height_raw(x, z)
    for k, (px, pz) in mp.PLACES.items():
        d = math.hypot(x - px, z - pz)
        flat = mp.HOME_FLAT if k == "home" else 3.0
        if d < flat + 2:
            t = smooth(0, 1, (d - flat) / 2)
            h = mp.height_raw(px, pz) * (1 - t) + h * t
    return h


def height(mp, x, z):
    # Places sit on flat ground, and so does the raider camp at the height the places leave there,
    # since it may stand inside home's flat. Then the water cuts its channel through all of it.
    h = _flat(mp, x, z)
    sx, sz = mp.SIEGE
    d = math.hypot(x - sx, z - sz)
    if d < SIEGE_FLAT + 2:
        t = smooth(0, 1, (d - SIEGE_FLAT) / 2)
        h = _flat(mp, sx, sz) * (1 - t) + h * t
    w = mp.wet(x, z)
    if w > 0:
        h = h * (1 - w) + (WATER - 0.6) * w
    return h


def place_height(mp, k):
    """Where a landmark stands. One that stands in water sits on the water's surface."""
    return max(height(mp, *mp.PLACES[k]), WATER)


def road_dist(mp, p):
    return min(line_dist(p, r) for r in mp.ROADS)


def step(e, x, soft=0.03):
    """0 below e and 1 above it, with only a sliver between: the land is laid in flat tones with
    clean edges, as the models are cel shaded (docs/ART.md, The campaign maps)."""
    return smooth(e - soft, e + soft, x)


def colour(mp, x, z, y, slope):
    """The land's colour without the roads, which the game draws over it (godot/terrain.gdshader):
    three flat greens in patches, then bare rock on the steep slopes and the heights, snow on the
    peaks, a rim of sand (reeds in the marsh) round the water and its bed."""
    C = {k: kit.linear(v) for k, v in mp.COLOURS.items()}
    v = n2(x, z, 0.16, 4.0) + n2(x, z, 0.6, 2.0) * 0.15
    c = mix(C["g2"], C["g1"], step(-0.15, v))
    c = mix(c, C["g3"], step(0.32, v))
    c = mix(c, C["cliff"], step(0.7, slope, 0.06))
    c = mix(c, C["rock"], step(6.0, y + n2(x, z, 0.5, 6.0) * 0.6, 0.08))
    c = mix(c, C["snow"], step(9.6, y + n2(x, z, 0.5, 8.0) * 0.5, 0.08))
    c = mix(c, C["sand"], step(-(WATER + 0.25), -y, 0.02))
    c = mix(c, C["bed"], step(-(WATER - 0.05), -y, 0.03))
    return hazed(mp, c, z)


def hazed(mp, c, z):
    """Haze over the far end of the map gives it depth."""
    return mix(c, kit.linear(mp.COLOURS["haze"]), 0.55 * smooth(-12, -44, z))


# Texels of the land picture per world unit: a texel is an eighth of a tile, about ten pixels on a
# phone where the map comes closest, and the shader's road edges stay sharp at any size.
TEXELS = 8
# How far from a road the picture's alpha still counts, in world units; a road's edge is at 0.72.
ROAD_REACH = 3.0


def land(name, path):
    """Writes the picture the game colours the land of map [name] with: the land's colour in RGB
    and the distance to the nearest road in alpha, 4 at a road's middle and 255 from ROAD_REACH
    on. A distance blends well between texels, so the game cuts the roads out of it with crisp
    edges however close the camera comes, where colours baked into the mesh blurred over half a
    unit and ran in steps along the diagonals."""
    import struct
    import zlib
    mp = MAPS[name]
    w, h = (X1 - X0) * TEXELS, (Z1 - Z0) * TEXELS
    at = [[height(mp, X0 + (i + 0.5) / TEXELS, Z0 + (j + 0.5) / TEXELS) for i in range(w)] for j in range(h)]
    e = 2  # texels each side for the slope: a quarter of a unit, as the mesh's colours had it
    rows = []
    for j in range(h):
        row = bytearray()
        for i in range(w):
            x, z = X0 + (i + 0.5) / TEXELS, Z0 + (j + 0.5) / TEXELS
            dx = at[j][min(i + e, w - 1)] - at[j][max(i - e, 0)]
            dz = at[min(j + e, h - 1)][i] - at[max(j - e, 0)][i]
            slope = math.hypot(dx, dz) / (2 * e / TEXELS)
            c = colour(mp, x, z, at[j][i], slope)
            srgb = [round(255 * (12.92 * v if v <= 0.0031308 else 1.055 * v ** (1 / 2.4) - 0.055)) for v in c[:3]]
            road = 4 + round(min(road_dist(mp, (x, z)), ROAD_REACH) / ROAD_REACH * 251)
            row += bytes(max(0, min(255, v)) for v in srgb) + bytes((road,))
        rows.append(bytes(row))

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    raw = b"".join(b"\x00" + r for r in rows)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(png)


def _terrain_material():
    """Coloured by the mesh's colour attribute and wired like the cel material, because the glTF
    exporter writes the colours as the first colour set only for such a material. The game swaps it
    for godot/terrain.gdshader, which lights the land by the sun and takes its colours from land()."""
    m = bpy.data.materials.new("terrain")
    m.use_nodes = True
    nt = m.node_tree
    col = nt.nodes.new("ShaderNodeVertexColor")
    col.layer_name = "Col"
    nt.nodes.remove(nt.nodes["Principled BSDF"])
    nt.links.new(col.outputs["Color"], nt.nodes["Material Output"].inputs["Surface"])
    return m


def ground(name):
    """The land as one height grid, the water as one sheet under it, and the bridge where the road
    crosses. The grid's colour attribute holds the road's colour, hazed like the land behind it;
    the land's own colours come from land()."""
    mp = MAPS[name]
    bm = bmesh.new()
    nx, nz = int((X1 - X0) / STEP), int((Z1 - Z0) / STEP)
    verts, cols = {}, {}
    for i in range(nx + 1):
        for j in range(nz + 1):
            x, z = X0 + i * STEP, Z0 + j * STEP
            y = height(mp, x, z)
            v = bm.verts.new(g2b(x, y, z))
            verts[i, j] = v
            cols[v] = hazed(mp, kit.linear(mp.COLOURS["road"]), z)
    layer = bm.loops.layers.float_color.new("Col")
    for i in range(nx):
        for j in range(nz):
            f = bm.faces.new((verts[i, j + 1], verts[i + 1, j + 1], verts[i + 1, j], verts[i, j]))
            f.smooth = True
            for lp in f.loops:
                lp[layer] = cols[lp.vert]
    me = bpy.data.meshes.new(f"{name}.board")
    bm.to_mesh(me)
    bm.free()
    me.materials.append(_terrain_material())
    ob = bpy.data.objects.new(f"{name}.board", me)
    bpy.context.scene.collection.objects.link(ob)

    bm = bmesh.new()
    vs = [bm.verts.new(g2b(*p)) for p in ((X0, WATER, Z1), (X1, WATER, Z1), (X1, WATER, Z0), (X0, WATER, Z0))]
    bm.faces.new(vs)
    me = bpy.data.meshes.new(f"{name}.water.board")
    bm.to_mesh(me)
    bm.free()
    me.materials.append(kit.material(mp.WATER_COLOUR))
    ob = bpy.data.objects.new(f"{name}.water.board", me)
    bpy.context.scene.collection.objects.link(ob)
    print_places(name)


def bridge(name):
    """A timber bridge where the road crosses the deep water, cel and inked like a model: a deck of
    loose planks that sags a little between the banks, two beams under it, posts and rails along
    both sides, and two stone piers in the water."""
    mp = MAPS[name]
    a, b = mp.BRIDGE
    rnd = random.Random(17)
    cx, cz = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
    length = math.hypot(b[0] - a[0], b[1] - a[1]) + 0.6
    yaw = math.degrees(math.atan2(-(b[0] - a[0]), -(b[1] - a[1])))
    y0 = max(height(mp, *a), height(mp, *b), WATER + 0.3) + 0.18
    sag = 0.13
    # Along the bridge from a (t = -0.5) to b (t = 0.5), and across it.
    ux, uz = (b[0] - a[0]) / (length - 0.6), (b[1] - a[1]) / (length - 0.6)
    vx, vz = math.cos(math.radians(yaw)), -math.sin(math.radians(yaw))

    def deck(t, side=0.0, up=0.0):
        """A point on the deck's top at t along it, side units across it and up over it."""
        return (cx + ux * length * t + vx * side, y0 - sag * (1 - 4 * t * t) + up, cz + uz * length * t + vz * side)

    m = Model(f"{name}_bridge")
    planks = round(length / 0.27)
    for i in range(planks):
        t = (i + 0.5) / planks - 0.5
        x, y, z = deck(t, rnd.uniform(-0.04, 0.04))
        pitch = math.degrees(math.atan(8 * sag * t / length))
        m.block("oak" if i % 3 else "oak_pale", (x, y - 0.05, z), (rnd.uniform(1.42, 1.56), 0.09, length / planks - 0.035),
                rot=(pitch, yaw + rnd.uniform(-2.5, 2.5), 0), bevel=0.0, ink=0.5)
    posts = 5
    for side in (-1, 1):
        # A beam under each edge of the deck, in straight lengths between the posts.
        for i in range(posts - 1):
            t0, t1 = i / (posts - 1) - 0.5, (i + 1) / (posts - 1) - 0.5
            m.strut("oak_dark", deck(t0 - (0.02 if i == 0 else 0), side * 0.55, -0.14), deck(t1 + (0.02 if i == posts - 2 else 0), side * 0.55, -0.14),
                    0.13, bevel=0.0)
        tops = []
        for i in range(posts):
            t = i / (posts - 1) * 0.96 - 0.48
            x, y, z = deck(t, side * 0.72)
            end = i in (0, posts - 1)
            h = 0.62 if end else 0.5
            m.block("oak_dark", (x, y + h / 2 - 0.16, z), (0.14, h + 0.16, 0.14), top=(0.86, 0.86), rot=(0, yaw, 0), bevel=0.0)
            if end:
                m.block("oak_pale", (x, y + h + 0.02, z), (0.19, 0.06, 0.19), rot=(0, yaw, 0), bevel=0.0, ink=0.5)
            tops.append((t, h))
        # The top rail and a lower one, post to post, so they follow the deck's sag.
        for (t0, h0), (t1, h1) in zip(tops, tops[1:]):
            m.strut("oak", deck(t0, side * 0.72, min(h0, 0.5) - 0.06), deck(t1, side * 0.72, min(h1, 0.5) - 0.06), 0.08, bevel=0.0)
            m.strut("oak_dark", deck(t0, side * 0.72, 0.2), deck(t1, side * 0.72, 0.2), 0.06, bevel=0.0, ink=0.5)
    for t in (-0.18, 0.18):
        x, y, z = deck(t)
        # A pier broad at its foot, turned in eight sides like the village's round stonework.
        m.lathe("fieldstone", (x, -0.9, z), [(0.5, 0), (0.4, y + 0.5), (0.48, y + 0.5), (0.48, y + 0.6), (0, y + 0.6)], n=8, turn=22.5)
        # A cross beam on each pier carries the deck's beams.
        m.block("oak_dark", (x, y - 0.25, z), (1.6, 0.12, 0.16), rot=(0, yaw, 0), bevel=0.0)


def near_feature(mp, x, z):
    if mp.wet(x, z) > 0.05 or road_dist(mp, (x, z)) < 1.3:
        return True
    for k, (px, pz) in mp.PLACES.items():
        if math.hypot(x - px, z - pz) < (8.5 if k == "home" else 3.8):
            return True
    return False


# The tree models the woods are planted from: three leafy and two pines, each a little different.
TREES = {"leaf_a": (True, 1), "leaf_b": (True, 2), "leaf_c": (True, 3), "pine_a": (False, 4), "pine_b": (False, 5)}
# Trees on the map stand this much larger than in the village.
TREE_SCALE = 1.6


def map_tree(kind):
    """One tree for the woods, at size 1. Godot plants it at every tree_<kind>_<n> of a map's
    <map>_trees model, so the forest costs one small model per kind. A leafy tree is three rough
    heaps on a trunk; a pine is three tiers, each a cone over a short skirt."""
    leafy, seed = TREES[kind]
    rnd = random.Random(seed)
    m = Model(f"map_tree_{kind}")
    lx, lz = rnd.uniform(-0.05, 0.05), rnd.uniform(-0.05, 0.05)
    if leafy:
        h = 0.45
        m.log((0, 0, 0), (lx, h + 0.2, lz), 0.085, bark="trunk", cut="trunk", n=6)
        for i in range(3):
            a = rnd.uniform(0, 2 * math.pi)
            r = rnd.uniform(0.32, 0.42)
            off = 0.0 if i == 0 else 0.22
            m.rock("leaf" if i != 1 else "leaf_dark", (lx + math.cos(a) * off, h + 0.35 + (0.18 if i == 0 else 0), lz + math.sin(a) * off), r,
                   squash=(1, 0.9, 1), seed=seed * 10 + i, rough=0.14, ink=0.6)
    else:
        m.log((0, 0, 0), (0, 0.3, 0), 0.07, bark="trunk", cut="trunk", n=6)
        for i, (y, r, h) in enumerate(((0.2, 0.42, 0.55), (0.52, 0.33, 0.5), (0.82, 0.22, 0.42))):
            m.lathe("pine" if i % 2 == 0 else "pine_dark", (lx * i, y, lz * i), [(r * 0.86, 0), (r, 0.07), (0, h)], n=7, turn=25 * i, ink=0.6)
    m.join()


def _empty(name, at, scale, parent=None):
    ob = bpy.data.objects.new(name, None)
    ob.location = at
    ob.scale = scale
    ob.parent = parent
    bpy.context.scene.collection.objects.link(ob)
    return ob


# The tufts of grass and flowers (terrain.tuft) the map's meadows are planted with: how many at
# most, and how much larger than in the village, to go with the map's larger trees.
TUFT_COUNT = 900
TUFT_SCALE = 2.2


def tufts(mp):
    """Sparse tufts over the open meadows, as empties named tuft_<kind>_<n> that Godot plants and
    sways like the village's grass. None stands on or by a road, in or by the water, on a steep or
    rocky slope, or where a landmark, the Hearth or the raider camp stands, and they thin out into
    the haze. They draw from their own random numbers, so the woods stay where they stood."""
    rnd = random.Random(23)
    spots = [(p, 3.4 if k == "home" else 2.8) for k, p in mp.PLACES.items()] + [(mp.SIEGE, 3.4)]
    n = 0
    for _ in range(TUFT_COUNT * 15):
        if n >= TUFT_COUNT:
            break
        x, z = rnd.uniform(X0 + 1, X1 - 1), rnd.uniform(-36, 40)
        if road_dist(mp, (x, z)) < 1.15 or any(math.hypot(x - px, z - pz) < r for (px, pz), r in spots):
            continue
        y = height(mp, x, z)
        if y < WATER + 0.3 or y > 4.5 or mp.wet(x, z) > 0:
            continue
        e = 0.3
        slope = math.hypot(height(mp, x + e, z) - height(mp, x - e, z), height(mp, x, z + e) - height(mp, x, z - e)) / (2 * e)
        if slope > 0.45:
            continue
        # In clumps over the meadow, fewer towards the far end.
        if n2(x, z, 0.22, 13.0) < -0.05 or rnd.random() > 0.35 + 0.65 * smooth(-30, 0, z):
            continue
        r = rnd.random()
        kind = "flower" if r < 0.05 else "flower_red" if r < 0.08 else "white" if r < 0.11 else "grass_" + "ab"[n % 2]
        k = TUFT_SCALE * rnd.uniform(0.85, 1.3)
        ob = _empty(f"tuft_{kind}_{n}", g2b(x, y - 0.03, z), (k, k, k))
        ob.rotation_euler = (0, 0, rnd.uniform(0, 2 * math.pi))
        n += 1
    print(f"TUFTS {mp.name} {n}")


def trees(name):
    """Where the woods stand, everywhere the map has no road, water or place, as empties named
    tree_<kind>_<n> that Godot plants a map_tree_<kind> at, the tufts in the meadows, and the bridge."""
    mp = MAPS[name]
    rnd = random.Random(7)
    n = 0
    for _ in range(9000):
        x, z = rnd.uniform(X0 + 1, X1 - 1), rnd.uniform(Z0 + 4, Z1 - 1)
        if near_feature(mp, x, z) or not mp.trees_here(x, z, rnd):
            continue
        y = height(mp, x, z)
        if y > 7.5:
            continue
        # The same draws terrain.tree makes, so the woods stand where they stood when each tree
        # was its own mesh.
        s = rnd.uniform(0.8, 1.25)
        rnd.uniform(-5, 5)
        rnd.uniform(-5, 5)
        leafy = rnd.random() < 0.45
        if leafy:
            for _ in range(6):
                rnd.uniform(0, 1)
        kind = ("leaf_" + "abc"[n % 3]) if leafy else ("pine_" + "ab"[n % 2])
        k = TREE_SCALE * s
        _empty(f"tree_{kind}_{n}", g2b(x, y - 0.05, z), (k, k, k))
        n += 1
        if n >= 420:
            break
    tufts(mp)
    bridge(name)
    m = Model(f"{name}_trees")
    m.parts = [o for o in bpy.context.scene.objects if o.type == "MESH"]
    m.join(f"{name}_bridge")


def region(mp, x, z):
    """The place whose cloud covers the point: the nearest one, with home reaching further."""
    best, bd = None, 1e9
    for k, (px, pz) in mp.PLACES.items():
        d = math.hypot(x - px, z - pz) - (7 if k == "home" else 0)
        if d < bd:
            best, bd = k, d
    return best


def clouds(name, always_open):
    """Puffs of cloud over the whole map but home and [always_open], one mesh per place. Each puff
    floats over the land under it, so the mesa and the far peaks still bulge the cover."""
    mp = MAPS[name]
    rnd = random.Random(3)
    groups = {}
    step = 3.0
    z = Z0
    while z < Z1:
        x = X0
        while x < X1:
            px, pz = x + rnd.uniform(-1.2, 1.2), z + rnd.uniform(-1.2, 1.2)
            x += step
            k = region(mp, px, pz)
            if k == "home" or k in always_open:
                continue
            h = height(mp, px, pz)
            if h > 7.0:
                continue
            r = rnd.uniform(2.4, 3.6)
            y0 = min(max(h, 0.0), 4.5) + rnd.uniform(0.9, 1.6)
            for j in range(rnd.randint(3, 4)):
                a = rnd.uniform(0, 2 * math.pi)
                d = r * rnd.uniform(0.25, 0.7) * (j > 0)
                rr = r * rnd.uniform(0.55, 0.85)
                groups.setdefault(k, []).append((px + math.cos(a) * d, y0 + rr * 0.3, pz + math.sin(a) * d, rr))
        z += step
    # Each place's cloud is an empty at its middle with an empty per puff under it; Godot draws
    # map_puff at every puff, and lifts and hides the place's empty when the place opens.
    for k, puffs in groups.items():
        mx = sum(p[0] for p in puffs) / len(puffs)
        mz = sum(p[2] for p in puffs) / len(puffs)
        root = _empty(f"cloud_{k}", g2b(mx, 0, mz), (1, 1, 1))
        for j, (cx, cy, cz, rr) in enumerate(puffs):
            _empty(f"puff_{k}_{j}", g2b(cx - mx, cy, cz - mz), (rr, rr, rr * 0.62), root)


def puff():
    """The one puff every cloud is drawn from: a heap of four round lumps, so a bank of them has the
    lumpy outline of the woods' crowns instead of a row of balls. It stays inside the unit ball,
    which godot/mapcloud.gdshader and main.gd take the puff to be, and keeps smooth normals, so the
    shader's soft bands run over each lump."""
    bm = bmesh.new()
    for (x, y, z), r in (((0.0, -0.12, 0.0), 0.82), ((0.5, 0.0, 0.12), 0.48), ((-0.48, 0.02, -0.08), 0.5),
                         ((0.05, 0.38, -0.05), 0.55)):
        lump = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=r)["verts"]
        bmesh.ops.translate(bm, vec=g2b(x, y, z), verts=lump)
    for f in bm.faces:
        f.smooth = True
    me = bpy.data.meshes.new("cloud_puff")
    bm.to_mesh(me)
    bm.free()
    me.materials.append(kit.material("cloud"))
    ob = bpy.data.objects.new("cloud_puff", me)
    bpy.context.scene.collection.objects.link(ob)


def print_places(name):
    mp = MAPS[name]
    for k, (x, z) in mp.PLACES.items():
        print(f"PLACE {name} {k} {x} {place_height(mp, k):.2f} {z}")
    x, z = mp.SIEGE
    print(f"PLACE {name} siege {x} {max(height(mp, x, z), WATER):.2f} {z}")
