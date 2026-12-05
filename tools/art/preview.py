"""Renders a model from the game's camera: orthographic, yaw 45, pitch 35, sun from the upper left."""
import math
from pathlib import Path

import bpy
from mathutils import Vector

from kit import g2b


def _setup(size, aim=None):
    sc = bpy.context.scene
    sc.render.engine = "BLENDER_EEVEE"
    sc.render.resolution_x = sc.render.resolution_y = 512
    sc.render.film_transparent = True
    sc.view_settings.view_transform = "Standard"
    world = bpy.data.worlds.new("w")
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs["Color"].default_value = (0.55, 0.6, 0.7, 1)
    world.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.9
    sc.world = world
    sun = bpy.data.objects.new("sun", bpy.data.lights.new("sun", "SUN"))
    sun.data.energy = 3.5
    sc.collection.objects.link(sun)
    d = g2b(0.45, -1, -0.75)
    sun.rotation_euler = (-d).to_track_quat("Z", "Y").to_euler()
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    cam.data.type = "ORTHO"
    cam.data.ortho_scale = size
    sc.collection.objects.link(cam)
    yaw, pitch = math.radians(45), math.radians(35)
    back = g2b(math.cos(pitch) * math.sin(yaw), math.sin(pitch), math.cos(pitch) * math.cos(yaw))
    target = g2b(0, size * 0.22 if aim is None else aim, 0)
    cam.location = target + back * 20
    cam.rotation_euler = (-back).to_track_quat("-Z", "Y").to_euler()
    sc.camera = cam


def _bounds():
    lo, hi = Vector((1e9,) * 3), Vector((-1e9,) * 3)
    for ob in bpy.context.scene.objects:
        if ob.type != "MESH":
            continue
        for c in ob.bound_box:
            p = ob.matrix_world @ Vector(c)
            lo = Vector(map(min, lo, p))
            hi = Vector(map(max, hi, p))
    return lo, hi


def render(name, out_dir, animated=False, size=None):
    """size fixes the framing in world units, so buildings render at one scale and their heights compare."""
    out_dir = Path(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    lo, hi = _bounds()
    size = size or max(hi.x - lo.x, hi.y - lo.y, hi.z - lo.z) * 1.35
    # A model that floats clear of the ground (a flying swarm) is framed on its own middle.
    _setup(size, (lo.z + hi.z) / 2 if lo.z > 0.2 else None)
    sc = bpy.context.scene
    if not animated:
        sc.render.filepath = str(out_dir / f"{name}.png")
        bpy.ops.render.render(write_still=True)
        return
    arm = next(o for o in sc.objects if o.type == "ARMATURE")
    arm.animation_data_create()
    for act in bpy.data.actions:
        arm.animation_data.action = act
        if hasattr(arm.animation_data, "action_slot") and act.slots:
            arm.animation_data.action_slot = act.slots[0]
        end = int(act.frame_range[1])
        for i, f in enumerate(range(0, end, max(1, end // 6))[:6]):
            sc.frame_set(f)
            sc.render.filepath = str(out_dir / f"{name}_{act.name}_{i}.png")
            bpy.ops.render.render(write_still=True)
