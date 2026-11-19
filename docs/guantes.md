# Guantes (guanteletes) — diseño cerrado v1

> **Estado:** diseño cerrado, ⊘ implementado. Ronda abierta #4 de la lista de pendientes.
> **Rama:** `dev`. **Patas:** 1.21.1 (NeoForge) y 1.20.1 (Forge), siempre en paralelo.

## Qué es

El **arma 32**: una familia de guanteletes que se llevan **en las dos manos** y que no son un
arma con un stow: son **dos puños**. El jugador los lleva en la main y en la offhand, y los dos
botones hacen autogolpe.

Es la primera arma del mod que **no tiene una sola mano**: todo lo demás se decide con una main
y una offhand, y los guantes se deciden con las dos.

## Lo que el General pidió (2026-11-19)

- **5 metales** (cobre, hierro, oro, diamante, netherite) **+ un tier del Warden**: el Warden
  suelta un material nuevo con el que se craftean los guanteletes del tier especial.
- **Apilan en 2** (no en 1) y **la receta rinde 2 guanteletes**.
- **Autogolpe en ambas manos**, **sin carga**.
- **Con guantes en las dos manos, los DOS clicks hacen autogolpe y ciclan entre las dos manos.**
- **Combo de 4 golpes**: el 4º pega **daño ×2 + el efecto del crítico**, y aplica **lentitud +
  debilidad + derribo**.
- **Derribo = sin estado nuevo**: un empujón fuerte, no un aturdimiento con reglas propias. (El
  General eligió explícitamente la opción barata: la del aturdimiento con estado propio quedó
  descartada.)

## Las reglas, en una tabla

| Cosa | Valor | Por qué |
|---|---|---|
| Tiers | cobre, hierro, oro, diamante, netherite, **warden** | 5 metales + el material nuevo del Warden |
| Manos | **DUAL** | se llevan en las dos; la offhand también es un guante |
| Stack | **2** | un par de guanteletes, no uno suelto |
| Receta | rinde **2** | el stack de 2 se llena de una |
| Carga | **ninguna** (`ChargeProfile.NONE`) | "no tiene cargas": el golpe es pelado |
| Especial (click derecho) | **ninguno** (`SpecialType.NONE`) | los dos clicks son autogolpe |
| Guardia | **ninguna** (`GuardProfile.NONE`) | no es una espada ni un escudo: no cubre |
| Daño | **1.5** de offset (base del jugador 1.0 + tier de vanilla) | el número que pidió el General |
| Tempo | **4.0** de `attack_speed` (5 ticks entre golpes) | "muy rápido": el más veloz del mod |
| Alcance | **2.8** | un puño, no una espada: más corto que la daga (2.4) |
| Cono | **30° horizontal / 25° vertical** | ancho como un puño, cerrado como un golpe corto |
| Ventana de la combo | **60 ticks (3 s)** | 4 golpes × 5 ticks = 20 ticks: 3 s perdona una esquiva |
| Combo | **4 golpes** | el 4º es el remate |
| El 4º golpe | **daño ×2** + efecto del crítico + lentitud (4 s) + debilidad (4 s) + derribo | lo pedido |
| Material del Warden | 1 núcleo por muerte del Warden, chance | un material nuevo con un precio |
| Receta del tier Warden | el núcleo + el cuerpo del tier anterior | el tier especial cuesta más |

## Las tres reglas que hacen a los guantes GUANTES

### 1. Los dos clicks hacen autogolpe

La regla del mod dice que **el click derecho es el movimiento especial por arma**, y que tiene
que hacer algo que el click izquierdo no puede. Los guantes rompen esa regla a propósito: **no
tienen especial**, así que el click derecho no está ocupado.

**Los dos botones arrancan el mismo autogolpe**, y el autogolpe es el de vanilla (mantener el
botón), sin carga: el guante no tiene ventana que llenar.

**La prioridad de los botones es la de siempre** (colocar > atacar > interactuar > vanilla), y
dentro de "atacar" los guantes mandan sobre el duelo: el duelo de las rondas 3–8 reparte
izquierda/derecha **entre la main y la offhand**, y los guantes reparten **las dos manos** entre
sí. Con guantes en las dos manos, el click izquierdo y el derecho hacen **lo mismo**.

### 2. Ciclan entre las dos manos

Cada golpe alterna la mano: main, offhand, main, offhand.

- El estado es un **contador en un attachment**, ⊘ un campo de mixin.
- El primer golpe es con la **main** (la mano que el jugador está mirando).
- El ciclo **no se resetea al recibir daño** (como el streak del martillo): lo que rompe el ciclo
  es la **ventana de 60 ticks** sin golpear.
- El ciclo es **por jugador**, no por mano: es "el próximo golpe va a la otra mano".

**Por qué cicla y no elige:** la alternativa (izquierda siempre a la offhand, derecha a la main)
es el duelo, y el duelo ya existe y ya tiene sus reglas. Los guantes son **una sola arma en dos
manos**, y por eso la alternancia tiene que ser **libre**: el jugador no elige la mano, pero
tampoco puede quedarse con la misma para siempre.

### 3. La combo de 4 golpes

- Cuenta **golpes pegados** (no pulsaciones): un golpe que no llega a un enemigo no cuenta.
- El 4º golpe: **daño ×2** sobre el daño normal **+ el efecto del crítico de vanilla**
  (partículas y empujón extra) **+ lentitud 4 s + debilidad 4 s + derribo**.
- El **derribo es un empujón fuerte**, ⊘ un estado nuevo: el enemigo sale despedido y queda
  abajo. No hay reglas de "no puede atacar": eso sería un estado nuevo, y el General eligió que
  no lo haya.
- Después del 4º, la combo **vuelve a cero** y el ciclo de manos **se reinicia** (el 5º golpe es
  el 1º de la siguiente combo).

## Lo que NO hace

- ⊘ No carga (ni barra, ni ventana, ni bonus).
- ⊘ No tiene especial: el click derecho es autogolpe.
- ⊘ No guarda: no es espada ni escudo.
- ⊘ No tiene knockback propio aparte del del golpe.
- ⊘ No empuja a otros jugadores de otra forma: el derribo es un empujón, no un teletransporte.

## El material del Warden

- **Ítem nuevo**: el **núcleo del guardián** (`cortescombat:warden_core`).
- **Lo suelta el Warden**, con chance (no garantizado: el Warden es raro y el tier tiene que
  costar).
- **Se craftea solo** con los guanteletes del tier Warden: el núcleo + el cuerpo del tier
  anterior (netherite) + los ingredientes de siempre.

## Texturas

Faltan **7 texturas nuevas**: 6 de guanteletes (una por tier) y 1 del núcleo. Se dibujan con
la misma paleta del mod y con la convención de las texturas existentes (el item se dibuja
**en la mano**, no en el inventario).

## Lo que falta decidir al implementar (con la decisión tomada de antemano)

| Pregunta | Decisión tomada |
|---|---|
| ¿El item tiene tooltip propio? | Sí: el de las armas, con los puntos de daño (el idioma del tooltip) |
| ¿Entra al balance en YAML? | Sí: su propio grupo `auto-*.yaml`, como el resto |
| ¿Etiqueta de perfil? | `cortescombat:profile/guantes` |
| ¿Efectos en 1.20.1? | Los mismos: `MobEffectInstance` existe en las dos patas |
| ¿El crítico de vanilla en 1.20.1? | Sí: `player.attack` con `isCritical` |

## El modelo (decidido con el General, 2026-11-19)

**Un SOLO modelo, espejado.** No 1+1 ni uno de un lado: el guante es el mismo objeto en las dos
manos, y dos archivos son dos verdades que hay que mantener en paz. El item renderer de vanilla
ya espeja el modelo en la offhand (`ItemDisplayContext.THIRD_PERSON_LEFT_HAND` → `mirror()`), asi
que un archivo cubre las dos manos.

**La misma geometria sirve para el item y para la capa.** Un archivo:
`models/weapon/guantes.json` (el patron que el mod ya usa con las familias: la geometria vive en
un archivo y cada item es tres lineas que nombran su textura). El pivote va en la **muneca**, no
en el hombro: asi el item en la mano y la capa sobre el brazo comparten el origen.

| Qué | Path | Tamano |
|---|---|---|
| Geometria (una) | `models/weapon/guantes.json` | — |
| Textura del item (una por tier) | `textures/item/<tier>_guantes.png` | 32x32 |
| Textura de la capa (una por tier) | `textures/models/armor/<tier>_guantes.png` | 64x64 (la convencion de las capas del player) |

**No es "una capa nada mas": la geometria tiene volumen.** El guante se dibuja con una capa
propia (un `RenderLayer` agregado **despues** de `HumanoidArmorLayer`), que:

1. Se dibuja **encima de la armadura** (por eso va al final: el guante tiene que resaltar
   sobre ella).
2. Sigue al brazo: la capa **lee la transformada del brazo** del `HumanoidModel`
   (`model.rightArm` / `model.leftArm`) y dibuja el modelo con ella.
3. Solo aparece en el brazo **cuya mano tiene guante**.

La alternativa (colgar el guante del brazo dentro del player model) sigue la animacion mejor pero
se dibuja **antes** que la armadura, y eso es justo lo que el General pidio que no pasara.

## Verificación

- Tests puros del estado de la combo y del ciclo de manos (JVM pelada, sin Minecraft).
- Guards de cableado que miran el **código sin comentarios** y afirman la llamada **al ras**.
- Build de las dos patas, server 1.20.1 real, y verificación **sobre el jar**.
