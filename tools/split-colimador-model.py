"""Pasa el modelo del Colimador a un composite: cuerpo normal y cristal con shader. (o_o)

El JSON exportado de Blockbench tiene un solo modelo con dos texturas: el cuerpo (`item/colimador`)
y el cristal (`item/colimador_gema`). El cuerpo se dibuja con su textura normal, pero el cristal
tiene que usar el shader astral (`cortescombat:astral`) como el bloque del Residuo. La lente del
frente NO lleva shader: se queda en el cuerpo con su textura de amatista. Como el `render_type`
es por modelo entero, el modelo se parte en dos hijos de un composite:

  body     -> los 15 cubos del cuerpo (lente incluida) con `item/colimador`
  crystal  -> solo el cubo `gema` con `render_type: cortescombat:astral`

El loader `cortescombat:composite` es un alias registrado en el cliente de las dos patas sobre
`neoforge:composite` (1.21.1) / `forge:composite` (1.20.1).

Uso (desde la raiz del repo, tras re-exportar desde Blockbench):
    python tools/split-colimador-model.py
Es idempotente: si el JSON ya es composite, junta los elementos de los hijos y lo vuelve a armar.
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODEL = os.path.join(ROOT, "src", "main", "resources", "assets", "cortescombat", "models",
                     "weapon", "colimador.json")

# La caja de la pieza que lleva el shader, en unidades de modelo (la del .bbmodel). (o_o)
# Solo la "gema" (el cristal); la "lente" del frente se queda en el cuerpo con su textura.
SHADER_BOXES = (
    ([7.5, 4, 0.5], [8.5, 5, 3.5]),    # "gema": el cristal del cuerpo del arma
)


def same_box(element, low, high):
    return (all(abs(a - b) < 1e-4 for a, b in zip(element.get("from", []), low))
            and all(abs(a - b) < 1e-4 for a, b in zip(element.get("to", []), high)))


def element_list(model):
    if "children" in model:
        out = []
        for child in model["children"].values():
            out.extend(child.get("elements", []))
        return out
    return model.get("elements", [])


def main():
    with open(MODEL, "r", encoding="utf-8") as handle:
        model = json.load(handle)
    if "loader" in model and "children" in model:
        display = model.get("display", {})
        credit = model.get("credit", "Made with Blockbench")
        texture_size = model.get("texture_size", [64, 64])
    else:
        display = model.get("display", {})
        credit = model.get("credit", "Made with Blockbench")
        texture_size = model.get("texture_size", [64, 64])

    elements = element_list(model)
    shader_parts = []
    body = []
    for element in elements:
        is_shader = any(same_box(element, low, high) for low, high in SHADER_BOXES)
        if is_shader:
            shader_parts.append(json.loads(json.dumps(element)))
        else:
            body.append(element)
    if not shader_parts:
        print("no se encontro el cristal (gema) en %s" % MODEL)
        return 1

    # Las piezas del shader ignoran la UV, pero el modelo necesita caras validas. (o_o)
    for element in shader_parts:
        for face in element.get("faces", {}).values():
            face["texture"] = "#0"
            face["uv"] = [0, 0, 16, 16]

    body_model = {
        "textures": {
            "0": "cortescombat:item/colimador",
            "particle": "cortescombat:item/colimador",
        },
        "elements": body,
    }
    crystal_model = {
        "textures": {
            "0": "cortescombat:item/colimador_gema",
            "particle": "cortescombat:item/colimador_gema",
        },
        "elements": shader_parts,
        "render_type": "cortescombat:astral",
    }

    composite = {
        "credit": credit,
        "texture_size": texture_size,
        "loader": "cortescombat:composite",
        "textures": {
            "particle": "cortescombat:item/colimador",
        },
        "display": display,
        "children": {
            "body": body_model,
            "crystal": crystal_model,
        },
        "item_render_order": ["body", "crystal"],
    }
    with open(MODEL, "w", encoding="utf-8") as handle:
        json.dump(composite, handle, indent="\t", ensure_ascii=False)
        handle.write("\n")
    print("%s -> composite (%d cubos de cuerpo + %d piezas con shader)"
          % (os.path.relpath(MODEL, ROOT), len(body), len(shader_parts)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
