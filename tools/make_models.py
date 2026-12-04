#!/usr/bin/env python3
"""Generates the prototype's low-poly GLB models procedurally.

Blender stands in later; until then every asset is made here from code, so the
repository carries no third-party art. Usage: make_models.py <output-dir>
"""
import json
import math
import struct
import sys
from pathlib import Path

import numpy as np

RNG = np.random.default_rng(7)


def srgb(hexstr, alpha=1.0):
    h = hexstr.lstrip("#")
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    # glTF base colours are linear.
    lin = [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
    return lin + [alpha]


class Mesh:
    """Triangle soup with one material; flat-shaded unless smooth=True."""

    def __init__(self, material, smooth=False):
        self.material = material
        self.smooth = smooth
        self.verts = []
        self.tris = []

    def tri(self, a, b, c):
        n = len(self.verts)
        self.verts += [a, b, c]
        self.tris.append((n, n + 1, n + 2))

    def quad(self, a, b, c, d):
        self.tri(a, b, c)
        self.tri(a, c, d)

    def arrays(self):
        pos = np.array(self.verts, dtype=np.float32)
        idx = np.array(self.tris, dtype=np.uint32)
        nrm = np.zeros_like(pos)
        for i0, i1, i2 in idx:
            n = np.cross(pos[i1] - pos[i0], pos[i2] - pos[i0])
            nrm[i0] += n
            nrm[i1] += n
            nrm[i2] += n
        if self.smooth:
            # Weld normals of coincident vertices.
            keys = {}
            for i, p in enumerate(np.round(pos, 4)):
                keys.setdefault(tuple(p), []).append(i)
            for group in keys.values():
                s = nrm[group].sum(axis=0)
                nrm[group] = s
        lens = np.linalg.norm(nrm, axis=1, keepdims=True)
        lens[lens == 0] = 1
        return pos, (nrm / lens).astype(np.float32), idx


def lathe(mesh, profile, segments=24, offset=(0, 0, 0), jitter=0.0, phase=0.0):
    """Revolves (radius, y) pairs around the Y axis."""
    ox, oy, oz = offset
    rings = []
    for r, y in profile:
        ring = []
        for s in range(segments):
            a = 2 * math.pi * s / segments + phase
            rr = r * (1 + (RNG.uniform(-jitter, jitter) if jitter else 0))
            ring.append((ox + rr * math.cos(a), oy + y, oz + rr * math.sin(a)))
        rings.append(ring)
    for i in range(len(rings) - 1):
        for s in range(segments):
            t = (s + 1) % segments
            mesh.quad(rings[i][s], rings[i + 1][s], rings[i + 1][t], rings[i][t])
    return rings


def cap(mesh, ring, center, up=True):
    for s in range(len(ring)):
        t = (s + 1) % len(ring)
        if up:
            mesh.tri(center, ring[t], ring[s])
        else:
            mesh.tri(center, ring[s], ring[t])


def blob(mesh, center, radius, squash=(1, 1, 1), detail=1, jitter=0.18):
    """Jittered icosphere: stones, moss tufts, isopod plates."""
    t = (1 + 5 ** 0.5) / 2
    v = [(-1, t, 0), (1, t, 0), (-1, -t, 0), (1, -t, 0), (0, -1, t), (0, 1, t), (0, -1, -t), (0, 1, -t),
         (t, 0, -1), (t, 0, 1), (-t, 0, -1), (-t, 0, 1)]
    f = [(0, 11, 5), (0, 5, 1), (0, 1, 7), (0, 7, 10), (0, 10, 11), (1, 5, 9), (5, 11, 4), (11, 10, 2), (10, 7, 6),
         (7, 1, 8), (3, 9, 4), (3, 4, 2), (3, 2, 6), (3, 6, 8), (3, 8, 9), (4, 9, 5), (2, 4, 11), (6, 2, 10),
         (8, 6, 7), (9, 8, 1)]
    verts = [np.array(p, float) / np.linalg.norm(p) for p in v]
    for _ in range(detail):
        cache = {}
        nf = []

        def mid(a, b):
            k = (min(a, b), max(a, b))
            if k not in cache:
                m = verts[a] + verts[b]
                verts.append(m / np.linalg.norm(m))
                cache[k] = len(verts) - 1
            return cache[k]

        for a, b, c in f:
            ab, bc, ca = mid(a, b), mid(b, c), mid(c, a)
            nf += [(a, ab, ca), (b, bc, ab), (c, ca, bc), (ab, bc, ca)]
        f = nf
    pts = [tuple(np.array(center) + np.array(squash) * radius * p * (1 + RNG.uniform(-jitter, jitter))) for p in verts]
    for a, b, c in f:
        mesh.tri(pts[a], pts[c], pts[b])


def box(mesh, c, size, rot_y=0.0, tilt=0.0):
    cx, cy, cz = c
    sx, sy, sz = (s / 2 for s in size)
    corners = []
    for dx, dy, dz in [(-1, -1, -1), (1, -1, -1), (1, 1, -1), (-1, 1, -1), (-1, -1, 1), (1, -1, 1), (1, 1, 1), (-1, 1, 1)]:
        x, y, z = dx * sx, dy * sy, dz * sz
        # tilt around Z, then yaw around Y
        x, y = x * math.cos(tilt) - y * math.sin(tilt), x * math.sin(tilt) + y * math.cos(tilt)
        x, z = x * math.cos(rot_y) - z * math.sin(rot_y), x * math.sin(rot_y) + z * math.cos(rot_y)
        corners.append((cx + x, cy + y, cz + z))
    for a, b, c2, d in [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4), (2, 3, 7, 6), (1, 2, 6, 5), (0, 4, 7, 3)]:
        mesh.quad(corners[a], corners[b], corners[c2], corners[d])


def leaf(mesh, base, direction, length, width, droop=0.35):
    """A double-sided bent leaf strip from base along direction (yaw, pitch)."""
    yaw, pitch = direction
    pts_l, pts_r = [], []
    n = 5
    for i in range(n + 1):
        t = i / n
        p = pitch - droop * t * t
        d = np.array([math.cos(yaw) * math.cos(p), math.sin(p), math.sin(yaw) * math.cos(p)])
        center = np.array(base) + d * length * t
        side = np.array([-math.sin(yaw), 0, math.cos(yaw)])
        w = width * math.sin(math.pi * min(t * 1.15, 1)) + 0.002
        pts_l.append(tuple(center + side * w))
        pts_r.append(tuple(center - side * w))
    for i in range(n):
        mesh.quad(pts_l[i], pts_l[i + 1], pts_r[i + 1], pts_r[i])
        mesh.quad(pts_r[i], pts_r[i + 1], pts_l[i + 1], pts_l[i])


def write_glb(path, meshes, materials):
    buf = bytearray()
    views, accessors, gl_meshes, nodes = [], [], [], []

    def add_view(data, target):
        while len(buf) % 4:
            buf.append(0)
        off = len(buf)
        buf.extend(data)
        views.append({"buffer": 0, "byteOffset": off, "byteLength": len(data), "target": target})
        return len(views) - 1

    for mesh in meshes:
        pos, nrm, idx = mesh.arrays()
        pv = add_view(pos.tobytes(), 34962)
        nv = add_view(nrm.tobytes(), 34962)
        iv = add_view(idx.tobytes(), 34963)
        accessors.append({"bufferView": pv, "componentType": 5126, "count": len(pos), "type": "VEC3",
                          "min": pos.min(axis=0).tolist(), "max": pos.max(axis=0).tolist()})
        accessors.append({"bufferView": nv, "componentType": 5126, "count": len(nrm), "type": "VEC3"})
        accessors.append({"bufferView": iv, "componentType": 5125, "count": idx.size, "type": "SCALAR"})
        a = len(accessors)
        gl_meshes.append({"primitives": [{"attributes": {"POSITION": a - 3, "NORMAL": a - 2}, "indices": a - 1,
                                          "material": materials.index(mesh.material)}]})
        nodes.append({"mesh": len(gl_meshes) - 1})

    gltf = {
        "asset": {"version": "2.0", "generator": "wardian tools/make_models.py"},
        "scene": 0,
        "scenes": [{"nodes": list(range(len(nodes)))}],
        "nodes": nodes,
        "meshes": gl_meshes,
        "materials": [m for m in materials],
        "accessors": accessors,
        "bufferViews": views,
        "buffers": [{"byteLength": len(buf)}],
    }
    js = json.dumps(gltf, separators=(",", ":")).encode()
    js += b" " * ((4 - len(js) % 4) % 4)
    while len(buf) % 4:
        buf.append(0)
    out = struct.pack("<III", 0x46546C67, 2, 12 + 8 + len(js) + 8 + len(buf))
    out += struct.pack("<II", len(js), 0x4E4F534A) + js
    out += struct.pack("<II", len(buf), 0x004E4942) + bytes(buf)
    Path(path).write_bytes(out)


def mat(name, hexstr, rough=0.8, alpha=1.0, double=False, emissive=None):
    m = {"name": name, "pbrMetallicRoughness": {"baseColorFactor": srgb(hexstr, alpha), "metallicFactor": 0.0,
                                                 "roughnessFactor": rough}}
    if alpha < 1:
        m["alphaMode"] = "BLEND"
    if double:
        m["doubleSided"] = True
    if emissive:
        m["emissiveFactor"] = srgb(emissive)[:3]
    return m


def build(out):
    out.mkdir(parents=True, exist_ok=True)

    # The jar: an open glass shell, its cork, and the soil strata inside (one layer per past week).
    glass = mat("glass", "#d8f3ee", rough=0.05, alpha=0.18, double=True)
    cork = mat("cork", "#b98a55", rough=0.95)
    strata = [mat(f"stratum{i}", c, rough=1.0) for i, c in enumerate(["#2a1a10", "#6b4126", "#3b2416", "#8a5a33", "#4a2e1c"])]
    moss_dark = mat("moss_dark", "#6f9a1d", rough=1.0)
    moss = mat("moss", "#b8d534", rough=1.0)

    shell = Mesh(glass, smooth=True)
    r = 0.5
    prof = [(r * 0.98, 0.0), (r, 0.04), (r, 1.05), (r * 0.94, 1.14), (r * 0.78, 1.2), (r * 0.78, 1.28)]
    rings = lathe(shell, prof, segments=40)
    cap(shell, rings[0], (0, 0, 0), up=False)
    lid = Mesh(cork)
    lr = lathe(lid, [(0.36, 1.22), (0.40, 1.27), (0.40, 1.38), (0.37, 1.40)], segments=18)
    cap(lid, lr[-1], (0, 1.40, 0), up=True)

    layers = []
    y = 0.0
    for i, m in enumerate(strata):
        h = [0.07, 0.06, 0.05, 0.06, 0.07][i]
        layer = Mesh(m)
        rr = r * 0.965
        lp = [(rr, y + 0.001), (rr, y + h)]
        rg = lathe(layer, lp, segments=40, jitter=0.0)
        top = [(p[0], p[1] + RNG.uniform(-0.012, 0.012), p[2]) for p in rg[-1]]
        for s in range(len(top)):
            t = (s + 1) % len(top)
            layer.tri((0, y + h, 0), top[t], top[s])
        layers.append(layer)
        y += h
    ground_y = y
    mound = Mesh(moss)
    mound_dark = Mesh(moss_dark)
    # Moss mound: a rough disc with a few tufts.
    n = 28
    ring_pts = []
    for ring_i, (rad, hh) in enumerate([(0.47, 0.0), (0.36, 0.05), (0.22, 0.08), (0.08, 0.095)]):
        ring_pts.append([(rad * math.cos(2 * math.pi * s / n), ground_y + hh + RNG.uniform(0, 0.02), rad * math.sin(2 * math.pi * s / n)) for s in range(n)])
    for i in range(len(ring_pts) - 1):
        for s in range(n):
            t = (s + 1) % n
            mound.quad(ring_pts[i][s], ring_pts[i + 1][s], ring_pts[i + 1][t], ring_pts[i][t])
    cap(mound, ring_pts[-1], (0, ground_y + 0.105, 0), up=False)
    for _ in range(9):
        a = RNG.uniform(0, 2 * math.pi)
        d = RNG.uniform(0.15, 0.4)
        blob(mound_dark, (d * math.cos(a), ground_y + 0.03, d * math.sin(a)), RNG.uniform(0.04, 0.07), squash=(1, 0.55, 1), detail=0)
    write_glb(out / "jar.glb", [*layers, mound, mound_dark, shell, lid],
              [glass, cork, *strata, moss_dark, moss])

    # Shop items. Each sits on y=0 so the app can drop it onto the moss.
    fern_m = mat("fern", "#4f8f2f", rough=0.9, double=True)
    fern = Mesh(fern_m)
    for i in range(7):
        yaw = 2 * math.pi * i / 7 + RNG.uniform(-0.2, 0.2)
        leaf(fern, (0, 0.01, 0), (yaw, 1.05), length=0.32, width=0.045, droop=1.3)
    write_glb(out / "fern.glb", [fern], [fern_m])

    stem_m = mat("stem", "#f3e6cf", rough=0.8)
    cap_m = mat("cap", "#ff7a59", rough=0.6)
    dot_m = mat("dots", "#ffe1d6", rough=0.6)
    stem, capm, dots = Mesh(stem_m), Mesh(cap_m), Mesh(dot_m)
    for (ox, oz, s) in [(0, 0, 1.0), (0.07, 0.05, 0.6)]:
        lathe(stem, [(0.022 * s, 0), (0.02 * s, 0.1 * s), (0.018 * s, 0.14 * s)], segments=10, offset=(ox, 0, oz))
        rg = lathe(capm, [(0.02 * s, 0.13 * s), (0.08 * s, 0.13 * s), (0.075 * s, 0.16 * s), (0.05 * s, 0.19 * s), (0.02 * s, 0.205 * s)], segments=14, offset=(ox, 0, oz))
        cap(capm, rg[-1], (ox, 0.21 * s, oz), up=False)
        for _ in range(4):
            a = RNG.uniform(0, 2 * math.pi)
            blob(dots, (ox + 0.05 * s * math.cos(a), 0.175 * s, oz + 0.05 * s * math.sin(a)), 0.009 * s, detail=0, jitter=0.05)
    write_glb(out / "mushroom.glb", [stem, capm, dots], [stem_m, cap_m, dot_m])

    stone_m = mat("stone", "#7f8f8a", rough=0.9)
    stone_l = mat("stone_light", "#a9b8b2", rough=0.9)
    st, st2 = Mesh(stone_m), Mesh(stone_l)
    blob(st, (0, 0.04, 0), 0.09, squash=(1.3, 0.6, 1), detail=1)
    blob(st2, (0.1, 0.025, 0.05), 0.045, squash=(1.2, 0.7, 1), detail=0)
    write_glb(out / "stone.glb", [st, st2], [stone_m, stone_l])

    bark_m = mat("bark", "#5a3a22", rough=1.0)
    wood_m = mat("wood", "#c89b6a", rough=0.9)
    lg, rings_w = Mesh(bark_m), Mesh(wood_m)
    prof = [(0.045, -0.15), (0.05, -0.1), (0.047, 0.0), (0.05, 0.1), (0.045, 0.15)]
    rg = lathe(lg, prof, segments=9, jitter=0.08)
    rot = lambda p: (p[1], p[0] + 0.05, p[2])  # lay the log on its side
    lg.verts = [rot(p) for p in lg.verts]
    for ring, sgn in ((rg[0], False), (rg[-1], True)):
        c = (0, -0.15 if not sgn else 0.15, 0)
        cap(rings_w, [rot(p) for p in ring], rot(c), up=sgn)
    log_moss = mat("log_moss", "#8fb52a", rough=1.0)
    lm = Mesh(log_moss)
    for c, r in (((-0.08, 0.092, 0.01), 0.032), ((0.025, 0.097, -0.012), 0.036), ((0.11, 0.09, 0.016), 0.022)):
        blob(lm, c, r, squash=(1.4, 0.45, 1.15), detail=1)
    write_glb(out / "log.glb", [lg, rings_w, lm], [bark_m, wood_m, log_moss])

    crystal_m = mat("crystal", "#cfeef9", rough=0.15, alpha=0.85, emissive="#3d6f7a")
    cr = Mesh(crystal_m)
    for (ox, oz, h, tilt) in [(0, 0, 0.22, 0.0), (0.05, 0.03, 0.14, 0.35), (-0.05, 0.02, 0.12, -0.4)]:
        base = [(ox + 0.03 * math.cos(a), 0, oz + 0.03 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 7)[:-1]]
        top = [(x + tilt * h * 0.5, h, z) for x, _, z in base]
        tip = (ox + tilt * h * 0.6, h + 0.05, oz)
        for s in range(6):
            t = (s + 1) % 6
            cr.quad(base[s], top[s], top[t], base[t])
            cr.tri(top[s], tip, top[t])
    write_glb(out / "crystal.glb", [cr], [crystal_m])

    # The companion: an isopod, built from overlapping plates.
    shell_m = mat("isopod", "#5b6f86", rough=0.55)
    plate_m = mat("isopod_light", "#8197ae", rough=0.5)
    eye_m = mat("eye", "#101820", rough=0.2)
    leg_m = mat("legs", "#3e4f63", rough=0.7)
    body, plates, eyes, legs = Mesh(shell_m), Mesh(plate_m), Mesh(eye_m), Mesh(leg_m)
    for i in range(7):
        x = -0.07 + i * 0.022
        w = 0.05 * math.sin(math.pi * (i + 1) / 8) + 0.012
        blob(body if i % 2 else plates, (x, 0.025, 0), 1.0, squash=(0.016, 0.028, w), detail=1, jitter=0.03)
    blob(body, (0.085, 0.02, 0), 1.0, squash=(0.022, 0.02, 0.028), detail=1, jitter=0.03)
    for side in (-1, 1):
        blob(eyes, (0.097, 0.03, side * 0.016), 0.007, detail=1, jitter=0.0)
        leaf(legs, (0.1, 0.03, side * 0.01), (side * 0.5, 0.5), length=0.07, width=0.003, droop=1.6)
        for i in range(5):
            leaf(legs, (-0.05 + i * 0.025, 0.012, side * 0.03), (side * math.pi / 2, -0.2), length=0.03, width=0.004, droop=0.8)
    write_glb(out / "isopod.glb", [body, plates, eyes, legs], [shell_m, plate_m, eye_m, leg_m])

    # A cheaper vessel family for the shelf: a tall carboy and a wide tank.
    gl2 = mat("glass_cheap", "#d8f3ee", rough=0.05, alpha=0.14, double=True)
    soil = mat("soil", "#4a2e1c", rough=1.0)
    moss2 = mat("moss2", "#8fb52a", rough=1.0)
    car, s2, m2 = Mesh(gl2, smooth=True), Mesh(soil), Mesh(moss2)
    rg = lathe(car, [(0.3, 0), (0.42, 0.15), (0.44, 0.6), (0.3, 0.95), (0.14, 1.1), (0.14, 1.25)], segments=32)
    cap(car, rg[0], (0, 0, 0), up=False)
    rg = lathe(s2, [(0.32, 0.005), (0.38, 0.12)], segments=24)
    cap(s2, rg[-1], (0, 0.12, 0), up=False)
    for _ in range(5):
        a = RNG.uniform(0, 2 * math.pi)
        blob(m2, (0.18 * math.cos(a), 0.14, 0.18 * math.sin(a)), 0.07, squash=(1, 0.5, 1), detail=0)
    write_glb(out / "carboy.glb", [s2, m2, car], [gl2, soil, moss2])

    tank, s3, w3 = Mesh(gl2, smooth=False), Mesh(soil), Mesh(mat("water", "#5bb8c9", rough=0.1, alpha=0.55))
    water_m = w3.material
    box(s3, (0, 0.06, 0), (0.98, 0.12, 0.5))
    box(w3, (0.2, 0.2, 0), (0.56, 0.16, 0.48))
    hw, hd, hh = 0.5, 0.26, 0.55
    c = [(-hw, 0, -hd), (hw, 0, -hd), (hw, hh, -hd), (-hw, hh, -hd), (-hw, 0, hd), (hw, 0, hd), (hw, hh, hd), (-hw, hh, hd)]
    for a, b, cc, d in [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (0, 4, 7, 3)]:
        tank.quad(c[a], c[b], c[cc], c[d])
    write_glb(out / "tank.glb", [s3, w3, tank], [gl2, soil, water_m])

    tube_m = mat("tube", "#d8f3ee", rough=0.05, alpha=0.22, double=True)
    tube = Mesh(tube_m, smooth=True)
    rg = lathe(tube, [(0.05, -0.5), (0.05, 0.5)], segments=16)
    tube.verts = [(p[1], p[0], p[2]) for p in tube.verts]  # lie along X
    write_glb(out / "tube.glb", [tube], [tube_m])

    print("ground_y", round(ground_y + 0.08, 3))


if __name__ == "__main__":
    build(Path(sys.argv[1]))
