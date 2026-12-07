"""Heroes (docs/ART.md, Heroes). A hero is a troop's body grown by HERO_SCALE, in a cloak whose
cape swings on a bone of its own, with pauldrons and one big prop that glows in the hero's colour.
The Keeper is the first. The parts here take their colours as arguments, so the next hero is
built from the same cloak, pauldrons and staff.

A hero's rig is the biped of body.py with three more bones: "cape", which hangs from the back of
the shoulders, "hem", the cape's lower half, hinged on the upper, and "staff", the prop, which is
planted on the ground or carried in the right hand. solve() poses them from three more entries of
a pose:

    cape    how far the cape swings out behind, in degrees
    hem     how far the hem bends on from the cape
    staff   ("planted", x, y, lean, roll): the foot stands at x, y on the ground (Blender
            coordinates: left is +x, ahead is -y) and the right hand goes to the grip
            ("held", pitch, roll): the right arm goes where arm_r says and the staff turns about
            the fist; pitch tips its head forward
"""
import math

from mathutils import Matrix, Vector

from body import Biped, Figure, cycle, rx, ry, rz, through

# A hero stands this much taller than the troop body it is built on, which puts the top of the
# Keeper's hood at 1.02 tiles: 1.5 times a clay brute (0.67) and 1.4 times a wicker archer (0.72).
# The whole figure is grown, ink included, so its outline is heavier than a troop's. The game's
# rules do not read it: core/Village.kt keeps the girth and reach.
HERO_SCALE = 1.25
# Where Clips.kt expects an Attack's blow, as in units.py.
STRIKE = 0.55


def joints(B, cape, hem, staff):
    """The biped's pivots and the three a hero adds, in game coordinates: where the cape hangs
    from, how high its hem is hinged, and where the staff's foot stands at rest."""
    j = B.joints()
    j["cape"] = cape
    j["hem"] = (cape[0], hem, cape[2] - 0.02)
    j["staff"] = staff
    return j


def hooded_cloak(fig, j, cloth, dark, trim, glow, face="clay_light"):
    """A mantle over the shoulders, a pointed hood with the face in its shadow and two glowing
    eyes, and a cape in two lengths: the upper on the "cape" bone and a swallowtail hem on "hem",
    so the cape bends as it swings. trim is the clasp, the crest on the brow and the mark on the
    cape; glow the eyes and the crest's flame."""
    m = fig.m
    ch, hd = j["chest"][1], j["head"][1]
    (_, cy, cz), hy = j["cape"], j["hem"][1]
    with fig.on("chest"):
        ring = [(0.075 * math.cos(a), ch + 0.215, 0.07 * math.sin(a)) for a in (math.radians(60 * i) for i in range(6))]
        yoke = [(0.2 * math.cos(a), ch + 0.115, 0.125 * math.sin(a)) for a in (math.radians(45 * i) for i in range(8))]
        m.hull(dark, ring + yoke)
        m.block(trim, (0, ch + 0.15, 0.115), (0.06, 0.05, 0.035), bevel=0.0)
    with fig.on("head"):
        m.block(face, (0, hd + 0.05, 0.04), (0.1, 0.09, 0.1), bevel=0.015)
        # The hood's shadow lies over the eyes, and the eyes glow out of it.
        m.block("ash", (0, hd + 0.09, 0.047), (0.105, 0.045, 0.1), bevel=0.0)
        for sx in (1, -1):
            m.block(glow, (sx * 0.026, hd + 0.088, 0.1), (0.028, 0.02, 0.014), bevel=0.0, ink=0.0)
        hood = [(sx * 0.078, hd + 0.0, 0.05) for sx in (1, -1)] + [(sx * 0.092, hd + 0.11, 0.062) for sx in (1, -1)]
        hood += [(0, hd + 0.165, 0.08), (0, hd + 0.215, -0.075), (0, hd + 0.11, -0.125), (0, hd - 0.01, -0.1)]
        hood += [(sx * 0.095, hd - 0.01, -0.04) for sx in (1, -1)] + [(sx * 0.09, hd + 0.12, -0.07) for sx in (1, -1)]
        m.hull(cloth, hood)
        # The crest: a gold plate on the brow with a flame point over it, the Hearth's mark.
        m.block(trim, (0, hd + 0.15, 0.082), (0.06, 0.04, 0.025), bevel=0.0)
        m.cone(glow, (0, hd + 0.165, 0.088), 0.022, 0.06, n=4)
    with fig.on("cape"):
        m.hull(cloth, [(sx * w, y, z + dz) for dz in (0.0, -0.035) for sx in (1, -1)
                       for w, y, z in ((0.15, cy, cz + 0.01), (0.175, hy - 0.02, cz - 0.02))])
        m.block(trim, (0, (cy + hy) / 2, cz - 0.03), (0.085, 0.085, 0.03), rot=(-6, 0, 45), bevel=0.0)
    with fig.on("hem"):
        # Two panels that run out to a point each, so the hem is a swallowtail the camera reads
        # from behind and from the side.
        for sx in (1, -1):
            m.hull(dark, [p for dz in (0.0, -0.035) for p in (
                (0, hy + 0.02, cz - 0.02 + dz), (sx * 0.175, hy + 0.02, cz - 0.02 + dz), (sx * 0.2, 0.07, cz - 0.045 + dz),
                (sx * 0.09, 0.1, cz - 0.05 + dz), (0, 0.2, cz - 0.04 + dz))])


def pauldrons(fig, B, j, mat, dark):
    """A broad faceted plate on each shoulder with a darker rim, on the upper arm's bone, so it
    lifts with the arm."""
    m = fig.m
    for side, sx in (("l", 1), ("r", -1)):
        x, sh = sx * (B.shoulder_w + 0.02), j["upper_" + side][1]
        with fig.on("upper_" + side):
            m.cyl(dark, (x, sh - 0.03, 0), 0.098, 0.04, n=8)
            m.ball(mat, (x, sh + 0.01, 0), 0.09, squash=(1.1, 0.72, 1.1))


def staff(fig, j, grip, length, wood="oak_dark", trim="hearthgold", dark="hearthgold_dark", glow="fire", core="hearth_white",
          fist="clay_light", rank=0):
    """The hero's prop, on the "staff" bone: one shaft from its shod foot to a gold cup, three
    prongs round a flame in the cup, and the closed fist that holds it at grip. The fist is part
    of the staff, so the shaft runs through it in every pose. rank rings the shaft with one gold
    band per gear rank."""
    m = fig.m
    x, _, z = j["staff"]
    with fig.on("staff"):
        m.cyl(wood, (x, 0.0, z), 0.022, length, n=6)
        m.cyl(dark, (x, 0.0, z), 0.031, 0.05, n=6)
        m.block(fist, (x, grip, z), (0.072, 0.066, 0.078), bevel=0.016)
        for i in range(rank):
            m.cyl(trim, (x, grip + 0.09 + 0.05 * i, z), 0.03, 0.022, n=6)
        m.cyl(trim, (x, length - 0.04, z), 0.036, 0.06, r_top=0.07, n=6)
        for i in range(3):
            a = math.radians(90 + 120 * i)
            c, s = math.cos(a), math.sin(a)
            m.strut(trim, (x + 0.064 * c, length + 0.01, z + 0.064 * s), (x + 0.054 * c, length + 0.13, z + 0.054 * s), 0.038, bevel=0.0)
        m.lathe(glow, (x, length + 0.01, z), [(0.03, 0), (0.052, 0.05), (0.036, 0.11), (0, 0.19)], n=5, turn=18)
        m.lathe(core, (x, length + 0.03, z), [(0.016, 0), (0.026, 0.035), (0, 0.1)], n=4, ink=0.0)


def solve(B, p, j, grip):
    """The body's pose (Biped.solve) with the cape and the staff. A planted staff stands where the
    pose says and the right hand reaches for its grip; a held one follows the right hand."""
    p = dict(p)
    mode = p["staff"]
    facing = rz(p["yaw"])
    if mode[0] == "planted":
        _, x, y, lean, roll = mode
        post = Matrix.Translation((x, y, 0.0)) @ rx(lean) @ ry(roll)
        chest = B.solve(p)["chest"]
        sh = chest @ Vector((-B.shoulder_w, 0, B.chest - B.shoulder_drop))
        v = facing.to_3x3().inverted() @ (post @ Vector((0, 0, grip)) - sh)
        p["arm_r"] = ("at", -v.x, v.y, v.z)
    out = B.solve(p)
    if mode[0] == "held":
        _, pitch, roll = mode
        post = Matrix.Translation(out["hand_r"].translation) @ facing @ rx(pitch) @ ry(roll) @ Matrix.Translation((0, 0, -grip))
    out["staff"] = post
    cx, cy, cz = j["cape"]
    hx, hy, hz = j["hem"]
    out["cape"] = out["chest"] @ Matrix.Translation((cx, -cz, cy - j["chest"][1])) @ rx(p["cape"])
    out["hem"] = out["cape"] @ Matrix.Translation((hx - cx, cz - hz, hy - cy)) @ rx(p["hem"])
    return out


def clips(fig, B, j, grip, idle, walk, attack):
    """Bakes Idle, Walk and Attack and grows the figure. The walk's length is counted for the
    grown stride, so the feet keep their grip on the ground."""
    fig.finish()
    fig.clip("Idle", 120, lambda u: solve(B, idle(u), j, grip))
    fig.clip("Walk", cycle(B.stride * HERO_SCALE, B.stance), lambda u: solve(B, walk(u), j, grip))
    fig.clip("Attack", 54, lambda u: solve(B, through(attack, u), j, grip))
    # Grown as a whole, so the clips keep their shape; the glTF carries it as the root's scale.
    fig.ob.scale = (HERO_SCALE,) * 3


def keeper():
    """The Keeper, the village's hero: a tall warden in an ember cloak with its hood up, eyes
    glowing out of the hood's shadow, hearth-gold pauldrons and crest, and a staff that carries
    the Hearth's fire in a gold cup. He stands with the staff planted, walks with it upright in
    his fist and strikes by swinging its burning head down in front of him."""
    B = Biped(ankle=0.035, shin=0.12, thigh=0.12, socket=0.03, belly=0.07, chest=0.18, neck=0.03,
              hip_w=0.065, shoulder_w=0.14, shoulder_drop=0.04, upper=0.12, fore=0.11,
              stride=0.18, lift=0.05, dip=0.012, bob=0.012, sway=0.01, hip_yaw=7.0, foot_x=0.07,
              arm_swing=18.0, arm_out=12.0, elbow=16.0, counter=8.0, lean=5.0)
    grip, length = 0.4, 0.78
    plant = (-0.26, -0.1)
    hip, ch = B.hip, B.hip + B.belly
    j = joints(B, cape=(0, ch + 0.165, -0.105), hem=0.34, staff=(plant[0], 0.0, -plant[1]))
    fig = Figure("keeper", j)
    m = fig.m
    with fig.on("hips"):
        # The robe's skirt flares to the knees.
        m.cyl("embercloth_dark", (0, hip - 0.2, 0), 0.128, 0.22, r_top=0.09, n=8)
        m.cyl("leather_dark", (0, hip - 0.005, 0), 0.098, 0.04, n=8)
        m.block("hearthgold", (0, hip + 0.015, 0.093), (0.065, 0.055, 0.03), bevel=0.0)
    with fig.on("chest"):
        m.cyl("embercloth", (0, ch - 0.01, 0), 0.096, 0.19, r_top=0.125, n=8)
        m.block("cloth", (0, ch + 0.045, 0.1), (0.085, 0.12, 0.03), bevel=0.0)
        m.block("amber", (0, ch + 0.06, 0.118), (0.036, 0.036, 0.016), rot=(0, 0, 45), bevel=0.0, ink=0.0)
    hooded_cloak(fig, j, "embercloth", "embercloth_dark", "hearthgold", "amber")
    pauldrons(fig, B, j, "hearthgold", "hearthgold_dark")
    for side, sx in (("l", 1), ("r", -1)):
        x = sx * B.shoulder_w
        el, hand = j["fore_" + side][1], j["hand_" + side][1]
        with fig.on("upper_" + side):
            m.cyl("embercloth", (x, el, 0), 0.042, B.upper, n=6)
        with fig.on("fore_" + side):
            m.cyl("embercloth_dark", (x, hand + 0.015, 0), 0.04, B.fore - 0.015, r_top=0.044, n=6)
            if side == "l":
                # The right fist is the staff's (staff), so the shaft always runs through it.
                m.block("clay_light", (x, hand - 0.012, 0), (0.07, 0.066, 0.075), bevel=0.016)
        hx = sx * B.hip_w
        with fig.on("thigh_" + side):
            m.cyl("leather_dark", (hx, j["shin_" + side][1], 0), 0.04, B.thigh, n=6)
        with fig.on("shin_" + side):
            m.cyl("leather", (hx, B.ankle, 0), 0.04, B.shin, r_top=0.045, n=6)
        with fig.on("foot_" + side):
            m.block("leather_dark", (hx, 0.02, 0.022), (0.075, 0.04, 0.125), bevel=0.012)
    staff(fig, j, grip, length)

    def idle(u):
        s = math.sin(2 * math.pi * u)
        return B.stand(hip=(0, 0, B.hip - 0.003 - 0.003 * s), lean=1 + 1.5 * s, nod=-1.5 * s, turn=10 * math.sin(2 * math.pi * u),
                       arm_l=("swing", 4 + 2 * s, 12, 18), staff=("planted", plant[0], plant[1], 3.0, 4.0),
                       cape=3 + 2 * math.sin(2 * math.pi * u - 1.0), hem=3 + 3 * math.sin(2 * math.pi * u - 1.8))

    def walk(u):
        a = 2 * math.pi * u
        # The staff is carried upright a hand above the ground and rocks with each step; the cape
        # trails and flaps twice a cycle, a little after the feet.
        return B.walk(u, arm_r=("at", 0.06, -0.12, -0.075 + 0.006 * math.cos(2 * a)),
                      staff=("held", 5 + 3 * math.sin(2 * a), -4.0), cape=9 + 5 * math.sin(2 * a - 0.9),
                      hem=12 + 9 * math.sin(2 * a - 1.7))

    feet = {"foot_l": ((0.08, -0.06, B.ankle), 0.0, 15.0), "foot_r": ((-0.08, 0.06, B.ankle), 0.0, -20.0)}

    def key(lean, nod, twist, arm, pitch, roll, cape, hem):
        return B.stand(lean=lean, nod=nod, twist=twist, turn=-twist * 0.5, arm_l=("swing", -10 - lean, 22, 30),
                       arm_r=("at",) + arm, staff=("held", pitch, roll), cape=cape, hem=hem, **feet)

    attack = [
        (0.0, key(3, 0, 0.0, (0.06, -0.12, -0.08), 8.0, -4.0, 5.0, 6.0)),
        (0.3, key(-8, -6, 12.0, (0.08, 0.0, 0.16), -30.0, -8.0, 2.0, 0.0)),
        (0.45, key(-10, -8, 16.0, (0.08, 0.03, 0.19), -42.0, -10.0, 1.0, -3.0)),
        (STRIKE, key(18, 8, -8.0, (0.03, -0.19, -0.05), 112.0, -12.0, 8.0, 22.0)),
        (0.7, key(14, 6, -6.0, (0.03, -0.18, -0.07), 106.0, -12.0, 10.0, 26.0)),
        (0.85, key(6, 2, 0.0, (0.05, -0.15, -0.07), 45.0, -8.0, 8.0, 14.0)),
    ]
    clips(fig, B, j, grip, idle, walk, attack)
