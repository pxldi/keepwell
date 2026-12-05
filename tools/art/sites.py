"""Places the rot has taken: campaign sites and the rubble left when anything falls.

Built to docs/ART.md like the village: a pad on the footprint, the same height caps, nothing
thinner than the ink allows. Every taken place shows the same signs: violet rot cloth, dark
weathered wood, pink-capped fungus, magenta blight crystals that glow, bones and low banks of
fog. Raider shapes lean and sag so they read as wrong next to the village.
"""
import math
import random

from kit import Model
from parts import (PAD, arch_window, banner, barrel, crate, door, flag, merlons, pad, plank_walls, round_tower,
                   stone_walls, thatch_roof, tile_roof)

DARK_STONE = ("rock_dark", "rot_dark")
EAVE = 0.8


def fungus(m, x, y, z, s=1.0, seed=0):
    """A cluster of two or three pink caps on pale stalks."""
    rnd = random.Random(seed)
    for i in range(rnd.choice((2, 3))):
        ox, oz = rnd.uniform(-0.07, 0.07) * s, rnd.uniform(-0.07, 0.07) * s
        h = rnd.uniform(0.06, 0.11) * s
        r = rnd.uniform(0.06, 0.09) * s
        m.cyl("fungus_spot", (x + ox, y, z + oz), max(0.03, r * 0.4), h, n=8, bevel=0.0)
        m.ball("fungus", (x + ox, y + h, z + oz), r, squash=(1, 0.6, 1), detail=1)


def crystal(m, x, y, z, s=1.0, seed=0):
    """A spray of glowing blight crystals on a dark stone."""
    rnd = random.Random(seed)
    m.rock("rot_dark", (x, y + 0.05 * s, z), 0.11 * s, squash=(1.2, 0.5, 1.2), seed=seed)
    for i in range(3):
        a = rnd.uniform(0, 360)
        tilt = rnd.uniform(5, 28)
        m.cone("blight", (x + rnd.uniform(-0.04, 0.04) * s, y, z + rnd.uniform(-0.04, 0.04) * s),
               rnd.uniform(0.055, 0.075) * s, rnd.uniform(0.22, 0.34) * s, n=6, rot=(tilt, a, 0))


def bones(m, x, z, y=PAD, seed=0):
    """A skull and two bones on the ground."""
    rnd = random.Random(seed)
    m.ball("bone", (x, y + 0.07, z), 0.075, squash=(1, 0.9, 1.1), detail=1)
    for side in (-1, 1):
        m.ball("eye", (x + side * 0.03, y + 0.08, z + 0.065), 0.025, detail=1)
    for i in range(2):
        m.cyl("bone", (x + rnd.uniform(-0.14, 0.14), y + 0.03, z + rnd.uniform(-0.1, 0.1)), 0.03, 0.2, n=6,
              rot=(90, rnd.uniform(0, 180), 0), bevel=0.0)


def fog(m, x, z, r=0.3, seed=0):
    """A low, lumpy bank of fog lying on the ground."""
    rnd = random.Random(seed)
    for i in range(4):
        m.ball("fog" if i % 2 else "fog_dark", (x + rnd.uniform(-r, r) * 0.6, PAD + 0.05 + i * 0.03,
                                                z + rnd.uniform(-r, r) * 0.6),
               rnd.uniform(0.35, 0.6) * r, squash=(1.3, 0.5, 1), detail=1)


def rot_pad(m, tiles):
    pad(m, tiles, mat="bog_dark", edge="rot_dark")


def spikes(m, x0, z0, x1, z1, n=5, h=0.4):
    """A row of sharpened stakes, leaning out."""
    for i in range(n):
        t = i / (n - 1)
        x, z = x0 + (x1 - x0) * t, z0 + (z1 - z0) * t
        hh = h * (0.8 + 0.2 * ((i * 7) % 3) / 2)
        m.cyl("darkwood", (x, PAD, z), 0.05, hh, n=8, rot=(12, 0, 0), bevel=0.0)
        m.cone("bone", (x, PAD + hh * 0.98, z + hh * 0.2), 0.05, 0.12, n=8, rot=(12, 0, 0))


def broken_wheel(m, at, wood="rot_dark", missing=(2, 5)):
    """A mill wheel: segment rims, spokes and paddles, with some paddles gone."""
    with m.at(*at):
        m.cyl("darkwood", (-0.3, 0, 0), 0.06, 0.4, n=10, rot=(0, 0, 90), bevel=0.015)
        for side in (-0.08, 0.08):
            for i in range(16):
                if i in (5, 6) and side > 0:
                    continue
                a = (i + 0.5) / 16 * 2 * math.pi
                m.box(wood, (side, math.sin(a) * 0.42, math.cos(a) * 0.42), (0.06, 0.08, 0.18),
                      rot=(90 - math.degrees(a), 0, 0), bevel=0.015)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box("darkwood", (0, math.sin(a) * 0.22, math.cos(a) * 0.22), (0.06, 0.06, 0.44),
                  rot=(-math.degrees(a), 0, 0), bevel=0.015)
            if i not in missing:
                m.box(wood, (0, math.sin(a) * 0.44, math.cos(a) * 0.44), (0.24, 0.07, 0.13),
                      rot=(-math.degrees(a), 0, 0), bevel=0.02)


# ---------------------------------------------------------------------------------------------


def den():
    """A rock mound with a cave mouth that glows inside, bones at the door, fog and fungus."""
    m = Model("den")
    rot_pad(m, 2)
    for i, (x, z, r, sq) in enumerate([(0, -0.22, 0.72, 0.9), (-0.52, 0.18, 0.4, 0.8), (0.55, 0.12, 0.38, 0.8),
                                       (0.32, -0.55, 0.36, 0.9)]):
        m.rock("rock_dark" if i % 2 else "rock", (x, PAD + r * sq * 0.5, z), r, squash=(1, sq, 1), seed=100 + i)
    m.ball("black", (0.05, PAD + 0.24, 0.4), 0.3, squash=(1, 0.85, 0.5))
    m.ball("blight", (0.05, PAD + 0.2, 0.36), 0.13, squash=(1, 0.6, 0.4), detail=1)
    for i in range(3):
        m.cone("bone", (-0.12 + i * 0.12, PAD + 0.46, 0.5), 0.045, 0.12, n=6, rot=(180, 0, 0))
    bones(m, -0.4, 0.66, seed=1)
    bones(m, 0.5, 0.62, seed=2)
    fungus(m, -0.55, PAD + 0.45, 0.1, seed=3)
    fungus(m, 0.3, PAD + 0.66, -0.3, seed=4)
    fog(m, 0.1, 0.66, 0.3, seed=5)
    crystal(m, 0.64, PAD, -0.6, seed=6)
    m.join()
    return m


def rocks():
    m = Model("rocks")
    for i, (x, z, r) in enumerate([(0, 0, 0.32), (0.24, 0.2, 0.2), (-0.22, 0.18, 0.18)]):
        m.rock("rock" if i else "rock_dark", (x, r * 0.5, z), r, squash=(1, 0.8, 1), seed=110 + i)
    crystal(m, -0.15, 0.1, -0.2, s=0.8, seed=111)
    fungus(m, 0.22, 0.3, 0.18, s=0.8, seed=112)
    m.join()
    return m


def hut():
    """A rotten shack: dark plank walls, a sagging patched thatch, fungus on the roof."""
    m = Model("hut")
    rot_pad(m, 2)
    w, d = 1.15, 0.92
    plank_walls(m, w, d, PAD, EAVE - PAD, wood="rot_dark", dark="black")
    m.prism("rot_dark", (0, EAVE, 0), w - 0.02, d, 0.5, rot=(0, 0, 5), bevel=0.0)
    thatch_roof(m, (0, EAVE, 0), w, d, 0.56, mat="bog", edge="bog_dark")
    for x, z in [(-0.25, 0.3), (0.3, -0.22)]:
        m.box("rot", (x, EAVE + 0.3, z), (0.32, 0.06, 0.26), rot=(-30 if z > 0 else 30, 20, 0), bevel=0.015)
    door(m, -0.22, PAD, d / 2 + 0.03, wood="rot_dark", frame="black", h=0.4, step=False)
    m.box("blight", (0.26, 0.48, d / 2 + 0.02), (0.18, 0.15, 0.04), bevel=0.01)
    m.box("black", (0.26, 0.48, d / 2 + 0.05), (0.06, 0.18, 0.03), rot=(0, 0, 12), bevel=0.0)
    fungus(m, 0.2, EAVE + 0.3, 0.22, seed=120)
    fungus(m, -0.62, PAD, 0.5, seed=121)
    banner(m, w / 2 + 0.03, 0.72, 0.0, facing="x", cloth="rot", trim="bone", h=0.34, w=0.18)
    bones(m, 0.45, 0.7, seed=122)
    with m.at(0, PAD, 0):
        barrel(m, -0.72, -0.45, wood="rot_dark")
    m.join()
    return m


def tent():
    """A rot-cloth tent on crooked poles, with bones and a smouldering fire."""
    m = Model("tent")
    rot_pad(m, 2)
    m.prism("rot", (0, PAD, -0.1), 1.25, 1.05, 0.95, rot=(0, 0, 3), bevel=0.035)
    m.box("rot_light", (0, PAD + 0.48, -0.1), (1.28, 0.08, 0.08), rot=(0, 0, 3), bevel=0.02)
    for x in (-0.64, 0.64):
        m.cyl("darkwood", (x, PAD, -0.1), 0.04, 1.12, n=8, rot=(0, 0, x * 6), bevel=0.0)
    m.cyl("darkwood", (-0.7, PAD + 1.05, -0.1), 0.04, 1.4, n=8, rot=(0, 0, 90), bevel=0.0)
    m.prism("black", (0.0, PAD, 0.24), 0.4, 0.3, 0.44, rot=(0, 90, 0), bevel=0.0)
    with m.at(0.56, PAD, 0.6):
        for i in range(5):
            a = i / 5 * 2 * math.pi
            m.rock("rock_dark", (math.cos(a) * 0.13, 0.04, math.sin(a) * 0.13), 0.06, seed=130 + i)
        m.ball("blight", (0, 0.06, 0), 0.08, squash=(1, 1.4, 1), detail=1)
    bones(m, -0.55, 0.6, seed=131)
    fog(m, -0.35, -0.62, 0.24, seed=132)
    m.join()
    return m


def bigtent():
    """The chief's round tent: striped rot cloth, a skull totem and a blight crystal."""
    m = Model("bigtent")
    rot_pad(m, 2)
    m.cyl("rot", (0, PAD, 0), 0.72, 0.5, n=16, bevel=0.035)
    for i in range(8):
        a = i / 8 * 2 * math.pi
        m.box("rot_light", (math.cos(a) * 0.72, PAD + 0.25, math.sin(a) * 0.72), (0.12, 0.5, 0.05),
              rot=(0, -math.degrees(a) + 90, 0), bevel=0.01)
    m.cone("rot_dark", (0, PAD + 0.5, 0), 0.84, 0.8, n=16)
    flag(m, 0, 0, PAD + 1.22, 0.32, cloth="rot", trim="bone")
    m.prism("black", (0, PAD, 0.6), 0.42, 0.32, 0.44, rot=(0, 90, 0), bevel=0.0)
    with m.at(0.68, PAD, 0.62):
        m.cyl("darkwood", (0, 0, 0), 0.05, 0.74, n=8, rot=(4, 0, -5), bevel=0.0)
        m.ball("bone", (0, 0.78, 0), 0.1, squash=(1, 0.9, 1.1), detail=1)
        for side in (-1, 1):
            m.ball("blight", (side * 0.035, 0.79, 0.085), 0.025, detail=1)
        m.box("bone", (0, 0.58, 0), (0.32, 0.06, 0.06), bevel=0.015)
    crystal(m, -0.66, PAD, 0.58, seed=140)
    for i in range(3):
        x = -0.72 + i * 0.12
        m.cyl("darkwood", (x, PAD, -0.62), 0.03, 0.66, n=6, rot=(0, 0, -10 + i * 10), bevel=0.0)
        m.cone("steel", (x - 0.11 * (i - 1) * 0.17 * 6, PAD + 0.65, -0.62), 0.04, 0.12, n=6, rot=(0, 0, -10 + i * 10))
    fungus(m, 0.64, PAD, -0.42, seed=141)
    m.join()
    return m


def watchtower():
    """A rickety lookout on four leaning legs with a spiked roof and fungus on the legs."""
    m = Model("watchtower")
    rot_pad(m, 1)
    top = 0.95
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box("rot_dark", (sx * 0.27, (top + PAD) / 2, sz * 0.27), (0.08, top - PAD, 0.08),
                  rot=(sz * -4, 0, sx * 4), bevel=0.02)
    m.box("darkwood", (0, 0.4, 0.29), (0.6, 0.06, 0.06), rot=(0, 0, 25), bevel=0.015)
    m.box("darkwood", (0.29, 0.4, 0), (0.06, 0.06, 0.6), rot=(-25, 0, 0), bevel=0.015)
    m.box("rot_dark", (0, top, 0), (0.74, 0.08, 0.74), rot=(0, 0, 3), bevel=0.025)
    m.box("darkwood", (0.35, top + 0.14, 0), (0.06, 0.22, 0.72), bevel=0.015)
    m.box("darkwood", (0, top + 0.14, 0.35), (0.72, 0.22, 0.06), bevel=0.015)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box("darkwood", (sx * 0.33, top + 0.2, sz * 0.33), (0.06, 0.36, 0.06), bevel=0.015)
    m.ball("blight", (0, top + 0.16, 0), 0.08, detail=1)
    m.cyl("rot_dark", (0, top + 0.36, 0), 0.48, 0.05, n=6, rot=(0, 0, -4), bevel=0.015)
    m.cone("rot", (0, top + 0.38, 0), 0.48, 0.3, n=6, rot=(0, 0, -4))
    m.cone("bone", (0.02, top + 0.66, 0), 0.05, 0.16, n=6)
    fungus(m, -0.27, 0.3, 0.3, s=0.8, seed=150)
    m.join()
    return m


def storehouse():
    """A plank storehouse under a rot roof and a sagging awning, with crates and barrels outside."""
    m = Model("storehouse")
    rot_pad(m, 2)
    w, d = 1.1, 0.9
    with m.at(-0.15, 0, -0.22):
        plank_walls(m, w, d, PAD, EAVE - PAD, wood="rot_dark", dark="black")
        m.prism("darkwood", (0, EAVE, 0), w - 0.02, d, 0.5, bevel=0.0)
        tile_roof(m, (0, EAVE, 0), w, d, 0.56, kind="rot")
        door(m, 0.2, PAD, d / 2 + 0.03, w=0.34, h=0.46, wood="rot_dark", frame="black", step=False)
    m.box("rot_light", (-0.15, 0.66, 0.42), (0.92, 0.06, 0.36), rot=(-20, 0, 2), bevel=0.015)
    for x in (-0.56, 0.26):
        m.cyl("darkwood", (x, PAD, 0.58), 0.035, 0.56, n=6, bevel=0.0)
    with m.at(0, PAD, 0):
        for x, z, y, r in [(-0.6, 0.62, 0, 10), (-0.36, 0.66, 0, -15), (-0.48, 0.62, 0.22, 30)]:
            crate(m, x, z, y=y, rot=r)
        barrel(m, 0.62, 0.62, wood="rot_dark")
        barrel(m, 0.7, 0.34, wood="rot_dark")
    fungus(m, -0.7, PAD, -0.5, seed=160)
    fog(m, 0.5, -0.62, 0.24, seed=161)
    m.join()
    return m


def stonetower():
    """A dark stone tower with a rot cap, bone spikes and a window that glows magenta."""
    m = Model("stonetower")
    rot_pad(m, 1)
    round_tower(m, 0, 0, 0.3, 1.02, base=PAD, wall="rock_dark", band="rot_dark", cap="rot", cap_h=0.44, glass="blight")
    for i in range(4):
        a = i / 4 * 2 * math.pi + 0.4
        m.cone("bone", (math.cos(a) * 0.38, PAD + 0.98, math.sin(a) * 0.38), 0.05, 0.18, n=6,
               rot=(0, -math.degrees(a), -70))
    door(m, 0.0, PAD + 0.1, 0.29, w=0.18, h=0.3, wood="rot_dark", frame="black", step=False)
    fungus(m, 0.28, PAD + 0.3, 0.24, s=0.8, seed=171)
    banner(m, 0.0, 0.92, 0.32, cloth="rot", trim="bone", h=0.3, w=0.16)
    m.join()
    return m


def mill():
    """The old mill on the river, taken: dark thatch, a broken wheel, fungus and a rot banner."""
    m = Model("mill")
    rot_pad(m, 2)
    w, d = 1.0, 1.0
    with m.at(-0.32, 0, 0):
        stone_walls(m, w, d, PAD, 0.26, mats=DARK_STONE)
        plank_walls(m, w, d, PAD + 0.26, EAVE - PAD - 0.26, wood="rot_dark", dark="black")
        m.prism("rot_dark", (0, EAVE, 0), w - 0.02, d, 0.54, bevel=0.0)
        thatch_roof(m, (0, EAVE, 0), w, d, 0.58, mat="bog", edge="bog_dark")
        door(m, -0.15, PAD, d / 2 + 0.03, h=0.4, wood="rot_dark", frame="black", step=False)
        banner(m, 0.22, 0.74, d / 2 + 0.04, cloth="rot", trim="bone", h=0.36)
        fungus(m, 0.3, EAVE + 0.32, 0.26, seed=181)
    with m.at(0.62, PAD, 0):
        m.box("rock_dark", (0, 0.07, 0), (0.5, 0.14, 1.82), bevel=0.03)
        m.box("bog", (0, 0.12, 0), (0.36, 0.04, 1.82), bevel=0.0)
    broken_wheel(m, (0.62, 0.62, 0.0))
    fog(m, 0.62, 0.66, 0.28, seed=182)
    crystal(m, -0.7, PAD, 0.68, s=0.8, seed=183)
    m.join()
    return m


def fordtower():
    """A square gate tower guarding the ford: dark stone, battlements, a rot roof and banners."""
    m = Model("fordtower")
    rot_pad(m, 2)
    for z in (-0.6, 0.6):
        m.box("water", (0.66, PAD + 0.01, z), (0.5, 0.03, 0.48), bevel=0.0)
    s = 1.2
    stone_walls(m, s, s, PAD, 1.08, seed=190, mats=DARK_STONE, course=0.17, size=0.3)
    merlons(m, 0, 0, PAD + 1.08, s, s, size=0.16, mat="rock_dark")
    m.box("rock_dark", (0, PAD + 1.1, 0), (s - 0.2, 0.06, s - 0.2), bevel=0.0)
    m.box("rot_dark", (0, PAD + 1.22, 0), (0.56, 0.24, 0.56), bevel=0.04)
    m.pyramid("rot", (0, PAD + 1.34, 0), 0.76, 0.76, 0.18)
    flag(m, 0, 0, PAD + 1.5, 0.22, cloth="rot", trim="bone")
    m.box("black", (0, PAD + 0.32, s / 2 + 0.01), (0.46, 0.64, 0.06), bevel=0.0)
    m.cyl("black", (0, PAD + 0.64, s / 2 - 0.02), 0.23, 0.06, n=12, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.12, 0.12):
        m.box("iron", (x, PAD + 0.36, s / 2 + 0.05), (0.05, 0.64, 0.04), bevel=0.01)
    for x in (-0.4, 0.4):
        banner(m, x, 1.0, s / 2 + 0.04, cloth="rot", trim="bone", h=0.5, w=0.2)
    banner(m, s / 2 + 0.04, 1.0, 0.0, facing="x", cloth="rot", trim="bone", h=0.5, w=0.22)
    crystal(m, -0.72, PAD, 0.72, seed=191)
    fungus(m, 0.5, PAD + 1.08, 0.5, s=0.8, seed=192)
    m.join()
    return m


def keep():
    """A captured keep: a dark stone block, four squat towers, a rot roof and spikes at the gate."""
    m = Model("keep")
    rot_pad(m, 3)
    w = 1.8
    stone_walls(m, w, w, PAD, 0.92, seed=200, mats=DARK_STONE, course=0.17, size=0.32)
    merlons(m, 0, 0, PAD + 0.92, w, w, size=0.17, mat="rock_dark")
    stone_walls(m, 1.0, 1.0, PAD + 0.92, 0.32, seed=201, mats=DARK_STONE)
    m.pyramid("rot", (0, PAD + 1.24, 0), 1.2, 1.2, 0.3)
    for sx in (-1, 1):
        for sz in (-1, 1):
            round_tower(m, sx * w / 2, sz * w / 2, 0.32, 1.02, base=PAD, wall="rock_dark", band="rot_dark", cap="rot",
                        cap_h=0.44, glass="blight")
    m.box("black", (0, PAD + 0.32, w / 2 + 0.01), (0.56, 0.64, 0.06), bevel=0.0)
    m.cyl("black", (0, PAD + 0.64, w / 2 - 0.02), 0.28, 0.06, n=12, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.14, 0.0, 0.14):
        m.box("iron", (x, PAD + 0.36, w / 2 + 0.05), (0.05, 0.64, 0.04), bevel=0.01)
    for x in (-0.5, 0.5):
        banner(m, x, 0.9, w / 2 + 0.04, cloth="rot", trim="bone", h=0.52, w=0.24)
    banner(m, w / 2 + 0.04, 0.9, 0.0, facing="x", cloth="rot", trim="bone", h=0.52, w=0.24)
    spikes(m, -1.2, 1.25, 1.2, 1.25, n=7, h=0.36)
    crystal(m, 1.25, PAD, -0.9, s=1.2, seed=202)
    fungus(m, -0.6, PAD + 0.92, 0.7, seed=204)
    fog(m, 1.0, 1.1, 0.3, seed=205)
    m.join()
    return m


def chapel():
    """The abbey, taken: a stone church with a bell tower, a rose window glowing magenta, fungus on the roof."""
    m = Model("chapel")
    rot_pad(m, 3)
    with m.at(0.15, 0, 0.12):
        w, d = 1.2, 2.0
        stone_walls(m, w, d, PAD, EAVE - PAD, seed=210, mats=("stone", "rock"), course=0.17, size=0.3)
        m.prism("stone", (0, EAVE, 0), d - 0.02, w, 0.6, rot=(0, 90, 0), bevel=0.0)
        m.prism("rot", (0, EAVE, 0), d + 0.24, w, 0.64, rot=(0, 90, 0), overhang=0.13, thick=0.11, bevel=0.04)
        for z in (-0.55, 0.0, 0.55):
            arch_window(m, w / 2 + 0.01, 0.46, z, facing="x", glass="blight", frame="rock_dark", h=0.38)
        m.cyl("rock_dark", (0, 1.1, d / 2 - 0.02), 0.2, 0.07, n=14, rot=(90, 0, 0), bevel=0.015)
        m.cyl("blight", (0, 1.1, d / 2 + 0.01), 0.14, 0.06, n=14, rot=(90, 0, 0), bevel=0.0)
        door(m, 0, PAD, d / 2 + 0.03, w=0.32, h=0.5, wood="rot_dark", frame="rock_dark", step=False)
        fungus(m, 0.34, EAVE + 0.34, 0.3, seed=211)
        fungus(m, -0.2, EAVE + 0.44, -0.5, seed=212)
    # Bell tower at the back corner.
    with m.at(-0.82, 0, -0.85):
        stone_walls(m, 0.66, 0.66, PAD, 1.07, mats=("stone", "rock"), course=0.17, size=0.28)
        m.box("black", (0.34, 0.95, 0), (0.05, 0.26, 0.22), bevel=0.0)
        m.ball("brass", (0.3, 0.92, 0), 0.09, squash=(1, 1.2, 1), detail=1)
        m.pyramid("rot", (0, PAD + 1.07, 0), 0.82, 0.82, 0.45)
        m.cone("bone", (0, PAD + 1.5, 0), 0.05, 0.22, n=6)
    for i, x in enumerate((1.0, 1.2)):
        m.box("rock", (x, PAD + 0.24, 1.1 - i * 0.4), (0.18, 0.48, 0.1), rot=(0, 0, 6 - i * 12), bevel=0.035)
        m.box("rock", (x, PAD + 0.5, 1.1 - i * 0.4), (0.26, 0.08, 0.12), rot=(0, 0, 6 - i * 12), bevel=0.025)
    crystal(m, 1.05, PAD, -0.95, seed=214)
    fog(m, -0.95, 0.95, 0.34, seed=215)
    bones(m, 0.75, 1.25, seed=216)
    m.join()
    return m


def castle():
    """The Blight King's seat: a dark curtain wall, a central keep, four towers and crystals everywhere."""
    m = Model("castle")
    pad(m, 3, mat="rot_dark", edge="black")
    w = 2.25
    stone_walls(m, w, w, PAD, 0.68, seed=220, mats=DARK_STONE, course=0.17, size=0.34)
    merlons(m, 0, 0, PAD + 0.68, w, w, size=0.17, mat="rock_dark")
    stone_walls(m, 1.2, 1.2, PAD + 0.68, 0.5, seed=221, mats=DARK_STONE, course=0.17, size=0.3)
    merlons(m, 0, 0, PAD + 1.18, 1.2, 1.2, size=0.15, mat="rock_dark")
    m.pyramid("rot", (0, PAD + 1.18, 0), 0.86, 0.86, 0.32)
    for sx in (-1, 1):
        for sz in (-1, 1):
            round_tower(m, sx * w / 2, sz * w / 2, 0.36, 1.0, base=PAD, wall="rock_dark", band="rot_dark", cap="rot",
                        cap_h=0.44, glass="blight")
    m.box("black", (0, PAD + 0.3, w / 2 + 0.01), (0.56, 0.6, 0.06), bevel=0.0)
    m.cyl("black", (0, PAD + 0.6, w / 2 - 0.02), 0.28, 0.06, n=12, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.14, 0.0, 0.14):
        m.box("iron", (x, PAD + 0.32, w / 2 + 0.05), (0.05, 0.6, 0.04), bevel=0.01)
    for x in (-0.6, 0.6):
        banner(m, x, 0.72, w / 2 + 0.04, cloth="rot", trim="blight", h=0.44, w=0.26)
    banner(m, w / 2 + 0.04, 0.72, 0.0, facing="x", cloth="rot", trim="blight", h=0.44, w=0.26)
    for x, z in [(0.75, 1.3), (-0.75, 1.3), (1.3, -0.35)]:
        crystal(m, x, PAD, z, s=1.2, seed=int(x * 10 + z))
    for x, z in [(0.45, 0.45), (-0.4, 0.5)]:
        crystal(m, x, PAD + 0.68, z * 1.9, s=0.8, seed=int(x * 7 + 3))
    fog(m, -1.15, 1.2, 0.32, seed=224)
    m.join()
    return m


def rubble(size):
    """What is left when anything falls: broken stone, snapped beams and dust, sized to the tiles."""
    rnd = random.Random(300 + size)
    m = Model(f"rubble_{size}")
    s = size * 0.85
    m.box("dirt_dark", (0, 0.02, 0), (s, 0.04, s), bevel=0.02)
    for i in range(5 * size * size):
        x, z = rnd.uniform(-s / 2.4, s / 2.4), rnd.uniform(-s / 2.4, s / 2.4)
        r = rnd.uniform(0.07, 0.14) * (1 + size * 0.15)
        m.rock(rnd.choice(["stone", "stone_dark", "rock"]), (x, r * 0.4, z), r, squash=(1, 0.6, 1), seed=i)
    for i in range(2 * size):
        x, z = rnd.uniform(-s / 3, s / 3), rnd.uniform(-s / 3, s / 3)
        m.box("darkwood", (x, 0.08, z), (0.08, 0.08, rnd.uniform(0.3, 0.5) * size ** 0.5),
              rot=(rnd.uniform(-20, 20), rnd.uniform(0, 180), 0), bevel=0.015)
    m.join()
    return m


def nest():
    """The Mire Mother's nest: a mound of bog and rock wrapped in pale web, egg sacs heaped round a
    glowing mouth, bones at the door and fog over it."""
    m = Model("nest")
    rot_pad(m, 3)
    for i, (x, z, r, sq) in enumerate([(-0.75, -0.55, 0.45, 0.8), (0.8, -0.5, 0.42, 0.8), (-0.85, 0.45, 0.36, 0.7),
                                       (0.85, 0.5, 0.34, 0.7)]):
        m.rock("rock_dark" if i % 2 else "rock", (x, PAD + r * sq * 0.5, z), r, squash=(1, sq, 1), seed=200 + i)
    m.ball("bog_dark", (0, PAD + 0.32, -0.15), 0.95, squash=(1.05, 0.62, 0.95))
    m.ball("bog", (0, PAD + 0.62, -0.2), 0.62, squash=(1, 0.75, 1))
    # Web strands over the mound, thick enough for the ink.
    for k in range(6):
        a = k / 6 * math.pi
        m.box("marble", (math.cos(a) * 0.45, PAD + 0.78, -0.2 + math.sin(a) * 0.3), (0.06, 0.06, 1.3),
              rot=(0, math.degrees(a), 18 * (1 if k % 2 else -1)), bevel=0.02)
    m.ball("black", (0, PAD + 0.28, 0.68), 0.36, squash=(1, 0.7, 0.45))
    m.ball("blight", (0, PAD + 0.24, 0.66), 0.17, squash=(1, 0.6, 0.4), detail=1)
    for x, z, r in ((-0.55, 0.85, 0.12), (-0.38, 0.95, 0.1), (0.5, 0.85, 0.12), (0.66, 0.72, 0.1), (0.36, 0.98, 0.09)):
        m.ball("marble", (x, PAD + r * 0.8, z), r, squash=(1, 0.85, 1))
    for i in range(3):
        m.cone("bone", (-0.14 + i * 0.14, PAD + 0.5, 0.8), 0.05, 0.14, n=6, rot=(180, 0, 0))
    bones(m, -0.95, 0.95, seed=11)
    bones(m, 1.0, 0.95, seed=12)
    fungus(m, -0.6, PAD + 0.55, -0.6, seed=13)
    fog(m, 0.2, 0.9, 0.35, seed=14)
    crystal(m, 1.0, PAD, -1.0, seed=15)
    m.join()
    return m
