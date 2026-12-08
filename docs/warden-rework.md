# Rework del Warden — plan (sin codigo)

> **Estado:** plan abierto, nada implementado. El drop del nucleo YA existe (`WardenCoreDrops`,
> 35 %); lo que este documento propone es cambiar al mob para que ese drop signifique algo.
> **Rama:** `dev`. **Patas:** 1.21.1 y 1.20.1, las dos.
> **Origen:** pedido del General (2026-12-07): "ve preparando un plan para reworkear al Warden ya
> que va a soltar el nuevo item del Nucleo de Warden".

---

## 1. Por que

- **Es el unico jefe de vanilla y hoy es un muro de vida.** Quinientas de vida, tres ataques, y
  ninguno ensena nada: el jugador aguanta, pega cuando puede y corre cuando el mob decide. No hay
  una ventana que el jugador pueda *leer* y contestar.
- **No habla el idioma del mod.** La garra no entra en el cono ni pasa por la guardia, el sonico
  ignora la armadura y el escudo (por tipo de dano), y no tiene fases legibles. El unico sistema
  del mod que lo toca de refilon es el aguante, y por accidente.
- **El nucleo ya esta puesto y no pesa.** Un material que se dropea al 35 % de un mob que nadie
  mata dos veces no es una economia: es una rareza. El rework es lo que convierte el drop en la
  recompensa de una ejecucion.

**La tesis del rework, en una frase:** *el Warden tiene que ser el jefe que te ensena las reglas
del mod, porque es el unico mob del juego lo bastante fuerte como para castigar el error.*

---

## 2. Objetivos verificables

1. **Hay ventanas.** Cada ataque del Warden tiene una respuesta posible (golpear, cubrirse, correr,
   parar) y una ventana declarada en ticks. El jugador puede decir *por que* murio.
2. **El nucleo es el premio de una ejecucion**, no de un farmeo: una tirada garantizada por pelea y
   la segunda atada a la fase final.
3. **Vanilla sigue siendo vanilla con `wardenRework = false`**, y con el toggle encendido el
   *gameplay* del mob es el mismo para quien no tenga ningun arma del mod.
4. **Compatibilidad:** sin entidad nueva, sin reemplazar la IA ni el modelo. Eventos primero; un
   mixin chico solo donde no hay evento (ver §6).

---

## 3. El vocabulario del jefe: cuatro fases

Las fases se abren por **vida** (75/50/25 %) y no por tiempo: el jugador es el que decide cuanto
tarda cada una, y una fase por tiempo premia al que se queda mirando.

| Fase | Se abre con | Que hace | La respuesta | La ventana |
|---|---|---|---|---|
| **0 — Acecho** | siempre | los sensores de sculk de vanilla, paso pesado, garra | pegar de lejos sin hacer ruido | la garra tiene 12 ticks de anticipacion |
| **1 — Rugido** | 75 % | se planta y ruge: onda de area de 20 ticks que empuja y aturde | cubrirse (la guardia lo come) o salir del radio | 40 ticks de carga, no se mueve |
| **2 — Sonico** | 50 % | carga 60 ticks y dispara el rayo en linea recta | **cobertura**: el rayo se corta en el primer bloque; cubrirse NO sirve | 60 ticks de carga, con el brillo del pecho |
| **3 — Enfurecido** | 25 % | alterna garra y sonico mas rapido, y el rugido deja de avisar | el cooldown despues del rayo es el unico momento limpio para pegar | 40 ticks entre ataque y ataque |

**Lo que hace legible al jefe:** cada ataque tiene un efecto visual propio (el pecho que brilla, la
boca que se abre, el suelo que vibra) y una ventana contada. El dano alto es el precio de fallar la
respuesta, no una loteria.

---

## 4. Las tres reglas del mod que el Warden tiene que respetar

### 4.1 La garra y la guardia

La garra tiene que **entrar por `GuardHandler`**: es un golpe frontal, y el escudo del mod es la
respuesta a un golpe frontal. Eso ya funciona sin tocar nada si el ataque es del Warden contra un
jugador que cubre, porque el handler es del lado del defensor.

**Lo que hay que decidir:** el rugido y el sonico van por tipo de dano. El `sonic_boom` de vanilla
esta en `bypasses_shield` (nesting de `bypasses_armor`), asi que **cubrirse no es la respuesta al
rayo**: la respuesta es la cobertura. Eso ya esta escrito en el diseno de armas a distancia y es lo
que hace al Warden el unico mob que castiga la guardia.

### 4.2 El parry del shotel

**El sonico es el unico ataque del juego que merece la pena parar**, y por eso el Warden es la
prueba de fuego del shotel: una ventana de 5 s que devuelve *solo* el golpe parriado. El rework
propone que el sonico sea parriable con la misma regla de siempre (devuelve ese golpe, no la
habilidad entera) y que el rugido **no** lo sea (un ataque de area no es un golpe que se desvia).

**La duda para el General:** parar el sonico devuelve el rayo al Warden (dano propio) o solo lo
cancela? La primera opcion da una ventana de habilidad enorme; la segunda es mas segura de balancear.

### 4.3 La carga

**El Warden castiga el commit.** Si el jugador empieza una carga de martillo delante de su cara, el
Warden contesta con la garra. Es la mejor forma de ensenar el sistema de carga sin un tutorial: el
juego ya lo dice, el mob lo cobra.

No hace falta codigo: sale de que el Warden sea agresivo y de que las armas del mod tarden en cargar.

---

## 5. El Nucleo del Guardian

| Hoy | Rework |
|---|---|
| 35 % por muerte (`WardenCoreDrops`) | **1 garantizado** por muerte + **1 extra al 35 % si muere en la fase 3** |
| Se gasta solo en los guanteletes del Guardian | Lo mismo, y **el par es la recompensa de matarlo una vez** |

- **Sin un segundo item con el mismo bucle.** El nucleo es material de UN tier, y punto; un
  "nucleo mejorado" con otra tirada seria el mismo contenido dos veces.
- **El precio del farmeo sube solo:** con fases, matar un Warden cuesta una pelea de dos minutos y
  consumibles, no once golpes. Ese es el verdadero coste del tier, no el 35 %.

---

## 6. La jerarquia de intervencion (AT > evento > mixin > reflexion)

| Pieza | Donde | Por que |
|---|---|---|
| El reparto de fases y el reloj | **Evento**: `LivingDamageEvent`/`LivingHurtEvent` + `EntityTickEvent`/`LivingEvent` sobre el Warden | el estado es del mob y el golpe que lo cambia ya tiene evento; no hay nada que inyectar |
| El drop del nucleo | **Evento**: `LivingDropsEvent`, como ya esta | la tabla de vanilla no se reemplaza (el Warden ya suelta el catalizador de sculk) |
| El sonico con carga y la ventana | **Mixin** en `Warden#sonicBoom` (o el metodo que lo dispara) | no hay evento que abra la ventana de carga; es lo unico que pide bytecode |
| El brillo del pecho y el rugido | **Evento/datos** si se puede; si no, un mixin de render | el brillo es del cliente y no cambia gameplay |
| Llamar a un metodo privado del Warden | **AT** antes que reflexion | si hace falta invocar `sonicBoom` desde afuera, el accesstransformer es la forma barata |

- **Un solo mixin por pieza y ninguno que reescriba media clase.** El rework no puede ser el
  motivo por el que el Warden deja de ser compatible con otro mod de jefes.
- **Reflexion: no.** No hay target dinamico.

---

## 7. Estado y red

- **Un attachment `WARDEN_PHASE`** (`record` con codec: fase + ticks), en la bolsa v120. Sin
  `copyOnDeath`: un Warden recien spawneado empieza en fase 0.
- **Un payload nuevo** con fase y reloj, a los que lo ven, para el brillo y el sonido de la carga.
  Al final de la lista del canal de 1.20.1 (los ids son por posicion).
- **Config:** `wardenRework` (bool, default true), `wardenCoreGuaranteed` (bool, default true),
  `wardenSonicChargeTicks` (int). El toggle apaga el rework entero y deja el Warden de vanilla con
  su drop de siempre.

---

## 8. Los numeros (punto de partida, para el playtest)

| Cosa | Valor | Nota |
|---|---|---|
| Vida | 500 (vanilla) | no se toca |
| Garra | 30 (vanilla) | no se toca |
| Rugido | 8 de dano + empuje + 30 ticks de lentitud | nuevo |
| Sonico | 10 por impacto (vanilla) | el del Warden, no el del guantelete |
| Carga del sonico | 60 ticks | el jugador puede salir del rayo |
| Cooldown tras el sonico | 200 ticks | la ventana limpia de la fase 3 |
| Fases | 75 / 50 / 25 % | por vida |

---

## 9. Riesgos

1. **El Warden es contenido de vanilla en servers.** Tocar su loot y su IA cambia el progreso de
   sculk de todo el mundo. De ahi el toggle y el drop como evento (suma, no reemplaza).
2. **El parry del sonico** tiene que devolver SOLO ese golpe: si devuelve la fase, el jugador puede
   desarmar al jefe con un boton y la pelea se cae.
3. **La fase no puede depender del arma del jugador.** Un jugador con una espada de vanilla tiene
   que poder matarlo; las ventanas son suyas, no del mod.
4. **No tocar `Warden#tick` entera.** Un mixin en `customServerAiStep`/`tick` que reescriba el
   metodo es exactamente el tipo de parche que el proyecto ya pago con la IA de la ballesta.

---

## 10. Verificacion

- **Tests puros** (JVM pelada): la tabla de fases (una fila por frontera), el reparto del drop
  (garantizado + la segunda tirada), el parry del sonico (devuelve uno y no la fase), y que con
  `wardenRework = false` no se abra ninguna fase.
- **Guards de fuente**: el toggle leido en la puerta, el drop por evento (no una tabla nueva), y el
  mixin chico (que no toque `tick`).
- **Server real de 1.20.1**: arrancar con el mod y un Warden spawneado por comando, y ver que la
  fase 0 no dispara nada.
- **Playtest con DOS jugadores**: el Warden es de los pocos mobs donde la segunda mirada importa
  (el rayo, el rugido y la cobertura).

---

## 11. Preguntas para el General

1. **El parry del sonico**: devuelve el rayo al Warden o solo lo cancela? (dano propio = ventana de
   habilidad; cancelar = mas facil de balancear)
2. **El nucleo**: garantizado, o 35 % con la fase 3 como segunda tirada?
3. **Las fases**: por vida (75/50/25) o por tiempo?
4. **Un ataque nuevo** (por ejemplo una onda de sculk en el suelo) o solo los tres del Warden?
5. **El rugido**: dano + lentitud, o solo empuje? (el mod ya tiene el aturdimiento de la guardia y
   no conviene un segundo estado que aturda)
