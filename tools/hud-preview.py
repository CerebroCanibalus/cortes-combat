"""Previsualizacion del centro del HUD con la barrita lateral del offhand.

Sirve para decidir como se ve un widget SIN abrir el juego: dibuja la mira, los
orbes, la barra de carga y las barras laterales de cooldown (con su degradado y
sus corchetes, con el arte real), y el widget nuevo con la misma geometria y los
mismos numeros que el codigo.

    python tools/hud-preview.py
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat",
                    "textures", "gui", "sprites", "hud")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hud-preview.png")

BAR_INSET = 5
ALPHA_NEAR_BRACKET = 175
ALPHA_NEAR_CROSSHAIR = 0
WIDGET_ALPHA = 0.42
RELOAD_EMPHASIS = 0.55
RELOAD_HIGHLIGHT = 0.25
CROSSHAIR_SIZE = 15
BAR_THICKNESS = 2
CHARGE_W, CHARGE_H, CHARGE_GAP = 30, 15, 9
ORB_SIZE, ORB_SPACING, ORB_OFFSET = 9, 3, 14

GUI_W, GUI_H = 960, 540
FOV = 70.0
CONE = 35.0

OFF_LENGTH = 24      # la barrita chica: cuanto mide
OFF_DROP = 4         # cuantas filas por debajo de la principal
ZOOM = 4


def jround(x):
    return math.floor(x + 0.5)


def smoothstep(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3.0 - 2.0 * t)


def bar_alpha(i, length, filled):
    if length <= 0 or i < 0 or i >= filled:
        return 0
    t = 1.0 if length <= 1 else i / (length - 1)
    shape = jround(ALPHA_NEAR_CROSSHAIR
                   + (ALPHA_NEAR_BRACKET - ALPHA_NEAR_CROSSHAIR) * smoothstep(t))
    return jround(shape * WIDGET_ALPHA)


def reload_emphasis(ratio):
    r = max(0.0, min(1.0, ratio))
    return 1.0 + RELOAD_EMPHASIS * (1.0 - r)


def highlight(rgb, emphasis):
    t = max(0.0, min(1.0, emphasis - 1.0)) * RELOAD_HIGHLIGHT
    if t <= 0.0:
        return rgb & 0xFFFFFF
    r = (rgb >> 16) & 0xFF
    g = (rgb >> 8) & 0xFF
    b = rgb & 0xFF
    return ((jround(r + (255 - r) * t) << 16)
            | (jround(g + (255 - g) * t) << 8)
            | jround(b + (255 - b) * t))


def half_span(angle, height, fov):
    half_fov = math.radians(fov) / 2.0
    px_per_rad = (height / 2.0) / math.tan(half_fov)
    return jround(px_per_rad * math.tan(math.radians(angle)))


def fondo(w, h):
    img = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)],
               fill=(int(20 + 12 * (1 - t)), int(30 + 16 * (1 - t)), int(26 + 12 * (1 - t)), 255))
    d.ellipse([w * 0.04, h * 0.55, w * 0.30, h * 0.95], fill=(34, 46, 40, 255))
    d.ellipse([w * 0.68, h * 0.08, w * 0.92, h * 0.40], fill=(30, 42, 48, 255))
    return img


def panel(ratio_main, ratio_off, charge_ratio, label):
    W, H = 300, 90
    img = fondo(W, H)
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = W // 2, H // 2
    reach = jround(CROSSHAIR_SIZE / 2)

    span = half_span(CONE, GUI_H, FOV)
    inner = span - BAR_INSET
    length = max(0, inner - reach)

    def lateral(ratio, y, ln, rgb, presence):
        filled = jround(ln * ratio)
        for side in (-1, 1):
            for i in range(ln):
                shape = bar_alpha(i, ln, filled)
                if shape <= 0:
                    continue
                alpha = jround(shape * presence)
                if alpha <= 0:
                    continue
                x = cx + side * (reach + 1 + i)
                d.rectangle([x, y, x + 1, y + BAR_THICKNESS],
                            fill=(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha))

    em_main = reload_emphasis(ratio_main)
    rgb_main = highlight(0xFFFFFF, em_main)
    lateral(ratio_main, cy - BAR_THICKNESS // 2, length, rgb_main, em_main)

    # los corchetes, con el arte real (espejo)
    br = Image.open(os.path.join(SRC, "cooldown_corchetes.png")).convert("RGBA")
    ap = br.load()
    runs = []
    for y in range(br.height):
        x = 0
        while x < br.width:
            if ap[x, y][3] > 16:
                x0 = x
                while x < br.width and ap[x, y][3] > 16:
                    x += 1
                runs.append((x0, x - 1, y))
            else:
                x += 1
    peak = max((ap[x, y][3] for x in range(br.width) for y in range(br.height)
                if ap[x, y][3] > 16), default=255)
    for (x0, x1, y) in runs:
        a = jround((peak * WIDGET_ALPHA) * em_main)
        col = (rgb_main >> 16 & 0xFF, rgb_main >> 8 & 0xFF, rgb_main & 0xFF, a)
        d.rectangle([cx + span - x1, cy - br.height // 2 + y,
                     cx + span - x0, cy - br.height // 2 + y + 1], fill=col)
        d.rectangle([cx - span + x0, cy - br.height // 2 + y,
                     cx - span + x1, cy - br.height // 2 + y + 1], fill=col)

    # orbes
    orb = Image.open(os.path.join(SRC, "crosshair_shield_indicator_full.png")).convert("RGBA")
    total = 3 * ORB_SIZE + 2 * ORB_SPACING
    for i in range(3):
        img.alpha_composite(orb, (cx - total // 2 + i * (ORB_SIZE + ORB_SPACING), cy - ORB_OFFSET))

    # barra de carga: el zocalo y la parte llena
    empty = Image.open(os.path.join(SRC, "charge_bar_emtpy.png")).convert("RGBA")
    full = Image.open(os.path.join(SRC, "charge_bar.png")).convert("RGBA")
    y_charge = cy + reach + CHARGE_GAP
    img.alpha_composite(empty, (cx - CHARGE_W // 2, y_charge))
    if charge_ratio > 0:
        filled = max(1, jround(CHARGE_W * charge_ratio))
        img.alpha_composite(full.crop((0, 0, filled, CHARGE_H)), (cx - CHARGE_W // 2, y_charge))

    cross = Image.open(os.path.join(SRC, "crosshair.png")).convert("RGBA")
    img.alpha_composite(cross, (cx - cross.width // 2, cy - cross.height // 2))

    # LA BARRITA DEL OFFHAND: lateral, chica, debajo de la principal
    if ratio_off is not None:
        em_off = reload_emphasis(ratio_off)
        rgb_off = highlight(0xFFFFFF, em_off)
        lateral(ratio_off, cy + OFF_DROP, OFF_LENGTH, rgb_off, em_off)

    d.text((5, 4), label, fill=(215, 225, 220, 255))
    return img


def main():
    tiles = [
        panel(1.0, 0.0, 0.55, "principal lista, offhand recien golpeada"),
        panel(0.35, 0.45, 0.45, "ambas a medias, la barra muestra la de la offhand"),
        panel(0.0, 1.0, 0.0, "principal recargando, offhand lista"),
    ]
    W, H = tiles[0].size
    sheet = Image.new("RGBA", (W, (H + 16) * len(tiles) + 16), (12, 16, 15, 255))
    d = ImageDraw.Draw(sheet)
    d.text((5, 3), "la barrita lateral del offhand, debajo de las principales (x%d)" % ZOOM,
           fill=(235, 235, 235, 255))
    for i, t in enumerate(tiles):
        sheet.paste(t, (0, 16 + i * (H + 16)))
    sheet = sheet.resize((sheet.width * ZOOM, sheet.height * ZOOM), Image.NEAREST)
    sheet.convert("RGB").save(OUT)
    print(OUT, sheet.size)


main()
