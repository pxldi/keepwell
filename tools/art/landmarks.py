"""One landmark per campaign place, for the campaign maps (campaign.py). Each is a single
building whose shape says what the place is, so it reads at map size. A taken place carries a moss
and gold banner on the building itself: the game plants lm_flag where each builder below puts its
banner when taken (CampaignMap.FLAGS in ui/CampaignScene.kt), so no landmark needs a second model.

The Vale (campaign 1):

    den    a rock mound with a wolf skull over a cave mouth and eyes glowing inside
    mill   a stone-footed mill with a big water wheel on its side
    camp   one crooked imp house with great horns over the door and iron piled by it
    ford   a tall square tower with battlements, a gate and a relic glowing on top
    hill   a broad round keep with a ring of battlements and a pointed tower
    abbey  a church front with a glowing rose window, its roof half fallen in
    varn   a castle: four towers round a high keep crowned in gold for the Blight King

The Drowned Marsh (campaign 2):

    reeds      a round reed hut with a tall cone of thatch and reed sheaves leant on it
    bogcamp    a mud hut on a hummock with bat wings over the door and iron by it
    farmstead  a barn sunk to its eaves, the dry granary loft and a wheat sheaf on top
    causeway   a gatehouse arch on a stone causeway with a relic glowing over the gate
    chapel     a chapel sunk at a tilt, its spire leaning and webbed
    stilts     a long hall high on stilts with a ladder and a crooked roof
    nest       a mound of roots and web with glowing egg sacs and an eye in its mouth

The raider camp that besieges the Hearth while a defence is open (CampaignMap.SIEGE):

    siege      a campfire the game lights, a war banner with a horned skull, a spear rack, stakes
               and a scaling ladder; the tents and the raiders round it are the sites' and the
               units' own models
    siege_raid the same under two crimson banners, for raiders at the fog edge
    siege_ash  what is left once the defence is won: cold ash, charred logs and the banner thrown down

The landmarks stand on the map, not on the village grid, so they keep no footprint rule. They use
the same palette, light and ink as the village: Mark below draws every part in the direction's
shapes (docs/ART.md), so the builders only say where things stand.
"""
import math
import random

import kit
from kit import Model
from parts import INK_NONE, INK_TRIM, PATCH, TAPER, hat_roof
from sites import sag_roof

# The older colour names the builders below still use, in the direction's palette.
COLOURS = {"plaster": "daub", "wood": "oak", "darkwood": "oak_dark", "beam": "oak_dark", "trunk": "oak", "door": "plank", "stone": "fieldstone",
           "stone_dark": "fieldstone_dark", "thatch": "straw", "thatch_dark": "straw_dark", "tile": "madder", "tile_dark": "madder_dark",
           "shingle": "oak", "shingle_dark": "oak_dark", "gold": "hearthgold", "gold_dark": "hearthgold_dark", "glass": "lamplight"}
GLOW = {"blight", "amber", "ember", "lamplight", "fire"}  # glows get no outline
RAIDER = {"rot", "rot_dark", "rot_light", "bog", "bog_dark", "mire", "mire_dark"}  # roofs in these sag


class Mark(Model):
    """A landmark's model. It takes the parts the builders ask for and draws them as the village
    is drawn: walls narrow to the top, nothing is bevelled, round things are turned in few sides,
    roofs are the village's hat or the raiders' sagging slopes, small parts get a thin outline and
    glows none."""

    def box(self, mat, at, size, rot=(0, 0, 0), bevel=0.04, seg=2):
        mat = COLOURS.get(mat, mat)
        wall = rot == (0, 0, 0) and size[1] > 0.45 and min(size[0], size[2]) > 0.3
        ink = INK_NONE if mat in GLOW else INK_TRIM if min(size) < 0.12 else 1.0
        return self.block(mat, at, size, top=(TAPER, TAPER) if wall else (1.0, 1.0), rot=rot, bevel=0.0, ink=ink)

    def cyl(self, mat, at, r, h, n=12, rot=(0, 0, 0), bevel=0.03, seg=2, r_top=None):
        mat = COLOURS.get(mat, mat)
        if h <= 0.1:
            # A patch or a pool: a flat disc stays round, since the patch shader feathers its edge.
            return super().cyl(mat, at, r, h, n=n, rot=rot, bevel=0.0, seg=1, r_top=r_top)
        if rot == (0, 0, 0) and r >= 0.2:
            top = r * TAPER if r_top is None else r_top
            return self.lathe(mat, at, [(r, 0), (top, h), (0, h)], n=min(n, 10), ink=INK_NONE if mat in GLOW else 1.0)
        return super().cyl(mat, at, r, h, n=min(n, 6), rot=rot, bevel=0.0, seg=1, r_top=r_top)

    def cone(self, mat, at, r, h, n=12, rot=(0, 0, 0)):
        return super().cone(COLOURS.get(mat, mat), at, r, h, n=min(n, 8), rot=rot)

    def ball(self, mat, at, r, squash=(1, 1, 1), rot=(0, 0, 0), detail=2, smooth=True):
        mat = COLOURS.get(mat, mat)
        ink = INK_NONE if mat in GLOW else INK_TRIM if r < 0.14 else 1.0
        return self.rock(mat, at, r, squash=squash, seed=int(r * 997 + at[0] * 31) % 97, rot=rot, rough=0.06, ink=ink)

    def rock(self, mat, at, r, squash=(1, 0.7, 1), seed=0, rot=(0, 0, 0), rough=0.18, ink=1.0):
        return super().rock(COLOURS.get(mat, mat), at, r, squash=squash, seed=seed, rot=rot, rough=rough, ink=ink)

    def prism(self, mat, at, width, depth, height, rot=(0, 0, 0), overhang=0.0, thick=0.0, bevel=0.03, ridge=0.0):
        mat = COLOURS.get(mat, mat)
        dark = mat + "_dark" if mat + "_dark" in kit.PALETTE else mat
        if not thick or rot[0] or rot[2]:
            # A gable's filling, or a roof that has fallen askew: the plain shape, unbevelled.
            return super().prism(mat, at, width, depth, height, rot=rot, overhang=overhang, thick=thick, bevel=0.0, ridge=ridge)
        rise = height * (depth / 2 + overhang) / (depth / 2)
        low = (at[0], at[1] - (rise - height), at[2])
        if mat in RAIDER and not rot[1]:
            return sag_roof(self, mat, dark, low, width, depth + 2 * overhang, rise - 0.08, sag=0.12)
        return hat_roof(self, mat, dark, low, width, depth + 2 * overhang, rise - 0.06, hip=min(0.3, width * 0.2), gable=0.0, yaw=rot[1],
                        skirt=(min(0.2, depth * 0.14), 0.08))

VALE = ["den", "mill", "camp", "ford", "hill", "abbey", "varn"]
MARSH = ["reeds", "bogcamp", "farmstead", "causeway", "chapel", "stilts", "nest"]
NAMES = VALE + MARSH


def pad(m, r, mat="patch_rot"):
    """The trampled ground a landmark stands on, a disc named .patch like a building's patch
    (parts.pad): the build leaves it lit and without ink, and godot/patch.gdshader feathers it into
    the land."""
    ob = m.cyl(PATCH.get(mat, mat), (0, 0, 0), r, 0.05, n=24, bevel=0.0)
    ob.name = f"{m.name}.patch"


def banner(m, at, h=1.0):
    """The village's banner, planted on a taken building: moss cloth under a gold bar."""
    x, y, z = at
    m.cyl("darkwood", (x, y, z), 0.05, h, n=8, bevel=0.0)
    m.ball("gold", (x, y + h + 0.04, z), 0.09, detail=1)
    m.box("gold", (x + 0.26, y + h - 0.08, z), (0.56, 0.07, 0.07), bevel=0.02)
    m.box("moss", (x + 0.28, y + h - 0.42, z), (0.48, 0.62, 0.05), bevel=0.01)
    m.box("moss_dark", (x + 0.28, y + h - 0.66, z + 0.01), (0.48, 0.1, 0.05), bevel=0.01)
    m.box("gold", (x + 0.28, y + h - 0.38, z + 0.035), (0.16, 0.16, 0.02), bevel=0.01)


def merlons(m, y, pts, s=0.2, h=0.22, mat="stone"):
    for x, z in pts:
        m.box(mat, (x, y + h / 2, z), (s, h, s), bevel=0.03)


def crystal(m, x, y, z, s=1.0, seed=0):
    rnd = random.Random(seed)
    m.rock("rot_dark", (x, y + 0.05 * s, z), 0.12 * s, squash=(1.2, 0.5, 1.2), seed=seed)
    for i in range(3):
        m.cone("blight", (x + rnd.uniform(-0.05, 0.05) * s, y, z + rnd.uniform(-0.05, 0.05) * s),
               rnd.uniform(0.06, 0.08) * s, rnd.uniform(0.25, 0.4) * s, n=6, rot=(rnd.uniform(5, 25), rnd.uniform(0, 360), 0))


def water(m, r):
    """A pool round a building that stands in the marsh."""
    m.cyl("water", (0, 0.02, 0), r, 0.04, n=28, bevel=0.01)


# The Vale.


def den(m, taken):
    pad(m, 1.25)
    m.rock("rock", (0, 0.55, -0.25), 0.95, squash=(1.15, 0.8, 1), seed=3)
    m.rock("rock_dark", (-0.8, 0.3, 0.15), 0.5, squash=(1, 0.8, 1), seed=4)
    m.rock("rock_dark", (0.8, 0.28, 0.1), 0.48, squash=(1, 0.8, 1), seed=5)
    # Two pointed crags for ears: the mound itself is the wolf's head.
    for s in (-1, 1):
        m.cone("rock_dark", (s * 0.45, 0.95, -0.35), 0.3, 0.75, n=4, rot=(0, 45, s * -14))
    m.ball("black", (0, 0.36, 0.5), 0.45, squash=(1, 0.85, 0.5))
    for s in (-1, 1):
        m.ball("amber", (s * 0.13, 0.4, 0.68), 0.06, detail=1)
    m.ball("bone", (0, 1.0, 0.42), 0.3, squash=(1.1, 0.85, 0.95))
    m.box("bone", (0, 0.86, 0.68), (0.28, 0.18, 0.28), bevel=0.06)
    for s in (-1, 1):
        m.ball("black", (s * 0.12, 1.03, 0.66), 0.075, detail=1)
        m.cone("bone", (s * 0.09, 0.78, 0.8), 0.05, 0.16, n=6, rot=(180, 0, 0))
    for i, (x, z) in enumerate(((-0.55, 0.75), (0.6, 0.72))):
        m.ball("bone", (x, 0.1, z), 0.08, detail=1)
        m.cyl("bone", (x + 0.12, 0.05, z - 0.05), 0.03, 0.22, n=6, rot=(90, 40 + i * 60, 0), bevel=0.0)
    if taken:
        banner(m, (0.15, 1.15, -0.4), 1.0)


def mill(m, taken):
    pad(m, 1.25)
    m.box("stone", (-0.1, 0.35, 0), (1.4, 0.7, 1.15), bevel=0.05)
    m.box("wood", (-0.1, 1.0, 0), (1.3, 0.62, 1.05), bevel=0.05)
    for y in (0.72, 1.3):
        m.box("beam", (-0.1, y, 0.53), (1.34, 0.08, 0.06), bevel=0.02)
    m.prism("shingle_dark", (-0.1, 1.28, 0), 1.6, 1.15, 0.75, overhang=0.14, thick=0.1, ridge=0.04)
    m.box("door", (-0.45, 0.32, 0.59), (0.32, 0.56, 0.05), bevel=0.02)
    m.box("glass", (0.2, 1.02, 0.54), (0.24, 0.24, 0.04), bevel=0.01)
    m.box("stone", (0.3, 1.75, -0.2), (0.22, 0.6, 0.22), bevel=0.03)
    # The wheel is the mill's sign: big, on the river side, facing the camera.
    with m.at(0.72, 0.62, 0.05):
        m.cyl("darkwood", (0, 0, 0), 0.07, 0.5, n=10, rot=(0, 0, 90), bevel=0.015)
        for side in (0.12, 0.34):
            for i in range(16):
                a = (i + 0.5) / 16 * 2 * math.pi
                m.box("wood", (side, math.sin(a) * 0.6, math.cos(a) * 0.6), (0.07, 0.1, 0.25),
                      rot=(90 - math.degrees(a), 0, 0), bevel=0.015, seg=1)
        for i in range(8):
            a = i / 8 * 2 * math.pi
            m.box("darkwood", (0.23, math.sin(a) * 0.32, math.cos(a) * 0.32), (0.07, 0.07, 0.62),
                  rot=(-math.degrees(a), 0, 0), bevel=0.015, seg=1)
            m.box("wood", (0.23, math.sin(a) * 0.64, math.cos(a) * 0.64), (0.3, 0.08, 0.18),
                  rot=(-math.degrees(a), 0, 0), bevel=0.02, seg=1)
    m.box("darkwood", (0.95, 1.32, -0.35), (0.25, 0.12, 0.9), bevel=0.02)
    m.ball("fungus", (-0.6, 1.4, 0.45), 0.09, squash=(1, 0.6, 1), detail=1)
    if taken:
        banner(m, (-0.85, 1.55, 0.0), 1.0)


def camp(m, taken):
    pad(m, 1.2)
    m.box("darkwood", (0, 0.46, 0), (1.3, 0.92, 1.05), rot=(0, 0, 3), bevel=0.05)
    for y in (0.3, 0.62):
        m.box("beam", (0, y, 0.54), (1.34, 0.07, 0.05), rot=(0, 0, 3), bevel=0.02)
    # The gable faces the viewer so the horns stand against the sky.
    m.prism("rot", (0, 0.9, 0), 1.25, 1.4, 0.95, rot=(0, 90, -4), overhang=0.15, thick=0.11, ridge=0.04)
    m.prism("darkwood", (0, 0.9, 0.5), 0.08, 1.28, 0.85, rot=(0, 90, -4), bevel=0.02)
    m.box("black", (0, 0.34, 0.54), (0.38, 0.62, 0.05), bevel=0.04)
    m.ball("blight", (0, 0.25, 0.53), 0.1, squash=(1, 0.7, 0.4), detail=1)
    # Great horns over the door: whoever lives here is an imp.
    m.ball("bone", (0, 1.22, 0.6), 0.22, squash=(1.1, 0.9, 0.7))
    for s in (-1, 1):
        m.ball("black", (s * 0.08, 1.24, 0.74), 0.05, detail=1)
        m.cone("bone", (s * 0.17, 1.28, 0.6), 0.1, 0.5, n=8, rot=(0, 0, s * -60))
        m.cone("bone", (s * 0.58, 1.52, 0.6), 0.07, 0.42, n=8, rot=(0, 0, s * -12))
    m.cyl("rock_dark", (-0.45, 1.1, -0.35), 0.11, 0.85, n=8, rot=(0, 0, 8))
    m.ball("blight", (-0.42, 1.96, -0.35), 0.08, detail=1)
    for i in range(3):
        m.ball("fog" if i % 2 else "fog_dark", (-0.4 + i * 0.05, 2.1 + i * 0.16, -0.35), 0.13 + i * 0.03, detail=1)
    # Raided iron, stacked by the door: what the camp pays every time.
    for i, (x, y, z) in enumerate(((0.55, 0.05, 0.75), (0.75, 0.05, 0.72), (0.65, 0.14, 0.73))):
        m.box("iron", (x, y, z), (0.18, 0.09, 0.1), rot=(0, 10, 0), bevel=0.02)
    for x in (-0.75, -0.5):
        m.cyl("darkwood", (x, 0, 0.7), 0.04, 0.4, n=6, bevel=0.0)
        m.cone("bone", (x, 0.4, 0.7), 0.04, 0.1, n=6)
    if taken:
        banner(m, (0.5, 1.4, -0.2), 1.0)


def ford(m, taken):
    pad(m, 1.0)
    m.box("stone", (0, 1.0, 0), (1.0, 2.0, 1.0), bevel=0.05)
    m.box("stone_dark", (0, 0.12, 0), (1.12, 0.24, 1.12), bevel=0.04)
    m.box("stone_dark", (0, 2.05, 0), (1.18, 0.14, 1.18), bevel=0.04)
    e = 0.48
    merlons(m, 2.12, [(x, z) for x in (-e, 0, e) for z in (-e, 0, e) if (x, z) != (0, 0)])
    m.box("black", (0, 0.38, 0.51), (0.42, 0.7, 0.04), bevel=0.04)
    m.cyl("black", (0, 0.73, 0.51), 0.21, 0.04, n=12, rot=(90, 0, 0), bevel=0.0)
    for y in (1.2, 1.65):
        m.box("glass", (0, y, 0.51), (0.1, 0.24, 0.03), bevel=0.01)
        m.box("glass", (0.51, y, 0), (0.03, 0.24, 0.1), bevel=0.01)
    m.box("rot", (0.3, 1.45, 0.52), (0.22, 0.5, 0.03), bevel=0.01)
    m.box("rot", (-0.3, 1.45, 0.52), (0.22, 0.5, 0.03), bevel=0.01)
    crystal(m, 0, 2.12, 0, s=1.3, seed=7)
    if taken:
        banner(m, (0.42, 2.12, 0.42), 1.0)


def hill(m, taken):
    pad(m, 1.35)
    m.cyl("stone", (0, 0, 0), 1.05, 0.95, n=20, bevel=0.05)
    m.cyl("stone_dark", (0, 0.92, 0), 1.14, 0.14, n=20, bevel=0.03)
    merlons(m, 1.03, [(math.cos(a) * 1.0, math.sin(a) * 1.0) for a in [k * 2 * math.pi / 12 for k in range(12)]], s=0.22)
    m.box("black", (0, 0.36, 1.03), (0.46, 0.66, 0.06), bevel=0.04)
    m.cyl("black", (0, 0.68, 1.03), 0.23, 0.05, n=12, rot=(90, 0, 0), bevel=0.0)
    m.cyl("stone", (0, 0.95, -0.1), 0.52, 0.95, n=16)
    m.cone("rot", (0, 1.88, -0.1), 0.66, 0.85, n=16)
    m.box("glass", (0, 1.45, 0.42), (0.12, 0.22, 0.04), bevel=0.01)
    m.box("rot", (0.6, 0.6, 0.86), (0.26, 0.5, 0.03), rot=(0, 35, 0), bevel=0.01)
    m.box("rot", (-0.6, 0.6, 0.86), (0.26, 0.5, 0.03), rot=(0, -35, 0), bevel=0.01)
    if taken:
        banner(m, (0, 2.7, -0.1), 0.8)


def abbey(m, taken):
    pad(m, 1.25)
    m.box("stone", (0, 0.62, -0.15), (1.05, 1.24, 1.6), bevel=0.05)
    # The front gable stands; the roof behind it has half fallen in.
    m.prism("stone", (0, 1.24, 0.6), 0.2, 1.05, 0.8, rot=(0, 90, 0), bevel=0.03)
    m.prism("slate_dark", (0, 1.24, -0.55), 0.85, 1.05, 0.72, rot=(0, 90, 0), overhang=0.1, thick=0.09, ridge=0.03)
    m.cyl("stone_dark", (0, 1.42, 0.68), 0.27, 0.06, n=16, rot=(90, 0, 0), bevel=0.01)
    m.cyl("blight", (0, 1.42, 0.7), 0.19, 0.06, n=16, rot=(90, 0, 0), bevel=0.0)
    m.box("black", (0, 0.36, 0.66), (0.36, 0.66, 0.05), bevel=0.04)
    m.cone("black", (0, 0.68, 0.66), 0.18, 0.2, n=4, rot=(90, 0, 45))
    # A broken bell tower at the back corner, its top in rubble.
    m.box("stone", (0.52, 1.05, -0.8), (0.46, 2.1, 0.46), bevel=0.04)
    m.rock("stone_dark", (0.45, 2.1, -0.8), 0.22, seed=11)
    m.rock("stone", (0.62, 2.15, -0.72), 0.16, seed=12)
    for i, (x, z, r) in enumerate(((-0.7, 0.55, 0.18), (0.7, 0.45, 0.2), (-0.75, -0.6, 0.22), (0.15, 0.85, 0.12))):
        m.rock("stone_dark" if i % 2 else "stone", (x, r * 0.4, z), r, seed=20 + i)
    for s in (-1, 1):
        m.box("glass", (s * 0.53, 0.8, -0.2), (0.03, 0.36, 0.14), bevel=0.01)
    if taken:
        banner(m, (0.52, 2.1, -0.8), 0.8)


def varn(m, taken):
    pad(m, 1.5)
    t = 1.0
    for x, z in ((-t, -t), (t, -t), (-t, t), (t, t)):
        m.cyl("stone", (x, 0, z), 0.34, 1.3, n=12)
        m.cone("rot", (x, 1.3, z), 0.44, 0.75, n=12)
        m.ball("gold", (x, 2.08, z), 0.06, detail=1)
    for (x, z, w, d) in ((0, -t, 2 * t, 0.22), (0, t, 2 * t, 0.22), (-t, 0, 0.22, 2 * t), (t, 0, 0.22, 2 * t)):
        m.box("stone_dark", (x, 0.45, z), (w, 0.9, d), bevel=0.03)
    merlons(m, 0.9, [(x * 0.33, t) for x in (-2, -1, 1, 2)] + [(t, x * 0.33) for x in (-2, -1, 1, 2)], s=0.16, h=0.16)
    m.box("black", (0, 0.32, t + 0.1), (0.42, 0.6, 0.05), bevel=0.04)
    m.ball("blight", (0, 0.3, t + 0.1), 0.12, squash=(1, 0.8, 0.4), detail=1)
    m.box("stone", (0, 1.25, -0.15), (0.95, 2.5, 0.95), bevel=0.05)
    m.box("stone_dark", (0, 2.52, -0.15), (1.08, 0.14, 1.08), bevel=0.03)
    # The Blight King's crown sits on the keep: a gold band, spikes, a glowing orb.
    m.cyl("gold", (0, 2.58, -0.15), 0.44, 0.2, n=16, bevel=0.03)
    for k in range(8):
        a = k * 2 * math.pi / 8
        m.cone("gold", (math.cos(a) * 0.4, 2.76, -0.15 + math.sin(a) * 0.4), 0.09, 0.34, n=6)
    m.ball("blight", (0, 2.95, -0.15), 0.18, detail=2)
    for y in (1.4, 1.95):
        m.box("glass", (0, y, 0.34), (0.12, 0.26, 0.04), bevel=0.01)
    m.box("rot", (0, 1.6, 0.35), (0.42, 0.8, 0.03), bevel=0.01)
    crystal(m, 0.65, 0, 1.3, seed=31)
    crystal(m, -0.7, 0, 1.25, seed=32)
    if taken:
        banner(m, (-1.0, 2.0, 1.0), 0.8)


# The Drowned Marsh.


def reeds(m, taken):
    pad(m, 1.2, "bog_dark")
    # A round hut of reed bundles under a tall cone of thatch: the reed cutters' home.
    m.cyl("wicker", (0, 0.04, 0), 0.75, 0.75, n=14, bevel=0.04)
    for k in range(7):
        a = k * 2 * math.pi / 7
        m.cyl("wicker_dark", (math.cos(a) * 0.76, 0.04, math.sin(a) * 0.76), 0.06, 0.75, n=6, bevel=0.0)
    m.cone("thatch_dark", (0, 0.72, 0), 1.0, 0.25, n=14)
    m.cone("thatch", (0, 0.9, 0), 0.92, 1.15, n=14)
    m.cyl("darkwood", (0, 0.82, 0), 0.95, 0.08, n=14, bevel=0.02)
    m.box("black", (0, 0.32, 0.72), (0.34, 0.58, 0.06), bevel=0.04)
    m.ball("blight", (0, 0.22, 0.74), 0.08, squash=(1, 0.7, 0.4), detail=1)
    # Sheaves of cut reeds leant against the wall, and a rot rag on the peak.
    for i, (x, z, r) in enumerate(((0.72, 0.35, -12), (0.5, 0.62, 10), (-0.68, 0.45, 14))):
        m.cyl("wheat_dark", (x, 0.04, z), 0.11, 0.8, n=7, rot=(0, 0, r), bevel=0.02)
        m.box("darkwood", (x, 0.45, z), (0.25, 0.06, 0.25), rot=(0, 0, r), bevel=0.01)
    m.box("rot", (0.12, 1.95, 0), (0.26, 0.18, 0.04), rot=(0, 0, -8), bevel=0.01)
    if taken:
        banner(m, (-0.35, 0.9, -0.45), 1.0)


def bogcamp(m, taken):
    pad(m, 1.25, "bog_dark")
    # A dry hummock in the bog, and one mud hut squatting on it.
    m.rock("bog", (0, 0.05, 0), 1.05, squash=(1.2, 0.35, 1.1), seed=41)
    m.box("mire_dark", (0, 0.66, 0), (1.15, 0.8, 0.95), rot=(0, 0, -4), bevel=0.06)
    m.prism("rot", (0, 1.05, 0), 1.35, 1.2, 0.7, rot=(0, 0, 5), overhang=0.15, thick=0.1, ridge=0.04)
    m.box("black", (0, 0.5, 0.49), (0.36, 0.52, 0.05), bevel=0.04)
    # Bat wings spread over the door: the bat swarms roost here.
    m.ball("rot_dark", (0, 1.12, 0.55), 0.12, detail=1)
    for s in (-1, 1):
        m.ball("blight", (s * 0.05, 1.15, 0.65), 0.03, detail=1)
        m.poly("rot_dark", (s * 0.12, 1.12, 0.55),
               [(0, 0), (s * 0.6, 0.28), (s * 0.5, -0.02), (s * 0.38, 0.1), (s * 0.25, -0.08)], 0.05, rot=(90, 0, 0))
    # A sling hanging by the door and the iron the camp pays.
    m.cyl("leather_dark", (0.48, 0.3, 0.55), 0.03, 0.5, n=6, bevel=0.0)
    for i, (x, y, z) in enumerate(((-0.55, 0.32, 0.65), (-0.75, 0.3, 0.55), (-0.64, 0.41, 0.6))):
        m.box("iron", (x, y, z), (0.18, 0.09, 0.1), rot=(0, 15, 0), bevel=0.02)
    m.cyl("darkwood", (0.4, 1.0, -0.3), 0.07, 0.6, n=8)
    for i in range(2):
        m.ball("fog" if i else "fog_dark", (0.42 + i * 0.06, 1.7 + i * 0.16, -0.3), 0.12 + i * 0.03, detail=1)
    if taken:
        banner(m, (-0.45, 1.05, -0.3), 1.0)


def farmstead(m, taken):
    water(m, 1.3)
    # A barn the marsh rose over, up to its eaves: only the loft and its roof stand dry.
    m.box("wood", (0, 0.3, 0), (1.35, 0.6, 1.05), bevel=0.05)
    m.box("beam", (0, 0.06, 0), (1.45, 0.1, 1.15), bevel=0.03)
    m.prism("tile", (0, 0.58, 0), 1.6, 1.25, 0.9, overhang=0.14, thick=0.1, ridge=0.04)
    m.prism("wood", (0.72, 0.58, 0), 0.06, 1.1, 0.8, rot=(0, 0, 0), bevel=0.02)
    # The loft door under the gable with the dry wheat showing.
    m.box("door", (0, 0.32, 0.53), (0.36, 0.42, 0.05), bevel=0.02)
    m.box("wheat", (0, 0.3, 0.56), (0.26, 0.2, 0.03), bevel=0.01)
    # A wheat sheaf on the ridge: the granary is still full.
    m.cyl("wheat_dark", (-0.35, 1.38, 0), 0.12, 0.45, n=8, bevel=0.02)
    m.cone("wheat", (-0.35, 1.78, 0), 0.2, 0.25, n=8)
    m.box("darkwood", (-0.35, 1.55, 0), (0.28, 0.06, 0.28), bevel=0.01)
    # A troll's wallow: a dark ripple and a broken fence post in the water.
    for i, (x, z) in enumerate(((0.95, 0.55), (-0.95, 0.65), (1.0, -0.6))):
        m.cyl("darkwood", (x, 0, z), 0.05, 0.35 + 0.1 * i, n=6, rot=(8 * (i - 1), 0, 10), bevel=0.0)
    m.ball("mire_dark", (-0.6, 0.06, 0.95), 0.22, squash=(1.4, 0.4, 1), detail=1)
    if taken:
        banner(m, (0.4, 1.32, 0.0), 1.0)


def causeway(m, taken):
    water(m, 1.4)
    # A stretch of the causeway, and its gatehouse: two squat towers and an arch.
    m.box("stone_dark", (0, 0.12, 0), (0.9, 0.24, 2.6), bevel=0.04)
    for s in (-1, 1):
        m.box("stone", (s * 0.55, 0.75, 0), (0.55, 1.5, 0.75), bevel=0.05)
        m.box("stone_dark", (s * 0.55, 1.54, 0), (0.64, 0.12, 0.84), bevel=0.03)
        merlons(m, 1.6, [(s * 0.55 + dx, dz) for dx in (-0.22, 0.22) for dz in (-0.3, 0.3)], s=0.16, h=0.18)
        m.box("glass", (s * 0.55, 1.05, 0.39), (0.1, 0.22, 0.03), bevel=0.01)
    m.box("stone", (0, 1.15, 0), (0.6, 0.5, 0.7), bevel=0.04)
    m.box("black", (0, 0.5, 0.36), (0.5, 0.75, 0.04), bevel=0.04)
    m.cyl("black", (0, 0.88, 0.36), 0.25, 0.04, n=12, rot=(90, 0, 0), bevel=0.0)
    m.box("rot", (0, 1.25, 0.37), (0.36, 0.3, 0.03), bevel=0.01)
    # The relic glows over the gate.
    crystal(m, 0, 1.4, 0, s=1.1, seed=51)
    if taken:
        banner(m, (0.55, 1.6, -0.25), 0.9)


def chapel(m, taken):
    water(m, 1.3)
    # The chapel sank on one side, so the whole of it leans; the water stands in its door.
    with m.at(0, -0.1, 0):
        m.box("stone", (0, 0.55, 0), (0.95, 1.1, 1.5), rot=(0, 0, 7), bevel=0.05)
        m.prism("slate_dark", (0, 1.08, 0), 0.95, 1.65, 0.6, rot=(0, 90, 7), overhang=0.12, thick=0.09, ridge=0.03)
        m.box("black", (0.05, 0.42, 0.76), (0.32, 0.5, 0.05), rot=(0, 0, 7), bevel=0.04)
        m.cyl("blight", (0.12, 1.0, 0.76), 0.14, 0.05, n=14, rot=(90, 0, 0), bevel=0.0)
        # The spire leans the other way and spiders have webbed it.
        m.box("stone", (-0.15, 1.3, -0.45), (0.42, 1.0, 0.42), rot=(0, 0, -6), bevel=0.04)
        m.cone("slate_dark", (-0.2, 1.8, -0.45), 0.3, 0.85, n=4, rot=(0, 45, -6))
        for i in range(4):
            a = i * math.pi / 2 + 0.4
            m.cyl("bone", (-0.2 + math.cos(a) * 0.12, 1.9, -0.45 + math.sin(a) * 0.12), 0.025, 0.7, n=5,
                  rot=(math.degrees(math.sin(a)) * 0.7, 0, -math.degrees(math.cos(a)) * 0.7), bevel=0.0)
        m.ball("bone", (0.55, 0.85, 0.3), 0.12, squash=(1, 1.3, 1), detail=1)
    if taken:
        banner(m, (0.3, 1.15, -0.3), 0.9)


def stilts(m, taken):
    water(m, 1.45)
    # A long hall high on stilts over the water, with a ladder down to a boat.
    for x in (-0.6, 0.6):
        for z in (-0.4, 0.4):
            m.cyl("darkwood", (x, 0, z), 0.07, 0.9, n=8, bevel=0.0)
    m.box("wood", (0, 0.92, 0), (1.55, 0.1, 1.1), bevel=0.03)
    m.box("bog", (0, 1.3, 0), (1.3, 0.66, 0.85), bevel=0.05)
    for y in (1.05, 1.5):
        m.box("beam", (0, y, 0.44), (1.34, 0.07, 0.05), bevel=0.02)
    m.prism("rot", (0, 1.62, 0), 1.6, 1.1, 0.75, rot=(0, 0, -4), overhang=0.15, thick=0.1, ridge=0.04)
    m.box("black", (0.3, 1.25, 0.44), (0.3, 0.46, 0.05), bevel=0.03)
    m.box("glass", (-0.35, 1.35, 0.44), (0.2, 0.2, 0.04), bevel=0.01)
    # The champions' trophy: a skull over the door.
    m.ball("bone", (0.3, 1.62, 0.5), 0.1, squash=(1, 0.9, 0.8), detail=1)
    for s in (-1, 1):
        m.cyl("darkwood", (0.62 + s * 0.12, 0.0, 0.75), 0.03, 0.95, n=5, rot=(-14, 0, 0), bevel=0.0)
    for k in range(4):
        m.box("wood", (0.62, 0.18 + k * 0.2, 0.73 - k * 0.05), (0.28, 0.04, 0.05), bevel=0.0)
    m.box("wood", (-0.85, 0.04, 0.85), (0.35, 0.12, 0.8), rot=(0, 30, 0), bevel=0.06)
    m.box("glass", (0.75, 1.75, -0.2), (0.1, 0.1, 0.1), bevel=0.01)
    if taken:
        banner(m, (-0.55, 1.6, -0.2), 1.0)


def nest(m, taken):
    pad(m, 1.45, "bog_dark")
    # A mound of roots and web, an opening with an eye glowing in it, and egg sacs round it.
    m.rock("mire_dark", (0, 0.55, -0.1), 1.0, squash=(1.2, 0.95, 1.1), seed=61)
    m.rock("bog_dark", (-0.75, 0.3, 0.2), 0.5, seed=62)
    m.rock("bog_dark", (0.8, 0.3, 0.1), 0.48, seed=63)
    for k in range(6):
        a = k * 2 * math.pi / 6 + 0.3
        m.cyl("darkwood", (math.cos(a) * 0.9, 0, math.sin(a) * 0.8), 0.07, 1.3, n=6,
              rot=(-math.degrees(math.sin(a)) * 0.45, 0, math.degrees(math.cos(a)) * 0.45), bevel=0.0)
    for k in range(5):
        a = k * 2 * math.pi / 5
        m.cyl("bone", (0, 1.4, -0.1), 0.025, 0.9, n=5,
              rot=(-math.degrees(math.sin(a)) * 1.0, 0, math.degrees(math.cos(a)) * 1.0), bevel=0.0)
    m.ball("black", (0, 0.42, 0.98), 0.4, squash=(1, 0.8, 0.4))
    m.ball("blight", (0, 0.45, 1.1), 0.12, detail=2)
    for i, (x, y, z) in enumerate(((-0.55, 0.2, 0.75), (0.6, 0.18, 0.7), (-0.9, 0.15, -0.35), (0.35, 0.95, 0.45))):
        m.ball("fungus_spot", (x, y, z), 0.14 + 0.02 * (i % 2), squash=(1, 1.25, 1), detail=1)
        m.ball("blight", (x, y + 0.02, z + 0.1), 0.04, detail=1)
    if taken:
        banner(m, (0.2, 1.35, -0.5), 1.0)


BUILD = {name: globals()[name] for name in NAMES}


# The raider camp.


def fire_pit(m, x, z, lit=True):
    """A ring of stones round a bed of ash with logs laid across it. A lit one marks where the game
    lights a small fire (godot/fire.gd); a cold one has charred logs and a last wisp of smoke."""
    for i in range(8):
        a = i / 8 * 2 * math.pi
        m.rock("rock" if i % 3 else "rock_dark", (x + math.cos(a) * 0.3, 0.05, z + math.sin(a) * 0.3), 0.1, seed=70 + i)
    m.cyl("black" if lit else "rock_dark", (x, 0, z), 0.26, 0.04, n=12, bevel=0.0)
    for i in range(3 if lit else 2):
        yaw = i * 60 + 15
        for half in (0, 180):
            m.cyl("trunk" if lit else "black", (x, 0.07, z), 0.05, 0.28, n=7, rot=(90 - (6 if lit else 0), yaw + half, 0), bevel=0.0)
    if lit:
        m.cyl("ember", (x, 0.03, z), 0.16, 0.03, n=10, bevel=0.0)
        mark("flame", (x, 0.08, z), 0.55)
    else:
        for i in range(2):
            m.ball("fog", (x + 0.05 * i, 0.3 + i * 0.22, z - 0.04 * i), 0.05 + 0.02 * i, detail=1)


def mark(name, at, scale):
    """An empty the game hangs something on, such as the fire on [name] flame."""
    import bpy
    from kit import g2b
    ob = bpy.data.objects.new(name, None)
    ob.location = g2b(*at)
    ob.scale = (scale, scale, scale)
    bpy.context.scene.collection.objects.link(ob)


def war_banner(m, at, cloth, h=1.7):
    """A tall pole with a horned skull on top and a long cloth hanging from a crossbar."""
    x, y, z = at
    dark = cloth + "_dark"
    m.cyl("darkwood", (x, y, z), 0.05, h, n=8, rot=(0, 0, -3), bevel=0.0)
    m.box("darkwood", (x, y + h - 0.2, z), (0.62, 0.06, 0.06), bevel=0.015)
    m.box(cloth, (x, y + h - 0.62, z + 0.07), (0.52, 0.8, 0.04), bevel=0.01)
    # A ragged foot: three tongues of cloth.
    for i in (-1, 0, 1):
        m.cone(dark, (x + i * 0.17, y + h - 1.02, z + 0.07), 0.09, 0.2, n=4, rot=(180, 45, 0))
    m.ball("bone", (x, y + h - 0.6, z + 0.1), 0.1, squash=(1, 0.9, 0.5), detail=1)
    for side in (-1, 1):
        m.ball("black", (x + side * 0.035, y + h - 0.59, z + 0.145), 0.025, detail=1)
    m.ball("bone", (x, y + h + 0.08, z), 0.12, squash=(1.1, 0.95, 1), detail=1)
    for side in (-1, 1):
        m.ball("blight", (x + side * 0.045, y + h + 0.09, z + 0.1), 0.025, detail=1)
        m.cone("bone", (x + side * 0.1, y + h + 0.12, z), 0.04, 0.24, n=6, rot=(0, 0, side * -55))


def spear_rack(m, x, z):
    """Spears leant on a crossbar between two posts."""
    for side in (-1, 1):
        m.cyl("darkwood", (x + side * 0.22, 0, z), 0.03, 0.42, n=6, bevel=0.0)
    m.box("darkwood", (x, 0.38, z), (0.5, 0.05, 0.05), bevel=0.01)
    for i in range(4):
        sx = x - 0.18 + i * 0.12
        m.cyl("darkwood", (sx, 0, z + 0.12), 0.018, 0.78, n=5, rot=(-12, 0, (i - 1.5) * 4), bevel=0.0)
        m.cone("steel", (sx + (i - 1.5) * 0.05, 0.75, z - 0.04), 0.035, 0.13, n=5, rot=(-12, 0, (i - 1.5) * 4))


def ladder(m, at, yaw):
    """A scaling ladder lying on the ground, ready for the wall."""
    with m.at(*at):
        a = math.radians(yaw)
        for side in (-1, 1):
            ox, oz = math.cos(a) * 0.14 * side, -math.sin(a) * 0.14 * side
            m.box("wood", (ox, 0.03, oz), (0.05, 0.05, 1.1), rot=(0, yaw, 0), bevel=0.01)
        for k in range(5):
            t = (k - 2) * 0.22
            m.box("darkwood", (math.sin(a) * t, 0.04, math.cos(a) * t), (0.3, 0.035, 0.04), rot=(0, yaw, 0), bevel=0.0)


def stakes(m, pts, h=0.42):
    """Sharpened stakes driven in at a lean, the camp's own fence."""
    for i, (x, z, lean) in enumerate(pts):
        hh = h * (0.85 + 0.15 * (i % 3) / 2)
        m.cyl("darkwood", (x, 0, z), 0.035, hh, n=7, rot=(lean, 0, 0), bevel=0.0)
        m.cone("bone", (x, hh * math.cos(math.radians(lean)) - 0.01, z + hh * math.sin(math.radians(lean))), 0.035, 0.1, n=7, rot=(lean, 0, 0))


def siege(raid=False):
    """The middle of the raider camp outside the Hearth: the campfire, the war banner, the weapons
    and the ladders for the wall. With [raid] the banners turn crimson and a second one goes up."""
    m = Mark("lm_siege_raid" if raid else "lm_siege")
    fire_pit(m, 0, 0.25)
    war_banner(m, (0.45, 0, -0.45), "crimson" if raid else "rot")
    if raid:
        war_banner(m, (-0.5, 0, -0.6), "crimson", h=1.45)
    spear_rack(m, -0.1, -0.7)
    ladder(m, (-0.65, 0, 0.6), 70)
    if raid:
        ladder(m, (0.15, 0, 1.0), 100)
    stakes(m, [(0.85, -0.1, -14), (0.95, 0.25, -10), (0.9, 0.6, -6), (0.75, -0.45, -16)])
    for i, (x, y, z) in enumerate(((0.35, 0.04, 0.7), (0.5, 0.04, 0.62), (0.42, 0.12, 0.66))):
        m.box("iron", (x, y, z), (0.16, 0.08, 0.09), rot=(0, 25, 0), bevel=0.02)
    m.join()


def siege_ash():
    """The camp once the village has held: the fire gone cold, the banner thrown down and broken."""
    m = Mark("lm_siege_ash")
    fire_pit(m, 0, 0.25, lit=False)
    m.cyl("darkwood", (0.2, 0.05, -0.45), 0.05, 1.3, n=8, rot=(90, 75, 0), bevel=0.0)
    m.box("rot", (-0.7, 0.03, -0.35), (0.5, 0.04, 0.42), rot=(0, 18, 4), bevel=0.01)
    m.ball("bone", (-0.75, 0.08, -0.12), 0.1, squash=(1.1, 0.9, 1), detail=1)
    for i, (x, z, lean) in enumerate(((0.85, -0.1, 40), (0.95, 0.35, -25))):
        m.cyl("darkwood", (x, 0, z), 0.045, 0.24, n=7, rot=(lean, 30 * i, 0), bevel=0.0)
    m.join()


def landmark(name, taken=False):
    """Builds one landmark at the origin."""
    m = Mark(f"lm_{name}")
    BUILD[name](m, taken)
    m.join()


def flag():
    """The banner a taken place flies, standing at the origin."""
    m = Mark("lm_flag")
    banner(m, (0, 0, 0), 1.0)
    m.join()


def ring():
    """The gold ring the map draws round the picked place."""
    m = Mark("lm_ring")
    n = 48
    for k in range(n):
        a = k * 2 * math.pi / n
        m.box("gold", (math.cos(a) * 2.6, 0.06, math.sin(a) * 2.6), (0.16, 0.1, 2 * math.pi * 2.6 / n + 0.02),
              rot=(0, -math.degrees(a), 0), bevel=0.0)
    m.join()
