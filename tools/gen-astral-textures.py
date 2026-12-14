"""Genera las texturas del cosmos astral: gema, residuo, haz, velo, iconos. (o_o)

Es el equivalente en textura del shader `astral`: un vacio casi negro con estrellas-pixel
dispersas, como el bloque del portal del End, en la paleta astral (blanco calido, brasa,
carmesi y algun azul/violeta). Se corre con `python tools/gen-astral-textures.py` desde la
raiz del repo y pisa las salidas de forma determinista. (^_^)
"""
import math
import os
import shutil

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat", "textures")

# Paleta de estrellas: (color, techo acumulado). (o_o)
STAR_TINTS = [
    ((255, 236, 204), 0.36),   # blanco calido
    ((255, 120, 45), 0.62),    # brasa
    ((205, 30, 36), 0.82),     # carmesi
    ((150, 200, 255), 0.93),   # azul palido
    ((176, 124, 250), 1.00),   # violeta
]

VOID = (5, 2, 7)


def h2(x, y, seed=0.0):
    """Hash determinista 0..1 por celda. (o_o)"""
    n = math.sin(x * 127.1 + y * 311.7 + seed * 74.7) * 43758.5453
    return n - math.floor(n)


def star_tint(pick):
    for colour, ceiling in STAR_TINTS:
        if pick <= ceiling:
            return colour
    return STAR_TINTS[-1][0]


def star_cells(size, cell, seed, threshold):
    """Las celdas con estrella: (x, y, color, brillo, fase, velocidad). (o_o)"""
    cells = []
    cols = max(1, size // cell)
    for cy in range(cols):
        for cx in range(cols):
            if h2(cx, cy, seed) > threshold:
                continue
            x = cx * cell + int(h2(cx, cy, seed + 1.7) * cell)
            y = cy * cell + int(h2(cx, cy, seed + 2.3) * cell)
            colour = star_tint(h2(cx, cy, seed + 3.1))
            base = 0.35 + 0.65 * h2(cx, cy, seed + 4.9)
            phase = h2(cx, cy, seed + 5.7) * math.tau
            speed = 1.0 if h2(cx, cy, seed + 6.3) > 0.5 else 2.0
            cells.append((x % size, y % size, colour, base, phase, speed))
    return cells


def star_frame(size, t, frames, seed, cell, threshold, background=VOID):
    """Un cuadro del campo de estrellas con parpadeo periodico. (o_o)"""
    img = Image.new("RGB", (size, size), background)
    px = img.load()
    for x, y, colour, base, phase, speed in star_cells(size, cell, seed, threshold):
        wave = 0.5 + 0.5 * math.sin(phase + t * math.tau * speed / frames)
        bright = base * (0.30 + 0.70 * wave)
        if bright < 0.16:
            px[x, y] = background
            continue
        px[x, y] = tuple(int(c * bright) for c in colour)
    return img


def star_strip(size, frames, seed, cell, threshold):
    out = Image.new("RGB", (size, size * frames))
    for f in range(frames):
        out.paste(star_frame(size, f, frames, seed, cell, threshold), (0, f * size))
    return out


def write_animated(rel_path, size, frames, frametime, seed, cell, threshold):
    path = os.path.join(ASSETS, rel_path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    star_strip(size, frames, seed, cell, threshold).save(path)
    with open(path + ".mcmeta", "w", encoding="utf-8") as handle:
        handle.write('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true\n  }\n}\n'
                     % frametime)


def save(rel_path, img):
    path = os.path.join(ASSETS, rel_path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def crystal_icon():
    """Larvikita: un racimo de cristal negro-rojizo, pixel art de 16x16. (o_o)"""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    shard = [(8, 1), (11, 6), (10, 13), (7, 15), (5, 10), (6, 5)]
    d.polygon(shard, fill=(70, 4, 10, 255))
    d.line([(8, 1), (6, 5), (5, 10), (7, 15)], fill=(255, 96, 48, 255))
    d.line([(8, 1), (11, 6), (10, 13)], fill=(150, 12, 22, 255))
    d.line([(8, 3), (8, 12)], fill=(200, 30, 30, 255))
    d.point([(7, 4), (8, 7), (9, 9)], fill=(255, 190, 120, 255))
    return img


def lens_icon():
    """Lente de amatista: un aro de amatista con brillo, 16x16. (o_o)"""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((2, 2, 13, 13), fill=(54, 20, 78, 255), outline=(150, 110, 220, 255))
    d.ellipse((4, 4, 11, 11), fill=(190, 150, 240, 255))
    d.arc((4, 4, 11, 11), 200, 320, fill=(255, 255, 255, 255))
    d.point([(6, 6), (7, 5)], fill=(255, 255, 255, 255))
    d.point([(10, 10)], fill=(110, 70, 170, 255))
    return img


def effect_icon():
    """Desfase Astral: un nucleo negro-rojizo con aureola, 18x18. (o_o)"""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((2, 2, 15, 15), fill=(60, 3, 8, 255))
    d.ellipse((4, 4, 13, 13), fill=(160, 18, 24, 255))
    d.ellipse((7, 7, 10, 10), fill=(6, 0, 4, 255))
    d.arc((4, 4, 13, 13), 190, 330, fill=(255, 130, 60, 255))
    d.point([(5, 5), (12, 12)], fill=(255, 200, 140, 255))
    return img


def veil():
    """Velo de vision: 256x256, estrellas blancas con alfa sobre un tinte tenue. (o_o)"""
    size = 256
    img = Image.new("RGBA", (size, size), (255, 255, 255, 22))
    px = img.load()
    for x, y, _colour, base, phase, _speed in star_cells(size, 10, 3.7, 0.80):
        wave = 0.5 + 0.5 * math.sin(phase)
        bright = base * (0.45 + 0.55 * wave)
        alpha = int(min(255, 120 + 135 * bright))
        px[x, y] = (255, 255, 255, alpha)
        # Una segunda capa tenue alrededor para que la estrella se lea en pantalla. (o_o)
        for dx, dy in ((1, 0), (0, 1)):
            if x + dx < size and y + dy < size:
                px[x + dx, y + dy] = (255, 255, 255, max(px[x + dx, y + dy][3], alpha // 3))
    return img


def stars():
    """Mapa de estrellas 128x128 para las capas del shader: mitad del 256 del portal del End.
    Fondo negro con pixeles blancos, bloques 2x2 y halos grises, tileable. (o_o)"""
    size = 128
    img = Image.new("RGB", (size, size), (0, 0, 0))
    px = img.load()

    def put(x, y, v):
        x %= size
        y %= size
        v = max(0, min(255, int(v)))
        if v > px[x, y][0]:
            px[x, y] = (v, v, v)

    # Estrellas principales: ~143 de las 4096 celdas de 2x2 (3.5%), como la densidad de end_portal.png.
    for cy in range(size // 2):
        for cx in range(size // 2):
            if h2(cx, cy, 41.3) > 0.035:
                continue
            x = cx * 2 + int(h2(cx, cy, 42.7) * 2)
            y = cy * 2 + int(h2(cx, cy, 43.9) * 2)
            v = 140 + 115 * h2(cx, cy, 44.3)
            put(x, y, v)
            if h2(cx, cy, 45.1) < 0.08:
                # Las pocas estrellas grandes son un bloque de 2x2, como en end_portal.png.
                put(x + 1, y, v * 0.7)
                put(x, y + 1, v * 0.7)
                put(x + 1, y + 1, v * 0.5)
            elif h2(cx, cy, 46.3) < 0.4:
                # Halo gris tenue en uno a tres pixeles vecinos.
                for i in range(1 + int(h2(cx, cy, 47.1) * 3)):
                    ox = int(h2(cx, cy, 48.1 + i) * 3) - 1
                    oy = int(h2(cx, cy, 49.3 + i) * 3) - 1
                    if ox != 0 or oy != 0:
                        put(x + ox, y + oy, v * (0.14 + 0.20 * h2(cx, cy, 50.1 + i)))
    # Polvo tenue disperso por todo el mapa.
    for cy in range(size):
        for cx in range(size):
            if h2(cx, cy, 61.7) < 0.012:
                put(cx, cy, 20 + 55 * h2(cx, cy, 62.9))
    return img


def main():
    # Bloque y gema: vacio oscuro con estrellas-pixel que parpadean. (o_o)
    write_animated("block/residuo_astral.png", 16, 16, 4, 0.0, 4, 0.55)
    write_animated("item/colimador_gema.png", 16, 16, 3, 2.2, 4, 0.48)
    save("effect/astral_stars.png", stars())
    old_core = os.path.join(ASSETS, "effect", "astral_core.png")
    if os.path.isfile(old_core):
        os.remove(old_core)
    save("gui/astral_veil.png", veil())
    save("item/larvikita.png", crystal_icon())
    save("item/lente_amatista.png", lens_icon())
    save("mob_effect/desfase_astral.png", effect_icon())

    src = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat",
                       "models", "entity", "colimador_tex.png")
    dst = os.path.join(ASSETS, "item", "colimador.png")
    if os.path.isfile(src):
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(src, dst)
    print("texturas astrales generadas")


if __name__ == "__main__":
    main()
