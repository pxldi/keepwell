"""The village's defences in the new direction (docs/ART.md): the tower, the air post, the ember
mortar, the patrol post and the outpost. They wear slate blue, on the cap or on the trim of one with no roof.

The parts a battle moves hang on empties named pivot_<part> (godot/battle.gd): the tower's archer
and the arrow on its string, the air post's crossbow, the mortar's mount, barrel and banner.
"""
import math

from kit import Model, g2b
from parts import INK_NONE, INK_TRIM, PAD, ROOFS, banner_pole, cask, cone_roof, finial, lamp, lit_window, lodge, pad, pennant, plank_door

FLAT = math.cos(math.radians(22.5))  # an eight-sided shaft's flat face is this much of its corner radius from the middle


def pivot(m, name, at, parts):
    """Joins parts into one mesh hung on an empty named pivot_<name> at at, so the game can turn
    them about that point. The mesh stays out of the model's final join, and its ink hull follows
    it onto the empty (kit.ink)."""
    import bpy
    from mathutils import Matrix
    ob = m.join(f"{m.name}.{name}", parts)
    m.parts.remove(ob)
    e = bpy.data.objects.new(f"pivot_{name}", None)
    e.location = g2b(*at)
    bpy.context.scene.collection.objects.link(e)
    ob.parent = e
    ob.matrix_parent_inverse = Matrix.Translation(g2b(*at)).inverted()
    return ob


def since(m, n):
    """The parts added to m after it held n."""
    return m.parts[n:]


def archer(m, x, y, z, k=0.8):
    """The tower's archer, standing at (x, y, z) and facing out along the diagonal the camera looks
    down: a moss hood over a wicker face, a bow in the left hand. Its arrow and drawing hand are a
    part of their own, pivot_nock, which the game draws back and looses (godot/battle.gd). k sizes
    the figure, which is drawn at a troop's proportions."""
    c, s = math.cos(math.radians(45)), math.sin(math.radians(45))

    def at(lx, ly, lz):
        # Local +z is the way the archer faces; turned 45 degrees it looks to +x and +z.
        return (x + k * (lx * c + lz * s), y + k * ly, z + k * (-lx * s + lz * c))

    def size(*v):
        return tuple(k * a for a in v)

    n = len(m.parts)
    m.block("oak_dark", at(0, 0.06, 0), size(0.1, 0.12, 0.08), top=(0.9, 0.9), rot=(0, 45, 0), bevel=0.0, ink=INK_TRIM)
    m.block("moss", at(0, 0.17, 0), size(0.15, 0.12, 0.11), top=(0.8, 0.8), rot=(0, 45, 0), bevel=0.02, ink=INK_TRIM)
    m.rock("wicker", at(0, 0.265, 0.01), k * 0.055, squash=(1, 1, 1), seed=3, rough=0.0, ink=INK_TRIM)
    m.rock("moss_dark", at(0, 0.29, -0.015), k * 0.065, squash=(1.05, 0.9, 1.0), seed=5, rough=0.05, ink=INK_TRIM)
    m.block("amber", at(0, 0.268, 0.058), size(0.06, 0.018, 0.012), rot=(0, 45, 0), bevel=0.0, ink=INK_NONE)
    # The bow arm reaches forward on the left, the bow stands upright in its hand.
    m.strut("moss", at(0.07, 0.2, 0.0), at(0.07, 0.2, 0.1), k * 0.045, bevel=0.0, ink=INK_TRIM)
    for a, b in (((0.07, 0.07, 0.08), (0.07, 0.15, 0.12)), ((0.07, 0.15, 0.12), (0.07, 0.25, 0.12)), ((0.07, 0.25, 0.12), (0.07, 0.33, 0.08))):
        m.strut("oak", at(*a), at(*b), 0.035, bevel=0.0, ink=INK_TRIM)
    m.strut("bone", at(0.07, 0.075, 0.075), at(0.07, 0.325, 0.075), 0.02, bevel=0.0, ink=INK_NONE)
    pivot(m, "archer", (x, y, z), since(m, n))
    n = len(m.parts)
    m.strut("oak_pale", at(0.06, 0.2, -0.02), at(0.07, 0.2, 0.15), 0.025, bevel=0.0, ink=INK_NONE)
    m.block("steel", at(0.07, 0.2, 0.16), (0.035, 0.035, 0.04), top=(0.1, 0.1), rot=(90, 45, 0), bevel=0.0, ink=INK_NONE)
    m.strut("moss", at(-0.06, 0.21, 0.0), at(0.05, 0.2, 0.0), k * 0.045, bevel=0.0, ink=INK_TRIM)
    pivot(m, "nock", (x, y, z), since(m, n))


def tower(level):
    """A watch tower on one tile under a slate-blue cap, with a lit lookout under it. Level 1 is a
    plank shaft, level 2 stands on stone to half its height, and level 3 is stone with a gold band
    and a gold finial. Level 4 keeps that shape, takes the stone band's colours in build.py and
    hangs a banner."""
    tier = min(level, 3)
    m = Model(f"tower_{level}")
    pad(m, 1)
    floor = (0.6, 0.8, 0.98)[tier - 1]
    stone = (0.0, floor * 0.5, floor)[tier - 1]
    if stone:
        m.lathe(["fieldstone", "fieldstone_dark"], (0, PAD, 0), [(0.3, 0), (0.3 - 0.06 * stone / floor, stone), (0, stone)], n=8, turn=22.5)
    if tier < 3:
        r0 = 0.3 - 0.06 * stone / floor - (0.02 if stone else 0.0)
        m.lathe("oak", (0, PAD + stone, 0), [(r0, 0), (0.23, floor - stone), (0, floor - stone)], n=8, turn=22.5)
        m.lathe("oak_dark", (0, PAD + stone + (floor - stone) * 0.45, 0), [(0.27, 0), (0.265, 0.06)], n=8, turn=22.5, ink=INK_NONE)
    else:
        m.lathe(["hearthgold", "hearthgold_dark"], (0, PAD + floor * 0.62, 0), [(0.275, 0), (0.27, 0.06)], n=8, turn=22.5, ink=INK_NONE)
    # The lookout juts out over the shaft, with a lit slit on each face the camera sees.
    look = "oak_dark" if tier < 3 else "fieldstone_dark"
    m.lathe(look, (0, PAD + floor - 0.02, 0), [(0.23, 0), (0.31, 0.08), (0.31, 0.26), (0, 0.26)], n=8, turn=22.5)
    m.block("lamplight", (0, PAD + floor + 0.15, 0.31 * FLAT), (0.11, 0.1, 0.03), bevel=0.0, ink=INK_NONE)
    m.block("lamplight", (0.31 * FLAT, PAD + floor + 0.15, 0), (0.03, 0.1, 0.11), bevel=0.0, ink=INK_NONE)
    cone_roof(m, *ROOFS["army"], (0, PAD + floor + 0.22, 0), 0.345, 0.38, n=8, turn=22.5, skirt=(0.08, 0.04), knob=tier < 3)
    if tier == 3:
        finial(m, 0, PAD + floor + 0.64, 0)
    plank_door(m, 0.29 * FLAT, PAD, 0, w=0.16, h=0.3, facing="x", step=False)
    if level > 3:
        pennant(m, 0, PAD + floor - 0.12, 0.275 * FLAT, h=0.2, w=0.13)
    # A small balcony on the face the camera looks at, under the lookout, where the archer stands.
    deck = PAD + floor - 0.14
    m.block("oak_dark", (0.2, deck - 0.02, 0.2), (0.18, 0.05, 0.2), rot=(0, 45, 0), bevel=0.0, ink=INK_TRIM)
    m.strut("oak_dark", (0.14, deck - 0.2, 0.14), (0.24, deck - 0.03, 0.24), 0.05, bevel=0.0, ink=INK_TRIM)
    archer(m, 0.2, deck, 0.2)
    m.join()
    return m


def airpost(level):
    """The air post on one tile: an open deck with a great crossbow tilted at the sky, for bats and
    other fliers, its bow painted slate blue. Timber legs at level 1, a stone base at 2, and stone
    with a gold band and a banner at 3."""
    m = Model(f"airpost_{level}")
    pad(m, 1)
    floor = (0.68, 0.88, 1.08)[level - 1]
    if level == 1:
        for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            m.strut("oak_dark", (sx * 0.27, PAD, sz * 0.27), (sx * 0.22, PAD + floor, sz * 0.22), 0.1, bevel=0.0)
        m.strut("oak_dark", (-0.25, PAD + 0.12, 0.27), (0.22, PAD + floor - 0.12, 0.25), 0.07, bevel=0.0, ink=INK_TRIM)
        m.strut("oak_dark", (0.27, PAD + 0.12, 0.25), (0.25, PAD + floor - 0.12, -0.22), 0.07, bevel=0.0, ink=INK_TRIM)
    else:
        m.block("fieldstone", (0, PAD + floor / 2, 0), (0.6, floor, 0.6), top=(0.8, 0.8), bevel=0.03)
        if level == 3:
            m.block("hearthgold", (0, PAD + floor * 0.7, 0), (0.54, 0.06, 0.54), bevel=0.0, ink=INK_NONE)
            pennant(m, 0, PAD + floor * 0.62, 0.28, h=0.22, w=0.14)
        plank_door(m, 0.29, PAD, 0, w=0.16, h=0.28, facing="x", step=False)
    y = PAD + floor
    m.block("slate_dark", (0, y, 0), (0.69, 0.07, 0.69), bevel=0.0)
    m.block("oak", (0, y + 0.06, 0), (0.62, 0.06, 0.62), bevel=0.0, ink=INK_TRIM)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        m.block("oak_dark", (sx * 0.27, y + 0.17, sz * 0.27), (0.1, 0.18, 0.1), top=(0.7, 0.7), bevel=0.0, ink=INK_TRIM)
    # The crossbow: a stock aimed up towards the camera's right, a bow across it and a bolt on it.
    # It turns on its post as one piece (pivot_bow).
    y += 0.09
    m.lathe("oak_dark", (0, y, 0), [(0.11, 0), (0.07, 0.14), (0, 0.14)], n=6, ink=INK_TRIM)
    n = len(m.parts)
    a, b = (-0.16, y + 0.1, 0.1), (0.2, y + 0.44, -0.12)
    m.strut("oak", a, b, 0.1, bevel=0.0)
    cx, cy, cz = (a[0] * 0.3 + b[0] * 0.7, a[1] * 0.3 + b[1] * 0.7, a[2] * 0.3 + b[2] * 0.7)
    m.strut("slate", (cx - 0.12, cy - 0.02, cz - 0.22), (cx + 0.12, cy + 0.02, cz + 0.22), 0.085, bevel=0.0)
    m.block("steel", (b[0] + 0.03, b[1] + 0.04, b[2] - 0.02), (0.07, 0.12, 0.07), top=(0.2, 0.2), rot=(25, 0, -40), bevel=0.0, ink=INK_TRIM)
    pivot(m, "bow", (0, y + 0.14, 0), since(m, n))
    m.join()
    return m


def mortar():
    """The ember mortar, two tiles, built in the stone band it opens in: a round granite drum under
    a slate coping, a fat iron barrel tilted at the sky with embers glowing in its mouth, a stack
    of shot beside it and one banner."""
    m = Model("mortar")
    pad(m, 2)
    m.lathe(["granite", "granite", "granite_dark"], (0, PAD, 0), [(0.76, 0), (0.7, 0.4), (0.4, 0.4)], n=12)
    m.lathe(["slate", "slate_dark"], (0, PAD + 0.37, 0), [(0.73, 0), (0.73, 0.08), (0.52, 0.08)], n=12, ink=INK_TRIM)
    # The barrel turns and tips on its trunnion (pivot_barrel); the cheeks that hold it turn with
    # it on the drum (pivot_mount). The trunnion lies on the drum's axis, so a turn keeps it in place.
    foot, tip = (-0.08, PAD + 0.36, -0.08), (0.22, PAD + 1.02, 0.22)
    trunnion = (0.0, PAD + 0.56, 0.0)
    n = len(m.parts)
    m.log(foot, tip, 0.27, bark="iron", cut="iron", n=10)
    band = [f + (t - f) * 0.86 for f, t in zip(foot, tip)]
    m.log(band, [f + (t - f) * 1.02 for f, t in zip(foot, tip)], 0.32, bark="iron", cut="black", n=10, ink=INK_TRIM)
    m.log([f + (t - f) * 0.99 for f, t in zip(foot, tip)], [f + (t - f) * 1.035 for f, t in zip(foot, tip)], 0.2, bark="ember", cut="ember", n=10, ink=INK_NONE)
    pivot(m, "barrel", trunnion, since(m, n))
    n = len(m.parts)
    for sx in (-1, 1):
        m.block("oak_dark", (0.08 + sx * 0.3, PAD + 0.56, 0.08 - sx * 0.3), (0.16, 0.36, 0.3), top=(0.7, 0.7), rot=(0, 45, 0), bevel=0.0, ink=INK_TRIM)
    pivot(m, "mount", (0.0, PAD + 0.4, 0.0), since(m, n))
    # Ember shot stacked where the camera sees it.
    for i, (x, y, z) in enumerate(((0.56, 0.08, 0.6), (0.72, 0.08, 0.5), (0.63, 0.2, 0.55))):
        m.rock("iron", (x, PAD + y, z), 0.09, squash=(1, 1, 1), seed=40 + i, rough=0.06, ink=INK_TRIM)
    m.rock("ember", (0.66, PAD + 0.23, 0.58), 0.035, squash=(1, 1, 1), seed=44, rough=0.0, ink=INK_NONE)
    # The banner swings on its pole in a battle (pivot_flag); the pole stays.
    n = len(m.parts)
    banner_pole(m, -0.62, 0.66, 0.74)
    pivot(m, "flag", (-0.62, PAD + 0.74 - 0.05, 0.66), since(m, n + 1))
    m.join()
    return m


def outpost():
    """A built-up campaign place on three tiles, in the stone band of Blaze: a granite watch house
    under slate, a round lookout at its corner under the tower's cap, banners and a lantern."""
    m = Model("outpost")
    pad(m, 3)
    with m.at(-0.3, 0, -0.3):
        b = lodge(m, 1.5, 1.04, 0.8, 0.68, *ROOFS["army"], layers=2, wall="granite", posts=False, shutters=ROOFS["army"][1])
        plank_door(m, b.door_x, PAD, -0.1, h=0.44, facing="x")
        for x in (-0.44, -0.04):
            lit_window(m, x, PAD + 0.42, b.side, w=0.18, h=0.2, frame="granite_dark", shutters="slate_dark")
        pennant(m, -0.24, 0.7, b.side, h=0.2, w=0.15)
    # The lookout on the corner the camera faces.
    lx, lz, r, h = 0.56, 0.44, 0.34, 0.98
    m.lathe(["granite", "granite_dark"], (lx, PAD, lz), [(r + 0.04, 0), (r - 0.04, h), (0, h)], n=8, turn=22.5)
    m.lathe("granite_dark", (lx, PAD + h - 0.02, lz), [(r - 0.04, 0), (r + 0.05, 0.08), (r + 0.05, 0.22), (0, 0.22)], n=8, turn=22.5)
    m.block("lamplight", (lx, PAD + h + 0.12, lz + (r + 0.05) * FLAT), (0.12, 0.1, 0.03), bevel=0.0, ink=INK_NONE)
    m.block("lamplight", (lx + (r + 0.05) * FLAT, PAD + h + 0.12, lz), (0.03, 0.1, 0.12), bevel=0.0, ink=INK_NONE)
    cone_roof(m, *ROOFS["army"], (lx, PAD + h + 0.18, lz), r + 0.1, 0.44, n=8, turn=22.5, knob=False)
    finial(m, lx, PAD + h + 0.66, lz)
    m.strut("oak_dark", (1.1, PAD, -0.5), (1.1, PAD + 0.6, -0.5), 0.08, bevel=0.0)
    lamp(m, 1.1, PAD + 0.74, -0.5)
    banner_pole(m, -1.0, 1.05, 0.8)
    banner_pole(m, 1.08, 1.0, 0.8)
    m.join()
    return m


def patrol_post(level):
    """The patrol post on two tiles: a guardhouse under slate on the right of the view, and on the
    left a timber gate under a little slate cap with a lantern hanging in it, where the post's clay
    brutes go out on their round (core/Patrol.kt). Level 2 stands the house on a stone foot with
    shutters and the gate posts on stone; level 3 puts a stone ground floor under it, a gold
    finial, a gold knob on the gate's cap and a banner."""
    m = Model(f"patrolpost_{level}")
    pad(m, 2)
    eave = (0.5, 0.66, 0.77)[level - 1]
    with m.at(0.0, 0, -0.3):
        b = lodge(m, 1.0, 0.84, eave, (0.64, 0.64, 0.64)[level - 1], *ROOFS["army"], foot=(0.0, 0.2, 0.42)[level - 1], layers=level,
                  shutters=ROOFS["army"][1] if level > 1 else None)
        plank_door(m, b.door_x, PAD, -0.04, h=0.36 if level == 1 else 0.42, facing="x")
        if level == 3:
            finial(m, b.ridge - 0.02, b.top + 0.04, 0)
            pennant(m, 0.16, eave - 0.08, b.side, h=0.22, w=0.16)
    # The gate stands square to the camera's view, clear of the house in it.
    mx, mz = -0.42, 0.46
    ux, uz = math.sqrt(0.5), -math.sqrt(0.5)
    px, pz = -uz, ux
    half = 0.25
    top = PAD + (0.74, 0.82, 0.9)[level - 1]
    for s in (-1, 1):
        x, z = mx + s * ux * half, mz + s * uz * half
        if level > 1:
            m.block("fieldstone_dark" if level == 2 else "fieldstone", (x, PAD + 0.08, z), (0.2, 0.16, 0.2), top=(0.85, 0.85), bevel=0.02, ink=INK_TRIM)
        m.strut("oak_dark", (x, PAD, z), (x, top, z), 0.1, bevel=0.0)
    reach = half + 0.1
    m.strut("oak", (mx - ux * reach, top - 0.04, mz - uz * reach), (mx + ux * reach, top - 0.04, mz + uz * reach), 0.09, bevel=0.0, ink=INK_TRIM)
    # The cap: a short slate ridge over the lintel, its eaves overhanging front and back.
    end = reach + 0.03
    m.hull("slate", [(mx + ux * t + px * w, y, mz + uz * t + pz * w)
                     for t in (-end, end) for w, y in ((-0.14, top), (-0.14, top + 0.04), (0.0, top + 0.15), (0.14, top + 0.04), (0.14, top))])
    m.log((mx - ux * (end + 0.02), top + 0.15, mz - uz * (end + 0.02)), (mx + ux * (end + 0.02), top + 0.15, mz + uz * (end + 0.02)), 0.04,
          bark="slate_dark", cut="slate_dark", ink=INK_TRIM)
    if level == 3:
        m.lathe("hearthgold", (mx, top + 0.17, mz), [(0.04, 0), (0.05, 0.05), (0, 0.1)], n=6, ink=INK_TRIM)
    lamp(m, mx, top - 0.1, mz)
    if level > 1:
        cask(m, 0.56, PAD, 0.5)
    m.join()
    return m
