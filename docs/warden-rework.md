# Rework del Warden - diseno aprobado (v2)

> **Estado:** DISENO CERRADO, implementacion en curso. **Rama:** `dev`. **Patas:** 1.21.1 y 1.20.1.
> **Origen:** pedidos del General (2026-12-08). Reemplaza el plan viejo (fases por vida + sonico que
> ignora defensas), que se descarto porque "ignorar tus herramientas frustra, no asusta".
> **Regla de trabajo:** reutilizar vanilla al maximo. Lo unico nuevo de verdad es 1 textura
> (recubrimiento de sculk) + la logica (attachment + eventos + 1 payload).

---

## 0. Tesis

> **El Warden es un cuerpo degradado.** La fase 1 es un **juego del gato y el raton**: esta ciego y
> solo escucha, y el peligro real son **sus criaturas de sculk** y el **ruido** que el jugador (y
> ellas) hacen. La fase 2 es un **jefe de desgaste**: su debilidad es su propio cuerpo podrido, que
> se agota mas cuanto mas dano aguanta.

El problema de vanilla era doble y esta documentado (wiki, feedback oficial, Reddit): el sonico
atraviesa bloques y **ignora armadura, escudo y encantamientos** (quita toda contra), **y aun asi**
el pilar de 4 bloques / el agujero en la pared lo cuecean igual. Premia el exploit y castiga jugar
bien, y el premio es **1 catalizador de sculk + 5 XP**. Este diseno invierte eso: no ignora tus
defensas, te **saca de la zona segura**; y matar pasa a ser una pelea real, pagada como tal.

---

## 1. FASE 1 - El escondite

### 1.1 El motor: aggro tipado por ruido

Hay **dos aggro independientes** (`WardenAggro`: NONE / MOB / PLAYER): `aggro` es el de **jugador**
y `mobAggro` el de **mob no-sculk**. No se pisan; el de jugador pesa mas porque es el unico que
abre la pelea de jefe y la musica (`WardenRules#aggroKind`).

- **Aggro de jugador**: sube **solo por ruido** (moverse, sprintar, dar un golpe, golpear al Warden)
  o por **dano del jugador**. Un jugador **quieto no suma nada**, aunque este a dos bloques: por eso
  el rumor de las criaturas infestadas **ya no** alimenta este medidor (era el bug de "aggro sin
  oido"). El ruido se mide con `isNoisy` (`WardenEngine`).
- **Aggro de mob**: sube cuando detecta **mobs no-sculk** cerca (`WardenHorde#countPrey`). Con el
  activo, el Warden **caza la clase** (`nearestPrey`, no fija a un solo cuerpo) y **no** abre la
  pelea de jefe. Los infestados son suyos y no cuentan.

**Se sostiene por presion o por ruido, no por estar en el rango.** Mientras un jugador este dentro de
`wardenAggroPress` (12) o haga ruido dentro de `wardenHearing`, el reloj de calma no baja; al dejar de
estarlo empieza la **gracia** `wardenAggroCalmTicks` (3 s) y despues el medidor sangra
(`DECAY_INTERVAL` 10: un punto cada medio segundo, casi un minuto de 100 a 0). Estar a treinta
bloques quieto ya **no** lo
sostiene: era el bug de "el aggro no baja nunca". El ruido o el dano lo vuelven a disparar; **un golpe
al Warden no hace nada: el dano DEL JUGADOR lo lleva al tope y abre la fase 2 en el acto**. El ruido de
un objeto arrojado alimenta el medidor de MOBS (es un senuelo), nunca el del jugador, y el brazo en
movimiento dejo de contar como ruido porque tambien se prende al lanzar.
Un jugador que merodea el borde sin comprometerse pierde el aggro a los `wardenAggroEvadeTicks`
(2 min), el tope duro del cheese.

A `aggro == 100` (solo jugador) ruge y arranca la fase 2, y con ella la musica de jefe.

### 1.2 Pistas / puntos de interes (el Warden no se pierde)

Cada tanto el Warden recibe una **pista**: se genera un **punto de interes** (POI) a una distancia
del jugador que **depende del aggro**. Cuanto mas aggro, **mas cerca** del jugador aparece, porque
"intuye mas". El Warden camina hacia ese POI cuando no tiene un objetivo directo.

- aggro bajo -> el POI cae lejos (el Warden patrulla la zona tibia);
- aggro alto -> el POI cae cerca (se te va pegando aunque no te haya "visto");
- sin aggro -> POI lejano/aleatorio dentro del radio.

Esto reemplaza el "olfato" de vanilla sin hacer trampa: el Warden **no sabe donde estas**, pero
**intuye una zona** cada vez mejor. (Regla de horror: el monstruo puede ser tonto pero no ciego.)

### 1.3 Las criaturas infestadas

- Tipos: **murcielago, zombi, esqueleto, creeper, pillager, enderman**. **Sin entidad nueva.**
- **Mas rapidas y agresivas, menos vida** (atributos vanilla). No se queman de dia: el sculk las cubre.
- **Solo existen si hay un Warden** y **solo emergen en bloques de sculk**.
- **Y se comen a los que ya estan:** cada 20 ticks el Warden **convierte un hostil cercano**
  (`Enemy`, nadie creativo, nunca otro jefe) en infestado -- el cuerpo que el jugador ya conocia
  cambia de bando, con el mismo tope de ~6. Es el "reclutamiento" de la horda, no solo la invocacion.
- **El Creeper de Sculk es el creeper infestado:** estalla **sin romper bloques** y **siembra sculk**
  en el crater, y el sculk protege al Warden y a los demas infestados del dano de la explosion. El
  jugador si se come el dano entero.
- **El cliente los pinta.** La marca vive en NBT de servidor y no viaja; `WardenInfestPayload`
  (opcional, un id) la manda al convertir y en `PlayerEvent.StartTracking`. El renderer dibuja
  **dos pasadas emisivas con las texturas del bloque de sculk y de la vena**: la UV de la skin se
  escala para que el bloque de 16x16 se repita sobre el cuerpo, se corre con el tiempo (el patron
  fluye) y la alpha respira. Se ve en un tunel sin antorchas y no se confunde con el bicho de
  siempre. (o_o)
- **Intervalo semi-aleatorio** (por defecto 160-320 ticks), **una por vez**, tipo **aleatorio con
  pesos**, tope de ~6 vivas. Emergen con `SCULK_CHARGE_POP` + `BLOCK_SCULK_CATALYST_BLOOM`.
- Al morir, **infestan** alrededor (siembran sculk: `SculkSpreader`), que despues puede volverse
  sensor -> matar tiene **costo diferido**.

### 1.4 Los tentaculos que escuchan

Cada tanto (900-1500 ticks, semi-aleatorio) el Warden **siembra un sensor de sculk**
(`Blocks.SCULK_SENSOR`) **a su alrededor** (2 a 7 bloques), con un **tope de 4** en 12 bloques.

- Un sensor disparado suma **aggro de jugador** y, sobre todo, **dice donde**: el Warden camina
  hacia el bloque que sono. Es la red de el, no una trampa repartida por el mapa: la version
  anterior sembraba alrededor del jugador cada 15-20 s y el terreno terminaba cubierto.
- **Romperlo = ruido** -> no te libras gratis de la amenaza.
- Con el tope, el piso no se convierte en un campo de sensores: cuatro alcanzan para rodear al jefe.

### 1.5 La oscuridad sube con el aggro (nota tecnica)

La idea: a mas aggro, mas oscuridad -> **sentis** el aggro en la vista, no en un numero.

**Ojo:** el `Darkness` de vanilla **no escala por nivel** (el amplificador no hace nada; es un solo
efecto visual). Para escalarlo hay que **modificar/extender el efecto** (efecto propio con
intensidad, o shader). Va como subtarea aparte, no bloquea el resto.

### 1.6 Ideas de color (baratas)

| Idea | Que hace | Reutiliza |
|---|---|---|
| El suelo respira | venas de sculk se esparcen lento; marcan la "arena" | `SculkSpreader` |
| Susurros falsos | pasos detras, gruñidos, puertas al azar | sonidos vanilla |
| El Warden investiga el ruido mas fuerte | camina hacia la ultima vibracion grande (legible) | navegacion vanilla |
| Matar en silencio paga | kill aislado + agachado = poca aggro; pelea ruidosa = pico | reglas |
| Cadaver infestado siembra | deja sculk que puede volverse sensor | `SculkSpreader` |
| Capullos con aviso | brotes que avisan antes de parir un minion; romperlos = ruido | `SculkCatalyst` visual |

> **NO se agrega latido:** el Warden ya lo hace.

### 1.7 La musica del Warden

Dos pistas en **loop**, en `assets/cortescombat/sounds/music/` (`warden_theme_calm.ogg` y
`warden_theme_angry.ogg`), servidas con `stream: true`: el motor las envuelve en
`LoopingAudioStream`, asi que repiten sin cargar minutos de audio en memoria.

- **Calma**: suena con un Warden **escondido** cerca (dentro de 64 bloques).
- **Jefe**: SOLO cuando la pelea se abrio por **aggro de jugador**. Un Warden enojado con mobs
  sigue en calma; la musica de jefe jamas suena por una entidad que no sea un jugador.
- **Crossfade** de 40 ticks entre las dos y **fade out** al alejarse o al morir el Warden
  (`WardenMusicClient`, `Attenuation.NONE`: el volumen lo gobierna el cliente, no la distancia).
- El estado viaja en `WardenMusicPayload` (opcional, al final de los dos canales): se manda al
  empezar a trackear un Warden y cuando se abre la pelea.

---

## 2. FASE 2 - Boss fight de desgaste

**Vida ~300** (menos que vanilla 500), **dano por golpe bajado bastante** respecto de vanilla (ahora
tiene muchas formas de atacar: si pega 30 por golpe con 7 ataques es un muro). **Ganable, dificil.**

### 2.1 El loop

`esquivar -> raspar en ventanas chicas -> subir FATIGA -> ventana grande (expuesto) -> descargar`.

- **Cada golpe que recibe sube la fatiga.** Cuanto **menos HP**, **mas bajo** el umbral -> se agota
  mas facil.
- Agotado -> **expuesto varios segundos** (se dobla / se arrastra). Esa es la ventana de dano real.
- La pelea es **mayormente huir** hasta que se agota.

### 2.2 Escalada de ataques por vida

- **Arranca con 3 ataques base.** Mientras baja la vida, **desbloquea mas** y **los usa mas seguido**
  (menos cooldown).
- Ejemplo de desbloqueo: 100 % -> 3 ataques; ~66 % -> 5; ~33 % -> los 8. Cooldown baja por tramo.
- **Ninguna habilidad se repite antes de 15-20 s.** El descanso global dice cuando puede volver a
  atacar; el **enfriamiento por habilidad** (300-400 ticks, `WardenAttack#cooldownTicks`) dice
  cuando puede repetir ESA. Sin el, con tres desbloqueadas el jefe reparte tres ataques en diez
  segundos y el aviso deja de ser un aviso: el jugador no tiene tiempo de leer ni de responder.
- **Rotacion impredecible:** elige el proximo con **pesos por distancia** (lejos -> lanza / embestida
  / mirada; cerca -> garra / pisotón / zarcillos), nunca en orden fijo.

### 2.3 El ataque de control (influye, no domina)

**Lanza Sonica** - el unico control, y el que reemplaza al sonic de vanilla (apagado por
`SonicBoomBehaviorMixin`): 40 ticks de aviso y, si el haz te alcanza, te **obliga a caminar hacia
el Warden** durante 5 s (`wardenMindTicks`). Se resiste con la tecla de atras y con el mouse; se
corta al recibir dano, al parrear o al morir. Mientras dura, el Warden camina muy lento
(`wardenMindSlowness`): el que paga la mitad es el. **No hace dano.** (o_o)

**La contra nueva es la punteria vieja.** El haz se apunta a donde estabas hace **0,5 s**
(`WardenAttack.aimLagTicks` = 10), no a donde estas: moverse deja atras el trazo y se esquiva;
quedarse quieto lo pone en el centro. La misma idea vale para la garra, los zarcillos y la
embestida con tiempos mas cortos; los ataques radiales (pisoton, horda) no apuntan. (o_o)

### 2.4 Los ataques (7)

| # | Ataque | Telegrafia | Que hace | Como se esquiva | Reutiliza | Desbloquea |
|---|---|---|---|---|---|---|
| 1 | Lanza Sonica | brillo del pecho 40 t | **control mental**: te obliga a caminar hacia el Warden (5 s) y gira la camara; el Warden va muy lento | cobertura (LoS) / salir del rayo / atacar para liberarte / parry | `cortescombat:sonic_beam` + `WardenMindPayload` | base |
| 2 | Salto con Garra | gruñido + carga 14 t + vuelo 12 t | garrazo al aterrizar (12, debilidad 10 s) | moverse / guardia / parry | salto + corte azul + animacion por codigo | base |
| 3 | Zarcillos de Sculk | particulas en el suelo 15 t | linea de colmillos hacia vos | paso al costado | `EvokerFangs` | ~66 % |
| 4 | Pisotón Sismico | carga 30 t en pose de rugido + anillo que se cierra | ola que se expande hasta 10 bloques | saltar / salir / parry / escudo | knockback + `ShakeKind` | ~66 % |
| 5 | Llamado de la Horda | ruge tras un ataque grande | invoca 2-3 infestados mientras se recupera | matarlos / kite | spawner de fase 1 | ~33 % |
| 6 | Embestida | se echa atras 18 t | dash recto; si choca pared queda aturdido | paso al costado | movimiento + colision | ~33 % |
| 7 | Eco Cegador | pulso sonico | `DARKNESS`+`BLINDNESS` cortos + 2-3 "ecos" falsos del Warden | no moverte a ciegas: escucha | efectos + re-render | ~33 % |

---

## 3. Reutilizacion vanilla (para minimizar trabajo)

| Pieza | Entidad/bloque/efecto vanilla |
|---|---|
| Criaturas infestadas | `Bat / Zombie / Skeleton / Creeper / Pillager / Enderman` |
| Zarcillos y anillo del pisotón | `EvokerFangs` |
| Control / ceguera / confusion / marca | `CONFUSION`, `DARKNESS`, `BLINDNESS`, `GLOWING`, `MOVEMENT_SLOWDOWN`, `WEAKNESS` |
| Haz sonico | `cortescombat:sonic_beam` (ya existe) |
| Siembra de sculk | `SculkSpreader`, `SculkCatalystBlockEntity` |
| Sensores / tentaculos | `Blocks.SCULK_SENSOR`, `SCULK_SHRIEKER` |
| Particulas | `SCULK_CHARGE_POP`, `SCULK_SOUL` |
| Animaciones del Warden | `ROARING / SNIFFING / EMERGING / ATTACKING / SONIC_BOOM` |
| Temblor | `ShakeKind` del mod |
| Atributos | `MAX_HEALTH / MOVEMENT_SPEED / ATTACK_DAMAGE` |

Lo unico nuevo: **el recubrimiento del infestado con las texturas del bloque de sculk** (dos PNG
copiados a los assets; sin entidad ni shader propio) y la logica. **Sin entidad nueva. Objetivo: 0
mixins** (caen a 1 chico solo si hace falta frenar el olfato/aggro vanilla o bloquear el
melee/sonico vanilla durante nuestros ataques).

---

## 4. Arquitectura

- **Attachment `WARDEN_PHASE`**: `record` con codec -> `phase, aggro, fatigue, exposedTicks,
  currentAttack, attackTicks, summonCooldown, sensorCooldown, poi, beckonTicks`. Bolsa v120, sin
  `copyOnDeath` (un Warden nuevo empieza limpio).
- **Eventos**: `EntityJoinLevelEvent` (HP/init), `LivingDamageEvent` (dano->fatiga; dano a minion->
  aggro), `LivingDeathEvent` (infestacion+aggro), `EntityTickEvent`/`LivingEvent` (relojes,
  invocacion, sensores, POI, ataques), `LivingEntityRenderMixin` (tinte + capa emisiva del infestado).
- **1 payload** `WardenPhasePayload` (fase + ataque actual + reloj) para tells y recubrimiento; al
  final del canal de 1.20.1.
- **Config** (`wardenRework` default true; con false no se engancha nada y es el Warden de siempre):
  `wardenHealth`, `wardenHearing`, `wardenAggroPerHit`, `wardenAggroDecay`, `wardenSummonMinTicks`,
  `wardenSummonMaxTicks`, `wardenSensorTicks`, `wardenFatiguePerHit`, `wardenExposedTicks`,
  y los danos de ataque.

---

## 5. Verificar antes de codear (Fase 0)

1. Anular smell / bajar aggro vanilla por evento, o hace falta el mixin de la puerta.
2. `RenderLivingEvent.Post` (NeoForge 1.21.1): firmas y si expone renderer/modelo.
3. `EvokerFangs`: constructor y ubicacion en linea desde `ServerLevel`.
4. Disparar animaciones del Warden (`WardenAnimationState`) desde codigo.
5. Suprimir melee/sonico vanilla durante nuestros ataques sin reescribir `tick`.
6. `SculkSpreader`: constructor/metodo publico para sembrar desde un `ServerLevel`.
7. Detectar la activacion de un `SculkSensor` para sumar aggro.
8. Como escalar `Darkness` (efecto propio vs shader).

---

## 6. Riesgos

1. El "eco" y la "mirada" se sienten tramposos si no son evitables -> los dos **telegrafian y se
   esquivan** (regla de oro del genero).
2. Invocar + sensores puede saturar el server -> topes duros y sensores que se retraen.
3. Suprimir la IA vanilla sin mixin: si no se puede, entra **un** mixin chico y nada mas.
4. `wardenRework = false` tiene que dejar el Warden EXACTO a vanilla (mismo loot, misma IA).

---

## 7. Orden de implementacion

| Paso | Que |
|---|---|
| A | Attachment + toggle + HP + aggro por ruido + POI + fase 2 con 3 ataques base |
| B | Invocacion de infestados + marca + solo-en-sculk + atributos |
| C | Fatiga / exposicion (la debilidad) + escalada de ataques por vida |
| D | Sensores/tentaculos + oscuridad escalable |
| E | Los 7 ataques completos + rotacion + tells |
| F | Sculk render + particulas + infestacion al morir + audio/temblores + balance |

Tests puros: subida/decaimiento de aggro, distancia del POI por aggro, umbral de fatiga, escalada de
ataques por HP, reparto de spawn (solo con Warden y solo en sculk), y `wardenRework=false` no abre
nada.

---

## 8. Numeros de partida (para el playtest)

| Cosa | Valor |
|---|---|
| Vida del Warden | ~300 (vs 500 vanilla) |
| Radio de escucha | 41,6 bloques (+30 %); los listeners de sculk y el Warden escalan 8 -> 11 y 16 -> 21 |
| Aggro | +por evento de ruido, decae lento |
| Spawn de infestados | 160-320 ticks, tope 6 |
| Conversion de mobs | 1 hostil cada 20 ticks en 16 bloques, tope 6 (compartido) |
| Creeper de Sculk | estalla sin romper bloques; siembra sculk; no dana al Warden ni a infestados |
| Sensores | 900-1500 ticks, **alrededor del Warden**, tope 4 en 12 bloques |
| Danos (por golpe) | garra ~12 (30 % de penetracion), lanza 0 (control mental 5 s), mirada ~0 (+efecto), zarcillos ~8, pisotón ~10, embestida ~14, eco ~0 (+efecto), horda 0 |
| Fatiga | +por golpe; umbral baja con la vida |
| Expuesto | 3-4 s |
| Ataques | 3 base, 5 a ~66 %, 8 a ~33 %; descanso global baja por tramo |
| Golpe basico | 14, 80 % de penetracion, 1/s, 3 bloques (reemplaza al melee de vanilla) |
| Enfriamiento por habilidad | 300-400 ticks (15-20 s): ninguna se repite antes |

## 9. Estado de la implementacion (registro del 2026-12-09)

Lo construido y lo que falta, tal como estaba anotado en la fila #23 de pendientes del AGENTS.md
al compactarlo. El diseno de arriba manda; esto es el avance verificado.

**Rework del Warden** (`docs/warden-rework.md`, v2 aprobado): diseno cerrado. **HECHO**: cerebro puro + config (49 claves) + motor (`WardenEngine`/`WardenHorde`/`WardenStore`, shared) + bridges por pata + **mixin del olfato** (`WardenEntitySensorMixin`, `require=0` + `WardenCompat` que avisa y degrada a vanilla si otro mod lo toca) + **los 8 ataques de la fase 2** (`WardenAttacks`: mirada, lanza sonica, garra, zarcillos, pisoton, horda, embestida, eco cegador; reloj en `WardenAttack`, escalada por vida, peso por distancia, **ventana de enganche por ataque + `wardenEngageMin/Max`**, **enfriamiento por habilidad de 15–20 s** en `WardenStore` por tiempo de mundo, descanso que baja con la vida) + **aggro por sensor** (barrido de `SCULK_SENSOR` en fase `ACTIVE` alrededor del jugador) + **infestados con polvo de sculk** + **rastro de corrupcion** (`WardenHorde#infectTrail`, `wardenInfectTrail`) + **payload `WardenTellPayload`** (aviso de ataque: el cliente late el pecho, `WardenTellClient`) + **conversion de mobs cercanos** (`WardenHorde#infectMobs`: 1 `Enemy` cada `wardenInfectMobsInterval` ticks en `wardenInfectMobsRadius` bloques, tope compartido con la invocacion, nada creativo y nunca otro jefe) + **Creeper de Sculk** (el creeper infestado estalla via `ExplosionEvent.Detonate`: `blocks.clear()` y siembra sculk, y `victims` pierde al Warden y a los infestados) + **los infestados no se queman de dia** (resistencia al fuego) + **render del infestado**: `WardenInfestPayload` (id de entidad, opcional, al convertir y en `PlayerEvent.StartTracking`) llena `ClientInfested`, y `LivingEntityRenderMixin` dibuja **dos pasadas `entityTranslucentEmissive` con las texturas de `block/sculk` y `block/sculk_vein`** (copiadas a los assets), con la UV de la skin **escalada y desplazada** por `SculkFlowBuffer` (el patron fluye) y la alpha **pulsante** de `SculkCoating.coat/veins` (respira; se saltea el golpe y el cadaver) + `attackable` (nadie creativo/espectador se vuelve objetivo: las metas de vanilla filtran, un `setTarget` a mano no) + `WardenRulesTest`, `WardenAttackTimingTest` y `WardenWiringTest` (verde). Ojo: `Warden#getTarget()` lee `ATTACK_TARGET` del brain, NO el campo de `Mob` → se borra la memoria. **Falta**: HUD de casteo con el payload, playtest del tinte en un server real con varios jugadores. **Aggro tipado (2026-12-09)**: `aggro` (jugador) y `mobAggro` (mob) independientes (`WardenAggro`, `WardenRules#aggroKind`, prioridad jugador); el de jugador SOLO sube por ruido (`isNoisy`: movimiento/sprint/swing) o dano, NUNCA por presencia quieta ni por el rumor de infestados (el bug de "aggro sin oido"); sosten por presencia a `wardenAggroRange` (50), gracia `wardenAggroCalmTicks` (30 s, debounce anti cheese), tope duro `wardenAggroEvadeTicks` (2 min); el de mob caza la clase no-sculk (`WardenHorde#nearestPrey`) sin abrir la pelea de jefe. **Musica**: `WardenMusicPayload` (opcional, al final de los dos canales) + `WardenMusicClient` (dos pistas en loop via `stream:true`/`LoopingAudioStream`, crossfade 40 t, `Attenuation.NONE`); calma con Warden escondido, jefe SOLO con aggro de jugador; oggs en `assets/cortescombat/sounds/music/`. Guards: `WardenAggroTest`, `WardenAggroWiringTest`; `ServerSettingsWiringTest` actualizado (el de musica es el ultimo payload). **Fix 2026-12-09**: la musica salia MUDA porque `SoundEngine.play` descarta volumen 0 -> `canStartSilent()` en la pista; el ambiente de vanilla se calla con `MusicManagerMixin` (`tick()` cancelado) + `stopPlaying()` al arrancar; `WardenBehaviorMixin` (en `mixins`) cancela `increaseAngerAt`/`setAttackTarget` en el escondite (nada de "aggro solo" por oler/tocar/oir) y devuelve `canTargetEntity=false` para infestados (no los huele ni los oye: su ruido era injusto); el jefe recibe target al abrirse (`tickBoss`). **Falta playtest** del loop/crossfade, del ambiente callado y del aggro tipado

**Estado:** en curso.

---

## 10. Ronda del sonic: control mental, limpieza del jefe y excavacion (2026-12-09)

1. **El sonic ya no hace dano: te controla.** El haz se apunta al objetivo (`lookAt`), se traza
   hasta el primer bloque y solo engancha si hay linea de vision y el jugador esta dentro del
   alcance. Sin dano no hay `sonic_boom` que atraviese armadura. El estado viaja en
   `WardenMindPayload` (opcional, el ultimo de los dos canales) y lo ejecuta `WardenMindClient`
   desde `MovementInputUpdateEvent`: suma empuje hacia el Warden y corrige la camara por tick, y
   el mouse y la tecla de atras restan (cuanto mas cerca, mas tira). Se libera a los 5 s
   (`wardenMindTicks`), al recibir dano o al parrear. Mientras dura, el Warden paga el coste:
   `wardenMindSlowness` (3 = lentitud IV) aplicado una sola vez.
2. **El sonic de vanilla queda apagado.** `SonicBoomBehaviorMixin` cancela
   `checkExtraStartConditions` de la conducta del brain cuando el rework esta encendido. Sin esto,
   el jugador comia el control Y el rayo injusto. El aviso de nuestro sonic baja a 40 ticks (2 s).
3. **La pelea se limpia sola.** En BOSS, `evade` (reusado) cuenta ticks sin un jugador **vivo y
   atacable** en `wardenAggroRange`; a `wardenBossClearTicks` (200 = 10 s) `clearBoss` vuelve a
   HIDING con aggro/fatiga/exposicion/ataque/excavacion a cero, borra el target y manda la musica
   de calma. Un cadaver o un creativo no sostienen la pelea.
4. **Excavar para acercarse.** Solo en BOSS, con **dos puertas** (ver 24.6terdecies):
   WardenDig.shouldReach excava cuando no se llega caminando (desnivel de 2 bloques en un segundo,
   ventana sin progreso de 5 s, o la pista de CANT_REACH/isStuck); WardenDig.shouldChase
   persigue al que se aleja (24 bloques, fuga sostenida 2 s, enfriamiento propio de 60 s). Se hunde
   **30 ticks** con su clip, el punto de salida es la posicion del jugador **medio segundo atras**
   (WardenAim.lagged, AIM_LAG_TICKS 10) y **nunca** cae en su bloque ni debajo de sus pies
   (EMERGE_MIN_BLOCKS 1); el congelado al empezar queda de respaldo. Emerge dentro de
   wardenDigRadius (4), con enfriamiento de 18 s para el bloqueo y 60 s para la persecucion. La ida
   y la vuelta son vulnerables; el viaje bajo tierra no. (o_o)
5. **Cableado y guards.** `WardenMind`, `WardenDig`, `WardenPhase.Dig`; config nueva en las dos
   patas (`wardenMindTicks`, `wardenMindSlowness`, `wardenBossClearTicks`,
   `wardenDigCooldownTicks`, `wardenDigRadius`, `wardenDigMaxBlocks`, `wardenChaseDigMinBlocks`,
   `wardenChaseDigCooldownTicks`); `WardenMindWiringTest` (control, sonic de vanilla, boss-clear,
   excavacion y el codec del estado). **1717 tests verdes**, las dos patas compilan.
   Falta el playtest del paseo, de la resistencia y de la excavacion en un server real.

---

## 11. Ajuste de castigo: penetracion, barra y salida de la tierra (2026-12-09)

1. **La penetracion.** Un mixin sobre las dos absorciones de `LivingEntity`
   (`WardenDamagePenetrationMixin`) le quita a la armadura y a la resistencia una fraccion de lo que
   absorbieron: **30 %** en las habilidades (causante `Warden`) y **80 %** en el golpe basico
   (tipo propio `cortescombat:warden_maul`). La cuenta es `dano - absorbido * (1 - penetracion)`,
   pura en `WardenDamage.afterPenetration`. El sonic sigue sin hacer dano.
2. **El melee de vanilla, reemplazado.** `WardenNoVanillaMeleeMixin` cancela `Mob#doHurtTarget`
   para el Warden **en la fase de jefe** (en el escondite sigue cazando mobs con su melee); el
   golpe basico de **14**, 1/s y 3 bloques lo pone `WardenAttacks.maul`, con su tipo de dano y sus
   claves `wardenMeleeDamage`/`wardenMeleeCooldownTicks`. La guardia y el escudo lo ven como un
   golpe de criatura (el tipo no esta en `bypasses_shield`).
3. **La excavacion se castiga.** La pose `DIGGING`/`EMERGING` de vanilla hace invulnerable al
   Warden; `WardenBehaviorMixin` la abre mientras NUESTRA excavacion corre, asi que la pausa se
   puede pegar. La emergencia de spawn (sin estado de excavacion) sigue invulnerable.
4. **Los mobs huyen.** Cada `wardenFleeInterval` (20 t) los `Mob` no infestados dentro de
   `wardenFleeRadius` (16) reciben un destino a 8 bloques y pierden el target. La marea de sculk
   despeja el terreno.
5. **Barra de jefe.** `WardenBossBar` crea una `ServerBossEvent` violeta al abrirse la fase 2, la
   refresca cada tick y la destruye al volver a escondite, morir, cambiar de dimension, salir el
   jugador o parar el servidor.
6. **Salida de la tierra.** `WardenEmergePayload` (id + 20 t) hace que `ClientEmerging` baje el
   modelo 1,2 bloques y lo suba con `smoothstep`; el servidor congela al infestado esos ticks
   (`WardenStore.riseUntil`). El render se engancha en `LivingEntityRenderMixin`.
7. **Config nueva.** `wardenAbilityArmorPenetration` (30), `wardenMeleeArmorPenetration` (80),
   `wardenMeleeDamage` (14), `wardenMeleeCooldownTicks` (20), `wardenFleeRadius` (16),
   `wardenFleeInterval` (20). **1725 tests verdes** (`WardenHuntWiringTest`), las dos patas
   compilan. Falta el playtest del golpe basico, la barra, la huida y la salida.

---

## 12. El pisoton, ahora una ola (2026-12-09)

1. **La carga se ve.** El aviso pasa a **30 t** (1,5 s) y el Warden entra en la pose `ROARING`
   de vanilla (brazos abiertos) y se planta con lentitud. En el piso aparece un **anillo de polvo
   que se cierra** sobre el (se dibuja en cada refresco del aviso, `stompCharge`), asi que la
   carga se lee sin mirar el cuerpo.
2. **El remate tambien es de vanilla.** Al disparar se vuelve a `STANDING` y se manda el evento 4
   (`broadcastEntityEvent`), que es el golpe de brazo del Warden: la carga y el golpe tienen
   principio y final sin una animacion nueva.
3. **Es una ola, no un circulo.** El tramo activo (20 t) reparte el dano en **un frente que crece
   de 0 a 10 bloques** (0,5 bloques por tick). Cada tick solo se dana a quien esta en la **banda
   entre el frente nuevo y el anterior**; un cuerpo nunca recibe dos veces y el ataque no guarda
   estado ni un `Set` de victimas.
4. **Se esquiva de tres formas.** Saltando (`onGround`, o nadando, en el tick que pasa el frente:
   la ola corre por el piso), saliendo del radio (10, y el ataque solo se elige dentro de su
   ventana de 10) y con **guardia/escudo** o **parry**, porque el dano sigue siendo `mobAttack`
   del Warden. La armadura y la resistencia reciben el 30 % de penetracion de las habilidades.
5. **Visual.** El frente dibuja 24 puntos de polvo de sculk en el piso y una chispa sonica cada
   tres pasos (`stompRing`); el golpe suma el temblor `EXPLOSION`, dos sonidos y un golpe de polvo.
6. **Tests.** `WardenAttackTimingTest` (30/20/18 = 68 t, ventana 9,5 dentro y 10,5 fuera) y
   `WardenHuntWiringTest#theStompIsAWaveThatCanBeSkipped` (pose de carga, remate, banda, salto y
   `mobAttack`). **1728 tests verdes**, las dos patas compilan. Falta el playtest: que la ola se
   lea, que el salto se sienta justo y que la guardia y el parry la coman.

---

## 13. La excavacion que si arranca y la vida vanilla (2026-12-09)

1. **El bug del playtest: nunca excavaba.** El medidor pedia `navigation.isDone()` 40 ticks
   seguidos, pero persiguiendo el brain vuelve a trazar el camino cada pocos ticks y casi nunca
   esta "terminada". Encima, el descanso entre habilidades reiniciaba el contador. Resultado: el
   Warden se quedaba pegando contra el pilar o la pared en vez de excavar.
2. **El medidor ahora es "no progresar".** `WardenDig.blocked(navDone, velocidadHorizontal²)` es
   verdadero si la navegacion termino **o** el Warden lleva 40 ticks sin moverse (menos de 0,05
   bloques por tick). Se cuenta en todo el tiempo sin ataque, **tambien en el descanso**, y el
   contador sobrevive entre ataques (`withAttack` conserva el `Dig`).
3. **La garra pide linea de vista.** Un zarpazo es contacto: sin esto el Warden "alcanzaba" a
   traves del bloque y no tenia motivo para excavar.
4. **La vida vuelve a la vanilla.** `wardenHealth` y `WardenTuning.DESIGN` pasan de 300 a **500**,
   que es la vida del Warden de vanilla; el rework cambia lo que hace, no cuanto aguanta. Los
   Wardens ya guardados en un mundo migran al cargar conservando la fraccion (`migrateHealth`), sin
   curarse y sin perder fase ni aggro.
5. **Tests.** `WardenMindWiringTest` suma `blockedMeansNoProgress` (nav terminada / quieto), el
   guard de que el motor usa `WardenDig.blocked` + `horizontalDistanceSqr`, y la vida 500.
   **1732 tests verdes**, las dos patas compilan. Falta el playtest del pilar y del borde de un
   barranco.

---

## 14. Plan por fases del rework grande (2026-12-10)

El diseno nuevo se hace por fases. Cada fase compila, pasa tests y se prueba antes de la
siguiente; las animaciones son lo mas caro y por eso tienen su propio marco en la fase 2.

| Fase | Que entra | Estado |
|---|---|---|
| 1 | **BECKON fuera** y **punteria con retraso** por habilidad (`WardenAttack.aimLagTicks`, `WardenAim`); el sonic se apunta a 0,5 s y solo engancha si el trazo cruza la caja. | HECHA |
| 2 | **Marco de animaciones por codigo** (definiciones nuevas + estado sincronizado + mixin del `WardenModel`) y **Garra salto**: salto al punto viejo, corte azul al que esta cerca del aterrizaje (mas dano + debilidad 10 s + empujon), si no sirve para acercarse; animacion de un solo brazo. | HECHA |
| 3 | **Zarcillos**: entidad propia con el modelo nuevo, zigzag con offset, mucho mas rango, hitbox bajo (se salta), sonidos de sculk + vanilla con pitch, **lentitud II 2 s**. | HECHA |
| 4 | **Horda + exhausto**: animacion nueva, shrieker de sculk con pitch bajo, inmovil durante el grito, aturde y dana a los muy cercanos, mas infestados; la **ceguera pasa aca**. Despues queda **exhausto** (vulnerable, sin contraatacar) con su animacion. | HECHA |
| 5 | **Embestida**: animacion de cabeza baja y brazos cubriendola, sigue un poco al jugador, **rompe bloques**, dana y lanza a TODAS las entidades que pasa (infestadas incluidas), mucho menos dano y mucha mas fatiga. | HECHA |
| 6 | **Eco -> vomito**: se detiene a cargar un proyectil vomitado (cubo con amalgama de pixeles de sculk, modelo por codigo), que al impactar deja **veneno II en area 3 s** y un **patron caotico de zarcillos**. | HECHA |

- **Animaciones**: todas nuevas y por codigo (`AnimationDefinition`/`KeyframeAnimation`), sin
  reemplazar el modelo de vanilla. La pose `ROARING` ya se reutiliza para la carga del pisoton; el
  resto necesita estado propio.
- **Punteria con retraso**: los tiempos ya viven en la tabla; las fases nuevas los consumen sin
  tocar la formula.
- **Pisoton**: queda como esta (ola, 10 bloques) a la espera del playtest.

---

## 15. Fase 2: marco de animaciones y salto con garra (2026-12-10)

1. **Libreria de animaciones por entidad (`com.cortes.combat.anim`).** `EntityAnimations` manda
   `(entidad, clip, ticks)`; `EntityAnimationPayload` los transporta (ticks <= 0 corta);
   `EntityAnimationClips` registra las `AnimationDefinition` del cliente; `EntityAnimationClient`
   guarda el arranque y las evalua; y **un solo** `EntityAnimationRendererMixin` en
   `LivingEntityRenderer` las aplica despues de `EntityModel#setupAnim`, para todos los seres
   vivos. `WardenAnimations` solo registra el clip `warden/claw_leap` (`WardenAnimationIds`). El
   modelo no se reemplaza y una animacion nueva es una definicion mas, no una clase mas. Uso y
   portabilidad: `docs/anim-library.md`.
2. **La garra es un salto.** Reloj **14 / 12 / 20**: el aviso manda la animacion (una mano: el
   brazo derecho carga y baja, el izquierdo se cubre) y el cuerpo se tira hacia la **posicion vieja
   del jugador (8 t)**. La direccion se congela al despegar (`WardenStore.setLeap`).
3. **El garrazo.** Al aterrizar, si el jugador sigue dentro de **2,6 bloques** del punto de caida:
   **12** de dano (`wardenClawLeapDamage`), **debilidad 10 s**, empujon grande y el **corte azul**
   (`claw_blue`, un sprite nuevo del atlas de slashes). Si se corrio, el salto solo sirvio para
   acercarse, que es la contra de la punteria vieja aplicada a la garra.
4. **Tests.** `WardenAttackTimingTest` (14/12/20 = 46 t), `WardenClawWiringTest` (salto, debilidad,
   corte azul, clip y las dos patas), `EntityAnimationWiringTest` (la libreria es generica y el
   mixin es uno solo) y `ServerSettingsWiringTest` (el payload de la libreria es el ultimo del canal
   de 1.20.1). **1737 tests verdes**, las dos patas compilan. Falta el playtest de la animacion y de
   la lectura del aterrizaje.

---

## 16. Fase 3: los zarcillos son una entidad propia (2026-12-10)

1. **`SculkTendril`, una entidad con modelo propio.** Vive en `warden/` y tiene **dos cuerpos**
   (main y `v120`) por una sola razon: `defineSynchedData` cambia de firma entre patas (builder en
   1.21.1, sin argumentos en 1.20.1), como el resto de las entidades del mod. **No sincroniza
   nada**: el brote se deriva de `tickCount`, que las dos puntas cuentan desde que la entidad nace.
   Reloj propio **10 / 10 / 28 t**: sube medio segundo, pega en el tick 10 y se hunde en los ultimos
   seis. Se guarda en NBT la edad, el dano, el tono y si ya pego; **un zarcillo cargado ya golpeado
   se descarta** (volver a brotarlo seria un segundo golpe gratis y sin aviso).
2. **El ataque.** Sale de la **posicion vieja** (8 t), camina en pasos de 1,45 bloque hasta 14
   zarcillos (hasta **20 bloques** de alcance, contra 12 de los colmillos viejos) y **zigzaguea**
   con `sin(index * 1,35) * 0,55` de offset lateral. Cada zarcillo nace sobre el heightmap; si el
   suelo se va mas de seis bloques, se saltea y el hueco queda como parte de la lectura.
3. **Se salta.** El veredicto es **los pies**: por encima de `JUMP_CLEAR` (0,85) el golpe no
   existe. **Lentitud II 40 t** (dos segundos) al que la come, que es lo que convierte la linea en
   una trampa en vez de un roce. El dano sale como `mobAttack` del Warden: la guardia y el escudo
   lo comen y el parry lo devuelve. `WardenStore.infested` deja afuera a los infestados.
4. **Sonido de dos capas y con pitch.** El aviso suma `SCULK_CLICKING` grave y
   `WARDEN_TENDRIL_CLICKS`; el brote dispara `SCULK_BLOCK_CHARGE`; y cada zarcillo suena con su
   propio tono (`0,70 + 0,035` por paso): catorce brotes en el mismo tick arman **un arpegio** en
   vez de un golpe unico.
5. **Modelo y registro.** El export de Blockbench paso a `SculkTendrilModel`
   (`HierarchicalModel`, dos planos cruzados y un tallo, textura 64x64) y `SculkTendrilRenderer`. El
   brote se dibuja **moviendo el pivote del tallo**, no escalando, y el renderer llama
   `root().render(...)` porque `renderToBuffer` cambia de firma entre patas. Son **dos registros**:
   `RegisterLayerDefinitions` (la capa) y `RegisterRenderers` (el renderer); olvidarse del primero
   no es un cubo violeta, es un cliente que revienta al hornear.
6. **Config.** `wardenClawDamage` pasa a **`wardenTendrilDamage`** (6,0): el campo del tuning se
   renombro a `tendrilDamage`. La clave vieja ya no la leia nadie desde que la garra es un salto, y
   una clave que nadie lee es la forma exacta de un bug.
7. **Tests.** `WardenTendrilsWiringTest` (entidad en las dos patas, lentitud II, veredicto por los
   pies, zigzag, las dos capas de sonido, el registro del tipo y de la capa, y el alcance de 20
   bloques) y tres filas nuevas en `WardenAttackTimingTest` para la ventana de los zarcillos.
   **1742 tests verdes**, las dos patas compilan. Falta el playtest: que la pared se lea, que el
   salto la esquive y que el arpegio no sature.

---

## 17. Fase 4: el grito de la horda y el agotamiento (2026-12-10)

1. **Un clip de un segundo y otro de cinco.** `warden/horde_call` (se yergue, abre los brazos y
   grita) cubre los 20 t del aviso; `warden/exhausted` (se dobla hacia adelante, la cabeza baja y
   respira) cubre la ventana de castigo. Los dos van por la libreria de animaciones, sin tocar el
   modelo de vanilla.
2. **El Warden se planta para gritar.** En el aviso se corta la navegacion y se le aplica lentitud
   VII durante la telegrafia: si caminara mientras grita, el aviso y la ventana de castigo se
   mudarian de lugar.
3. **El grito muerde a los de al lado y ciega a los de cerca.** `wardenHordeDamage` (8) en un radio
   de 5 bloques, con **lentitud VII + confusion 2 s** al que lo come (la guardia y el parry lo
   frenan: el golpe no aturde). La **ceguera pasa aca** desde el eco: oscuridad 24 bloques, ceguera
   60 t y dos latidos falsos. Y **trae mas carne**: 6 intentos de invocacion y el tope de infestados
   sube de 6 a 8.
4. **Reloj honesto.** `HORDE_CALL` queda en **20 / 0 / 0**: el aviso es el grito entero y el castigo
   no es un tramo de la tabla sino el **agotamiento** (`wardenHordeExhaustTicks`, 100 t = 5 s), que
   es el mismo estado "expuesto" que deja la fatiga: no ataca, no contraataca y la lentitud VII lo
   clava donde grito. El motor lo engancha al disparar, corta el reloj del ataque ahi mismo y lo
   registra en el log.
5. **Tests.** `WardenHordeWiringTest` (inmovil, shrieker grave, aturdimiento, la ceguera en la
   horda, el clip y el agotamiento cableado) y la fila nueva de `WardenAttackTimingTest`.
   **1744 tests verdes.** Falta el playtest del grito y de la ventana de agotamiento.

---

## 18. Fase 5: la embestida que pasa por encima (2026-12-10)

1. **Giro con tope, no teledirigido.** La direccion se corrige **6 grados por tick** hacia el punto
   viejo (`WardenAim.steer`, puro y con test): se gana el costado cortando a noventa, como el resto
   del kit.
2. **Rompe lo que tiene adelante.** A la altura del cuerpo y a dos distancias, con el filtro que ya
   existe en el juego: `getDestroySpeed >= 0` y resistencia a la explosion `<= 50` (adoquin y hierro
   caen; obsidiana y bedrock quedan). **Respeta `mobGriefing`**: con la regla apagada no rompe nada.
3. **No frena por nadie.** Antes cortaba el ataque con el primer cuerpo; ahora pasa a todos --
   infestados incluidos -- sin resetear la invulnerabilidad (los frames de gracia de vanilla son lo
   que evita cobrar veinte veces al mismo). El lanzamiento va en la direccion de la carrera.
4. **Mucho menos dano y mucha mas fatiga.** `wardenChargeDamage` baja de 11 a **6**, y al terminar
   el tramo el jefe queda **expuesto** `wardenExposedTicks` (3,5 s) con el clip de agotamiento. El
   camino viejo ("choca contra la pared -> expuesto") se fue: con el ariete ya no hay pared que lo
   pare, y la contra paso a ser la carrera entera.
5. **Tests.** `WardenChargeWiringTest` (giro, ariete, filtro de dureza, `mobGriefing`, a todos, sin
   frames reseteados, clip y agotamiento) y siete filas nuevas en `WardenAimTest` para `steer`.
   **1753 tests verdes.** Falta el playtest: que la silueta se lea, que la correccion se pueda ganar
   y que romper bloques no se sienta arbitrario.

---

## 19. Fase 6: el eco se convierte en vomito (2026-12-10)

1. **`BLINDING_ECHO` -> `SCULK_VOMIT`.** Mismo ordinal en la tabla (el aviso por payload no cambia),
   reloj nuevo **20 / 10 / 20**, ventana **4..24** bloques (a quemarropa no hay vuelo que esquivar) y
   6 t de punteria vieja.
2. **Se detiene a cargar.** El aviso corta la navegacion, aplica lentitud VII y manda el clip
   `warden/vomit` (se hecha atras y escupe).
3. **El gob** (`SculkGob`, entidad propia en las dos patas por `defineSynchedData`): un cubo de
   pixeles con **ocho pegotes** alrededor, modelo por codigo (`SculkGobModel`, 64x64, la textura del
   zarcillo), que gira en la pose del renderer. **El arco esta resuelto**: `spit` divide la distancia
   por `FLIGHT_TICKS` (14) y suma media gravedad por tick al eje vertical, asi que cae en el punto
   apuntado. Choca contra el primer colisionador o el primer cuerpo (nada del Warden, nada infestado)
   y se descarta a los 80 t.
4. **Lo que deja.** **Veneno II 3 s en 3 bloques** (`POISON_TICKS` 60, amplificador 1), el dano del
   zarcillo (`tendrilDamage`) a cada uno del area y **siete zarcillos caoticos** al azar dentro de
   4,5 bloques, cada uno con su tono. Es la misma pared de la fase 3, puesta donde cayo el vomito.
5. **Tests.** `WardenVomitWiringTest` (el eco fuera, el clip, el arco con gravedad, veneno II en
   area, el caos, el tipo y las dos capas de registro en las dos patas) y `WardenRulesTest`
   actualizado: a quemarropa quedan **tres** ataques, porque el vomito ahora pide vuelo.
   **1755 tests verdes.** Falta el playtest: la lectura del aviso, el arco del gob y que el charco de
   zarcillos no tape la salida.

---

## 20. Sonorizacion del kit (2026-12-10)

Cada tramo de cada habilidad suena. **Dos sonidos custom del mod estaban sin usar en el jefe**
(`cortescombat:warden_guante_charge` y `cortescombat:sonic_beam`, que solo sonaban en el guantelete
del Guardian) y ahora los usa la lanza sonica; el resto es vanilla, elegido por lo que dice cada
sonido y no por lo que habia a mano.

| Habilidad | Inicio / aviso | Carga | Disparo | Impacto / cuerpo |
|---|---|---|---|---|
| Lanza sonica | `WARDEN_SONIC_CHARGE` + custom `warden_guante_charge` | (es el aviso, 2 s) | `WARDEN_SONIC_BOOM` + custom `sonic_beam` | — (controla, no dana) |
| Garra salto | `WARDEN_ANGRY` + clip | — | `PLAYER_ATTACK_SWEEP` grave (el aire) | `WARDEN_ATTACK_IMPACT` + temblor |
| Zarcillos | `SCULK_CLICKING` + `WARDEN_TENDRIL_CLICKS` | — | `SCULK_BLOCK_CHARGE` + `SCULK_CATALYST_BLOOM` por brote | `SCULK_VEIN_BREAK` por zarcillo |
| Pisoton | `WARDEN_STEP` grave | `SCULK_BLOCK_CHARGE` **subiendo de tono** en cada refresco del aviso | `WARDEN_ATTACK_IMPACT` + `WARDEN_STEP` + temblor | `WARDEN_STEP` en el frente de la ola, cada 3 t |
| Horda | `SCULK_SHRIEKER_SHRIEK` grave + `WARDEN_ROAR` | — | los mismos + `WARDEN_STEP` (el pisotón) + latidos falsos | `SCULK_CATALYST_BLOOM` de cada infestado que sale |
| Embestida | `WARDEN_AGITATED` + `WARDEN_STEP` | — | **pisadas** `WARDEN_STEP` cada 4 t + el sonido del bloque al romperlo | `WARDEN_ATTACK_IMPACT` + temblor por cuerpo |
| Vomito | `SCULK_BLOCK_CHARGE` + `WARDEN_SNIFF` | (es el aviso) | `WARDEN_AGITATED` + `WARDEN_HURT` bajo (la arcada) | vuelo `SCULK_CLICKING` cada 4 t; impacto `SCULK_CATALYST_BLOOM` + `SCULK_BLOCK_BREAK` |
| Agotamiento (grito / embestida) | `WARDEN_LISTENING` grave + clip | — | — | — |

- **El dano al jugador lo pone vanilla**: cada `hurt` dispara el sonido de dano del cuerpo que lo
  come (`entity.player.hurt` para el jugador, el suyo para cada mob). Inventar uno propio seria
  tapar el unico sonido que el jugador ya sabe leer.
- **Lo que rompe la embestida suena solo**: `destroyBlock` manda el evento de rotura del bloque, que
  es el sonido correcto del material. Agregar uno nuestro encima seria doble.
- **La garra que no engancha tambien suena**: el aterrizaje siempre paga `WARDEN_ATTACK_IMPACT` y el
  temblor, aunque el jugador se haya corrido; el despegue, el aire del barrido.
- **El gob no vuela mudo**: chasquido de sculk cada cuatro ticks, y el impacto tiene sus dos capas
  (catalizador + rotura de bloque).
- **Guard.** `WardenSoundWiringTest` (14 casos): la firma de cada ataque en el aviso y en el
  disparo, los dos custom, los tramos que no son el golpe (carga del pisoton, frente de la ola,
  pisadas, aire del salto) y el sonido del zarcillo y del gob en las dos patas. No puede juzgar
  volumen ni mezcla: eso es oido. **1769 tests verdes**, las dos patas compilan.

---

## 21. El playtest de la fase 2: la excavacion, la apertura y los sensores (2026-12-10)

Tres cosas se rompieron en el primer playtest real de la fase 2, y las tres eran de diseno y no de
codigo: el jefe se metia en la tierra al empezar la pelea y pegaba desde el piso, la fase 2 no
tenia ceremonia, y los sensores de sculk no servian ni de cantidad ni de informacion.

### 21.1 La excavacion solo cuando no hay otra

El bug, en el log: `fase 2: el aggro llego al tope` a las 12:55:12 y `el objetivo no se alcanza:
excava hacia 12 bloques` a las 12:55:14. **Dos segundos exactos** -- el `WARMUP_TICKS` de la version
anterior -- y el jefe salio del piso pegado al jugador, que lo leyo como "me ataco desde la tierra".

- `WARMUP_TICKS` 40 -> **80** (cuatro segundos de no moverse).
- `MIN_BLOCKS` 3 -> **8**: a menos de ocho bloques el teletransporte no resuelve nada, solo roba el
  golpe basico.
- **`shouldStart` pide ademas `!lineOfSight` (o estar fuera de `wardenEngageMax`).** Si lo ve,
  camina o salta; excavar es para lo que la navegacion no resuelve, no para acortar doce bloques al
  aire libre. La torre de tres bloques sigue siendo excavable: la vista no alcanza pero la
  distancia pasa el techo de enganche.
- **Gracia de apertura, `OPENING_GRACE_TICKS` 100** (cinco segundos), cobrada en el enfriamiento de
  la excavacion que planta la transicion de fase: un reloj mas de los cuatro que ya viajan en
  `WardenPhase.Dig`, sin campo nuevo.
- **Recuperacion al salir, `EMERGE_RECOVERY_TICKS` 20** (un segundo): el reloj del ataque arranca en
  la recuperacion, asi que la primera habilidad no es elegible hasta que el cuerpo entero esta
  afuera y parado.
- **Y el resto de los ataques piden suelo firme** (`warden.onGround()`): el golpe basico y la
  eleccion de habilidad no salen en el aire ni saliendo de un bloque.

### 21.2 La apertura de la fase 2 (`WardenAwaken`)

La fase 2 empezaba con un rugido de vanilla a pitch 1.0 y el jefe ya eligiendo ataque. Ahora:

| Capa | Que es |
|---|---|
| Oido | `WARDEN_ROAR` a **0,55** (el tono mas grave del kit) + `WARDEN_ANGRY` a 0,75 encima |
| Cuerpo | `Shake.around(..., ShakeKind.EXPLOSION)`: 5 grados, 14 ticks, 40 bloques de alcance |
| Vista | clip `warden/awaken` (2 s): el rugido de la horda pero mas agresivo, y **no vuelve a neutral**: termina en un envion hacia adelante |
| Tiempo | **1 segundo de quietud** (`HOLD_TICKS` 20) plantado y mirando al jugador: no elige ataque, no golpea, no excava, no camina |

La quietud se guarda como **tick del mundo hasta el que dura** (`WardenStore.holdUntil`), igual que
el enfriamiento de las habilidades: cero es "no hay quietud" y no se desincroniza al guardar el
chunk. La vuelta al escondite la limpia, o un jefe que se rinde a mitad del rugido se iria plantado.

### 21.3 Los sensores: la red del jefe

- **Se siembran alrededor del Warden** (2 a 7 bloques), no del jugador: son su red, no una trampa
  repartida por el mapa.
- **Tope de 4** en 12 bloques (`SENSOR_CAP`), y `seedSensor` no planta si ya los hay. El tope es lo
  que separa una red de una plaga: sin el, cada siembra sumaba uno para siempre.
- **Intervalo 300-500 -> 900-1500 ticks** (45 a 75 s) en las dos patas y en `WardenTuning.DESIGN`.
- **Y ahora sirven de algo.** `scanSensors` devuelve un `Cue` (cuantos y **donde**), no un entero:
  el sensor sigue alimentando el medidor de **mobs** (darle aggro de jugador volveria al bug de
  "aggro sin oido": el jefe camina sobre su propia red), pero ademas **deja el bloque como punto al
  que el Warden camina y mira**, y sostiene la gracia de presencia **solo si hay un jugador al lado
  del sensor** -- ahi el ruido es suyo. Un sensor de vanilla ya emite la vibracion: lo que faltaba
  era que el motor la leyera como posicion.

### 21.4 Tests

- `WardenAwakenWiringTest` (3): la ventana de quietud exacta (`WardenAwaken.holding` puro), las
  cuatro capas de la apertura con su id de clip y su registro, y la regla de suelo (vista, gracia,
  recuperacion, `onGround`).
- `WardenSensorWiringTest` (3): la red es del jefe, hay tope, el `Cue` da posicion y el respaldo puro
  coincide con las dos patas.
- `WardenMindWiringTest`: la tabla de `shouldStart` ahora incluye la vista y la ventana de enganche.
- **1781 tests verdes**, las dos patas compilan.

**Falta el playtest**: que la excavacion ya no salga al abrir, que la apertura se lea (gruñido, temblor,
envion), y que los sensores del jefe se noten sin llenar el piso.

---

## 22. Segunda vuelta del playtest: velocidad, excavacion-mecanica y avisos (2026-12-10)

El primer playtest de la fase 2 dejo cuatro problemas de diseno. Ninguno era un crash: los cuatro
eran ataques que no se podian leer, y por eso se arreglan con numeros y con puertas medibles.

### 22.1 El jefe corre mas que vos

`wardenSpeed` (0,20 por defecto; vanilla 0,30) se aplica al atributo `MOVEMENT_SPEED` en
`onJoin` y se **migra** al cargar un Warden del disco, porque la velocidad viaja en el NBT y un
mundo viejo se quedaba con el jefe rapido. El jefe tiene que ser mas lento que el jugador: la
distancia se crea caminando, y la cierra la excavacion, que se ve venir.

### 22.2 La excavacion es una mecanica con contra

- **`DIG_UNDERGROUND`** (`WardenPhase`): el viaje de 16 ticks. Mientras dura, el Warden esta
  **invisible e invulnerable** (`setUnderground`), no elige ataques y no se lo puede pegar. La ida
  (`DIG_SINKING`) y la vuelta (`DIG_EMERGING`) siguen siendo vulnerables: son la ventana del
  jugador.
- **Se ve y se oye.** `digDebris` manda `ParticleTypes.BLOCK` con el bloque de abajo (tierra de
  verdad, no chispas) durante la ida, el viaje y la salida, y el viaje suena a
  `SCULK_BLOCK_BREAK` cada cuatro ticks.
- **Enfriamiento corto si el jugador es inalcanzable.**
  `WardenDig.cooldownWhenUnreachable` baja el enfriamiento a `QUICK_COOLDOWN_TICKS` (5 s) cuando el
  jefe ya lleva el `WARMUP` atascado: si no puede llegar ni pegar, esperar 18 s es un jefe apagado.
- **Salvavidas.** Un Warden cargado del disco que no esta excavando se restaura
  (`migrateHealth`): `invisible`/`invulnerable` viajan en el NBT y un chunk guardado a mitad del
  viaje lo dejaria escondido para siempre. `clearBoss` tambien lo saca de la tierra.

### 22.3 Toda habilidad se avisa: el jefe no camina mientras carga

`plantFor(warden, ticks, slowness)` frena la navegacion y aplica lentitud. Lo usan **la garra, la
lanza y los zarcillos**: los tres avisos estaban dibujados sobre una silueta quieta y el jefe los
rompia andando.

- **Garra:** el aviso sube de 14 a 18 ticks y **el salto mide la distancia**
  (`reach / LEAP_FULL_BLOCKS`, entre `LEAP_MIN_SCALE` y `LEAP_MAX_SCALE`). Antes era un impulso fijo:
  con el jugador encima pasaba de largo y a cinco bloques se quedaba corto.
- **Lanza sonica:** `aimLagTicks` 10 -> 3 y, sobre todo, **la linea se congela al empezar el aviso**
  (`WardenStore.setAim`) y se **dibuja** (`drawPreview`, `SCULK_SOUL` disperso). Antes el disparo
  apuntaba a la posicion de medio segundo atras: un jugador caminando dejaba el haz 2,16 bloques
  detras y **el control mental no enganchaba nunca** (en el log del playtest, 8 lanzamientos y cero
  lineas de `control mental`). Ahora se ve la linea, el que se queda la come, y el que se corre no.
- **Veredicto con motivo:** un rechazo del haz escribe en DEBUG cual de las seis condiciones fallo
  ("sin linea de vision", "la linea no lo cruza", ...). Y `beamHits` pasa de `AABB.clip` a la
  **distancia del segmento a la caja** (`closestOnSegment` + `distanceToSqr`): el clip depende de
  que el rayo entre por una cara y el extremo del haz cae DENTRO del cuerpo, que es el caso normal.
- **Animaciones nuevas:** `warden/sonic_lance` (3 s: carga al pecho y lo suelta) y `warden/tendrils`
  (2,5 s: las manos al piso). Con `warden/awaken`, el kit ya no tiene ningun ataque con reloj largo
  y cuerpo mudo.

### 22.4 Los zarcillos, en fila como los colmillos del evoker

- El disparo ya no brota catorce de una: `tendrilsTick` saca **uno cada `TENDRIL_STAGGER` (2) ticks**
  del tramo activo, en orden, desde el jefe hacia el punto congelado. La tabla paso a **20 / 30 / 20**
  para que la fila entre en la ventana activa.
- **Cada brote avisa antes de salir:** `WARMUP` 8 ticks de tierra moviendose
  (`BlockParticleOption`) y `SCULK_CLICKING` cada cuatro ticks con el tono de su indice (el arpegio),
  y despues `GROW_TICKS` 4 para salir de golpe. Antes crecia desde el tick cero (se veia crecer medio
  segundo) y no avisaba nada.
- **El jefe no se mueve:** `plantFor` + `getNavigation().stop()` en cada tick del tramo activo. Un
  ataque que te sigue mientras brota no se puede esquivar.

### 22.5 Tests

- `WardenDigUndergroundTest` (3): el enfriamiento corto por inalcanzable, el viaje
  escondido/invulnerable con polvo y ruido, el salvavidas del NBT y la velocidad por config.
- `WardenTelegraphWiringTest` (4): las tres habilidades que se plantan y su clip, el salto escalado,
  los zarcillos en fila con aviso propio (en las dos patas) y la lanza con linea congelada,
  `drawPreview` y el motivo del rechazo.
- `WardenAttackTimingTest` y `WardenTendrilsWiringTest` actualizados a los relojes nuevos.
- **1793 tests verdes**, las dos patas compilan.

**Falta el playtest**: que el jefe deje de alcanzarte caminando, que el viaje bajo tierra se lea
(polvo + ruido + el segundo de ventaja), que la linea de la lanza se vea y el control mental enganche,
que la garra no pase de largo, y que la fila de zarcillos se pueda correr al costado.

---

## 23. Tercera vuelta: el aggro se lee por el corazon y se va cuando te vas (2026-12-10)

Tres sintomas del mismo problema: **la fase 1 no tenia lectura**. El jugador no sabia cuanto aggro
habia, el jefe parecia correr cuando en realidad caminaba hacia su punto de interes, y el medidor no
bajaba nunca aunque el jugador se fuera.

### 23.1 El aggro baja: la presencia lejana ya no sostiene la gracia

- **El bug era el radio.** `sampleTypedAggro` refrescaba la gracia (`playerCalm`, 30 s) con el
  jugador a **cualquier distancia dentro de `wardenAggroRange` (50 bloques)**: en una pelea normal
  el jugador siempre esta a menos de cincuenta, asi que la gracia no expiraba nunca y el medidor
  nunca sangraba. Con `wardenAggroPress` (**12 bloques**, clave nueva), la gracia solo se refresca
  si el jugador **esta encima** o **hace ruido** (dentro de `wardenHearing`): irse caminando ahora
  calma al jefe.
- **El sangrado es dos veces mas rapido**: `DECAY_INTERVAL` de 10 a **5** ticks (un punto cada
  cuarto de segundo, 100 de aggro en 25 s una vez vencida la gracia). *La §24 lo vuelve a 10: aquel
  ritmo era demasiado rapido y, con la gracia en 15 s, demasiado tarde.*
- **La gracia baja de 30 s a 15 s** (`wardenAggroCalmTicks` 300). *La §24 la deja en 3 s.* El `evade`
  de 2 minutos sigue
  siendo el tope duro para el que merodea sin comprometerse.

### 23.2 El corazon es el medidor: mas aggro, mas rapido late

- **De donde sale el dato.** El cliente no tiene el aggro (es NBT de servidor) y la furia vanilla
  esta apagada en el escondite (`WardenBehaviorMixin`), asi que el corazon de vanilla late siempre
  al minimo. Nuevo `WardenAggroPayload` (`entityId`, `aggro`) mandado **una vez por muestreo** a los
  que trackean al Warden, y `WardenAggroPayload.VANILLA` (`-1`) cuando la pelea de jefe empieza:
  ahi el reloj vuelve al de vanilla, que si tiene furia de verdad.
- **El ritmo.** `WardenHeartbeatClient` interpola de **64 ticks** (3,2 s, casi el doble del mas
  lento de vanilla, 40) con aggro cero a **14 ticks** con el medidor al tope. Sin dato devuelve la
  cuenta de vanilla copiada (`40 - floor(clamp(anger/80)*(30))`), asi que **rework apagado late
  exactamente como siempre**.
- **La intervencion es una llamada.** `WardenHeartbeatMixin` redirige
  `Warden#getHeartBeatDelay()` dentro de `Warden#tick`: cambia el intervalo y deja intactos sonido,
  volumen, tono y la animacion del pecho. No hay evento para ese reloj, de ahi el mixin.
  `require = 0` y `noteApplied()` deja una linea en el log la primera vez que engancha, para que un
  choque con otro mod sea una busqueda y no un silencio.

### 23.3 El jefe deja de alcanzarte caminando

- **`wardenSpeed` 0,20 -> 0,16.** El playtest anterior todavia sentia al jefe llegandole; a 0,16 el
  jefe camina claramente por debajo del jugador y la distancia se crea caminando.
- **Se fue la unica carrera del escondite**: el paseo hacia un sensor disparado iba a `1.1` sobre el
  atributo (el tramo donde el jefe aceleraba) y ahora va a `0.9`, como el punto de interes.

### 23.4 Tests

- `WardenAggroWiringTest` (+2): el aggro sangra fuera del radio de presion (sin `playerNear`, con
  `DECAY_INTERVAL = 5`) y el latido esta cableado en las dos patas (payload, handler, mixin en la
  config, tick del cliente, aviso al empezar a trackear y la clave `wardenAggroPress`).
- `ServerSettingsWiringTest`: el payload del aggro es el **ultimo** de la lista del canal de 1.20.1.
- **1795 tests verdes**, las dos patas compilan. El refmap de 1.20.1 mapea
  `getHeartBeatDelay -> m_219452_` (verificado sobre el jar, no sobre el build incremental).

**Falta el playtest**: que el latido se oiga mas lento que el de vanilla a aggro cero y se acelere
cuando el jefe te registra, que caminar lejos lo calme, que el jefe ya no te alcance caminando, y que
la linea `[warden] el latido lee el aggro del rework (mixin del corazon aplicado)` aparezca en el log.

---

## 24. Cuarta vuelta: dos velocidades, el techo, y el haz como el de vanilla (2026-12-10)

### 24.1 Dos velocidades por fase, las dos por debajo del jugador

- `wardenSpeed` **0,192** (escondite, +20 % sobre el 0,16 anterior) y `wardenBossSpeed` **0,208**
  (pelea, +30 %). Clave nueva, y `applySpeed` la aplica en los **cuatro** momentos en que la fase
  puede cambiar: spawn, carga del disco, apertura de la fase 2 y boss-clear. Sin eso el atributo se
  quedaba con el numero de la fase anterior (un jefe calmado corriendo a velocidad de pelea).
- Se fue la unica carrera que quedaba: el paseo hacia un sensor bajo de 1.1 a 0.9.

### 24.2 El aggro empieza a bajar a los 3 s, y un golpe abre la pelea

- **Gracia 3 s** (`wardenAggroCalmTicks` 60) y **sangrado lento** (`DECAY_INTERVAL` 10: un punto cada
  medio segundo). La lectura es un latido que se va frenando durante casi un minuto, no un numero que
  desaparece: antes tardaba 15 s en EMPEZAR y 25 mas en irse.
- **El ruido sube mas** (`wardenAggroPerNoise` 3): caminar y correr son la misma amenaza, y quien se
  mueve cerca llega a la pelea en la mitad del tiempo.
- **El dano DEL JUGADOR lleva el aggro al tope**: al tick siguiente `tickHiding` ve el 100 y abre la
  fase 2. Una caida, el fuego o un mob **no** abren la pelea: el jefe enojandose solo es una derrota
  que el jugador no causo. (`playerCaused` es `getSource().getEntity() instanceof Player`, asi que un
  flechazo del jugador cuenta y el de un esqueleto no.)

### 24.2bis Lo que el Warden oye: el cuerpo del jugador, y nada mas

- **El swing dejo de ser ruido.** `player.swinging` se prende al atacar pero tambien al **lanzar** una
  bola de nieve, un huevo o una perla: con eso, tirar objetos delataba al jugador. El medidor de
  jugador ahora lee **pasos y sprint** (`isNoisy`), y el golpe que aterriza tiene su propia puerta (el
  dano).
- **Los sonidos de entidades y objetos alimentan el medidor de MOBS, no el del jugador.** Un sensor de
  sculk disparado sigue sumando `aggroPerSensorBreak` al de mobs y el jefe camina a mirar el ruido:
  eso es exactamente un **senuelo**. Y ya no sostiene la gracia del jugador (`playerAtCue` se fue):
  tirar una piedra al lado de un sensor no mantiene tu aggro vivo.

### 24.3 Los zarcillos: picos del piso, sacudida y una correccion sutil

- **El eje del modelo estaba al reves.** El zarcillo se dibuja con un `EntityRenderer` crudo, que
  **no** pasa por el `scale(-1, -1, 1)` de `LivingEntityRenderer`: la Y del modelo va directa al
  mundo, asi que **arriba es positivo**. Con la convencion de los modelos vivientes (pies en 24) el
  pico salia invertido y flotando dos bloques: base ancha arriba y punta abajo. Ahora la base esta en
  `y = 0`, la punta en 17 y se esconde con Y **negativa** (`-(1 - grow) * HEIGHT`).
- **Tres tramos que se angostan hacia arriba** (base 4x4, cuerpo 3x3, punta 2x2), sin cajas que bajen
  hasta los pies ni planos de ancho cero. `setupAnim` le agrega **dos senos chicos de sacudida**
  (~3,5 grados) multiplicados por el crecimiento, asi que el aviso es una piedra quieta y el brote
  arranca vibrando. **Y es un 30 % mas grande** (`pose.scale(1.3)` en el renderer, que escala desde
  los pies y no lo despega del piso).
- **Ya no brotaban en el aire.** El piso se buscaba con `getHeightmapPos`, o sea "el bloque mas alto
  de la columna": bajo una losa o un arbol eso es el techo y el brote salia flotando. Ahora
  `tendrilFloor` busca hacia abajo **desde la altura del jefe** (3 arriba, 8 abajo) exigiendo suelo
  firme, hueco libre y cabeza libre: resuelve escalones y desniveles.
- **Se doblan hacia el jugador en tiempo real.** Cada brote sale en un tick distinto, asi que usar su
  posicion ACTUAL ya curva la linea; el peso es `TENDRIL_HOMING` aplicado por indice: los primeros
  salen por donde el aviso dijo, los ultimos corrigen parte del camino.

### 24.3bis La pared larga: treinta bloques, mas comun, mas rapida y con su propio golpe de salida

- **Mas comun.** Peso **5 cerca / 3 lejos** (antes 3/1) y enfriamiento **300 ticks** (antes 320): es
  el ataque que mas sale del kit. El techo global de enganche (`wardenEngageMax`) sube de **24 a 32**
  porque `fits` recorta contra el y con veinticuatro la pared de treinta bloques nunca se elegia a su
  alcance real; la lanza gana lo mismo (su `maxBlocks` era 40 y ahora se elige hasta 32). Las demas
  habilidades no se mueven: cada una tiene su propio techo por debajo.
- **Treinta bloques.** `maxBlocks` 20 -> **30** y `activeTicks` 34 para que la fila entera salga
  dentro del tramo.
- **Mas grandes, mas separados y mas numerosos (2026-12-11).** `SIZE` del render **1,3 -> 1,55**
  (+19 %); `TENDRIL_STEP` **1,5 -> 2,0** (mas aire entre picos); `TENDRIL_MAX` **20 -> 28** y
  `TENDRIL_OVERSHOOT` **6** bloques: el conteo es `ceil((distancia + 6) / paso)`, asi el muro
  **sigue creciendo detras del jugador** dos o tres picos en vez de terminar en sus pies. Antes, a
  diez bloques eran siete brotes y la linea se leia corta. `TENDRIL_ZIGZAG` **1,1 -> 1,25** para
  conservar la onda con el paso mas ancho.
- **Mas rapida.** `TENDRIL_STAGGER` 2 -> **1**: la pared cruza el campo en veinte ticks en vez de
  casi dos segundos. Sigue teniendo orden y arpegio: un brote por tick, cada uno con su sonido. Y
  cada pico emerge en `GROW_TICKS` **3** (antes 4).
- **Zigzag y homing.** `TENDRIL_HOMING` 0,5 -> **0,72**: los ultimos brotes corrigen casi del todo.
  Correrse al costado sigue siendo la contra, pero hay que correrse.
- **El golpe de salida es un sonido propio.** `weapons/sculk_tendril_emerge.ogg`, sintetizado con
  ffmpeg (ruido marron con tremolo de grano + un seno grave vibrante + una caida de tono, pasado por
  un soft clip): es grave, granoso y organico, no un chasquido de sculk. Suena en `rise()` sobre el
  `SCULK_CATALYST_BLOOM` de vanilla y con el tono del zarcillo, asi que la fila sube como el arpegio
  del aviso. Lo tocan las dos patas. (o_o)

### 24.4 La excavacion entiende el techo

- **El bug:** con el jugador arriba, el Warden **camina en circulos abajo**. Se mueve, la navegacion
  no termino y el contador de atascado se reiniciaba: nunca excavaba.
- **`WardenDig.VERTICAL_REACH` (1,5 bloques)**: un desnivel mayor que un escalon cuenta como "no
  llega". `blocked`, `nextStuck` y `shouldStart` reciben el hueco vertical, y la condicion de
  distancia (`> MIN_BLOCKS`, 8) **se salta** cuando hay desnivel: un jugador cuatro bloques arriba
  esta "cerca" en linea recta pero no se alcanza caminando.
- **Subir y bajar ya funcionaba** (`emergeAt` prueba el propio bloque y dos anillos con +-2 de
  altura), pero ahora el disparo ocurre: sale en el techo, en la loma o en el piso de abajo.

### 24.5 La lanza: particula de vanilla, cuarenta bloques y bloqueo 0,1 s antes

- **`ParticleTypes.SONIC_BOOM`** en la cinta y en el impacto. La particula propia del mod es el anillo
  del guantelete prestado; el haz del jefe tiene que reconocerse como el ataque de vanilla.
- **Alcance 40 bloques** (`WardenAttack.SONIC_LANCE.maxBlocks`, que es LECTURA y vive en la tabla).
  `wardenSonicRange` (20) queda solo para el guantelete del Guardian.
- **La linea del aviso SIGUE al jugador** y el veredicto se cierra **2 ticks (0,1 s) antes** del
  disparo (`aimLagTicks` 3 -> 2, y `sonicLance` recalcula el punto en el tick del fuego en vez de usar
  el congelado al empezar). Se puede salir en el ultimo decimo; quedarse quieto lo come.
- La cinta se dibuja cada **dos** bloques (40 de alcance x uno por bloque eran cuarenta emisores por
  tick de un SONIC_BOOM, que ya es grande).

### 24.6 El control mental: caricia y no latigazo

- **Camara**: `TURN_FAR/NEAR` 0,10/0,40 -> **0,045/0,16** por tick. La correccion corre a 20 Hz y la
  camara se dibuja a los frames del monitor: a 0,40 se veia a saltos ("jaggeado"). A 0,16 el mouse
  gana siempre.
- **Paseo**: `PULL_FAR/NEAR` 0,32/0,62 -> **0,55/0,95**. Con el tiron chico el jugador resistia
  caminando sin esfuerzo ("muy facil resistirse con el movimiento" en el playtest); ahora apretar
  atras deja un neto casi nulo y el cuerpo se va hacia el jefe. **La camara no se toco** (0,045/0,16
  estaba bien): lo que tiene que ganar es el paseo, no el mouse. El costado se sigue frenando a 0,7.
- El alcance del tiron sube a 40, el mismo del haz.

### 24.6bis El golpe basico y la ola

- **La maul ya no escupe SONIC_BEAM.** Ese anillo es el sello del rayo del pecho y verlo en un
  cuerpo a cuerpo hacia que el punetazo se leyera como otra cosa; ahora son `CRIT` (chispas de golpe)
  y el sonido de impacto se queda.
- **La ola del pisoton corre un 30 % mas rapido** (`STOMP_SPEED` 1,3 sobre el paso del frente): llega
  al borde en ~15 ticks en vez de 20 y el resto del tramo es cola. Se corta al llegar (`reachTicks`)
  para que la banda exterior no se cobre dos veces cuando el frente se clava en el radio.

### 24.6ter El grito: la esfera del area y mas salida

- **La esfera de particulas.** `hordeSphere` dibuja una cascara de `SCULK_SOUL` sobre una esfera de
  Fibonacci, aplastada un 28 % en vertical (una esfera perfecta se mete en la camara del que esta
  encima y se lee como un techo) mas un anillo en el piso. El radio arranca un 30 % mas ancho que el
  area y **se cierra sobre los cinco bloques reales** en el ultimo refresco del aviso: el grito es el
  unico ataque cuya area no se ve de otra forma (el pisoton tiene su anillo que se cierra, la lanza su
  linea).
- **Mas comun.** Peso 1/1 -> **2/2** y enfriamiento 400 -> **300 ticks**; el aviso sube de 20 a 24
  para que la esfera se lea.

### 24.6quater El ariete y la ola: mas dano, lentitud y mas vertical

- **La embestida pega un 40 % mas.** `wardenChargeDamage` 6,0 -> **8,4** en el default del codigo
  (y la config del playtest, que tenia el valor viejo de la fase 5, paso de 11,0 a **15,4**: el TOML
  siempre gana y hay que moverlo a mano). Sigue sin resetear la invulnerabilidad: cobra una vez por
  pasada.
- **Y deja lentitud II por tres segundos** (`MOVEMENT_SLOWDOWN` 60 t, amplificador 1) en cada cuerpo
  que cobra. El que sobrevive al ariete queda frenado justo cuando el jefe termina de pasar, que es
  la unica ventana de cuerpo a cuerpo que ese ataque deja.
- **La ola del pisoton cobra un 10 % mas** (`wardenStompDamage` 6,0 -> **6,6**) y **levanta mas en
  vertical**: el impulso de Y pasa de `0,4 * falloff` a `0,15 + 0,55 * falloff`. Antes el cuerpo se
  deslizaba hacia afuera y el pisotazo casi no se notaba; ahora en el centro sube el doble y hasta en
  el borde del radio hay un piso de 0,15.

### 24.6quinquies Los infestados: un verbo por cuerpo

- **El diagnostico.** Los seis cuerpos de `WardenHorde` recibian lo mismo en `tune()`: 8 de vida,
  Velocidad II y fuego. Eso dejaba al **murcielago** (sin meta de ataque en vanilla) como un blanco
  volador, al **pillager** saliendo **sin ballesta** (`EntityType.create` no corre `finalizeSpawn`, y
  sin ballesta no tiene *ninguna* meta de ataque), al **creeper** como un creeper con explosion que no
  rompe bloques y no lastima a los suyos (estrictamente mejor que el vanilla) y al **enderman** como
  una copia molesta. El zombi y el esqueleto estaban bien: son la infanteria.
- **La regla nueva: un verbo por infestado, y siempre con contra.** Todo vive en
  `WardenEngine.tickRole` (se llama desde `tickInfested`, que ya corre por infestado): no hay
  entidades nuevas ni metas de IA, porque las cinco son clases de vanilla y no se les puede tocar el
  `goalSelector` sin un mixin por mob.
- **Murcielago -> Ojo de Eco.** No pega: **encuentra**. Ronda a cuatro bloques del jugador y, si se
  aleja mas de ocho, vuelve con un puff de sculk (la **correa** es la justicia: un detector a treinta
  bloques no se puede matar ni leer). Con el jugador a ocho bloques y linea de vision, cada 80 ticks
  **pia**: shrieker grave, **Glowing 5 s**, aggro al jefe y objetivo a los infestados cercanos. La
  vista es corta a proposito: esconderse detras de algo lo deja ciego. **4 de vida.**
- **Puerco -> Chismoso de la fase 1.** En vez del enderman en el escondite (`TYPES_HIDING`). No pega:
  **delata**. Te persigue y ronca (`PIG_AMBIENT` grave): a menos de 12 bloques cada 2 s suma aggro, a
  menos de 4 **acelera a un ronquido cada 8 ticks** (+1 de aggro). Lento a proposito (sin Velocidad
  II): su trabajo es alcanzarte y quedarse al lado. Se mata en dos golpes. **8 de vida.**
- **Pillager -> Ballestero de Enjambre.** Sale **armado** (`Items.CROSSBOW` en `tune`, tambien para
  los convertidos) y **vive a tres bloques**: si te acercas mas de 2,5 lo empuja un
  `setDeltaMovement` de 0,18 (la meta de vanilla le frena la navegacion en rango, asi que lo unico
  que queda es moverlo a mano y despacio). **10 de vida y sin Velocidad II**: su contra es la recarga
  y alcanzarlo, no la punteria.
- **Creeper -> Crisalida.** Ya no persigue para explotar: **se enciende** a **siete bloques** y
  **sigue caminando detras de vos al 65 % de su velocidad** mientras carga `CRADLE_TICKS` (3 s) con un
  anillo que se cierra y revienta en un **pulso de piso** de **4,5 bloques** -- dano 3, empujon fuerte,
  **Oscuridad 8 s** y **2 sensores** sembrados con el tope de la red. `setSwellDir(-1)` todos los
  ticks: **la mecha de vanilla no existe**. Si estas en el aire, el pulso no te toca (misma contra que
  la ola del pisoton). No rompe nada y se va sin estallar. **Ya no se clava** (playtest del
  2026-12-11): una crisalida congelada se rodea y se mata, y el ataque no llega nunca; una que
  persigue lenta obliga a correr. El freno es **Slowness V** (sumada al Speed II del tune = 65 %) y
  se quita en el pulso.
- **Enderman -> Acarreador.** No te ataca: **mueve el enjambre**. Cada 100 ticks toma al infestado
  mas lejano (>10 bloques de vos, <20 de el) y lo deja a cinco bloques tuyos. **La contra es mirarlo**:
  `staredAt` respeta la regla de su bicho (cono de 30 grados + linea de vision) y el jugador que lo
  encara le corta el acarreo. **6 de vida.**
- **El reparto.** `TYPES_HIDING` (puerco, murcielago, zombi, esqueleto, creeper, pillager) y
  `TYPES_BOSS` (murcielago, zombi, esqueleto, creeper, pillager, enderman). La eleccion es **por
  situacion** (`preference`): si el jefe no te ve, primero el que te encuentra; si estas a mas de 12,
  el ballestero; si estas cerca, la infanteria. Y los **topes de rol** (`fitsCaps`): un murcielago, un
  enderman, dos a distancia. **La vida y la velocidad son por tipo** (`healthFor`/`speedFor`).

### 24.6sexies El Warden y los proyectiles, y el vomito que se puede leer

- **50 % de resistencia a proyectiles.** En `WardenEvents` con `LivingIncomingDamageEvent` (1.21.1) y
  `LivingHurtEvent` (1.20.1), **antes** de que el numero se aplique. El filtro es
  `getDirectEntity() instanceof Projectile`: flechas, pernos, tridente, pociones. **El arcabuz no
  entra**: pega con `playerAttack`, no es un proyectil para el juego, y es la unica respuesta a
  distancia sin castigo. Clave `wardenProjectileResistance` (0,5).
- **El vomito ahora se lee.** El aviso sube de 20 a **26 ticks** y el peso a **3/4** con enfriamiento
  **300** (mas comun). El jefe se **clava con `plantFor`** (freno + `WALK_TARGET` + lentitud VII) y
  cuatro ticks de mas: antes arrancaba apenas salia el gob.
- **Arco que corrige en vuelo.** `SculkGob` guarda el objetivo por UUID y cada tick mezcla su vector
  un **22 %** con el que haria falta para caer encima (`HOMING`): el arco se dobla para castigar al
  que se queda en la linea y deja salir al que se mueve al costado.
- **El aviso del lugar.** `vomitPreview` dibuja la **parabola** con `SculkGob.pathPoint` (la MISMA
  cuenta que el vuelo) y el **anillo del radio del veneno** en el piso, mas la carga que sube de tono.
  El impacto suma un temblor de explosion, un anillo de sculk del area real y mas particulas.
- **La arcada.** El clip pasa a **1,3 s** con dos enviones, un rebote y una canal de **POSICION** en el
  cuerpo (se hincha al aspirar, se hunde al echar el cuerpo): antes era una sola cabeza girando.

### 24.6septies La camada sin sculk, el brillo que se tine y el vomito con voz

- **El playtest del 2026-12-11 encontro la puerta que faltaba.** La pelea entera corrio sin una sola
  excepcion y el escupitajo salio dos veces con su aviso de 21 ticks, su temblor de disparo (1,6°) y
  su impacto (5,0° a los dos segundos). Pero **cero infestados**: `rise()` loguea
  `[warden] infestado: <tipo>` en DEBUG y esa linea no aparecio nunca. Los **doce** intentos
  (2 gritos × 6) murieron en `findSculkSpawn`, que exige un bloque de sculk en 10 bloques
  horizontales × ±2 verticales **alrededor del jefe**. La arena no tenia un solo bloque de sculk.
- **Dos puertas de terreno y una asimetria.** `SCULK_RADIUS = 10` (la guarida manda: donde hay
  hongo hay camara y terreno del jefe) y **`FALLBACK_RADIUS = 3`**: sin sculk la criatura sale
  **pegada al jefe**, a los pies, donde se ve nacer. A diez bloques aparecia a la espalda sin
  explicacion y se leia como un spawn de vanilla; a tres se entiende de donde viene, y el precio
  (se ve venir) lo paga el terreno, que tampoco tiene sensores ni red que la escondan.
- **`findFloorSpawn` pregunta lo que pregunta vanilla**: `isFaceSturdy(..., UP)` (una losa sostiene
  y no ocluye) y dos bloques de aire. Descarta la columna central, donde el aire lo ocupa el jefe.
- **Cada salida temprana deja su motivo en DEBUG**: horda llena, sin piso, sin cupo de rol y
  "camada sin sculk". El grito gasta seis intentos y un grito mudo sin explicacion es indistinguible
  de un ataque roto -- que es exactamente lo que costo esta vuelta.
- **El brillo ya no se apaga con el golpe.** `WardenEmissiveLayer` pide el overlay de dano y lo
  multiplica. Nuestro flash escribe un **frame negro de tres ticks** y un rojo fuerte despues, asi
  que al recibir un golpe el brillo de sculk desaparecia (y con el rojo, se tineba). Nuevo
  `WardenEmissiveLayerMixin`: un `@Redirect` de **una llamada** que devuelve **las filas tenues**
  (`DamageFlash.EMISSIVE_*`, alpha **0xC0**) -- **emisivo es luz propia: un golpe no la apaga, la
  visita**. Tres cuartos del brillo sobreviven y el cuarto restante es el color del flash; sin golpe,
  `NO_OVERLAY`. Aplica a las cinco capas (cuerpo tendril, manchas, corazon, bioluminiscencia).
- **La crisalida persigue.** El playtest la reporto como una torreta: se clavaba a seis bloques y se
  rodeaba. Ahora **se enciende a siete** y **camina detras del jugador al 65 %** (Slowness V sumada
  al Speed II del tune; se quita en el pulso), con el **pulso a 4,5 bloques** para perdonar que el
  cuerpo se mueva. `setNoAi(false)` queda como salvavidas de un creeper guardado con la version
  vieja. Guards: `WardenInfestedRolesWiringTest` mira el **cuerpo de `tickCradle`** (sin
  `setNoAi(true)` ni `getNavigation().stop()`, con el freno y su limpieza).
- **El vomito tiene voz propia y se ve.** Tres ogg nuevos, sintetizados con ffmpeg y normalizados a
  −1,5/−1/−1 dB de pico: **`sculk_spit`** (arcada: ruido marron con tremolo de grano + seno de 78 Hz
  con vibrato) a 2,0 en el disparo, **`sculk_gob_fly`** (cola de aire cada 8 ticks, con el tono
  variando) a 0,85 en el vuelo, y **`sculk_gob_impact`** (ruido + seno de 52 Hz + shriek de 620 Hz)
  a 2,0 en el impacto. El rugido de carga **salio del vomito**: era el de la embestida y decia
  "me enoje", no "esto sale de adentro".
- **El rastro de polvo.** `DustParticleOptions` con el verde azulado del sculk en cada tick y pegado
  al cuerpo, mas un estallido de 60 en el impacto: la nube de almas es difusa y se lee como
  resplandor, el polvo tiene tamano y color y se sigue con la mirada. La nube y el pop quedan
  espaciados por encima.
- **Peso 3/4.** El playtest lo vio **2 veces en 27 ataques** (7,4 %) contra los ~15 % que prometia la
  tabla: el ataque que mas se disfruta mirando era el que menos salia. Un escalon en cada peso lo
  deja arriba del 20 % sin pasar a los zarcillos (5/3), que siguen siendo el ataque comun.
- Guards: `WardenHordeFallbackTest` (los dos radios, las dos puertas, la columna del jefe y los
  cuatro motivos en DEBUG), `WardenEmissiveFlashTest` (el mixin en las dos patas, la fila tenue y el
  `NO_OVERLAY` solo sin golpe), `DamageFlashTest#theEmissiveRowsKeepMostOfTheGlow` (el alpha de las
  filas emisivas y el reloj), `WardenVomitWiringTest#theGobIsVisibleAndAudibleInFlight` (polvo,
  vuelo, impacto y la arcada) y las tres filas nuevas de `SoundWiringTest`.

**Falta el playtest** de esta vuelta: que la camada salga en una arena sin sculk y se vea nacer a
los pies del jefe, que el brillo **se tine sin apagarse** cuando el cuerpo flashea, que la crisalida
**te siga** mientras carga (y que el pulso de 4,5 te alcance si no te movés) y que el escupitajo se
oiga desde el aviso hasta el charco (y que el polvo se siga de noche).

### 24.6octies El jefe que se apaga: rafagas, rango y la rabia

- **El vomito ya no persigue y ahora es una rafaga.** La punteria baja de **6 ticks a 2** (0,1 s, lo
  mas cerca de los 0,08 pedidos con ticks enteros) y el gob **pierde la correccion en vuelo**:
  `SculkGob` va del pecho al punto congelado, punto. La rafaga sale del **tramo activo** (que existia
  y no se usaba): un gob en los ticks 0, 2, 4 y 6 del ataque, **cada uno con su propia punteria
  vieja**, asi que el que camina deja los charcos atras. La cantidad la decide
  `WardenRules#volleyCount`: **1 con la vida de entrada (0,33) y 4 con el jefe muerto**. La arcada,
  el sacudon y el cono de la boca suenan **una vez por rafaga**, no por gob.
- **La particula del area es `SCULK_CHARGE_POP`.** El anillo del charco (aviso e impacto) dejo de
  usar la nube de almas: el pop de carga marca el borde con mas claridad, y es la que el dueno eligio
  probando particulas a mano. El rastro del arco sigue con almas.
- **La hipnosis cobra.** Peso lejano **4 -> 2** (era el ataque mas frecuente a distancia) y, al
  enganchar, **3 de dano** (`wardenLanceDamage`) y **debilidad I por 5 s**. El dano va **antes** de
  `WardenMind.apply`, porque recibir dano suelta el control (`WardenEvents.onDamage`): cobrar despues
  lo habria cancelado en el mismo tick. Es la unica fuente de dano del kit que no escala con la rabia
  del tramo final.
- **Los zarcillos son una rafaga de paredes.** De **1 a 5** segun la vida (misma curva que el gob,
  pero con la vida de entrada de los zarcillos, 0,66), **una pared por tick** (la secuencia es el
  doble de rapida que la del vomito) y en **abanico de 7°** por pared: sin abanico, cinco copias de
  la misma linea se pisan. El **rango** de la pared crece con la vida baja hasta **+50 %**: se
  multiplica la distancia de la fila, no la separacion, asi que la pared pasa **1,5 veces mas alla**
  del jugador. Y el zarcillo crece un **25 %** (`SIZE` 1,55 -> **1,94**) con la separacion escalada
  de **2,0 a 2,5** para que no se lean pegados.
- **La embestida es la excepcion de la escalada.** Entra a los **dos tercios** en vez de los tres
  (era "demasiado rara") y su peso se multiplica por `0,35 + 1,15 * vida` en `WardenAttack#weightAt`:
  **mas comun con el jefe sano y menos con el moribundo**, al reves que el resto de la tabla, que no
  se mueve. Y es un **20 % mas lenta** (`CHARGE_SPEED` 1,15 -> **0,92**): a 1,15 cruzaba los ultimos
  metros antes de que el aviso terminara de leerse. El dano base queda en **9,0**
  (`wardenChargeDamage`), con la rabia del tramo final encima.
- **El trato de la vida.** Base **500 -> 625** (`wardenHealth`), y a cambio:
  **la velocidad cae con la vida** (`WardenRules#speedScale`, piso **75 %** a cero) y **el dano sube**
  (`WardenRules#damageScale`, techo **1,5x** a cero). Las dos curvas son puras, lineales y
  clampeadas; el dano pasa por **un solo helper** (`WardenAttacks#damage`) en las siete fuentes
  (garra del salto, golpe basico, zarcillos, gob, pisoton, grito y embestida), porque la primera
  que alguien agregue sin escalar seria el ataque con el que se farmea el ultimo tramo.
- Guards: `WardenScalingTest` (4 metodos: las dos curvas, la rafaga, el rango de la pared y la
  embestida con el selector medido en cien tiros), `WardenVomitWiringTest` (sin homing, rafaga
  cableada, punteria de 2), `WardenTendrilsWiringTest` (paredes/abanico/rango/tamano),
  `WardenTelegraphWiringTest` (el paso por pared) y `WardenMindWiringTest` (625).

**Falta el playtest** de esta vuelta: que la rafaga de gobs se vea como una secuencia y que caminar
la esquive, que la hipnosis duela poco pero deje el brazo flojo, que las cinco paredes de zarcillos
salgan en abanico y lleguen mas lejos con el jefe bajo, que la embestida sea mas frecuente al
principio y mas lenta, y que el ultimo 10 % sea **mas lento y mas peligroso** en vez de solo mas
largo.

### 24.6nonies El cuerpo a cuerpo sin fantasmas, la Trombosis y el escondite de vanilla

- **El golpe basico sube un 20 % y su alcance un 10 %**: `wardenMeleeDamage` 14 -> **16,8** y
  `MAUL_REACH` 3,0 -> **3,3**. Y se arregla el **golpe fantasma**: `MeleeAttack` de vanilla hace
  `swing()` ANTES de `doHurtTarget`, asi que cancelar solo el dano dejaba el brazo moviendose sin
  cobrar. Ahora `WardenNoVanillaMeleeMixin` tambien devuelve `false` en
  `isWithinMeleeAttackRange` durante la fase 2 (la conducta ni entra) y `maul` cobra **primero** y
  mueve el brazo **solo si el golpe entro**, con el evento 4 que arranca la animacion propia del
  Warden.
- **La fase 1 espera y sus chismosos pesan menos.** La camada (`wardenSummonMinTicks` /
  `wardenSummonMaxTicks`) pasa de **160..320** a **900..1800** ticks y la conversion de mobs de 20 a
  **100**. El murcielago y el cerdo aportan **un punto** (`CUE_AGGRO`) en vez del rumor entero (2):
  el cerdo ronca cada **20** ticks de cerca y cada **80** a menos de **8** bloques. El ruido del
  jugador sigue valiendo **3 por segundo**: la criatura delata, no reemplaza el oido.
- **La pelea que se cierra devuelve el cuerpo entero.** `clearBoss` ahora corta el clip de
  animacion (`EntityAnimations.stop`), borra `attackAnim`/`swingTime`, las memorias `LOOK_TARGET` y
  `WALK_TARGET`, el reloj del golpe y el `evade`, y manda el latido a cero. Ese era el "bugeado en
  la animacion de aggro" del playtest: la fase volvia a HIDING pero el cuerpo seguia en el ultimo
  gesto. Y **sin agregados a nadie** (`aggro` y `mobAggro` en cero, ningun jugador vivo en
  `aggroRange`) `tickHiding` **no toca nada**: el brain de vanilla vuelve a su actividad por
  defecto y el jefe se va a su aire, como el de siempre.
- **El grito alcanza menos**: `HORDE_STUN_RADIUS` 5 -> **4** (tambien la esfera del aviso, que lee
  el mismo numero).
- **El pisoton crece**: `STOMP_RADIUS` 10 -> **13** (+30 %, y el techo de `SEISMIC_STOMP` pasa a 13
  para que la ventana de enganche lo deje elegir) y el empujon vertical sube un 10 %
  (`0,165 + 0,605 * falloff`).
- **El vomito cobra UNA vez, y mas fuerte.** El impacto dejo de resetear `invulnerableTime` (la
  gracia de vanilla corta la rafaga de cuatro gobs) y los siete brotes del charco pasan a **dano
  cero**: son el dibujo, y `SculkTendril#strike` ni toca a nadie con `damage <= 0`. El unico golpe
  es `wardenVomitDamage` = **9,0**. El veneno II queda igual.
- **Los zarcillos dan Trombosis, no lentitud.** `TrombosisEffect` (doble pata: `applyEffectTick`
  boolean en 1.21.1, void + `isDurationEffectTick` en 1.20.1) cobra **1 de dano magico cada 10
  ticks** mientras el cuerpo **corre o esta en el aire** (`isSprinting`, velocidad > 0,25 b/t, o
  `!onGround` fuera del agua). Quieto no cobra. `SculkTendril.TROMBOSIS_TICKS` = **100** (5 s) y el
  sprite template quedo en `textures/mob_effect/trombosis.png` para pintarle encima.
- **La crisalida persigue de verdad y no revienta de mecha.** `CRADLE_TRIGGER` 7 -> **4** (se
  enciende cerca del jugador, no en el borde de la pelea) y `CRADLE_SLOW` V -> **II** (~98 % de su
  velocidad con el Speed II de infestado). Y **`CreeperSwellMixin`** cancela `setSwellDir(>0)` en un
  infestado: el tick del motor corre antes que la IA, `SwellGoal` reenciende la mecha y a veces
  explotaba como un creeper normal.
- Guards: `WardenHuntWiringTest` (16,8 / 3,3 / dano antes del swing / puerta de alcance),
  `WardenVomitWiringTest` (un golpe: sin reset de invulnerabilidad, brotes a cero, 9,0),
  `WardenTendrilsWiringTest` (Trombosis en las dos patas + sprite),
  `WardenInfestedRolesWiringTest` (CUE_AGGRO, ronquidos, 900..1800, crisalida 4/II/mecha) y
  `WardenAwakenWiringTest` (clearBoss devuelve el cuerpo y la fase 1 sin nadie es de vanilla).

**Falta el playtest** de esta vuelta: que el golpe basico ya no se vea sin pegar (ni de cerca ni
contra la guardia), que la fase 1 tarde en llenarse de carne y que el cerdo/murcielago no suban el
medidor como correr, que al alejarse el jefe **vuelva entero** a la fase 1 y se vaya solo, que el
grito y el pisoton tengan el alcance nuevo, que el vomito cobre una vez y duela mas, que la
Trombosis se entienda como "correr duele", y que la crisalida llegue corriendo y no explote sola.

### 24.6decies La excavacion reescrita: clips propios, brain apagado y retirada

- **El bug del "enterrado para siempre" era una animacion congelada.** `WARDEN_DIG` de vanilla dura
  5 s y su ultimo keyframe deja el cuerpo a **−40**; el `AnimationState` se clava en el ultimo frame,
  asi que al terminar la excavacion el modelo **no volvia a la superficie**, y `WARDEN_EMERGE`
  (6,68 s) se le sumaba encima. La entidad estaba ahi, atacando y dejandose pegar, con el cuerpo dos
  bloques abajo. Ahora la excavacion **no toca poses de vanilla**: usa clips propios
  `warden/sink` (1,5 s, cuerpo a −30) y `warden/rise` (1 s, de −30 a 0), con las piernas bajando por
  su cuenta porque son hermanas del cuerpo en el modelo.
- **Bajo tierra el brain se apaga.** `setUnderground` suma `setNoAi(true)` (y `false` al salir): la
  invisibilidad tapa el modelo, no las decisiones. `WardenBehaviorMixin` ahora devuelve vulnerable
  solo en la **ida y la vuelta** (`digging() && !underground()`); el viaje es intocable.
- **El tick de la excavacion ya no se puede saltear.** Vivía dentro de la rama "no hay ataque" y
  cualquier salida temprana (objetivo creativo/nulo) lo saltaba; ahora `tickBoss` lo tickea antes de
  resolver objetivo, ataque o quietud.
- **Spawn y retirada de vanilla.** Mientras el Warden tenga `Pose.EMERGING` o `Pose.DIGGING` (spawn
  natural o retirada) el motor no lo toca. Y sin **actividad de ningun tipo** —sin aggro de jugador,
  sin aggro de mob y sin un jugador vivo en `aggroRange`— corre una gracia de **30 s**
  (`LEAVE_GRACE_TICKS`, guardada como `leaveUntil` en el NBT) y despues **se retira** (`discard`),
  como el de vanilla. Un jugador que vuelve la borra.
- **El golpe basico baja un 20 %**: `wardenMeleeDamage` 16,8 -> **13,44** (DESIGN + las dos patas).
- Guards: `WardenDigUndergroundTest` (clips propios, `setNoAi`, la puerta del tick, la invulnerable
  por tramo y la retirada) y `WardenHuntWiringTest` (13,44).

### 24.6undecies El requiem: la muerte que se ve

- **La muerte duraba un segundo.** `LivingEntity#tickDeath` suma uno a `deathTime` por tick y a los
  veinte retira la entidad; el renderer encima tira el cuerpo de costado. Un jefe que costo cuatro
  minutos de pelea desaparecia en uno. Ahora el contador **se congela** mientras dura el requiem:
  `WardenDeathMixin` en el servidor (por `deathUntil` del NBT) y `WardenDeathClientMixin` en el
  cliente (por el clip del requiem, que es lo unico que el cliente sabe). El que retira el cadaver
  es `WardenDeath` a los **96 ticks (4,8 s)**.
- **Un clip propio, `warden/death`**: se tambalea, cae de rodillas, se yergue con los brazos abiertos
  y se hunde; las piernas bajan con el cuerpo porque son hermanas del `body`, no hijas.
- **Nueve almas en fila** (una cada 8 ticks): salen del pecho con `SCULK_SOUL` + el polvo teal del
  Warden, vuelan por una parabola fija y **donde caen siembran sculk** con
  `WardenHorde.spreadSculk`. El angulo y la distancia salen del UUID del jefe, asi que el dibujo del
  vuelo y el punto que infecta son el mismo sin guardar estado.
- **El estallido final**: `SOUL_FIRE_FLAME` + `SOUL` + `SCULK_SOUL` + polvo, `WARDEN_HURT` grave,
  `SCULK_CATALYST_BLOOM` y un `ShakeKind.EXPLOSION`. Suelta **320 de experiencia** en 16 tandas (para
  que sea una lluvia de orbes y no tres numeros grandes) y siembra sculk del cadaver.
- **El temblor es lento a proposito**: un pulso de `ShakeKind.WARDEN_DEATH` (3,2 grados, 18 ticks)
  cada 12 ticks -- como duran mas que el intervalo, se pisan y se siente un zumbido que sube y baja
  en vez de nueve golpes -- con `WARDEN_HEARTBEAT` grave encima. Es el pulso mas largo de la tabla,
  pero sigue siendo corto (`everyShakeIsShort` mide un impulso) y el remate final usa `EXPLOSION`.
- **Vida +100**: `wardenHealth` 625 -> **725** en el DESIGN, las dos patas y el TOML del playtest.
  `migrateHealth` conserva la fraccion, asi que un jefe cargado del disco cambia al recargar.
- **Reanudable y sin listas**: el show se deriva de `deathStart`/`deathUntil` del NBT. Un cadaver que
  encuentra el chunk descargado **se retira sin show** si el reloj se paso de largo (dos veces la
  duracion), para no dejar un cuerpo congelado en un mundo viejo.
- Guards: `WardenDeathWiringTest` (725 en las tres fuentes, los dos mixins en los dos JSON, la puerta
  del motor antes de la fase, el retiro propio, el clip, las particulas y el sembrador) y
  `WardenMindWiringTest` (725).

### 24.6duodecies La entrada y la salida: emerge y se entierra como vanilla

- **La retirada era un `discard` de un tick.** El playtest lo reporto como "desaparece asi sin
  mas". Ahora el motor copia el tramo de la conducta `Digging`: pose `DIGGING`, `WARDEN_DIG` a 5.0,
  **cien ticks** con el cliente dibujando la animacion y el polvo, y recien ahi
  `remove(DISCARDED)`. En agua o en el aire la excavacion no se puede hacer: `WARDEN_AGITATED` y
  se va igual, como vanilla. El `DIG_COOLDOWN` del brain se pone para que no arranque **su** propia
  excavacion en paralelo y suene dos veces.
- **La emergencia solo la tenian los Wardens del shrieker.** `Warden#finalizeSpawn` la limita a
  `MobSpawnType.TRIGGERED`: invocado o puesto por otro mod, el jefe aparecia de pie de la nada.
  `WardenEngine#onJoin` le pone la pose `EMERGING` con `WARDEN_EMERGE` y un reloj de **134 ticks**
  (`EMERGE_TICKS`, `WardenAi.EMERGE_DURATION`, justo lo que dura el clip).
- **Los dos relojes se tickean antes de la puerta de poses.** Esa puerta devuelve cuando ve
  `EMERGING` o `DIGGING`; si los relojes corrieran despues, la pose quedaria clavada y el motor no
  volveria a tocar al jefe.
- Guards: `WardenDigUndergroundTest#theWardenLeavesWhenNothingIsHappening` (pose, sonidos, los dos
  relojes y las dos duraciones exactas).

### 24.6terdecies La excavacion para acercarse: la fisica y la medicion

- **El pathfinder no sirve como fuente de verdad.** Cuando no puede llegar, `MoveToTargetSink` usa
  un camino parcial o un punto random (`DefaultRandomPos`) y el Warden **sigue caminando alrededor**;
  y `canReach()` es una propiedad del grafo, no del cuerpo: acepta saltos de `max(1.125, maxUpStep)`
  y asume que la entidad recorre la ruta. Un techo, una valla o una multitud dejan
  `CANT_REACH_WALK_TARGET_SINCE` sin escribir. El disparo dejo de apoyarse en el.
- **"Inalcanzable" ahora se mide con dos verdades.** La **fisica**: un mob de paso 1.125 no sube dos
  bloques (`VERTICAL_REACH` 2, `VERTICAL_NEAR_BLOCKS` 10); se decide en **20 ticks**. Y la
  **medicion**: la distancia 3D no mejoro **un bloque** en **100 ticks** (`PROGRESS_WINDOW_TICKS`),
  contra una referencia **local** que se corre cuando el objetivo se aleja (kiteo + freno no clava el
  minimo viejo). `CANT_REACH`, `pathGap` y `isStuck` quedan como pista: adelantan, no deciden.
- **La fuga es otra puerta.** `shouldChase` pide estar separandose de verdad (producto punto de la
  direccion al jugador con su velocidad > 0,005 b/t), **24 bloques** de arranque y **60 s** de
  enfriamiento propio. El techo duro es **40** para las dos: mas lejos el jefe suelta al jugador y la
  zona de pelea se puede abandonar. La persecucion no reinicia la espera del bloqueo.
- **La salida es medio segundo atras.** `WardenAim.lagged` con `AIM_LAG_TICKS` 10, como la punteria
  de las habilidades: se recalcula al emerger con el jugador vivo y el congelado queda de respaldo.
  Nunca en su bloque ni debajo de sus pies: `EMERGE_MIN_BLOCKS` 1 de separacion horizontal y el nivel
  de sus pies como piso (`emergeAt` ya no prueba `lift` negativo).
- **Tres redes contra el "enterrado para siempre".** (1) Si `emergeAt` no encuentra hueco, cancela y
  sale donde esta. (2) Un plazo en ticks del mundo (`earthUntil`, en el NBT) cobrado al empezar a
  hundirse y limpiado al terminar; `WardenEngine.tick` lo cobra **antes de la config, la muerte y las
  poses** y llama a `rescueFromTheGround` (limpia las tres banderas, corta el clip, resetea la
  excavacion). Se mira el plazo **solo**: si quedo puesto y vencio, la excavacion no termino, diga lo
  que diga la fase. (3) Al cargar de disco, `migrateHealth` restaura las banderas si no esta
  excavando y le cobra un plazo al guardado viejo. `onJoin` (re-agregado/teleport) y `clearBoss`
  tambien limpian.
- Config nueva en las dos patas: `wardenDigMaxBlocks` (40), `wardenChaseDigMinBlocks` (24),
  `wardenChaseDigCooldownTicks` (1200). `WardenPhase.Dig` suma `chaseCooldown`, `flee`, `bestCm` y
  `flat`, todos opcionales en el codec.
- Guards: `WardenDigRulesTest` (las tablas puras de `shouldReach`, `shouldChase` y `track`),
  `WardenMindWiringTest` (cableado, claves y codec) y `WardenAwakenWiringTest` (la fisica y la
  ventana, no la vista).

### 24.7 Tests

- `WardenDigRulesTest`: la tabla pura de la excavacion (evidencia, fuga y ventana de progreso).
  `WardenMindWiringTest` queda con el cableado, las claves y el codec; `WardenAwakenWiringTest`
  cuida que el disparo mida la fisica y el progreso, no la vista.
- `WardenAttackTimingTest` (lanza apunta 2 t atras), `WardenAggroWiringTest` (`DECAY_INTERVAL = 10`),
  `WardenDigUndergroundTest` (0,192 y `wardenBossSpeed` en las dos patas) y `WardenTendrilsWiringTest`
  (pico que sube + sacudida) actualizados.
- **1856 tests verdes**, las dos patas compilan. `WardenProvocationTest` guarda las dos reglas de justicia: solo el dano del jugador abre la pelea, y el ruido de un objeto arrojado es un senuelo.
- De la ronda de la pared larga: `WardenTendrilsWiringTest` fija `TENDRIL_MAX = 20`,
  `TENDRIL_STAGGER = 1`, `TENDRIL_HOMING = 0.72F`, `TENDRIL_ZIGZAG = 1.1D` y el alcance de 30;
  `WardenHordeWiringTest` cuida la esfera (`hordeSphere`, la espiral de Fibonacci y el cierre sobre el
  borde) y el peso; `SoundWiringTest` exige el ogg nuevo y `WardenSoundWiringTest` que las dos patas lo
  toquen.
- De la ronda del ariete: `WardenChargeWiringTest` fija el dano en **8,4** (config y diseno, para que
  no se separen) y la lentitud II de 60 t; `WardenHuntWiringTest` fija la ola en **6,6** y el impulso
  vertical `0,15 + 0,55 * falloff`.

**Falta el playtest**: que el jefe ya no te alcance caminando ni en fase 1 ni en fase 2, que el aggro
empiece a frenarse a los tres segundos, que un golpe abra la pelea en el acto, que los zarcillos
salgan del piso como picos y se doblen un poco hacia vos, que se entierre cuando estas en un techo y
salga arriba, y que el haz se vea como el SONIC_BOOM de vanilla y se pueda esquivar en el ultimo
decimo. De esta ronda: que la pared de treinta bloques se lea y se esquive corriendo al costado, que el
golpe de salida suene grave y organico en vez de a bloque, y que la esfera del grito marque el borde
de los cinco bloques antes de que pegue.





