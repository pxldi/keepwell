"""A small rig for troops and raiders: rigid parts hung on bones, with clips posed by hand.

No skinning, so the glTF carries plain node animation that Filament plays cheaply. Figures face
+z, the way the game's facing angle 0 points.
"""
import math

import bpy
from mathutils import Vector

from kit import Model, g2b

FPS = 24


class Rig:
    """An armature with named bones; parts are attached to a bone and joined per bone."""

    def __init__(self, name, bones):
        """bones: name -> (parent or None, head xyz, tail xyz), game coordinates."""
        self.name = name
        arm = bpy.data.armatures.new(name)
        self.ob = bpy.data.objects.new(name, arm)
        bpy.context.scene.collection.objects.link(self.ob)
        bpy.context.view_layer.objects.active = self.ob
        bpy.ops.object.mode_set(mode="EDIT")
        for bname, (parent, head, tail) in bones.items():
            eb = arm.edit_bones.new(bname)
            eb.head = g2b(*head)
            eb.tail = g2b(*tail)
            eb.roll = 0.0
            if parent:
                eb.parent = arm.edit_bones[parent]
        bpy.ops.object.mode_set(mode="OBJECT")
        self.parts = {b: [] for b in bones}

    def attach(self, bone, ob):
        self.parts[bone].append(ob)
        return ob

    def finish(self, model):
        """Joins each bone's parts and hangs them on the bone, keeping where they are."""
        for bone, parts in self.parts.items():
            if not parts:
                continue
            ob = model.join(f"{self.name}.{bone}", parts)
            pb = self.ob.data.bones[bone]
            ob.parent = self.ob
            ob.parent_type = "BONE"
            ob.parent_bone = bone
            # Bone parenting is relative to the bone's tail; cancel that so the part stays put.
            tail = self.ob.matrix_world @ pb.matrix_local
            tail.translation = self.ob.matrix_world @ pb.tail_local
            ob.matrix_parent_inverse = tail.inverted()

    def clip(self, name, frames, keys):
        """keys: bone -> list of (frame, (pitch, yaw, roll) degrees, optional lift xyz)."""
        act = bpy.data.actions.new(name)
        act.use_fake_user = True
        self.ob.animation_data_create()
        self.ob.animation_data.action = act
        for pb in self.ob.pose.bones:
            pb.rotation_mode = "XYZ"
        for bone, seq in keys.items():
            pb = self.ob.pose.bones[bone]
            for k in seq:
                f, rot = k[0], k[1]
                lift = k[2] if len(k) > 2 else (0, 0, 0)
                pb.rotation_euler = tuple(math.radians(a) for a in rot)
                # Pose-bone axes for a bone pointing straight down or up: x stays x, the rest follows.
                pb.location = Vector(lift)
                pb.keyframe_insert("rotation_euler", frame=f)
                pb.keyframe_insert("location", frame=f)
        for pb in self.ob.pose.bones:
            pb.rotation_euler = (0, 0, 0)
            pb.location = (0, 0, 0)
        self.ob.animation_data.action = None
        act.frame_range = (0, frames)
        return act


