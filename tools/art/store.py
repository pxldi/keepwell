"""Builds the Play Store art and the README icon from the lantern renders of icon.py.

    python3 tools/art/store.py <render-dir>

Needs Pillow and resvg. Reads store_512.png and hero_1600.png from <render-dir> and the outlined
wordmark from docs/store/wordmark.svg, and writes:

  docs/store/icon-512.png          the Play Store icon: the launcher background with the lantern
  docs/store/feature-graphic.png   1024 x 500: the lantern and the wordmark on the teal night
  docs/icon.png                    a 256 px rounded icon for the README
"""
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
STORE = ROOT / "docs" / "store"

# The same two gradients as app/src/main/res/drawable/ic_launcher_background.xml, in SVG.
BACKGROUND = """<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">
<defs>
<radialGradient id="night" cx="{cx}" cy="{cy}" r="{r}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#2d5a6a"/><stop offset=".55" stop-color="#143042"/><stop offset="1" stop-color="#08131c"/>
</radialGradient>
<radialGradient id="warm" cx="{gx}" cy="{gy}" r="{gr}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#ffb43a" stop-opacity=".33"/><stop offset="1" stop-color="#ffb43a" stop-opacity="0"/>
</radialGradient>
</defs>
<rect width="{w}" height="{h}" fill="url(#night)"/><rect width="{w}" height="{h}" fill="url(#warm)"/>
</svg>"""


def svg_png(svg_text, width, tmp):
    src, out = tmp / "in.svg", tmp / "out.png"
    src.write_text(svg_text)
    subprocess.run(["resvg", "-w", str(width), str(src), str(out)], check=True)
    return Image.open(out).convert("RGBA")


def background(w, h, centre, radius, glow, glow_r, tmp):
    return svg_png(BACKGROUND.format(w=w, h=h, cx=centre[0], cy=centre[1], r=radius,
                                     gx=glow[0], gy=glow[1], gr=glow_r), w, tmp)


def main():
    renders = Path(sys.argv[1])
    STORE.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as t:
        tmp = Path(t)
        # Icon: the launcher layers scaled from 108 dp to 512 px.
        k = 512 / 108
        icon = background(512, 512, (54 * k, 50 * k), 62 * k, (54 * k, 62 * k), 30 * k, tmp)
        icon.alpha_composite(Image.open(renders / "store_512.png").convert("RGBA"))
        icon.convert("RGB").save(STORE / "icon-512.png")

        mask = Image.new("L", (1024, 1024), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, 1023, 1023), radius=230, fill=255)
        small = icon.resize((256, 256), Image.LANCZOS)
        small.putalpha(mask.resize((256, 256), Image.LANCZOS))
        small.save(ROOT / "docs" / "icon.png")

        # Feature graphic: the lantern on the left third, the wordmark beside it.
        fg = background(1024, 500, (260, 250), 720, (260, 280), 240, tmp)
        hero = Image.open(renders / "hero_1600.png").convert("RGBA").resize((470, 470), Image.LANCZOS)
        fg.alpha_composite(hero, (260 - 235, 250 - 235))
        word = svg_png((STORE / "wordmark.svg").read_text(), 560, tmp)
        fg.alpha_composite(word, (420, 250 - word.height // 2))
        fg.convert("RGB").save(STORE / "feature-graphic.png")
    print("wrote", STORE / "icon-512.png", STORE / "feature-graphic.png", ROOT / "docs" / "icon.png")


main()
