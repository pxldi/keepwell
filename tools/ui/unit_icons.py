"""Renders the troop icons from the game's own models and the spell icons from their emblems.

    HEAVY_MEM=4 heavy blender -b --factory-startup --python tools/ui/unit_icons.py -- <out-dir> [name ...]

Writes <name>.png at 256 px on a transparent background and small/<name>.png (twice the ink, for
28 dp and under), then `python3 tools/ui/icons3d.py <out-dir>` installs them. The camera, the sun,
the framing and the ink are those of tools/ui/building_icons.py, so the army sheet and the Build
sheet read as one set.

A troop's icon is its model standing in the first frame of its Idle, without its own ink, unless
POSES gives it another pose. A spell has no model in the game, so tools/art/spells.py builds a
small emblem for it, cut in flat faces and lit with the village's three planes. Names match KwIcon.
"""
import math
import sys
from pathlib import Path

import bmesh
import bpy
from mathutils import Matrix, Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
import building_icons as bi  # noqa: E402
import kit  # noqa: E402
import spells  # noqa: E402

# Icon name -> the troop's model (core/Campaign.kt, Models.unit). The Keeper is the village's hero.
TROOPS = {
    'brute': 'clay_brute',
    'archer': 'wicker_archer',
    'barkshield': 'bark_shield',
    'slinger': 'wicker_slinger',
    'colossus': 'moss_colossus',
    'ram': 'stone_ram',
    'wisp': 'lantern_wisp',
    'keeper': 'keeper',
}
ICONS = list(TROOPS) + list(spells.SPELLS)
# The army sheet and the spell bar draw these icons at 48 dp at most, so 256 px installs them for a
# 48 dp base (tools/ui/icons3d.py); the Build sheet's building icons need 512.
SIZE = 256
# Figures on two legs are drawn from the knees up: whole, they are thin upright shapes, and at
# 24 dp their heads, weapons and glows are a few pixels each. Each part hangs on one bone, so
# leaving out the shins and feet takes whole parts away and opens no hole in what is left.
# Four-legged troops and the wisp keep the whole model.
KNEES_UP = {'brute', 'archer', 'barkshield', 'slinger', 'keeper'}
LOWER_LEG = ('.shin_', '.foot_')


# Troops that share a body need poses that tell them apart at 24 dp: the clip and the moment of it
# (0 to 1) a troop stands in, the degrees it is turned about the vertical, an arm ('l' or 'r') swung
# up about the shoulder by so many degrees, and its fist turned back about the wrist. The archer
# draws its bow turned so the arc and the string face the camera; the slinger holds its arm up
# with the sling and its glowing stone hanging from the fist. In the Idle both
# showed the same wicker body, and the attack poses alone read no better, because both troops
# share the archer's draw and its bow was seen end on.
POSES = {
    'archer': {'clip': ('Attack', 0.55), 'turn': 40.0},
    'slinger': {'arm': ('r', 150.0), 'wrist': -110.0},
}


def troop(model, pose=('Idle', 0.0)):
    """Imports the model, stands it in the first frame of its Idle, and keeps its parts there as
    plain meshes without their ink, each welded into one shape so the new ink runs round it. Also
    returns where each shoulder and fist is, for an arm swung up (POSES)."""
    before = set(bpy.context.scene.objects)
    bpy.ops.import_scene.gltf(filepath=str(bi.MODELS / f'{model}.glb'), merge_vertices=True)
    new = [o for o in bpy.context.scene.objects if o not in before]
    arm = next((o for o in new if o.type == 'ARMATURE'), None)
    if arm is not None:
        clip = next(a for a in bpy.data.actions if a.name.startswith(pose[0]))
        arm.animation_data_create()
        arm.animation_data.action = clip
        if hasattr(arm.animation_data, 'action_slot') and clip.slots:
            arm.animation_data.action_slot = clip.slots[0]
        bpy.context.scene.frame_set(round(clip.frame_range[1] * pose[1]))
    else:
        bpy.context.scene.frame_set(0)
    bpy.context.view_layer.update()
    joints = {}
    if arm is not None:
        for b in arm.pose.bones:
            joints[b.name] = arm.matrix_world @ b.head
    keep = []
    for o in new:
        # The importer adds a hidden ball it draws bones with; it is no part of the model.
        if o.type != 'MESH' or o.name.endswith('.ink') or o.name.endswith('_ink') or o.parent is None:
            continue
        # The posed part, as the world sees it, with every modifier and bone applied.
        me = bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get()))
        me.transform(o.matrix_world)
        bm = bmesh.new()
        bm.from_mesh(me)
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
        bm.to_mesh(me)
        bm.free()
        part = bpy.data.objects.new(o.name + '.icon', me)
        bpy.context.scene.collection.objects.link(part)
        keep.append(part)
    for o in new:
        bpy.data.objects.remove(o, do_unlink=True)
    return keep, joints


def pose(obs, joints, spec):
    """Swings an arm up about its shoulder, turns its fist and turns the figure, as POSES gives them."""
    if 'arm' in spec:
        side, degrees = spec['arm']
        swing = about(joints['upper_' + side], degrees)
        for o in obs:
            if any(f'.{part}_{side}.' in o.name for part in ('upper', 'fore', 'hand')):
                o.data.transform(swing)
        if 'wrist' in spec:
            wrist = about(swing @ joints['hand_' + side], spec['wrist'])
            for o in obs:
                if f'.hand_{side}.' in o.name:
                    o.data.transform(wrist)
    if 'turn' in spec:
        for o in obs:
            o.data.transform(Matrix.Rotation(math.radians(spec['turn']), 4, 'Z'))


def about(at, degrees):
    """A turn by [degrees] about the figure's front-to-back axis through point [at]."""
    return Matrix.Translation(at) @ Matrix.Rotation(math.radians(degrees), 4, 'Y') @ Matrix.Translation(-at)


def emblem(build):
    """Builds a spell's emblem and bakes the village's light planes into it."""
    build()
    obs = [o for o in bpy.context.scene.objects if o.type == 'MESH']
    for o in obs:
        o.data.transform(o.matrix_world)
        o.matrix_world = Matrix.Identity(4)
    kit.cel(planes=True)
    return obs


def one(name, ink, path):
    kit.reset()
    if name in TROOPS:
        spec = POSES.get(name, {})
        obs, joints = troop(TROOPS[name], spec.get('clip', ('Idle', 0.0)))
        pose(obs, joints, spec)
    else:
        obs = emblem(spells.SPELLS[name])
    if name in KNEES_UP:
        for o in [o for o in obs if any(k in o.name for k in LOWER_LEG)]:
            obs.remove(o)
            bpy.data.objects.remove(o, do_unlink=True)
    pts = [v.co for o in obs for v in o.data.vertices]
    lo = Vector([min(p[i] for p in pts) for i in range(3)])
    hi = Vector([max(p[i] for p in pts) for i in range(3)])
    k = 1.0 / max(hi - lo)
    for o in obs:
        o.data.transform(Matrix.Scale(k, 4))
        o.data.update()
    bpy.context.view_layer.update()
    kit.ink(bi.INK * ink)
    bi.render(path, SIZE)
    print('rendered', path)


def main():
    args = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    out = Path(args[0])
    (out / 'small').mkdir(parents=True, exist_ok=True)
    for name in args[1:] or ICONS:
        one(name, 1, out / f'{name}.png')
        one(name, 2, out / 'small' / f'{name}.png')


main()
