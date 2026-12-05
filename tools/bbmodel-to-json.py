#!/usr/bin/env python3
"""Convierte un .bbmodel de Blockbench en un modelo de Minecraft (Java, item/block).

Uso:
    python tools/bbmodel-to-json.py <origen.bbmodel> <destino.json> <textura> [--gui]

`<textura>` es la referencia que el modelo va a usar en `textures.tex`, sin el prefijo
`cortescombat:` (por ejemplo `cortescombat:models/weapon/iron_guantelete`).

Por que existe: el modelo del guante se dibuja en el MARCO DEL BRAZO (asi hereda las
animaciones de la mano sin escribir ninguna), y Blockbench ya exporta en ese espacio. El
conversor no inventa nada: copia from/to/uv y deja el `display` en identidad para las manos,
que es justo lo que hace que el guante caiga sobre el brazo. (^o^)
"""

import json
import os
import sys

AXES = ("x", "y", "z")
DIRECTIONS = ("north", "east", "south", "west", "up", "down")


def convert_element(element, texture_ref):
    """Un cubo de Blockbench -> un elemento de modelo de Minecraft."""
    if element.get("type") != "cube":
        return None
    if element.get("export") is False:
        return None

    out = {
        "from": [round(v, 4) for v in element["from"]],
        "to": [round(v, 4) for v in element["to"]],
        "faces": {},
    }

    for direction in DIRECTIONS:
        face = element.get("faces", {}).get(direction)
        if not face:
            continue
        out["faces"][direction] = {
            "uv": [round(v, 4) for v in face["uv"]],
            "texture": texture_ref,
        }
        # La rotacion de UV de una cara no existe en el formato de Minecraft: si aparece,
        # se avisa en vez de perderla en silencio. (o_O)
        if face.get("rotation"):
            print("  aviso: la cara %s tiene rotacion de UV (%s), Minecraft no la soporta"
                  % (direction, face["rotation"]))

    rotation = element.get("rotation") or [0.0, 0.0, 0.0]
    if any(abs(v) > 1e-6 for v in rotation):
        # Minecraft rota un elemento en UN eje. Se toma el dominante y se avisa si hay mas.
        magnitudes = [abs(v) for v in rotation]
        index = magnitudes.index(max(magnitudes))
        out["rotation"] = {
            "origin": [round(v, 4) for v in element.get("origin", [0, 0, 0])],
            "axis": AXES[index],
            "angle": round(rotation[index], 4),
            "rescale": False,
        }
        others = [v for i, v in enumerate(rotation) if i != index and abs(v) > 1e-6]
        if others:
            print("  aviso: rotacion en varios ejes %s, se uso solo %s"
                  % (rotation, AXES[index]))

    return out


def main(argv):
    if len(argv) < 4:
        print(__doc__)
        return 2

    source, target, texture_ref = argv[1], argv[2], argv[3]
    gui = "--gui" in argv[4:]

    with open(source, "r", encoding="utf-8") as handle:
        blockbench = json.load(handle)

    resolution = blockbench.get("resolution") or {}
    width = resolution.get("width", 16)
    height = resolution.get("height", 16)

    elements = []
    for element in blockbench.get("elements", []):
        converted = convert_element(element, "#tex")
        if converted:
            elements.append(converted)

    if not elements:
        print("no hay cubos exportables en %s" % source)
        return 1

    model = {
        "credit": "generado por tools/bbmodel-to-json.py desde " + os.path.basename(source),
        "texture_size": [width, height],
        "textures": {"tex": texture_ref},
        "elements": elements,
    }

    if gui:
        # La geometria esta en el marco del brazo (Y alto, X angosto). Para el inventario hay
        # que centrarla y girarla, o se ve como un ladrillo en una esquina. (⌒‿⌒)
        model["display"] = {
            "gui": {
                "rotation": [22.5, 225.0, 0.0],
                "translation": [-3.0, -2.0, 0.0],
                "scale": [1.6, 1.6, 1.6],
            },
            "ground": {"translation": [-2.0, 1.0, 0.0], "scale": [0.8, 0.8, 0.8]},
            "fixed": {"rotation": [0.0, 180.0, 0.0], "scale": [1.2, 1.2, 1.2]},
            "head": {"rotation": [0.0, 180.0, 0.0], "scale": [1.4, 1.4, 1.4]},
        }

    os.makedirs(os.path.dirname(os.path.abspath(target)), exist_ok=True)
    with open(target, "w", encoding="utf-8") as handle:
        json.dump(model, handle, indent="\t", ensure_ascii=False)
        handle.write("\n")

    print("%s -> %s (%d cubos, %dx%d)" % (source, target, len(elements), width, height))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
