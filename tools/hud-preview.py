"""Previsualizacion de un widget del HUD, con los sprites reales del proyecto.

Sirve para decidir como se ve un widget SIN abrir el juego: dibuja el centro del
HUD (la mira, los orbes de guarda y la barra de carga, con su arte real) y el
widget nuevo, con la misma geometria y los mismos numeros que el codigo.

El fondo es de mentira; todo lo demas es lo que el juego dibuja.

    python tools/hud-preview.py
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat",
                    "textures", "gui", "sprites", "hud")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hud-preview.png")

ALPHA_NEAR_BRACKET = 175
WIDGET_ALPHA = 0.42
RELOAD_EMPHASIS = 0.55
RELOAD_HIGHLIGHT = 0.25
CROSSHAIR_SIZE = 15
CHARGE_W, CHARGE_H, CHARGE_GAP = 30, 15, 9
ORB_SIZE, ORB_SPACING, ORB_OFFSET = 9, 3, 14
BAR_WIDTH = 24
BAR_THICKNESS = 2
OFFSET = 5
ZOOM = 9


def jround(x):
    return math.floor(x + 0.5)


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


def fondo(w, h):
    img = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)],
               fill=(int(20 + 12 * (1 - t)), int(30 + 16 * (1 - t)), int(26 + 12 * (1 - t)), 255))
    d.ellipse([w * 0.02, h * 0.58, w * 0.36, h * 1.02], fill=(34, 46, 40, 255))
    d.ellipse([w * 0.66, h * 0.04, w * 0.96, h * 0.42], fill=(30, 42, 48, 255))
    return img


def panel(w, h, ratio, label, con_arma=True):
    img = fondo(w, h)
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = w // 2, h // 2
    reach = jround(CROSSHAIR_SIZE / 2)

    orb = Image.open(SRC + r"\crosshair_shield_indicator_full.png").convert("RGBA")
    total = 3 * ORB_SIZE + 2 * ORB_SPACING
    for i in range(3):
        img.alpha_composite(orb, (cx - total // 2 + i * (ORB_SIZE + ORB_SPACING), cy - ORB_OFFSET))

    empty = Image.open(SRC + r"\charge_bar_emtpy.png").convert("RGBA")
    full = Image.open(SRC + r"\charge_bar.png").convert("RGBA")
    y_charge = cy + reach + CHARGE_GAP
    img.alpha_composite(empty, (cx - CHARGE_W // 2, y_charge))
    filled = max(1, jround(CHARGE_W * 0.55))
    img.alpha_composite(full.crop((0, 0, filled, CHARGE_H)), (cx - CHARGE_W // 2, y_charge))

    cross = Image.open(SRC + r"\crosshair.png").convert("RGBA")
    img.alpha_composite(cross, (cx - cross.width // 2, cy - cross.height // 2))

    if con_arma:
        emphasis = reload_emphasis(ratio)
        rgb = highlight(0xFFFFFF, emphasis)
        presence = emphasis
        alpha = jround(jround(ALPHA_NEAR_BRACKET * WIDGET_ALPHA) * presence)
        fill = jround(BAR_WIDTH * ratio)
        y = cy + OFFSET
        x0 = cx - BAR_WIDTH // 2
        if alpha > 0 and fill > 0:
            d.rectangle([x0, y, x0 + fill, y + BAR_THICKNESS],
                        fill=(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha))

    d.text((5, 4), label, fill=(215, 225, 220, 255))
    return img


def main():
    W, H = 118, 100
    tiles = [
        panel(W, H, 0.0, "recien golpeada"),
        panel(W, H, 0.45, "a medias"),
        panel(W, H, 1.0, "lista"),
        panel(W, H, 0.0, "sin arma en la offhand", con_arma=False),
    ]
    sheet = Image.new("RGBA", (W * len(tiles), H + 16), (12, 16, 15, 255))
    for i, t in enumerate(tiles):
        sheet.paste(t, (i * W, 14))
    d = ImageDraw.Draw(sheet)
    d.text((5, 3), "la barrita del offhand, con el HUD real alrededor (x%d)" % ZOOM,
           fill=(235, 235, 235, 255))
    sheet = sheet.resize((sheet.width * ZOOM, sheet.height * ZOOM), Image.NEAREST)
    sheet.convert("RGB").save(OUT)
    print(OUT, sheet.size)


main()
