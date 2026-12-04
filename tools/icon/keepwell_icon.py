"""Renders the Keepwell launcher icon: the Keep-age hall from the game, seen from the game's camera.

    blender -b -P tools/icon/keepwell_icon.py -- <out.png> [size] [--mono]

The output is the adaptive icon's foreground layer: transparent background, the hall inside the
central 66/108 safe zone. It renders at a quarter of [size] and scales up without smoothing, so the
icon has the same pixel look as the game. --mono renders a white silhouette for the themed icon.
The model comes from app/src/main/assets/models/hall_3.glb, which tools/make_models.py writes.
"""
import math
import os
import sys

import bpy
from mathutils import Vector

argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
OUT = argv[0] if argv else "/tmp/keepwell_icon.png"
SIZE = int(argv[1]) if len(argv) > 1 and argv[1].isdigit() else 432
MONO = "--mono" in argv
HERE = os.path.dirname(os.path.abspath(__file__))
MODEL = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "models", "hall_3.glb")

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
bpy.ops.import_scene.gltf(filepath=MODEL)

meshes = [o for o in scene.objects if o.type == "MESH"]
if MONO:
    white = bpy.data.materials.new("white")
    white.use_nodes = True
    nodes = white.node_tree.nodes
    nodes.clear()
    em = nodes.new("ShaderNodeEmission")
    em.inputs["Color"].default_value = (1, 1, 1, 1)
    out = nodes.new("ShaderNodeOutputMaterial")
    white.node_tree.links.new(em.outputs[0], out.inputs[0])
    for o in meshes:
        o.data.materials.clear()
        o.data.materials.append(white)

# Frame the model by its bounding box.
pts = [o.matrix_world @ Vector(c) for o in meshes for c in o.bound_box]
lo = Vector((min(p.x for p in pts), min(p.y for p in pts), min(p.z for p in pts)))
hi = Vector((max(p.x for p in pts), max(p.y for p in pts), max(p.z for p in pts)))
target = (lo + hi) / 2

# The game's camera: yaw 45 degrees, pitch 35 degrees, looking from the near corner.
pitch = math.radians(35)
cam_dir = Vector((math.cos(pitch) * math.sqrt(0.5), -math.cos(pitch) * math.sqrt(0.5), math.sin(pitch)))
cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
scene.collection.objects.link(cam)
cam.location = target + cam_dir * 20
cam.rotation_euler = (-cam_dir).to_track_quat("-Z", "Y").to_euler()
cam.data.type = "ORTHO"
# Launchers keep only the central 66 of 108dp for certain, so the hall spans about 64 of them.
cam.data.ortho_scale = (hi - lo).length * 108 / 64 * 0.62
scene.camera = cam

world = bpy.data.worlds.new("w")
world.use_nodes = True
world.node_tree.nodes["Background"].inputs["Color"].default_value = (0.03, 0.08, 0.06, 1)
world.node_tree.nodes["Background"].inputs["Strength"].default_value = 1.6
scene.world = world


def light(rot, energy, color):
    ld = bpy.data.lights.new("sun", "SUN")
    ld.energy = energy
    ld.color = color
    ld.angle = math.radians(6)
    lo_ = bpy.data.objects.new("sun", ld)
    scene.collection.objects.link(lo_)
    lo_.rotation_euler = [math.radians(a) for a in rot]


# Key light from the upper left, as in the game, so the two visible walls differ in shade.
light((45, 0, -35), 8.0, (1.0, 0.97, 0.9))
light((70, 0, 150), 2.0, (0.8, 0.92, 1.0))

r = scene.render
r.engine = "CYCLES"
scene.cycles.samples = 512
scene.cycles.use_denoising = False
scene.cycles.device = "CPU"
r.film_transparent = True
r.resolution_x = r.resolution_y = SIZE // 4
r.filter_size = 0.01
r.image_settings.file_format = "PNG"
r.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"
small = OUT + ".small.png"
r.filepath = small
bpy.ops.render.render(write_still=True)

# Scale up by whole blocks with no smoothing.
img = bpy.data.images.load(small)
w = img.size[0]
src = list(img.pixels)
k = SIZE // w
big = [0.0] * (SIZE * SIZE * 4)
for y in range(SIZE):
    sy = min(y // k, w - 1)
    for x in range(SIZE):
        sx = min(x // k, w - 1)
        i = (sy * w + sx) * 4
        j = (y * SIZE + x) * 4
        # Every block is either solid or empty, as in the game.
        big[j:j + 3] = src[i:i + 3]
        big[j + 3] = 1.0 if src[i + 3] > 0.5 else 0.0
out_img = bpy.data.images.new("icon", SIZE, SIZE, alpha=True)
out_img.pixels = big
out_img.filepath_raw = OUT
out_img.file_format = "PNG"
out_img.save()
os.remove(small)
print("wrote", OUT)
