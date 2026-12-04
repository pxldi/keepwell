#!/usr/bin/env python3
"""Generates the low-poly GLB models of the village, its enemies and its troops.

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
        "asset": {"version": "2.0", "generator": "keepwell tools/make_models.py"},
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



# ---------------------------------------------------------------------------------------------
# Keepwell. One world unit is one village tile; models stand on y = 0 and face +z.

COLOURS = {
    "plaster": "#e8d9b0", "wood": "#9a6a3a", "darkwood": "#5a3a22", "thatch": "#c89c4c", "roof": "#c4553a",
    "slate": "#55688a", "stone": "#b0ad9c", "darkstone": "#76766c", "moss": "#b8d534", "gold": "#f0c840",
    "iron": "#8f9aa3", "skin": "#e8b088", "tunic": "#7aa324", "enemy": "#b8402e", "bandit": "#8a6440",
    "cloth": "#e6dcc2", "wheat": "#d2b04a", "soil": "#7a5232", "leaf": "#3f8a30", "leafdark": "#2c6a2c",
    "trunk": "#5a3a22", "water": "#3f8fc0", "window": "#26303a", "steel": "#d0d8e0", "wolf": "#9a9a96",
    "horse": "#8a5430", "black": "#22201e", "rock": "#9a988c", "grass": "#4c8a34", "grass2": "#447f30",
    "plot": "#5a963a", "plot2": "#548e37", "dirt": "#9a7a4c", "flower": "#f0e070", "tent": "#a8503a",
    "darkthatch": "#a07a3a", "hood": "#3f6a2a", "pine": "#2f6a3a", "fire": "#ff9a3a",
}
EMISSIVE = {"fire": "#ff7a20", "gold": "#403000"}
MATS = {k: mat(k, v, rough=0.95, emissive=EMISSIVE.get(k)) for k, v in COLOURS.items()}


def rot_y(p, c, a):
    x, y, z = p[0] - c[0], p[1], p[2] - c[2]
    return (c[0] + x * math.cos(a) - z * math.sin(a), y, c[2] + x * math.sin(a) + z * math.cos(a))


class Model:
    """Meshes grouped by material, so each model is a few draw calls."""

    def __init__(self):
        self.meshes = {}

    def m(self, name):
        if name not in self.meshes:
            self.meshes[name] = Mesh(MATS[name])
        return self.meshes[name]

    def box(self, name, c, size, rot=0.0, tilt=0.0):
        box(self.m(name), c, size, rot, tilt)

    def gable(self, name, c, w, d, h, rot=0.0):
        """A pitched roof: base w along x and d along z at height c[1], ridge along x."""
        cx, cy, cz = c
        a, b = w / 2, d / 2
        pts = [(cx - a, cy, cz - b), (cx + a, cy, cz - b), (cx + a, cy, cz + b), (cx - a, cy, cz + b),
               (cx - a, cy + h, cz), (cx + a, cy + h, cz)]
        p = [rot_y(q, c, rot) for q in pts]
        ms = self.m(name)
        ms.quad(p[3], p[2], p[5], p[4])
        ms.quad(p[1], p[0], p[4], p[5])
        ms.tri(p[0], p[3], p[4])
        ms.tri(p[2], p[1], p[5])
        ms.quad(p[0], p[1], p[2], p[3])

    def pyramid(self, name, c, w, d, h):
        cx, cy, cz = c
        a, b = w / 2, d / 2
        q = [(cx - a, cy, cz - b), (cx + a, cy, cz - b), (cx + a, cy, cz + b), (cx - a, cy, cz + b)]
        top = (cx, cy + h, cz)
        ms = self.m(name)
        for i in range(4):
            ms.tri(q[(i + 1) % 4], q[i], top)
        ms.quad(q[0], q[1], q[2], q[3])

    def cyl(self, name, c, r, h, seg=8, r2=None):
        cx, cy, cz = c
        rings = lathe(self.m(name), [(r, 0), (r2 if r2 is not None else r, h)], segments=seg, offset=(cx, cy, cz))
        cap(self.m(name), rings[-1], (cx, cy + h, cz), up=True)
        cap(self.m(name), rings[0], (cx, cy, cz), up=False)

    def cone(self, name, c, r, h, seg=8):
        cx, cy, cz = c
        rings = lathe(self.m(name), [(r, 0), (0.001, h)], segments=seg, offset=(cx, cy, cz))
        cap(self.m(name), rings[0], (cx, cy, cz), up=False)

    def blob(self, name, c, r, squash=(1, 1, 1), jitter=0.15):
        blob(self.m(name), c, r, squash=squash, detail=0, jitter=jitter)

    def log(self, name, c, r, length, along="x"):
        """A cylinder lying down."""
        ms = self.m(name)
        start = len(ms.verts)
        rings = lathe(ms, [(r, -length / 2), (r, length / 2)], segments=7)
        cap(ms, rings[-1], (0, length / 2, 0), up=True)
        cap(ms, rings[0], (0, -length / 2, 0), up=False)
        for i in range(start, len(ms.verts)):
            x, y, z = ms.verts[i]
            ms.verts[i] = (c[0] + y, c[1] + x, c[2] + z) if along == "x" else (c[0] + x, c[1] + z, c[2] + y)

    def save(self, path):
        meshes = list(self.meshes.values())
        write_glb(path, meshes, [ms.material for ms in meshes])


def crenels(md, name, cx, cy, cz, half, step=0.22, size=0.12):
    """Teeth along the top edge of a square wall of half-width half."""
    n = max(2, int(2 * half / step))
    for i in range(n + 1):
        t = -half + 2 * half * i / n
        for (x, z) in [(t, -half), (t, half), (-half, t), (half, t)]:
            md.box(name, (cx + x, cy + size / 2, cz + z), (size, size, size))


def ring_crenels(md, name, cx, cy, cz, r, n=8, size=0.1):
    for i in range(n):
        a = 2 * math.pi * i / n
        md.box(name, (cx + r * math.cos(a), cy + size / 2, cz + r * math.sin(a)), (size, size, size), rot=-a)


def flag(md, pole_xz, height, colour, base=0.0):
    x, z = pole_xz
    md.box("darkwood", (x, base + height / 2, z), (0.05, height, 0.05))
    md.box(colour, (x + 0.17, base + height - 0.12, z), (0.3, 0.2, 0.02))


def door(md, x, y, z, w=0.3, h=0.45, rot=0.0):
    md.box("darkwood", (x, y + h / 2, z), (w, h, 0.04), rot=rot)


def window(md, x, y, z, rot=0.0):
    md.box("window", (x, y, z), (0.16, 0.18, 0.03), rot=rot)


# Buildings of the village ---------------------------------------------------------------------

def hall(level):
    md = Model()
    if level == 1:
        md.box("stone", (0, 0.1, 0), (2.5, 0.2, 2.3))
        md.box("plaster", (0, 0.7, 0), (2.0, 1.0, 1.7))
        for x in (-1.0, 1.0):
            for z in (-0.85, 0.85):
                md.box("darkwood", (x, 0.7, z), (0.12, 1.0, 0.12))
        md.box("darkwood", (0, 1.2, 0.86), (2.05, 0.1, 0.06))
        md.gable("thatch", (0, 1.2, 0), 2.4, 2.1, 0.95)
        door(md, 0, 0.2, 0.86, 0.42, 0.6)
        for x in (-0.6, 0.6):
            window(md, x, 0.8, 0.86)
        flag(md, (1.15, 1.05), 1.9, "moss")
    elif level == 2:
        md.box("stone", (0, 0.12, 0), (2.7, 0.24, 2.5))
        md.box("plaster", (0, 0.8, 0), (2.2, 1.1, 1.9))
        md.box("wood", (0, 1.65, 0), (1.9, 0.6, 1.6))
        for x in (-1.1, 0, 1.1):
            md.box("darkwood", (x, 0.8, 0.96), (0.1, 1.1, 0.06))
        md.box("darkwood", (0, 1.35, 0.97), (2.25, 0.1, 0.06))
        md.gable("roof", (0, 1.95, 0), 2.1, 1.9, 0.9)
        md.cyl("stone", (-1.05, 0.24, -0.8), 0.32, 2.0)
        md.cone("roof", (-1.05, 2.24, -0.8), 0.42, 0.6)
        door(md, 0, 0.24, 0.96, 0.46, 0.65)
        for x in (-0.65, 0.65):
            window(md, x, 0.95, 0.96)
            window(md, x, 1.7, 0.81)
        flag(md, (1.2, 1.1), 2.6, "moss")
    else:
        md.box("stone", (0, 0.15, 0), (2.8, 0.3, 2.8))
        md.box("stone", (0, 1.25, 0), (1.9, 1.9, 1.9))
        crenels(md, "stone", 0, 2.2, 0, 0.95)
        md.pyramid("slate", (0, 2.2, 0), 1.5, 1.5, 0.8)
        for x in (-1.1, 1.1):
            for z in (-1.1, 1.1):
                md.cyl("darkstone", (x, 0.3, z), 0.36, 2.1)
                md.cone("slate", (x, 2.4, z), 0.46, 0.7)
        md.box("darkwood", (0, 0.65, 0.96), (0.55, 0.7, 0.05))
        md.box("moss", (0, 1.65, 0.96), (0.5, 0.6, 0.03))
        for x in (-0.55, 0.55):
            window(md, x, 1.5, 0.96)
        flag(md, (0, 0), 1.0, "moss", base=3.0)
        flag(md, (1.1, 1.1), 0.9, "moss", base=3.1)
    return md


def house(level):
    md = Model()
    if level == 1:
        md.box("plaster", (0, 0.38, 0), (1.3, 0.76, 1.1))
        md.box("darkwood", (0, 0.78, 0.56), (1.32, 0.08, 0.04))
        md.gable("thatch", (0, 0.76, 0), 1.55, 1.35, 0.62)
        md.box("stone", (0.4, 1.1, -0.3), (0.2, 0.6, 0.2))
        door(md, -0.25, 0, 0.56, 0.28, 0.48)
        window(md, 0.3, 0.45, 0.56)
    else:
        md.box("stone", (0, 0.2, 0), (1.45, 0.4, 1.25))
        md.box("plaster", (0, 0.85, 0), (1.4, 0.9, 1.2))
        for x in (-0.7, 0, 0.7):
            md.box("darkwood", (x, 0.85, 0.61), (0.08, 0.9, 0.04))
        md.box("darkwood", (0, 0.85, 0.62), (1.4, 0.07, 0.03))
        md.gable("roof", (0, 1.3, 0), 1.6, 1.4, 0.7)
        md.box("stone", (-0.45, 1.6, -0.3), (0.2, 0.6, 0.2))
        door(md, 0.3, 0.4, 0.61, 0.28, 0.42)
        window(md, -0.35, 0.6, 0.62)
        window(md, -0.35, 1.05, 0.62)
        window(md, 0.35, 1.05, 0.62)
    return md


def farm():
    md = Model()
    md.box("soil", (0, 0.03, 0), (1.85, 0.06, 1.85))
    for i in range(5):
        md.box("wheat", (-0.72 + i * 0.36, 0.17, 0.05), (0.24, 0.24, 1.5))
    md.box("wood", (-0.75, 0.25, -0.82), (0.3, 0.5, 0.06))
    for x in (-0.9, 0.9):
        for z in (-0.9, 0.9):
            md.box("darkwood", (x, 0.15, z), (0.06, 0.3, 0.06))
    for z in (-0.9, 0.9):
        md.box("wood", (0, 0.22, z), (1.8, 0.04, 0.03))
    # A scarecrow.
    md.box("darkwood", (0.55, 0.45, -0.55), (0.05, 0.9, 0.05))
    md.box("darkwood", (0.55, 0.7, -0.55), (0.45, 0.05, 0.05))
    md.box("cloth", (0.55, 0.62, -0.55), (0.2, 0.25, 0.1))
    md.box("thatch", (0.55, 0.88, -0.55), (0.18, 0.12, 0.18))
    return md


def lumber():
    md = Model()
    for x in (-0.7, 0.1):
        for z in (-0.7, -0.05):
            md.box("darkwood", (x, 0.35, z), (0.08, 0.7, 0.08))
    md.gable("wood", (-0.3, 0.7, -0.38), 1.1, 0.95, 0.4)
    for i, (y, n) in enumerate([(0.12, 4), (0.32, 3), (0.52, 2)]):
        for k in range(n):
            md.log("trunk", (0.55, y, 0.05 + (k - (n - 1) / 2) * 0.22), 0.1, 0.8, along="x")
    md.cyl("trunk", (-0.45, 0, 0.55), 0.17, 0.22)
    md.box("wheat", (-0.45, 0.225, 0.55), (0.3, 0.01, 0.3))
    md.box("darkwood", (-0.35, 0.35, 0.5), (0.04, 0.3, 0.04), tilt=0.4)
    md.box("iron", (-0.28, 0.48, 0.5), (0.12, 0.06, 0.03))
    return md


def quarry():
    md = Model()
    md.box("dirt", (0, 0.02, 0), (1.85, 0.04, 1.85))
    md.blob("rock", (-0.35, 0.3, -0.35), 0.5, squash=(1.2, 0.8, 1))
    md.blob("darkstone", (0.45, 0.2, -0.45), 0.32)
    for i, (x, z) in enumerate([(0.3, 0.35), (0.6, 0.35), (0.45, 0.62), (0.45, 0.48)]):
        md.box("stone", (x, 0.12 + (0.2 if i == 3 else 0), z), (0.26, 0.2, 0.22))
    md.box("darkwood", (-0.6, 0.6, 0.55), (0.07, 1.2, 0.07))
    md.box("darkwood", (-0.35, 1.15, 0.55), (0.6, 0.06, 0.06))
    md.box("cloth", (-0.1, 0.9, 0.55), (0.02, 0.5, 0.02))
    md.box("stone", (-0.1, 0.6, 0.55), (0.2, 0.15, 0.2))
    return md


def library():
    md = Model()
    md.box("stone", (0, 0.55, 0), (1.4, 1.1, 1.2))
    md.gable("slate", (0, 1.1, 0), 1.55, 1.35, 0.65)
    md.cyl("stone", (0.55, 0, -0.45), 0.28, 1.7)
    md.cone("slate", (0.55, 1.7, -0.45), 0.36, 0.55)
    door(md, -0.2, 0, 0.61, 0.32, 0.55)
    md.box("gold", (0.3, 0.75, 0.61), (0.22, 0.22, 0.03))
    window(md, -0.45, 0.8, 0.61)
    md.box("darkwood", (0.3, 0.75, 0.62), (0.25, 0.03, 0.02))
    return md


def barracks():
    md = Model()
    md.box("stone", (0, 0.1, -0.2), (1.8, 0.2, 1.15))
    md.box("wood", (0, 0.55, -0.2), (1.7, 0.7, 1.0))
    md.gable("roof", (0, 0.9, -0.2), 1.9, 1.2, 0.55)
    door(md, 0, 0.2, 0.31, 0.35, 0.5)
    for x in (-0.55, 0.55):
        window(md, x, 0.6, 0.31)
    # Training dummy and a weapon rack in the yard.
    md.box("darkwood", (-0.6, 0.3, 0.7), (0.06, 0.6, 0.06))
    md.blob("thatch", (-0.6, 0.55, 0.7), 0.14, squash=(1, 1.3, 1))
    md.box("darkwood", (0.45, 0.25, 0.7), (0.6, 0.05, 0.05))
    for i in range(3):
        md.box("iron", (0.25 + i * 0.2, 0.3, 0.72), (0.03, 0.5, 0.03))
    flag(md, (0.85, 0.3), 1.6, "moss")
    return md


def tower():
    md = Model()
    md.cyl("stone", (0, 0, 0), 0.4, 1.3, seg=8, r2=0.34)
    md.box("wood", (0, 1.36, 0), (0.85, 0.1, 0.85))
    for x in (-0.38, 0.38):
        for z in (-0.38, 0.38):
            md.box("darkwood", (x, 1.6, z), (0.06, 0.5, 0.06))
    md.pyramid("roof", (0, 1.85, 0), 0.95, 0.95, 0.5)
    for (x, z, rot) in [(0, 0.4, 0), (0, -0.4, 0), (0.4, 0, math.pi / 2), (-0.4, 0, math.pi / 2)]:
        md.box("wood", (x, 1.48, z), (0.8, 0.14, 0.04), rot=rot)
    flag(md, (0, 0), 0.5, "moss", base=2.35)
    return md


def forge():
    md = Model()
    md.box("darkstone", (0, 0.45, -0.15), (1.4, 0.9, 1.1))
    md.gable("slate", (0, 0.9, -0.15), 1.55, 1.25, 0.5)
    md.box("stone", (-0.45, 1.2, -0.35), (0.32, 1.3, 0.32))
    md.box("black", (-0.45, 1.86, -0.35), (0.22, 0.04, 0.22))
    md.box("black", (0.2, 0.3, 0.41), (0.5, 0.45, 0.03))
    md.box("fire", (0.2, 0.22, 0.42), (0.36, 0.22, 0.03))
    md.box("iron", (0.3, 0.2, 0.75), (0.3, 0.12, 0.14))
    md.box("darkstone", (0.3, 0.07, 0.75), (0.14, 0.14, 0.1))
    md.box("darkwood", (-0.45, 0.15, 0.7), (0.3, 0.3, 0.3))
    return md


def watermill():
    md = Model()
    md.box("water", (0, 0.03, 0), (0.6, 0.05, 2.0))
    md.box("plaster", (-0.55, 0.5, 0), (0.85, 1.0, 1.2))
    md.gable("roof", (-0.55, 1.0, 0), 1.05, 1.35, 0.5, rot=math.pi / 2)
    door(md, -0.55, 0, 0.61, 0.3, 0.5)
    # The wheel: paddles and spokes in the plane x = 0.1.
    for i in range(8):
        a = math.pi * i / 4
        y, z = 0.55 + 0.4 * math.sin(a), 0.4 * math.cos(a)
        md.box("wood", (0.12, y, z), (0.12, 0.14, 0.14))
    for i in range(4):
        a = math.pi * i / 4
        md_box = md.m("darkwood")
        start = len(md_box.verts)
        box(md_box, (0, 0, 0), (0.04, 0.85, 0.05))
        for k in range(start, len(md_box.verts)):
            x, y, z = md_box.verts[k]
            y2, z2 = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
            md_box.verts[k] = (x + 0.1, y2 + 0.55, z2)
    md.box("iron", (0.1, 0.55, 0), (0.18, 0.08, 0.08))
    return md


def wonder():
    md = Model()
    for i, (s, h) in enumerate([(2.8, 0.45), (2.3, 0.45), (1.8, 0.45), (1.3, 0.5)]):
        y = sum(hh for _, hh in [(2.8, 0.45), (2.3, 0.45), (1.8, 0.45), (1.3, 0.5)][:i])
        md.box("stone" if i % 2 == 0 else "plaster", (0, y + h / 2, 0), (s, h, s))
    md.blob("gold", (0, 2.05, 0), 0.5, squash=(1, 0.9, 1), jitter=0.02)
    md.cone("gold", (0, 2.35, 0), 0.12, 0.6)
    md.box("stone", (0, 0.45, 1.25), (0.6, 0.9, 0.5))
    for x, z in [(-1.3, -1.3), (1.3, -1.3), (-1.3, 1.3), (1.3, 1.3)]:
        md.cyl("stone", (x, 0, z), 0.12, 1.3)
        md.box("moss", (x, 1.1, z + 0.1), (0.04, 0.5, 0.22))
    return md


# Enemy sites ----------------------------------------------------------------------------------

def den():
    md = Model()
    md.blob("darkstone", (0, 0.4, -0.2), 0.8, squash=(1.2, 0.75, 1))
    md.blob("rock", (0.6, 0.25, 0.35), 0.4)
    md.blob("rock", (-0.65, 0.2, 0.3), 0.35)
    md.box("black", (0, 0.25, 0.45), (0.5, 0.4, 0.2))
    for x, z, r in [(0.3, 0.8, 0.3), (-0.2, 0.85, -0.5), (0.5, 0.65, 1.2)]:
        md.box("cloth", (x, 0.04, z), (0.25, 0.05, 0.05), rot=r)
    return md


def rocks():
    md = Model()
    md.blob("rock", (0, 0.25, 0), 0.38)
    md.blob("darkstone", (0.25, 0.15, 0.2), 0.22)
    return md


def mill():
    md = Model()
    md.box("stone", (0, 0.08, 0), (1.9, 0.16, 1.9))
    rings = lathe(md.m("stone"), [(0.72, 0.16), (0.55, 1.6)], segments=10)
    cap(md.m("stone"), rings[-1], (0, 1.6, 0), up=True)
    md.cone("darkthatch", (0, 1.6, 0), 0.72, 0.7, seg=10)
    door(md, 0, 0.16, 0.7, 0.32, 0.5)
    md.box("darkwood", (0, 1.35, 0.68), (0.12, 0.12, 0.12))
    for i in range(4):
        a = math.pi / 4 + math.pi / 2 * i
        cx, cy = -math.sin(a) * 0.6, 1.35 + math.cos(a) * 0.6
        md.box("cloth", (cx, cy, 0.74), (0.22, 1.1, 0.03), tilt=a)
        md.box("darkwood", (cx, cy, 0.72), (0.04, 1.15, 0.03), tilt=a)
    flag(md, (0, 0), 0.5, "enemy", base=2.25)
    return md


def hut():
    md = Model()
    md.box("bandit", (0, 0.35, 0), (1.25, 0.7, 1.0))
    md.gable("darkthatch", (0, 0.7, 0), 1.45, 1.25, 0.55)
    door(md, 0.2, 0, 0.51, 0.3, 0.45)
    md.box("enemy", (0.2, 0.5, 0.53), (0.32, 0.12, 0.02))
    md.box("darkwood", (-0.75, 0.25, 0.4), (0.3, 0.5, 0.3))
    return md


def watchtower():
    md = Model()
    for x in (-0.3, 0.3):
        for z in (-0.3, 0.3):
            md.box("darkwood", (x, 0.75, z), (0.08, 1.5, 0.08))
    md.box("wood", (0, 1.4, 0), (0.85, 0.08, 0.85))
    for (x, z, rot) in [(0, 0.4, 0), (0, -0.4, 0), (0.4, 0, math.pi / 2), (-0.4, 0, math.pi / 2)]:
        md.box("wood", (x, 1.55, z), (0.8, 0.22, 0.04), rot=rot)
    md.pyramid("darkthatch", (0, 1.95, 0), 0.9, 0.9, 0.45)
    for x in (-0.38, 0.38):
        for z in (-0.38, 0.38):
            md.box("darkwood", (x, 1.7, z), (0.05, 0.5, 0.05))
    flag(md, (0, 0), 0.45, "enemy", base=2.35)
    return md


def tent():
    md = Model()
    md.gable("tent", (0, 0, 0), 1.3, 1.5, 1.0, rot=math.pi / 2)
    md.box("black", (0, 0.25, 0.66), (0.3, 0.5, 0.02))
    md.box("darkwood", (0, 0.55, 0.7), (0.04, 1.1, 0.04))
    return md


def bigtent():
    md = Model()
    md.cone("tent", (0, 0, 0), 0.95, 1.6, seg=10)
    md.cyl("cloth", (0, 0, 0), 0.97, 0.25, seg=10)
    md.box("black", (0, 0.3, 0.85), (0.35, 0.55, 0.15))
    flag(md, (0, 0), 0.6, "enemy", base=1.55)
    return md


def fordtower():
    md = Model()
    md.box("darkstone", (0, 0.15, 0), (1.7, 0.3, 1.7))
    md.box("stone", (0, 1.2, 0), (1.3, 2.1, 1.3))
    crenels(md, "stone", 0, 2.25, 0, 0.65)
    md.box("darkwood", (0, 0.6, 0.66), (0.4, 0.6, 0.03))
    window(md, 0, 1.6, 0.66)
    md.box("enemy", (0.4, 1.4, 0.66), (0.24, 0.6, 0.02))
    flag(md, (0, 0), 0.7, "enemy", base=2.25)
    return md


def keep():
    md = Model()
    md.box("darkstone", (0, 0.15, 0), (2.7, 0.3, 2.7))
    md.box("darkstone", (0, 1.15, 0), (2.0, 1.7, 2.0))
    crenels(md, "darkstone", 0, 2.0, 0, 1.0)
    for x, z in [(-1.0, 1.0), (1.0, 1.0)]:
        md.cyl("stone", (x, 0.3, z), 0.35, 2.0)
        ring_crenels(md, "stone", x, 2.3, z, 0.3)
    md.box("darkwood", (0, 0.7, 1.01), (0.6, 0.8, 0.03))
    for x in (-0.55, 0.55):
        md.box("enemy", (x, 1.4, 1.01), (0.26, 0.7, 0.02))
    flag(md, (0, 0), 0.8, "enemy", base=2.0)
    return md


def stonetower():
    md = Model()
    md.cyl("darkstone", (0, 0, 0), 0.42, 1.7, seg=8, r2=0.38)
    ring_crenels(md, "darkstone", 0, 1.7, 0, 0.36)
    window(md, 0, 1.2, 0.41)
    flag(md, (0, 0), 0.6, "enemy", base=1.7)
    return md


def storehouse():
    md = Model()
    md.box("wood", (0, 0.45, -0.1), (1.5, 0.9, 1.2))
    md.gable("darkwood", (0, 0.9, -0.1), 1.65, 1.4, 0.55)
    md.box("darkwood", (0, 0.35, 0.51), (0.55, 0.7, 0.03))
    for x, z, s in [(-0.55, 0.75, 0.28), (-0.25, 0.8, 0.24), (0.6, 0.75, 0.3)]:
        md.box("wood", (x, s / 2, z), (s, s, s))
    return md


def chapel():
    md = Model()
    md.box("stone", (0, 0.6, -0.2), (1.3, 1.2, 2.0))
    md.gable("slate", (0, 1.2, -0.2), 2.15, 1.45, 0.7, rot=math.pi / 2)
    md.box("stone", (0, 1.0, 0.95), (0.7, 2.0, 0.6))
    md.pyramid("slate", (0, 2.0, 0.95), 0.75, 0.65, 0.9)
    md.box("gold", (0, 3.0, 0.95), (0.06, 0.2, 0.06))
    md.box("darkwood", (0, 0.4, 1.26), (0.35, 0.6, 0.03))
    md.box("gold", (0, 1.4, 1.26), (0.2, 0.2, 0.02))
    for z in (-0.8, -0.2):
        window(md, 0.66, 0.8, z, rot=math.pi / 2)
    return md


def castle():
    md = Model()
    md.box("darkstone", (0, 0.1, 0), (2.9, 0.2, 2.9))
    for (x, z, w, d) in [(0, 1.3, 2.6, 0.25), (0, -1.3, 2.6, 0.25), (1.3, 0, 0.25, 2.6), (-1.3, 0, 0.25, 2.6)]:
        md.box("stone", (x, 0.6, z), (w, 0.9, d))
    for x in (-1.3, 1.3):
        for z in (-1.3, 1.3):
            md.cyl("darkstone", (x, 0.2, z), 0.36, 1.4)
            md.cone("enemy", (x, 1.6, z), 0.46, 0.6)
    md.box("darkstone", (0, 1.2, -0.2), (1.3, 2.0, 1.3))
    crenels(md, "darkstone", 0, 2.2, -0.2, 0.65)
    md.box("darkwood", (0, 0.45, 1.44), (0.6, 0.7, 0.03))
    flag(md, (0, -0.2), 0.8, "enemy", base=2.2)
    return md


def rubble(size):
    md = Model()
    rng = np.random.default_rng(size * 13)
    md.box("dirt", (0, 0.02, 0), (size * 0.85, 0.04, size * 0.85))
    for _ in range(4 + size * 4):
        x, z = rng.uniform(-0.38, 0.38, 2) * size
        s = rng.uniform(0.12, 0.26) * (0.8 + 0.2 * size)
        md.box("darkstone" if rng.random() < 0.5 else "stone", (x, s / 2, z), (s, s * 0.7, s), rot=rng.uniform(0, 3))
    for _ in range(2 + size):
        x, z = rng.uniform(-0.35, 0.35, 2) * size
        md.box("darkwood", (x, 0.06, z), (0.5 * size ** 0.5, 0.05, 0.07), rot=rng.uniform(0, 3), tilt=rng.uniform(-0.3, 0.3))
    md.box("black", (0, 0.05, 0), (0.25 * size, 0.04, 0.25 * size))
    return md


# Troops and foes: about 0.8 tall, facing +z ----------------------------------------------------

def figure(md, tunic, legs="darkwood", head="skin", hat=None, hat_h=0.09, arms=None):
    for x in (-0.07, 0.07):
        md.box(legs, (x, 0.13, 0), (0.1, 0.26, 0.11))
    md.box(tunic, (0, 0.42, 0), (0.28, 0.32, 0.17))
    md.box(arms or tunic, (-0.18, 0.43, 0), (0.08, 0.26, 0.09))
    md.box(arms or tunic, (0.18, 0.43, 0), (0.08, 0.26, 0.09))
    md.box(head, (0, 0.68, 0), (0.19, 0.19, 0.19))
    if hat:
        md.box(hat, (0, 0.78 + hat_h / 2 - 0.02, 0), (0.22, hat_h, 0.22))
    md.box("black", (-0.045, 0.69, 0.096), (0.03, 0.04, 0.01))
    md.box("black", (0.045, 0.69, 0.096), (0.03, 0.04, 0.01))


def bow(md, x):
    for (y, z, t) in [(0.62, 0.08, 0.5), (0.45, 0.13, 0), (0.28, 0.08, -0.5)]:
        ms = md.m("darkwood")
        start = len(ms.verts)
        box(ms, (0, 0, 0), (0.03, 0.2, 0.03))
        for k in range(start, len(ms.verts)):
            px, py, pz = ms.verts[k]
            py2, pz2 = py * math.cos(t) - pz * math.sin(t), py * math.sin(t) + pz * math.cos(t)
            ms.verts[k] = (px + x, py2 + y, pz2 + z)
    md.box("cloth", (x, 0.45, 0.03), (0.01, 0.48, 0.01))


def warden():
    md = Model()
    figure(md, "tunic", hat="iron")
    md.box("iron", (0.22, 0.5, 0.18), (0.04, 0.42, 0.05))
    md.box("darkwood", (0.22, 0.3, 0.12), (0.12, 0.03, 0.05))
    md.box("moss", (-0.25, 0.43, 0.06), (0.05, 0.32, 0.26))
    md.box("gold", (-0.28, 0.43, 0.06), (0.01, 0.08, 0.08))
    return md


def archer():
    md = Model()
    figure(md, "tunic", hat="hood", hat_h=0.12)
    md.box("hood", (0, 0.66, -0.1), (0.2, 0.2, 0.06))
    bow(md, -0.24)
    md.box("darkwood", (0.1, 0.5, -0.12), (0.08, 0.3, 0.07), tilt=0.3)
    return md


def mount(md, coat, mane):
    md.box(coat, (0, 0.5, 0), (0.28, 0.26, 0.66))
    for x in (-0.09, 0.09):
        for z in (-0.24, 0.24):
            md.box(coat, (x, 0.2, z), (0.08, 0.4, 0.08))
    md.box(coat, (0, 0.72, 0.36), (0.16, 0.34, 0.16), tilt=0)
    md.box(coat, (0, 0.85, 0.48), (0.15, 0.14, 0.26))
    md.box(mane, (0, 0.8, 0.28), (0.06, 0.32, 0.1))
    md.box(mane, (0, 0.48, -0.36), (0.06, 0.28, 0.06))


def rider():
    md = Model()
    mount(md, "horse", "black")
    md.box("moss", (0, 0.64, 0), (0.3, 0.04, 0.3))
    for x in (-0.12, 0.12):
        md.box("darkwood", (x, 0.6, 0.02), (0.07, 0.16, 0.18))
    md.box("tunic", (0, 0.84, -0.02), (0.26, 0.3, 0.16))
    md.box("skin", (0, 1.08, -0.02), (0.18, 0.18, 0.18))
    md.box("iron", (0, 1.18, -0.02), (0.21, 0.08, 0.21))
    md.box("darkwood", (0.2, 0.92, 0.3), (0.04, 0.04, 0.9))
    md.box("iron", (0.2, 0.92, 0.78), (0.05, 0.05, 0.1))
    md.box("moss", (0.2, 0.98, 0.55), (0.02, 0.1, 0.14))
    return md


def wolf():
    md = Model()
    md.box("wolf", (0, 0.34, 0), (0.22, 0.22, 0.52))
    md.box("wolf", (0, 0.42, 0.3), (0.2, 0.18, 0.2))
    md.box("cloth", (0, 0.38, 0.44), (0.1, 0.08, 0.1))
    md.box("black", (0, 0.4, 0.5), (0.05, 0.04, 0.02))
    for x in (-0.07, 0.07):
        md.box("wolf", (x, 0.55, 0.26), (0.05, 0.08, 0.04))
        md.box("enemy", (x, 0.46, 0.4), (0.03, 0.03, 0.01))
        for z in (-0.18, 0.18):
            md.box("wolf", (x, 0.13, z), (0.07, 0.26, 0.07))
    md.box("wolf", (0, 0.42, -0.32), (0.07, 0.07, 0.24), tilt=0)
    return md


def bandit():
    md = Model()
    figure(md, "bandit", hat="enemy", hat_h=0.05)
    md.box("darkwood", (0.22, 0.5, 0.16), (0.07, 0.4, 0.07))
    md.box("darkwood", (0.22, 0.7, 0.16), (0.11, 0.12, 0.11))
    return md


def bowman():
    md = Model()
    figure(md, "bandit", hat="enemy", hat_h=0.12)
    md.box("enemy", (0, 0.66, -0.1), (0.2, 0.2, 0.06))
    bow(md, -0.24)
    return md


def guard():
    md = Model()
    figure(md, "darkstone", hat="iron", hat_h=0.1, arms="darkstone")
    md.box("enemy", (0, 0.42, 0.09), (0.2, 0.3, 0.01))
    md.box("darkwood", (0.22, 0.6, 0.12), (0.04, 1.0, 0.04))
    md.box("iron", (0.22, 1.12, 0.12), (0.06, 0.1, 0.06))
    return md


def knight():
    md = Model()
    figure(md, "steel", legs="iron", head="steel", hat="iron", hat_h=0.06, arms="iron")
    md.box("black", (0, 0.69, 0.097), (0.13, 0.03, 0.01))
    md.box("enemy", (0, 0.87, -0.02), (0.05, 0.12, 0.2))
    md.box("enemy", (0, 0.42, 0.09), (0.2, 0.3, 0.01))
    md.box("steel", (0.24, 0.55, 0.2), (0.05, 0.6, 0.06))
    md.box("gold", (0.24, 0.27, 0.2), (0.16, 0.03, 0.05))
    md.box("enemy", (-0.26, 0.43, 0.06), (0.05, 0.36, 0.28))
    return md


# Ground and scenery ---------------------------------------------------------------------------

def tree(md, x, z, kind, rng):
    s = rng.uniform(0.85, 1.25)
    if kind == 0:
        md.box("trunk", (x, 0.2 * s, z), (0.14 * s, 0.4 * s, 0.14 * s))
        for i, (r, y) in enumerate([(0.55, 0.35), (0.42, 0.75), (0.28, 1.1)]):
            md.cone("pine", (x, y * s, z), r * s, 0.6 * s, seg=6)
    else:
        md.box("trunk", (x, 0.3 * s, z), (0.14 * s, 0.6 * s, 0.14 * s))
        md.blob("leaf" if rng.random() < 0.6 else "leafdark", (x, 0.85 * s, z), 0.45 * s, squash=(1, 0.9, 1), jitter=0.12)


def ground(path, village, seed):
    """A 56-tile square with the 16-tile village plot in the middle and trees around it."""
    rng = np.random.default_rng(seed)
    md = Model()
    lo, hi = -20, 36
    for x in range(lo, hi):
        for z in range(lo, hi):
            inside = 0 <= x < 16 and 0 <= z < 16
            edge = village and (x in (-1, 16) and -1 <= z <= 16 or z in (-1, 16) and -1 <= x <= 16)
            if village and inside:
                name = "plot" if (x + z) % 2 == 0 else "plot2"
            elif edge:
                name = "dirt"
            else:
                name = "grass" if rng.random() < 0.55 else "grass2"
            m = md.m(name)
            m.quad((x, 0, z + 1), (x + 1, 0, z + 1), (x + 1, 0, z), (x, 0, z))
    # A skirt of earth under the edge, so the square reads as a raised board.
    md.box("soil", ((lo + hi) / 2, -0.3, (lo + hi) / 2), (hi - lo, 0.58, hi - lo))
    # Flowers and pebbles on the grass.
    for _ in range(140):
        x, z = rng.uniform(lo + 1, hi - 1, 2)
        if -2 < x < 18 and -2 < z < 18:
            continue
        md.box("flower" if rng.random() < 0.5 else "rock", (x, 0.03, z), (0.12, 0.06, 0.12))
    # Trees ring the plot, thicker further out.
    placed = 0
    while placed < 150:
        x, z = rng.uniform(lo + 1, hi - 1, 2)
        d = max(-x, x - 16, -z, z - 16)
        if d < 2.6 or rng.random() > min(1.0, (d - 1.5) / 5):
            continue
        tree(md, x, z, 0 if rng.random() < 0.45 else 1, rng)
        placed += 1
    if not village:
        # A stream across one corner of the wild ground.
        for i in range(40):
            t = i / 39
            md.box("water", (-6 + t * 4, 0.01, -14 + t * 50), (1.2, 0.03, 1.4))
    md.save(path)


def build(out):
    out.mkdir(parents=True, exist_ok=True)
    for f in out.glob("*.glb"):
        f.unlink()
    models = {
        "hall_1": hall(1), "hall_2": hall(2), "hall_3": hall(3), "house_1": house(1), "house_2": house(2),
        "farm": farm(), "lumber": lumber(), "quarry": quarry(), "library": library(), "barracks": barracks(),
        "tower": tower(), "forge": forge(), "watermill": watermill(), "wonder": wonder(),
        "den": den(), "rocks": rocks(), "mill": mill(), "hut": hut(), "watchtower": watchtower(), "tent": tent(),
        "bigtent": bigtent(), "fordtower": fordtower(), "keep": keep(), "stonetower": stonetower(),
        "storehouse": storehouse(), "chapel": chapel(), "castle": castle(),
        "rubble_1": rubble(1), "rubble_2": rubble(2), "rubble_3": rubble(3),
        "warden": warden(), "archer": archer(), "rider": rider(), "wolf": wolf(), "bandit": bandit(),
        "bowman": bowman(), "guard": guard(), "knight": knight(),
    }
    for name, md in models.items():
        md.save(out / f"{name}.glb")
    ground(out / "ground.glb", village=True, seed=3)
    ground(out / "field.glb", village=False, seed=4)
    print(len(models) + 2, "models")


if __name__ == "__main__":
    build(Path(sys.argv[1]))
