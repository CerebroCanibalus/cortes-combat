"""Genera las texturas de los guanteletes y del nucleo del guardian.

Las texturas del mod son 16x16 RGBA pintadas a mano. Estas son **generadas**: el objetivo es
que el item se vea y se distinga por tier, no reemplazar el arte del autor.

    python tools/gen-glove-textures.py

Salida: src/main/resources/assets/cortescombat/textures/item/<tier>_guantes.png
        src/main/resources/assets/cortescombat/textures/item/warden_core.png
"""

import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat",
                    "textures", "item")

# La forma del guante: 'c' el puño (la parte que pega), '=' el pulgar, 'w' la muñeca.
# El sprite va en diagonal porque el item se dibuja "en la mano" (handheld).
MASK = [
    "                ",
    "             cc ",
    "           ccccc",
    "          cccccc",
    "         ccccccc",
    "        ccccccc ",
    "      ===cccc  ",
    "     ===cccc   ",
    "    ===cccc    ",
    "   ===ccc      ",
    "  ===cc        ",
    " wwwcc         ",
    "wwwww          ",
    "wwwww          ",
    " wwww          ",
    "               ",
]

# (sombra, cuerpo, luz, puño, muñeca) por tier.
TIERS = {
    "copper":    ((0x6b, 0x38, 0x1c), (0xb8, 0x6a, 0x33), (0xe0, 0x9a, 0x5e),
                  (0xd8, 0x8a, 0x4a), (0x4f, 0x2c, 0x18)),
    "iron":      ((0x50, 0x54, 0x58), (0xa8, 0xad, 0xb2), (0xe2, 0xe6, 0xea),
                  (0xc8, 0xcd, 0xd2), (0x3a, 0x3d, 0x40)),
    "golden":    ((0x8a, 0x5f, 0x11), (0xe0, 0xb4, 0x36), (0xfa, 0xe6, 0x8c),
                  (0xf0, 0xc9, 0x4e), (0x6b, 0x47, 0x0d)),
    "diamond":   ((0x1f, 0x7a, 0x74), (0x4f, 0xd6, 0xc8), (0xb6, 0xf6, 0xee),
                  (0x74, 0xe6, 0xda), (0x15, 0x55, 0x52)),
    "netherite": ((0x2b, 0x22, 0x33), (0x55, 0x47, 0x60), (0x7d, 0x6d, 0x8a),
                  (0x64, 0x55, 0x72), (0x1c, 0x16, 0x24)),
    # El tier del Warden: el verde oscuro del guardian y el turquesa de su grito.
    "warden":    ((0x14, 0x3d, 0x33), (0x2f, 0x7a, 0x63), (0x62, 0xc8, 0xa8),
                  (0x3f, 0xa8, 0x8c), (0x0c, 0x24, 0x1e)),
}


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color)


def glove(tier):
    shadow, body, light, fist, cuff = TIERS[tier]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(MASK):
        row = row[:16].ljust(16)
        for x, ch in enumerate(row):
            if ch == " ":
                continue
            if ch == "c":
                color = fist
            elif ch == "w":
                color = cuff
            elif ch == "=":
                color = shadow
            else:
                color = body
            # Sombra abajo a la derecha, luz arriba a la izquierda: la misma convencion
            # de las texturas del mod (la luz viene del angulo superior izquierdo).
            if x + y > 20:
                color = shade(color, 0.75)
            elif x + y < 10:
                color = shade(color, 1.12)
            # Los nudillos: una raya oscura cada tres columnas del puño. Sin esto el puño
            # se lee como un palo y la textura no dice "mano".
            if ch == "c" and x % 3 == 0:
                color = shade(color, 0.78)
            px[x, y] = (color[0], color[1], color[2], 255)
    # Un borde oscuro alrededor: la silueta se lee sobre cualquier fondo.
    for y in range(16):
        for x in range(16):
            if px[x, y][3] != 0:
                continue
            neighbours = 0
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3] != 0:
                    neighbours += 1
            if neighbours == 1:
                px[x, y] = (shadow[0], shadow[1], shadow[2], 255)
    return img


def core():
    """El nucleo del guardian: una esquirla turquesa con el brillo del grito."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    deep = (0x14, 0x5a, 0x50)
    mid = (0x2f, 0xa8, 0x92)
    bright = (0x8f, 0xf0, 0xd8)
    shape = [
        "                ",
        "      ####      ",
        "     ######     ",
        "    ########    ",
        "   ##########   ",
        "  ###=####=###  ",
        "  ####=##=####  ",
        "  ############  ",
        "  ###=####=###  ",
        "   ##########   ",
        "    ########    ",
        "     ######     ",
        "      ####      ",
        "                ",
        "                ",
        "                ",
    ]
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch == " ":
                continue
            color = mid
            if ch == "=":
                color = bright
            elif x + y > 16:
                color = deep
            px[x, y] = (color[0], color[1], color[2], 255)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for tier in TIERS:
        path = os.path.join(OUT, tier + "_guantes.png")
        glove(tier).save(path)
        print("escrito", path)
    path = os.path.join(OUT, "warden_core.png")
    core().save(path)
    print("escrito", path)


if __name__ == "__main__":
    main()
