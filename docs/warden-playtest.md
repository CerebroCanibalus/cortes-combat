# Playtest del Warden - la sonda autonoma

Correr el cliente de dev sin que nadie mueva al jugador, y leer el resultado en el log. (o_o)

## 1. El cliente tiene que poder tickear

`pauseOnLostFocus:true` en `versions/1.21.1/run/options.txt` **pausa el singleplayer cuando la
ventana no tiene foco**. Sin foco no hay ticks: el datapack no corre, el Warden no tickea y el log
sale limpio por la razon equivocada. Ponerlo en `false` antes de lanzar una sonda desatendida. (o_o)

## 2. El mundo NO esta en `run/saves`

La pata de 1.21.1 corre con su propio directorio de juego: **`versions/1.21.1/run/`**. Ahi viven
`saves/New World`, `options.txt` y `config/cortescombat-server.toml`. El `run/` de la raiz es el del
`data` (datagen) y el `runs/server` el del servidor: confundirlos hace que el datapack quede en un
mundo que el cliente nunca abre. (o_o)

## 3. El datapack `wardenprobe`

En `versions/1.21.1/run/saves/New World/datapacks/wardenprobe/` (`pack_format` 48):

- ticks 30-32: supervivencia + resistencia/regeneracion/absorcion, para que el jugador no muera ni
  se mueva. **Nunca creativo:** a un creativo no se le puede pegar, asi que el rework entero lo
  ignora (`WardenEngine#attackable`) y la sonda se quedaria muda.
- tick 40: `fill ~4 ~-3 ~4 ~9 ~-1 ~9 minecraft:sculk` (la horda solo emerge sobre sculk).
- tick 41: `summon minecraft:warden ~6.5 ~ ~6.5 {Tags:["ccprobe"]}`.
- tick 42: `effect give @e[type=minecraft:warden,tag=ccprobe] regeneration infinite 2`. **La sonda
  pega 4 de dano por segundo para subir aggro y fatiga: sin la regeneracion, mata al jefe ella
  misma** y parece que el Warden "se muere solo".
- tick 43: un zombi, un esqueleto y un creeper con la etiqueta `ccprobe`, a 3-4 bloques **del
  Warden** (no del jugador: el radio de conversion se mide desde el jefe). Son carne para la
  **conversion**: el Warden los tiene que volver infestados.
- tick 44: al creeper se le escribe `NeoForgeData.cortescombat_infested` y `ignited` con `data merge
  entity`. Asi estalla **aunque el jugador este en creativo** (un creativo no es objetivo y el
  creeper no se acercaria nunca): es la unica forma de probar el Creeper de Sculk sin nadie
  mirando. (o_o)
- ticks 46-49: un zombi infestado **delante de la camara** (3 bloques, sin IA, a la altura de los
  ojos aunque el jugador mire al techo). Se marca por NBT, se aleja 300 bloques para que el server
  deje de trackearlo y se trae de vuelta: el `StartTracking` manda el payload y el tinte se ve sin
  depender de la conversion. (o_o)
- cada 20 ticks entre 100 y 900: `damage @e[type=minecraft:warden,...] 4
  minecraft:player_attack by @s`. Ese `by @s` es lo que hace que el golpe cuente como del jugador:
  6 de aggro por golpe (fase 1) y 10 de fatiga por golpe (fase 2).
- tick 1200: `kill @e[type=minecraft:warden]` y `kill @e[tag=ccprobe]`, y el contador vuelve a
  cero, asi que la sonda se re-arma sola y no hay que borrar el `scoreboard.dat` del mundo entre
  corridas.

**Los objetivos se llaman `ccprobe2` y los Wardens llevan la etiqueta `ccprobe`**: los contadores
viven en el mundo, asi que reusar el nombre viejo deja la sonda muda en la segunda corrida. (o_o)

## 4. Que buscar en el log

| Linea | Que prueba |
|---|---|
| `[warden] fase 2: el aggro llego al tope` | la transicion por aggro |
| `[warden] ataque: <ATAQUE> (entidad <id>) a <N> bloques (vida X%)` | la rotacion, con el id para medir por jefe |
| `[warden] agotado: expuesto N ticks` | el umbral de fatiga |
| `[warden] la embestida choco: expuesto N ticks` | la contra de la embestida |
| `[shake] paquete recibido grados=3.2 ... alcance=24.0` | la lanza sonica disparo |
| `[shake] paquete recibido grados=5.0 ... alcance=40.0` | el pisoton disparo |
| `[warden] aviso en el cliente: <ATAQUE> (N ticks)` | el payload del aviso llego al cliente |
| `[warden] infestado: <TIPO>` | la conversion de un mob cercano (no solo la invocacion) |
| `[warden] tinte en el cliente: id <N>` | el payload del tinte llego al cliente |
| `[warden] el infestado <TIPO> estallo sembrando sculk` | el Creeper de Sculk: estallo sin romper bloques |
| **ausencia** de `el gate del olfato NO se aplico` | el mixin del olfato se aplico |
| **ausencia** de `Unknown payload` / `disconnected` | el payload del aviso viaja bien |

**La ventana de enganche se lee en la distancia de la linea de `ataque:`.** Con
`wardenEngageMax=24` no debe salir ningun ataque por encima de 24 bloques, y con las ventanas por
ataque tampoco un pisoton a dieciocho ni una lanza a dos: si aparece, el guard de
`WardenAttackTimingTest` no esta cubriendo ese caso. (o_o)

**El enfriamiento se mide POR ENTIDAD.** Con dos Wardens en el mundo, dos `CLAW_SWEEP` separados por
ocho segundos pueden ser de jefes distintos y parecer un bug del reloj. Agrupar las lineas por el
`id` de la entidad antes de sacar conclusiones. (o_o)

`[flash]` y `[flash/bar]` (una linea por frame y por cuerpo herido) ya no existen: se borraron en
esta ronda. Si vuelven a aparecer en el log, alguien reintrodujo el spam. (o_o)

## 5. Lanzar y cerrar

```
.\gradlew.bat :1.21.1:runClient -Pquickplay --no-configuration-cache --console=plain 2>&1 | Tee-Object -FilePath runclient-warden.log
```

Matar **solo** el java cuya linea de comandos tenga `-Dfml.modFolders=`; nunca `killall java`.

## 6. Corridas (2026-12-09)

**Primera.** Vida 300 aplicada (vanilla 500), fase 2 a los 31 s, `SONIC_LANCE` tres veces,
`SEISMIC_STOMP`, `SCULK_TENDRILS`, una exposicion de 70 ticks, los dos temblores recibidos en el
cliente y un esqueleto infestado de 8 de vida muriendo. Cero excepciones y cero avisos de
compatibilidad. (^_^)

**Segunda.** El payload del aviso llego al cliente (`[warden] aviso en el cliente: SONIC_LANCE (55
ticks)` y `BECKON (15 ticks)`), y los ataques aparecieron dentro de su ventana (`SONIC_LANCE` a 9 y
11 bloques, `CLAW_SWEEP` a 5, `BECKON` a 6 y 7). (o_o)

**Tercera.** Dos Wardens en el mundo (uno spawneado por un shrieker de la cueva) hicieron parecer
que el enfriamiento fallaba: los huecos de ocho segundos eran entre jefes distintos. Por eso la
linea de debug lleva el **id** y el re-arme mata a **todos** los Wardens. (o_o)

**Cuarta.** Con el id en la linea, medido por entidad: `CLAW_SWEEP` de la entidad 68 se repitio a
los **17 s** (cooldown 300 ticks) y `SONIC_LANCE` de la 74 a los **22 s** (400 ticks). Ninguna
habilidad volvio antes de los quince segundos. (^_^)

**Quinta (render).** La conversion del esqueleto, el zombi y el creeper se vio en el log, el Creeper
de Sculk estallo sembrando sculk sin romper bloques, y el payload del tinte llego al cliente
(`[warden] tinte en el cliente: id 526`). El primer intento (solo multiplicar el color) se leia
"azulado" y no cubria. La version final usa **las texturas del bloque de sculk y de la vena** en dos
pasadas `entityTranslucentEmissive`, con la UV escalada y desplazada por `SculkFlowBuffer` y la alpha
pulsante de `SculkCoating`: en la captura el infestado sale oscuro con puntos cian, al lado de un
zombi verde vanilla. **El flujo y el pulso son movimiento**: falta verlos en una corrida con la
ventana al frente. (o_o)

## 7. Dejar el mundo normal (2026-12-09)

Terminadas las pruebas, la sonda se retira y el mundo queda como partida normal:

- **La sonda se movio** de `saves/New World/datapacks/wardenprobe/` a
  `versions/1.21.1/run/wardenprobe-backup/wardenprobe/` (fuera del mundo, no viaja al jugar). Para
  volver a sondear, se copia de vuelta a `datapacks/`.
- **Datapack `wardencleanup`** (one-shot, `pack_format` 48) que corre al cargar el mundo y se quita
  despues: `load.mcfunction` mata `@e[tag=ccprobe]` y `@e[tag=ccver]`, borra el objetivo `ccprobe2`
  y devuelve `sendCommandFeedback=true` y `doMobSpawning=true`; `finalize.mcfunction` espera al
  jugador con `schedule`, y ya adentro hace `effect clear @p` y `gamemode survival @p`. Un mensaje
  `[limpieza] mundo normalizado` confirma que corrio. (o_o)
- **Config normal**: `pauseOnLostFocus:true` en `options.txt` (la ventana pausa al perder foco, que
  es lo que un jugador espera) y `debug = false` en `cortescombat-client.toml` y
  `cortescombat-server.toml` (sin las lineas `[warden]` de debug). (^_^)

> **Ojo con `pauseOnLostFocus:true` al correr una sonda desatendida**: sin foco no hay ticks y el
> datapack se queda mudo (ver la seccion 1). Para sondear, ponerlo en `false` primero.

## 8. Aggro tipado y musica (2026-12-09)

Lo nuevo de la fase 1, para mirar en un playtest normal (no sonda):

- **Quieto = nada.** Parate a dos bloques del Warden sin moverte: no debe pasar nada (ni rugido ni
  aggro). Empeza a caminar o a correr cerca: ahi sube el aggro de jugador. Golpealo: sube y ademas
  refresca la gracia.
- **Sosten por presencia.** Con aggro arriba, el Warden **no se calma** mientras sigas a <=50
  bloques, aunque estes quieto. Alejate mas de 50: pasan 30 s de gracia y recien ahi empieza a
  calmarse; si volves antes, se recarga. Merodear el borde sin acercarte pierde el aggro a los 2 min.
- **Aggro de mob.** Un aldeano u otro mob no-sculk cerca lo pone a cazar **la clase** (mata a uno y
  pasa a otro), **sin** entrar en pelea de jefe. Los infestados no cuentan.
- **Musica.** Cerca de un Warden escondido suena la pista **calma**; al abrirse la pelea (aggro de
  jugador al tope) hace **crossfade** a la de **jefe**. Al alejarte o si muere, sube a cero y se
  corta. La de jefe **no** suena si el Warden solo esta enojado con mobs. Las dos van en loop; el
  volumen de musica del cliente las gobierna.

> La pista de jefe solo puede sonar por aggro de jugador: si suena con un aldeano de testigo, es
> un bug de `WardenRules#aggroKind` o del envio de `WardenMusicPayload`, no del audio.


