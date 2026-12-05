"""Renders the Keepwell lantern from the game's camera for the launcher icon, the splash and the store.

    heavy blender -b --factory-startup --python tools/art/icon.py -- <render-dir>

Builds the lantern from buildings.py with cel bands and ink, and frames it with the camera of
preview.py (orthographic, yaw 45, pitch 35, sun from the upper left) on a transparent background.
Each framing renders once at 2048 px; tools/art/store.py adds the outer outline and the glow and
scales the masters down, which keeps the small sizes sharp. Writes into <render-dir>:

  icon_2048.png   the lantern inside the adaptive icon's mask; also the splash framing
  store_2048.png  a larger lantern for the Play Store icon
  hero_2048.png   a tight render for the feature graphic

With --check it writes check_<yaw>.png instead: 512 px close-ups with the lantern turned 0, 120
and 240 degrees, for looking at every joint of the frame.
"""
import math
import sys
from pathlib import Path

import bpy
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).parent))

import buildings  # noqa: E402
import kit  # noqa: E402
import preview  # noqa: E402

MASTER = 2048
# Framing -> share of the canvas the lantern's farthest vertex may reach from the centre. The icon
# mask's edge is at 36/108 (0.333); store.py's outline adds about 0.012 round the model.
JOBS = [("icon", 0.315), ("store", 0.40), ("hero", 0.46)]


PITCH = 30  # a little flatter than the game's 35, so more of the flame clears the top collar


def aim(pitch):
    """Points the camera of preview.py down at the given pitch, from the game's yaw of 45."""
    cam = bpy.context.scene.camera
    yaw, p = math.radians(45), math.radians(pitch)
    back = kit.g2b(math.cos(p) * math.sin(yaw), math.sin(p), math.cos(p) * math.cos(yaw))
    cam.location = back * 20
    cam.rotation_euler = (-back).to_track_quat("-Z", "Y").to_euler()


def build():
    kit.reset()
    buildings.lantern()
    # Harder bands than the game's, so the bronze shows lit and shaded faces at icon size.
    kit.cel(bands=(1.08, 0.74, 0.5))
    # Thin: store.py draws the thick outer outline, and a wide hull pokes through the collars at
    # the post joints.
    kit.ink(0.012)


def frame(reach):
    """Centres the camera on the lantern and sets its scale so the lantern's farthest vertex from
    the centre sits at reach times the canvas width."""
    cam = bpy.context.scene.camera
    bpy.context.view_layer.update()  # the camera's matrix_world is stale until the scene updates
    inv = cam.matrix_world.inverted()
    pts = [inv @ (o.matrix_world @ v.co) for o in bpy.context.scene.objects if o.type == "MESH" for v in o.data.vertices]
    xs, ys = [p.x for p in pts], [p.y for p in pts]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    r = max(((p.x - cx) ** 2 + (p.y - cy) ** 2) ** 0.5 for p in pts)
    cam.location = cam.matrix_world @ Vector((cx, cy, 0))
    cam.data.ortho_scale = r / reach


def check(out):
    sc = bpy.context.scene
    sc.render.resolution_x = sc.render.resolution_y = 512
    meshes = [o for o in sc.objects if o.type == "MESH"]
    for yaw in (0, 120, 240):
        for o in meshes:
            o.rotation_euler = (0, 0, math.radians(yaw))
        frame(0.47)
        sc.render.filepath = str(out / f"check_{yaw}.png")
        bpy.ops.render.render(write_still=True)
        print("rendered check", yaw)


def main():
    args = sys.argv[sys.argv.index("--") + 1:]
    out = Path(args[0])
    out.mkdir(parents=True, exist_ok=True)
    build()
    preview._setup(1.0)
    aim(PITCH)
    sc = bpy.context.scene
    sc.render.image_settings.color_mode = "RGBA"
    if "--check" in args:
        check(out)
        return
    sc.render.resolution_x = sc.render.resolution_y = MASTER
    for name, reach in JOBS:
        frame(reach)
        sc.render.filepath = str(out / f"{name}_{MASTER}.png")
        bpy.ops.render.render(write_still=True)
        print("rendered", name)


main()
