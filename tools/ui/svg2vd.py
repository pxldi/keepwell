#!/usr/bin/env python3
"""Convert the hand-drawn icon SVGs into Android VectorDrawables.

    python3 tools/ui/svg2vd.py [<icons dir>]

Safe to rerun whenever the icons change. With a directory (for example the mockups' icons/), it
first copies its SVGs into tools/ui/icons, so the repo keeps the sources of what it ships. Then
each tools/ui/icons/<name>.svg becomes res/drawable/kw_icon_<name>.xml, drawables whose SVG is
gone are deleted, and the KwIcon enum is rewritten to match. Never edit a generated drawable. Names that
tools/ui/icons3d.py installed as WebP bitmaps are skipped. The icons use a small part of SVG: paths, circles,
ellipses, rects, <g> for shared paint, rotate() transforms, opacity, one dash pattern and linear
linear and radial gradients, in objectBoundingBox or user units. VectorDrawable has no bounding-box units and no dashes, so
the script measures each shape's exact bounds to place its gradient in viewport units, and cuts
dashed strokes into separate segments.
"""
import math
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG = '{http://www.w3.org/2000/svg}'
INHERITED = ('fill', 'stroke', 'stroke-width', 'stroke-linecap', 'stroke-linejoin', 'stroke-miterlimit', 'fill-rule',
             'fill-opacity', 'stroke-opacity')


# Path data ---------------------------------------------------------------------------------

def tokens(d):
    for m in re.finditer(r'[A-Za-z]|[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?', d):
        yield m.group(0)


ARGS = {'M': 2, 'L': 2, 'H': 1, 'V': 1, 'C': 6, 'S': 4, 'Q': 4, 'T': 2, 'A': 7, 'Z': 0}


def parse(d):
    """Path data as absolute segments: ('M', p), ('L', p0, p1), ('C', p0, c1, c2, p1),
    ('A', p0, rx, ry, phi, large, sweep, p1), ('Z', p0, start)."""
    out, cmd, nums = [], None, []
    toks = list(tokens(d))
    i = 0
    cur = start = (0.0, 0.0)
    last_c = None  # reflected control point for S and T
    last_q = None

    def take(n):
        nonlocal i
        v = [float(t) for t in toks[i:i + n]]
        i += n
        return v

    while i < len(toks):
        if toks[i].isalpha():
            cmd = toks[i]
            i += 1
            if cmd in 'Zz':
                out.append(('Z', cur, start))
                cur = start
                last_c = last_q = None
                continue
        up, rel = cmd.upper(), cmd.islower()
        a = take(ARGS[up])
        ox, oy = cur if rel else (0.0, 0.0)
        if up == 'M':
            cur = start = (a[0] + ox, a[1] + oy)
            out.append(('M', cur))
            cmd = 'l' if rel else 'L'  # extra pairs after M are lines
            last_c = last_q = None
        elif up == 'L':
            p = (a[0] + ox, a[1] + oy); out.append(('L', cur, p)); cur = p; last_c = last_q = None
        elif up == 'H':
            p = (a[0] + (cur[0] if rel else 0), cur[1]); out.append(('L', cur, p)); cur = p; last_c = last_q = None
        elif up == 'V':
            p = (cur[0], a[0] + (cur[1] if rel else 0)); out.append(('L', cur, p)); cur = p; last_c = last_q = None
        elif up == 'C':
            c1 = (a[0] + ox, a[1] + oy); c2 = (a[2] + ox, a[3] + oy); p = (a[4] + ox, a[5] + oy)
            out.append(('C', cur, c1, c2, p)); cur = p; last_c = c2; last_q = None
        elif up == 'S':
            c1 = (2 * cur[0] - last_c[0], 2 * cur[1] - last_c[1]) if last_c else cur
            c2 = (a[0] + ox, a[1] + oy); p = (a[2] + ox, a[3] + oy)
            out.append(('C', cur, c1, c2, p)); cur = p; last_c = c2; last_q = None
        elif up in 'QT':
            if up == 'Q':
                q = (a[0] + ox, a[1] + oy); p = (a[2] + ox, a[3] + oy)
            else:
                q = (2 * cur[0] - last_q[0], 2 * cur[1] - last_q[1]) if last_q else cur
                p = (a[0] + ox, a[1] + oy)
            c1 = (cur[0] + 2 / 3 * (q[0] - cur[0]), cur[1] + 2 / 3 * (q[1] - cur[1]))
            c2 = (p[0] + 2 / 3 * (q[0] - p[0]), p[1] + 2 / 3 * (q[1] - p[1]))
            out.append(('C', cur, c1, c2, p)); cur = p; last_q = q; last_c = None
        elif up == 'A':
            p = (a[5] + ox, a[6] + oy)
            out.append(('A', cur, a[0], a[1], a[2], int(a[3]), int(a[4]), p)); cur = p; last_c = last_q = None
    return out


def cubic_at(p0, c1, c2, p1, t):
    u = 1 - t
    return (u ** 3 * p0[0] + 3 * u * u * t * c1[0] + 3 * u * t * t * c2[0] + t ** 3 * p1[0],
            u ** 3 * p0[1] + 3 * u * u * t * c1[1] + 3 * u * t * t * c2[1] + t ** 3 * p1[1])


def cubic_extrema(p0, c1, c2, p1):
    ts = [0.0, 1.0]
    for k in (0, 1):
        a = -p0[k] + 3 * c1[k] - 3 * c2[k] + p1[k]
        b = 2 * (p0[k] - 2 * c1[k] + c2[k])
        c = c1[k] - p0[k]
        if abs(a) < 1e-12:
            if abs(b) > 1e-12:
                ts.append(-c / b)
        else:
            disc = b * b - 4 * a * c
            if disc >= 0:
                r = math.sqrt(disc)
                ts += [(-b + r) / (2 * a), (-b - r) / (2 * a)]
    return [cubic_at(p0, c1, c2, p1, t) for t in ts if 0 <= t <= 1]


def arc_center(p0, rx, ry, phi, large, sweep, p1):
    """SVG endpoint arc to centre form (SVG spec, appendix F.6)."""
    rx, ry = abs(rx), abs(ry)
    cp, sp = math.cos(math.radians(phi)), math.sin(math.radians(phi))
    dx, dy = (p0[0] - p1[0]) / 2, (p0[1] - p1[1]) / 2
    x1, y1 = cp * dx + sp * dy, -sp * dx + cp * dy
    lam = x1 * x1 / (rx * rx) + y1 * y1 / (ry * ry)
    if lam > 1:
        rx, ry = rx * math.sqrt(lam), ry * math.sqrt(lam)
    num = rx * rx * ry * ry - rx * rx * y1 * y1 - ry * ry * x1 * x1
    den = rx * rx * y1 * y1 + ry * ry * x1 * x1
    co = math.sqrt(max(0.0, num / den)) if den else 0.0
    if large == sweep:
        co = -co
    cx1, cy1 = co * rx * y1 / ry, -co * ry * x1 / rx
    cx = cp * cx1 - sp * cy1 + (p0[0] + p1[0]) / 2
    cy = sp * cx1 + cp * cy1 + (p0[1] + p1[1]) / 2

    def ang(ux, uy, vx, vy):
        a = math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)
        return a
    t1 = ang(1, 0, (x1 - cx1) / rx, (y1 - cy1) / ry)
    dt = ang((x1 - cx1) / rx, (y1 - cy1) / ry, (-x1 - cx1) / rx, (-y1 - cy1) / ry)
    if not sweep and dt > 0:
        dt -= 2 * math.pi
    elif sweep and dt < 0:
        dt += 2 * math.pi
    return cx, cy, rx, ry, cp, sp, t1, dt


def arc_at(c, t):
    cx, cy, rx, ry, cp, sp, _, _ = c
    x, y = rx * math.cos(t), ry * math.sin(t)
    return (cp * x - sp * y + cx, sp * x + cp * y + cy)


def arc_extrema(seg):
    _, p0, rx, ry, phi, large, sweep, p1 = seg
    if rx == 0 or ry == 0:
        return [p0, p1]
    c = arc_center(p0, rx, ry, phi, large, sweep, p1)
    cx, cy, rx, ry, cp, sp, t1, dt = c
    pts = [p0, p1]
    # Angles where dx/dt = 0 or dy/dt = 0 on the rotated ellipse.
    cands = [math.atan2(-ry * sp, rx * cp), math.atan2(ry * cp, rx * sp)]
    for base in cands:
        for k in range(-4, 5):
            t = base + k * math.pi
            rel = (t - t1) / dt if dt else -1
            if 0 <= rel <= 1:
                pts.append(arc_at(c, t))
    return pts


def bbox(segs):
    pts = []
    for s in segs:
        if s[0] == 'M':
            pts.append(s[1])
        elif s[0] in 'LZ':
            pts += [s[1], s[2]]
        elif s[0] == 'C':
            pts += cubic_extrema(*s[1:])
        elif s[0] == 'A':
            pts += arc_extrema(s)
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    return min(xs), min(ys), max(xs), max(ys)


def sample(seg, n=48):
    if seg[0] in 'LZ':
        return [seg[1], seg[2]]
    if seg[0] == 'C':
        return [cubic_at(*seg[1:], i / n) for i in range(n + 1)]
    if seg[0] == 'A':
        c = arc_center(*seg[1:])
        return [arc_at(c, c[6] + c[7] * i / n) for i in range(n + 1)]
    return []


def dashed(segs, pattern):
    """Cut a stroked path into dash subpaths, as the renderer would."""
    pts = []
    for s in segs:
        if s[0] == 'M':
            continue
        sp = sample(s)
        pts += sp if not pts else sp[1:]
    out, on, left, k = [], True, pattern[0], 0
    cur = [pts[0]]
    for a, b in zip(pts, pts[1:]):
        seg = math.dist(a, b)
        pos = 0.0
        while seg - pos > left:
            pos += left
            t = pos / seg
            p = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
            if on:
                cur.append(p)
                out.append(cur)
            else:
                cur = [p]
            on = not on
            k = (k + 1) % len(pattern)
            left = pattern[k]
        left -= seg - pos
        if on:
            cur.append(b)
    if on and len(cur) > 1:
        out.append(cur)
    return ' '.join('M' + ' L'.join(f'{fmt(x)},{fmt(y)}' for x, y in d) for d in out)


def fmt(v):
    s = f'{v:.3f}'.rstrip('0').rstrip('.')
    return '0' if s in ('-0', '') else s


# Shapes to path data -----------------------------------------------------------------------

def num(e, k, default=0.0):
    return float(e.get(k, default))


def shape_d(e):
    tag = e.tag.replace(SVG, '')
    if tag == 'path':
        return e.get('d')
    if tag in ('circle', 'ellipse'):
        cx, cy = num(e, 'cx'), num(e, 'cy')
        rx = num(e, 'r') if tag == 'circle' else num(e, 'rx')
        ry = num(e, 'r') if tag == 'circle' else num(e, 'ry')
        return (f'M{fmt(cx - rx)},{fmt(cy)} A{fmt(rx)},{fmt(ry)} 0 1 0 {fmt(cx + rx)},{fmt(cy)} '
                f'A{fmt(rx)},{fmt(ry)} 0 1 0 {fmt(cx - rx)},{fmt(cy)} Z')
    if tag == 'rect':
        x, y, w, h = num(e, 'x'), num(e, 'y'), num(e, 'width'), num(e, 'height')
        rx = e.get('rx'); ry = e.get('ry')
        rx = float(rx if rx is not None else (ry or 0)); ry = float(ry if ry is not None else rx)
        rx, ry = min(rx, w / 2), min(ry, h / 2)
        if not rx:
            return f'M{fmt(x)},{fmt(y)} H{fmt(x + w)} V{fmt(y + h)} H{fmt(x)} Z'
        return (f'M{fmt(x + rx)},{fmt(y)} H{fmt(x + w - rx)} A{fmt(rx)},{fmt(ry)} 0 0 1 {fmt(x + w)},{fmt(y + ry)} '
                f'V{fmt(y + h - ry)} A{fmt(rx)},{fmt(ry)} 0 0 1 {fmt(x + w - rx)},{fmt(y + h)} '
                f'H{fmt(x + rx)} A{fmt(rx)},{fmt(ry)} 0 0 1 {fmt(x)},{fmt(y + h - ry)} '
                f'V{fmt(y + ry)} A{fmt(rx)},{fmt(ry)} 0 0 1 {fmt(x + rx)},{fmt(y)} Z')
    return None


# Paint -------------------------------------------------------------------------------------

def color(c, alpha=1.0):
    c = c.strip()
    if c.startswith('#') and len(c) == 4:
        c = '#' + ''.join(ch * 2 for ch in c[1:])
    named = {'white': '#ffffff', 'black': '#000000'}
    c = named.get(c, c)
    if not re.fullmatch(r'#[0-9a-fA-F]{6}', c):
        raise ValueError(f'unsupported colour {c}')
    a = round(max(0.0, min(1.0, alpha)) * 255)
    return f'#{a:02X}{c[1:].upper()}' if a < 255 else c.upper()


def unit(v):
    return float(v[:-1]) / 100 if v.endswith('%') else float(v)


def gradient_xml(g, box, attr, indent):
    """A linear or radial gradient as an aapt:attr gradient in viewport units.

    For a linear gradient in bounding-box units, the gradient is linear in (u, v) = ((x - bx) / bw, (y - by) / bh), so it
    is still linear in x and y; this finds the user-space start and end that give the same ramp,
    which keeps the colour at every point the same even when the box is not square."""
    bx0, by0, bx1, by1 = box
    bw, bh = max(bx1 - bx0, 1e-6), max(by1 - by0, 1e-6)
    pad = ' ' * indent
    stops = ''.join(
        f'{pad}        <item android:offset="{fmt(float(s.get("offset", 0)))}" '
        f'android:color="{color(s.get("stop-color", "#000000"), float(s.get("stop-opacity", 1)))}"/>\n'
        for s in g.iter(SVG + 'stop'))
    if g.tag == SVG + 'radialGradient':
        if g.get('fx') or g.get('fy') or g.get('gradientTransform'):
            raise ValueError('focal points and gradient transforms are not handled')
        cx, cy, r = (unit(g.get(k, '50%')) for k in ('cx', 'cy', 'r'))
        if g.get('gradientUnits') != 'userSpaceOnUse':
            # Exact only for a square box; the icons' radial gradients are all in user space.
            cx, cy, r = bx0 + cx * bw, by0 + cy * bh, r * math.sqrt((bw * bw + bh * bh) / 2)
        return (f'{pad}<aapt:attr name="android:{attr}">\n'
                f'{pad}    <gradient android:type="radial" android:centerX="{fmt(cx)}" android:centerY="{fmt(cy)}" '
                f'android:gradientRadius="{fmt(r)}">\n{stops}'
                f'{pad}    </gradient>\n{pad}</aapt:attr>\n')
    x1, y1, x2, y2 = (float(g.get(k, d)) for k, d in (('x1', 0), ('y1', 0), ('x2', 1), ('y2', 0)))
    if g.get('gradientUnits') == 'userSpaceOnUse':
        sx, sy, ex, ey = x1, y1, x2, y2
    else:
        dx, dy = x2 - x1, y2 - y1
        l2 = dx * dx + dy * dy
        gx, gy = dx / (bw * l2), dy / (bh * l2)
        g2 = gx * gx + gy * gy
        sx, sy = bx0 + x1 * bw, by0 + y1 * bh
        ex, ey = sx + gx / g2, sy + gy / g2
    return (f'{pad}<aapt:attr name="android:{attr}">\n'
            f'{pad}    <gradient android:type="linear" android:startX="{fmt(sx)}" android:startY="{fmt(sy)}" '
            f'android:endX="{fmt(ex)}" android:endY="{fmt(ey)}">\n{stops}'
            f'{pad}    </gradient>\n{pad}</aapt:attr>\n')


def transform_groups(t):
    """rotate(a cx cy), translate(x y) and scale(s) as VectorDrawable group attributes."""
    out = []
    for name, args in re.findall(r'(\w+)\(([^)]*)\)', t or ''):
        a = [float(v) for v in re.split(r'[\s,]+', args.strip()) if v]
        if name == 'rotate':
            out.append(f'android:rotation="{fmt(a[0])}"' + (f' android:pivotX="{fmt(a[1])}" android:pivotY="{fmt(a[2])}"' if len(a) == 3 else ''))
        elif name == 'translate':
            out.append(f'android:translateX="{fmt(a[0])}" android:translateY="{fmt(a[1] if len(a) > 1 else 0)}"')
        elif name == 'scale':
            out.append(f'android:scaleX="{fmt(a[0])}" android:scaleY="{fmt(a[1] if len(a) > 1 else a[0])}"')
        else:
            raise ValueError(f'unsupported transform {name}')
    return out


def convert(svg_path):
    root = ET.parse(svg_path).getroot()
    grads = {g.get('id'): g for tag in ('linearGradient', 'radialGradient') for g in root.iter(SVG + tag)}
    vb = [float(v) for v in root.get('viewBox').split()]
    body = []

    def emit(e, inh, opacity, indent):
        tag = e.tag.replace(SVG, '')
        if tag in ('defs', 'linearGradient', 'radialGradient', 'stop', 'title', 'desc'):
            return
        attrs = dict(inh)
        attrs.update({k: e.get(k) for k in INHERITED if e.get(k) is not None})
        op = opacity * float(e.get('opacity', 1))
        groups = transform_groups(e.get('transform'))
        for gattr in groups:
            body.append(' ' * indent + f'<group {gattr}>')
            indent += 4
        if tag in ('g', 'svg'):
            for c in e:
                emit(c, attrs, op, indent)
        else:
            d = shape_d(e)
            if d is None:
                raise ValueError(f'unsupported element {tag}')
            segs = parse(d)
            box = bbox(segs)
            fill = attrs.get('fill', '#000000')
            stroke = attrs.get('stroke', 'none')
            dash = e.get('stroke-dasharray')
            pad = ' ' * indent
            if dash and dash != 'none':
                pattern = [float(v) for v in re.split(r'[\s,]+', dash.strip())]
                if len(pattern) % 2:
                    pattern *= 2
                # The dashes are drawn as their own stroked subpaths; any fill stays on the whole path.
                if fill != 'none':
                    body.append(path_xml(d, fill, 'none', attrs, op, box, grads, pad))
                body.append(path_xml(dashed(segs, pattern), 'none', stroke, attrs, op, box, grads, pad))
            else:
                body.append(path_xml(d, fill, stroke, attrs, op, box, grads, pad))
        for _ in groups:
            indent -= 4
            body.append(' ' * indent + '</group>')

    for c in root:
        emit(c, {}, 1.0, 4)
    w, h = root.get('width', vb[2]), root.get('height', vb[3])
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            f'<!-- Generated by tools/ui/svg2vd.py from {Path(svg_path).name}. Edit the SVG, then run the script again. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"\n'
            f'    android:width="{fmt(float(w))}dp" android:height="{fmt(float(h))}dp"\n'
            f'    android:viewportWidth="{fmt(vb[2])}" android:viewportHeight="{fmt(vb[3])}">\n'
            + ''.join(b if b.endswith('\n') else b + '\n' for b in body) + '</vector>\n')


def path_xml(d, fill, stroke, attrs, op, box, grads, pad):
    head = f'{pad}<path android:pathData="{" ".join(d.split())}"'
    inner = ''

    def paint(value, attr):
        nonlocal head, inner
        if value == 'none':
            return
        m = re.fullmatch(r'url\(#([^)]+)\)', value)
        if m:
            inner += gradient_xml(grads[m.group(1)], box, attr, len(pad) + 4)
        else:
            head += f'\n{pad}    android:{attr}="{color(value)}"'
        alpha = 'fillAlpha' if attr == 'fillColor' else 'strokeAlpha'
        a = op * float(attrs.get('fill-opacity' if attr == 'fillColor' else 'stroke-opacity', 1))
        if a < 1:
            head += f'\n{pad}    android:{alpha}="{fmt(a)}"'

    paint(fill, 'fillColor')
    if attrs.get('fill-rule') == 'evenodd' and fill != 'none':
        head += f'\n{pad}    android:fillType="evenOdd"'
    if stroke != 'none':
        paint(stroke, 'strokeColor')
        head += f'\n{pad}    android:strokeWidth="{fmt(float(attrs.get("stroke-width", 1)))}"'
        head += f'\n{pad}    android:strokeLineCap="{attrs.get("stroke-linecap", "butt")}"'
        head += f'\n{pad}    android:strokeLineJoin="{attrs.get("stroke-linejoin", "miter")}"'
        if attrs.get('stroke-miterlimit'):
            head += f'\n{pad}    android:strokeMiterLimit="{attrs["stroke-miterlimit"]}"'
    if not inner:
        return head + '/>'
    return head + '>\n' + inner + f'{pad}</path>'


ROOT = Path(__file__).resolve().parents[2]
ICONS = ROOT / 'tools/ui/icons'
DRAWABLE = ROOT / 'app/src/main/res/drawable'
ENUM = ROOT / 'app/src/main/java/app/keepwell/ui/kit/KwIcon.kt'


def enum_source(stems):
    def camel(n):
        return ''.join(part[:1].upper() + part[1:] for part in re.split(r'[-_]', n))
    entries = ''.join(f'    {camel(n)}(R.drawable.kw_icon_{n.replace("-", "_")}),\n' for n in stems)
    return ('package app.keepwell.ui.kit\n\n'
            'import androidx.annotation.DrawableRes\n'
            'import app.keepwell.R\n\n'
            '// Generated by tools/ui/svg2vd.py from tools/ui/icons. Run the script again instead of editing.\n\n'
            '/** The hand-drawn icon set, one entry per SVG. Draw one with [KwIconImage]. */\n'
            f'enum class KwIcon(@DrawableRes val res: Int) {{\n{entries}}}\n')


def main():
    if len(sys.argv) > 1:
        src = Path(sys.argv[1]).resolve()
        if src != ICONS:
            ICONS.mkdir(parents=True, exist_ok=True)
            for old in ICONS.glob('*.svg'):
                old.unlink()
            for p in src.glob('*.svg'):
                shutil.copyfile(p, ICONS / p.name)
    svgs = sorted(ICONS.glob('*.svg'))
    # Names with a 3D render (tools/ui/icons3d.py) are bitmaps; a vector of the same name would
    # clash with them, so those SVGs are skipped but keep their place in the enum.
    # The _small WebPs are a second size of an icon already counted, not icons of their own.
    bitmaps = {p.stem[len('kw_icon_'):] for p in (DRAWABLE.parent / 'drawable-xxhdpi').glob('kw_icon_*.webp')
               if not p.stem.endswith('_small')}
    keep = set()
    for p in svgs:
        name = p.stem.replace('-', '_')
        if name in bitmaps:
            continue
        out = DRAWABLE / f'kw_icon_{name}.xml'
        out.write_text(convert(p))
        keep.add(out.name)
    for stale in DRAWABLE.glob('kw_icon_*.xml'):
        if stale.name not in keep:
            stale.unlink()
    ENUM.write_text(enum_source(sorted({p.stem for p in svgs} | bitmaps)))
    print(f'{len(keep)} icons converted into {DRAWABLE.relative_to(ROOT)}, {len(bitmaps)} left as 3D bitmaps')


if __name__ == '__main__':
    main()
