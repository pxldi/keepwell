#!/usr/bin/env python3
"""Install 3D-rendered icons (256 px PNG with alpha) as density-bucket WebP drawables.

    python3 tools/ui/icons3d.py [<renders dir>]

Things in the world (resources, items, units, buildings) are 3D renders; UI glyphs stay vector.
For each <name>.png whose name is a world icon, this writes res/drawable-<density>/kw_icon_<name>.webp
and deletes the vector res/drawable/kw_icon_<name>.xml, so KwIcon.<Name> keeps its resource id and
every component picks up the bitmap without a code change. With a directory it first copies the
PNGs into tools/ui/icons3d. Run tools/ui/svg2vd.py afterwards; it skips names that have a WebP.
"""
import shutil
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RENDERS = ROOT / 'tools/ui/icons3d'
RES = ROOT / 'app/src/main/res'

# Pure UI glyphs never become bitmaps, even if a render of the same name turns up.
GLYPHS = {'close', 'back', 'forward', 'plus', 'info', 'settings', 'edit', 'lock', 'notify', 'day', 'focus', 'today'}

# The base size the bitmaps are made for. Spoils and portraits draw icons up to about 46 dp, so
# 48 dp keeps them sharp there; xxxhdpi then needs 192 px, still under the 256 px renders.
BASE_DP = 48
DENSITIES = {'mdpi': 1.0, 'hdpi': 1.5, 'xhdpi': 2.0, 'xxhdpi': 3.0, 'xxxhdpi': 4.0}


def main():
    if len(sys.argv) > 1:
        src = Path(sys.argv[1]).resolve()
        if src != RENDERS:
            RENDERS.mkdir(parents=True, exist_ok=True)
            for p in src.glob('*.png'):
                shutil.copyfile(p, RENDERS / p.name)
    done = []
    for png in sorted(RENDERS.glob('*.png')):
        name = png.stem.replace('-', '_')
        if name in GLYPHS:
            continue
        img = Image.open(png).convert('RGBA')
        for density, scale in DENSITIES.items():
            px = round(BASE_DP * scale)
            out = RES / f'drawable-{density}' / f'kw_icon_{name}.webp'
            out.parent.mkdir(parents=True, exist_ok=True)
            img.resize((px, px), Image.LANCZOS).save(out, 'WEBP', quality=90, method=6)
        vector = RES / 'drawable' / f'kw_icon_{name}.xml'
        if vector.exists():
            vector.unlink()
        done.append(name)
    print(f'{len(done)} 3D icons installed: {" ".join(done)}')


if __name__ == '__main__':
    main()
