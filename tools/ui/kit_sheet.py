#!/usr/bin/env python3
"""Contact sheet of the kit's screenshot goldens beside crops of the approved mockups.

    python3 tools/ui/kit_sheet.py <mockups dir> <out.png>

<mockups dir> is .impeccable/mocks/hand in the main checkout (ignored by git). Goldens and
mockups are both at 2x, so the crops are pixel for pixel. The crops are picked by eye; they show
the matching piece of a real screen, not the same sample text.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
GOLD = ROOT / 'app/src/test/screenshots/kit'

# Sample name -> (mockup file, crop box in its 780 x 1688 pixels).
CROPS = {
    'framed_panel': [('levelup-coc.png', (0, 700, 780, 1290))],
    'parchment_sheet': [('today-coc.png', (0, 330, 780, 1080))],
    'sheet_with_back_and_foot': [('habit-coc.png', (0, 90, 780, 340)), ('habit-coc.png', (0, 1520, 780, 1688))],
    'sheet_tabs': [('today-coc.png', (0, 1530, 780, 1688))],
    'buttons': [('belltower-coc.png', (0, 1530, 780, 1688)), ('victory-coc.png', (0, 1290, 780, 1430)), ('trader-coc.png', (0, 1150, 780, 1260))],
    'ember_pill': [('village-coc.png', (200, 1515, 580, 1655))],
    'corner_tiles': [('village-coc.png', (15, 1460, 780, 1665))],
    'storage_bars': [('village-coc.png', (480, 60, 780, 300))],
    'profile_badge': [('village-coc.png', (10, 60, 400, 200))],
    'resource_chips': [('village-coc.png', (20, 1395, 780, 1460))],
    'event_tray': [('village-coc.png', (20, 295, 400, 395))],
    'habit_rows': [('today-coc.png', (20, 450, 780, 1070))],
    'building_cards': [('build-coc.png', (0, 780, 780, 1520))],
    'toggles': [('habit-coc.png', (600, 710, 760, 800)), ('profile-coc.png', (560, 690, 780, 770))],
    'steppers': [('army-coc.png', (480, 700, 780, 1140)), ('habit-coc.png', (180, 800, 600, 920))],
    'segmented_choice': [('habit-coc.png', (20, 390, 780, 670))],
    'star_rating': [('victory-coc.png', (150, 580, 630, 760))],
    'lock_badges': [('army-coc.png', (0, 1180, 780, 1300)), ('build-medieval.png', (0, 1150, 780, 1500))],
    'place_markers': [('campaign-coc.png', (0, 520, 780, 1300))],
    'stat_tiles': [('profile-coc.png', (20, 500, 780, 650))],
    'progress_bars': [('belltower-coc.png', (40, 1140, 780, 1230)), ('army-coc.png', (20, 640, 780, 700))],
}

BG = (34, 26, 20)
INK = (240, 224, 192)
COL = 820


def main():
    mocks, out = Path(sys.argv[1]), Path(sys.argv[2])
    try:
        font = ImageFont.truetype('DejaVuSans-Bold.ttf', 22)
    except OSError:
        font = ImageFont.load_default()
    rows = []
    for gold in sorted(GOLD.glob('*.png')):
        left = Image.open(gold).convert('RGB')
        rights = []
        for name, box in CROPS.get(gold.stem, []):
            p = mocks / name
            if p.exists():
                rights.append(Image.open(p).convert('RGB').crop(box))
        rows.append((gold.stem, fit(left), [fit(r) for r in rights]))
    heights = [max([l.height] + [sum(r.height + 8 for r in rs)]) + 50 for _, l, rs in rows]
    sheet = Image.new('RGB', (COL * 2 + 60, sum(heights) + 80), BG)
    d = ImageDraw.Draw(sheet)
    d.text((20, 20), 'Kit golden (serif fallback, Robolectric)', fill=INK, font=font)
    d.text((COL + 40, 20), 'Approved mockup, matching crop', fill=INK, font=font)
    y = 70
    for (name, left, rights), h in zip(rows, heights):
        d.line((20, y, COL * 2 + 40, y), fill=(90, 70, 50), width=2)
        d.text((20, y + 10), name, fill=INK, font=font)
        sheet.paste(left, (20, y + 44))
        ry = y + 44
        for r in rights:
            sheet.paste(r, (COL + 40, ry))
            ry += r.height + 8
        y += h
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    print(f'{len(rows)} samples -> {out}')


def fit(img):
    if img.width <= COL:
        return img
    return img.resize((COL, round(img.height * COL / img.width)), Image.LANCZOS)


if __name__ == '__main__':
    main()
