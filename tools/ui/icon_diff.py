#!/usr/bin/env python3
"""Compare each converted icon with its source SVG.

    python3 tools/ui/icon_diff.py [out.png]

Renders tools/ui/icons/*.svg with rsvg-convert at 128 px on the same backdrop KitIconTest uses,
then diffs against app/src/test/screenshots/icons/. Prints, worst first, the mean channel error
(0-255) and the share of pixels that differ by more than 48 in any channel; anti-aliasing alone
stays near 1% there. With an output path it also writes a side-by-side sheet: SVG, drawable, diff.
"""
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / 'tools/ui/icons'
GOLD = ROOT / 'app/src/test/screenshots/icons'
BACK = (0xF0, 0xE0, 0xC0)
PX = 128


def svg_png(svg, tmp):
    out = Path(tmp) / (svg.stem + '.png')
    subprocess.run(['rsvg-convert', '-w', str(PX), '-h', str(PX), '-o', str(out), str(svg)], check=True)
    img = Image.open(out).convert('RGBA')
    bg = Image.new('RGBA', img.size, BACK + (255,))
    return Image.alpha_composite(bg, img).convert('RGB')


def main():
    rows = []
    with tempfile.TemporaryDirectory() as tmp:
        for svg in sorted(SRC.glob('*.svg')):
            gold = GOLD / f'kw_icon_{svg.stem}.png'
            if (ROOT / f'app/src/main/res/drawable-xxhdpi/kw_icon_{svg.stem}.webp').exists():
                continue  # a 3D bitmap, not converted from this SVG
            if not gold.exists():
                print(f'{svg.stem}: no golden')
                continue
            a = svg_png(svg, tmp)
            b = Image.open(gold).convert('RGB').resize(a.size)
            d = np.abs(np.asarray(a, dtype=int) - np.asarray(b, dtype=int))
            rows.append((d.mean(), (d.max(axis=2) > 48).mean() * 100, svg.stem, a, b, d))
    rows.sort(key=lambda r: -r[1])
    for mean, bad, name, *_ in rows:
        print(f'{name:12s} mean {mean:5.2f}  off {bad:5.2f}%')
    if len(sys.argv) > 1:
        cols = 3
        sheet = Image.new('RGB', (cols * (PX * 3 + 24), ((len(rows) + cols - 1) // cols) * (PX + 22)), (40, 30, 24))
        draw = ImageDraw.Draw(sheet)
        for i, (mean, bad, name, a, b, d) in enumerate(sorted(rows, key=lambda r: r[2])):
            x, y = (i % cols) * (PX * 3 + 24), (i // cols) * (PX + 22)
            diff = Image.fromarray(np.clip(d.max(axis=2) * 3, 0, 255).astype('uint8')).convert('RGB')
            for k, im in enumerate((a, b, diff)):
                sheet.paste(im, (x + k * PX, y + 18))
            draw.text((x + 2, y + 2), f'{name}  off {bad:.1f}%', fill=(240, 224, 192))
        sheet.save(sys.argv[1])


if __name__ == '__main__':
    main()
