"""Builds Keepwell's models with Blender and writes them as GLB files.

    heavy blender -b --factory-startup --python tools/art/build.py -- <out-dir> [name ...] [--preview <dir>]

With names, builds only those models. With --preview, also renders each model from the game's
camera angle to <dir>/<name>.png (and the clips of animated ones as a strip).
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

import buildings  # noqa: E402
import kit  # noqa: E402
import sites  # noqa: E402
import terrain  # noqa: E402
import units  # noqa: E402

MODELS = {
    "hall_1": lambda: buildings.hall(1), "hall_2": lambda: buildings.hall(2), "hall_3": lambda: buildings.hall(3),
    "house_1": lambda: buildings.house(1), "house_2": lambda: buildings.house(2),
    "farm": buildings.farm, "lumber": buildings.lumber, "quarry": buildings.quarry, "library": buildings.library,
    "barracks": buildings.barracks, "tower": buildings.tower, "forge": buildings.forge,
    "watermill": buildings.watermill, "wonder": buildings.wonder,
    "den": sites.den, "rocks": sites.rocks, "hut": sites.hut, "tent": sites.tent, "bigtent": sites.bigtent,
    "watchtower": sites.watchtower, "storehouse": sites.storehouse, "stonetower": sites.stonetower,
    "mill": sites.mill, "fordtower": sites.fordtower, "keep": sites.keep, "chapel": sites.chapel,
    "castle": sites.castle,
    "rubble_1": lambda: sites.rubble(1), "rubble_2": lambda: sites.rubble(2), "rubble_3": lambda: sites.rubble(3),
    "ground": terrain.village_ground, "field": terrain.field,
    "clay_brute": units.clay_brute, "wicker_archer": units.wicker_archer, "moss_colossus": units.moss_colossus,
    "fog_wolf": units.fog_wolf, "rot_imp": units.rot_imp, "bog_slinger": units.bog_slinger,
    "mire_troll": units.mire_troll, "blight_king": units.blight_king,
}
# Models a village or a camp shows more than once get other looks, so a row of them does not
# repeat: _b is mirrored across the x = z diagonal, which keeps the door and the dressing on the
# faces the camera sees; _c swaps colours (and mirrors when asked). Swaps keep each kind's
# signature colour from docs/ART.md. name -> [(suffix, mirror, swaps)].
VARIANTS = {
    "house_1": [("b", True, {}), ("c", False, {"plaster": "plaster_rose", "plaster_shade": "plaster_rose_shade"})],
    "house_2": [("b", True, {}), ("c", False, {"plaster": "white", "plaster_shade": "marble_dark"})],
    "farm": [("b", True, {}), ("c", False, {"thatch": "tile", "thatch_dark": "tile_dark"})],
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
            "blight_king"}


# Footprint in tiles of every building and site; docs/ART.md has the rules check() holds them to.
TILES = {
    "hall_1": 3, "hall_2": 3, "hall_3": 3, "house_1": 2, "house_2": 2, "farm": 2, "lumber": 2, "quarry": 2,
    "library": 2, "barracks": 2, "tower": 1, "forge": 2, "watermill": 2, "wonder": 3,
    "den": 2, "rocks": 1, "hut": 2, "tent": 2, "bigtent": 2, "watchtower": 1, "storehouse": 2, "stonetower": 1,
    "mill": 2, "fordtower": 2, "keep": 3, "chapel": 3, "castle": 3, "rubble_1": 1, "rubble_2": 2, "rubble_3": 3,
}
MASS_TOP = 1.6  # the main mass of every building ends here
ACCENT_TOP = 1.9  # flags, finials and chimney tops may reach this
ACCENT_AREA = 0.35  # how much surface may stand above MASS_TOP
EAVES = 0.15  # how far anything may reach past the footprint edge
INK_BUILDING, INK_UNIT = 0.03, 0.018


def check(name):
    """Returns what breaks the height and footprint rules, or an empty list."""
    import bpy
    tiles = TILES.get(name)
    if tiles is None:
        return []
    half = tiles / 2 + EAVES
    top, wide, above = 0.0, 0.0, 0.0
    for ob in bpy.context.scene.objects:
        if ob.type != "MESH":
            continue
        me = ob.data
        mw = ob.matrix_world
        for v in me.vertices:
            p = mw @ v.co
            top = max(top, p.z)
            wide = max(wide, abs(p.x), abs(p.y))
        for f in me.polygons:
            if (mw @ f.center).z > MASS_TOP:
                above += f.area
    bad = []
    if top > ACCENT_TOP + 1e-3:
        bad.append(f"top {top:.2f} over {ACCENT_TOP}")
    if above > ACCENT_AREA:
        bad.append(f"{above:.2f} of surface over {MASS_TOP}, allowed {ACCENT_AREA}")
    if wide > half + 1e-3:
        bad.append(f"reaches {wide:.2f} from the centre, allowed {half:.2f} on {tiles} tiles")
    return bad


def main(argv):
    args = argv[argv.index("--") + 1:] if "--" in argv else []
    preview = None
    if "--preview" in args:
        i = args.index("--preview")
        preview = Path(args[i + 1])
        del args[i:i + 2]
    out = Path(args[0])
    names = args[1:] or list(MODELS)
    out.mkdir(parents=True, exist_ok=True)
    broken = []
    for name in names:
        looks = [(name, False, {})] + [(f"{name}_{suffix}", mirror, swaps) for suffix, mirror, swaps in VARIANTS.get(name, [])]
        for look, mirror, swaps in looks:
            kit.reset()
            MODELS[name]()
            restyle(mirror, swaps)
            bad = check(name)
            if bad:
                broken.append(f"{look}: " + "; ".join(bad))
            # The ground's board stays lit, so it takes the buildings' shadows; its trees and stones are cel.
            board = (f"{name}.board",) if name in ("ground", "field") else ()
            kit.cel(upright=name in ANIMATED, skip=board)
            kit.ink(INK_UNIT if name in ANIMATED else INK_BUILDING, skip=board)
            kit.export(out / f"{look}.glb", animations=name in ANIMATED)
            if preview:
                import preview as pv
                pv.render(look, preview, animated=name in ANIMATED, size=4.6 if name in TILES else None)
            print("built", look)
    if broken:
        raise SystemExit("models break docs/ART.md:\n  " + "\n  ".join(broken))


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


main(sys.argv)
