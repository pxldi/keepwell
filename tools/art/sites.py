"""Places the rot has taken: campaign sites and the rubble left when anything falls.

Built to docs/ART.md like the village: a pad on the footprint, the same height caps, few large
parts. Every taken place shows the same signs: violet rot cloth and roofs, bog-green wood, fog-grey
stone, pink-capped fungus, magenta blight that glows, and bones. Raider shapes lean, their walls
spread towards the top and their roofs sag, so they read as wrong next to the village.
"""
import math
import random
from types import SimpleNamespace

from kit import Model, g2b
from parts import _slope_at, PAD, cone_roof, pad, pennant


def fungus(m, x, y, z, s=1.0, seed=0):
    """Two pink caps on pale stalks."""
    for i, (ox, oz, k) in enumerate(((0.0, 0.0, 1.0), (0.09, 0.05, 0.7))):
        h = 0.09 * s * k
        m.block("fungus_spot", (x + ox * s, y + h / 2, z + oz * s), (0.05 * s, h, 0.05 * s))
        m.rock("fungus", (x + ox * s, y + h, z + oz * s), 0.085 * s * k, squash=(1, 0.6, 1), seed=seed + i, rough=0.08)


def crystal(m, x, y, z, s=1.0, seed=0):
    """A spray of blight crystals. They glow, so they get no outline."""
    rnd = random.Random(seed)
    for i in range(3):
        h = rnd.uniform(0.2, 0.32) * s
        m.block("blight", (x + (i - 1) * 0.06 * s, y + h * 0.45, z + rnd.uniform(-0.03, 0.03) * s), (0.09 * s, h, 0.09 * s), top=(0.15, 0.15),
                rot=(rnd.uniform(-14, 14), rnd.uniform(0, 90), (i - 1) * -16))


def bones(m, x, z, y=PAD, seed=0):
    """Two crossed bones and a skull."""
    a = seed * 37 % 90
    for k in (a, a + 70):
        c, s = math.cos(math.radians(k)) * 0.13, math.sin(math.radians(k)) * 0.13
        m.strut("bone", (x - c, y + 0.03, z - s), (x + c, y + 0.03, z + s), 0.05)
    m.rock("bone", (x + 0.12, y + 0.05, z - 0.08), 0.065, squash=(1, 0.9, 1), seed=seed, rough=0.08)


def rot_pad(m, tiles):
    pad(m, tiles, mat="bog_dark", edge="rot_dark")


def lean(parts, rx=0.0, rz=0.0, pivot=(0.0, 0.0, 0.0)):
    """Tips parts over about a point on the ground: rx degrees about the game's x axis and rz about its z axis."""
    from mathutils import Matrix
    p = g2b(*pivot)
    turn = Matrix.Translation(p) @ Matrix.Rotation(math.radians(rx), 4, "X") @ Matrix.Rotation(math.radians(rz), 4, "Y") @ Matrix.Translation(-p)
    for ob in parts:
        ob.data.transform(ob.matrix_world)
        ob.matrix_world = Matrix.Identity(4)
        ob.data.transform(turn)


def sag_roof(m, mat, dark, at, w, d, rise, sag=0.1, thick=0.1):
    """The raiders' roof: the village's pillow gone soft, its ridge hanging in the middle between two
    peaks like a wet tent. at is the middle of the eaves' underside."""
    import bmesh
    from kit import _place, g2b
    x, y, z = at
    bm = bmesh.new()
    us, vs = [k / 12 for k in range(13)], [k / 9 for k in range(-9, 10)]
    lip = min(0.07, thick * 0.85)

    def fall(gap):
        g = min(1.0, max(0.0, gap) / lip)
        return lip * (1 - math.sqrt(1 - (1 - g) ** 2))

    def top(u, v):
        ridge = rise - sag * math.sin(math.pi * u) ** 2
        return thick + ridge * _slope_at(abs(v)) - fall((0.5 - abs(u - 0.5)) * w) - fall((1 - abs(v)) * d / 2)

    grid = [[bm.verts.new(g2b((u - 0.5) * w, max(top(u, v), thick * 0.35), v * d / 2)) for v in vs] for u in us]
    for a, b in zip(grid, grid[1:]):
        for k in range(len(vs) - 1):
            bm.faces.new((a[k], a[k + 1], b[k + 1], b[k]))
    rim = [row[0] for row in grid] + grid[-1][1:] + [row[-1] for row in reversed(grid[:-1])] + grid[0][-2:0:-1]
    foot = [bm.verts.new((v.co.x * 0.96, v.co.y * 0.96, 0.0)) for v in rim]
    for k in range(len(rim)):
        o = (k + 1) % len(rim)
        bm.faces.new((rim[k], rim[o], foot[o], foot[k]))
    bm.faces.new(foot)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _place(bm, m._o(at), (0, 0, 0))
    m._add("roof", bm, mat, soft=False)
    for k in range(4):
        # The ridge roll in four short lengths, so it hangs with the roof.
        pts = [(x + (u - 0.5) * w * 0.98, y + thick + rise - sag * math.sin(math.pi * u) ** 2, z) for u in (k / 4, (k + 1) / 4)]
        m.capsule(dark, *pts, 0.05)


def hovel(m, w, d, eave, rise, roof="rot", dark="rot_dark", wall="bog", sag=0.12):
    """A raider house: one wall mass that spreads towards the top under a sagging roof, its ridge along x."""
    m.block(wall, (0, PAD + (eave - PAD) / 2, 0), (w, eave - PAD, d), top=(1.06, 1.06))
    sag_roof(m, roof, dark, (0, eave - 0.04, 0), w * 1.06 + 0.12, d * 1.06 + 0.26, rise, sag)
    return SimpleNamespace(top=eave + rise + 0.06, door_x=w / 2 * 1.03, side=d / 2 * 1.03)


def hole(m, x, y, z, w, h, facing="x"):
    """A raider doorway: a black opening with no door and no outline."""
    size = (0.06, h, w) if facing == "x" else (w, h, 0.06)
    m.block("black", (x, y + h / 2, z), size, top=(1.0, 0.7) if facing == "x" else (0.7, 1.0))


def glow(m, x, y, z, w=0.1, h=0.18, facing="z"):
    """A window lit by blight."""
    m.block("blight", (x, y, z), (w, h, 0.04) if facing == "z" else (0.04, h, w))


def den():
    """A wolf den: a heap of boulders round a black mouth with teeth of bone, and what the pack dragged home."""
    m = Model("den")
    rot_pad(m, 2)
    m.rock("rock", (-0.16, PAD + 0.36, -0.22), 0.62, squash=(1.15, 0.95, 1.0), seed=3, rough=0.16)
    m.rock("rock_dark", (0.46, PAD + 0.2, -0.36), 0.38, squash=(1.0, 0.9, 1.0), seed=5, rough=0.16)
    m.rock("rock_dark", (-0.52, PAD + 0.18, 0.34), 0.34, squash=(1.0, 0.85, 1.0), seed=7, rough=0.16)
    m.rock("black", (0.12, PAD + 0.12, 0.22), 0.3, squash=(1.0, 0.95, 0.9), seed=9, rough=0.05)
    for i, (x, z) in enumerate(((-0.04, 0.47), (0.12, 0.5), (0.29, 0.44))):
        m.block("bone", (x, PAD + 0.3, z), (0.07, 0.14, 0.07), top=(0.15, 0.15), rot=(180, 0, 0))
    bones(m, 0.5, 0.56, seed=2)
    crystal(m, -0.2, PAD, 0.66, seed=4)
    fungus(m, 0.62, PAD, 0.1, seed=1)
    m.join()
    return m


def rocks():
    """Boulders the rot has reached: a pink fungus grows on them."""
    m = Model("rocks")
    m.rock("rock", (-0.06, 0.2, -0.06), 0.27, squash=(1.1, 0.9, 1.0), seed=11, rough=0.16)
    m.rock("rock_dark", (0.16, 0.13, 0.14), 0.18, squash=(1.0, 0.85, 1.0), seed=13, rough=0.16)
    m.rock("rock_dark", (-0.2, 0.1, 0.18), 0.14, squash=(1.0, 0.85, 1.0), seed=15, rough=0.16)
    fungus(m, 0.0, 0.4, 0.02, s=1.1, seed=3)
    m.join()
    return m


def hut():
    """An imp hut: rot-purple walls under a sagging bog-green roof, a black doorway and a window lit by blight."""
    m = Model("hut")
    rot_pad(m, 2)
    n0 = len(m.parts)
    with m.at(-0.1, 0, -0.1):
        b = hovel(m, 1.06, 0.84, 0.62, 0.58, roof="bog", dark="bog_dark", wall="rot")
        hole(m, b.door_x, PAD, 0.06, 0.3, 0.4)
        glow(m, -0.2, PAD + 0.36, b.side)
        glow(m, 0.2, PAD + 0.36, b.side)
    lean(m.parts[n0:], rx=4, rz=6, pivot=(-0.1, 0, -0.1))
    fungus(m, 0.3, PAD, 0.62, seed=2)
    bones(m, 0.56, 0.5, seed=5)
    crystal(m, -0.62, PAD, 0.56, s=0.8, seed=6)
    m.join()
    return m


def tent():
    """A raider tent: rot cloth over crossed poles, open on the end the camera sees."""
    m = Model("tent")
    rot_pad(m, 2)
    w, d, h = 1.2, 1.1, 0.98
    ridge = [(-w / 2 + 0.1, PAD + h * 0.92, 0), (w / 2, PAD + h, 0)]
    foot = [(sx * w / 2, PAD, sz * d / 2) for sx in (-1, 1) for sz in (-1, 1)]
    m.hull("rot", ridge + foot)
    m.hull("rot_light", [(sx * (w / 2 + 0.005), PAD + y, sz * (d / 2 - y * d / (2 * h)) + 0.0) for sx in (-1, 1) for sz in (-1, 1) for y in (0.1, 0.24)]
           + [(sx * (w / 2 + 0.005), PAD + 0.1, 0) for sx in (-1, 1)])
    m.hull("black", [(w / 2 + 0.01, PAD, -0.2), (w / 2 + 0.01, PAD, 0.2), (w / 2 + 0.01, PAD + 0.6, 0), (w / 2 - 0.04, PAD + 0.3, 0)])
    for sz in (-1, 1):
        m.strut("bog_dark", (w / 2 + 0.03, PAD, sz * (d / 2 + 0.02)), (w / 2 + 0.03, PAD + h + 0.22, -sz * 0.1), 0.07)
    bones(m, 0.2, 0.74, seed=3)
    crystal(m, -0.56, PAD, 0.72, s=0.8, seed=8)
    m.join()
    return m


def bigtent():
    """The big tent of a raider camp: a round wall of rot cloth under a sagging dark crown, a rag on its pole."""
    m = Model("bigtent")
    rot_pad(m, 2)
    m.lathe(["rot", "rot_light"], (0, PAD, 0), [(0.72, 0), (0.76, 0.44), (0, 0.44)], n=10)
    m.lathe("rot_dark", (0, PAD + 0.4, 0), [(0.82, 0), (0.82, 0.07), (0.46, 0.3), (0.16, 0.74), (0.06, 0.98), (0, 0.98)], n=10)
    m.strut("bog_dark", (0, PAD + 1.3, 0), (0.02, PAD + 1.62, 0), 0.06)
    m.hull("rot_light", [(0.04, PAD + 1.6, z) for z in (0.0, 0.03)] + [(0.3, PAD + 1.52, z) for z in (0.0, 0.03)] + [(0.04, PAD + 1.4, z) for z in (0.0, 0.03)])
    a = math.radians(45)
    m.block("black", (math.cos(a) * 0.7, PAD + 0.19, math.sin(a) * 0.7), (0.3, 0.38, 0.1), top=(0.6, 1.0), rot=(0, -45, 0))
    fungus(m, -0.2, PAD, 0.8, seed=4)
    crystal(m, 0.78, PAD, -0.2, s=0.8, seed=9)
    m.join()
    return m


def watchtower():
    """A raider lookout on one tile: bog-green legs, a dark box and a rot cap with a bone spike, all leaning."""
    m = Model("watchtower")
    rot_pad(m, 1)
    n0 = len(m.parts)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        m.strut("bog_dark", (sx * 0.27, PAD, sz * 0.27), (sx * 0.2, PAD + 0.74, sz * 0.2), 0.09)
    m.strut("bog", (-0.25, PAD + 0.14, 0.27), (0.2, PAD + 0.6, 0.24), 0.06)
    m.strut("bog", (0.27, PAD + 0.14, 0.25), (0.24, PAD + 0.6, -0.2), 0.06)
    m.block("bog", (0, PAD + 0.76, 0), (0.58, 0.07, 0.58))
    m.block("rot_dark", (0, PAD + 0.92, 0), (0.48, 0.26, 0.48), top=(1.1, 1.1))
    glow(m, 0, PAD + 0.93, 0.26, w=0.16, h=0.08)
    glow(m, 0.26, PAD + 0.93, 0, w=0.16, h=0.08, facing="x")
    cone_roof(m, "rot", "rot_dark", (0, PAD + 1.05, 0), 0.44, 0.44, n=6, knob=False)
    m.block("bone", (0, PAD + 1.62, 0), (0.06, 0.2, 0.06), top=(0.15, 0.15))
    lean(m.parts[n0:], rx=3, rz=5)
    m.join()
    return m


def storehouse():
    """A raider store: a dark plank shed under a sagging rot roof, with what was taken stacked outside."""
    m = Model("storehouse")
    rot_pad(m, 2)
    n0 = len(m.parts)
    with m.at(-0.12, 0, -0.16):
        b = hovel(m, 1.14, 0.84, 0.64, 0.54, roof="rot", dark="rot_light", wall="bog_dark")
        hole(m, b.door_x, PAD, 0.0, 0.4, 0.44)
    lean(m.parts[n0:], rx=3, rz=-5, pivot=(-0.12, 0, -0.16))
    # The loot: crates, a cask and sacks.
    m.block("bog", (-0.4, PAD + 0.12, 0.56), (0.26, 0.24, 0.26), rot=(0, 12, 0))
    m.block("bog", (-0.12, PAD + 0.1, 0.62), (0.2, 0.2, 0.2), rot=(0, -8, 0))
    m.lathe("rot_dark", (0.3, PAD, 0.6), [(0.1, 0), (0.12, 0.12), (0.1, 0.24), (0, 0.24)], n=8)
    m.rock("fog", (0.6, PAD + 0.1, 0.36), 0.13, squash=(1, 0.9, 0.9), seed=4, rough=0.08)
    fungus(m, -0.66, PAD, 0.3, seed=7)
    m.join()
    return m


def stonetower():
    """A raider tower on one tile: fog-grey stone under a rot cap, lit by blight and leaning."""
    m = Model("stonetower")
    rot_pad(m, 1)
    n0 = len(m.parts)
    m.lathe(["rock", "rock_dark"], (0, PAD, 0), [(0.3, 0), (0.25, 0.9), (0, 0.9)], n=8, turn=22.5)
    m.lathe("rot_dark", (0, PAD + 0.88, 0), [(0.25, 0), (0.32, 0.08), (0.32, 0.26), (0, 0.26)], n=8, turn=22.5)
    f = math.cos(math.radians(22.5))
    glow(m, 0, PAD + 1.02, 0.32 * f, w=0.11, h=0.1)
    glow(m, 0.32 * f, PAD + 1.02, 0, w=0.11, h=0.1, facing="x")
    glow(m, 0, PAD + 0.5, 0.275 * f, w=0.07, h=0.16)
    hole(m, 0.29 * f, PAD, 0, 0.16, 0.28)
    cone_roof(m, "rot", "rot_dark", (0, PAD + 1.1, 0), 0.345, 0.42, n=8, turn=22.5, knob=False)
    m.block("bone", (0, PAD + 1.6, 0), (0.06, 0.18, 0.06), top=(0.15, 0.15))
    lean(m.parts[n0:], rx=2, rz=4)
    m.join()
    return m


def mill():
    """A mill the rot has taken: a sagging bog-green roof, a broken wheel and a race of standing water."""
    m = Model("mill")
    rot_pad(m, 2)
    n0 = len(m.parts)
    with m.at(-0.14, 0, -0.22):
        b = hovel(m, 1.0, 0.78, 0.7, 0.56, roof="bog", dark="bog_dark", wall="rot")
        hole(m, b.door_x, PAD, 0.0, 0.3, 0.4)
    lean(m.parts[n0:], rx=3, rz=5, pivot=(-0.14, 0, -0.22))
    wz = 0.44
    m.block("rock_dark", (-0.14, PAD + 0.05, wz), (1.36, 0.1, 0.4))
    m.block("mere", (-0.14, PAD + 0.09, wz), (1.3, 0.05, 0.28))
    wx, wy, r = -0.2, PAD + 0.45, 0.4
    n1 = len(m.parts)
    m.cyl("rot_dark", (wx, wy, wz), r, 0.14, n=12, rot=(90, 0, 0))
    m.cyl("bog_dark", (wx, wy, wz), r - 0.1, 0.17, n=12, rot=(90, 0, 0))
    for i in (0, 1, 3, 4, 6):
        a = math.radians(i * 45 + 22.5)
        m.block("bog", (wx + math.cos(a) * r, wy + math.sin(a) * r, wz), (0.1, 0.06, 0.2), rot=(0, 0, math.degrees(a)))
    lean(m.parts[n1:], rx=-8, pivot=(wx, 0, wz))
    fungus(m, 0.56, PAD, 0.04, seed=3)
    crystal(m, 0.62, PAD, -0.46, s=0.8, seed=5)
    m.join()
    return m


def fordtower():
    """The tower at the ford: a square keep of fog-grey stone with a toothed top and rot banners, water at its foot."""
    m = Model("fordtower")
    rot_pad(m, 2)
    m.block("water", (0.5, PAD + 0.005, 0.5), (0.6, 0.02, 0.6))
    n0 = len(m.parts)
    with m.at(-0.12, 0, -0.12):
        w, h = 0.96, 1.12
        m.block("rock", (0, PAD + h / 2, 0), (w, h, w), top=(0.9, 0.9))
        m.block("rock_dark", (0, PAD + h + 0.05, 0), (w * 0.96, 0.1, w * 0.96))
        for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            m.block("rock_dark", (sx * w * 0.38, PAD + h + 0.2, sz * w * 0.38), (0.22, 0.22, 0.22))
        m.block("rot", (0, PAD + h + 0.12, 0), (w * 0.6, 0.1, w * 0.6), top=(0.3, 0.3))
        hole(m, w / 2 - 0.02, PAD, 0.0, 0.26, 0.42)
        glow(m, -0.18, PAD + 0.66, w * 0.47, w=0.09, h=0.2)
        glow(m, 0.18, PAD + 0.66, w * 0.47, w=0.09, h=0.2)
        pennant(m, 0.0, PAD + 0.56, w * 0.48, cloth="rot", trim="rot_light", h=0.26, w=0.16)
        pennant(m, w * 0.47, PAD + 0.98, -0.2, facing="x", cloth="rot", trim="rot_light", h=0.24, w=0.16)
    lean(m.parts[n0:], rz=3, pivot=(-0.12, 0, -0.12))
    crystal(m, -0.6, PAD, 0.66, s=0.9, seed=3)
    bones(m, 0.2, 0.7, seed=4)
    m.join()
    return m


def _turret(m, x, z, r, h, cap=0.44):
    m.lathe(["rock_dark", "rock"], (x, PAD, z), [(r + 0.03, 0), (r - 0.03, h), (0, h)], n=8, turn=22.5)
    cone_roof(m, "rot", "rot_dark", (x, PAD + h - 0.03, z), r + 0.1, cap, n=8, turn=22.5, knob=False)
    m.rock("bone", (x, PAD + h + cap + 0.06, z), 0.05, squash=(1, 1, 1), seed=1, rough=0.0)


def keep():
    """A raider keep on three tiles: a stone hall under a rot pyramid between four round turrets, behind a row of stakes."""
    m = Model("keep")
    rot_pad(m, 3)
    m.block("rock", (0, PAD + 0.46, 0), (1.5, 0.92, 1.5), top=(0.94, 0.94))
    cone_roof(m, "rot", "rot_dark", (0, PAD + 0.88, 0), 1.08, 0.6, n=4, knob=False)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        _turret(m, sx * 0.82, sz * 0.82, 0.3, 1.0 if (sx, sz) != (1, 1) else 0.9)
    hole(m, 0.76, PAD, 0.0, 0.34, 0.5)
    for z in (-0.3, 0.3):
        glow(m, 0.74, PAD + 0.62, z, w=0.1, h=0.16, facing="x")
    for x in (-0.3, 0.0, 0.3):
        glow(m, x, PAD + 0.56, 0.74, w=0.1, h=0.2)
    for i in range(5):
        m.block("bog_dark", (-0.4 + i * 0.2, PAD + 0.2, 1.24), (0.12, 0.4, 0.12), top=(0.15, 0.15), rot=(8 * (i % 2 * 2 - 1), 0, 0))
    crystal(m, 1.2, PAD, 0.3, seed=2)
    bones(m, 0.9, 1.2, seed=6)
    m.join()
    return m


def chapel():
    """The ruined abbey's chapel on three tiles: a pale stone nave under a sagging rot roof, a steeple at its far end, blight in its windows and graves outside."""
    m = Model("chapel")
    rot_pad(m, 3)
    n0 = len(m.parts)
    with m.at(0.0, 0, -0.3):
        b = hovel(m, 1.9, 1.0, 0.8, 0.66, roof="rot", dark="rot_dark", wall="fog", sag=0.14)
        hole(m, b.door_x, PAD, 0.0, 0.3, 0.5)
        for x in (-0.6, -0.2, 0.2, 0.6):
            glow(m, x, PAD + 0.44, b.side, w=0.12, h=0.34)
    lean(m.parts[n0:], rx=2, pivot=(0, 0, -0.3))
    n1 = len(m.parts)
    m.block("fog", (-0.84, PAD + 0.7, -0.3), (0.56, 1.4, 0.56), top=(0.86, 0.86))
    glow(m, -0.84, PAD + 1.1, -0.04, w=0.1, h=0.2)
    cone_roof(m, "rot", "rot_dark", (-0.84, PAD + 1.36, -0.3), 0.42, 0.36, n=4, knob=False)
    m.block("bone", (-0.84, PAD + 1.78, -0.3), (0.05, 0.12, 0.05), top=(0.2, 0.2))
    lean(m.parts[n1:], rz=-4, pivot=(-0.84, 0, -0.3))
    for i, (x, z) in enumerate(((-0.7, 0.8), (-0.3, 0.96), (0.1, 0.78))):
        m.block("rock_dark", (x, PAD + 0.13, z), (0.2, 0.26, 0.08), top=(0.7, 1.0), rot=(0, 10 * i - 8, 6 * (i - 1)))
    crystal(m, 0.9, PAD, 0.7, seed=3)
    fungus(m, 0.5, PAD, 1.0, seed=5)
    m.join()
    return m


def castle():
    """The Blight King's castle on three tiles: a dark curtain wall with a turret at each corner round one tall tower, lit by blight."""
    m = Model("castle")
    pad(m, 3, mat="rot_dark", edge="black")
    for x, z, w, d in ((0, -0.84, 1.7, 0.2), (-0.84, 0, 0.2, 1.7), (0, 0.84, 1.7, 0.2), (0.84, 0, 0.2, 1.7)):
        m.block("rock_dark", (x, PAD + 0.3, z), (w, 0.6, d))
    hole(m, 0.95, PAD, 0.0, 0.34, 0.44)
    hole(m, 0.0, PAD, 0.95, 0.34, 0.44, facing="z")
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        _turret(m, sx * 0.86, sz * 0.86, 0.29, 0.84, cap=0.4)
    m.block("rock", (0, PAD + 0.6, 0), (0.86, 1.2, 0.86), top=(0.84, 0.84))
    m.block("rot_dark", (0, PAD + 1.26, 0), (0.84, 0.14, 0.84), top=(1.06, 1.06))
    cone_roof(m, "rot", "rot_dark", (0, PAD + 1.3, 0), 0.62, 0.46, n=4, knob=False)
    m.block("blight", (0, PAD + 1.8, 0), (0.07, 0.12, 0.07), top=(0.2, 0.2))
    for y in (0.5, 0.9):
        glow(m, 0, PAD + y, 0.4 - y * 0.04, w=0.1, h=0.2)
        glow(m, 0.4 - y * 0.04, PAD + y, 0, w=0.1, h=0.2, facing="x")
    pennant(m, 0.5, PAD + 0.52, 0.95, cloth="rot", trim="blight", h=0.24, w=0.16)
    pennant(m, 0.95, PAD + 0.52, 0.5, facing="x", cloth="rot", trim="blight", h=0.24, w=0.16)
    crystal(m, 1.2, PAD, 1.2, s=0.9, seed=4)
    m.join()
    return m


def rubble(size):
    """What is left when anything falls: broken stone and snapped beams on bare earth, sized to the tiles."""
    rnd = random.Random(300 + size)
    m = Model(f"rubble_{size}")
    s = size * 0.85
    pad(m, size, mat="dirt")
    for i in range(3 * size * size):
        x, z = rnd.uniform(-s / 2.5, s / 2.5), rnd.uniform(-s / 2.5, s / 2.5)
        r = rnd.uniform(0.09, 0.15) * (1 + size * 0.12)
        m.rock(rnd.choice(["fieldstone", "fieldstone_dark", "crag"]), (x, r * 0.4, z), r, squash=(1, 0.6, 1), seed=i, rough=0.16)
    for i in range(size + 1):
        x, z = rnd.uniform(-s / 3, s / 3), rnd.uniform(-s / 3, s / 3)
        m.block("oak_dark", (x, 0.09, z), (0.09, 0.09, rnd.uniform(0.34, 0.5) * size ** 0.5), rot=(rnd.uniform(-16, 16), rnd.uniform(0, 180), 0))
    m.join()
    return m


def nest():
    """The Mire Mother's nest on three tiles: a mossy mound with a black mouth, pale eggs lit from inside, and bones all round."""
    m = Model("nest")
    rot_pad(m, 3)
    # A heap of mossy lumps, the biggest at the back, with roots arched over it.
    for k, (x, y, z, r) in enumerate(((-0.25, 0.28, -0.25, 0.8), (0.42, 0.18, -0.5, 0.55), (-0.52, 0.16, 0.42, 0.55), (0.2, 0.42, 0.05, 0.55),
                                      (-0.75, 0.12, -0.7, 0.42))):
        m.rock("bog_dark" if k % 2 else "bog", (x, PAD + y, z), r, squash=(1.05, 0.85, 1.05), seed=21 + k, rough=0.08)
    for k, (a0, lift) in enumerate(((20, 0.95), (70, 0.95), (130, 0.75), (-40, 0.75))):
        c, s = math.cos(math.radians(a0)), math.sin(math.radians(a0))
        pts = [(c * q, PAD + lift * h, s * q) for q, h in ((-0.3, 1.0), (0.35, 1.02), (0.85, 0.62), (1.15, 0.0))]
        for a, b in zip(pts, pts[1:]):
            m.capsule("rot_dark", a, b, 0.06)
    a = math.radians(45)
    m.rock("black", (math.cos(a) * 0.72, PAD + 0.16, math.sin(a) * 0.72), 0.34, squash=(1.0, 0.95, 1.0), seed=25, rough=0.04)
    for i, (x, z) in enumerate(((0.3, 0.9), (0.9, 0.3), (0.62, 0.62))):
        m.block("bone", (x * 0.9, PAD + 0.4 - 0.04 * (i == 2), z * 0.9), (0.08, 0.16, 0.08), top=(0.15, 0.15), rot=(180, 0, 0))
    for i, (x, z, r) in enumerate(((1.0, 0.86, 0.13), (1.16, 0.6, 0.1), (0.74, 1.12, 0.11))):
        m.rock("fungus_spot", (x, PAD + r * 0.9, z), r, squash=(0.85, 1.15, 0.85), seed=30 + i, rough=0.04)
        m.rock("blight", (x + r * 0.3, PAD + r * 0.9, z + r * 0.3), r * 0.5, squash=(1, 1, 1), seed=40 + i, rough=0.0)
    bones(m, -0.6, 1.1, seed=3)
    bones(m, 1.1, -0.5, seed=7)
    bones(m, 0.2, 1.2, seed=9)
    crystal(m, -1.1, PAD, 0.5, seed=5)
    crystal(m, 0.6, PAD, -1.1, seed=6)
    m.join()
    return m
