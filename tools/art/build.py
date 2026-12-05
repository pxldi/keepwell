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
# faces the camera sees; _c swaps colours (and mirrors when asked). name -> [(suffix, mirror, swaps)].
VARIANTS = {
    "house_1": [("b", True, {}), ("c", False, {"thatch": "dirt", "thatch_dark": "dirt_dark"})],
    "house_2": [("b", True, {}), ("c", False, {"tile": "slate", "tile_dark": "slate_dark"})],
    "farm": [("b", True, {}), ("c", False, {"wheat": "leaf", "wheat_dark": "leaf_dark"})],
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
    for name in names:
        looks = [(name, False, {})] + [(f"{name}_{suffix}", mirror, swaps) for suffix, mirror, swaps in VARIANTS.get(name, [])]
        for look, mirror, swaps in looks:
            kit.reset()
            MODELS[name]()
            restyle(mirror, swaps)
            kit.export(out / f"{look}.glb", animations=name in ANIMATED)
            if preview:
                import preview as pv
                pv.render(look, preview, animated=name in ANIMATED)
            print("built", look)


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
