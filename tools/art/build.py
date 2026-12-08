"""Builds Keepwell's models with Blender and writes them as GLB files.

    heavy blender -b --factory-startup --python tools/art/build.py -- <out-dir> [name ...] [--preview <dir>]

With names, builds only those models. With --preview, also renders each model from the game's
camera angle to <dir>/<name>.png (and the clips of animated ones as a strip).
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

import army  # noqa: E402
import buildings  # noqa: E402
import campaign  # noqa: E402
import defence  # noqa: E402
import habits  # noqa: E402
import heroes  # noqa: E402
import landmarks  # noqa: E402
import keepsakes  # noqa: E402
import kit  # noqa: E402
import sites  # noqa: E402
import terrain  # noqa: E402
import traps  # noqa: E402
import units  # noqa: E402
import village  # noqa: E402
import villagers  # noqa: E402
import walls  # noqa: E402
import wilds  # noqa: E402

# Buildings that upgrade get one model per level, <kind>_<level>; docs/ART.md caps each level lower.
LEVELS = {"hall": 5, "house": 4, "camp": 3, "farm": 4, "lumber": 4, "quarry": 4, "library": 4, "barracks": 3, "tower": 4,
          "forge": 2, "shrine": 3, "airpost": 3, "patrolpost": 3, "granary": 4, "timberyard": 4, "emberchest": 4, "stoneworks": 2}
# From level 4 on a building keeps its level 3 shape and height and changes material in bands
# (docs/CONTENT.md): level 4 opens the stone band. Timber and plaster turn to stone, and stone to a
# cool blue-grey granite, so the band reads at phone size; the signature roofs and caps stay.
BAND = 3
STONE_BAND = {"plaster": "stone", "plaster_shade": "stone_dark", "plaster_rose": "marble", "plaster_rose_shade": "marble_dark",
              "beam": "granite_dark", "darkwood": "granite_dark", "wood": "granite",
              "stone": "granite", "stone_dark": "granite_dark", "cobble": "granite", "hearth_white": "hearth_flame",
              # The new direction's names: daub turns to field stone, framing and field stone to granite.
              "daub": "fieldstone", "daub_rose": "marble", "oak_dark": "granite_dark", "fieldstone": "granite", "fieldstone_dark": "granite_dark"}
# Kinds whose older builder in buildings.py drew its own level 4. The builders in REMADE replace
# all of these below and draw every level themselves.
OWN_BAND = {"farm", "lumber", "quarry", "library"}
MODELS = {f"{kind}_{n}": (lambda kind=kind, n=n: getattr(buildings, kind)(n if kind in OWN_BAND else min(n, BAND)))
          for kind, top in LEVELS.items() for n in range(1, top + 1)}
# The Hearth is a ring with the game's fire in it (godot/fire.gd), so Flame gets its own grander ring;
# the stone band still turns it to granite.
MODELS["hall_4"] = lambda: buildings.hall(4)
MODELS["hall_5"] = lambda: buildings.hall(5)
# Goal buildings (core/Goals.kt), named as core's Models.model names them: the kind in lower case.
GOALS = {"belltower": habits.bell_tower, "trainingyard": habits.training_yard, "scriptorium": habits.scriptorium,
         "standingstone": habits.standing_stone}
# Goal buildings grow with the Hearth to level 5; levels 4 and 5 keep the level 3 shape in the stone band.
LEVELS.update({kind: 5 for kind in GOALS})
MODELS.update({f"{kind}_{n}": (lambda f=f, n=n: f(n)) for kind, f in GOALS.items() for n in range(1, 6)})
MODELS.update({
    "watermill": buildings.watermill, "lantern": buildings.lantern,
    "den": sites.den, "rocks": sites.rocks, "hut": sites.hut, "tent": sites.tent, "bigtent": sites.bigtent,
    "watchtower": sites.watchtower, "storehouse": sites.storehouse, "stonetower": sites.stonetower,
    "mill": sites.mill, "fordtower": sites.fordtower, "keep": sites.keep, "chapel": sites.chapel,
    "castle": sites.castle, "nest": sites.nest,
    "rubble_1": lambda: sites.rubble(1), "rubble_2": lambda: sites.rubble(2), "rubble_3": lambda: sites.rubble(3),
    "ground": terrain.village_ground, "field": terrain.field,
    "clay_brute": units.clay_brute, "wicker_archer": units.wicker_archer, "moss_colossus": units.moss_colossus,
    "fog_wolf": units.fog_wolf, "rot_imp": units.rot_imp, "bog_slinger": units.bog_slinger,
    "mire_troll": units.mire_troll, "blight_champion": units.blight_champion, "blight_king": units.blight_king,
    "bog_spider": units.bog_spider, "bat_swarm": units.bat_swarm, "bog_spiderling": units.bog_spiderling,
    "mire_mother": units.mire_mother, "lantern_wisp": units.lantern_wisp, "stone_ram": units.stone_ram, "keeper": heroes.keeper, "bark_shield": units.bark_shield, "wicker_slinger": units.wicker_slinger,
    "rot_sapper": units.rot_sapper, "bog_hurler": units.bog_hurler,
    "mortar": buildings.mortar, "outpost": buildings.outpost, "loft": buildings.loft,
})
MODELS.update({"trader_cart": habits.trader_cart})
# One villager per habit, by its goal (villagers.py).
MODELS.update(villagers.MODELS)
MODELS.update({
    "trap_spike": lambda: traps.spike(False), "trap_spike_sprung": lambda: traps.spike(True),
    "trap_fire": lambda: traps.fire_jar(False), "trap_fire_sprung": lambda: traps.fire_jar(True),
})
MODELS.update({
    "keepsake_statue": keepsakes.statue, "keepsake_fountain": keepsakes.fountain,
    "keepsake_banner": keepsakes.banner, "keepsake_arch": keepsakes.arch,
})
MODELS.update({f"tuft_{k}": (lambda k=k: terrain.tuft(k)) for k in terrain.TUFTS})
MODELS.update({f"forest_{k}": (lambda k=k: terrain.forest(k)) for k in terrain.FOREST})
# The campaign maps: a landmark per place, the banner of a taken one, the ring round the picked
# one, the trees and the puff of cloud the maps are planted with, and per map its land, the places
# of its woods and its cloud. The first place of each map is open from the start, so it gets no cloud.
MODELS.update({f"lm_{n}": (lambda n=n: landmarks.landmark(n, False)) for n in landmarks.NAMES})
MODELS.update({"lm_flag": landmarks.flag, "lm_ring": landmarks.ring, "map_puff": campaign.puff})
# The raider camp outside the Hearth on both maps: open, with raiders waiting, and burnt out.
MODELS.update({"lm_siege": landmarks.siege, "lm_siege_raid": lambda: landmarks.siege(True), "lm_siege_ash": landmarks.siege_ash})
MODELS.update({f"map_tree_{k}": (lambda k=k: campaign.map_tree(k)) for k in campaign.TREES})
for _map, _first in (("vale", "den"), ("marsh", "reeds")):
    MODELS.update({
        f"{_map}_ground": (lambda m=_map: campaign.ground(m)),
        f"{_map}_trees": (lambda m=_map: campaign.trees(m)),
        f"{_map}_clouds": (lambda m=_map, f=_first: campaign.clouds(m, {f})),
    })
# Raider sites and rubble were drawn before the grass margin; they are narrowed to fit it in the
# build. Village buildings are drawn to fit and fail the check instead.
FIT = {"den", "rocks", "hut", "tent", "bigtent", "watchtower", "storehouse", "stonetower", "mill", "fordtower",
       "keep", "chapel", "castle", "nest", "rubble_1", "rubble_2", "rubble_3"}


# The village's kinds (docs/ART.md): each builder draws every level of its kind, so a building
# keeps its style as it grows. PILOTS holds these and the single models that replace the older
# builders of buildings.py in MODELS.
REMADE = {"hall": village.hall, "house": village.house, "farm": village.farm, "lumber": village.mine, "granary": village.granary,
          "timberyard": village.timberyard, "emberchest": village.emberchest, "quarry": village.quarry, "library": village.library}
REMADE.update({"tower": defence.tower, "airpost": defence.airpost, "patrolpost": defence.patrol_post})
REMADE.update({"camp": army.camp, "barracks": army.barracks, "stoneworks": army.stoneworks, "shrine": army.shrine, "forge": army.forge})
PILOTS = {f"{kind}_{n}": (lambda f=f, n=n: f(n)) for kind, f in REMADE.items() for n in range(1, LEVELS[kind] + 1)}
PILOTS.update({"watermill": village.watermill, "loft": army.loft, "mortar": defence.mortar, "outpost": defence.outpost})
PILOTS.update({name: MODELS[name] for name in MODELS if name.startswith(("keepsake_", "trader_cart") + tuple(GOALS))})
PILOTS.update({name: MODELS[name] for name in FIT})
PILOTS.update({name: MODELS[name] for name in MODELS if name.startswith(("lm_", "map_tree_"))})
PILOTS.update({name: MODELS[name] for name in ("trap_spike", "trap_spike_sprung", "trap_fire", "trap_fire_sprung")})
MODELS.update(PILOTS)
# The woods' trees are baked without light: the game turns each one and lights it (godot/forest.gdshader).
UNLIT = {f"forest_{k}" for k in terrain.FOREST}
MODELS.update(walls.models())
# Finds and the village's animals (wilds.py). A find fills one tile; an animal turns as it moves.
MODELS.update(wilds.FINDS)
MODELS.update(wilds.CRITTERS)
MODELS.update({"wall_4": lambda: walls.post(3), "wall_4_x": lambda: walls.link(3, True), "wall_4_z": lambda: walls.link(3, False)})


def banded(name):
    """The material swaps a model's level puts on it, past the level 3 shape."""
    kind, level = kind_of(name)
    if level is None and name.startswith("wall_"):
        level = int(name.split("_")[1])
    return STONE_BAND if level and level > BAND else {}

# Models a village or a camp shows more than once get other looks, so a row of them does not
# repeat: _b is mirrored across the x = z diagonal, which keeps the door and the dressing on the
# faces the camera sees; _c swaps colours (and mirrors when asked). Swaps keep each kind's
# signature colour from docs/ART.md. Keyed by kind, so every level gets them.
# kind -> [(suffix, mirror, swaps)].
VARIANTS = {
    "house": [("b", True, {}), ("c", False, {"plaster": "plaster_rose", "plaster_shade": "plaster_rose_shade", "daub": "daub_rose"})],
    # A roof keeps its colour in the new direction, so the pilots' third look is a paler frame.
    "farm": [("b", True, {}), ("c", False, {"thatch": "tile", "thatch_dark": "tile_dark", "oak_dark": "oak", "oak": "oak_pale"})],
    "lumber": [("b", True, {})],
    "quarry": [("b", True, {})],
    "tower": [("b", True, {})],
    "hut": [("b", True, {}), ("c", False, {"bog": "mire", "bog_dark": "mire_dark"})],
    "tent": [("b", True, {}), ("c", True, {"rot": "rot_light", "rot_light": "rot"})],
    "watchtower": [("b", True, {})],
    "storehouse": [("b", True, {}), ("c", False, {"rot": "bog", "rot_light": "bog_dark"})],
    "stonetower": [("b", True, {})],
    "rocks": [("b", True, {})],
}
ANIMATED = {"clay_brute", "wicker_archer", "moss_colossus", "fog_wolf", "rot_imp", "bog_slinger", "mire_troll",
            "blight_champion", "blight_king", "bog_spider", "bat_swarm",
            "bog_spiderling", "mire_mother", "lantern_wisp", "stone_ram", "keeper", "bark_shield", "wicker_slinger",
            "rot_sapper", "bog_hurler"} | set(villagers.MODELS)


# Footprint in tiles of every building and site, by kind; docs/ART.md has the rules check() holds them to.
TILES = {
    "hall": 3, "house": 2, "camp": 3, "farm": 2, "lumber": 2, "quarry": 2, "library": 2, "barracks": 2, "tower": 1, "airpost": 1,
    "forge": 2, "shrine": 2, "patrolpost": 2, "watermill": 2, "belltower": 2, "trainingyard": 2, "scriptorium": 2, "standingstone": 1, "mortar": 2, "outpost": 3,
    "granary": 2, "timberyard": 2, "emberchest": 1, "stoneworks": 2, "loft": 2,
    "keepsake_statue": 1, "keepsake_fountain": 2, "keepsake_banner": 1, "keepsake_arch": 2,
    "den": 2, "rocks": 1, "hut": 2, "tent": 2, "bigtent": 2, "watchtower": 1, "storehouse": 2, "stonetower": 1,
    "mill": 2, "fordtower": 2, "keep": 3, "chapel": 3, "castle": 3, "nest": 3, "rubble_1": 1, "rubble_2": 2, "rubble_3": 3,
    "find_berries": 1, "find_log": 1, "find_mushrooms": 1, "find_boulder": 1, "find_chest": 1,
}
CAP = 1.6  # the main mass of a building at its highest level ends here
STEP = 0.2  # each level below the highest is this much lower
SPAN = 0.25  # a level's main mass ends no further than this below its cap, so levels visibly grow
ACCENT = 0.3  # flags, finials and chimney tops may rise this far over the cap
ACCENT_AREA = 0.09  # per square tile of footprint: how much surface counts as accents, not main mass
MARGIN = 0.15  # grass kept inside the footprint edge: nothing but the ground patch reaches past it
INK_BUILDING, INK_UNIT = 0.03, 0.018
# The Hearth is a ring of stones round a fire the game draws, so it keeps no cap of its own: the
# ring stays under this height at every level and the flame rises over it (docs/ART.md, Height).
HEARTH_TOP = 0.75


def kind_of(name):
    """The kind a model belongs to and its level: house_2 -> (house, 2), keep -> (keep, None)."""
    base, _, n = name.rpartition("_")
    if base in LEVELS and n.isdigit():
        return base, int(n)
    return name, None


def cap_of(name):
    kind, level = kind_of(name)
    return CAP - STEP * max(0, min(LEVELS[kind], BAND) - level) if level else CAP


def check(name):
    """Returns what breaks the height and footprint rules, or an empty list."""
    import bpy
    kind, level = kind_of(name)
    tiles = TILES.get(kind)
    if tiles is None:
        return []
    half = tiles / 2 - MARGIN
    cap = cap_of(name)
    top, wide, far, faces = 0.0, 0.0, None, []
    for ob in bpy.context.scene.objects:
        if ob.type != "MESH" or ob.name.endswith(".patch"):
            continue
        mw = ob.matrix_world
        for v in ob.data.vertices:
            p = mw @ v.co
            top = max(top, p.z)
            if max(abs(p.x), abs(p.y)) > wide:
                wide, far = max(abs(p.x), abs(p.y)), (p.x, p.z, -p.y)
        faces += [((mw @ f.center).z, f.area) for f in ob.data.polygons]
    # The main mass ends where the surface above it grows past what accents may have.
    mass, above = 0.0, 0.0
    for z, area in sorted(faces, reverse=True):
        above += area
        if above > max(0.2, ACCENT_AREA * tiles * tiles):
            mass = z
            break
    bad = []
    if kind == "hall":
        if top > HEARTH_TOP + 1e-3:
            bad.append(f"ring top {top:.2f} over {HEARTH_TOP:.2f}")
        if wide > half + 1e-3:
            bad.append(f"reaches {wide:.2f} from the centre, allowed {half:.2f} on {tiles} tiles")
        return bad
    if top > cap + ACCENT + 1e-3:
        bad.append(f"top {top:.2f} over {cap + ACCENT:.2f}")
    if mass > cap + 1e-3:
        bad.append(f"main mass ends at {mass:.2f}, over {cap:.2f}")
    if level and mass < cap - SPAN:
        bad.append(f"main mass ends at {mass:.2f}, more than {SPAN} under the level's cap {cap:.2f}")
    if wide > half + 1e-3:
        bad.append(f"reaches {wide:.2f} from the centre at x,y,z {far[0]:.2f},{far[1]:.2f},{far[2]:.2f}, allowed {half:.2f} on {tiles} tiles")
    return bad


def main(argv):
    args = argv[argv.index("--") + 1:] if "--" in argv else []
    preview = None
    if "--preview" in args:
        i = args.index("--preview")
        preview = Path(args[i + 1])
        del args[i:i + 2]
    only_check = "--check" in args
    if only_check:
        args.remove("--check")
    out = Path(args[0])
    names = args[1:] or list(MODELS)
    out.mkdir(parents=True, exist_ok=True)
    broken = []
    for name in names:
        variants = VARIANTS.get(kind_of(name)[0], [])
        looks = [(name, False, {})] + [(f"{name}_{suffix}", mirror, swaps) for suffix, mirror, swaps in variants]
        for look, mirror, swaps in looks:
            kit.reset()
            MODELS[name]()
            restyle(mirror, swaps)
            restyle(False, banded(name))
            if name in FIT:
                fit(name)
            bad = check(name)
            if bad:
                broken.append(f"{look}: " + "; ".join(bad))
            if only_check:
                continue
            # The ground's board and a building's patch stay lit, so they take shadows; the rest is cel.
            # The campaign's cloud gets its bands from its own shader (godot/mapcloud.gdshader).
            import bpy
            board = tuple(o.name for o in bpy.context.scene.objects
                          if o.name.endswith((".board", ".patch")) or o.name.startswith("cloud_"))
            kit.cel(upright=name in ANIMATED or name in wilds.CRITTERS, skip=board, planes=True, flat=name in UNLIT)
            # Map trees and the village's woods are planted about 1.6 times their size, so their
            # ink is drawn thinner to match.
            ink = INK_UNIT if name in ANIMATED or name in wilds.CRITTERS else INK_BUILDING / (campaign.TREE_SCALE if name.startswith(("map_tree_", "forest_")) else 1)
            # A tuft's blades are too thin for a rim (terrain.tuft).
            blades = tuple(o.name for o in bpy.context.scene.objects if o.name.endswith(".blades"))
            kit.ink(ink, skip=board + blades)
            if name in UNLIT:
                kit.drop_undersides(-0.75)
                kit.round_normals()
            kit.export(out / f"{look}.glb", animations=name in ANIMATED)
            if name.endswith("_ground") and name[:-len("_ground")] in campaign.MAPS:
                campaign.land(name[:-len("_ground")], out / f"{look}.png")
            if name == "forest_oak":
                # The leaf pattern the woods' shader lays over every crown (godot/forest.gdshader).
                terrain.leaves(out / "forest_leaves.png")
            if preview:
                import preview as pv
                pv.render(look, preview, animated=name in ANIMATED, size=4.6 if kind_of(name)[0] in TILES else None)
            print("built", look)
    if broken:
        raise SystemExit("models break docs/ART.md:\n  " + "\n  ".join(broken))


def fit(name):
    """Narrows a model about its centre until nothing but its patch reaches past the margin."""
    import bpy
    from mathutils import Matrix
    tiles = TILES[kind_of(name)[0]]
    meshes = [o for o in bpy.context.scene.objects if o.type == "MESH" and not o.name.endswith(".patch")]
    wide = max(max(abs((o.matrix_world @ v.co).x), abs((o.matrix_world @ v.co).y)) for o in meshes for v in o.data.vertices)
    k = (tiles / 2 - MARGIN) / wide
    if k >= 1:
        return
    for o in meshes:
        o.data.transform(o.matrix_world)
        o.matrix_world = Matrix.Identity(4)
        o.data.transform(Matrix.Diagonal((k, k, 1, 1)))


def restyle(mirror, swaps):
    """Mirrors every mesh across the x = z diagonal and swaps materials by palette name."""
    import bpy
    from mathutils import Matrix
    # Game (x, y, z) -> (z, y, x) is Blender (x, y, z) -> (-y, -x, z).
    flip = Matrix(((0, -1, 0, 0), (-1, 0, 0, 0), (0, 0, 1, 0), (0, 0, 0, 1)))
    for ob in bpy.context.scene.objects:
        if ob.type != "MESH":
            continue
        if mirror:
            ob.data.transform(ob.matrix_world)
            ob.matrix_world = Matrix.Identity(4)
            ob.data.transform(flip)
            ob.data.flip_normals()
        for slot in ob.material_slots:
            if slot.material and slot.material.name in swaps:
                slot.material = kit.material(swaps[slot.material.name])
    if mirror:
        # A pivot (defence.pivot) moves to where its mesh went; the mesh is in world places, so it
        # hangs on the moved pivot with nothing in between.
        for ob in [o for o in bpy.context.scene.objects if o.type == "EMPTY" and o.parent is None]:
            ob.location = flip.to_3x3() @ ob.location
            for child in ob.children:
                child.matrix_parent_inverse = Matrix.Translation(ob.location).inverted()
                child.matrix_basis = Matrix.Identity(4)


main(sys.argv)
