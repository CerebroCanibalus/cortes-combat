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


def convert_element(element, texture_ref, uv_scale):
    """Un cubo de Blockbench -> un elemento de modelo de Minecraft.

    `uv_scale` = (16/tex_width, 16/tex_height). **Es el bug que hacia que el modelo se viera
    rayado.** Blockbench guarda los UV en PIXELES de la textura (0..32 para una textura 32x32),
    pero Minecraft los interpreta SIEMPRE en espacio 0..16 (`FaceBakery` divide por 16, y
    `texture_size` no existe en 1.21.1: verificado, solo aparece en clases de render ajenas).
    Sin escalar, cada cara muestreaba una region del doble de tamano. (o_O)
    """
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
        u1, v1, u2, v2 = face["uv"]
        out["faces"][direction] = {
            "uv": [round(u1 * uv_scale[0], 4), round(v1 * uv_scale[1], 4),
                   round(u2 * uv_scale[0], 4), round(v2 * uv_scale[1], 4)],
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


def center_in_box(elements):
    """Mueve la geometria para que su centro caiga en (8,8,8): el centro del cubo 0..16.

    **No en el origen.** `ItemRenderer` aplica `translate(-0.5,-0.5,-0.5)` DESPUES del
    display, y esa traslacion va DENTRO de la rotacion del display. Con la geometria centrada
    en el origen, el -0.5 se rota y el guante se va con la rotacion (con Rx(-90) terminaba a
    Z=-0.15, pegado a la camara). Centrada en (8,8,8), el -0.5 la deja justo en el origen del
    pose: las rotaciones giran EN EL LUGAR y `translation` mueve la posicion directamente,
    sin importar la rotacion ni la escala. Es la convencion de vanilla. (mu_mu)
    """
    center = bounding_center(elements)
    for element in elements:
        for key in ("from", "to"):
            element[key] = [round(v - center[axis] + BOX_CENTER, 4)
                            for axis, v in enumerate(element[key])]
        rotation = element.get("rotation")
        if rotation:
            rotation["origin"] = [round(v - center[axis] + BOX_CENTER, 4)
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


def display_entry(rotation, translation, scale):
    """Una entrada de `display`. (￣ω￣)

    La traslacion NO es la misma en todos los contextos, y esa fue la leccion de la primera
    version: vanilla la calibra para geometria cuyo ORIGEN es el agarre (0..16), no para
    geometria centrada. Usar [8,8,8] en la mano puso el guante en el origen del marco -- que
    no es la mano -- y quedo fuera de camara. En la mano se usan las traslaciones de vanilla
    (que llevan el origen a la mano), asi el CENTRO de nuestra geometria cae en la mano; en el
    GUI, [8,8,8] cancela el -0.5 y centra en el slot.
    """
    return {
        "rotation": list(rotation),
        "translation": list(translation),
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

    uv_scale = (16.0 / width, 16.0 / height)

    elements = []
    for element in blockbench.get("elements", []):
        converted = convert_element(element, "#tex", uv_scale)
        if converted:
            elements.append(converted)

    if not elements:
        print("no hay cubos exportables en %s" % source)
        return 1

    center_in_box(elements)

    scale = hand_scale(argv[4:])
    if abs(scale - 1.0) > 1e-6:
        # Escalar alrededor de (8,8,8) y no de 0, o el centro se corre y el -0.5 deja de
        # centrar. (o_O)
        for element in elements:
            for key in ("from", "to"):
                element[key] = [round(BOX_CENTER + (v - BOX_CENTER) * scale, 4)
                                for v in element[key]]
            rotation = element.get("rotation")
            if rotation:
                rotation["origin"] = [round(BOX_CENTER + (v - BOX_CENTER) * scale, 4)
                                      for v in rotation["origin"]]

    # Orientacion en la mano: el eje +Y del bbmodel es el brazo, pero el PUNO esta en el extremo
    # -Y (eso explica las dos vueltas que costo esto). El "frente" del jugador NO es -Z puro:
    # la mano vive en (0.56, -0.52) y la mira esta arriba a la izquierda, asi que el puno tiene
    # que ir hacia ALLA o la camara mira el brazo de punta y se ve la boca del guantelete.
    # Con `Rx(120)` + `Rz(-25)` el puno queda en (-0.42, +0.45, -0.79): 79% al frente, 27
    # grados arriba, 42% a la izquierda. `Rx(-90)` lo tenia al reves (el puno al jugador).
    # Lo verifica tools/gauntlet-preview.py, que reproduce este marco. (^_^)
    hand = (120.0, 0.0, -25.0)
    model = {
        "credit": "generado por tools/bbmodel-to-json.py desde " + os.path.basename(source),
        "texture_size": [width, height],
        "textures": {"tex": texture_ref},
        "elements": elements,
        "display": {
            # Con la geometria centrada en (8,8,8), `translation` mueve la POSICION directamente
            # (el -0.5 ya la dejo en el origen del pose) y la rotacion gira EN EL LUGAR. Por eso
            # estos numeros son chicos: [0,0,0] es el centro del slot / el origen del marco.
            "gui": display_entry((30.0, 225.0, 0.0), (0.0, 0.0, 0.0), 1.8),
            "ground": display_entry((0.0, 0.0, 0.0), (0.0, 0.0, 0.0), 1.0),
            "fixed": display_entry((0.0, 180.0, 0.0), (0.0, 0.0, 0.0), 1.0),
            "head": display_entry((0.0, 180.0, 0.0), (0.0, 0.0, 0.0), 1.0),
            # En la mano: con la geometria centrada en (8,8,8), el centro cae en el origen del
            # marco (Z=-0.72, delante) y este translation lo sube y lo corre a la izquierda
            # para que el puno quede entero abajo a la derecha (verificado por proyeccion). La
            # mano izquierda niega la X sola: se emite el mismo numero y queda espejado. (≧∇≦)
            "firstperson_righthand": display_entry(hand, (-3.0, 2.0, 0.0), 1.0),
            "firstperson_lefthand": display_entry(hand, (-3.0, 2.0, 0.0), 1.0),
            # **Tercera persona en IDENTIDAD.** El marco no lo pone el display sino
            # `GloveInHandLayerMixin`, que dibuja sobre el BRAZO (`translateToHand`): cualquier
            # traslacion aca volveria a separar el guante de la mano. (o_o)
            "thirdperson_righthand": display_entry((0.0, 0.0, 0.0), (0.0, 0.0, 0.0), 1.0),
            "thirdperson_lefthand": display_entry((0.0, 0.0, 0.0), (0.0, 0.0, 0.0), 1.0),
        },
    }

    os.makedirs(os.path.dirname(os.path.abspath(target)), exist_ok=True)
    with open(target, "w", encoding="utf-8") as handle:
        json.dump(model, handle, indent="\t", ensure_ascii=False)
        handle.write("\n")

    print("%s -> %s (%d cubos, %dx%d, escala=%.2f)"
          % (source, target, len(elements), width, height, scale))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
