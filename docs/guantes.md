# Guantes (guanteletes) — diseño cerrado v1

> **Actualización 1.7.1b (2026-12-22):** los guanteletes **ahora se gastan**: durabilidad propia
> con factor **0.70** sobre los usos del tier (entre la daga 0.60 y la ropera 0.80), `GloveItem`
> extiende `TieredItem` en las dos patas. Siguen **apilando de a dos**: el componente queda en 1
> por la validación de vanilla y `GloveItem#getMaxStackSize(ItemStack)` devuelve 2; la receta
> entrega el par en una pila (`WeaponFamily#stackSize()`). Un par intacto se apila; dañado,
> vanilla ya no lo fusiona. Encantamientos genéricos habilitados: Unbreaking, Mending, Vanishing,
> Sharpness, Smite, Bane of Arthropods y Knockback. (o_o)


> **Estado:** diseño cerrado, ⊘ implementado. Ronda abierta #4 de la lista de pendientes.
> **Rama:** `dev`. **Patas:** 1.21.1 (NeoForge) y 1.20.1 (Forge), siempre en paralelo.

## Qué es

El **arma 32**: una familia de guanteletes que se llevan **en las dos manos** y que no son un
arma con un stow: son **dos puños**. El jugador los lleva en la main y en la offhand, y los dos
botones hacen autogolpe.

Es la primera arma del mod que **no tiene una sola mano**: todo lo demás se decide con una main
y una offhand, y los guantes se deciden con las dos.

## Lo que el General pidió (2026-11-19)

- **4 metales + madera** (madera, hierro, oro, diamante, netherite) **+ un tier del Warden**: el Warden
  suelta un material nuevo con el que se craftean los guanteletes del tier especial.
- **Apilan en 2** (no en 1) y **la receta rinde 2 guanteletes**.
- **Autogolpe en ambas manos**, **sin carga**.
- **Con guantes en las dos manos, los DOS clicks hacen autogolpe y ciclan entre las dos manos.**
- **Combo de 4 golpes**: el 4º pega **daño ×2 + el efecto del crítico**, y aplica **lentitud +
  debilidad + derribo**.
- **Derribo = sin estado nuevo**: un empujón fuerte, no un aturdimiento con reglas propias. (El
  General eligió explícitamente la opción barata: la del aturdimiento con estado propio quedó
  descartada.)

> **Sin cobre, y con madera en su lugar (2026-12-06).** El cobre de este mod no es el de vanilla: dura
> **320 usos**, mas que el hierro, y a cambio pega poco. Sobre un arma que golpea cada cinco ticks eso
> deja de ser un material y pasa a ser un arma que no se gasta, asi que los guanteletes no lo tienen.
> El primer tier es **madera**: barato, tres tablones, y el que se rompe primero -- que es exactamente
> lo que un arma de velocidad pura tiene que hacer.

## Las reglas, en una tabla

| Cosa | Valor | Por qué |
|---|---|---|
| Tiers | madera, hierro, oro, diamante, netherite, **warden** | 4 metales + madera; **sin cobre** (ver abajo) |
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

---

## El render: el guante reemplaza la mano (decidido 2026-12-04)

> **Lo que pidió el General:** "cuando se llevan en la mano (u offhand) deben de reemplazar a la
> mano del jugador, ya que se supone que están SOBRE sus brazos, POR TANTO estos guanteletes deben
> hacer las mismas animaciones que la mano también."

### 1ª persona: se oculta la mano y se dibuja el guante en SU marco

El error obvio es dibujar el guante **como un ítem**: un ítem en la mano no hace las animaciones de
la mano, las hace *encima* de la mano. Lo que pide el General es lo contrario: el guante **es** la
mano.

- **Se cancela el brazo de vanilla** cuando esa mano tiene guante (`renderPlayerArm` / el brazo de
  `renderArmWithItem`, según de qué lado venga).
- **Se dibuja el modelo del guante en el MISMO `PoseStack`**, con la misma transformada del brazo.
  Así hereda **todas** las animaciones sin escribir ninguna: el idle, el caminar, el balanceo, el
  golpe, y las poses del viewmodel del mod (que ya existen por perfil de arma).
- **La animación no se escribe: se hereda.** Es la misma razón por la que la capa de 3ª persona
  lee la transformada del brazo (`docs/guantes.md`, "El modelo"): un solo origen, dos vistas.

**Consecuencia técnica:** el gancho ya existe. `ItemInHandRendererMixin` tiene un seam para el
brazo desnudo (`cortescombat$viewmodelOnTheBareArm`) y otro para el ítem en su marco
(`cortescombat$viewmodelInTheItemsOwnFrame`). El guante necesita **un tercero**: "si esta mano
tiene guante, cancelá el brazo y dibujá el guante acá".

### 3ª persona: la capa sobre el brazo (ya decidido)

Un `RenderLayer` propio **después** de `HumanoidArmorLayer`, que lee `model.rightArm` /
`model.leftArm` y dibuja el modelo con esa transformada. Solo en el brazo cuya mano tiene guante.
La geometría es **la misma** que la del ítem (un solo archivo, espejado): el guante en la mano y la
capa sobre el brazo comparten origen.

### Lo que hay que animar de verdad (poco)

Como el guante hereda todo, lo único propio es **lo que el mod ya anima**:

| Animación | De dónde sale |
|---|---|
| Idle, caminar, salto | Heredada del brazo (gratis) |
| El golpe | La máquina de swing del mod (`ViewModelMotion`), que ya aplica a la mano |
| **El turno de las manos** | El servidor decide main/off (`Gloves.strikeHand`); el cliente **solo dibuja** qué brazo se mueve |
| El remate (4º) | El efecto de crítico de vanilla + el empujón; visualmente, el mismo golpe con más desplazamiento |

**El turno es del servidor y el dibujo del cliente.** Si el cliente adivinara el brazo, el jugador
vería moverse la mano equivocada cuando el server rechaza un golpe (la lección del duelo).

---

## Compatibilidad con Punchy! (verificado sobre el jar, 2026-12-04)

**Qué es:** Punchy! (`punchy-fpa`, DevPunchyMan) es un mod **client-side** de animaciones en primera
persona: manos visibles, ítems sostenidos que se balancean, y modelos propios para las manos.
Tiene versión **1.21.1 NeoForge** (`punchy-3.2b-neoforge-1.21.1.jar`, Modrinth). También anima al
jugador en tercera persona (trae `player_3_p.geo.json`).

> Fuentes: [Modrinth: Punchy!](https://modrinth.com/mod/punchy-fpa), [punchymod.com](https://www.punchymod.com/projects/punchy),
> [CurseForge](https://www.curseforge.com/minecraft/mc-mods/punchy). Los datos de abajo salen del
> **jar 3.2b** (`punchy.mixins.json` y el bytecode de sus mixins), no de la documentación.

### Las tres colisiones

| # | Clase | Qué hace Punchy | Qué nos rompe |
|---|---|---|---|
| 1 | `ItemInHandRenderer` → `renderArmWithItem` | Lo **envuelve** (`@WrapMethod`) y **cancela** el cuerpo vanilla (`CallbackInfo.cancel()` + `return`) cuando su sistema está activo | **Nuestro viewmodel de 1ª persona no corre nunca**: el `@Inject` está en un `INVOKE` *dentro* del cuerpo cancelado. Los 31 perfiles de arma quedan sin pose |
| 2 | `LivingEntityRenderer.render(AbstractClientPlayer,...)` | Inyecta en `HEAD` | El render del jugador en 3ª persona lo maneja él; **nuestras `BodyPoses`** (el astil, el strike, el duelo) quedan fuera de su modelo |
| 3 | `LivingEntity.getAttackAnim` (`CancelSwingMixin`, `HEAD`) | Cancela el swing vanilla | **Nosotros también** lo cancelamos (`PlayerModelMixin$cancelVanillaSwing`). Dos mods cancelando lo mismo: uno gana, y el que pierde no dibuja su golpe |

**Conclusión verificada:** con Punchy! instalado, **la identidad visual del mod (viewmodel + poses
de 3ª persona) se apaga**, y no por un bug nuestro: Punchy es dueño del render y cancela el camino
vanilla. El *gameplay* no se toca (es client-side), y **no hay crash**.

### La decisión: detectar y ceder, no pelear

1. **Detección** (`ModList.get().isLoaded("punchy")`, en el cliente): si está, el mod **no aplica**
   el viewmodel (se perdería igual) y **no dibuja el brazo del guante** en 1ª persona. Se avisa
   **una vez** en el log. Sin doble brazo, sin offsets fantasma, sin pelear por el mismo método.
2. **No mixinear en Punchy.** Su render depende de su máquina de estados (`HandEquipStateMachine`,
   `PunchyArmRenderer`); colgarse de eso es exactamente el tipo de acoplamiento que el port a 1.20.1
   no podría sostener.
3. **El pack de compatibilidad es el camino soportado.** Punchy! Studio exporta packs con **modelos
   de ítem en primera persona** y animaciones por ítem; se puede publicar un pack opcional para
   nuestras armas (empezando por los guanteletes, que son los que más lo necesitan). Es un recurso
   aparte, no código, y no puede romper el mod.
4. **NO blocklist.** Punchy no es un mod de combate y tiene millones de descargas: bloquearlo sería
   hostil. La regla de la blocklist es para mods que rompen las *reglas* del combate, no el estilo.

### Lo que hay que probar cuando se instale

- [ ] Con Punchy **apagado en su config**, nuestro viewmodel y nuestras poses vuelven (su
      `PunchyConfig.isModEnabled()` es la puerta que él mismo usa).
- [ ] Con Punchy **encendido**: no hay crash, no hay dos brazos, el guante se ve como ítem en su
      mano, y el log avisa una sola vez.
- [ ] El resto del mod (combate, HUD, red) no cambia: es client-side.

## Punchy y el viewmodel ajeno (2026-12-22, verificado en el cliente de dev)

- **El conflicto real era un crash y se arreglo cediendo**: `CrossbowHoldMixin` y
  `GloveInHandLayerMixin` redirigen llamadas que Punchy tambien redirige. Gana el mixin que se
  aplica primero y el que pierde se saltea: si perdia Punchy, su `require` default tumbaba el
  cliente. Nuestra prioridad de mixin paso a **500** (medido: en esta pila la prioridad mayor se
  aplica primero, al reves del javadoc de Mixin) y nuestros redirects ya eran `require = 0`.
- **Primera persona**: Punchy envuelve y cancela `renderArmWithItem`, asi que nuestro seam no
  corre y sus animaciones ganan. Es lo que se quiere: el jugador lo instalo. No hay doble
  animacion ni doble brazo.
- **Excepcion por item**: Punchy no tiene animaciones por item salvo su **blacklist**
  (`PunchyConfig.isItemBlacklisted`): un item listado ahi vuelve al camino vanilla y entonces
  nuestra pose corre. El matcher acepta glob (`*`, `?`) y una entrada sin path cubre todo el
  namespace, asi que `cortescombat` (o `cortescombat:`) en la blacklist devuelve nuestras
  animaciones por familia de un saque. Es la via soportada para nuestras armas.
- **Disparo/carga (arco, ballesta, arcabuz)**: en primera persona las dibuja Punchy mientras la
  mano este en uso; nuestros hooks de mecanica (carga, disparo) son server-side y no se tocan.
  En tercera persona Punchy inyecta en `LivingEntityRenderer#render`, despues de nuestro
  `setupAnim`, asi que tambien gana donde anima.
- **Aviso**: `ViewmodelOwner` escribe una linea una sola vez por sesion cuando el seam no corre
  mientras hay un item en la mano. Detecta el resultado, no al mod.