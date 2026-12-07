"""Renders one icon per building kind, wall and trap from the game's own models.

    HEAVY_MEM=4 heavy blender -b --factory-startup --python tools/ui/building_icons.py -- <out-dir> [name ...]

Writes <name>.png at 512 px on a transparent background, and small/<name>.png (twice the ink, for
28 dp and under) for the icons in SMALL, then `python3 tools/ui/icons3d.py <out-dir>` installs them. The camera,
the sun and the ink are those of the troop and resource icons (yaw 38, pitch 28, ink 0.035 of a
model scaled to a largest side of 1), so the Build sheet and the army sheet read as one set. A
building's icon comes from the model the village shows at level 1 (core/Campaign.kt, Models.model),
without its ground patch and its own ink.

With --check it renders every level of the given names at 256 px as <name>@<level>.png instead.
"""
import math
import sys
from pathlib import Path

import bmesh
import bpy
from mathutils import Matrix, Vector

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/art'))
import buildings  # noqa: E402
import kit  # noqa: E402
from kit import Model, g2b  # noqa: E402

MODELS = ROOT / 'app/src/main/assets/models'
INK = 0.035
YAW, PITCH = 38, 28
SIZE = 512

# Icon name -> the pieces it is made of: (model, game x, game z). Names match KwIcon. The four goal
# buildings keep the names they had as stand-ins (belltower, yard, scriptorium, menhir).
ICONS = {
    # Ember (level 3), the first ring of dressed stone: Spark's rough stones read as rubble at 48 dp.
    'hall': [('hall_3', 0, 0)],
    'house': [('house_1', 0, 0)],
    'camp': [('camp_1', 0, 0)],
    'farm': [('farm_1', 0, 0)],
    'lumber': [('lumber_1', 0, 0)],
    'workshop': [('barracks_1', 0, 0)],
    'stoneworks': [('stoneworks_1', 0, 0)],
    'loft': [('loft', 0, 0)],
    'granary': [('granary_1', 0, 0)],
    'timberyard': [('timberyard_1', 0, 0)],
    'emberchest': [('emberchest_1', 0, 0)],
    'tower': [('tower_1', 0, 0)],
    'mortar': [('mortar', 0, 0)],
    'airpost': [('airpost_1', 0, 0)],
    'forge': [('forge_1', 0, 0)],
    'watermill': [('watermill', 0, 0)],
    'shrine': [('shrine_1', 0, 0)],
    'belltower': [('belltower_1', 0, 0)],
    'yard': [('trainingyard_1', 0, 0)],
    'scriptorium': [('scriptorium_1', 0, 0)],
    'menhir': [('standingstone_1', 0, 0)],
    # Keepsakes (core/Keepsakes.kt), from their own models. keepsakebanner, as banner alone would
    # read as the defence banners.
    'statue': [('keepsake_statue', 0, 0)],
    'fountain': [('keepsake_fountain', 0, 0)],
    'keepsakebanner': [('keepsake_banner', 0, 0)],
    'arch': [('keepsake_arch', 0, 0)],
    # A short run of wall: three posts and the two pieces that join them, as the village lays it.
    'wall': [('wall_1', 0, 0), ('wall_1_x', 0.5, 0), ('wall_1', 1, 0), ('wall_1_x', 1.5, 0), ('wall_1', 2, 0)],
    # The same run at the three stone levels, so a card shows the wall the village has.
    **{f'wall{n}': [(f'wall_{n}', 0, 0), (f'wall_{n}_x', 0.5, 0), (f'wall_{n}', 1, 0), (f'wall_{n}_x', 1.5, 0), (f'wall_{n}', 2, 0)]
       for n in (2, 3, 4)},
    # Armed, a spike pit is a mat of leaves that raiders cannot see; sprung, its stakes show, which
    # is what the player has to recognise at a glance.
    'spikepit': [('trap_spike_sprung', 0, 0)],
    # Built by jar() below.
    'firejar': [],
    # The three spells, built by rally_horn(), ember_burst() and fog_lift() below.
    'rallyhorn': [],
    'emberburst': [],
    'foglift': [],
}

# belltower_1 is a ringer's lodge beside a slim tower; with the lodge in frame the bell is about
# 2 px at 24 px, so the icon keeps only the faces inside the tower's footprint (model units).
# camp_1 spreads a log seat and a spear rack over three tiles, which leaves the tent a speck; the
# icon keeps the tent and its campfire.
KEEP = {'belltower': ((0.07, -0.66, -1.0), (0.74, 0.02, 2.0)), 'camp': ((-1.35, -0.4, -1.0), (0.6, 1.25, 3.0))}


def hearth_flame():
    """The game draws the Hearth's fire itself (godot/fire.gd), so hall_3 has none. This stands the
    three-tongue flame of the launcher icon on its fire bed, turned to the icon camera."""
    m = Model('flame')
    buildings.lantern_flame(m, buildings.PAD + 0.12, 0.62, 0.95, facing=90 - YAW, tilt=PITCH)


def jar():
    """The fire jar of tools/art/traps.py lifted out of the ground. Buried to its shoulder, as the
    village shows it, it reads as a clay mound at icon size. Same shapes and colours, with the fuse
    lit."""
    m = Model('firejar')
    m.lathe('dirt_dark', (0, 0, 0), [(0.27, 0), (0.25, 0.02), (0, 0.02)], n=10)
    m.lathe('clay', (0, 0.02, 0), [(0.11, 0), (0.2, 0.1), (0.2, 0.25), (0.13, 0.34), (0.075, 0.36), (0.075, 0.4), (0, 0.4)], n=8)
    m.lathe('clay_dark', (0, 0.22, 0), [(0.21, 0), (0.205, 0.04)], n=8)
    m.lathe('oak', (0, 0.41, 0), [(0.06, 0), (0.05, 0.04), (0, 0.04)], n=6)
    m.strut('ash', (0.0, 0.44, 0), (0.05, 0.52, 0), 0.03, bevel=0.0)
    m.rock('ember', (0.055, 0.53, 0), 0.03, squash=(1, 1, 1), seed=1, rough=0.0)


def _tube(m, mat, path, radius, ts, n=16):
    """One swept tube along path(t) in the game's x-y plane, radius(t) wide, sampled at ts, with
    both ends capped. A single mesh, so the ink runs round it and not between pieces."""
    rings = []
    bm = bmesh.new()
    for i, t in enumerate(ts):
        a, b = path(ts[max(i - 1, 0)]), path(ts[min(i + 1, len(ts) - 1)])
        tx, ty = b[0] - a[0], b[1] - a[1]
        k = math.hypot(tx, ty)
        nx, ny = -ty / k, tx / k
        c, r = path(t), radius(t)
        rings.append([bm.verts.new(g2b(c[0] + r * math.cos(q) * nx, c[1] + r * math.cos(q) * ny, r * math.sin(q)))
                      for q in (2 * math.pi * j / n for j in range(n))])
    for r0, r1 in zip(rings, rings[1:]):
        for j in range(n):
            bm.faces.new((r0[j], r0[(j + 1) % n], r1[(j + 1) % n], r1[j]))
    bm.faces.new(list(reversed(rings[0])))
    bm.faces.new(rings[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    m._add('tube', bm, mat, smooth_angle=60)


def rally_horn():
    """A war horn of bone with gold bands and a leather strap, curved like a smile: mouthpiece up
    at the left, bell up at the right."""
    m = Model('rallyhorn')
    def path(t):
        a = math.radians(205 + 140 * t)
        return (0.5 * math.cos(a), 0.5 + 0.5 * math.sin(a))
    def r(t):
        return 0.035 + 0.15 * t ** 2.2
    def span(a, b, k=12):
        return [a + (b - a) * i / k for i in range(k + 1)]
    _tube(m, 'bone', path, r, span(0.0, 1.0, 40))
    for t0 in (0.05, 0.45, 0.72):
        _tube(m, 'gold', path, lambda t: r(t) * 1.12 + 0.012, span(t0, t0 + 0.04, 4))
    _tube(m, 'gold', path, lambda t: r(t) * 1.1 + 0.015, span(0.95, 1.0, 4))
    # The dark mouth inside the bell.
    end, before = path(1.0), path(0.99)
    d = (end[0] - before[0], end[1] - before[1])
    _tube(m, 'leather_dark', lambda t: (end[0] + d[0] * t, end[1] + d[1] * t), lambda t: r(1.0) * 0.92, [0.2, 1.4], n=16)
    # A strap hanging from the mouthpiece band to the middle band.
    a, b = path(0.07), path(0.72)
    _tube(m, 'leather', lambda u: (a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u - 0.04 - 0.17 * math.sin(math.pi * u)),
          lambda u: 0.02, span(0.0, 1.0, 16), n=8)


def _toward_dir(d):
    """(pitch, yaw) that turn a part's +y onto the game direction d."""
    x, y, z = d
    n = math.sqrt(x * x + y * y + z * z)
    return math.degrees(math.acos(y / n)), math.degrees(math.atan2(x, z))


def ember_burst():
    """A ball of fire bursting: a gold core with a pale heart, spikes of flame all round and embers
    flung clear. Painted in the flame icon's orange, gold and cream rather than glowing materials,
    so it takes the ink like the rest of the set."""
    m = Model('emberburst')
    c = (0, 0.5, 0)
    m.ball('embercloth', c, 0.25, detail=3)
    m.ball('gold', (c[0] + 0.05, c[1] + 0.05, c[2] + 0.12), 0.18, detail=3)
    m.ball('flower', (c[0] + 0.09, c[1] + 0.09, c[2] + 0.22), 0.08, detail=2)
    n = 13
    golden = math.pi * (3 - math.sqrt(5))
    for i in range(n):
        y = 1 - 2 * (i + 0.5) / n
        rad = math.sqrt(1 - y * y)
        a = golden * i
        d = (rad * math.cos(a), y, rad * math.sin(a))
        pitch, yaw = _toward_dir(d)
        base = (c[0] + d[0] * 0.17, c[1] + d[1] * 0.17, c[2] + d[2] * 0.17)
        m.cone('embercloth' if i % 2 else 'tile', base, 0.1, 0.3 if i % 3 else 0.24, n=8, rot=(pitch, yaw, 0))
    for (x, y, z, r) in ((0.5, 0.86, 0.1, 0.05), (-0.48, 0.22, 0.05, 0.045), (0.42, 0.12, -0.1, 0.04), (-0.38, 0.9, -0.05, 0.04)):
        m.ball('gold', (x, y, z), r, detail=1)


def fog_lift():
    """Fog parting: two banks of purple fog pushed apart, and a gold arrow rising out of the gap."""
    m = Model('foglift')
    m.cyl('gold', (0, 0.05, 0.1), 0.07, 0.6, n=12, bevel=0.02)
    m.cone('gold', (0, 0.62, 0.1), 0.2, 0.3, n=12)
    for side in (-1, 1):
        for (x, y, z, r, mat) in ((0.36, 0.22, 0.12, 0.2, 'fog'), (0.58, 0.16, 0.0, 0.16, 'fog_dark'), (0.24, 0.1, 0.24, 0.13, 'fog'),
                                  (0.48, 0.36, 0.02, 0.15, 'fog'), (0.74, 0.1, 0.08, 0.11, 'fog_dark')):
            m.ball(mat, (side * x, y, z), r, squash=(1.15, 0.85, 1), detail=2)


EXTRA = {'hall': hearth_flame, 'firejar': jar, 'rallyhorn': rally_horn, 'emberburst': ember_burst, 'foglift': fog_lift}

# Only the goal buildings are drawn at 28 dp or less (the goal chips of the habit editor), so only
# they get a small render; the others would add about 230 KB of WebP that nothing draws.
SMALL = {'belltower', 'yard', 'scriptorium', 'menhir'}


def load(pieces, keep=None, extra=None):
    """Imports the pieces without ground patches or their own ink, joins them where the village
    puts them, adds the kit-built extra, and scales the lot so its largest side is 1, the size of the
    kit-built icons."""
    obs = []
    for model, x, z in pieces:
        before = set(bpy.context.scene.objects)
        bpy.ops.import_scene.gltf(filepath=str(MODELS / f'{model}.glb'), merge_vertices=True)
        new = [o for o in bpy.context.scene.objects if o not in before]
        bpy.context.view_layer.update()
        for o in new:
            if o.type != 'MESH' or o.name.endswith('.ink') or o.name.endswith('.patch'):
                continue
            o.data = o.data.copy()
            o.data.transform(Matrix.Translation(g2b(x, 0, z)) @ o.matrix_world)
            # glTF stores a vertex per normal, so a model cut in flat faces arrives with every face
            # loose. Welded, each part is one shape again and the ink runs round it.
            bm = bmesh.new()
            bm.from_mesh(o.data)
            bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
            bm.to_mesh(o.data)
            bm.free()
            obs.append(o)
        for o in new:
            if o not in obs:
                bpy.data.objects.remove(o, do_unlink=True)
    for o in obs:
        o.parent = None
        o.matrix_world = Matrix.Identity(4)
    if keep:
        for o in obs:
            bm = bmesh.new()
            bm.from_mesh(o.data)
            out = [f for f in bm.faces if not all(keep[0][i] <= f.calc_center_median()[i] <= keep[1][i] for i in range(3))]
            bmesh.ops.delete(bm, geom=out, context='FACES')
            bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context='VERTS')
            bm.to_mesh(o.data)
            bm.free()
    if extra:
        before = set(bpy.context.scene.objects)
        extra()
        bpy.context.view_layer.update()
        built = [o for o in bpy.context.scene.objects if o not in before and o.type == 'MESH']
        for o in built:
            o.data.transform(o.matrix_world)
            o.matrix_world = Matrix.Identity(4)
        # The game's models carry their cel bands baked in; the kit-built parts get theirs here.
        # The jar is cut in flat faces like the game's models, so it takes their three light planes.
        kit.cel(skip=[o.name for o in obs], planes=extra is jar)
        obs += built
    pts = [v.co for o in obs for v in o.data.vertices]
    lo = Vector([min(p[i] for p in pts) for i in range(3)])
    hi = Vector([max(p[i] for p in pts) for i in range(3)])
    k = 1.0 / max(hi - lo)
    for o in obs:
        o.data.transform(Matrix.Scale(k, 4))
        o.data.update()
    bpy.context.view_layer.update()


def render(path, size):
    sc = bpy.context.scene
    sc.render.engine = 'BLENDER_EEVEE'
    sc.render.resolution_x = sc.render.resolution_y = size
    sc.render.film_transparent = True
    sc.render.image_settings.color_mode = 'RGBA'
    sc.view_settings.view_transform = 'Standard'
    world = bpy.data.worlds.new('w')
    world.use_nodes = True
    world.node_tree.nodes['Background'].inputs['Color'].default_value = (0.55, 0.6, 0.7, 1)
    world.node_tree.nodes['Background'].inputs['Strength'].default_value = 0.9
    sc.world = world
    sun = bpy.data.objects.new('sun', bpy.data.lights.new('sun', 'SUN'))
    sun.data.energy = 3.5
    sc.collection.objects.link(sun)
    d = g2b(0.45, -1, -0.75)
    sun.rotation_euler = (-d).to_track_quat('Z', 'Y').to_euler()
    cam = bpy.data.objects.new('cam', bpy.data.cameras.new('cam'))
    cam.data.type = 'ORTHO'
    sc.collection.objects.link(cam)
    yaw, pitch = math.radians(YAW), math.radians(PITCH)
    back = g2b(math.cos(pitch) * math.sin(yaw), math.sin(pitch), math.cos(pitch) * math.cos(yaw))
    cam.location = back * 20
    cam.rotation_euler = (-back).to_track_quat('-Z', 'Y').to_euler()
    sc.camera = cam
    bpy.context.view_layer.update()
    inv = cam.matrix_world.inverted()
    pts = [inv @ (o.matrix_world @ v.co) for o in sc.objects if o.type == 'MESH' for v in o.data.vertices]
    xs, ys = [p.x for p in pts], [p.y for p in pts]
    cam.location = cam.matrix_world @ Vector(((min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2, 0))
    cam.data.ortho_scale = max(max(xs) - min(xs), max(ys) - min(ys)) * 1.1
    sc.render.filepath = str(path)
    bpy.ops.render.render(write_still=True)


def one(pieces, keep, ink, path, size, extra=None):
    kit.reset()
    load(pieces, keep, extra)
    kit.ink(INK * ink)
    render(path, size)
    print('rendered', path)


def main():
    args = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    check = '--check' in args
    args = [a for a in args if a != '--check']
    out = Path(args[0])
    names = args[1:] or list(ICONS)
    (out / 'small').mkdir(parents=True, exist_ok=True)
    for name in names:
        if check:
            base = ICONS[name][0][0].rsplit('_', 1)[0]
            for level in range(1, 6):
                if (MODELS / f'{base}_{level}.glb').exists():
                    one([(f'{base}_{level}', 0, 0)], KEEP.get(name) if level == 1 else None, 1, out / f'{name}@{level}.png', 256)
            continue
        one(ICONS[name], KEEP.get(name), 1, out / f'{name}.png', SIZE, EXTRA.get(name))
        if name in SMALL:
            one(ICONS[name], KEEP.get(name), 2, out / 'small' / f'{name}.png', SIZE, EXTRA.get(name))


main()
