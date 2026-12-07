"""The villagers: one per habit (core/Villagers.kt). Each is the Keeper's body (units.keeper) in a
cloak of its goal's colour, with one thing that says what the habit is: a nightcap for sleep, a
headband for exercise, a book for study, nothing for the rest. None wears the Keeper's circlet.

The Keeper's lantern on its staff stays in the right hand as a part of its own, named "lantern":
the game shows it once the habit has been kept on enough days (godot/villagers.gd). Besides the
Keeper's clips a villager gets a calmer Idle and Sit, for the doorstep of a missed day.

The art direction is being redone; core's Models.villager names these models, so new art only
has to keep the names.
"""
import math

import bpy

import kit
import units

# model -> (cloak, cloak in shade, what it carries or wears)
LOOKS = {
    "villager": ("cloth", "sand_dark", None),
    "villager_sleeper": ("nightcloth", "nightcloth_dark", "nightcap"),
    "villager_runner": ("verdigris", "verdigris_dark", "headband"),
    "villager_reader": ("purple", "purple_dark", "book"),
}
CLOAK = {"embercloth": 0, "embercloth_dark": 1}
# The circlet marks the Keeper alone.
CIRCLET = {"bronze", "hearth_gold"}


def _named(ob):
    return ob.material_slots[0].material.name if ob.material_slots and ob.material_slots[0].material else ""


def villager(name):
    cloak, shade, mark = LOOKS[name]

    def dress(fig, B, j):
        m = fig.m
        for part in [p for p in fig.parts["head"] if _named(p) in CIRCLET]:
            fig.parts["head"].remove(part)
            m.parts.remove(part)
            bpy.data.objects.remove(part)
        for parts in fig.parts.values():
            for p in parts:
                for slot in p.material_slots:
                    if slot.material and slot.material.name in CLOAK:
                        slot.material = kit.material((cloak, shade)[CLOAK[slot.material.name]])
        hd = j["head"][1]
        if mark == "nightcap":
            with fig.on("head"):
                # A soft cap that falls back over the hood, with a bobble at its tip.
                m.cyl("nightcloth_dark", (0, hd + 0.085, -0.005), 0.066, 0.03, r_top=0.062, bevel=0.01, n=16)
                m.cone("nightcloth", (0, hd + 0.105, -0.01), 0.06, 0.15, n=12, rot=(-50, 0, 12))
                m.ball("white", (0.025, hd + 0.17, -0.12), 0.026)
        elif mark == "headband":
            with fig.on("head"):
                m.cyl("white", (0, hd + 0.05, 0.003), 0.063, 0.024, bevel=0.006, n=16)
                # Its two ends tied at the back.
                for sx in (1, -1):
                    m.box("white", (sx * 0.018, hd + 0.04, -0.07), (0.016, 0.05, 0.012), rot=(20, 0, sx * 20), bevel=0.004)
        elif mark == "book":
            x, y = B.shoulder_w, j["hand_l"][1]
            with fig.on("hand_l"):
                # A closed book held against the hip, its pages towards the camera.
                m.box("leather", (x + 0.012, y - 0.035, 0.03), (0.036, 0.13, 0.095), bevel=0.01)
                m.box("white", (x + 0.014, y - 0.035, 0.038), (0.034, 0.116, 0.08), bevel=0.004)
                m.box("bronze", (x + 0.012, y - 0.035, 0.079), (0.04, 0.03, 0.012), bevel=0.004)

        def idle(u):
            s = math.sin(2 * math.pi * u)
            return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s,
                           turn=12 * math.sin(2 * math.pi * u), arm_l=("swing", 3 + 2 * s, 10, 16),
                           arm_r=("swing", 6 + 2 * s, 12, 30))
        return idle

    fig, B = units.keeper(dress)
    # The staff is all the right hand holds, so its joined part is the lantern.
    bpy.data.objects[f"{fig.name}.hand_r"].name = f"{fig.name}.lantern"
    fig.clip("Sit", 120, lambda u: B.solve(_sit(B, u)))


def _sit(B, u):
    """On the ground at the door, knees up and forearms on them, breathing slowly."""
    s = math.sin(2 * math.pi * u)
    feet = {"foot_l": ((0.07, -0.17, B.ankle), 0.0, 10.0), "foot_r": ((-0.07, -0.15, B.ankle), 0.0, -10.0)}
    return B.stand(hip=(0, 0.04, 0.13 + 0.003 * s), lean=10 + 1.5 * s, nod=6 - 2 * s,
                   arm_l=("at", 0.02, -0.15, -0.16), arm_r=("at", 0.02, -0.15, -0.16), **feet)


MODELS = {name: (lambda name=name: villager(name)) for name in LOOKS}
