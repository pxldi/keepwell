"""Renders the Keepwell lantern from the game's camera for the launcher icon, the splash and the store.

    heavy blender -b --factory-startup --python tools/art/icon.py -- <out-dir>

Builds the lantern from buildings.py with the game's cel bands and ink, frames it with the camera
of preview.py (orthographic, yaw 45, pitch 35, sun from the upper left) on a transparent
background, and adds a soft glow round the flame. Writes into <out-dir>:

  fg_<px>.png      adaptive-icon foreground layers, the lantern inside the 66/108 safe circle
  splash_<px>.png  the same framing at the sizes the Android 12 splash draws (288 dp)
  store_512.png    a larger lantern for the Play Store icon, to lay over the background
  hero_1600.png    a tight render for lockups and the feature graphic
"""
import sys
from pathlib import Path

import bpy
import numpy as np
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).parent))

import buildings  # noqa: E402
import kit  # noqa: E402
import preview  # noqa: E402

# Canvas size in px -> share of the canvas the lantern's farthest point may reach from the centre.
SAFE = 0.295  # inside the 33/108 safe radius, with a little room for the ink
JOBS = ([(f"fg_{px}", px, SAFE) for px in (108, 162, 216, 324, 432)]
        + [(f"splash_{px}", px, SAFE) for px in (576, 864, 1152)]
        + [("store_512", 512, 0.40), ("hero_1600", 1600, 0.46)])
GLOW = (1.0, 0.62, 0.22)


def build():
    kit.reset()
    buildings.lantern()
    kit.cel()
    kit.ink(0.03)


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


def blur(a, radius):
    """Three box blurs in a row, close to a Gaussian, on a 2D array."""
    r = max(1, int(radius))
    for _ in range(3):
        for axis in (0, 1):
            c = np.cumsum(np.pad(a, [(r + 1, r) if i == axis else (0, 0) for i in range(2)], mode="edge"), axis=axis)
            hi = np.take(c, range(2 * r + 1, c.shape[axis]), axis=axis)
            lo = np.take(c, range(0, c.shape[axis] - 2 * r - 1), axis=axis)
            a = (hi - lo) / (2 * r + 1)
    return a


def glow(path, px):
    """Lays a warm glow under the render, spread from the fire's own pixels."""
    img = bpy.data.images.load(str(path))
    p = np.array(img.pixels[:]).reshape(px, px, 4)
    rgb, a = p[..., :3], p[..., 3]
    fire = ((rgb[..., 0] > 0.97) & (rgb[..., 1] > 0.4) & (a > 0.5)).astype(float)
    g = np.clip(blur(fire, px * 0.07) * 3.0, 0, 0.85) + np.clip(blur(fire, px * 0.012) * 1.5, 0, 0.6)
    g = np.clip(g, 0, 0.9)
    out_a = a + g * (1 - a)
    col = np.array(GLOW)
    out = (rgb * a[..., None] + col * (g * (1 - a))[..., None]) / np.maximum(out_a, 1e-6)[..., None]
    p = np.dstack([np.clip(out, 0, 1), out_a])
    img.pixels.foreach_set(p.astype(np.float32).ravel())
    img.filepath_raw = str(path)
    img.file_format = "PNG"
    img.save()
    bpy.data.images.remove(img)


def main():
    out = Path(sys.argv[sys.argv.index("--") + 1])
    out.mkdir(parents=True, exist_ok=True)
    build()
    preview._setup(1.0)
    sc = bpy.context.scene
    sc.render.image_settings.color_mode = "RGBA"
    for name, px, reach in JOBS:
        frame(reach)
        sc.render.resolution_x = sc.render.resolution_y = px
        sc.render.filepath = str(out / f"{name}.png")
        bpy.ops.render.render(write_still=True)
        glow(out / f"{name}.png", px)
        print("rendered", name)


main()
