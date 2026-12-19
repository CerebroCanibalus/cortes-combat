# Target compartido de jefes

El subsistema que reemplaza "el mas cercano" por "el que se gano la pelea". Nace para el Warden,
pero vive en `com.cortes.combat.boss` y **no conoce a ningun jefe en particular**: el proximo rework
lo llama y no vuelve a resolver a quien pegar.

## El problema que resuelve

Antes, con cuatro jugadores y una mascota:

- el aggro era **un solo contador** y no recordaba quien lo subio;
- el target era `getNearestPlayer`, no el que pego o hizo ruido;
- el dano llegaba como un `boolean` sin saber **quien**;
- una mascota que mordia al jefe no existia para el target;
- ocho jugadores ruidosos llenaban la barra ocho veces mas rapido;
- la barra de jefe se le daba a todo el nivel.

## Las piezas

| Clase | Rol |
|---|---|
| `ThreatKind` | `PLAYER` / `PET` / `MOB`; el tipo pesa en el puntaje |
| `ThreatEntry` | una entrada inmutable: amenaza, ultimo golpe, ultimo visto, distancia y LoS, con techo de 500 |
| `ThreatTable` | `gain`, `damage`, `observe`, `decay`, `prune`, `top(n)`, `aggregate(share)` y `playersAggregate(share)` |
| `TargetScore` | `Weights.DEFAULT`, `score`, `shouldSwitch` (margen) y `jitter` (temblor determinista) |
| `TargetLock` | `Lock(target, until)`, `locked` y `ticks(min, max, roll)` |
| `BossTargeting` | el puente: `update`, `choose`, `topPlayer`, `onDamaged`, `forceThreat`, `clear` |
| `BossTargetStore` | la tabla y el lock en el `persistentData` del jefe |
| `BossTuning` | los numeros compartidos, con `DESIGN` |

## Las decisiones

- **La distancia desempata, no manda.** `score = 2·amenaza + sesgo (jugador 20 / mascota 8 / mob 0)
  + 30·recencia + cercania + LoS`.
- **La mascota roba.** Su dano se acumula y suma un plus por golpe (`bossPetHitThreat`); con
  suficiente amenaza supera la ventaja de tipo del jugador. El dueno se lleva una parte
  (`bossPetOwnerShare`) para no desaparecer de la pelea.
- **Lock variable, no indecision.** Al elegir, el jefe se compromete de 20 a 60 ticks (1 s a 3 s,
  sorteo); al vencer reevalua con margen 20 % + 5 y un temblor de 4 puntos por segundo. Dentro del
  lock no cambia salvo que el objetivo muera o se vaya.
- **Sin sesgo de tipo en el puntaje.** Jugadores, mascotas y mobs compiten con la misma vara
  (dano acumulado + cercania + golpe reciente); el sesgo de jugador 20 / mascota 8 se fue para que
  un golem que pega fuerte tambien pueda ser el target.
- **El aggro de jugador manda sobre el de mob** (`WardenRules.aggroKind`): con aggro de jugador
  activo no se caza la clase no-sculk; en la fase de jefe el target se elige entre jugadores y
  mobs por dano acumulado o cercania, con el lock de 1 a 3 s.
- **Mob que pega al Warden enciende su `mobAggro`** (fase 1): el Warden pasa a cazar mobs sin
  abrir la pelea de jefe, que sigue siendo cosa del jugador.
- **Aliados**: el grupo sano de illagers (3+ y con vida > 50 %) ataca al Warden y no se infecta;
  si son menos o alguno esta herido huyen, y el evoker cura con su magia a los illagers infestados
  (quita la marca, devuelve vida y avisa al cliente con id negativo). Los golems de hierro no
  huyen del Warden.
- **El agregado de la fase es `max + 0.25·suma(resto)` y no cuenta a los mobs.** Un esqueleto puede
  ser candidato a target, pero no abre la pelea de jefe.
- **La barra es por rango:** alta a 48, baja a 64.

## El cableado del Warden

- `WardenEvents` pasa la `DamageSource` completa; el motor deriva `playerCaused` y alimenta la tabla.
- `onWardenDamaged` atribuye el golpe y, si es un jugador en el escondite, le pone un piso de
  amenaza de 100 para que el agregado no lo baje de la fase 2 en el proximo muestreo.
- `sampleTypedAggro` alimenta el ruido por jugador y **deriva el medidor del agregado**.
- `tickBoss` usa `BossTargeting.choose` en el muestreo (1 s) y respeta el lock entre medio. El
  `getNearestPlayer` queda solo como respaldo de una tabla vacia.
- La excavacion emerge cerca de `topPlayer`; `clearBoss` limpia tabla y lock.
- La horda y el escondite siguen con su `mobAggro` y `nearestPrey`: la tabla es para el target del
  jefe, no para el sigilo de la fase 1.

## Config

Dieciseis claves nuevas en las dos patas: `bossTargetRadius`, `bossTargetRange`, `bossScanInterval`,
`bossThreatDecay`, `bossThreatExpiry`, `bossLockMinTicks`, `bossLockMaxTicks`, `bossSwitchMargin`,
`bossSwitchFloor`, `bossJitterPoints`, `bossBarShowRange`, `bossBarHideRange`, `bossDamageThreat`,
`bossPetHitThreat`, `bossPetOwnerShare` y `bossNoiseThreat`. `ServerConfig.bossTuning()` las lee en
un solo record.

## Verificacion

- `ThreatTableTest` (puro): sube/sangra/piso, marca del golpe, orden y agregado, poda.
- `TargetScoreTest` (puro): la mascota que roba, el margen, el lock por sorteo y el temblor.
- `BossTargetingWiringTest`: el Warden delega, la barra es por rango, la tabla persiste y la config
  esta en las dos patas.
- **1885 tests verdes.**

## Pendiente

El playtest multijugador real: 4 jugadores + una mascota, que la mascota robe y devuelva el target,
que el lock no se sienta indeciso, que la barra no le llegue al que esta lejos y que la excavacion
salga cerca del que pelea.
