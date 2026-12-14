"""Genera las texturas del cosmos astral: gema, residuo, haz, velo, iconos. (o_o)

Es el equivalente en textura del shader `astral`: ruido de senos que se derrite y
paleta de negro a rojo. Se corre con `python tools/gen-astral-textures.py` desde
la raiz del repo y pisa las salidas de forma determinista. (^_^)
"""
import math
import os
import shutil

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat", "textures")


def cosmos(x, y, size, t, seed=0.0):
    """Un valor 0..1 del cosmos que se derrite, periodico para tilear. (o_o)"""
    u = x / size * math.tau
    v = y / size * math.tau
    a = math.sin(2.0 * u + 1.7 * t + seed) * math.cos(3.0 * v - 0.9 * t)
    b = math.sin(5.0 * u - 2.0 * v + 1.3 * t + seed * 0.7) * 0.5
    c = math.cos(4.0 * v + 2.0 * u - 1.1 * t + seed * 1.3) * 0.35
    d = math.sin(7.0 * v + 3.0 * u + 2.1 * t + seed * 2.1) * 0.18
    n = 0.5 + 0.5 * (a + b + c + d) / 1.4
    return max(0.0, min(1.0, n))


def palette(n):
    """Negro -> carmesi -> brasa. (o_o)"""
    black = (4, 0, 3)
    crimson = (132, 8, 16)
    ember = (255, 82, 30)
    if n < 0.62:
        k = n / 0.62
        return tuple(int(black[i] + (crimson[i] - black[i]) * k) for i in range(3))
    k = (n - 0.62) / 0.38
    return tuple(int(crimson[i] + (ember[i] - crimson[i]) * k) for i in range(3))


def frame(size, t, seed=0.0):
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = cosmos(x, y, size, t, seed)
            # Algunas chispas que viajan con el tiempo. (o_o)
            if math.sin(x * 12.9898 + y * 78.233 + t * 3.1 + seed) > 0.995:
                n = min(1.0, n + 0.35)
            px[x, y] = palette(n)
    return img


def strip(size, frames, seed=0.0):
    out = Image.new("RGB", (size, size * frames))
    for f in range(frames):
        out.paste(frame(size, f * 0.85, seed), (0, f * size))
    return out


def write_animated(rel_path, size, frames, frametime, seed=0.0):
    path = os.path.join(ASSETS, rel_path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    strip(size, frames, seed).save(path)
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
    """Velo de vision: 64x64 tileable, blanco con alfa, para tintar en pantalla. (o_o)"""
    size = 64
    img = Image.new("RGBA", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = cosmos(x, y, size, 0.6, 3.7)
            a = int(max(0.0, min(1.0, (n - 0.25) / 0.75)) * 235)
            bright = int(170 + 85 * n)
            px[x, y] = (bright, bright, bright, a)
    return img


def core():
    """Grano del haz que muestrea el shader: 32x32 en gris. (o_o)"""
    size = 32
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = cosmos(x, y, size, 1.4, 7.1)
            g = int(60 + 195 * n)
            px[x, y] = (g, g, g)
    return img


def main():
    write_animated("block/residuo_astral.png", 16, 16, 4, 0.0)
    write_animated("item/colimador_gema.png", 16, 16, 3, 2.2)
    save("effect/astral_core.png", core())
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
