"""The villagers: one per habit (core/Villagers.kt). They are plain village folk, a man and a woman,
built for the village and not from the Keeper: no hood, no staff, no gold, a troop's height or a
little less, so the Keeper is the one figure that stands out (docs/ART.md, Villagers).

Each goal dresses both bodies in its own colour and adds one thing that says what the habit is: a
nightcap for sleep, a headband for exercise, a book for study, nothing for the rest. Both are little
clay people with a big round head, dot eyes and pink cheeks. The man wears a belted tunic and has a
round beard; the woman wears a bell of a dress with an apron, and her hair is gathered in a bun. A woman's model is the man's name with "_f"
(core's Models.villager picks one from the habit's id).

A small lantern hangs from the right fist as a part of its own, named "lantern": the game shows it
once the habit has been kept on enough days (godot/villagers.gd). The fist itself sits on the
forearm, so it stays when the lantern is hidden.

The clips keep the names and lengths the game plays (godot/main.gd CLIPS): Idle and Sit of 120
frames, Attack of 54 (a cheer, since villagers never fight) and the Walk the body's stride gives.
Every part hangs rigidly on one bone.
"""
import math

import bpy

from body import Biped, Figure, eyes, through

# model -> (clothes, clothes in shade, what it carries or wears)
LOOKS = {
    "villager": ("sand", "sand_dark", None),
    "villager_sleeper": ("nightcloth", "nightcloth_dark", "nightcap"),
    "villager_runner": ("verdigris", "verdigris_dark", "headband"),
    "villager_reader": ("purple", "purple_dark", "book"),
}
# The woman is drawn this much smaller than the man. He stands about 0.6 tiles high, a little less
# than a troop, so the Keeper stands out.
WOMAN_SCALE = 0.95
# The cheer's peak, where Clips.kt expects an Attack's blow.
STRIKE = 0.55


def body():
    """The build both villagers share: short legs, a pear of a body and a big head. Its stride sets
    the Walk's length."""
    return Biped(ankle=0.03, shin=0.075, thigh=0.075, socket=0.02, belly=0.05, chest=0.15, neck=0.0,
                 hip_w=0.055, shoulder_w=0.105, shoulder_drop=0.035, upper=0.095, fore=0.085,
                 stride=0.18, lift=0.045, dip=0.01, bob=0.014, sway=0.012, hip_yaw=8.0, foot_x=0.055,
                 arm_swing=22.0, arm_out=16.0, elbow=16.0, counter=8.0, lean=4.0)


R = 0.125  # the head's radius


def _head(fig, j, woman):
    m = fig.m
    hd = j["head"][1]
    c = (0, hd + R * 0.86, 0.0)
    with fig.on("head"):
        m.ball("skin", c, R, squash=(1.0, 0.94, 0.97))
        m.ball("skin_dark", (0, c[1] - 0.014, R * 0.97), 0.017)
        eyes(m, c[1] + 0.008, R * 0.93, 0.045, 0.0165)
        for sx in (1, -1):
            m.ball("blush", (sx * 0.074, c[1] - 0.024, R * 0.74), 0.021, squash=(1, 0.7, 0.5))
            m.ball("skin", (sx * R * 0.97, c[1] - 0.008, 0.0), 0.026, squash=(0.6, 1, 0.9))
        # Hair covers the crown down to a line over the brow and the back of the head down to
        # the nape; the woman's falls further at the back and sides.
        low = -0.07 if woman else -0.035
        m.hull("hair", [p for p in _shell(c, R * 1.09) if p[1] - c[1] > 0.066 or (p[2] - c[2] < -0.012 and p[1] - c[1] > low)])
        if woman:
            # Gathered in a bun at the top of the back, with a lock on each side of the brow.
            m.ball("hair", (0, c[1] + 0.115, -0.075), 0.056)
            for sx in (1, -1):
                m.ball("hair", (sx * 0.085, c[1] + 0.052, 0.058), 0.042, squash=(0.9, 1.2, 0.9))
        else:
            # A short round beard under the nose's line, and a tuft that falls over the brow.
            m.ball("hair", (0, c[1] - 0.077, 0.048), 0.075, squash=(1.1, 0.72, 0.95))
            m.ball("hair", (0.03, c[1] + 0.098, 0.062), 0.044, squash=(1.5, 0.75, 1))


def _shell(c, r, n=10):
    """Points on a ball of r round c, for hair hulls cut from it."""
    pts = []
    for i in range(n + 1):
        a = math.pi * i / n
        for k in range(2 * n):
            b = math.pi * k / n
            pts.append((c[0] + r * math.sin(a) * math.cos(b), c[1] + r * math.cos(a), c[2] + r * math.sin(a) * math.sin(b)))
    return pts


def _mark(fig, B, j, mark):
    m = fig.m
    y = j["head"][1] + R * 0.86
    if mark == "nightcap":
        with fig.on("head"):
            # A soft cap that flops back over the head, with a bobble at its tip.
            m.cyl("white", (0, y + 0.052, -0.012), R * 1.1, 0.036, rot=(-10, 0, 0), r_top=R * 1.04)
            m.ball("nightcloth", (0, y + 0.085, -0.02), R * 0.98, squash=(1, 0.72, 1))
            m.capsule("nightcloth", (0.01, y + 0.13, -0.05), (0.05, y + 0.13, -0.15), 0.05)
            m.ball("white", (0.065, y + 0.105, -0.205), 0.042)
    elif mark == "headband":
        with fig.on("head"):
            m.cyl("white", (0, y + 0.035, -0.004), R * 1.12, 0.036, rot=(-8, 0, 0))
            # Its two ends tied at the back.
            for sx in (1, -1):
                m.capsule("white", (sx * 0.012, y + 0.035, -R * 1.08), (sx * 0.045, y - 0.025, -R * 1.25), 0.017)
    elif mark == "book":
        x, y = B.shoulder_w, j["hand_l"][1]
        with fig.on("hand_l"):
            # A closed book held against the hip, its pages towards the camera.
            m.box("book", (x + 0.015, y - 0.035, 0.03), (0.045, 0.14, 0.11))
            m.box("white", (x + 0.017, y - 0.035, 0.04), (0.04, 0.124, 0.095))


def figure(name, woman):
    clothes, shade, mark = LOOKS[name]
    B = body()
    j = B.joints()
    fig = Figure("villager", j, head=1.0, limb=1.15)
    m = fig.m
    hip, ch = j["hips"][1], j["chest"][1]
    with fig.on("hips"):
        if woman:
            # The dress's skirt is a bell to the shins, with an apron over its front.
            m.lathe(shade, (0, 0.06, 0), [(0.135, 0), (0.14, 0.03), (0.115, hip - 0.04), (0.095, hip - 0.005)], n=20)
            m.block("cloth", (0, 0.135, 0.12), (0.12, 0.13, 0.03), top=(0.8, 1.0), rot=(-12, 0, 0))
        else:
            # The tunic's skirt to the knee, and a belt.
            m.cyl(clothes, (0, hip - 0.055, 0), 0.115, 0.09, r_top=0.106)
            m.cyl("leather_dark", (0, hip + 0.012, 0), 0.112, 0.032)
            m.block("hearthgold", (0, hip + 0.028, 0.108), (0.05, 0.042, 0.022))
    with fig.on("chest"):
        m.lathe(clothes, (0, ch - 0.02, 0), [(0.104, 0), (0.112, 0.06), (0.092, 0.13), (0.055, 0.17), (0, 0.18)], n=20)
        # A scarf round the neck in the clothes' darker tone.
        m.ring(shade, (0, ch + 0.142, 0.004), 0.062, 0.03, rot=(90, 0, 0))
        if not woman:
            m.capsule(shade, (0.03, ch + 0.13, 0.072), (0.045, ch + 0.07, 0.108), 0.022)
    _head(fig, j, woman)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        el, hand = j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.capsule(clothes, (x, el, 0), (x, el + B.upper, 0), 0.032)
        with fig.on("fore_" + side):
            m.capsule(clothes, (x, hand + 0.02, 0), (x, el, 0), 0.032)
            m.ball("skin", (x, hand - 0.002, 0), 0.033)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.capsule(shade if woman else "leather", (hx, j["shin_" + side][1], 0), (hx, j["shin_" + side][1] + B.thigh, 0), 0.036)
        with fig.on("shin_" + side):
            m.capsule("leather_dark", (hx, B.ankle, 0), (hx, B.ankle + B.shin, 0), 0.034)
        with fig.on("foot_" + side):
            m.ball("leather_dark", (hx, 0.026, 0.018), 0.042, squash=(0.9, 0.62, 1.3))
    _mark(fig, B, j, mark)
    with fig.on("hand_r"):
        # A small lantern of the Hearth's fire, hanging from the fist by its ring.
        x, y = -B.shoulder_w, j["hand_r"][1] - 0.04
        m.block("bronze_dark", (x, y - 0.005, 0.0), (0.06, 0.02, 0.06))
        m.block("fire", (x, y - 0.045, 0.0), (0.05, 0.06, 0.05))
        m.block("bronze_dark", (x, y - 0.083, 0.0), (0.066, 0.02, 0.066))
        m.box("bronze", (x, y + 0.02, 0.0), (0.02, 0.03, 0.02))

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s,
                       turn=12 * math.sin(2 * math.pi * u), arm_l=("swing", 3 + 2 * s, 10, 16),
                       arm_r=("swing", 4 + 2 * s, 10, 20))

    feet = {"foot_l": ((0.07, -0.02, B.ankle), 0.0, 12.0), "foot_r": ((-0.07, 0.02, B.ankle), 0.0, -12.0)}

    def cheer(arm, nod, bob):
        return B.stand(hip=(0, 0, B.hip - 0.004 + bob), nod=nod, arm_l=arm, arm_r=arm, **feet)

    down, up = ("swing", 4.0, 10, 20), ("at", 0.09, -0.04, 0.15)
    # Both arms thrown up and a little hop at the peak.
    attack = [(0.0, cheer(down, 0, 0.0)), (0.3, cheer(("at", 0.08, -0.12, -0.02), -2, -0.012)), (STRIKE, cheer(up, -8, 0.02)),
              (0.75, cheer(up, -6, 0.005)), (0.9, cheer(("at", 0.08, -0.1, -0.1), 0, 0.0))]

    fig.finish()
    # The lantern is all the right hand holds, so its joined part takes the lantern's name.
    bpy.data.objects[f"{fig.name}.hand_r"].name = f"{fig.name}.lantern"
    fig.clip("Idle", 120, lambda u: B.solve(idle(u)))
    fig.clip("Walk", B.frames(), lambda u: B.solve(B.walk(u)))
    fig.clip("Attack", 54, lambda u: B.solve(through(attack, u)))
    fig.clip("Sit", 120, lambda u: B.solve(_sit(B, u)))
    if woman:
        # Grown as a whole, so the clips keep their shape; the glTF carries it as the root's scale.
        fig.ob.scale = (WOMAN_SCALE,) * 3


def _sit(B, u):
    """On the ground at the door, knees up and forearms on them, breathing slowly."""
    s = math.sin(2 * math.pi * u)
    feet = {"foot_l": ((0.06, -0.12, B.ankle), 0.0, 10.0), "foot_r": ((-0.06, -0.105, B.ankle), 0.0, -10.0)}
    return B.stand(hip=(0, 0.04, 0.1 + 0.003 * s), lean=10 + 1.5 * s, nod=6 - 2 * s,
                   arm_l=("at", 0.02, -0.12, -0.12), arm_r=("at", 0.02, -0.12, -0.12), **feet)


MODELS = {name: (lambda name=name: figure(name, False)) for name in LOOKS}
MODELS.update({f"{name}_f": (lambda name=name: figure(name, True)) for name in LOOKS})
