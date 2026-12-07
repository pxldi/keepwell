"""Troops and raiders. Troops are hearth constructs: clay, wicker and moss the village shapes and
wakes with an amber glow. Raiders come out of the blight: fog, rot and bog.

Each figure is built in the rest pose on a body from body.py and gets Idle, Walk and Attack.
The Attack's blow lands at 55% of the clip, where Clips.kt expects it.
"""
import math

from mathutils import Matrix, Vector

import kit
from body import Biped, Figure, Quad, through
from kit import g2b

STRIKE = 0.55


def _clips(fig, build, idle, attack):
    fig.finish()
    fig.clip("Idle", 120, lambda u: build.solve(idle(u)))
    fig.clip("Walk", build.frames(), lambda u: build.solve(build.walk(u)))
    fig.clip("Attack", 54, lambda u: build.solve(through(attack, u)))


# --- Troops ------------------------------------------------------------------------------------

def clay_brute():
    """A squat fired-clay golem with a hearth in its chest and a chimney on its back. It
    swings both fists down together."""
    return _clay("clay_brute")


def bark_shield():
    """The shield-bearer: the clay body under a moss helm, with a tall shield of bark planks bound in
    bronze on its left arm, which draws the towers' fire. It strikes like the brute."""
    return _clay("bark_shield", shield=True)


def _clay(name, shield=False):
    B = Biped(ankle=0.04, shin=0.10, thigh=0.09, socket=0.03, belly=0.07, chest=0.2, neck=0.0,
              hip_w=0.075, shoulder_w=0.17, shoulder_drop=0.05, upper=0.12, fore=0.13,
              stride=0.15, lift=0.045, dip=0.015, bob=0.014, sway=0.014, hip_yaw=8.0, foot_x=0.08,
              arm_swing=26.0, arm_out=14.0, elbow=18.0, counter=10.0, lean=8.0)
    j = B.joints()
    fig = Figure(name, j)
    m = fig.m
    with fig.on("hips"):
        m.box("clay_dark", (0, 0.25, 0), (0.2, 0.1, 0.15), bevel=0.04)
        m.box("granite", (0, 0.235, 0.075), (0.12, 0.08, 0.03), bevel=0.012)
    with fig.on("chest"):
        m.ball("clay", (0, 0.43, 0), 0.15, squash=(1.2, 0.85, 0.95))
        m.cyl("clay_dark", (0, 0.43, 0.105), 0.07, 0.045, n=16, rot=(90, 0, 0), bevel=0.015)
        m.ball("amber", (0, 0.43, 0.15), 0.05, squash=(1, 1, 0.55))
        m.ball("moss", (-0.07, 0.545, -0.04), 0.045, squash=(1.3, 0.6, 1.1))
        m.ball("moss_dark", (-0.11, 0.53, 0.01), 0.03, squash=(1.2, 0.6, 1))
        # The chimney leans back so the camera sees it past the shoulders.
        m.cyl("clay_dark", (0.03, 0.47, -0.09), 0.038, 0.15, rot=(-22, 0, 0), bevel=0.012)
        m.cyl("clay", (0.03, 0.6, -0.145), 0.05, 0.03, rot=(-22, 0, 0), bevel=0.01)
        m.ball("fire", (0.03, 0.64, -0.16), 0.032)
    with fig.on("head"):
        m.box("clay_light", (0, 0.585, 0.04), (0.13, 0.1, 0.12), bevel=0.035)
        m.box("clay_dark", (0, 0.545, 0.065), (0.115, 0.03, 0.09), bevel=0.012)
        m.box("clay_dark", (0, 0.622, 0.1), (0.14, 0.028, 0.035), bevel=0.012)
        for sx in (1, -1):
            m.box("amber", (sx * 0.032, 0.594, 0.1), (0.032, 0.022, 0.02), bevel=0.006)
        if shield:
            # A moss helm with a bronze rim over the brow.
            m.ball("moss", (0, 0.645, 0.03), 0.08, squash=(1.05, 0.55, 1.0))
            m.cyl("bronze", (0, 0.632, 0.035), 0.08, 0.018, bevel=0.005, n=16)
    if shield:
        x, el = B.shoulder_w, j["fore_l"][1]
        with fig.on("fore_l"):
            # Bark planks standing side by side, bound by two bronze bands, held out from the forearm.
            sx0 = x + 0.075
            for k, dz in enumerate((-0.06, 0.0, 0.06)):
                m.box("darkwood" if k == 1 else "wood", (sx0, el - 0.07, 0.03 + dz), (0.03, 0.3, 0.06), bevel=0.01)
            for dy in (-0.14, 0.02):
                m.box("bronze", (sx0 + 0.005, el - 0.07 + dy, 0.03), (0.036, 0.025, 0.19), bevel=0.006)
            m.ball("amber", (sx0 + 0.022, el - 0.06, 0.03), 0.026, squash=(0.5, 1, 1))
            m.ball("moss", (sx0 + 0.01, el + 0.07, -0.02), 0.03, squash=(0.6, 0.7, 1.2))
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh = j["upper_" + side][1]
        with fig.on("upper_" + side):
            m.ball("clay_light", (x + sx * 0.01, sh + 0.01, 0), 0.07, squash=(1, 0.8, 1))
            m.cyl("clay", (x, sh - B.upper, 0), 0.045, B.upper)
        el = j["fore_" + side][1]
        with fig.on("fore_" + side):
            m.ball("clay_dark", (x, el, 0), 0.045)
            m.cyl("clay", (x, el - B.fore + 0.02, 0), 0.05, B.fore - 0.02, r_top=0.045)
            m.box("clay_dark", (x, el - B.fore - 0.01, 0.005), (0.1, 0.09, 0.1), bevel=0.03)
            m.box("granite", (x, el - B.fore - 0.04, 0.005), (0.105, 0.035, 0.105), bevel=0.012)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("clay", (hx, j["shin_" + side][1], 0), 0.05, B.thigh)
        with fig.on("shin_" + side):
            m.ball("clay_light", (hx, j["shin_" + side][1], 0.012), 0.045)
            m.cyl("clay_dark", (hx, B.ankle, 0), 0.055, B.shin, r_top=0.048)
        with fig.on("foot_" + side):
            m.box("clay_dark", (hx, 0.022, 0.022), (0.09, 0.045, 0.13), bevel=0.018)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.004 - 0.004 * s), lean=2 + 2 * s, nod=-2 * s,
                       turn=12 * math.sin(4 * math.pi * u) * max(0.0, math.sin(2 * math.pi * u)),
                       arm_l=("swing", 3 + 2 * s, 14, 18 + 3 * s), arm_r=("swing", 3 + 2 * s, 14, 18 + 3 * s))

    feet = {"foot_l": ((0.09, -0.03, B.ankle), 0.0, 10.0), "foot_r": ((-0.09, 0.04, B.ankle), 0.0, -12.0)}

    def key(lean, drop, nod, arm, twist=0.0):
        x, y, z = arm
        return B.stand(hip=(0, 0.005, B.hip - drop), lean=lean, nod=nod, twist=twist,
                       arm_l=("at", x, y, z), arm_r=("at", x, y, z), **feet)

    attack = [
        (0.0, key(5, 0.012, 0, (0.03, -0.08, -0.22))),
        (0.3, key(-6, 0.0, -6, (-0.05, 0.0, 0.2))),
        (0.42, key(-10, -0.008, -10, (-0.07, 0.04, 0.21))),
        (STRIKE, key(24, 0.035, 10, (-0.07, -0.2, -0.13))),
        (0.68, key(20, 0.03, 8, (-0.06, -0.19, -0.15))),
        (0.85, key(10, 0.018, 3, (0.0, -0.12, -0.2))),
    ]
    _clips(fig, B, idle, attack)



def warden(dress=None):
    """The villagers' body (villagers.py): a warden in a cloak with a bronze circlet and a staff
    that carries a lantern of the hearth's fire. It was the Keeper's body until the Keeper became a
    hero (heroes.keeper), and its figure keeps the name, so the villagers' nodes keep theirs.

    dress(fig, B, j) changes the parts before they are joined and returns an Idle to use instead,
    or None. Returns fig and B, so a caller can add clips."""
    B = Biped(ankle=0.035, shin=0.12, thigh=0.12, socket=0.03, belly=0.07, chest=0.18, neck=0.03,
              hip_w=0.065, shoulder_w=0.12, shoulder_drop=0.04, upper=0.12, fore=0.11,
              stride=0.18, lift=0.05, dip=0.012, bob=0.012, sway=0.01, hip_yaw=7.0, foot_x=0.065,
              arm_swing=18.0, arm_out=10.0, elbow=16.0, counter=8.0, lean=5.0)
    j = B.joints()
    fig = Figure("keeper", j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    with fig.on("hips"):
        # The cloak's skirt flares to the knees.
        m.cyl("embercloth_dark", (0, hip - 0.16, 0), 0.11, 0.2, r_top=0.08, bevel=0.015)
        m.cyl("leather_dark", (0, hip - 0.005, 0), 0.085, 0.03, bevel=0.008)
        m.ball("bronze", (0, hip - 0.005, 0.085), 0.018, squash=(1.2, 1, 0.5))
    with fig.on("chest"):
        m.cyl("embercloth", (0, ch - 0.01, 0), 0.085, 0.17, r_top=0.1, bevel=0.02)
        m.box("cloth", (0, ch + 0.07, 0.07), (0.07, 0.12, 0.03), bevel=0.012)
        m.ball("amber", (0, ch + 0.09, 0.09), 0.02, squash=(1, 1, 0.5))
        # A mantle over the shoulders, and the cloak hanging down the back.
        m.box("embercloth_dark", (0, ch + 0.15, -0.01), (0.25, 0.05, 0.15), bevel=0.022)
        m.box("embercloth", (0, ch - 0.02, -0.08), (0.2, 0.3, 0.03), rot=(-6, 0, 0), bevel=0.014)
    with fig.on("head"):
        m.ball("clay_light", (0, hd + 0.06, 0.005), 0.06)
        m.box("clay_dark", (0, hd + 0.03, 0.05), (0.07, 0.035, 0.03), bevel=0.01)
        for sx in (1, -1):
            m.box("amber", (sx * 0.022, hd + 0.07, 0.055), (0.018, 0.012, 0.01), bevel=0.003)
        # The bronze circlet with a single flame-shaped point at the front.
        m.cyl("bronze", (0, hd + 0.095, 0), 0.064, 0.02, r_top=0.066, bevel=0.006, n=16)
        m.cone("hearth_gold", (0, hd + 0.13, 0.058), 0.016, 0.04)
        # A short hood folded down at the back of the neck.
        m.ball("embercloth_dark", (0, hd + 0.02, -0.05), 0.06, squash=(1.2, 0.7, 0.9))
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.ball("bronze_dark", (x, sh, 0), 0.045)
            m.cyl("embercloth", (x, el, 0), 0.035, B.upper)
        with fig.on("fore_" + side):
            m.cyl("embercloth_dark", (x, hand, 0), 0.034, B.fore, r_top=0.036)
            m.ball("clay_light", (x, hand - 0.012, 0), 0.03)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("leather_dark", (hx, j["shin_" + side][1], 0), 0.038, B.thigh)
        with fig.on("shin_" + side):
            m.cyl("leather", (hx, B.ankle, 0), 0.036, B.shin, r_top=0.04)
        with fig.on("foot_" + side):
            m.box("leather_dark", (hx, 0.017, 0.02), (0.06, 0.034, 0.11), bevel=0.014)
    with fig.on("hand_r"):
        # The staff, held upright, with the lantern caged at its head.
        x, y = -B.shoulder_w, j["hand_r"][1] - 0.012
        m.cyl("wood", (x, y - 0.2, 0.0), 0.014, 0.62, bevel=0.0, n=8)
        m.cyl("bronze", (x, y + 0.42, 0.0), 0.03, 0.06, r_top=0.024, bevel=0.006, n=10)
        m.ball("fire", (x, y + 0.47, 0.0), 0.028)
        m.cone("bronze_dark", (x, y + 0.51, 0.0), 0.03, 0.035)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s,
                       turn=10 * math.sin(2 * math.pi * u), arm_l=("swing", 4 + 2 * s, 10, 18),
                       arm_r=("swing", 10 + 2 * s, 12, 40))

    feet = {"foot_l": ((0.07, -0.05, B.ankle), 0.0, 15.0), "foot_r": ((-0.07, 0.05, B.ankle), 0.0, -20.0)}

    def key(lean, nod, arm, twist=0.0):
        x, y, z = arm
        return B.stand(lean=lean, nod=nod, twist=twist, turn=-twist * 0.5,
                       arm_l=("at", x + 0.06, y, z), arm_r=("at", x, y, z), **feet)

    attack = [
        (0.0, key(3, 0, (-0.04, -0.08, -0.16))),
        (0.3, key(-8, -6, (-0.05, 0.05, 0.18), 10.0)),
        (0.45, key(-10, -8, (-0.06, 0.07, 0.2), 14.0)),
        (STRIKE, key(18, 8, (-0.04, -0.18, -0.12), -6.0)),
        (0.7, key(14, 6, (-0.04, -0.17, -0.14), -4.0)),
        (0.85, key(6, 2, (-0.03, -0.12, -0.17))),
    ]
    idle = (dress(fig, B, j) if dress else None) or idle
    _clips(fig, B, idle, attack)
    return fig, B


# --- Raiders -----------------------------------------------------------------------------------

def fog_wolf():
    """A wolf of blight fog in a bone mask, eyes glowing; a ruff and tail of fog puffs. It
    crouches, then lunges and snaps."""
    Q = Quad(length=0.26, height=0.17, width=0.055, upper=0.08, lower=0.08, head_at=(0.07, 0.04),
             tail_at=(0.03, 0.02), paw=0.015, stride=0.2, lift=0.05, stance=0.4)
    j = Q.joints()
    fig = Figure("fog_wolf", j)
    m = fig.m
    with fig.on("body"):
        m.ball("fog_dark", (0, 0.2, 0.07), 0.1, squash=(0.9, 0.95, 1.1))
        m.ball("fog_dark", (0, 0.185, 0.0), 0.085, squash=(0.85, 0.85, 1.3))
        m.ball("fog_dark", (0, 0.19, -0.08), 0.085, squash=(0.85, 0.9, 1.1))
        for x, y, z, r in ((0.055, 0.25, 0.115, 0.055), (-0.055, 0.25, 0.115, 0.055), (0, 0.275, 0.09, 0.06),
                           (0, 0.26, 0.03, 0.05)):
            m.ball("fog", (x, y, z), r)
        for z, h in ((-0.02, 0.045), (-0.075, 0.04)):
            m.cone("bone", (0, 0.255, z), 0.018, h, rot=(-35, 0, 0))
    with fig.on("head"):
        m.ball("fog_dark", (0, 0.26, 0.19), 0.062)
        m.box("bone", (0, 0.25, 0.25), (0.07, 0.06, 0.09), bevel=0.02)
        m.box("rot_dark", (0, 0.218, 0.24), (0.058, 0.024, 0.08), bevel=0.008)
        m.box("black", (0, 0.252, 0.297), (0.03, 0.02, 0.012), bevel=0.004)
        for sx in (1, -1):
            m.ball("blight", (sx * 0.028, 0.272, 0.236), 0.016)
            m.cone("fog_dark", (sx * 0.036, 0.29, 0.165), 0.022, 0.06, rot=(-12, 0, sx * 18))
            m.cone("bone", (sx * 0.02, 0.206, 0.275), 0.006, 0.016, rot=(180, 0, 0))
    with fig.on("tail"):
        for i, (y, z, r) in enumerate(((0.205, -0.17, 0.04), (0.225, -0.215, 0.035), (0.25, -0.255, 0.028))):
            m.ball("fog_dark" if i < 2 else "fog", (0, y, z), r)
    for leg in Q.LEGS:
        x, top, z = j["upper_" + leg]
        hind = leg[0] == "h"
        with fig.on("upper_" + leg):
            m.cyl("fog_dark", (x, top - Q.upper, z), 0.032, Q.upper, r_top=0.05 if hind else 0.042)
        with fig.on("lower_" + leg):
            m.cyl("fog_dark", (x, Q.paw, z), 0.026, Q.upper - 0.005, r_top=0.032)
            m.ball("rot_dark", (x, Q.paw + 0.004, z + 0.01), 0.026, squash=(1, 0.6, 1.3))

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return Q.stand(lift=-0.008 - 0.004 * s, nod=-4 + 3 * s, turn=18 * math.sin(2 * math.pi * u + 1.0),
                       wag=10 * math.sin(4 * math.pi * u), tail_up=6.0)

    attack = [
        (0.0, Q.stand(lift=-0.008, tail_up=8.0)),
        (0.35, Q.stand(fwd=0.02, lift=-0.035, pitch=6.0, nod=-18.0, tail_up=2.0)),
        (STRIKE, Q.stand(fwd=-0.1, lift=0.015, pitch=-10.0, nod=28.0, tail_up=24.0, wag=10.0)),
        (0.68, Q.stand(fwd=-0.08, lift=0.005, pitch=-4.0, nod=16.0, tail_up=18.0, wag=-10.0)),
    ]
    _clips(fig, Q, idle, attack)


def _bow(m, x, y, z, length=0.3):
    """A bow held at the fist, its arc running forward and back so it stands upright once the
    arm points ahead; the belly bulges out to the side away from the body."""
    n = 6
    pts = []
    for i in range(n + 1):
        a = -0.5 + i / n
        pts.append((x + 0.045 * math.cos(math.pi * a) * (1 if x > 0 else -1), y, z + length * a))
    for (x1, y1, z1), (x2, y2, z2) in zip(pts, pts[1:]):
        dx, dz = x2 - x1, z2 - z1
        seg = math.hypot(dx, dz)
        yaw = math.degrees(math.atan2(dx, dz))
        m.cyl("darkwood", (x1, y1, z1), 0.02, seg + 0.008, rot=(90, yaw, 0), bevel=0.0, n=6)
    m.cyl("cloth", (pts[0][0], y, pts[0][2]), 0.01, length, rot=(90, 0, 0), bevel=0.0, n=6)
    m.box("leather", (x, y, z), (0.03, 0.05, 0.05), bevel=0.01)


def wicker_archer():
    """A woven wicker figure with an amber ember in its basket head, a moss cape and a quiver."""
    return _wicker("wicker_archer")


def wicker_slinger():
    """The sling thrower: the wicker body with a pouch of hearth-fired pebbles on its back instead
    of the quiver, and a leather sling with a glowing stone in its right hand."""
    return _wicker("wicker_slinger", sling=True)


def _sling(m, x, y, z):
    """Two cords down from the fist to a leather cradle holding an amber-hot pebble."""
    for dx in (-0.012, 0.012):
        m.cyl("cloth", (x + dx, y - 0.12, z), 0.006, 0.12, bevel=0.0, n=6)
    m.box("leather", (x, y - 0.13, z), (0.05, 0.02, 0.04), bevel=0.008)
    m.ball("ember", (x, y - 0.11, z), 0.022)


def _wicker(name, sling=False):
    B = Biped(ankle=0.03, shin=0.10, thigh=0.10, socket=0.03, belly=0.06, chest=0.16, neck=0.03,
              hip_w=0.055, shoulder_w=0.105, shoulder_drop=0.035, upper=0.11, fore=0.1,
              stride=0.17, lift=0.05, dip=0.012, bob=0.012, sway=0.01, hip_yaw=7.0, foot_x=0.06,
              arm_swing=20.0, arm_out=10.0, elbow=16.0, counter=8.0, lean=5.0)
    j = B.joints()
    fig = Figure(name, j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    with fig.on("hips"):
        m.cyl("wicker_dark", (0, hip - 0.05, 0), 0.075, 0.08, r_top=0.07, bevel=0.015)
        m.cyl("wicker", (0, hip - 0.02, 0), 0.08, 0.025, bevel=0.008)
    with fig.on("chest"):
        # Woven bands, wide at the shoulders.
        for i, (y, r) in enumerate(((ch - 0.005, 0.07), (ch + 0.04, 0.08), (ch + 0.085, 0.09), (ch + 0.125, 0.085))):
            m.cyl("wicker" if i % 2 == 0 else "wicker_dark", (0, y, 0), r, 0.045, r_top=r + 0.008, bevel=0.012)
        m.ball("amber", (0, ch + 0.07, 0.083), 0.022, squash=(1, 1, 0.5))
        # The moss cape over the shoulders and down the back.
        m.box("moss", (0, ch + 0.12, -0.03), (0.2, 0.05, 0.13), bevel=0.02)
        m.box("moss_dark", (0, ch + 0.04, -0.085), (0.16, 0.16, 0.03), rot=(-8, 0, 0), bevel=0.012)
        if sling:
            # A round pouch of pebbles on the back, a few showing at its mouth.
            m.ball("leather", (-0.03, ch + 0.02, -0.12), 0.06, squash=(1, 1.1, 0.8))
            m.cyl("leather_dark", (-0.03, ch + 0.08, -0.12), 0.04, 0.02, bevel=0.005)
            for dx, dz in ((-0.045, -0.11), (-0.015, -0.13), (-0.03, -0.1)):
                m.ball("granite", (dx, ch + 0.1, dz), 0.016)
        else:
            m.cyl("leather", (-0.04, ch - 0.01, -0.11), 0.03, 0.2, rot=(-14, 0, 20), bevel=0.008)
            for k, dx in enumerate((-0.03, -0.045, -0.06)):
                m.cyl("wood", (dx - 0.02, ch + 0.17, -0.14 - 0.008 * k), 0.012, 0.05, rot=(-14, 0, 20), bevel=0.0, n=6)
                m.cone("moss", (dx - 0.035, ch + 0.21, -0.15 - 0.008 * k), 0.016, 0.03, rot=(-14, 0, 20))
    with fig.on("head"):
        m.ball("amber", (0, hd + 0.075, 0.005), 0.05)
        for y, r in ((hd + 0.02, 0.07), (hd + 0.06, 0.088), (hd + 0.1, 0.082)):
            m.cyl("wicker", (0, y, 0), r, 0.022, r_top=r, bevel=0.008, n=14)
        m.cyl("wicker_dark", (0, hd + 0.122, 0), 0.075, 0.02, r_top=0.05, bevel=0.008)
        m.cone("moss_dark", (0, hd + 0.14, 0), 0.05, 0.05)
        for sx in (1, -1):
            m.box("ember", (sx * 0.028, hd + 0.077, 0.082), (0.022, 0.03, 0.012), bevel=0.004)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.ball("wicker_dark", (x, sh, 0), 0.045)
            m.cyl("wicker", (x, el, 0), 0.034, B.upper)
        with fig.on("fore_" + side):
            m.cyl("wicker_dark", (x, hand, 0), 0.032, B.fore, r_top=0.034)
            m.ball("clay", (x, hand - 0.012, 0), 0.034)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("wicker", (hx, j["shin_" + side][1], 0), 0.04, B.thigh)
        with fig.on("shin_" + side):
            m.cyl("wicker_dark", (hx, B.ankle, 0), 0.036, B.shin, r_top=0.04)
            m.cyl("wicker", (hx, B.ankle + 0.05, 0), 0.042, 0.02, bevel=0.006)
        with fig.on("foot_" + side):
            m.box("clay_dark", (hx, 0.017, 0.018), (0.06, 0.034, 0.1), bevel=0.014)
    if sling:
        with fig.on("hand_r"):
            _sling(m, -B.shoulder_w, j["hand_r"][1] - 0.012, 0.0)
    else:
        with fig.on("hand_l"):
            _bow(m, B.shoulder_w, j["hand_l"][1] - 0.012, 0.0)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s,
                       turn=16 * math.sin(2 * math.pi * u), arm_l=("swing", 12 + 2 * s, 10, 30),
                       arm_r=("swing", 2 + 2 * s, 10, 14))

    feet = {"foot_l": ((0.07, -0.05, B.ankle), 0.0, 20.0), "foot_r": ((-0.06, 0.05, B.ankle), 0.0, -30.0)}

    def key(bow, draw, twist, lean=2.0):
        return B.stand(twist=twist, lean=lean, turn=-twist * 0.6, arm_l=("at",) + bow, arm_r=("at",) + draw, **feet)

    attack = [
        (0.0, key((0.02, -0.14, -0.12), (-0.02, -0.06, -0.17), 0.0)),
        (0.25, key((-0.02, -0.2, 0.0), (-0.1, -0.15, 0.0), 18.0)),
        (0.45, key((-0.02, -0.2, 0.02), (-0.13, -0.02, 0.03), 26.0)),
        (STRIKE, key((-0.02, -0.21, 0.02), (-0.1, 0.06, 0.06), 28.0, lean=-2.0)),
        (0.75, key((0.0, -0.18, -0.03), (-0.05, -0.01, -0.08), 14.0)),
    ]
    _clips(fig, B, idle, attack)


def moss_colossus():
    """A boulder-backed beast of granite with a moss mantle, a sapling on its back, root horns
    and amber eyes. It rears, then crashes its forefeet down."""
    Q = Quad(length=0.34, height=0.22, width=0.085, upper=0.1, lower=0.105, head_at=(0.06, 0.05),
             tail_at=(0.06, 0.02), paw=0.02, stride=0.24, lift=0.07, stance=0.42, bob=0.02, rock=6.0,
             phases=(0.0, 0.1, 0.5, 0.6))
    j = Q.joints()
    fig = Figure("moss_colossus", j)
    m = fig.m
    with fig.on("body"):
        m.ball("granite", (0, 0.27, 0.06), 0.15, squash=(0.95, 0.9, 1.05))
        m.ball("granite_dark", (0, 0.25, -0.09), 0.13, squash=(0.92, 0.85, 1.0))
        m.ball("moss", (0, 0.335, 0.03), 0.13, squash=(1.0, 0.55, 1.35))
        m.ball("moss_dark", (0.07, 0.32, -0.06), 0.07, squash=(1, 0.6, 1.1))
        m.ball("moss_dark", (-0.06, 0.33, 0.1), 0.06, squash=(1, 0.6, 1.1))
        m.rock("granite_dark", (0.09, 0.26, 0.11), 0.05, seed=3)
        m.rock("granite", (-0.09, 0.24, -0.05), 0.05, seed=5)
        m.cyl("trunk", (0.0, 0.37, -0.02), 0.018, 0.12, rot=(0, 0, -8), bevel=0.0, n=7)
        m.ball("leaf", (0.01, 0.5, -0.02), 0.06)
        m.ball("leaf_dark", (-0.03, 0.47, 0.02), 0.045)
        m.ball("flower", (0.04, 0.37, 0.12), 0.015)
    with fig.on("head"):
        hy, hz = j["head"][1], j["head"][2]
        m.box("granite", (0, hy + 0.01, hz + 0.05), (0.13, 0.12, 0.13), bevel=0.04)
        m.box("granite_dark", (0, hy - 0.03, hz + 0.11), (0.11, 0.07, 0.06), bevel=0.025)
        m.box("moss", (0, hy + 0.075, hz + 0.04), (0.12, 0.03, 0.1), bevel=0.012)
        for sx in (1, -1):
            m.box("amber", (sx * 0.035, hy + 0.025, hz + 0.115), (0.03, 0.022, 0.012), bevel=0.005)
            m.cyl("trunk", (sx * 0.06, hy + 0.05, hz + 0.03), 0.02, 0.08, rot=(-30, 0, -sx * 50), r_top=0.012, bevel=0.0)
            m.cone("trunk", (sx * 0.12, hy + 0.09, hz + 0.0), 0.013, 0.06, rot=(-60, 0, -sx * 20))
    with fig.on("tail"):
        ty, tz = j["tail"][1], j["tail"][2]
        m.ball("moss_dark", (0, ty, tz - 0.02), 0.04)
    for leg in Q.LEGS:
        x, top, z = j["upper_" + leg]
        with fig.on("upper_" + leg):
            m.cyl("granite_dark", (x, top - Q.upper, z), 0.05, Q.upper + 0.02, r_top=0.065)
        with fig.on("lower_" + leg):
            m.cyl("granite", (x, Q.paw, z), 0.045, Q.lower, r_top=0.05)
            m.box("granite_dark", (x, Q.paw, z + 0.01), (0.1, 0.04, 0.11), bevel=0.016)
            m.ball("moss", (x, Q.paw + Q.lower - 0.005, z), 0.05, squash=(1, 0.5, 1))

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return Q.stand(lift=-0.01 - 0.004 * s, nod=4 * s, turn=10 * math.sin(2 * math.pi * u + 0.5),
                       wag=6 * math.sin(4 * math.pi * u))

    def front(y, z):
        return {"paw_fl": (y, Q.paw + z), "paw_fr": (y + 0.01, Q.paw + z)}

    attack = [
        (0.0, Q.stand(lift=-0.01)),
        (0.3, Q.stand(fwd=0.03, lift=0.02, pitch=-16.0, nod=-12.0, **front(0.0, 0.09))),
        (0.42, Q.stand(fwd=0.03, lift=0.03, pitch=-20.0, nod=-16.0, **front(-0.02, 0.11))),
        (STRIKE, Q.stand(fwd=-0.06, lift=-0.03, pitch=10.0, nod=18.0, **front(-0.07, 0.0))),
        (0.7, Q.stand(fwd=-0.05, lift=-0.025, pitch=8.0, nod=12.0, **front(-0.07, 0.0))),
    ]
    _clips(fig, Q, idle, attack)


def stone_ram():
    """A squat ram of cut granite, bigger than a colossus is wide: an iron-banded battering brow,
    clay horns curled round amber seams and a moss fleece on its back. It backs off, then charges
    head down into the wall."""
    Q = Quad(length=0.3, height=0.2, width=0.09, upper=0.09, lower=0.1, head_at=(0.03, 0.06),
             tail_at=(0.04, 0.02), paw=0.02, stride=0.2, lift=0.06, stance=0.45, bob=0.018, rock=5.0,
             phases=(0.0, 0.5, 0.5, 0.0))
    j = Q.joints()
    fig = Figure("stone_ram", j)
    m = fig.m
    with fig.on("body"):
        m.box("granite", (0, 0.24, 0.0), (0.24, 0.17, 0.36), bevel=0.05)
        m.box("granite_dark", (0, 0.17, 0.0), (0.26, 0.05, 0.38), bevel=0.02)
        # The fleece: a few big moss tufts, not a field of curls.
        m.ball("moss", (0, 0.33, 0.02), 0.13, squash=(0.95, 0.45, 1.3))
        m.ball("moss_dark", (0.06, 0.34, -0.08), 0.06, squash=(1, 0.6, 1.1))
        m.ball("moss_dark", (-0.05, 0.345, 0.09), 0.055, squash=(1, 0.6, 1.1))
        # A glowing seam down each flank: the hearth fire that wakes it.
        for sx in (1, -1):
            m.box("amber", (sx * 0.121, 0.24, 0.0), (0.012, 0.025, 0.24), bevel=0.0)
            m.box("iron", (sx * 0.125, 0.24, 0.15), (0.02, 0.15, 0.04), bevel=0.012)
            m.box("iron", (sx * 0.125, 0.24, -0.15), (0.02, 0.15, 0.04), bevel=0.012)
    with fig.on("head"):
        hy, hz = j["head"][1], j["head"][2]
        # The brow is the ram: a heavy block banded in iron with a gold boss.
        m.box("granite", (0, hy, hz + 0.06), (0.17, 0.16, 0.16), bevel=0.045)
        m.box("granite_dark", (0, hy - 0.055, hz + 0.13), (0.12, 0.06, 0.06), bevel=0.02)
        m.box("iron", (0, hy + 0.01, hz + 0.145), (0.185, 0.05, 0.03), bevel=0.012)
        m.cyl("gold", (0, hy + 0.01, hz + 0.165), 0.03, 0.025, n=10, rot=(90, 0, 0), bevel=0.008)
        for sx in (1, -1):
            m.box("amber", (sx * 0.045, hy + 0.035, hz + 0.141), (0.03, 0.02, 0.012), bevel=0.004)
            # A curled horn: clay knots winding back and down round the side of the head.
            for k in range(6):
                a = math.radians(70 - k * 62)
                r = 0.075 - k * 0.006
                m.ball("clay" if k % 2 == 0 else "clay_dark", (sx * (0.11 + k * 0.006), hy + 0.02 + r * math.sin(a), hz + 0.02 - r * math.cos(a)),
                       0.045 - k * 0.004, detail=1)
    with fig.on("tail"):
        ty, tz = j["tail"][1], j["tail"][2]
        m.ball("moss_dark", (0, ty, tz - 0.01), 0.04)
    for leg in Q.LEGS:
        x, top, z = j["upper_" + leg]
        with fig.on("upper_" + leg):
            m.cyl("granite_dark", (x, top - Q.upper, z), 0.045, Q.upper + 0.02, r_top=0.06)
        with fig.on("lower_" + leg):
            m.cyl("granite", (x, Q.paw, z), 0.04, Q.lower, r_top=0.045)
            m.box("clay_dark", (x, Q.paw, z + 0.01), (0.085, 0.04, 0.095), bevel=0.016)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return Q.stand(lift=-0.008 - 0.004 * s, nod=5 * s, turn=8 * math.sin(2 * math.pi * u + 0.7),
                       wag=8 * math.sin(4 * math.pi * u))

    attack = [
        (0.0, Q.stand(nod=0.0)),
        (0.3, Q.stand(fwd=0.06, lift=0.01, pitch=-6.0, nod=-14.0)),
        (0.45, Q.stand(fwd=0.07, lift=0.0, pitch=4.0, nod=10.0)),
        (STRIKE, Q.stand(fwd=-0.08, lift=-0.02, pitch=10.0, nod=26.0)),
        (0.75, Q.stand(fwd=-0.06, lift=-0.015, pitch=6.0, nod=16.0)),
    ]
    _clips(fig, Q, idle, attack)


def rot_imp():
    """A hunched imp of rot under a spotted toadstool cap, blight eyes, a bone knife."""
    _imp("rot_imp")


def rot_sapper():
    """The daily defence's wall breaker: a rot imp under a dark cap with a banded keg of blight on
    its back, glowing at the bung, and a lit fuse in its fist instead of the knife. It runs at the
    nearest wall and bursts there."""
    _imp("rot_sapper", keg=True)


def _imp(name, keg=False):
    B = Biped(ankle=0.03, shin=0.065, thigh=0.065, socket=0.02, belly=0.05, chest=0.1, neck=0.02,
              hip_w=0.045, shoulder_w=0.075, shoulder_drop=0.025, upper=0.075, fore=0.075,
              stride=0.12, lift=0.045, dip=0.015, bob=0.012, sway=0.012, hip_yaw=10.0, foot_x=0.05,
              arm_swing=30.0, arm_out=18.0, elbow=30.0, counter=12.0, lean=18.0, wrist=60.0)
    j = B.joints()
    fig = Figure(name, j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    # The sapper's cap is dark with bone spots, so it reads apart from the imp's toadstool.
    cap, spot = ("rot_dark", "bone") if keg else ("fungus", "fungus_spot")
    with fig.on("hips"):
        m.ball("rot_dark", (0, hip - 0.01, 0), 0.065, squash=(1.1, 0.8, 1))
        m.box("bog_dark", (0, hip - 0.035, 0.03), (0.1, 0.06, 0.05), rot=(10, 0, 0), bevel=0.012)
    with fig.on("chest"):
        m.ball("rot", (0, ch + 0.05, 0), 0.08, squash=(1, 1.05, 0.9))
        m.ball("rot_light", (0, ch + 0.03, 0.04), 0.05, squash=(1, 1, 0.6))
        m.box("bog_dark", (0, ch + 0.09, 0), (0.15, 0.025, 0.1), rot=(0, 0, 8), bevel=0.01)
    with fig.on("head"):
        m.ball("rot", (0, hd + 0.055, 0.015), 0.07)
        m.box("rot_light", (0, hd + 0.03, 0.07), (0.05, 0.03, 0.03), bevel=0.012)
        for sx in (1, -1):
            m.ball("blight", (sx * 0.028, hd + 0.065, 0.07), 0.017)
            m.cone("rot", (sx * 0.065, hd + 0.06, 0.0), 0.022, 0.08, rot=(0, 0, -sx * 75))
            m.cone("bone", (sx * 0.018, hd + 0.012, 0.075), 0.007, 0.018, rot=(180, 0, 0))
        m.ball(cap, (0, hd + 0.115, 0.0), 0.1, squash=(1, 0.5, 1))
        m.cyl(spot, (0, hd + 0.085, 0), 0.06, 0.03, bevel=0.01)
        for x, z in ((0.05, 0.04), (-0.045, 0.05), (0.0, -0.06), (0.065, -0.03), (-0.06, -0.035), (0.0, 0.075)):
            m.ball(spot, (x, hd + 0.145, z), 0.016, squash=(1, 0.5, 1))
    if keg:
        with fig.on("chest"):
            # A keg of blight on the back, nearly as big as the imp, banded in iron and glowing at the bung.
            kz = -0.1
            m.cyl("darkwood", (0, ch + 0.0, kz), 0.075, 0.16, n=12, bevel=0.02)
            m.cyl("wood", (0, ch + 0.0, kz), 0.08, 0.06, n=12, bevel=0.01)
            for y in (0.012, 0.142):
                m.cyl("iron", (0, ch + y, kz), 0.079, 0.018, n=12, bevel=0.004)
            m.cyl("blight", (0, ch + 0.16, kz), 0.035, 0.02, n=8, bevel=0.006)
            m.box("leather_dark", (0, ch + 0.07, -0.03), (0.13, 0.025, 0.02), rot=(0, 0, 30), bevel=0.006)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.cyl("rot", (x, el, 0), 0.028, B.upper)
        with fig.on("fore_" + side):
            m.cyl("rot", (x, hand, 0), 0.026, B.fore, r_top=0.028)
            m.ball("rot_light", (x, hand - 0.01, 0), 0.03)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("rot_dark", (hx, j["shin_" + side][1], 0), 0.032, B.thigh)
        with fig.on("shin_" + side):
            m.cyl("rot", (hx, B.ankle, 0), 0.028, B.shin, r_top=0.032)
        with fig.on("foot_" + side):
            m.box("rot_dark", (hx, 0.015, 0.02), (0.05, 0.03, 0.08), bevel=0.012)
    with fig.on("hand_r"):
        x, y = -B.shoulder_w, j["hand_r"][1]
        m.cyl("leather_dark", (x, y - 0.035, 0), 0.014, 0.05, bevel=0.0, n=6)
        if keg:
            # A lit fuse: a short stick with a spark of blight at the end.
            m.cyl("darkwood", (x, y - 0.1, 0), 0.01, 0.08, bevel=0.0, n=6)
            m.ball("blight", (x, y - 0.11, 0), 0.022, detail=1)
            m.ball("ember", (x, y - 0.115, 0), 0.012, detail=1)
        else:
            m.cone("bone", (x, y - 0.03, 0), 0.022, 0.1, rot=(180, 0, 0))

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.01 - 0.004 * s), lean=14 + 2 * s, nod=-12 - 2 * s,
                       turn=24 * math.sin(4 * math.pi * u), arm_l=("swing", 10, 18, 40 + 6 * s),
                       arm_r=("swing", 14, 18, 50 + 6 * s))

    feet = {"foot_l": ((0.055, -0.03, B.ankle), 0.0, 12.0), "foot_r": ((-0.05, 0.04, B.ankle), 0.0, -12.0)}

    def key(lean, drop, knife, wrist, twist):
        return B.stand(hip=(0, 0, B.hip - drop), lean=lean, nod=-lean * 0.7, twist=twist,
                       arm_l=("swing", -10, 30, 40), arm_r=("at",) + knife, wrist_r=wrist, **feet)

    attack = [
        (0.0, key(14, 0.012, (0.0, -0.07, -0.1), 60.0, 0.0)),
        (0.35, key(6, 0.02, (-0.02, 0.06, 0.02), 20.0, -24.0)),
        (STRIKE, key(30, 0.03, (0.05, -0.15, -0.02), 90.0, 20.0)),
        (0.7, key(26, 0.028, (0.04, -0.14, -0.04), 85.0, 16.0)),
    ]
    _clips(fig, B, idle, attack)


def bog_slinger():
    """A squat lump of bog with a reed crown and a wide mouth, who whirls a sling of mud."""
    _bog("bog_slinger")


def bog_hurler():
    """The siege thrower of the daily defence: a bog lump grown half again as big, grey with mire,
    with a basket of stones on its back and a long staff sling that lobs a stone further than a tower
    shoots."""
    _bog("bog_hurler", hurler=True)


def _bog(name, hurler=False):
    B = Biped(ankle=0.03, shin=0.07, thigh=0.07, socket=0.02, belly=0.04, chest=0.15, neck=0.0,
              hip_w=0.06, shoulder_w=0.105, shoulder_drop=0.06, upper=0.085, fore=0.085,
              stride=0.12, lift=0.04, dip=0.012, bob=0.015, sway=0.018, hip_yaw=8.0, foot_x=0.07,
              arm_swing=20.0, arm_out=20.0, elbow=20.0, counter=6.0, lean=6.0)
    j = B.joints()
    fig = Figure(name, j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    with fig.on("hips"):
        m.ball("bog_dark", (0, hip, 0), 0.08, squash=(1.1, 0.8, 1))
    with fig.on("chest"):
        m.ball("bog", (0, ch + 0.07, 0), 0.12, squash=(1.05, 0.95, 0.95))
        m.ball("mire", (0, ch + 0.04, 0.05), 0.08, squash=(1, 0.9, 0.7))
        m.box("rot_dark", (0, ch + 0.06, 0.112), (0.1, 0.03, 0.02), bevel=0.008)
        for sx in (1, -1):
            m.ball("bog", (sx * 0.05, ch + 0.15, 0.06), 0.035)
            m.ball("blight", (sx * 0.05, ch + 0.155, 0.088), 0.017)
        for k, (x, z, lean) in enumerate(((0.0, -0.02, 0), (0.05, -0.04, 18), (-0.05, -0.03, -18), (0.02, 0.03, 8),
                                          (-0.03, 0.02, -10))):
            m.cyl("bog_dark", (x, ch + 0.15, z), 0.014, 0.11 - 0.012 * k, rot=(-10, 0, lean), bevel=0.0, n=6)
        m.cyl("darkwood", (0.012, ch + 0.25, -0.04), 0.016, 0.045, rot=(-10, 0, 0), bevel=0.006, n=8)
        m.cyl("darkwood", (-0.05, ch + 0.23, -0.05), 0.014, 0.04, rot=(-10, 0, -18), bevel=0.006, n=8)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.cyl("bog", (x, el, 0), 0.032, B.upper)
        with fig.on("fore_" + side):
            m.cyl("bog", (x, hand, 0), 0.03, B.fore, r_top=0.032)
            m.ball("mire", (x, hand - 0.01, 0), 0.036)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("bog_dark", (hx, j["shin_" + side][1], 0), 0.036, B.thigh)
        with fig.on("shin_" + side):
            m.cyl("bog", (hx, B.ankle, 0), 0.032, B.shin, r_top=0.036)
        with fig.on("foot_" + side):
            m.box("bog_dark", (hx, 0.015, 0.025), (0.07, 0.03, 0.1), bevel=0.012)
    with fig.on("hand_r"):
        x, y = -B.shoulder_w, j["hand_r"][1]
        if hurler:
            # The staff sling: a long pole up from the fist, leaning forward and out so it shows beside
            # the body, with a leather cradle and a stone at its top.
            m.cyl("darkwood", (x, y - 0.03, 0), 0.013, 0.3, rot=(25, 0, -20), bevel=0.0, n=6)
            m.ball("leather_dark", (x - 0.103, y + 0.226, 0.119), 0.04, squash=(1, 0.6, 1))
            m.ball("rock", (x - 0.103, y + 0.246, 0.119), 0.036)
        else:
            m.cyl("leather", (x, y - 0.1, 0), 0.012, 0.1, bevel=0.0, n=6)
            m.ball("leather_dark", (x, y - 0.11, 0), 0.026, squash=(1, 0.7, 1))
            m.ball("soil", (x, y - 0.1, 0), 0.022)
    if hurler:
        with fig.on("chest"):
            # A wicker basket of stones on the back, so it reads as the one that throws far.
            m.cyl("wicker_dark", (0, ch + 0.02, -0.14), 0.07, 0.12, n=10, r_top=0.08, bevel=0.012)
            for dx, dz in ((0.03, -0.13), (-0.03, -0.15), (0.0, -0.11)):
                m.ball("rock", (dx, ch + 0.15, dz), 0.03)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.006 - 0.005 * s), lean=3 + 2 * s, turn=14 * math.sin(2 * math.pi * u),
                       arm_l=("swing", 4, 22, 20), arm_r=("swing", 6 + 4 * s, 22, 20))

    feet = {"foot_l": ((0.08, -0.04, B.ankle), 0.0, 14.0), "foot_r": ((-0.07, 0.04, B.ankle), 0.0, -20.0)}

    def key(sling, wrist, twist, lean=4.0):
        return B.stand(lean=lean, twist=twist, arm_l=("swing", 20, 30, 30), arm_r=("at",) + sling, wrist_r=wrist, **feet)

    # The sling goes round above the head twice, then the arm throws forward.
    attack = [
        (0.0, key((0.02, -0.05, -0.15), 0.0, 0.0)),
        (0.12, key((-0.02, -0.08, 0.1), 60.0, 6.0)),
        (0.22, key((-0.1, 0.0, 0.14), 140.0, -6.0)),
        (0.32, key((-0.02, 0.08, 0.12), 220.0, -12.0)),
        (0.42, key((0.06, 0.02, 0.13), 290.0, -16.0, lean=-4.0)),
        (STRIKE, key((0.0, -0.15, 0.02), 340.0, 22.0, lean=16.0)),
        (0.7, key((-0.02, -0.12, -0.08), 360.0, 16.0, lean=10.0)),
    ]
    _clips(fig, B, idle, attack)
    if hurler:
        # Grey with mire instead of green with bog, and grown as a whole so the clips keep their shape.
        swaps = {"bog": "mire", "bog_dark": "mire_dark"}
        for ob in fig.ob.children_recursive:
            for slot in getattr(ob, "material_slots", []):
                if slot.material and slot.material.name in swaps:
                    slot.material = kit.material(swaps[slot.material.name])
        fig.ob.scale = (HURLER_SCALE,) * 3


HURLER_SCALE = 1.4


def mire_troll():
    """A hulking troll of the mire, mossy and toadstool-grown, with tusks, glowing eyes and a
    log for a club."""
    B = Biped(ankle=0.045, shin=0.12, thigh=0.11, socket=0.035, belly=0.08, chest=0.24, neck=0.0,
              hip_w=0.09, shoulder_w=0.2, shoulder_drop=0.07, upper=0.15, fore=0.16,
              stride=0.16, lift=0.045, dip=0.02, bob=0.016, sway=0.02, hip_yaw=8.0, foot_x=0.1,
              arm_swing=18.0, arm_out=16.0, elbow=20.0, counter=10.0, lean=14.0, wrist=12.0,
              elbow_pole=(0.8, 0.5, -0.3))
    j = B.joints()
    fig = Figure("mire_troll", j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    with fig.on("hips"):
        m.ball("mire_dark", (0, hip, 0), 0.12, squash=(1.1, 0.75, 1))
        m.box("leather_dark", (0, hip - 0.03, 0.06), (0.16, 0.1, 0.06), rot=(8, 0, 0), bevel=0.02)
    with fig.on("chest"):
        m.ball("mire", (0, ch + 0.13, -0.02), 0.19, squash=(1.1, 0.85, 0.85))
        m.ball("mire_dark", (0, ch + 0.07, 0.06), 0.12, squash=(1.1, 0.85, 0.75))
        m.ball("moss_dark", (0, ch + 0.21, -0.08), 0.15, squash=(1.2, 0.5, 0.9))
        m.ball("bog", (0.08, ch + 0.22, -0.02), 0.06, squash=(1, 0.5, 1))
        for x, z, r in ((0.12, -0.06, 0.05), (-0.1, -0.1, 0.04), (0.02, -0.15, 0.035)):
            m.cyl("fungus_spot", (x, ch + 0.2, z), r * 0.3, 0.04, bevel=0.0, n=6)
            m.ball("fungus", (x, ch + 0.24, z), r, squash=(1, 0.5, 1))
    with fig.on("head"):
        m.box("mire", (0, hd - 0.01, 0.1), (0.15, 0.12, 0.13), bevel=0.045)
        m.box("mire_dark", (0, hd + 0.045, 0.14), (0.16, 0.03, 0.05), bevel=0.012)
        m.box("mire_dark", (0, hd - 0.055, 0.12), (0.13, 0.04, 0.11), bevel=0.015)
        m.ball("mire", (0, hd + 0.0, 0.18), 0.032)
        for sx in (1, -1):
            m.ball("blight", (sx * 0.038, hd + 0.02, 0.165), 0.017)
            m.cone("bone", (sx * 0.045, hd - 0.05, 0.17), 0.014, 0.05, rot=(0, 0, -sx * 12))
            m.cone("mire", (sx * 0.08, hd + 0.01, 0.08), 0.022, 0.06, rot=(0, 0, -sx * 80))
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.ball("mire_dark", (x, sh, 0), 0.08, squash=(1, 0.85, 1))
            m.ball("moss_dark", (x, sh + 0.04, -0.01), 0.06, squash=(1, 0.45, 1))
            m.cyl("mire", (x, el, 0), 0.055, B.upper)
        with fig.on("fore_" + side):
            m.cyl("mire", (x, hand + 0.02, 0), 0.06, B.fore - 0.02, r_top=0.055)
            m.ball("mire_dark", (x, hand - 0.005, 0.005), 0.065, squash=(1, 0.85, 1))
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("mire_dark", (hx, j["shin_" + side][1], 0), 0.06, B.thigh)
        with fig.on("shin_" + side):
            m.cyl("mire", (hx, B.ankle, 0), 0.06, B.shin, r_top=0.055)
        with fig.on("foot_" + side):
            m.box("mire_dark", (hx, 0.022, 0.03), (0.1, 0.045, 0.15), bevel=0.02)
    with fig.on("hand_r"):
        x, y = -B.shoulder_w, j["hand_r"][1]
        m.cyl("trunk", (x, y - 0.26, 0), 0.055, 0.28, r_top=0.03, bevel=0.012)
        m.rock("granite_dark", (x + 0.03, y - 0.21, 0.02), 0.028, seed=2)
        m.ball("moss", (x - 0.02, y - 0.24, -0.02), 0.03, squash=(1, 0.6, 1))

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.012 - 0.006 * s), lean=12 + 3 * s, nod=-10 - 3 * s,
                       turn=10 * math.sin(2 * math.pi * u), arm_l=("swing", 6 + 3 * s, 16, 20),
                       arm_r=("swing", 8 + 3 * s, 16, 24))

    feet = {"foot_l": ((0.11, -0.05, B.ankle), 0.0, 12.0), "foot_r": ((-0.1, 0.05, B.ankle), 0.0, -14.0)}

    def key(lean, drop, club, wrist, twist):
        return B.stand(hip=(0, 0, B.hip - drop), lean=lean, nod=-lean * 0.5, twist=twist,
                       arm_l=("swing", 20, 24, 30), arm_r=("at",) + club, wrist_r=wrist, **feet)

    attack = [
        (0.0, key(12, 0.012, (0.0, -0.12, -0.25), 40.0, 0.0)),
        (0.3, key(-4, 0.0, (-0.03, 0.04, 0.24), 70.0, -16.0)),
        (0.42, key(-8, -0.01, (-0.02, 0.1, 0.22), 90.0, -20.0)),
        (STRIKE, key(30, 0.05, (-0.05, -0.27, -0.06), 60.0, 14.0)),
        (0.7, key(26, 0.045, (-0.05, -0.26, -0.1), 55.0, 12.0)),
    ]
    _clips(fig, B, idle, attack)


def blight_champion():
    """An empty suit of rotten armour with a blight flame for a head and a bone crown floating
    in it; a torn cape and a great blade. It was called the blight king until the boss took the name."""
    _blight_lord("blight_champion", boss=False)


# The Blight King is the champion's armour grown this much, with a crown, a mantle and fog.
BOSS_SCALE = 1.6


def blight_king():
    """The Blight King, who ends the first campaign: a giant suit of rotten armour wrapped in a
    skirt of fog, with a tall bone crown set with blight gems and a heavy mantle. The fog he wears
    is the cloud that slows troops near him in battle."""
    _blight_lord("blight_king", boss=True)


def _blight_lord(name, boss):
    B = Biped(ankle=0.04, shin=0.12, thigh=0.12, socket=0.03, belly=0.08, chest=0.22, neck=0.03,
              hip_w=0.075, shoulder_w=0.17, shoulder_drop=0.05, upper=0.14, fore=0.13,
              stride=0.19, lift=0.05, dip=0.012, bob=0.012, sway=0.012, hip_yaw=6.0, foot_x=0.08,
              arm_swing=14.0, arm_out=12.0, elbow=14.0, counter=6.0, lean=4.0, wrist=45.0)
    j = B.joints()
    fig = Figure(name, j)
    m = fig.m
    hip, ch, hd = j["hips"][1], j["chest"][1], j["head"][1]
    with fig.on("hips"):
        m.cyl("rot_dark", (0, hip - 0.07, 0), 0.1, 0.1, r_top=0.085, bevel=0.015, n=10)
        m.box("iron", (0, hip + 0.01, 0), (0.18, 0.035, 0.14), bevel=0.012)
        m.box("purple_dark", (0, hip - 0.09, 0.075), (0.09, 0.14, 0.02), bevel=0.008)
        if boss:
            # A skirt of fog puffs round the hips, light above and dark below.
            for i in range(9):
                a = i / 9 * 2 * math.pi
                r = 0.15 + 0.02 * (i % 2)
                m.ball("fog_dark" if i % 2 else "fog", (math.sin(a) * r, hip - 0.13 - 0.02 * (i % 3), math.cos(a) * r),
                       0.065 + 0.01 * (i % 3), squash=(1.2, 0.8, 1.2), detail=1)
            m.box("gold_dark", (0, hip + 0.01, 0.075), (0.07, 0.05, 0.02), bevel=0.01)
    with fig.on("chest"):
        m.cyl("rot_dark", (0, ch, 0), 0.1, 0.18, r_top=0.14, bevel=0.03, n=10)
        m.box("purple_dark", (0, ch + 0.1, 0.085), (0.15, 0.14, 0.04), bevel=0.02)
        m.box("bone", (0, ch + 0.12, 0.105), (0.03, 0.1, 0.012), bevel=0.005)
        m.ball("blight", (0, ch + 0.07, 0.11), 0.018)
        m.cyl("iron", (0, ch + 0.17, 0), 0.12, 0.04, r_top=0.09, bevel=0.012, n=10)
        # The cape hangs behind from the shoulders.
        if boss:
            # A heavy mantle: wider and longer, with a fog-grey collar.
            m.box("rot", (0, ch - 0.02, -0.14), (0.34, 0.4, 0.03), rot=(-8, 0, 0), bevel=0.012)
            m.box("rot_light", (0, ch - 0.22, -0.17), (0.32, 0.05, 0.025), rot=(-8, 0, 0), bevel=0.008)
            m.ball("fog_dark", (0, ch + 0.17, -0.06), 0.13, squash=(1.3, 0.45, 0.9), detail=1)
        else:
            m.box("rot", (0, ch + 0.02, -0.13), (0.26, 0.3, 0.025), rot=(-6, 0, 0), bevel=0.01)
            m.box("rot_light", (0, ch - 0.13, -0.15), (0.24, 0.04, 0.02), rot=(-6, 0, 0), bevel=0.008)
    with fig.on("head"):
        m.cone("blight", (0, hd, 0), 0.07, 0.17, n=8)
        m.cone("purple", (0.03, hd, 0.01), 0.05, 0.11, n=7, rot=(0, 0, -10))
        m.cone("blight", (-0.03, hd, -0.01), 0.04, 0.12, n=6, rot=(0, 0, 14))
        m.cyl("bone", (0, hd + 0.08, 0), 0.075, 0.035, r_top=0.085, bevel=0.008, n=10)
        if boss:
            # A tall crown: five long bone points, each with a blight gem, over a gold band.
            m.cyl("gold_dark", (0, hd + 0.075, 0), 0.088, 0.03, r_top=0.09, bevel=0.008, n=10)
            for a in range(0, 360, 72):
                r = math.radians(a)
                x, z = 0.08 * math.sin(r), 0.08 * math.cos(r)
                m.cone("bone", (x, hd + 0.11, z), 0.022, 0.1, n=5)
                m.ball("blight", (x * 1.05, hd + 0.13, z * 1.05), 0.014, detail=1)
        else:
            for a in range(0, 360, 60):
                r = math.radians(a)
                m.cone("bone", (0.078 * math.sin(r), hd + 0.112, 0.078 * math.cos(r)), 0.016, 0.045, n=4)
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        sh, el, hand = j["upper_" + side][1], j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.ball("purple_dark", (x + sx * 0.01, sh + 0.01, 0), 0.075, squash=(1.1, 0.75, 1.05))
            m.cone("bone", (x + sx * 0.03, sh + 0.055, 0), 0.02, 0.06, rot=(0, 0, -sx * 20))
            if boss:
                m.cone("bone", (x + sx * 0.05, sh + 0.04, -0.03), 0.022, 0.09, rot=(-20, 0, -sx * 45))
            m.cyl("iron", (x, el, 0), 0.042, B.upper)
        with fig.on("fore_" + side):
            m.cyl("rot_dark", (x, hand + 0.01, 0), 0.05, B.fore - 0.01, r_top=0.044)
            m.box("iron", (x, hand - 0.01, 0), (0.07, 0.06, 0.07), bevel=0.02)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("iron", (hx, j["shin_" + side][1], 0), 0.048, B.thigh)
        with fig.on("shin_" + side):
            m.ball("purple_dark", (hx, j["shin_" + side][1], 0.02), 0.045)
            m.cyl("rot_dark", (hx, B.ankle, 0), 0.05, B.shin, r_top=0.046)
        with fig.on("foot_" + side):
            m.box("iron", (hx, 0.022, 0.025), (0.08, 0.045, 0.13), bevel=0.016)
    with fig.on("hand_r"):
        x, y = -B.shoulder_w, j["hand_r"][1]
        m.cyl("leather_dark", (x, y - 0.03, 0), 0.016, 0.07, bevel=0.0, n=6)
        m.box("bone", (x, y - 0.04, 0), (0.13, 0.025, 0.035), bevel=0.008)
        m.box("iron", (x, y - 0.23, 0), (0.06, 0.36, 0.018), bevel=0.008)
        m.box("blight", (x, y - 0.23, 0), (0.014, 0.3, 0.022), bevel=0.003)
        m.ball("blight", (x, y + 0.01, 0), 0.02)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.004 - 0.003 * s), lean=1 + s, nod=-2 * s,
                       turn=12 * math.sin(2 * math.pi * u), arm_r=("swing", 14, 12, 20), wrist_r=50.0)

    feet = {"foot_l": ((0.09, -0.05, B.ankle), 0.0, 10.0), "foot_r": ((-0.08, 0.05, B.ankle), 0.0, -16.0)}

    def key(lean, drop, blade, wrist, twist):
        return B.stand(hip=(0, 0, B.hip - drop), lean=lean, nod=-lean * 0.4, twist=twist, turn=-twist * 0.5,
                       arm_l=("swing", 8, 26, 30), arm_r=("at",) + blade, wrist_r=wrist, **feet)

    attack = [
        (0.0, key(3, 0.008, (0.0, -0.12, -0.2), 75.0, 0.0)),
        (0.32, key(-6, 0.0, (0.06, 0.06, 0.2), 120.0, -28.0)),
        (0.44, key(-8, -0.005, (0.07, 0.08, 0.2), 130.0, -32.0)),
        (STRIKE, key(18, 0.035, (-0.12, -0.2, -0.08), 70.0, 26.0)),
        (0.7, key(16, 0.03, (-0.14, -0.15, -0.12), 60.0, 30.0)),
    ]
    _clips(fig, B, idle, attack)
    if boss:
        # Grown as a whole, so the clips keep their shape; the glTF carries it as the root's scale.
        fig.ob.scale = (BOSS_SCALE,) * 3


def _spider(name, scale=1.0, swaps=None, mother=False):
    """A bog spider as wide as a wolf is long: a round mottled abdomen with a blight mark, six
    glowing eyes and bone fangs. Its eight legs hang in pairs on four leg bones, so they scuttle
    in the wolf's gait. It rears and spits web."""
    Q = Quad(length=0.14, height=0.12, width=0.06, upper=0.06, lower=0.06, head_at=(0.0, 0.06),
             tail_at=(0.02, 0.02), paw=0.015, stride=0.14, lift=0.04, stance=0.45, phases=(0.0, 0.5, 0.5, 0.0),
             bob=0.01, rock=3.0)
    j = Q.joints()
    fig = Figure(name, j)
    M = lambda k: (swaps or {}).get(k, k)
    m = fig.m
    with fig.on("body"):
        m.ball(M("bog_dark"), (0, 0.15, 0.02), 0.075, squash=(1.1, 0.75, 1.1))
    with fig.on("tail"):
        # The abdomen: a big round sack behind, mottled, with the blight's mark on its back.
        m.ball(M("bog"), (0, 0.2, -0.13), 0.13, squash=(1.05, 0.85, 1.15))
        m.ball(M("bog_dark"), (0, 0.24, -0.2), 0.07, squash=(1.2, 0.6, 1))
        m.box(M("blight"), (0, 0.31, -0.12), (0.05, 0.02, 0.09), rot=(-15, 0, 0), bevel=0.008)
        m.box(M("blight"), (0, 0.305, -0.12), (0.09, 0.02, 0.03), rot=(-15, 0, 0), bevel=0.008)
        m.ball(M("fungus"), (0.07, 0.27, -0.2), 0.03, squash=(1, 0.6, 1))
    with fig.on("head"):
        m.ball(M("bog_dark"), (0, 0.16, 0.11), 0.055, squash=(1, 0.8, 1))
        for sx, y, z, r in ((1, 0.19, 0.155, 0.016), (-1, 0.19, 0.155, 0.016), (1, 0.175, 0.162, 0.011),
                            (-1, 0.175, 0.162, 0.011), (1, 0.2, 0.14, 0.011), (-1, 0.2, 0.14, 0.011)):
            m.ball(M("blight"), (sx * (0.02 if r > 0.012 else 0.036), y, z), r)
        for sx in (1, -1):
            m.cone(M("bone"), (sx * 0.018, 0.115, 0.15), 0.014, 0.05, rot=(160, 0, sx * 10))
    if mother:
        with fig.on("tail"):
            # Egg sacs clustered on her back and a ridge of bone spines: she carries her brood.
            for x, z, r in ((0.06, -0.08, 0.04), (-0.05, -0.1, 0.045), (0.0, -0.17, 0.04), (0.08, -0.17, 0.035), (-0.08, -0.18, 0.035)):
                m.ball("marble", (x, 0.3, z), r, squash=(1, 0.85, 1))
            for k in range(4):
                m.cone("bone", (0, 0.33 - k * 0.01, -0.05 - k * 0.06), 0.02, 0.06, n=5)
        with fig.on("head"):
            m.ball("fog", (0, 0.2, 0.1), 0.05, squash=(1.6, 0.6, 1.2))
    for leg in Q.LEGS:
        x, top, z = j["upper_" + leg]
        sx = 1 if leg[1] == "l" else -1
        front = leg[0] == "f"
        with fig.on("upper_" + leg):
            # Two legs on each bone, one ahead of the other, each bent up at the knee and down to a point.
            for k, dz in ((0, 0.035), (1, -0.035)):
                kz = z + dz + (0.05 if front else -0.05) * (k == 0 if front else k == 1)
                knee = (x + sx * 0.13, top + 0.08, kz)
                mid = ((x + knee[0]) / 2, (top + knee[1]) / 2, (z + kz) / 2)
                m.box(M("bog_dark"), mid, (0.15, 0.04, 0.04), rot=(0, 0, sx * 32), bevel=0.012)
                foot = (x + sx * 0.22, 0.04, kz + dz * 0.6)
                low = ((knee[0] + foot[0]) / 2, (knee[1] + foot[1]) / 2, (knee[2] + foot[2]) / 2)
                m.box(M("rot_dark"), low, (0.17, 0.04, 0.04), rot=(0, 0, -sx * 62), bevel=0.012)
                m.ball(M("bog"), knee, 0.026)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return Q.stand(lift=-0.004 - 0.004 * s, nod=-3 + 3 * s, turn=10 * math.sin(4 * math.pi * u), tail_up=-4 + 4 * s)

    attack = [
        (0.0, Q.stand(lift=-0.004)),
        (0.35, Q.stand(fwd=0.02, lift=0.03, pitch=-18.0, nod=-10.0, tail_up=-10.0)),
        (STRIKE, Q.stand(fwd=-0.04, lift=0.0, pitch=8.0, nod=18.0, tail_up=8.0)),
        (0.72, Q.stand(fwd=-0.02, lift=-0.004, pitch=2.0, nod=6.0)),
    ]
    _clips(fig, Q, idle, attack)
    if scale != 1.0:
        # Grown or shrunk as a whole, so the clips keep their shape; the glTF carries it as the root's scale.
        fig.ob.scale = (scale,) * 3


def bog_spider():
    """A bog spider as wide as a wolf is long. It rears and spits web."""
    _spider("bog_spider")


def bog_spiderling():
    """A small pale spiderling of the Mire Mother's brood, about half a bog spider."""
    _spider("bog_spiderling", 0.55, {"bog": "mire", "bog_dark": "mire_dark"})


def mire_mother():
    """The Mire Mother: a bog spider grown to the size of a hut, egg sacs on her back and fog at
    her jaws. She spits web and calls up her brood."""
    _spider("mire_mother", 2.3, {"bog": "bog_dark", "bog_dark": "rot_dark"}, mother=True)


def bat_swarm():
    """Three blight bats flying in a loose knot: furry rot bodies, big ears, glowing eyes and wide
    leather wings that beat. They fly above the wall tops (0.46), so walls never stop them; the Walk
    clip is the same flight as Idle, a little faster."""
    bats = [(0.0, 0.7, 0.06, 1.0), (-0.17, 0.62, -0.08, 0.85), (0.16, 0.8, -0.1, 0.8)]
    joints = {}
    for i, (x, y, z, k) in enumerate(bats):
        joints[f"bat{i}"] = (x, y, z)
        joints[f"wing{i}_l"] = (x + 0.05 * k, y + 0.01, z)
        joints[f"wing{i}_r"] = (x - 0.05 * k, y + 0.01, z)
    fig = Figure("bat_swarm", joints)
    m = fig.m
    for i, (x, y, z, k) in enumerate(bats):
        with fig.on(f"bat{i}"):
            m.ball("rot_dark", (x, y, z), 0.06 * k, squash=(0.9, 1.05, 1))
            m.ball("rot", (x, y - 0.02 * k, z + 0.03 * k), 0.04 * k)
            for sx in (1, -1):
                m.cone("rot_dark", (x + sx * 0.03 * k, y + 0.04 * k, z), 0.022 * k, 0.07 * k, n=5, rot=(0, 0, -sx * 18))
                m.ball("blight", (x + sx * 0.022 * k, y + 0.012 * k, z + 0.052 * k), 0.013)
            m.cone("bone", (x, y - 0.04 * k, z + 0.05 * k), 0.008, 0.02, n=4, rot=(180, 0, 0))
        for side, sx in (("l", 1), ("r", -1)):
            wx = x + sx * 0.05 * k
            with fig.on(f"wing{i}_{side}"):
                # A leather wing: a broad panel and its finger bones, thick enough for the ink.
                m.box("rot", (wx + sx * 0.09 * k, y + 0.01, z - 0.01), (0.18 * k, 0.04, 0.12 * k), rot=(0, 0, sx * 8), bevel=0.012)
                m.box("rot_light", (wx + sx * 0.16 * k, y + 0.02, z + 0.04 * k), (0.06 * k, 0.04, 0.05 * k), bevel=0.01)
                m.box("rot_dark", (wx + sx * 0.09 * k, y + 0.035, z + 0.045 * k), (0.18 * k, 0.04, 0.04), rot=(0, 0, sx * 8), bevel=0.01)
    fig.finish()

    def pose(u, beat, swoop):
        out = {}
        for i, (x, y, z, k) in enumerate(bats):
            ph = 2 * math.pi * (u + i * 0.31)
            # Each bat bobs and drifts on its own small loop; the wings beat several times a loop.
            off = Vector((0.03 * math.sin(ph), swoop(i, u), 0.05 * math.sin(ph * 2) + 0.02 * math.cos(ph)))
            body = Matrix.Translation(g2b(x, y, z) + g2b(*off))
            out[f"bat{i}"] = body
            flap = 38 * math.sin(2 * math.pi * (u * beat + i * 0.27))
            for side, sx in (("l", 1), ("r", -1)):
                hinge = g2b(x + sx * 0.05 * k, y + 0.01, z) + g2b(*off)
                # Game x is Blender x and game z is Blender -y, so the wing beats round Blender y.
                out[f"wing{i}_{side}"] = Matrix.Translation(hinge) @ Matrix.Rotation(math.radians(-sx * flap), 4, "Y")
        return out

    bob = lambda i, u: 0.04 * math.sin(2 * math.pi * (u + i * 0.4))
    fig.clip("Idle", 120, lambda u: pose(u, 6, bob))
    fig.clip("Walk", 60, lambda u: pose(u, 4, bob))
    # The swarm dives: each bat drops and comes back up, the lead bat at the strike.
    dive = lambda i, u: -0.14 * math.exp(-((u - STRIKE + i * 0.08) / 0.12) ** 2)
    fig.clip("Attack", 54, lambda u: pose(u, 3, dive))


def lantern_wisp():
    """A lantern wisp: a hearth construct of wicker round a pale blue Flame-level fire, held up by
    two moss leaves for wings. It floats at a troop's head height and mends the troops under it;
    its Attack clip is the mending pulse, a lift and a beat of the leaves."""
    y = 0.6
    joints = {"body": (0.0, y, 0.0), "leaf_l": (0.07, y + 0.05, -0.02), "leaf_r": (-0.07, y + 0.05, -0.02)}
    fig = Figure("lantern_wisp", joints)
    m = fig.m
    with fig.on("body"):
        # The wicker cage: a cap, a base and four ribs round the flame.
        m.cyl("wicker", (0, y + 0.1, 0), 0.075, 0.05, n=10, r_top=0.04, bevel=0.015)
        m.cyl("wicker", (0, y - 0.1, 0), 0.06, 0.04, n=10, bevel=0.015)
        for i in range(4):
            a = i / 4 * 2 * math.pi + math.pi / 4
            m.box("wicker_dark", (math.cos(a) * 0.065, y, math.sin(a) * 0.065), (0.035, 0.2, 0.035), bevel=0.01)
        m.ball("hearth_flame", (0, y + 0.01, 0), 0.06, squash=(1, 1.4, 1), detail=2)
        m.ball("hearth_white", (0, y - 0.01, 0), 0.03, detail=1)
        m.cone("wicker_dark", (0, y + 0.15, 0), 0.03, 0.06, n=6)
        # A short tail of flame below, so it reads as alight from above.
        m.cone("hearth_flame", (0, y - 0.12, 0), 0.03, 0.08, n=6, rot=(180, 0, 0))
    for side, sx in (("l", 1), ("r", -1)):
        with fig.on(f"leaf_{side}"):
            m.box("moss", (sx * 0.15, y + 0.06, -0.02), (0.16, 0.035, 0.09), rot=(0, 0, sx * 18), bevel=0.012)
            m.box("moss_dark", (sx * 0.15, y + 0.075, -0.02), (0.14, 0.02, 0.02), rot=(0, 0, sx * 18), bevel=0.006)
    fig.finish()

    def pose(u, beat, lift, tilt):
        ph = 2 * math.pi * u
        up = 0.035 * math.sin(ph) + lift(u)
        # A posed frame is the bone's place in the world, as in bat_swarm.
        body = Matrix.Translation(g2b(0, y + up, 0)) @ Matrix.Rotation(math.radians(tilt(u)), 4, "X")
        out = {"body": body}
        flap = 30 * math.sin(2 * math.pi * u * beat)
        for side, sx in (("l", 1), ("r", -1)):
            hinge = g2b(sx * 0.07, y + 0.05 + up, -0.02)
            out[f"leaf_{side}"] = Matrix.Translation(hinge) @ Matrix.Rotation(math.radians(-sx * flap), 4, "Y")
        return out

    none = lambda u: 0.0
    fig.clip("Idle", 120, lambda u: pose(u, 3, none, none))
    fig.clip("Walk", 60, lambda u: pose(u, 3, none, lambda u: -8.0))
    pulse = lambda u: 0.08 * math.exp(-((u - STRIKE) / 0.15) ** 2)
    fig.clip("Attack", 54, lambda u: pose(u, 4, pulse, none))
