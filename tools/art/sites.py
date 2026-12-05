"""Places the rot has taken: campaign sites and the rubble left when anything falls.

Every taken place shows the same signs: violet rot cloth, dark weathered wood, pink-capped fungus
on walls and roofs, magenta blight crystals that glow, bones, and low banks of fog.
"""
import math
import random

from kit import Model
from parts import (arch_window, banner, barrel, crate, door, flag, merlons, plank_walls, roof, round_tower,
                   stone_walls, thatch_roof)

DARK_STONE = ("rock", "rock_dark")


def fungus(m, x, y, z, s=1.0, seed=0):
    """A cluster of two or three pink caps on pale stalks."""
    rnd = random.Random(seed)
    for i in range(rnd.choice((2, 3))):
        ox, oz = rnd.uniform(-0.06, 0.06) * s, rnd.uniform(-0.06, 0.06) * s
        h = rnd.uniform(0.05, 0.1) * s
        r = rnd.uniform(0.04, 0.07) * s
        m.cyl("fungus_spot", (x + ox, y, z + oz), r * 0.3, h, n=6, bevel=0.0)
        m.ball("fungus", (x + ox, y + h, z + oz), r, squash=(1, 0.55, 1), detail=1)


def crystal(m, x, y, z, s=1.0, seed=0):
    """A spray of glowing blight crystals."""
    rnd = random.Random(seed)
    m.rock("rot_dark", (x, y + 0.04 * s, z), 0.09 * s, squash=(1.2, 0.5, 1.2), seed=seed)
    for i in range(3):
        a = rnd.uniform(0, 360)
        tilt = rnd.uniform(5, 30)
        m.cone("blight", (x + rnd.uniform(-0.04, 0.04) * s, y, z + rnd.uniform(-0.04, 0.04) * s),
               rnd.uniform(0.04, 0.06) * s, rnd.uniform(0.2, 0.34) * s, n=5, rot=(tilt, a, 0))


def bones(m, x, z, seed=0):
    rnd = random.Random(seed)
    m.ball("bone", (x, 0.06, z), 0.06, squash=(1, 0.9, 1.1))
    m.ball("eye", (x + 0.02, 0.07, z + 0.05), 0.015)
    m.ball("eye", (x - 0.02, 0.07, z + 0.05), 0.015)
    for i in range(2):
        m.cyl("bone", (x + rnd.uniform(-0.12, 0.12), 0.02, z + rnd.uniform(-0.1, 0.1)), 0.015, 0.18, n=5,
              rot=(90, rnd.uniform(0, 180), 0), bevel=0.0)


def fog(m, x, z, r=0.3, seed=0):
    """A low, lumpy bank of fog lying on the ground."""
    rnd = random.Random(seed)
    for i in range(4):
        m.ball("fog" if i % 2 else "fog_dark", (x + rnd.uniform(-r, r) * 0.6, 0.06 + i * 0.03, z + rnd.uniform(-r, r) * 0.6),
               rnd.uniform(0.35, 0.6) * r, squash=(1.3, 0.5, 1), detail=1)


def ground_patch(m, size, mat="bog_dark"):
    m.box(mat, (0, 0.015, 0), (size, 0.03, size), bevel=0.02)


def spikes(m, x0, z0, x1, z1, n=5, h=0.4):
    """A row of sharpened stakes."""
    for i in range(n):
        t = i / (n - 1)
        x, z = x0 + (x1 - x0) * t, z0 + (z1 - z0) * t
        hh = h * (0.8 + 0.2 * ((i * 7) % 3) / 2)
        m.cyl("darkwood", (x, 0, z), 0.045, hh, n=6, bevel=0.0)
        m.cone("bone", (x, hh, z), 0.045, 0.1, n=6)


# ---------------------------------------------------------------------------------------------


def den():
    """A rock mound with a cave mouth that glows inside, bones at the door, fog and fungus."""
    m = Model("den")
    ground_patch(m, 1.8)
    for i, (x, z, r, sq) in enumerate([(0, -0.2, 0.75, 0.75), (-0.5, 0.2, 0.42, 0.7), (0.55, 0.15, 0.4, 0.7),
                                       (0.3, -0.55, 0.38, 0.8)]):
        m.rock("rock_dark" if i % 2 else "rock", (x, r * sq * 0.55, z), r, squash=(1, sq, 1), seed=100 + i)
    m.ball("black", (0.05, 0.22, 0.42), 0.28, squash=(1, 0.85, 0.5))
    m.ball("blight", (0.05, 0.18, 0.36), 0.12, squash=(1, 0.6, 0.4))
    for i in range(3):
        m.cone("bone", (-0.12 + i * 0.12, 0.42, 0.5), 0.03, 0.1, n=5, rot=(180, 0, 0))
    bones(m, -0.35, 0.65, seed=1)
    bones(m, 0.45, 0.6, seed=2)
    fungus(m, -0.55, 0.45, 0.1, seed=3)
    fungus(m, 0.3, 0.62, -0.3, seed=4)
    fog(m, 0.1, 0.65, 0.32, seed=5)
    crystal(m, 0.6, 0, -0.55, seed=6)
    m.join()
    return m


def rocks():
    m = Model("rocks")
    for i, (x, z, r) in enumerate([(0, 0, 0.32), (0.25, 0.2, 0.2), (-0.22, 0.18, 0.18)]):
        m.rock("rock" if i else "rock_dark", (x, r * 0.5, z), r, squash=(1, 0.8, 1), seed=110 + i)
    crystal(m, -0.15, 0.1, -0.2, s=0.8, seed=111)
    fungus(m, 0.22, 0.32, 0.18, s=0.7, seed=112)
    m.join()
    return m


def hut():
    """A rotten shack: leaning dark planks, a sagging patched thatch, fungus on the roof."""
    m = Model("hut")
    ground_patch(m, 1.6)
    plank_walls(m, 1.1, 0.9, 0.0, 0.55, wood="rot_dark", dark="black")
    m.prism("rot_dark", (0, 0.55, 0), 1.08, 0.9, 0.45, bevel=0.0)
    thatch_roof(m, (0, 0.55, 0), 1.1, 0.9, 0.5, mat="bog", edge="bog_dark")
    for x, z in [(-0.25, 0.3), (0.3, -0.2)]:
        m.box("rot", (x, 0.82, z), (0.3, 0.03, 0.25), rot=(-28 if z > 0 else 28, 20, 0), bevel=0.01)
    door(m, -0.2, 0.0, 0.46, wood="rot_dark", frame="black", h=0.38)
    m.box("blight", (0.25, 0.3, 0.46), (0.14, 0.12, 0.02), bevel=0.0)
    m.box("black", (0.25, 0.3, 0.47), (0.02, 0.14, 0.02), bevel=0.0)
    fungus(m, 0.2, 0.85, 0.2, seed=120)
    fungus(m, -0.56, 0.1, 0.4, seed=121)
    banner(m, 0.57, 0.5, 0.0, facing="x", cloth="rot", trim="bone", h=0.34, w=0.16)
    bones(m, 0.4, 0.68, seed=122)
    barrel(m, -0.65, -0.4, wood="rot_dark")
    m.join()
    return m


def tent():
    """A rot-cloth tent on crooked poles, with bones and a smouldering fire."""
    m = Model("tent")
    ground_patch(m, 1.6)
    m.prism("rot", (0, 0, 0), 1.2, 1.0, 0.75, bevel=0.03)
    m.box("rot_light", (0, 0.38, 0.0), (1.22, 0.06, 0.04), rot=(0, 0, 0), bevel=0.0)
    for x in (-0.62, 0.62):
        m.cyl("darkwood", (x, 0, 0), 0.03, 0.9, n=6, bevel=0.0)
    m.cyl("darkwood", (-0.65, 0.84, 0), 0.025, 1.3, n=6, rot=(0, 0, 90), bevel=0.0)
    m.prism("black", (0.0, 0, 0.3), 0.36, 0.25, 0.35, rot=(0, 90, 0), bevel=0.0)
    for z in (-0.45, 0.45):
        for x in (-0.5, 0.5):
            m.cyl("darkwood", (x, 0, z * 1.25), 0.02, 0.12, n=5, bevel=0.0)
    with m.at(0.55, 0, 0.6):
        for i in range(5):
            a = i / 5 * 2 * math.pi
            m.rock("rock_dark", (math.cos(a) * 0.12, 0.03, math.sin(a) * 0.12), 0.05, seed=130 + i)
        m.ball("blight", (0, 0.05, 0), 0.07, squash=(1, 1.4, 1))
    bones(m, -0.55, 0.55, seed=131)
    fog(m, -0.3, -0.55, 0.25, seed=132)
    m.join()
    return m


def bigtent():
    """The chief's round tent: striped rot cloth, a skull totem and a blight crystal."""
    m = Model("bigtent")
    ground_patch(m, 1.8)
    m.cyl("rot", (0, 0, 0), 0.8, 0.45, n=16, bevel=0.03)
    for i in range(8):
        a = i / 8 * 2 * math.pi
        m.box("rot_light", (math.cos(a) * 0.8, 0.23, math.sin(a) * 0.8), (0.1, 0.46, 0.04),
              rot=(0, -math.degrees(a) + 90, 0), bevel=0.0)
    m.cone("rot_dark", (0, 0.45, 0), 0.9, 0.85, n=16)
    m.cyl("darkwood", (0, 1.2, 0), 0.03, 0.35, n=6, bevel=0.0)
    flag(m, 0, 0, 1.3, 0.3, cloth="rot", trim="bone")
    m.prism("black", (0, 0, 0.66), 0.4, 0.3, 0.4, rot=(0, 90, 0), bevel=0.0)
    with m.at(0.65, 0, 0.6):
        m.cyl("darkwood", (0, 0, 0), 0.04, 0.7, n=6, bevel=0.0)
        m.ball("bone", (0, 0.72, 0), 0.09, squash=(1, 0.9, 1.1))
        m.ball("blight", (0.03, 0.73, 0.07), 0.018)
        m.ball("blight", (-0.03, 0.73, 0.07), 0.018)
        m.box("bone", (0, 0.55, 0), (0.3, 0.03, 0.03), bevel=0.006)
    crystal(m, -0.65, 0, 0.55, seed=140)
    for i in range(3):
        m.cyl("darkwood", (-0.7 + i * 0.08, 0, -0.6), 0.015, 0.6, n=5, rot=(0, 0, -10 + i * 10), bevel=0.0)
        m.cone("steel", (-0.7 + i * 0.08 - 0.1 * (i - 1) * 0.17, 0.6, -0.6), 0.025, 0.1, n=5)
    fungus(m, 0.62, 0.0, -0.4, seed=141)
    m.join()
    return m


def watchtower():
    """A rickety lookout on four legs with a spiked roof, a rot flag and fungus on the legs."""
    m = Model("watchtower")
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.box("rot_dark", (sx * 0.28, 0.6, sz * 0.28), (0.07, 1.2, 0.07), rot=(sz * -4, 0, sx * 4), bevel=0.015)
    for y in (0.35, 0.8):
        m.box("darkwood", (0, y, 0.3), (0.6, 0.04, 0.04), rot=(0, 0, 25 if y < 0.5 else -25), bevel=0.008)
        m.box("darkwood", (0.3, y, 0), (0.04, 0.04, 0.6), rot=(25 if y < 0.5 else -25, 0, 0), bevel=0.008)
    m.box("rot_dark", (0, 1.22, 0), (0.78, 0.06, 0.78), bevel=0.02)
    for sx in (-1, 1):
        m.box("darkwood", (sx * 0.37, 1.38, 0), (0.04, 0.26, 0.76), bevel=0.01)
        m.box("darkwood", (0, 1.38, sx * 0.37), (0.76, 0.26, 0.04), bevel=0.01)
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.cyl("darkwood", (sx * 0.35, 1.25, sz * 0.35), 0.025, 0.45, n=5, bevel=0.0)
    m.cyl("thatch_dark", (0, 1.7, 0), 0.5, 0.04, n=6, bevel=0.0)
    m.cone("thatch_dark", (0, 1.72, 0), 0.5, 0.42, n=6)
    m.cone("bone", (0, 2.1, 0), 0.04, 0.16, n=5)
    m.ball("blight", (0, 1.45, 0), 0.07)
    flag(m, 0.32, -0.32, 1.25, 1.1, cloth="rot", trim="bone")
    fungus(m, -0.28, 0.25, 0.32, s=0.8, seed=150)
    m.join()
    return m


def storehouse():
    """A plank storehouse under a rot-cloth awning, with crates and barrels piled outside."""
    m = Model("storehouse")
    ground_patch(m, 1.7)
    with m.at(-0.15, 0, -0.2):
        plank_walls(m, 1.1, 0.9, 0.0, 0.6, wood="rot_dark", dark="black")
        m.prism("darkwood", (0, 0.6, 0), 1.08, 0.9, 0.4, bevel=0.0)
        roof(m, "rot", (0, 0.6, 0), 1.1, 0.9, 0.45)
        door(m, 0.2, 0.0, 0.46, w=0.34, h=0.45, wood="rot_dark", frame="black")
    m.box("rot_light", (0.0, 0.62, 0.48), (0.9, 0.03, 0.36), rot=(-18, 0, 0), bevel=0.01)
    for x in (-0.42, 0.42):
        m.cyl("darkwood", (x, 0, 0.64), 0.02, 0.58, n=5, bevel=0.0)
    for i, (x, z, y, r) in enumerate([(-0.5, 0.55, 0, 10), (-0.28, 0.6, 0, -15), (-0.4, 0.58, 0.2, 30)]):
        crate(m, x, z, y=y, rot=r)
    barrel(m, 0.6, 0.6, wood="rot_dark")
    barrel(m, 0.68, 0.32, wood="rot_dark")
    fungus(m, -0.65, 0.65, -0.4, seed=160)
    fog(m, 0.4, -0.6, 0.25, seed=161)
    m.join()
    return m


def stonetower():
    """A dark stone tower with a rot-tiled cap and a window that glows magenta."""
    m = Model("stonetower")
    m.cyl("rock_dark", (0, 0, 0), 0.42, 0.16, n=12, bevel=0.03)
    round_tower(m, 0, 0, 0.36, 1.7, base=0.16, wall="rock", band="rock_dark", cap="rot", cap_h=0.75, seed=170,
                glass="blight")
    for i in range(4):
        a = i / 4 * 2 * math.pi + 0.4
        m.cone("bone", (math.cos(a) * 0.44, 1.86, math.sin(a) * 0.44), 0.035, 0.18, n=5,
               rot=(0, -math.degrees(a), -70))
    door(m, 0.0, 0.16, 0.34, w=0.18, h=0.3, wood="rot_dark", frame="black", step=False)
    fungus(m, 0.3, 0.5, 0.25, s=0.8, seed=171)
    banner(m, 0.0, 1.45, 0.37, cloth="rot", trim="bone", h=0.34, w=0.16)
    m.join()
    return m


def mill():
    """The old mill on the river, taken: dark thatch, a broken wheel, fungus and rot banners."""
    m = Model("mill")
    w, d = 1.05, 1.0
    with m.at(-0.3, 0, 0):
        stone_walls(m, w, d, 0.0, 0.3, seed=180, size=0.24, course=0.12, mats=DARK_STONE)
        plank_walls(m, w, d, 0.3, 0.55, wood="rot_dark", dark="black")
        m.prism("rot_dark", (0, 0.85, 0), w - 0.02, d, 0.48, bevel=0.0)
        thatch_roof(m, (0, 0.85, 0), w, d, 0.52, mat="bog", edge="bog_dark")
        door(m, -0.15, 0.0, d / 2 + 0.01, h=0.4, wood="rot_dark", frame="black")
        banner(m, 0.22, 0.78, d / 2 + 0.03, cloth="rot", trim="bone", h=0.38)
        fungus(m, 0.3, 1.2, 0.25, seed=181)
    m.box("rock_dark", (0.6, 0.06, 0), (0.48, 0.12, 1.8), bevel=0.02)
    m.box("bog", (0.6, 0.1, 0), (0.36, 0.04, 1.8), bevel=0.0)
    with m.at(0.6, 0.55, 0.0):
        m.cyl("darkwood", (-0.25, 0, 0), 0.05, 0.4, n=8, rot=(0, 0, 90), bevel=0.01)
        for side in (-0.07, 0.07):
            m.cyl("rot_dark", (side - 0.025, 0, 0), 0.48, 0.05, n=16, rot=(0, 0, 90), bevel=0.012)
            m.cyl("black", (side - 0.03, 0, 0), 0.4, 0.06, n=16, rot=(0, 0, 90), bevel=0.0)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box("darkwood", (0, math.sin(a) * 0.22, math.cos(a) * 0.22), (0.04, 0.04, 0.44),
                  rot=(math.degrees(a), 0, 0), bevel=0.008)
            if i in (2, 5):
                continue  # broken paddles
            m.box("rot_dark", (0, math.sin(a) * 0.46, math.cos(a) * 0.46), (0.2, 0.06, 0.12),
                  rot=(math.degrees(a), 0, 0), bevel=0.012)
    fog(m, 0.6, 0.6, 0.3, seed=182)
    crystal(m, -0.7, 0, 0.65, s=0.8, seed=183)
    m.join()
    return m


def fordtower():
    """A square gate tower guarding the ford: two storeys of dark stone, battlements, rot banners."""
    m = Model("fordtower")
    m.box("bog", (0, 0.02, 0), (1.8, 0.04, 1.8), bevel=0.02)
    for z in (-0.6, 0.6):
        m.box("water", (0.6, 0.05, z), (0.6, 0.03, 0.5), bevel=0.0)
    stone_walls(m, 1.25, 1.25, 0.0, 1.5, seed=190, mats=DARK_STONE, course=0.15, size=0.3)
    merlons(m, 0, 0, 1.5, 1.25, 1.25, size=0.15, mat="rock")
    m.box("rock_dark", (0, 1.52, 0), (1.05, 0.05, 1.05), bevel=0.0)
    # The gate passage through the tower.
    m.box("black", (0, 0.32, 0.6), (0.44, 0.64, 0.06), bevel=0.0)
    m.cyl("black", (0, 0.64, 0.57), 0.22, 0.06, n=10, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.12, 0.0, 0.12):
        m.box("iron", (x, 0.36, 0.64), (0.025, 0.66, 0.025), bevel=0.004)
    for x in (-0.38, 0.38):
        banner(m, x, 1.35, 0.64, cloth="rot", trim="bone", h=0.6, w=0.2)
    banner(m, 0.64, 1.35, 0.0, facing="x", cloth="rot", trim="bone", h=0.6, w=0.22)
    arch_window(m, 0.63, 0.65, -0.35, facing="x", glass="blight", frame="rock_dark")
    m.box("rot_dark", (0, 1.7, 0), (0.5, 0.35, 0.5), bevel=0.03)
    m.pyramid("rot", (0, 1.87, 0), 0.7, 0.7, 0.45)
    flag(m, 0, 0, 2.3, 0.4, cloth="rot", trim="bone")
    crystal(m, -0.7, 0, 0.7, seed=191)
    fungus(m, 0.55, 1.5, 0.55, s=0.8, seed=192)
    m.join()
    return m


def keep():
    """A captured keep: dark stone, rot banners, spikes on the walls and a blight crystal for a crown."""
    m = Model("keep")
    w = 1.85
    m.box("bog_dark", (0, 0.1, 0), (w + 0.6, 0.2, w + 0.6), bevel=0.03)
    stone_walls(m, w, w, 0.2, 1.6, seed=200, mats=DARK_STONE, course=0.15, size=0.32)
    merlons(m, 0, 0, 1.8, w, w, size=0.16, mat="rock")
    stone_walls(m, 1.0, 1.0, 1.8, 0.6, seed=201, mats=DARK_STONE)
    m.pyramid("rot", (0, 2.4, 0), 1.25, 1.25, 0.7)
    crystal(m, 0, 3.0, 0, s=1.4, seed=202)
    for sx in (-1, 1):
        for sz in (-1, 1):
            round_tower(m, sx * w / 2, sz * w / 2, 0.34, 2.1, base=0.2, wall="rock", band="rock_dark", cap="rot",
                        seed=203 + sx + 2 * sz, glass="blight")
    m.box("black", (0, 0.55, w / 2 + 0.02), (0.6, 0.7, 0.06), bevel=0.0)
    m.cyl("black", (0, 0.9, w / 2 - 0.01), 0.3, 0.06, n=12, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.15, 0.0, 0.15):
        m.box("iron", (x, 0.58, w / 2 + 0.05), (0.025, 0.7, 0.025), bevel=0.004)
    for x in (-0.55, 0.55):
        banner(m, x, 1.65, w / 2 + 0.03, cloth="rot", trim="bone", h=0.75, w=0.26)
    banner(m, w / 2 + 0.03, 1.65, 0.0, facing="x", cloth="rot", trim="bone", h=0.75, w=0.26)
    spikes(m, -1.3, 1.25, 1.3, 1.25, n=8, h=0.35)
    fungus(m, -0.6, 1.82, 0.7, seed=204)
    fog(m, 0.9, 1.1, 0.3, seed=205)
    m.join()
    return m


def chapel():
    """The abbey, taken: a stone church with a bell tower, a rose window glowing magenta, fungus on the roof."""
    m = Model("chapel")
    m.box("bog_dark", (0, 0.02, 0), (2.7, 0.04, 2.7), bevel=0.02)
    with m.at(0.1, 0, 0.1):
        stone_walls(m, 1.3, 2.1, 0.0, 1.0, seed=210, mats=("stone", "rock"), course=0.15, size=0.3)
        m.prism("stone", (0, 1.0, 0), 2.08, 1.3, 0.75, rot=(0, 90, 0), bevel=0.0)
        m.prism("rot", (0, 1.0, 0), 2.3, 1.3, 0.85, rot=(0, 90, 0), overhang=0.12, thick=0.1, bevel=0.03)
        for z in (-0.6, -0.1, 0.4):
            arch_window(m, 0.66, 0.55, z, facing="x", glass="blight", frame="rock_dark", h=0.42)
        # The front gable with a rose window and a door.
        m.cyl("rock_dark", (0, 1.25, 1.04), 0.22, 0.06, n=14, rot=(90, 0, 0), bevel=0.01)
        m.cyl("blight", (0, 1.25, 1.06), 0.17, 0.05, n=14, rot=(90, 0, 0), bevel=0.0)
        door(m, 0, 0.0, 1.06, w=0.32, h=0.55, wood="rot_dark", frame="rock_dark")
        fungus(m, 0.35, 1.45, 0.3, seed=211)
        fungus(m, -0.2, 1.6, -0.5, seed=212)
    # Bell tower at the back corner.
    with m.at(-0.8, 0, -0.85):
        stone_walls(m, 0.7, 0.7, 0.0, 2.0, seed=213, mats=("stone", "rock"), course=0.16, size=0.3)
        m.box("black", (0.36, 1.75, 0), (0.04, 0.3, 0.2), bevel=0.0)
        m.ball("brass", (0.3, 1.72, 0), 0.08, squash=(1, 1.2, 1))
        m.pyramid("rot", (0, 2.0, 0), 0.85, 0.85, 0.9)
        m.cone("bone", (0, 2.9, 0), 0.04, 0.2, n=5)
    for x in (0.95, 1.15):
        m.box("rock", (x, 0.25, 1.1 - (x - 0.95) * 2), (0.16, 0.5, 0.08), bevel=0.03)
        m.box("rock", (x, 0.52, 1.1 - (x - 0.95) * 2), (0.24, 0.06, 0.1), bevel=0.02)
    crystal(m, 1.0, 0, -0.9, seed=214)
    fog(m, -0.9, 0.9, 0.35, seed=215)
    bones(m, 0.8, 1.15, seed=216)
    m.join()
    return m


def castle():
    """The Blight king's seat: a great dark castle, four towers, a central spire and crystals everywhere."""
    m = Model("castle")
    w = 2.3
    m.box("rot_dark", (0, 0.06, 0), (2.8, 0.12, 2.8), bevel=0.03)
    stone_walls(m, w, w, 0.12, 1.0, seed=220, mats=DARK_STONE, course=0.16, size=0.34)
    merlons(m, 0, 0, 1.12, w, w, size=0.17, mat="rock")
    stone_walls(m, 1.2, 1.2, 1.12, 1.25, seed=221, mats=DARK_STONE, course=0.16, size=0.32)
    merlons(m, 0, 0, 2.37, 1.2, 1.2, size=0.15, mat="rock")
    round_tower(m, 0, 0, 0.3, 0.6, base=2.37, wall="rock", band="rock_dark", cap="rot", cap_h=0.9, seed=222,
                glass="blight")
    for sx in (-1, 1):
        for sz in (-1, 1):
            round_tower(m, sx * w / 2, sz * w / 2, 0.38, 1.75, base=0.12, wall="rock", band="rock_dark", cap="rot",
                        cap_h=0.85, seed=223 + sx + 2 * sz, glass="blight")
    m.box("black", (0, 0.5, w / 2 + 0.02), (0.6, 0.76, 0.06), bevel=0.0)
    m.cyl("black", (0, 0.88, w / 2 - 0.01), 0.3, 0.06, n=12, rot=(90, 0, 0), bevel=0.0)
    for x in (-0.14, 0.0, 0.14):
        m.box("iron", (x, 0.52, w / 2 + 0.05), (0.025, 0.76, 0.025), bevel=0.004)
    for x in (-0.6, 0.6):
        banner(m, x, 1.05, w / 2 + 0.03, cloth="rot", trim="blight", h=0.7, w=0.28)
    banner(m, w / 2 + 0.03, 1.05, 0.0, facing="x", cloth="rot", trim="blight", h=0.7, w=0.28)
    for x, z in [(0.6, 1.3), (-0.6, 1.3), (1.3, -0.4)]:
        crystal(m, x, 0.12, z, s=1.2, seed=int(x * 10 + z))
    for x, z in [(0.4, 0.4), (-0.3, 0.45)]:
        crystal(m, x, 2.37, z, s=0.8, seed=int(x * 7 + 3))
    fog(m, -1.1, 1.2, 0.35, seed=224)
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
        r = rnd.uniform(0.06, 0.14) * (1 + size * 0.15)
        m.rock(rnd.choice(["stone", "stone_dark", "rock"]), (x, r * 0.4, z), r, squash=(1, 0.6, 1), seed=i)
    for i in range(2 * size):
        x, z = rnd.uniform(-s / 3, s / 3), rnd.uniform(-s / 3, s / 3)
        m.box("darkwood", (x, 0.08, z), (0.06, 0.06, rnd.uniform(0.3, 0.5) * size ** 0.5),
              rot=(rnd.uniform(-20, 20), rnd.uniform(0, 180), 0), bevel=0.01)
    m.join()
    return m
