#!/usr/bin/env python3
"""Dibuja la pose del guantelete en PRIMERA persona sin abrir el juego.

El marco no es inventado: reproduce el de `ItemInHandRenderer` de 1.21.1.

    v' = T_arm + T_d + R_d * (S_d * (v - 0.5))

- `T_arm = (0.56, -0.52, -0.72)` es `applyItemArmTransform` (mano derecha). (⌒‿⌒)
- `T_d`, `R_d`, `S_d` son el bloque `display` del modelo, ya dividido por 16. (^o^)
- El `-0.5` va DESPUES del display e DENTRO de la rotacion: por eso la geometria se
  centra en (8,8,8) y no en el origen (ver docs/guantes-render.md). (￣ε￣＠)
- La camara esta en el origen mirando a -Z; el fov de Minecraft es el VERTICAL. (o_o)

Uso:
    python tools/gauntlet-preview.py                 # la pose actual del modelo
    python tools/gauntlet-preview.py --candidates    # la grilla de candidatas

Escribe `tools/gauntlet-preview.png` y no toca nada mas. o(≧∇≦o)
"""

import json
import math
import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODEL = os.path.join(ROOT, "src/main/resources/assets/cortescombat/models/weapon/guantes.json")
OUT = os.path.join(ROOT, "tools/gauntlet-preview.png")

# Pantalla de referencia: 854x480 es la ventana tipica del dev client. (μ_μ)
SCREEN_W, SCREEN_H = 854, 480
FOV = 70.0
ARM_T = (0.56, -0.52, -0.72)

# Recorte comun a todas las celdas: si cada una se recortara a su bbox, la altura
# relativa se perderia y no se podria juzgar "esta demasiado arriba". (￣^￣)
CROP = (380, 150, 854, 480)

NORMALS = {
    "north": (0, 0, -1),
    "south": (0, 0, 1),
    "east": (1, 0, 0),
    "west": (-1, 0, 0),
    "up": (0, 1, 0),
    "down": (0, -1, 0),
}


def read_png(path):
    data = open(path, "rb").read()
    i, idat = 8, b""
    while i < len(data):
        ln = struct.unpack(">I", data[i:i + 4])[0]
        typ, ch = data[i + 4:i + 8], data[i + 8:i + 8 + ln]
        i += 12 + ln
        if typ == b"IHDR":
            w, h, _bd, ct = struct.unpack(">IIBB", ch[:10])
        elif typ == b"IDAT":
            idat += ch
        elif typ == b"IEND":
            break
    raw = zlib.decompress(idat)
    chn = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ct]
    stride = w * chn
    out, prev, p = bytearray(), bytearray(stride), 0
    for _y in range(h):
        f = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if f == 1:
            for x in range(chn, stride):
                line[x] = (line[x] + line[x - chn]) & 255
        elif f == 2:
            for x in range(stride):
                line[x] = (line[x] + prev[x]) & 255
        elif f == 3:
            for x in range(stride):
                a = line[x - chn] if x >= chn else 0
                line[x] = (line[x] + ((a + prev[x]) >> 1)) & 255
        elif f == 4:
            for x in range(stride):
                a = line[x - chn] if x >= chn else 0
                b = prev[x]
                c = prev[x - chn] if x >= chn else 0
                pp = a + b - c
                pa, pb, pc = abs(pp - a), abs(pp - b), abs(pp - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[x] = (line[x] + pr) & 255
        out += line
        prev = line
    return w, h, chn, out


def write_png(path, w, h, rgb):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        raw += rgb[y * w * 3:(y + 1) * w * 3]

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
                           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))


def rotmat(rx, ry, rz):
    rx, ry, rz = math.radians(rx), math.radians(ry), math.radians(rz)
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    mx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    my = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    mz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]

    def mul(a, b):
        return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]

    # El orden del juego es Rx * Ry * Rz: se aplica Z primero y X ultimo. (^_^)
    return mul(mul(mx, my), mz)


def face_corners(el, d):
    x0, y0, z0 = [c / 16.0 for c in el["from"]]
    x1, y1, z1 = [c / 16.0 for c in el["to"]]
    if d == "north":
        return [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)]
    if d == "south":
        return [(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)]
    if d == "east":
        return [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)]
    if d == "west":
        return [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)]
    if d == "up":
        return [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)]
    return [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)]


def render(model, tex, size, rot, trans, scale):
    tw, th, chn, px = tex
    W, H = size
    tanh = math.tan(math.radians(FOV / 2))
    aspect = W / H
    img = bytearray([34, 66, 104]) * (W * H)
    zbuf = [1e9] * (W * H)
    r = rotmat(*rot)
    td = [c / 16.0 for c in trans]
    s = scale

    def texel(u, v):
        x = int(u * tw) % tw
        y = int(v * th) % th
        k = (y * tw + x) * chn
        return px[k], px[k + 1], px[k + 2], (px[k + 3] if chn == 4 else 255)

    def place(v):
        x, y, z = (v[0] - 0.5) * s, (v[1] - 0.5) * s, (v[2] - 0.5) * s
        return (
            r[0][0] * x + r[0][1] * y + r[0][2] * z + td[0] + ARM_T[0],
            r[1][0] * x + r[1][1] * y + r[1][2] * z + td[1] + ARM_T[1],
            r[2][0] * x + r[2][1] * y + r[2][2] * z + td[2] + ARM_T[2],
        )

    def project(p):
        z = -p[2]
        if z <= 0.01:  # detrás de la cámara (∩︵∩)
            return None
        return ((p[0] / (z * tanh * aspect) + 1) / 2 * W, (1 - p[1] / (z * tanh)) / 2 * H, z)

    light = (-0.35, 0.78, -0.52)
    norm = math.sqrt(sum(c * c for c in light))
    light = tuple(c / norm for c in light)

    for el in model["elements"]:
        for d, fc in el["faces"].items():
            uvs = [c / 16.0 for c in fc["uv"]]
            quad = [project(place(c)) for c in face_corners(el, d)]
            if any(p is None for p in quad):
                continue
            nx, ny, nz = NORMALS[d]
            wn = (r[0][0] * nx + r[0][1] * ny + r[0][2] * nz,
                  r[1][0] * nx + r[1][1] * ny + r[1][2] * nz,
                  r[2][0] * nx + r[2][1] * ny + r[2][2] * nz)
            shade = 0.45 + 0.70 * max(0.0, sum(a * b for a, b in zip(wn, light)))
            uvc = [(uvs[0], uvs[1]), (uvs[2], uvs[1]), (uvs[2], uvs[3]), (uvs[0], uvs[3])]
            for tri in ((0, 1, 2), (0, 2, 3)):
                p0, p1, p2 = quad[tri[0]], quad[tri[1]], quad[tri[2]]
                u0, u1, u2 = uvc[tri[0]], uvc[tri[1]], uvc[tri[2]]
                minx = max(0, int(min(p0[0], p1[0], p2[0])))
                maxx = min(W - 1, int(max(p0[0], p1[0], p2[0])) + 1)
                miny = max(0, int(min(p0[1], p1[1], p2[1])))
                maxy = min(H - 1, int(max(p0[1], p1[1], p2[1])) + 1)
                den = (p1[1] - p2[1]) * (p0[0] - p2[0]) + (p2[0] - p1[0]) * (p0[1] - p2[1])
                if abs(den) < 1e-9:
                    continue
                for py in range(miny, maxy + 1):
                    for pxx in range(minx, maxx + 1):
                        a = ((p1[1] - p2[1]) * (pxx - p2[0]) + (p2[0] - p1[0]) * (py - p2[1])) / den
                        b = ((p2[1] - p0[1]) * (pxx - p2[0]) + (p0[0] - p2[0]) * (py - p2[1])) / den
                        c = 1 - a - b
                        if a < 0 or b < 0 or c < 0:
                            continue
                        z = a * p0[2] + b * p1[2] + c * p2[2]
                        idx = py * W + pxx
                        if z >= zbuf[idx]:
                            continue
                        u = a * u0[0] + b * u1[0] + c * u2[0]
                        v = a * u0[1] + b * u1[1] + c * u2[1]
                        cr, cg, cb, ca = texel(u, v)
                        if ca < 10:
                            continue
                        zbuf[idx] = z
                        img[idx * 3] = min(255, int(cr * shade))
                        img[idx * 3 + 1] = min(255, int(cg * shade))
                        img[idx * 3 + 2] = min(255, int(cb * shade))
    return img


def crop_scale(img, w, h, box, tw, th):
    x0, y0, x1, y1 = box
    out = bytearray(tw * th * 3)
    for y in range(th):
        sy = y0 + (y * (y1 - y0)) // th
        for x in range(tw):
            sx = x0 + (x * (x1 - x0)) // tw
            si = (sy * w + sx) * 3
            di = (y * tw + x) * 3
            out[di:di + 3] = img[si:si + 3]
    return out


def montage(tiles, cols, tw, th):
    rows = (len(tiles) + cols - 1) // cols
    mw, mh = tw * cols, th * rows
    canvas = bytearray([16, 16, 16]) * (mw * mh)
    for i, tile in enumerate(tiles):
        ox, oy = (i % cols) * tw, (i // cols) * th
        for y in range(th):
            di = ((oy + y) * mw + ox) * 3
            canvas[di:di + tw * 3] = tile[y * tw * 3:(y + 1) * tw * 3]
        # separador blanco entre celdas, para no confundir donde termina una. (o_o)
        for x in range(tw):
            di = ((oy) * mw + ox + x) * 3
            canvas[di:di + 3] = b"\xff\xff\xff"
        for y in range(th):
            di = ((oy + y) * mw + ox) * 3
            canvas[di:di + 3] = b"\xff\xff\xff"
    return mw, mh, canvas


def main():
    model = json.load(open(MODEL, encoding="utf-8"))
    tex_path = os.path.join(ROOT, "src/main/resources/assets/cortescombat/textures/item/iron_guantelete.png")
    tex = read_png(tex_path)
    fp = model["display"]["firstperson_righthand"]

    if "--candidates" in sys.argv:
        # (etiqueta, rotacion, traslacion) — todas en el frame de la mano derecha. (￣▽￣)
        cands = [
            ("fwd90", (90, 0, -8), (-3, 2, 0)),
            ("mira120", (120, 0, -25), (-3, 2, 0)),
            ("mira140", (140, 0, -25), (-3, 2, 0)),
            ("mira160", (160, 0, -25), (-3, 2, 0)),
            ("mira150", (150, 0, -35), (-3, 2, 0)),
            ("mira150b", (150, 0, -15), (-3, 2, 0)),
        ]
        tiles = []
        for _label, rot, tr in cands:
            full = render(model, tex, (SCREEN_W, SCREEN_H), rot, tr, 1.0)
            tiles.append(crop_scale(full, SCREEN_W, SCREEN_H, CROP, 470, 330))
        mw, mh, canvas = montage(tiles, 2, 470, 330)
        write_png(OUT, mw, mh, canvas)
        print("candidatas:", ", ".join(c[0] for c in cands))
        print("grilla 2 columnas:", OUT)
        return

    full = render(model, tex, (SCREEN_W, SCREEN_H), fp["rotation"], fp["translation"], fp["scale"][0])
    tile = crop_scale(full, SCREEN_W, SCREEN_H, CROP, 470, 330)
    write_png(OUT, 470, 330, tile)
    print("rot", fp["rotation"], "trans", fp["translation"], "->", OUT)


if __name__ == "__main__":
    main()
