"""The villagers: one per habit (core/Villagers.kt). They are plain village folk, a man and a woman,
built for the village and not from the Keeper: no hood, no staff, no gold, a troop's height or a
little less, so the Keeper is the one figure that stands out (docs/ART.md, Villagers).

Each goal dresses both bodies in its own colour and adds one thing that says what the habit is: a
nightcap for sleep, a headband for exercise, a book for study, nothing for the rest. The man wears
a belted tunic over breeches and boots, and has short hair and a beard; the woman wears a long dress
with an apron, and her hair is gathered in a bun. A woman's model is the man's name with "_f"
(core's Models.villager picks one from the habit's id).

A small lantern hangs from the right fist as a part of its own, named "lantern": the game shows it
once the habit has been kept on enough days (godot/villagers.gd). The fist itself sits on the
forearm, so it stays when the lantern is hidden.

The clips keep the names and lengths the game plays (godot/main.gd CLIPS): Idle and Sit of 120
frames, Attack of 54 (a cheer, since villagers never fight) and the Walk the body's stride gives.
Every part is cut in flat faces by body.Carved and hangs rigidly on one bone.
"""
import math

import bpy

from body import Biped, Figure, through

# model -> (clothes, clothes in shade, what it carries or wears)
LOOKS = {
    "villager": ("sand", "sand_dark", None),
    "villager_sleeper": ("nightcloth", "nightcloth_dark", "nightcap"),
    "villager_runner": ("verdigris", "verdigris_dark", "headband"),
    "villager_reader": ("purple", "purple_dark", "book"),
}
# The woman is drawn this much smaller than the man. His head tops out at 0.71, about a troop's
# height (a clay brute 0.67, a wicker archer 0.72), so the Keeper (1.02) stands out.
WOMAN_SCALE = 0.95
# The cheer's peak, where Clips.kt expects an Attack's blow.
STRIKE = 0.55


def body():
    """The build both villagers share. Its stride sets the Walk's length, so it stays as it was."""
    return Biped(ankle=0.035, shin=0.12, thigh=0.12, socket=0.03, belly=0.07, chest=0.18, neck=0.03,
                 hip_w=0.065, shoulder_w=0.12, shoulder_drop=0.04, upper=0.12, fore=0.11,
                 stride=0.18, lift=0.05, dip=0.012, bob=0.012, sway=0.01, hip_yaw=7.0, foot_x=0.065,
                 arm_swing=18.0, arm_out=10.0, elbow=16.0, counter=8.0, lean=5.0)


def _head(fig, j, woman):
    m = fig.m
    hd = j["head"][1]
    c = (0, hd + 0.06, 0.005)
    with fig.on("head"):
        m.ball("skin", c, 0.058)
        m.box("skin_dark", (0, hd + 0.05, 0.062), (0.022, 0.026, 0.02), bevel=0.0)
        for sx in (1, -1):
            m.box("eye", (sx * 0.022, hd + 0.068, 0.056), (0.014, 0.016, 0.01), bevel=0.0)
        # Hair covers the crown down to a line over the brow and the back of the head down to
        # the nape; the woman's falls further at the back and sides.
        low = -0.055 if woman else -0.03
        m.hull("hair", [p for p in _shell(c, 0.068) if p[1] - c[1] > 0.032 or (p[2] - c[2] < -0.01 and p[1] - c[1] > low)])
        if woman:
            # Gathered in a bun at the back.
            m.ball("hair", (0, hd + 0.085, -0.08), 0.036)
        else:
            # A short beard round the jaw, under the mouth's line.
            m.hull("hair", [p for p in _shell(c, 0.064) if p[1] - c[1] < -0.012 and p[2] - c[2] > -0.015])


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
    hd = j["head"][1]
    if mark == "nightcap":
        with fig.on("head"):
            # A soft cap that falls back over the head, with a bobble at its tip.
            m.cyl("nightcloth_dark", (0, hd + 0.09, -0.005), 0.066, 0.035, r_top=0.06, n=8)
            m.cone("nightcloth", (0, hd + 0.115, -0.015), 0.06, 0.15, n=6, rot=(-55, 0, 12))
            m.ball("white", (0.028, hd + 0.17, -0.13), 0.03)
    elif mark == "headband":
        with fig.on("head"):
            m.cyl("white", (0, hd + 0.085, 0.0), 0.066, 0.026, n=8)
            # Its two ends tied at the back.
            for sx in (1, -1):
                m.box("white", (sx * 0.02, hd + 0.075, -0.075), (0.04, 0.05, 0.02), rot=(20, 0, sx * 20), bevel=0.0)
    elif mark == "book":
        x, y = B.shoulder_w, j["hand_l"][1]
        with fig.on("hand_l"):
            # A closed book held against the hip, its pages towards the camera.
            m.box("book", (x + 0.015, y - 0.035, 0.03), (0.045, 0.14, 0.11), bevel=0.0)
            m.box("white", (x + 0.017, y - 0.035, 0.04), (0.04, 0.124, 0.095), bevel=0.0)


def figure(name, woman):
    clothes, shade, mark = LOOKS[name]
    B = body()
    j = B.joints()
    fig = Figure("villager", j)
    m = fig.m
    hip, ch = j["hips"][1], j["chest"][1]
    with fig.on("hips"):
        if woman:
            # The dress's skirt reaches the ankles, with an apron over its front.
            m.cyl(shade, (0, 0.075, 0), 0.13, hip - 0.06, r_top=0.088, n=8)
            m.block("cloth", (0, 0.2, 0.105), (0.1, 0.15, 0.025), top=(0.85, 1.0), rot=(-10, 0, 0), bevel=0.0)
        else:
            # The tunic's skirt to mid thigh, and a belt.
            m.cyl(clothes, (0, hip - 0.1, 0), 0.098, 0.12, r_top=0.088, n=8)
            m.cyl("leather_dark", (0, hip - 0.004, 0), 0.09, 0.032, n=8)
            m.block("bronze", (0, hip + 0.012, 0.088), (0.04, 0.036, 0.02), bevel=0.0)
    with fig.on("chest"):
        m.cyl(clothes, (0, ch - 0.01, 0), 0.085, 0.17, r_top=0.098 if woman else 0.104, n=8)
        # Round the shoulders: a shawl for the woman, the tunic's yoke for the man.
        m.block(shade, (0, ch + 0.15, -0.005), (0.22 if woman else 0.24, 0.05, 0.15), bevel=0.02)
        m.cyl("skin", (0, ch + 0.17, 0), 0.035, 0.03, n=6)
        if not woman:
            # The open neck of the tunic.
            m.block("cloth", (0, ch + 0.12, 0.09), (0.05, 0.05, 0.02), rot=(0, 0, 45), bevel=0.0)
    _head(fig, j, woman)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        el, hand = j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.cyl(clothes, (x, el, 0), 0.037, B.upper + 0.01, n=6)
        with fig.on("fore_" + side):
            m.cyl(shade, (x, hand + 0.02, 0), 0.034, B.fore - 0.02, r_top=0.037, n=6)
            m.block("skin", (x, hand - 0.005, 0), (0.05, 0.055, 0.055), bevel=0.012)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl(shade if woman else "leather", (hx, j["shin_" + side][1], 0), 0.038, B.thigh, n=6)
        with fig.on("shin_" + side):
            m.cyl("leather_dark", (hx, B.ankle, 0), 0.034 if woman else 0.04, B.shin, r_top=0.038 if woman else 0.042, n=6)
        with fig.on("foot_" + side):
            m.block("leather_dark", (hx, 0.018, 0.02), (0.06, 0.036, 0.1), bevel=0.012)
    _mark(fig, B, j, mark)
    with fig.on("hand_r"):
        # A small lantern of the Hearth's fire, hanging from the fist by its ring.
        x, y = -B.shoulder_w, j["hand_r"][1] - 0.04
        m.block("bronze_dark", (x, y - 0.005, 0.0), (0.06, 0.02, 0.06), bevel=0.0)
        m.block("fire", (x, y - 0.045, 0.0), (0.05, 0.06, 0.05), bevel=0.0)
        m.block("bronze_dark", (x, y - 0.083, 0.0), (0.066, 0.02, 0.066), bevel=0.0)
        m.box("bronze", (x, y + 0.02, 0.0), (0.02, 0.03, 0.02), bevel=0.0)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s,
                       turn=12 * math.sin(2 * math.pi * u), arm_l=("swing", 3 + 2 * s, 10, 16),
                       arm_r=("swing", 4 + 2 * s, 10, 20))

    feet = {"foot_l": ((0.07, -0.02, B.ankle), 0.0, 12.0), "foot_r": ((-0.07, 0.02, B.ankle), 0.0, -12.0)}

    def cheer(arm, nod, bob):
        return B.stand(hip=(0, 0, B.hip - 0.004 + bob), nod=nod, arm_l=arm, arm_r=arm, **feet)

    down, up = ("swing", 4.0, 10, 20), ("at", 0.06, -0.04, 0.21)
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
    feet = {"foot_l": ((0.07, -0.17, B.ankle), 0.0, 10.0), "foot_r": ((-0.07, -0.15, B.ankle), 0.0, -10.0)}
    return B.stand(hip=(0, 0.04, 0.13 + 0.003 * s), lean=10 + 1.5 * s, nod=6 - 2 * s,
                   arm_l=("at", 0.02, -0.15, -0.16), arm_r=("at", 0.02, -0.15, -0.16), **feet)


MODELS = {name: (lambda name=name: figure(name, False)) for name in LOOKS}
MODELS.update({f"{name}_f": (lambda name=name: figure(name, True)) for name in LOOKS})
