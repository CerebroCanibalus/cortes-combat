#!/usr/bin/env python3
"""Convierte un .bbmodel de Blockbench en un modelo de Minecraft (Java, item/block).

Uso:
    python tools/bbmodel-to-json.py <origen.bbmodel> <destino.json> <textura> [--scale=N]

`<textura>` es la referencia que el modelo va a usar en `textures.tex`, por ejemplo
`cortescombat:item/iron_guantelete` (una textura SIEMPRE se resuelve bajo `textures/`).

Por que existe: el guante se lleva como un item 3D normal, y el formato de Minecraft tiene una
convencion de espacio que hay que respetar o el modelo aparece gigante delante de la camara.
Este conversor no inventa geometria: copia from/to/uv del bbmodel, la CENTRA en el origen y
emite un bloque `display` que pone el guante en la mano. (^o^)

La convencion, verificada contra el fuente de 1.21.1 y no de memoria:

    ItemTransform.apply  ->  translate(T); rotate(R); scale(S)   =>  v' = T + R*(S*v)
    ItemRenderer.render  ->  translate(-0.5, -0.5, -0.5)  DESPUES del display

Por eso, si la geometria esta centrada en el ORIGEN (0,0,0), `translation = [8, 8, 8]` (que es
0.5 de bloque, porque la traslacion se divide por 16) cancela ese -0.5 y deja el centro de la
geometria justo en el origen del marco: la mano en primera/tercera persona, el centro del slot
en el GUI. Y funciona sin importar la rotacion o la escala, porque el centro es v = 0.

La mano IZQUIERDA niega `translation.x` en el fuente (`i = leftHand ? -1 : 1`), asi que ahi hay
que emitir `[-8, 8, 8]` para que la negacion lo devuelva a +8. (⌒‿⌒)
"""

import json
import os
import sys

AXES = ("x", "y", "z")
DIRECTIONS = ("north", "east", "south", "west", "up", "down")

# El centro del cubo de item, en unidades de modelo (16 unidades = 1 bloque).
BOX_CENTER = 8.0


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


def bounding_center(elements):
    """Centro del bounding box de todos los cubos, en unidades de modelo."""
    lo = [float("inf")] * 3
    hi = [float("-inf")] * 3
    for element in elements:
        for corner in (element["from"], element["to"]):
            for axis in range(3):
                lo[axis] = min(lo[axis], corner[axis])
                hi[axis] = max(hi[axis], corner[axis])
    return [(lo[axis] + hi[axis]) / 2.0 for axis in range(3)]


def recenter(elements, center):
    """Mueve la geometria para que su centro caiga en el origen.

    Es la pieza que hace que `translation [8,8,8]` funcione en cualquier contexto: con el
    centro en v=0, `T + R*(S*0) = T` y el -0.5 de `ItemRenderer` lo cancela. (mu_mu)
    """
    for element in elements:
        for key in ("from", "to"):
            element[key] = [round(v - center[axis], 4)
                            for axis, v in enumerate(element[key])]
        rotation = element.get("rotation")
        if rotation:
            rotation["origin"] = [round(v - center[axis], 4)
                                  for axis, v in enumerate(rotation["origin"])]
    return elements


def hand_scale(argv):
    """Multiplicador de tamano opcional (`--scale=N`), 1.0 por defecto.

    La geometria del bbmodel ya viene en unidades de modelo (16 = 1 bloque), asi que 1.0 deja
    el guante con su tamano fisico real. (￣ε￣＠)
    """
    for arg in argv:
        if arg.startswith("--scale="):
            return float(arg.split("=", 1)[1])
    return 1.0


def display_entry(rotation, scale, left_hand):
    """Una entrada de `display` con el centro de la geometria en el origen del marco.

    `left_hand` invierte la X de la traslacion porque `ItemTransform.apply` la vuelve a negar
    para la mano izquierda; sin esto el guante de la izquierda queda un bloque corrido. (￣ω￣)
    """
    x = -BOX_CENTER if left_hand else BOX_CENTER
    return {
        "rotation": list(rotation),
        "translation": [x, BOX_CENTER, BOX_CENTER],
        "scale": [scale, scale, scale],
    }


def main(argv):
    if len(argv) < 4:
        print(__doc__)
        return 2

    source, target, texture_ref = argv[1], argv[2], argv[3]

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

    center = bounding_center(elements)
    recenter(elements, center)

    scale = hand_scale(argv[4:])
    if abs(scale - 1.0) > 1e-6:
        for element in elements:
            for key in ("from", "to"):
                element[key] = [round(v * scale, 4) for v in element[key]]
            rotation = element.get("rotation")
            if rotation:
                rotation["origin"] = [round(v * scale, 4) for v in rotation["origin"]]

    # Orientacion en la mano: el eje +Y del bbmodel es el brazo (va del codo al puno), y en
    # primera persona el brazo apunta HACIA DENTRO de la pantalla (-Z). `Rx(-90)` manda +Y a
    # -Z, deja la X lateral y convierte la profundidad del guante en vertical. El pulgar del
    # modelo queda a la izquierda y cerca de la camara, que es como se ve un puno derecho.
    # (≧∇≦)
    hand = (-90.0, 0.0, 0.0)
    model = {
        "credit": "generado por tools/bbmodel-to-json.py desde " + os.path.basename(source),
        "texture_size": [width, height],
        "textures": {"tex": texture_ref},
        "elements": elements,
        "display": {
            # GUI de tres cuartos: de frente un guante es un ladrillo, y la rotacion alrededor
            # del origen (que ahora es su centro) lo gira en el lugar sin sacarlo del slot.
            "gui": display_entry((30.0, 225.0, 0.0), 2.2, False),
            "ground": display_entry((0.0, 0.0, 0.0), 1.0, False),
            "fixed": display_entry((0.0, 180.0, 0.0), 1.6, False),
            "head": display_entry((0.0, 180.0, 0.0), 1.6, False),
            "firstperson_righthand": display_entry(hand, 1.0, False),
            "firstperson_lefthand": display_entry(hand, 1.0, True),
            "thirdperson_righthand": display_entry(hand, 1.0, False),
            "thirdperson_lefthand": display_entry(hand, 1.0, True),
        },
    }

    os.makedirs(os.path.dirname(os.path.abspath(target)), exist_ok=True)
    with open(target, "w", encoding="utf-8") as handle:
        json.dump(model, handle, indent="\t", ensure_ascii=False)
        handle.write("\n")

    print("%s -> %s (%d cubos, %dx%d, centro=%s, escala=%.2f)"
          % (source, target, len(elements), width, height,
             [round(v, 2) for v in center], scale))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
