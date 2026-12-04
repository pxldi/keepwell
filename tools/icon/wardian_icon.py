"""Renders the Wardian launcher icon: a Victorian Wardian case seen isometrically.

    blender -b -P tools/icon/wardian_icon.py -- <out.png> [size] [--mono]

The output is the adaptive icon's foreground layer: transparent background, the case inside the
central 66/108 safe zone. --mono renders a white silhouette without glass for the themed icon.
Everything is built here from primitives, so the icon has no outside assets.
"""
import math
import sys

import bpy
import bmesh
from mathutils import Vector

argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
OUT = argv[0] if argv else "/tmp/wardian_icon.png"
SIZE = int(argv[1]) if len(argv) > 1 and argv[1].isdigit() else 432
MONO = "--mono" in argv

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene


def hexc(h, a=1.0):
    h = h.lstrip("#")
    # sRGB hex to linear, since Blender colours are linear.
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    c = [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
    return (*c, a)


def material(name, color, rough=0.8, alpha=1.0, emit=0.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = hexc("#ffffff" if MONO else color)
    b.inputs["Roughness"].default_value = rough
    if emit and not MONO:
        b.inputs["Emission Color"].default_value = hexc(color)
        b.inputs["Emission Strength"].default_value = emit
    if alpha < 1:
        b.inputs["Alpha"].default_value = alpha
        b.inputs["Specular IOR Level"].default_value = 0.9
        b.inputs["Roughness"].default_value = 0.08
    return m


M = {
    "frame": material("frame", "#e4f4f8", 0.55),
    "glass": material("glass", "#cfeef9", alpha=0.1),
    "wood": material("wood", "#8a5a33", 0.85),
    "wood_d": material("wood_dark", "#5e3a20", 0.9),
    "peat": material("peat", "#3a2416", 1.0),
    "clay": material("clay", "#6b4126", 1.0),
    "loam": material("loam", "#4a2e1c", 1.0),
    "moss": material("moss", "#b8d534", 0.9, emit=0.3),
    "moss_d": material("moss_dark", "#7fa323", 0.9, emit=0.12),
    "cap": material("cap", "#ff7a59", 0.7),
    "stem": material("stem", "#f1e6cf", 0.8),
    "stone": material("stone", "#8fa39c", 0.9),
}


def obj(name, mesh, mat):
    o = bpy.data.objects.new(name, mesh)
    scene.collection.objects.link(o)
    o.data.materials.append(mat)
    return o


def box(name, lo, hi, mat, bevel=0.0):
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    for v in bm.verts:
        v.co = Vector([lo[i] + (hi[i] - lo[i]) * (v.co[i] + 0.5) for i in range(3)])
    if bevel:
        bmesh.ops.bevel(bm, geom=bm.edges[:], offset=bevel, segments=1, affect="EDGES")
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    return obj(name, me, mat)


def bar(p, q, t, mat, name="bar"):
    """A square bar of thickness t from p to q."""
    p, q = Vector(p), Vector(q)
    d = q - p
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    for v in bm.verts:
        v.co = Vector((v.co.x * t, v.co.y * t, (v.co.z + 0.5) * d.length))
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    o = obj(name, me, mat)
    o.location = p
    o.rotation_mode = "QUATERNION"
    o.rotation_quaternion = Vector((0, 0, 1)).rotation_difference(d.normalized())
    return o


def sphere(name, c, r, mat, squash=(1, 1, 1), seg=12, rings=8):
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=seg, v_segments=rings, radius=r)
    for v in bm.verts:
        v.co = Vector((c[0] + v.co.x * squash[0], c[1] + v.co.y * squash[1], c[2] + v.co.z * squash[2]))
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    return obj(name, me, mat)


# --- Case dimensions: long axis x, walls up to EAVE, gable roof to RIDGE. ---
X, Y = 0.46, 0.40
BASE = 0.15
EAVE = 0.80
RIDGE = 1.20
T = 0.045

# Tray with feet.
box("tray", (-X - 0.07, -Y - 0.07, 0.05), (X + 0.07, Y + 0.07, BASE), M["wood"], bevel=0.015)
box("tray_lip", (-X - 0.09, -Y - 0.09, 0.03), (X + 0.09, Y + 0.09, 0.07), M["wood_d"], bevel=0.01)
for sx in (-1, 1):
    for sy in (-1, 1):
        box("foot", (sx * (X + 0.02) - 0.05, sy * (Y + 0.02) - 0.05, -0.04), (sx * (X + 0.02) + 0.05, sy * (Y + 0.02) + 0.05, 0.03), M["wood_d"])

# Soil strata, then the moss mound: the case's history in layers, as in the app.
inner = 0.012
z = BASE
for h, m in ((0.05, "peat"), (0.035, "clay"), (0.04, "loam")):
    box("stratum", (-X + inner, -Y + inner, z), (X - inner, Y - inner, z + h), M[m])
    z += h
SOIL = z
sphere("moss", (0.0, 0.0, SOIL - 0.03), 0.5, M["moss_d"], squash=(0.92, 0.8, 0.26), seg=20, rings=12)
sphere("moss2", (-0.25, 0.17, SOIL + 0.01), 0.16, M["moss"], squash=(1.2, 1, 0.35))

# Glass: walls and roof as one shell.
glass = bpy.data.meshes.new("glass")
v = [(-X, -Y, BASE), (X, -Y, BASE), (X, Y, BASE), (-X, Y, BASE),
     (-X, -Y, EAVE), (X, -Y, EAVE), (X, Y, EAVE), (-X, Y, EAVE),
     (-X, 0, RIDGE), (X, 0, RIDGE)]
f = [(0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7), (4, 5, 9, 8), (6, 7, 8, 9), (5, 6, 9), (7, 4, 8)]
glass.from_pydata(v, [], f)
if not MONO:
    obj("glass", glass, M["glass"])

# Frame: posts, eaves, gables, ridge and mullions.
fr = M["frame"]
corners = [(-X, -Y), (X, -Y), (X, Y), (-X, Y)]
for (x, y) in corners:
    bar((x, y, BASE), (x, y, EAVE), T, fr)
for i in range(4):
    (x0, y0), (x1, y1) = corners[i], corners[(i + 1) % 4]
    bar((x0, y0, BASE + 0.01), (x1, y1, BASE + 0.01), T, fr)
    bar((x0, y0, EAVE), (x1, y1, EAVE), T, fr)
for x in (-X, X):
    bar((x, -Y, EAVE), (x, 0, RIDGE), T, fr)
    bar((x, Y, EAVE), (x, 0, RIDGE), T, fr)
bar((-X - 0.03, 0, RIDGE), (X + 0.03, 0, RIDGE), T * 1.2, fr)
for x in (0.0,):
    for y in (-Y, Y):
        bar((x, y, BASE), (x, y, EAVE), T * 0.7, fr)
        bar((x, y, EAVE), (x, 0, RIDGE), T * 0.7, fr)
for y in (-Y, Y):
    bar((-X, y, 0.55), (X, y, 0.55), T * 0.6, fr)
for x in (-X, X):
    bar((x, -Y, 0.55), (x, Y, 0.55), T * 0.6, fr)
# Finials: a post and a ball at each end of the ridge.
for x in (-X - 0.01, X + 0.01):
    bar((x, 0, RIDGE), (x, 0, RIDGE + 0.07), T * 0.8, fr)
    sphere("finial", (x, 0, RIDGE + 0.1), 0.04, fr)


# --- Fern: a rosette of arching fronds with paired leaflets. ---
def frond(base, heading, lift, length, n=10, leaf=0.1, mat_a=M["moss"], mat_b=M["moss_d"]):
    hx, hy = math.cos(heading), math.sin(heading)
    pts = []
    for i in range(24):
        t = i / 23
        # Rises steeply, then arches out and droops a little at the tip.
        r = length * t
        z = base[2] + length * (lift * math.sin(t * math.pi * 0.62) - 0.12 * t * t)
        pts.append(Vector((base[0] + hx * r * (0.35 + 0.65 * t), base[1] + hy * r * (0.35 + 0.65 * t), z)))
    for a, b in zip(pts, pts[1:]):
        bar(a, b, 0.016, mat_b, "rachis")
    verts, faces = [], []
    for i in range(n):
        t = 0.12 + 0.84 * i / (n - 1)
        k = t * 23
        p = pts[int(k)].lerp(pts[min(int(k) + 1, 23)], k - int(k))
        tang = (pts[min(int(k) + 1, 23)] - pts[int(k)]).normalized()
        side = tang.cross(Vector((0, 0, 1))).normalized()
        L = leaf * (1.0 - 0.75 * (i / (n - 1)) ** 1.3) + 0.012
        for s in (1, -1):
            tip = p + side * s * L + tang * L * 0.55 + Vector((0, 0, -L * 0.15))
            mid = p + (tip - p) * 0.5
            wv = tang * L * 0.28
            o = len(verts)
            verts += [p, mid + wv + Vector((0, 0, 0.006)), tip, mid - wv + Vector((0, 0, 0.006))]
            faces.append((o, o + 1, o + 2, o + 3))
    me = bpy.data.meshes.new("leaves")
    me.from_pydata([tuple(v) for v in verts], [], faces)
    o = obj("leaves", me, mat_a)
    o.data.materials.append(mat_b)
    for j, poly in enumerate(o.data.polygons):
        poly.material_index = (j // 2) % 2 if j % 4 < 2 else 0


root = (-0.04, 0.0, SOIL + 0.03)
for k, (h, lift, ln) in enumerate([(0.2, 1.15, 0.5), (1.25, 1.1, 0.46), (2.3, 1.2, 0.48), (3.3, 1.05, 0.44),
                                   (4.3, 1.2, 0.5), (5.3, 1.1, 0.45), (0.75, 1.5, 0.42), (3.9, 1.55, 0.4), (2.8, 1.6, 0.38)]):
    frond(root, h, lift, ln)

# A coral-capped mushroom and a stone near the front.
bar((0.27, -0.24, SOIL), (0.27, -0.24, SOIL + 0.09), 0.03, M["stem"], "stem")
sphere("cap", (0.27, -0.24, SOIL + 0.09), 0.07, M["cap"], squash=(1, 1, 0.55))
bar((0.35, -0.15, SOIL), (0.35, -0.15, SOIL + 0.055), 0.02, M["stem"], "stem")
sphere("cap2", (0.35, -0.15, SOIL + 0.055), 0.045, M["cap"], squash=(1, 1, 0.55))
sphere("stone", (0.27, 0.22, SOIL + 0.01), 0.08, M["stone"], squash=(1.3, 1, 0.6), seg=7, rings=5)

# The themed icon is one flat colour: soil and moss would fill the case into a blob, so it keeps
# only the frame, the tray and the fern.
if MONO:
    for o in list(scene.objects):
        if o.name.split(".")[0] in ("stratum", "moss", "moss2", "cap", "cap2", "stem", "stone"):
            bpy.data.objects.remove(o)

for o in scene.objects:
    if o.type == "MESH":
        for p in o.data.polygons:
            p.use_smooth = False

# --- Camera: orthographic, isometric angle, a little steeper to show the fern. ---
target = Vector((0, 0, 0.6))
cam_dir = Vector((1.0, -1.0, 1.12)).normalized()
cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
scene.collection.objects.link(cam)
cam.location = target + cam_dir * 10
cam.rotation_euler = (-cam_dir).to_track_quat("-Z", "Y").to_euler()
cam.data.type = "ORTHO"
# Launchers keep only the central 66 of 108dp for certain; the finial and tray corners
# reach about 34dp from the centre, which every mask shape still shows.
cam.data.ortho_scale = 2.92
cam.data.shift_y = -0.028
scene.camera = cam

# --- Light: key from upper left, cool rim from behind, dark green ambient. ---
world = bpy.data.worlds.new("w")
world.use_nodes = True
world.node_tree.nodes["Background"].inputs["Color"].default_value = hexc("#1d4a3b")
world.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.9
scene.world = world


def light(kind, rot, energy, color="#ffffff", size=0.0):
    ld = bpy.data.lights.new(kind, kind)
    ld.energy = energy
    ld.color = hexc(color)[:3]
    if size:
        ld.angle = size
    lo = bpy.data.objects.new(kind, ld)
    scene.collection.objects.link(lo)
    lo.rotation_euler = [math.radians(a) for a in rot]
    return lo


light("SUN", (40, 0, -20), 4.2, "#fff6e4", size=math.radians(8))
light("SUN", (70, 0, 160), 1.6, "#cfeef9", size=math.radians(4))

r = scene.render
r.engine = "CYCLES"
scene.cycles.samples = 96
scene.cycles.use_denoising = True
scene.cycles.device = "CPU"
r.film_transparent = True
r.resolution_x = r.resolution_y = SIZE
r.image_settings.file_format = "PNG"
r.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"
if MONO:
    scene.world.node_tree.nodes["Background"].inputs["Strength"].default_value = 3
r.filepath = OUT
bpy.ops.render.render(write_still=True)
print("wrote", OUT)
