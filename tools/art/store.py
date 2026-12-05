"""Turns the lantern masters of icon.py into the app's icon and splash bitmaps and the store art.

    python3 tools/art/store.py <render-dir>

Needs numpy, Pillow and resvg. Reads icon_2048.png, store_2048.png and hero_2048.png from
<render-dir> and the outlined wordmark from docs/store/wordmark.svg. Each master gets a thick ink
outline round its outer silhouette, like the buildings have in the game, and a faint warm glow
from the flame; then it is scaled down. Writes:

  app/src/main/res/mipmap-*/ic_launcher_foreground.png   108 to 432 px
  app/src/main/res/drawable-*/splash_lantern.png         288 to 1152 px (the 288 dp splash icon)
  docs/store/icon-512.png                                the Play Store icon
  docs/store/feature-graphic.png                         1024 x 500
  docs/icon.png                                          256 px, rounded, for the README
"""
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"
STORE = ROOT / "docs" / "store"
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
INK = (0x2B, 0x22, 0x30)
GLOW = (255, 170, 70)

# The same two gradients as app/src/main/res/drawable/ic_launcher_background.xml, in SVG.
BACKGROUND = """<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">
<defs>
<radialGradient id="night" cx="{cx}" cy="{cy}" r="{r}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#2d5a6a"/><stop offset=".55" stop-color="#143042"/><stop offset="1" stop-color="#08131c"/>
</radialGradient>
<radialGradient id="warm" cx="{gx}" cy="{gy}" r="{gr}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#ffb43a" stop-opacity=".22"/><stop offset="1" stop-color="#ffb43a" stop-opacity="0"/>
</radialGradient>
</defs>
<rect width="{w}" height="{h}" fill="url(#night)"/><rect width="{w}" height="{h}" fill="url(#warm)"/>
</svg>"""


def dilate(mask, steps):
    """Grows a boolean mask by steps pixels, alternating square and cross steps so it grows round."""
    m = mask.copy()
    for i in range(steps):
        g = m.copy()
        g[1:] |= m[:-1]
        g[:-1] |= m[1:]
        g[:, 1:] |= m[:, :-1]
        g[:, :-1] |= m[:, 1:]
        if i % 2:
            g[1:, 1:] |= m[:-1, :-1]
            g[:-1, :-1] |= m[1:, 1:]
            g[1:, :-1] |= m[:-1, 1:]
            g[:-1, 1:] |= m[1:, :-1]
        m = g
    return m


def blur(a, radius):
    """Three box blurs in a row, close to a Gaussian."""
    r = max(1, int(radius))
    for _ in range(3):
        for axis in (0, 1):
            pad = [(r + 1, r) if i == axis else (0, 0) for i in range(2)]
            c = np.cumsum(np.pad(a, pad, mode="edge"), axis=axis)
            hi = np.take(c, range(2 * r + 1, c.shape[axis]), axis=axis)
            lo = np.take(c, range(0, c.shape[axis] - 2 * r - 1), axis=axis)
            a = (hi - lo) / (2 * r + 1)
    return a


def finish(path, outline):
    """The master with an ink outline round its silhouette and a faint glow from the flame under it.
    outline is the rim's width as a share of the canvas."""
    p = np.asarray(Image.open(path).convert("RGBA")).astype(np.float32) / 255
    n = p.shape[0]
    rgb, a = p[..., :3], p[..., 3]
    solid = a > 0.5
    rim = dilate(solid, round(outline * n))
    rim_a = blur(rim.astype(np.float32), 1.5)  # a soft edge, so the rim scales down without stairs
    # The flame: bright, saturated, warm pixels of the glowing materials.
    fire = ((rgb[..., 0] > 0.95) & (rgb[..., 1] > 0.45) & (rgb[..., 2] < 0.6) & solid).astype(np.float32)
    glow = np.clip(blur(fire, n * 0.06) * 1.6, 0, 0.35)
    # Back to front: glow, ink rim, model.
    out_rgb = np.zeros_like(rgb)
    out_a = glow.copy()
    out_rgb[:] = np.array(GLOW) / 255
    for col, alpha in ((np.broadcast_to(np.array(INK) / 255, rgb.shape), rim_a), (rgb, a)):
        na = alpha + out_a * (1 - alpha)
        out_rgb = (col * alpha[..., None] + out_rgb * (out_a * (1 - alpha))[..., None]) / np.maximum(na, 1e-6)[..., None]
        out_a = na
    img = np.dstack([out_rgb, out_a])
    return Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8), "RGBA")


def scaled(img, px):
    """Scales with premultiplied alpha, so the transparent edge does not pick up dark fringes."""
    return img.convert("RGBa").resize((px, px), Image.LANCZOS).convert("RGBA")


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
    icon = finish(renders / "icon_2048.png", 0.013)
    icon.save(renders / "icon_final.png")
    for name, d in DENSITIES.items():
        scaled(icon, round(108 * d)).save(RES / f"mipmap-{name}" / "ic_launcher_foreground.png")
        (RES / f"drawable-{name}").mkdir(exist_ok=True)
        scaled(icon, round(288 * d)).save(RES / f"drawable-{name}" / "splash_lantern.png")

    STORE.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as t:
        tmp = Path(t)
        k = 512 / 108
        store = background(512, 512, (54 * k, 50 * k), 62 * k, (54 * k, 60 * k), 30 * k, tmp)
        store.alpha_composite(scaled(finish(renders / "store_2048.png", 0.011), 512))
        store.convert("RGB").save(STORE / "icon-512.png")

        mask = Image.new("L", (1024, 1024), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, 1023, 1023), radius=230, fill=255)
        small = store.resize((256, 256), Image.LANCZOS)
        small.putalpha(mask.resize((256, 256), Image.LANCZOS))
        small.save(ROOT / "docs" / "icon.png")

        # Feature graphic: the lantern on the left third, the wordmark beside it.
        fg = background(1024, 500, (260, 250), 720, (260, 270), 240, tmp)
        fg.alpha_composite(scaled(finish(renders / "hero_2048.png", 0.009), 470), (260 - 235, 250 - 235))
        word = svg_png((STORE / "wordmark.svg").read_text(), 560, tmp)
        fg.alpha_composite(word, (420, 250 - word.height // 2))
        fg.convert("RGB").save(STORE / "feature-graphic.png")
    print("wrote the mipmaps, the splash bitmaps,", STORE / "icon-512.png", STORE / "feature-graphic.png", ROOT / "docs" / "icon.png")


main()
