"""Bodies for troops and raiders, and the walk that moves them.

The foot rolls heel to ball while the body passes over it, the hips bob, sway and turn, the chest
turns against them, and two-bone legs bend toward the knee. Each part hangs rigidly on a bone, and
every clip frame is solved in maths and baked as bone keys, so the glTF carries plain node
animation that Godot plays cheaply.

Parts are modelled in the rest pose, in the game's coordinates (kit.Model): upright, legs and arms
hanging straight down from their joints, facing +z. The solving below works in Blender's
coordinates, where the figure faces -y and its left is +x.
"""
import math
from dataclasses import dataclass

import bpy
from mathutils import Matrix, Vector

from kit import Model, g2b

# Clips are sampled this often; short, quick steps still curve smoothly between samples.
FPS = 60
# Kotlin plays Walk at clip time = wall time * speed / 1.3, so a cycle should cover 1.3 tiles per
# clip second. GRIP below 1 lets the feet slide a little so short legs need not patter.
GROUND = 1.3
GRIP = 0.85
DOWN = Vector((0, 0, -1))


def rx(deg):
    return Matrix.Rotation(math.radians(deg), 4, "X")


def ry(deg):
    return Matrix.Rotation(math.radians(deg), 4, "Y")


def rz(deg):
    return Matrix.Rotation(math.radians(deg), 4, "Z")


def smooth(u):
    u = max(0.0, min(1.0, u))
    return u * u * (3.0 - 2.0 * u)


def bend(a, target, l1, l2, pole):
    """The joint between bones of l1 and l2 reaching from a to target, bent toward pole, and the
    end it reaches (short of a target too far off)."""
    d = target - a
    dist = max(1e-4, min(d.length, (l1 + l2) * 0.999))
    along = d.normalized()
    c = max(-1.0, min(1.0, (l1 * l1 + dist * dist - l2 * l2) / (2.0 * l1 * dist)))
    side = (pole - along * pole.dot(along)).normalized()
    return a + along * (l1 * c) + side * (l1 * math.sqrt(1.0 - c * c)), a + along * dist


def hang(a, b, facing):
    """The frame of a segment from a to b that hangs straight down at rest. The turn is the
    shortest one from hanging, taken in the body's own frame, so a swing stays a swing."""
    f = facing.to_3x3()
    q = DOWN.rotation_difference((f.inverted() @ (b - a)).normalized())
    return Matrix.Translation(a) @ f.to_4x4() @ q.to_matrix().to_4x4()


def step(ph, stride, lift, stance, ankle, heel=26.0, toe_off=12.0, rise=0.012):
    """Forward offset (negative ahead), height and pitch of one foot at phase ph of the cycle:
    planted and rolling heel to ball while the body passes over it, then lifted and swung forward."""
    ph %= 1.0
    if ph < stance:
        u = ph / stance
        pitch = -toe_off * max(0.0, 1.0 - u * 5.0) + heel * max(0.0, u - 0.7) / 0.3
        return -stride / 2 + stride * u, ankle + rise * max(0.0, u - 0.7) / 0.3, pitch
    u = (ph - stance) / (1.0 - stance)
    pitch = heel * 1.15 * (1.0 - u) ** 0.7 - toe_off * u
    return stride / 2 - stride * smooth(u), ankle + rise * (1.0 - u) + lift * math.sin(math.pi * u), pitch


def cycle(stride, stance):
    """Frames in a walk cycle whose feet cover the ground at Kotlin's reference speed."""
    return max(8, round(FPS * stride / (stance * GROUND * GRIP)))


# --- Poses between keys ------------------------------------------------------------------------

def _blend(a, b, c, d, t):
    """Catmull-Rom from b to c over numbers and tuples of them; a tuple's tag (a str) must match."""
    if isinstance(b, (int, float)) and all(isinstance(v, (int, float)) for v in (a, c, d)):
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)
    if isinstance(b, tuple) and all(isinstance(v, tuple) and len(v) == len(b) for v in (a, c, d)):
        if all(isinstance(x, str) and x == y == z == w for x, y, z, w in zip(a, b, c, d) if isinstance(x, str)):
            return tuple(x if isinstance(x, str) else _blend(w, x, y, z, t) for w, x, y, z in zip(a, b, c, d))
    return b


def through(keys, u):
    """The pose at u (0..1) of a looping curve through keys: (time 0..1, pose) in order, the
    first at 0. Every key names the same things."""
    n = len(keys)
    times = [k[0] for k in keys] + [1.0]
    i = max(j for j in range(n) if times[j] <= u % 1.0)
    t = (u % 1.0 - times[i]) / (times[i + 1] - times[i])
    a, b, c, d = (keys[(i + j) % n][1] for j in (-1, 0, 1, 2))
    return {k: _blend(a[k], v, c[k], d[k], t) for k, v in b.items()}


# --- The figure --------------------------------------------------------------------------------

def eyes(m, y, z, apart, r, mat="eye", shine=True, x=0.0):
    """Two round eyes at height y on a face whose front lies at z, with a dot of light in each."""
    for sx in (1, -1):
        m.ball(mat, (x + sx * apart, y, z), r, squash=(0.9, 1.15, 0.55))
        if shine:
            m.ball("white", (x + sx * apart + r * 0.3, y + r * 0.45, z + r * 0.42), r * 0.34, squash=(1, 1, 0.6))


class Figure:
    """A model and a flat armature: one bone per rigid part, each a child of nothing, so a bone's
    pose is its part's whole move from rest."""

    def __init__(self, name, joints, head=1.45, limb=1.25):
        """joints: bone -> its pivot at rest, game coordinates. head and limb are the toy's
        proportions (toy): how much bigger its head and how much thicker its limbs are than drawn."""
        self.head, self.limb = head, limb
        self.m = Model(name)
        self.name = name
        self.rest = {b: Matrix.Translation(g2b(*j)) for b, j in joints.items()}
        bpy.context.scene.render.fps = FPS
        arm = bpy.data.armatures.new(name)
        self.ob = bpy.data.objects.new(name, arm)
        bpy.context.scene.collection.objects.link(self.ob)
        bpy.context.view_layer.objects.active = self.ob
        bpy.ops.object.mode_set(mode="EDIT")
        for b, j in joints.items():
            eb = arm.edit_bones.new(b)
            eb.head = g2b(*j)
            eb.tail = g2b(*j) + Vector((0, 0, 0.05))
        bpy.ops.object.mode_set(mode="OBJECT")
        for pb in self.ob.pose.bones:
            pb.rotation_mode = "QUATERNION"
        self.parts = {b: [] for b in joints}
        self._bone = None

    def on(self, bone):
        """Context: parts made in it go on bone."""
        fig = self

        class _On:
            def __enter__(self):
                fig._bone = bone
                fig._count = len(fig.m.parts)

            def __exit__(self, *exc):
                fig.parts[bone] += fig.m.parts[fig._count:]
                fig._bone = None

        return _On()

    def toy(self, bone, parts):
        """Gives a bone's parts a clay toy's proportions about the bone's pivot: a big head, big
        hands and feet, and fat arms and legs. The rig stays as it is, so every clip still fits."""
        kind = bone.split("_")[0]
        at = self.rest[bone].translation
        if kind == "head":
            k = Vector((self.head,) * 3)
        elif kind in ("upper", "fore", "thigh", "shin", "lower"):
            k = Vector((self.limb, self.limb, 1.0))
        elif kind in ("hand", "foot"):
            k = Vector((self.limb,) * 3)
            if kind == "foot":
                at = Vector((at.x, at.y, 0.0))
        else:
            return
        for ob in parts:
            for v in ob.data.vertices:
                v.co = at + (v.co - at) * k

    def finish(self):
        """Joins each bone's parts and hangs them on the bone where they are."""
        for bone, parts in self.parts.items():
            if not parts:
                continue
            self.toy(bone, parts)
            ob = self.m.join(f"{self.name}.{bone}", parts)
            ob.parent = self.ob
            ob.parent_type = "BONE"
            ob.parent_bone = bone
            # Bone parenting hangs a child from the bone's tail; cancel that so it stays put.
            pb = self.ob.data.bones[bone]
            tail = pb.matrix_local.copy()
            tail.translation = pb.tail_local
            ob.matrix_parent_inverse = tail.inverted()

    def clip(self, name, frames, solve):
        """Bakes a clip of frames + 1 keys; solve(u) gives bone -> posed frame (Blender) at u in
        0..1. Loops close when solve(1) equals solve(0)."""
        act = bpy.data.actions.new(name)
        act.use_fake_user = True
        arm = self.ob
        arm.animation_data_create()
        arm.animation_data.action = act
        prev = {}
        for k in range(frames + 1):
            for bone, m in solve(k / frames).items():
                pb = arm.pose.bones[bone]
                pb.matrix = m @ self.rest[bone].inverted() @ arm.data.bones[bone].matrix_local
                q = pb.rotation_quaternion.copy()
                if bone in prev and prev[bone].dot(q) < 0:
                    q.negate()
                    pb.rotation_quaternion = q
                prev[bone] = q
                pb.keyframe_insert("location", frame=k)
                pb.keyframe_insert("rotation_quaternion", frame=k)
        for pb in arm.pose.bones:
            pb.location = (0, 0, 0)
            pb.rotation_quaternion = (1, 0, 0, 0)
        arm.animation_data.action = None
        act.use_frame_range = True
        act.frame_range = (0, frames)
        return act


# --- Two legs ----------------------------------------------------------------------------------

@dataclass
class Biped:
    """One build and walk, in tiles. The trunk: hip height at rest, belly (hips to chest joint),
    chest (chest joint to neck), neck (neck to head joint). Legs: hip_w out from the middle,
    socket below the hips, thigh and shin; ankle is the foot joint's height at rest. Arms:
    shoulder_w out, shoulder_drop below the neck, upper and fore.
    The walk: stride per step, lift, hip height on the march, bob, sway, hip_yaw, the feet's
    distance from the middle and turn out, stance (share of the cycle a foot is down), arm swing,
    how far out they hang, elbow bend, and the chest's turn against the hips."""
    ankle: float
    shin: float
    thigh: float
    socket: float
    belly: float
    chest: float
    neck: float
    hip_w: float
    shoulder_w: float
    shoulder_drop: float
    upper: float
    fore: float
    stride: float = 0.15
    lift: float = 0.05
    dip: float = 0.01
    bob: float = 0.012
    sway: float = 0.01
    hip_yaw: float = 6.0
    foot_x: float = None
    toe_out: float = 8.0
    stance: float = 0.5
    arm_swing: float = 22.0
    arm_out: float = 10.0
    elbow: float = 14.0
    counter: float = 8.0
    lean: float = 6.0
    knee_out: float = 0.25
    elbow_pole: tuple = (0.7, 0.45, -0.55)
    wrist: float = 0.0

    @property
    def hip(self):
        return self.ankle + self.shin + self.thigh + self.socket

    def joints(self):
        """Bone pivots at rest, game coordinates (x left of the figure, z ahead)."""
        h, j = self.hip, {}
        j["hips"] = (0, h, 0)
        j["chest"] = (0, h + self.belly, 0)
        j["head"] = (0, h + self.belly + self.chest + self.neck, 0)
        for side, sx in (("l", 1), ("r", -1)):
            x = sx * self.hip_w
            j["thigh_" + side] = (x, h - self.socket, 0)
            j["shin_" + side] = (x, h - self.socket - self.thigh, 0)
            j["foot_" + side] = (x, self.ankle, 0)
            sh = h + self.belly + self.chest - self.shoulder_drop
            j["upper_" + side] = (sx * self.shoulder_w, sh, 0)
            j["fore_" + side] = (sx * self.shoulder_w, sh - self.upper, 0)
            j["hand_" + side] = (sx * self.shoulder_w, sh - self.upper - self.fore, 0)
        return j

    def frames(self):
        return cycle(self.stride, self.stance)

    def stand(self, **over):
        """A still pose: feet planted a little apart, arms hanging."""
        fx = (self.foot_x or self.hip_w) + 0.01
        p = {"hip": (0.0, 0.0, self.hip - self.dip * 0.3), "yaw": 0.0, "tilt": 0.0, "lean": 0.0, "twist": 0.0,
             "nod": 0.0, "turn": 0.0, "foot_l": ((fx, -0.01, self.ankle), 0.0, 8.0),
             "foot_r": ((-fx, 0.01, self.ankle), 0.0, -8.0),
             "arm_l": ("swing", 2.0, self.arm_out, self.elbow), "arm_r": ("swing", 2.0, self.arm_out, self.elbow),
             "wrist_l": self.wrist, "wrist_r": self.wrist}
        p.update(over)
        return p

    def walk(self, u, **over):
        """The pose at phase u of the walk cycle; the left foot strikes at 0."""
        a = 2 * math.pi * u
        fx = self.foot_x or self.hip_w
        p = {"hip": (self.sway * math.sin(a), 0.0, self.hip - self.dip - self.bob * math.cos(2 * a)),
             "yaw": -self.hip_yaw * math.cos(a), "tilt": 0.0, "lean": self.lean, "twist": self.counter * math.cos(a),
             "nod": -self.lean * 0.6, "turn": 0.0, "wrist_l": self.wrist, "wrist_r": self.wrist}
        for side, sx, off in (("l", 1, 0.0), ("r", -1, 0.5)):
            y, z, pitch = step(u + off, self.stride, self.lift, self.stance, self.ankle)
            p["foot_" + side] = ((sx * fx, y, z), pitch, sx * self.toe_out)
            s = -sx * math.cos(a - 0.4)
            p["arm_" + side] = ("swing", self.arm_swing * s + 2.0, self.arm_out, self.elbow + 10.0 * max(0.0, s))
        p.update(over)
        return p

    def solve(self, p):
        """bone -> posed frame, Blender coordinates."""
        out = {}
        facing = rz(p["yaw"])
        hips = Matrix.Translation(Vector(p["hip"])) @ facing @ ry(p["tilt"] * 0.4)
        chest = hips @ Matrix.Translation((0, 0, self.belly)) @ rx(p["lean"]) @ rz(p["twist"]) @ ry(p["tilt"] * 0.6)
        head = (chest @ Matrix.Translation((0, 0, self.chest + self.neck)) @ rx(p["nod"]) @ rz(p["turn"]))
        out.update(hips=hips, chest=chest, head=head)
        turn = facing.to_3x3().to_4x4()
        for side, sx in (("l", 1.0), ("r", -1.0)):
            ankle, pitch, toe = p["foot_" + side]
            socket = hips @ Vector((sx * self.hip_w, 0, -self.socket))
            knee, end = bend(socket, Vector(ankle), self.thigh, self.shin, turn @ Vector((sx * self.knee_out, -1.0, 0.1)))
            out["thigh_" + side] = hang(socket, knee, turn)
            out["shin_" + side] = hang(knee, end, turn)
            out["foot_" + side] = Matrix.Translation(end) @ rz(p["yaw"] + toe) @ rx(pitch)
            sh = chest @ Vector((sx * self.shoulder_w, 0, self.chest - self.shoulder_drop))
            spec = p["arm_" + side]
            if spec[0] == "at":
                aim = sh + turn @ Vector((sx * spec[1], spec[2], spec[3]))
                px, py, pz = self.elbow_pole
                elbow, hand = bend(sh, aim, self.upper, self.fore, turn @ Vector((sx * px, py, pz)))
            else:
                _, fwd, wide, el = spec
                a, o = math.radians(fwd), math.radians(wide)
                elbow = sh + turn @ (self.upper * Vector((sx * math.sin(o), -math.sin(a) * math.cos(o),
                                                          -math.cos(a) * math.cos(o))))
                a += math.radians(el)
                hand = elbow + turn @ (self.fore * Vector((sx * 0.4 * math.sin(o), -math.sin(a), -math.cos(a))).normalized())
            out["upper_" + side] = hang(sh, elbow, turn)
            fore = out["fore_" + side] = hang(elbow, hand, turn)
            # A held thing turns at the wrist about the forearm's own left-right axis; positive
            # tips what hangs from the fist forward.
            out["hand_" + side] = Matrix.Translation(hand) @ fore.to_3x3().to_4x4() @ rx(-p["wrist_" + side])
        return out


# --- Four legs ---------------------------------------------------------------------------------

@dataclass
class Quad:
    """A four-legged build, in tiles: body length between the shoulder and hip sockets, socket
    height and width; legs of upper and lower; the head's joint ahead of and above the shoulders;
    the tail's joint behind the hips. The gait: stride, lift, stance and each leg's phase
    (front left, front right, hind left, hind right), the body's bob and rock."""
    length: float
    height: float
    width: float
    upper: float
    lower: float
    head_at: tuple
    tail_at: tuple
    paw: float = 0.02
    stride: float = 0.2
    lift: float = 0.05
    stance: float = 0.4
    phases: tuple = (0.0, 0.12, 0.5, 0.62)
    bob: float = 0.015
    rock: float = 5.0
    reach: float = 0.03

    LEGS = ("fl", "fr", "hl", "hr")

    def _socket(self, leg):
        sx = 1.0 if leg[1] == "l" else -1.0
        y = -self.length / 2 if leg[0] == "f" else self.length / 2
        return Vector((sx * self.width, y, 0.0))

    def joints(self):
        j = {"body": (0, self.height, 0)}
        for leg in self.LEGS:
            s = self._socket(leg)
            j["upper_" + leg] = (s.x, self.height, -s.y)
            j["lower_" + leg] = (s.x, self.height - self.upper, -s.y)
        hy, hz = self.head_at
        j["head"] = (0, self.height + hy, self.length / 2 + hz)
        ty, tz = self.tail_at
        j["tail"] = (0, self.height + ty, -self.length / 2 - tz)
        return j

    def frames(self):
        return cycle(self.stride, self.stance)

    def stand(self, **over):
        p = {"fwd": 0.0, "lift": 0.0, "pitch": 0.0, "roll": 0.0, "nod": 0.0, "turn": 0.0, "wag": 0.0, "tail_up": 0.0}
        for leg in self.LEGS:
            p["paw_" + leg] = (0.0, self.paw)
        p.update(over)
        return p

    def walk(self, u, **over):
        a = 2 * math.pi * u
        p = {"fwd": 0.0, "lift": -self.bob * math.cos(2 * a), "pitch": self.rock * math.sin(a), "roll": 0.0,
             "nod": -self.rock * 0.8 * math.sin(a), "turn": 0.0, "wag": 14.0 * math.sin(a), "tail_up": 10.0}
        for leg, off in zip(self.LEGS, self.phases):
            y, z, _ = step(u + off, self.stride, self.lift, self.stance, self.paw, heel=0, toe_off=0, rise=0)
            p["paw_" + leg] = (y, z)
        p.update(over)
        return p

    def solve(self, p):
        out = {}
        body = Matrix.Translation((0, p["fwd"], self.height + p["lift"])) @ rx(p["pitch"]) @ ry(p["roll"])
        out["body"] = body
        hy, hz = self.head_at
        out["head"] = body @ Matrix.Translation((0, -self.length / 2 - hz, hy)) @ rx(p["nod"]) @ rz(p["turn"])
        ty, tz = self.tail_at
        out["tail"] = (body @ Matrix.Translation((0, self.length / 2 + tz, ty)) @ rz(p["wag"]) @ rx(-p["tail_up"]))
        for leg in self.LEGS:
            s = self._socket(leg)
            socket = body @ s
            y, z = p["paw_" + leg]
            target = Vector((s.x, s.y + y, z))
            # Front and hind joints both point back: elbow and hock.
            knee, end = bend(socket, target, self.upper, self.lower, Vector((0, 1.0, 0)))
            ident = Matrix.Identity(4)
            out["upper_" + leg] = hang(socket, knee, ident)
            out["lower_" + leg] = hang(knee, end, ident)
        return out
