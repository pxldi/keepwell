"""Draws the app's icon, the splash and the store art from two vector sources.

    python3 tools/art/store.py

Needs Pillow and resvg. Reads docs/store/lantern.svg and the outlined wordmark in
docs/store/wordmark.svg. Writes:

  app/src/main/res/mipmap-*/ic_launcher_foreground.png   108 to 432 px
  app/src/main/res/drawable-*/splash_lantern.png         288 to 1152 px (the 288 dp splash icon)
  docs/store/icon-512.png                                the Play Store icon
  docs/store/feature-graphic.png                         1024 x 500
  docs/icon.png                                          256 px, rounded, for the README
"""
import re
import subprocess
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"
STORE = ROOT / "docs" / "store"
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SHADOW = (24, 92, 78)

# The same colours as app/src/main/res/drawable/ic_launcher_background.xml.
BACKGROUND = """<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">
<defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#cdf2e4"/><stop offset="1" stop-color="#8ed8bf"/></linearGradient></defs>
<rect width="{w}" height="{h}" fill="url(#g)"/></svg>"""


def png(svg, width):
    with tempfile.TemporaryDirectory() as t:
        src, out = Path(t) / "in.svg", Path(t) / "out.png"
        src.write_text(svg)
        subprocess.run(["resvg", "-w", str(width), str(src), str(out)], check=True)
        return Image.open(out).convert("RGBA").copy()


def lantern(canvas, share, shadow=True):
    """The lantern in the middle of a square canvas, its height the given share of it, over a soft shadow."""
    size = round(canvas * share / 0.875)  # the drawing fills 87.5 of its 100 units
    art = png((STORE / "lantern.svg").read_text(), size)
    at = ((canvas - size) // 2, (canvas - size) // 2)
    out = Image.new("RGBA", (canvas, canvas), (*SHADOW, 0))
    if shadow:
        foot = Image.new("L", (canvas, canvas), 0)
        cx, y = canvas / 2, at[1] + size * 0.925
        ImageDraw.Draw(foot).ellipse((cx - size * 0.34, y - size * 0.04, cx + size * 0.34, y + size * 0.05), fill=95)
        out.putalpha(foot.filter(ImageFilter.GaussianBlur(size * 0.025)))
    layer = Image.new("RGBA", out.size)
    layer.paste(art, at)
    return Image.alpha_composite(out, layer)


def main():
    for name, d in DENSITIES.items():
        # The adaptive icon shows the middle 72 of 108 dp; the splash shows the middle two thirds.
        lantern(round(108 * d), 0.46).save(RES / f"mipmap-{name}" / "ic_launcher_foreground.png", optimize=True)
        lantern(round(288 * d), 0.50, shadow=False).save(RES / f"drawable-{name}" / "splash_lantern.png", optimize=True)

    icon = Image.alpha_composite(png(BACKGROUND.format(w=1024, h=1024), 1024), lantern(1024, 0.70))
    icon.resize((512, 512), Image.LANCZOS).convert("RGB").save(STORE / "icon-512.png", optimize=True)
    mask = Image.new("L", icon.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, 1023, 1023), radius=230, fill=255)
    icon.putalpha(mask)
    icon.resize((256, 256), Image.LANCZOS).save(ROOT / "docs" / "icon.png", optimize=True)

    wide = png(BACKGROUND.format(w=1024, h=500), 1024)
    wide.alpha_composite(lantern(500, 0.74), (30, 0))
    word = png((STORE / "wordmark.svg").read_text(), 500)
    wide.alpha_composite(word, (470, 250 - word.height // 2 + 10))
    wide.convert("RGB").save(STORE / "feature-graphic.png", optimize=True)

    # The splash draws the same wordmark as a vector.
    svg = (STORE / "wordmark.svg").read_text()
    w, h = re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', svg).groups()
    path = re.search(r'\sd="([^"]+)"', svg).group(1)
    (RES / "drawable" / "splash_wordmark.xml").write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The wordmark under the splash lantern, written by tools/art/store.py from docs/store/wordmark.svg.
     The system stretches the picture to 200 x 80 dp, so the word sits in a box of that shape. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="200dp" android:height="80dp"
    android:viewportWidth="1200" android:viewportHeight="480">
    <group android:translateX="{(1200 - float(w)) / 2:.1f}" android:translateY="{(480 - float(h)) / 2:.1f}">
        <path android:fillColor="#FF342C40" android:pathData="{path}" />
    </group>
</vector>
''')


main()
