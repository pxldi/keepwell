#!/usr/bin/env python3
"""Lays out the reward animations' key frames (RewardFramesTest) as labelled strips on one sheet.

    ./gradlew :app:testDebugUnitTest --tests app.keepwell.ui.RewardFramesTest -Pkeepwell.frames=$PWD/app/build/reward_frames
    python3 tools/ui/reward_sheet.py app/build/reward_frames out.png
"""
import glob
import os
import sys

from PIL import Image, ImageDraw, ImageFont

# Title, frame prefix, frames from and to (ms), crop box at full size, scale.
STRIPS = [
    ("1  Keeping a habit: stamp, petals, flame and toast for a 3-day streak, count-up, flight", "m1_keep", 0, 1200, (0, 720, 780, 1300), 0.5),
    ("1  The last habit of the day, which also keeps a routine: glow, Kept stamp, strong haptic", "m1_last", 0, 900, (0, 600, 780, 1300), 0.5),
    ("3  The routine's festival: embers, badge pulse, card in and out", "m1_last", 1100, 3400, (0, 0, 780, 1688), 0.3),
    ("3  A new Hearth level", "m3_hearth", 0, 2600, (0, 0, 780, 1688), 0.3),
    ("5  Victory: emblem stamp over rays, stars one by one, spoils count up", "m5_victory", 0, 1600, (0, 60, 780, 1480), 0.3),
]


def font(size):
    for f in ("/usr/share/fonts/TTF/DejaVuSans.ttf", "/usr/share/fonts/dejavu/DejaVuSans.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if os.path.exists(f):
            return ImageFont.truetype(f, size)
    return ImageFont.load_default()


def main(frames, out):
    title, small = font(26), font(18)
    rows = []
    for name, prefix, lo, hi, box, scale in STRIPS:
        files = sorted(glob.glob(f"{frames}/{prefix}_*.png"))
        picked = [(int(f[-8:-4]), f) for f in files if lo <= int(f[-8:-4]) <= hi]
        w, h = int((box[2] - box[0]) * scale), int((box[3] - box[1]) * scale)
        strip = Image.new("RGB", (len(picked) * (w + 8) + 8, h + 80), "#f4ecdc")
        d = ImageDraw.Draw(strip)
        d.text((10, 8), name, fill="#3a2414", font=title)
        for i, (ms, f) in enumerate(picked):
            im = Image.open(f).convert("RGB").crop(box).resize((w, h), Image.LANCZOS)
            strip.paste(im, (8 + i * (w + 8), 48))
            d.text((8 + i * (w + 8) + 4, 52 + h), f"{ms} ms", fill="#6e5030", font=small)
        rows.append(strip)
    sheet = Image.new("RGB", (max(r.width for r in rows), sum(r.height for r in rows)), "#f4ecdc")
    y = 0
    for r in rows:
        sheet.paste(r, (0, y))
        y += r.height
    sheet.save(out)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
