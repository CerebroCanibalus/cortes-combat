# Stances y modos por YAML

> **Diseño CERRADO (2026-12-13).** Nace del rework de la alabarda (#24) y se generaliza:
> cualquier arma —nuestra, vanilla, de otro mod o creada por un pack— puede declarar **modos** y,
> dentro de cada modo, **stances**. El click derecho deja de ser "especial fija" en las armas que
> usan modos y pasa a ser el **cambiador de stance**.

## 1. Por qué

Un arma define su identidad con pocos números. La alabarda quiere ser dos a la vez: **corte**
(cerca, ancha, rápida, barrido al cargar) y **lanza** (lejos, angosta, lenta, carga rápida). Hoy
eso es imposible sin dos items. El sistema de stances lo vuelve un dato: el jugador alterna con un
click y el arma cambia verbos, números y animación.

Y no es solo la alabarda: el mismo mecanismo sirve para una espada que alterna *guardia/estocada*,
un martillo *una/dos manos*, o cualquier arma de un pack.

## 2. Conceptos

| Nivel | Qué es | Ejemplo |
|---|---|---|
| **Arma** | El item (o un **tag** que los junte) | `#cortescombat:profile/halberd` |
| **Modo** | Identidad + **verbo** de ataque + animación/pose | `corte`, `lanza` |
| **Stance** | Un **perfil de números** dentro de un modo | `estandar`, `ancha` |

- El **cambiador** (`switch`) cicla stances. Si la stance pertenece a otro modo, cambia también el
  verbo y la pose.
- `default_mode` y (por modo) `default_stance` fijan dónde nace el arma.
- **Sin `modes` no cambia nada**: el arma conserva su `special` en el click derecho. El sistema es
  **opt-in**.

## 3. Regla de compatibilidad (la dura)

- **Arma sin `modes`** → comportamiento actual intacto. `special` sigue en el click derecho.
- **Arma con `modes`** → el click derecho es el **cambiador**; el ataque especial se muda al
  **verbo** del modo (ver §6). `special` en el YAML se ignora para esa arma (o se declara por modo).

Esto preserva las 31 armas existentes y los packs viejos sin tocarlos.

## 4. Esquema YAML (aditivo)

```yaml
# config/cortescombat/weapons/alabarda.yaml
version: 1
weapons:
  # Por tag: las alabardas son seis (`<material>_alabarda`) y un id fijo no matchea ninguna.
  - match: { tag: "#cortescombat:profile/halberd" }
    default_mode: corte
    switch: right_click        # right_click | key  (key = keybind dedicada, §7)
    modes:
      corte:
        verb: sweep_on_charge  # §6
        pose: halberd_cut      # animation.pose del resource pack (§8)
        slash: halberd_sweep   # textura de la onda/barrido
        stances:
          estandar: { reach: 4.2, cone: { horizontal: 58, vertical: 35 }, charge_ticks: 44, interval: 16 }
          ancha:    { reach: 3.8, cone: { horizontal: 66, vertical: 35 }, charge_ticks: 48, interval: 15 }
      lanza:
        verb: thrust
        pose: halberd_lance
        stances:
          estandar: { reach: 6.0, cone: { horizontal: 30, vertical: 35 }, charge_ticks: 22, interval: 22 }
```

- `stances` es un **mapa ordenado** `id -> números`. El primero es el default del modo.
- Números de stance que se pueden declarar: `reach`, `cone`, `charge_ticks`, `interval`,
  `damage_points`, `knockback`. Lo que se omita cae a la capa siguiente (§5).
- `modes` es un mapa ordenado; `default_mode` nombra uno.

## 5. Resolución (el mismo orden de siempre, con la stance adelante)

`stance activa > entrada del pack (legacy) > tabla del perfil > default`

- La stance es la capa **más específica** y gana sobre la entrada plana del pack.
- El balance en YAML **declara los dos modos por separado** (decisión 2026-12-13): lo que el admin
  edita en `corte.estandar.reach` es exactamente lo que pega el corte.
- Un arma sin `modes` sigue leyendo su entrada plana como hoy.

## 6. Verbos (comportamiento de ataque)

Enum `StanceVerb` (puro, `Codec` a mano, sin `StringRepresentable`):

| Verbo | Qué hace |
|---|---|
| `thrust` | Golpe simple dirigido; cargado = más daño (comportamiento de hoy). |
| `sweep_on_charge` | A partir del **80%** de carga, el release golpea a **todo** el cono de la stance + empuje + **Debilidad I 4 s→6 s** (`HalberdSweep`). Debajo del 80%, `thrust`. |
| `none` | Sin ataque cargado especial (por si un modo solo cambia el reposo). |

El verbo es lo que el motor consulta en el release para decidir **un target** vs **el arco entero**.

## 7. Estado en runtime

- **Componente `stance`** en el stack: `{ mode: string, stance: string }`, persistente y
  sincronizado (como el modo de la ballesta). Un arma en un cofre conserva su stance.
- **Cambiador**: se dispara con el click derecho **solo si la mira no está sobre algo usable**
  (misma puerta que el especial actual). El cliente predice el cambio (pose instantánea) y manda el
  **intent**; el server valida y escribe el componente. El componente sincronizado es la verdad.
- **`switch: key`**: variante con keybind dedicada, para quien no quiera gastar el click derecho.
- **1.20.1**: sin componentes; el twin de `WeaponData` guarda el mismo dato en NBT.

## 8. Animaciones y posiciones por modo

Cada modo puede declarar:

- `pose`: id de `animation.pose`, resuelto por `WeaponPackPoses` desde el resource pack. Es la
  pose/animación de **tercera persona** y el "rest" del viewmodel.
- `slash`: id de `texture.slash` para la onda del barrido (la alabarda usa el canal `SWEEP`).
- (opcional) `viewmodel`: bloque inline con tracks (`Channel`/`Curve`/`Offset`), reusando
  `ViewModelProfile.CODEC`. Sin bloque, la pose viene del `pose` referenciado.

Regla de UX: el modo tiene que **leerse sin tooltip** — cambio de silueta en 1ª y 3ª persona. La
alabarda: `corte` = barrido que **cruza de lado a lado**; `lanza` = estocada recta.

## 9. Cualquier arma

- **Nuestra**: los modos se declaran en su YAML de balance built-in.
- **Vanilla / de otro mod**: por `id` o `tag` (nivel A de weapon packs). El jugador le da stances a
  su espada sin tocar Java.
- **Creada por pack**: `creates:` + `modes` en la misma entrada.

## 10. La alabarda (primer consumidor)

| | Corte (default) | Lanza |
|---|---|---|
| Verbo | `sweep_on_charge` | `thrust` |
| Alcance | 4.2 | 6.0 |
| Cono (semi) | 58° h / 35° v | 30° h / 35° v |
| Intervalo | 16 t | 22 t |
| Carga plena | 44 t | 22 t |
| Barrido | ≥80%: empuje + Debilidad I (4 s→6 s) | — |

## 11. Guards y tests

- **Puro**: resolución de stance (`ResolvedStance`), `StanceVerb` por release, umbral 80% y
  duración de debilidad (`HalberdSweep`), y "sin `modes` no cambia nada".
- **Cableado**: el click derecho es toggle solo en armas con modos; el componente viaja; el motor
  despacha `sweep_on_charge`; las dos patas compilan; `PortabilityGuardsTest` sigue verde.

## 12. Plan por fases

1. **Modelo puro**: `StanceVerb`, `StanceSpec`/`StanceModeSpec`, resolución de números y verbo. Tests.
2. **Componente + stats**: `stance` en `ModComponents`/`WeaponData`, `WeaponStats` lee la stance e
   `AttackCooldown` usa su `interval`. (2 patas.)
3. **Cambiador**: input (aire), intent, handler server, predicción. (2 patas.)
4. **Motor**: despacho del verbo; `sweep_on_charge` reusa `HalberdSweep` + Debilidad.
5. **Animaciones/poses por modo** (1ª y 3ª): barrido que cruza, estocada; `pose`/`slash` por modo.
6. **Config**: loader del bloque `modes`/`stances` + validación + mensajes; sin `modes` intacto.
7. **Alabarda**: su YAML, tuning y playtest.

## 13. Abierto (para decidir antes de la fase 5/6)

- ¿El daño y el knockback son **por stance** o quedan a nivel arma? (Hoy propuestos por stance.)
- ¿El ciclo del cambiador es **por modo** (cambia stance y, al agotarlas, pasa al otro modo) o
  **plano** (recorre todas las stances de todos los modos en orden)? Propuesto: por modo.
- ¿Las animaciones se autoran **inline** en `config/` o solo como `pose` de resource pack? (Hoy:
  `pose` de resource pack; inline opcional.)
