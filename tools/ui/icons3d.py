#!/usr/bin/env python3
"""Install the 3D-rendered icons as density-bucket WebP drawables.

    python3 tools/ui/icons3d.py [<renders dir>]

Buildings, troops, spells, traps and walls wear a render of their own model (godot/dev/icons.gd);
every other icon is a vector (tools/ui/svg2vd.py). Each <name>.png becomes
res/drawable-<density>/kw_icon_<name>.webp for a 96 dp base, the size the Build sheet draws. With a
directory it first copies its PNGs into tools/ui/icons3d, so the repo keeps the sources of what it
ships. Run tools/ui/svg2vd.py afterwards: it skips names that have a WebP and rewrites KwIcon.
"""
import shutil
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RENDERS = ROOT / 'tools/ui/icons3d'
RES = ROOT / 'app/src/main/res'
BASE_DP = 96
DENSITIES = {'mdpi': 1.0, 'hdpi': 1.5, 'xhdpi': 2.0, 'xxhdpi': 3.0, 'xxxhdpi': 4.0}


def install(png):
    img = Image.open(png).convert('RGBA')
    for density, scale in DENSITIES.items():
        px = round(BASE_DP * scale)
        out = RES / f'drawable-{density}' / f'kw_icon_{png.stem}.webp'
        out.parent.mkdir(parents=True, exist_ok=True)
        img.resize((px, px), Image.LANCZOS).save(out, 'WEBP', quality=88, method=4)


def main():
    if len(sys.argv) > 1:
        src = Path(sys.argv[1]).resolve()
        if src != RENDERS:
            RENDERS.mkdir(parents=True, exist_ok=True)
            for p in src.glob('*.png'):
                shutil.copyfile(p, RENDERS / p.name)
    pngs = sorted(RENDERS.glob('*.png'))
    with ProcessPoolExecutor(4) as pool:
        list(pool.map(install, pngs))
    print(f'{len(pngs)} 3D icons installed: {" ".join(p.stem for p in pngs)}')


if __name__ == '__main__':
    main()
