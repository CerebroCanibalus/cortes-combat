# Ranged: el reparto y el disparo (2026-11-30, rev 2026-12-04) -- DISENO PROPUESTO (v3)

> **Estado: la ronda A (el arco) esta IMPLEMENTADA (2026-12-05).** Los numeros son proporciones; en
> el arco viven en `cortescombat-server.toml` (`[bow]`) y el esquema del balance a distancia sigue
> pendiente (ver §15).
>
> **v3:** el General cerro el reparto de las tres armas del mod. El Colimador deja de depender de la
> luz (era demasiado situacional), gana **encantamientos propios** y una identidad clara en el
> cuarteto; la ballesta pasa a **6 modulos con stats y comportamiento** (minimo 5) que sueltan
> **todos** los Illager; el tridente queda en **+25% de dano y 10% mas lento**.

---

## 0. El cuarteto: que arma es cada una

El General lo puso en terminos de armas de fuego, y ahi esta la clave del hueco:

| Arma del mod | Su equivalente | Su lugar |
|---|---|---|
| **Arco** | **Francotirador** | Largo, preciso, movil, un tiro a la vez, se rompe si lo golpean |
| **Ballesta** | **Pistola** | Corta, comoda, pega fuerte, se configura |
| **Arcabuz** | **Escopeta** | Corta, area, lenta, de asedio |
| **Colimador** | **Ametralladora** | Chorro continuo que engorda: castiga al que se queda en el haz |

**El Colimador es el arma de supresion**, no el laser de fantasia: enciende un chorro y **castiga a
todo lo que se quede en el haz**. Su coste no es el escenario (eso era lo situacional): son **las
lentes**, que se gastan mucho mas rapido que el arma. Es el unico del cuarteto que hace dano **sin
soltar el boton**, y el unico al que se le gana con **cobertura y strafe**, no acercandose.

---

## 1. La regla: **un verbo por arma**

| Arma | Su verbo | La decision que toma el jugador |
|---|---|---|
| Arco | **La presion** | Disparo rapido y barato y me quedo expuesto |
| Ballesta | **El modulo** | Que le instalo antes de salir; adentro del combate es el arma honesta |
| Arcabuz | **La mecha** | Preparo con tiempo y municion, o no disparo |
| Colimador | **El chorro** | Lo enciendo y no lo apago: cada segundo duele mas y quema mas lente |
| Tridente | **El retorno** | Lo tiro (y me quedo sin arma) o lo guardo |

---

## 2. La prueba de solapamiento

| Arma | Lo que solo ella puede decir |
|---|---|
| **Arco** | "Puedo presionar a media distancia sin parar: disparo rapido y no me quedo sin nada." |
| **Ballesta** | "Puedo pegar el golpe mas fuerte de corta distancia y soy el unico que se configura." |
| **Arcabuz** | "Puedo romper la pared y pegarle a tres a la vez." |
| **Colimador** | "Puedo pegar sin parar mientras aguante la lente, y duele mas cuanto mas lo sostengo." |
| **Tridente** | "Puedo pegar en el cuerpo a cuerpo y a distancia con la misma arma." |
| **Bola de nieve** | "Puedo interrumpir a alguien sin hacerle dano." |
| **Pocion arrojadiza** | "Puedo negar una zona sin estar parado en ella." |

Siete frases distintas. **La honda sobra** y **la cerbatana ya no hace falta**: su frase ("matar sin
que se sepa de donde") la cubre el **modulo de Sigilo** de la ballesta.

---

## 3. La matriz

Escalas 1-5, relativas. "Compromiso" = cuanto tiempo/riesgo pagas por un disparo.

| Arma | Compromiso | Alcance | Precision | Cadencia | Payload | Coste | Contra-juego |
|---|---|---|---|---|---|---|---|
| **Arco** | 2 (se rompe al ser danado) | 3 | 4 | 4 | 1 flecha | tiempo + exposicion | pegarle: le cortas el tiro |
| **Ballesta** | 2 (carga rapida y comoda) | 2 | 3 | 3 | 1 perno | durabilidad (no se encanta) | mantener distancia |
| **Arcabuz** | 4 (mecha) | 3 | 2 | 1 | area + estructuras | Firestone | acercarse mientras ceba |
| **Colimador** | 3 (la rampa te deja expuesto) | 4 | 3 (hay que seguir el blanco) | 3 | chorro que **ignora armadura** | **lentes** | **cobertura**: salir del haz |
| **Tridente** | 2 | 2 | 3 | 2 | 1, y vuelve | durabilidad | el retorno lo deja sin arma |
| **Bola de nieve** | 1 | 2 | 2 | 3 | empujon, sin dano | 16 por stack | ignorarla: no mata |
| **Pocion** | 1 | 2 | 1 | 2 | area + estado | ingredientes | no estar en el charco |

---

## 4. El triangulo

| | Le gana a | Por que |
|---|---|---|
| **Arco** | Ballesta | Manteniendo la distancia: el perno no llega |
| **Ballesta** | Arco | Acercandose: cada golpe le corta el tensado |
| **Colimador** | Los dos | Si el chorro te alcanza, no hay tiro que esquivar: el dano sigue |
| **Cualquiera** | **Colimador** | **Cubriendose**: el haz no atraviesa, y sin pegar solo gasta lente |

El Colimador es el mas fuerte **si te alcanza** y el mas fragil cuando lo obligas a **gastar lente
sin pegar**. Los otros dos se pelean la posicion; el Colimador te obliga a **usar el escenario**.

---

## 5. El arco: **el rapido y fragil**

| Numero (proporcion) | Valor propuesto | Por que |
|---|---|---|
| Tensado | **~16 ticks** (vanilla 20) | Arranco en 12; el playtest lo pidio un 30% mas lento |
| Velocidad de la flecha | **~1.625x la vanilla** (era 1.25; +30 % en el playtest del 2026-12-08) | Menos caida y menos tiempo de vuelo: media distancia comoda |
| Dano a tension plena | **~80% del vanilla** | El nerfeo que paga la cadencia |
| Movimiento al tensar | **x0.45** (vanilla x0.2) | "Alenta menos, pero suficiente para no dar ventaja" |
| Al ser danado | **se rompe el tensado** | La desventaja grande |
| Municion / recarga | **ninguna** | Sigue siendo el unico sostenido |

**El tensado se rompe con dano de COMBATE**, clasificado con `CombatDamage.isCombat` (la misma
clase del HUD reactivo): caerse de un barranco no corta el tiro, una flecha enemiga si.

**Sin rango minimo**: con el dano bajo y la flecha rapida, ya pierde de cerca por numeros.

---

## 6. La ballesta: **la pistola modular**

| Numero (proporcion) | Valor propuesto |
|---|---|
| Carga | **~15 ticks** (vanilla 25), **sin penalidad de movimiento** |
| Dano del perno | **~1.4x la flecha del arco a tension plena** |
| Alcance | **mucho menos que el arco** (velocidad baja + caida rapida) |
| Encantamientos | **ninguno** (maldicion Illager) |
| Coste | **durabilidad** (sin Mending ni Unbreaking) |
| Modulos | **uno por ballesta**, mesa de herreria |

### 6.1 La maldicion es la moneda

La ballesta pierde `Quick Charge`, `Multishot`, `Piercing`, `Unbreaking` y `Mending`, y a cambio
lleva **un modulo**. La mesa de encantamientos la rechaza, el yunque no le aplica libros, y el
tooltip lo dice en una linea. Sin `Mending`, la durabilidad es un coste real: **es el unico arma a
distancia que se gasta**, y los modulos son la inversion.

### 6.2 Los modulos (v1: seis)

**Cada modulo da comportamiento Y stats.** Un modulo que solo da `+2 de dano` es un encantamiento con
otro nombre; uno que solo cambia el comportamiento no justifica perder los encantamientos. Los dos,
siempre.

Son **excluyentes** (una ballesta, un modulo) y se instalan en la **mesa de herreria** (plantilla +
ballesta + modulo). **Reemplazar devuelve el anterior** (perder un item por probar se siente castigo).

| Modulo | Comportamiento | Stats |
|---|---|---|
| **Repeticion** | Tres pernos en rafaga antes de recargar | +15% cadencia, -15% dano por perno |
| **Perno pesado** | Atraviesa dos entidades y empuja | +25% dano, -20% alcance |
| **Arpon** | El perno se clava y **trae al blanco** (o te lleva a vos si da en un bloque) | -30% dano, +50% durabilidad |
| **Mira** | Disperion cero y el perno cae mucho menos | +30% alcance, -15% cadencia |
| **Detonante** | El perno estalla al impactar (radio chico, sin romper bloques) | +area, -25% alcance, -20% durabilidad |
| **Sigilo** | Sin sonido de disparo y sin estela: no delata de donde salio | -10% dano, +15% cadencia |

**Por que estos seis:** cada uno cambia **como se usa** el arma (volumen / linea / movimiento /
precision / area / informacion), y cada uno trae su precio. Ninguno es "el bueno": el de Sigilo es
el peor en dano y el mejor en PvP; el de Arpon es el unico que **mueve** a alguien.

**Los seis entran en la v1** (decidido): Sigilo se queda, y con el la cerbatana no hace falta.

### 6.3 De donde salen

**Todos los Illager** los sueltan, como rareza: **~3% por Illager**, mismo pool para los seis
modulos. **Sin garantia en ningun lado.** El **capitan de la incursion** (el Illager con el
estandarte ominoso) suma **+3%**, o sea ~6% en el: no es un premio por matarlo, es que el que lleva
el estandarte tiene mas encima. El origen del arma hace juego con la maldicion: los Illager
maldicen la ballesta para que no se encante, y son los que guardan los modulos.

**El grupo, en el codigo:** el tag `EntityTypeTags.RAIDERS` -- **verificado que existe en las dos
patas** (`ILLAGER` solo esta en 1.21.1). Ojo: `RAIDERS` incluye al Ravager y a la Bruja, que no son
Illager; si el General quiere solo Illagers, se filtra en el handler.

---

## 7. El Colimador: **la ametralladora de luz**

> **Reemplazado en 1.7.0 (2026-12-14):** el Colimador es un taladro laser de Larvikita con lentes (800 usos), Residuo Astral y Desfase Astral; la lente ya no es un item con durabilidad propia y los 4 encantamientos de 7.2 se reemplazaron por Cascada, Deriva, Pulido y Horizonte. Ver `docs/colimador-rework.md` y `CHANGELOG.md`.

**El verbo: el chorro.** No hay un disparo: hay un haz que **se enciende y no se apaga** hasta que
soltas. Es el unico del cuarteto que hace dano **mientras lo sostenes**, y el unico cuyo dano
**crece con el tiempo encendido**: cuanto mas quema el rayo, mas grueso se hace y mas pega.

| Numero (proporcion) | Valor propuesto | Por que |
|---|---|---|
| Carga (encendido) | **~20 ticks** | Se siente como cebar, no como esperar |
| Rampa | 0 a 100% en **~40 ticks** de chorro | El compromiso es el tiempo encendido |
| Dano por tick | bajo al principio, **~2.5x** en el tope | El primer segundo es un aviso; el tercero es una sentencia |
| Grosor del haz | **crece con la rampa** | El grosor ES el medidor: se ve cuanto pega sin un numero |
| Armadura | **ignora ~50%** a rampa alta | La luz no ve el hierro |
| Municion | **ninguna** | Pero usa lentes (abajo) |
| Desgaste | **el arma se gasta lento; las lentes, rapidisimo** | El coste real son las lentes |

**Como se usa:** mantener para cargar, y una vez encendido **el haz sale mientras mantengas**. Si
soltas, se apaga; para volver a disparar hay que cargar de nuevo. El jugador tiene que **seguir
moviendo la mira sobre el blanco**, porque un chorro no se esquiva con un paso: se esquiva **saliendo
del chorro**. Ese es su contra-juego: **cobertura y strafe**, no acercarse.

**Por que no tiene cooldown ni sobrecalentamiento:** el coste ya esta en la lente. Dos castigos para
el mismo error es lo que hace que un arma se sienta castigada de mas.

### 7.1 Las lentes: el coste real

El arma **no gasta municion y casi no gasta durabilidad**. Lo que se gasta es la **lente de
amatista**, y se gasta **bastante mas rapido que el arma**:

- La lente es un **item propio** con su durabilidad, montada en la lente del Colimador (un data
  component que guarda el item).
- El chorro consume lente **por tick**, y **mas rapido cuanto mas grueso es el haz**. La rampa se
  paga sola: el que aguanta para pegar mas, quema mas.
- Sin lente, el arma **no dispara** (y se ve: el cristal apagado).
- Se repone con una lente nueva (se instala desde el inventario).
- **La receta (decidida):** 1 amatista + 2 lingotes de hierro rinden **2 lentes**. El hierro es el
  marco de la lente; la amatista es lo que concentra. El material cuesta poco y la amatista es
  comun en las geodas, asi que el coste real es **el tiempo de minar**, no la rareza.
- **La duracion (decidida):** una lente aguanta **40 s de chorro a rampa maxima**. Con el consumo
  escalando con el grosor, a rampa baja llega a ~80 s. En numeros de durabilidad: **800**, y a
  rampa maxima se gasta 1 por tick. Ese numero es el presupuesto del arma: 40 segundos de haz
  pleno por lente, 80 por receta.

**El bucle:** explorar geodas -> fabricar lentes -> pelear quemando lentes -> volver a las geodas.
Es el unico arma del mod con un bucle de recursos propio, y es a proposito: es la que mas pega por
segundo.

### 7.2 Sus encantamientos (familia propia)

No acepta los del arco ni los de la ballesta:

| Encantamiento | Que hace |
|---|---|
| **Prisma** | El haz rebota una vez en una superficie solida |
| **Difraccion** | El haz se abre en tres mas finos (volumen, menos foco) |
| **Foco profundo** | La rampa llega mas alto y sube mas rapido |
| **Lente limpia** | La lente se gasta a la mitad de velocidad |

`Lente limpia` es el encantamiento que mas se va a querer: en un arma cuyo coste es la lente, hacer
que la lente dure el doble es el techo de poder.

### 7.3 La fantasia visual

Una lente de amatista montada en cobre y vidrio, el mismo lenguaje del catalejo y de la geoda. El
haz es una linea blanca-azulada que **engorda** mientras quema y hace temblar el aire alrededor: no
es un laser de neon, es **luz de sol concentrada**. El grosor es la lectura: nadie necesita un
numero para saber que el tercer segundo duele.

### 7.4 La trampa tecnica (importante)

**El dano continuo choca con los i-frames de vanilla**: `LivingEntity.hurt` da 10 ticks de
inmunidad, asi que un tick de dano por tick aplicaria uno de cada diez. Hay que decidir antes de
codificar:

- **opcion A**: aplicar dano **cada N ticks** (por ejemplo cada 5) con el acumulado de esos ticks.
  Es lo mas simple y lo mas estable, y hace que el chorro pegue "a golpes rapidos" en vez de
  continuo.
- **opcion B**: un tipo de dano propio que **no respeta la inmunidad**, como ya hace el mod con sus
  especiales. Es continuo de verdad, pero hay que cuidar que no se pueda abusar contra varios
  blancos.

**Decision: A.** Se aplica dano cada 5 ticks con el acumulado de esos ticks. El numero de dano por
"golpe" del chorro queda en el balance y no hay que pelear con la inmunidad del juego. (Si mas
adelante el chorro se siente a golpes, se evalua B, pero no ahora.)
## 8. El arcabuz y el tridente

- **Arcabuz**: ya tiene verbo (la mecha) y contra-juego (acercarse mientras ceba). Lo unico que
  cambia es que su disparo entre al mismo cooldown duro que el resto, si no lo hace ya.
- **Tridente**: **+25% de dano y 10% mas lento** (pedido del General). Mismo cono, mismo retorno,
  mismo especial. Su unico ajuste de sistema: el **lanzamiento** entra al cooldown duro (hoy es el
  unico proyectil spameable).

---

## 9. Lo que hace falta en el codigo (mapa, no compromiso)

| Pieza | Donde | Nota |
|---|---|---|
| Dano, velocidad y caida por arma | Balance YAML (packs) | Los packs ya aceptan ids ajenos: `minecraft:bow`, `minecraft:crossbow` |
| Aplicar esos numeros al proyectil | Handler al estilo `SwordRebalance` | **NeoForge 21.1.250 no tiene `ProjectileShootEvent`** (verificado). El evento de proyectil que existe en **las dos patas** es `ProjectileImpactEvent` |
| Romper el tensado al recibir dano | Server, `CombatDamage.isCombat` | Reusa la clasificacion del HUD (2026-11-22) |
| Sin penalidad de movimiento al cargar la ballesta | Server: velocidad del jugador | Vanilla frena x0.2 con cualquier item en uso; la ballesta lo exceptua y el arco usa x0.45 |
| La ballesta no se encanta | Server: mesa de encantamientos + yunque | Un `Item` que responde que no, mas el tooltip |
| Modulos por mesa de herreria | Data component (`MODULE`) + receta de smithing | Reemplazar devuelve el anterior; los modulos son items |
| Modulos como drop de Illagers | `LivingDropsEvent` sobre `EntityTypeTags.RAIDERS` | **Verificado**: `RAIDERS` existe en las dos patas (`ILLAGER`, solo en 1.21.1) |
| El chorro del Colimador | Server: raycast por cadencia (2-3 ticks) mientras el boton esta sostenido | El cliente dibuja el haz y su grosor |
| La lente | Data component con el ItemStack de la lente; desgaste por tick de chorro | Sin lente el arma no dispara |
| Preview y dispersion | El §8 de `ranged-brainstorm.md` | La velocidad no es la de vanilla: el preview usa el **mismo numero del balance** que el server |

**La regla del §8, actualizada:** el cliente dibuja con el mismo numero que el server usa, y ese
numero viaja en el balance. Sigue sin mentir; el numero deja de ser la constante de vanilla.

---

## 10. Descartes (con el motivo)

- **Honda**: su frase la dice la bola de nieve. Sobra.
- **Cerbatana**: su frase ("matar sin que se sepa de donde") la cubre el **modulo de Sigilo**.
- **Zoom / FOV propio**: el mod ya tiene `ChargeFovEffect`; un segundo sistema compite con las
  opciones de accesibilidad.
- **Municion consumible como sistema**: convierte la cadencia en gestion de inventario. (La
  ballesta paga **durabilidad**, no balas.)
- **Escopeta nueva**: el arcabuz ya la ocupa.
- **Resonador sonico**: el Warden ya lo tiene.
- **El Colimador que necesita luz**: era demasiado situacional (descartado el 2026-12-04).

---

## 11. Lo que quedo cerrado (2026-12-04)

| Decision | Resultado |
|---|---|
| Dano del chorro | **A**: cada 5 ticks con el acumulado (no se pelea con los i-frames) |
| Duracion de la lente | **40 s de chorro a rampa maxima** (~80 s a rampa baja) = 800 de durabilidad |
| Receta de la lente | **1 amatista + 2 lingotes de hierro = 2 lentes** |
| El chorro atraviesa a rampa maxima | **No** |
| Modulo de Sigilo | **Si**, entra en la v1 (y con el, la cerbatana muere) |
| Drop de los modulos | **~3% por Illager**, sin garantia; el capitan suma **+3%** (~6%) |
| Numeros de partida | Aceptados (§12) |

## 12. Los numeros de partida, para el YAML

Todo esto vive en el balance, no en el codigo. Es el punto de partida, no la palabra final.

| Arma | Numero | Valor |
|---|---|---|
| Arco | Tensado | 16 ticks (vanilla 20; 12 x 1.30) |
| Arco | Velocidad de la flecha | x1.625 de la vanilla (+30 % del 2026-12-08) |
| Arco | Dano a tension plena | x1.04 del vanilla (0.70 -> 0.80 -> +30% del pedido del 2026-12-07) |
| Arco | Movimiento al tensar | x0.45 |
| Arco | Interrupcion | cualquier dano de combate corta el tensado |
| Ballesta | Carga | 15 ticks, sin penalidad de movimiento |
| Ballesta | Dano del perno | x1.40 de la flecha plena |
| Ballesta | Alcance | corto (velocidad baja + caida rapida) |
| Ballesta | Encantamientos | ninguno |
| Colimador | Carga | 20 ticks |
| Colimador | Rampa | 0 a 100% en 40 ticks |
| Colimador | Dano en el tope | x2.5 del dano por tick inicial |
| Colimador | Armadura | ignora 50% a rampa alta |
| Colimador | Lente | 800 de durabilidad = 40 s a rampa maxima |
| Colimador | Golpe del chorro | cada 5 ticks, con el acumulado |
| Tridente | Dano | +25% |
| Tridente | Velocidad | -10% (10% mas lento) |

## 13. Orden de implementacion propuesto

| Ronda | Que | Por que primero |
|---|---|---|
| **A** | Arco: tension nueva, interrupcion por dano, numeros | Es el que el General reporto como problema; el hook es el mas barato |
| **B** | Ballesta: carga rapida sin freno, dano, alcance corto, maldicion | Cierra el contrato de la pistola |
| **C** | Modulos: seis items, mesa de herreria, drop de Illagers | Necesita la ballesta ya cerrada |
| **D** | Colimador: arma, lente, receta, chorro, encantamientos | El mas caro: raycast por tick, rampa, desgaste, render del haz |
| **E** | Preview del §8 | Con A-D hechos, el preview ya tiene que dibujar |

**Nada de esto se empieza sin el visto bueno del General sobre el orden.**

## 14. Lo que sigue abierto

1. **Como se identifica al capitan** de la incursion en cada pata (el estandarte ominoso): hay que
   verificarlo en las fuentes antes de escribir el drop, no adivinarlo.
2. **Los valores exactos** de dano por tick del chorro y de dano del perno: son los dos numeros que
   solo se afinan jugando.
3. **Cuanto gasta el arma** (no la lente): si el Colimador se gasta, a que ritmo.

---

## 15. Estado de la implementacion (2026-12-05)

| Ronda | Que | Estado |
|---|---|---|
| **A** | Arco: ventana de 16, flecha x1.625, dano x1.248 (+20% del 2026-12-07), freno x0.45, corte por dano | **HECHO**, ⊥ playtest |
| B | Ballesta: carga 15 sin freno, perno 1.89/8.7, maldicion, dos manos | **HECHO** (2026-12-07), ⊥ playtest |
| C | Los seis modulos: item unico, mesa de herreria, tinte, stats | **HECHO** (2026-12-07), ⊥ playtest |
| D | Colimador | pendiente |
| **E** | **Preview del arco** (trayectoria + disco, solos y ajenos) | **HECHO**, ⊥ playtest |
| E' | Preview de la ballesta y del Colimador | con sus rondas (B y D) |

**Donde viven los numeros del arco.** En `config/cortescombat-server.toml`, seccion `[bow]`, con
su propio interruptor (`bowRework`, que ademas cae con `combatRework`). `WarhammerTuning` es el
precedente: los numeros de sistema van a `ModConfigSpec`, y el YAML queda para los datos de cada
arma cuando exista el esquema a distancia.

**Deuda escrita, y es una sola.** El bloque `[bow]` **no se sincroniza** al cliente: el cliente
lee su propia copia del archivo, como hace vanila con todo lo que es de cliente. En singleplayer
es literalmente el mismo archivo; en un server con numeros propios, el tiron de la cuerda y el
freno se calculan con los del cliente. La fisica (ventana, velocidad, dano, corte) es del server y
no miente. Se cierra con un mensaje propio cuando exista el esquema a distancia.

**Dos diferencias de 1.20.1, documentadas en el gemelo del mixin:** ahi la flecha se lanza dentro
de `releaseUsing` y sobre `AbstractArrow` (otro objetivo de injection, leido del bytecode), y el
encantamiento Power suma al dano base *despues* del hook, asi que el 80% es exacto sin encantar y
un poco mas alto con Power.

**Y una trampa que costo un arranque:** un `@Redirect` dentro de un metodo de instancia exige
handler de instancia aunque la llamada redirigida sea estatica. El build compila; el arranque no.

**El preview (ronda E) del arco, adelantado a pedido (2026-12-06).** `ProjectilePreview` simula la
caida con los numeros de vanila (drag 0.99, gravedad 0.05, `potencia * 3.0 * factor`), corta en el
primer bloque y **dibuja una linea fina de un pixel** hasta el impacto, mas **un anillo** en el
punto donde cae. Los numeros puros viven en `TrajectoryRules` (con tests); el dibujo es
`ProjectilePreviewRenderer`, una pasada de `RenderType.lines()` en una sola llamada. Lineas y no
particulas: el dueno lo pidio explicito ("una linea fina pixelart") y ademas es lo unico que da una
linea continua. Las llaves son las del §8.7 del brainstorm mas tres de color, en `hud.*` del
`ClientConfig` (once en total: maestro, ajenos, linea, anillo, dos alphas, alcance, separacion y
los tres colores).

**La linea sale del arco, no del ojo.** Un tiro dibujado desde el ojo se proyecta sobre la mira y en
primera persona solo se lee cuando ya cayo. El renderer arranca la linea en el **ancla del item en
la mainhand** (la traslacion del brazo de `ItemInHandRenderer`, espejada si la main es la izquierda)
y **corrige la curva para terminar en el impacto real**: los vertices del medio reciben una
fraccion de la misma traslacion y el punto final queda en el sitio de la flecha.

**Y se rehace por frame.** La version cada dos ticks se veia a saltos mientras la camara seguia; el
tick queda para el estado (potencia, si hay blanco, colores) y la geometria se reconstruye con la
direccion interpolada del frame. El alcance simulado sube a **96 bloques** y el anillo se dibuja
**siempre**, tambien cuando no hay bloque: marca hasta donde llega el tiro, que era el otro
reclamo ("se corta y no me marca si puedo dar").

**El tiro es determinista a carga plena (pedido).** Vanila dispara con `inaccuracy = 1.0` siempre, y
eso es el temblor que el jugador no puede aprender. Ahora el `inaccuracy` sale de la potencia:
**0 a plena** y `6 * (1 - potencia)^2` cuando baja. El anillo del impacto usa la misma cuenta:
`distancia * 0.0075 * inaccuracy * 2` (dos sigmas), con un minimo visible.

**Lo que el preview dice y lo que no.** El radio del anillo es la **incertidumbre**, no la
distancia; la distancia es el largo de la linea. El color dice si hay un cuerpo vivo **en el
camino** (verde fluorescente) o no (anaranjado suave), y el anillo se queda en el suelo: nunca se
pega al cuerpo. Debajo de la potencia minima del arco, o sin flechas, **no se dibuja nada**.

**La linea ajena es solo direccion.** La carga de otro jugador es privada, asi que su trayectoria no
se puede predecir: un tramo gris y tenue desde su ojo dice "va para alla". El anillo gris del **tiro
ajeno** sale cuando la flecha se clava, que es el hecho y no una prediccion, y solo si antes la
vimos volar.

**La ballesta y los seis kits (2026-12-07).** Los numeros de la ballesta viven en
`config/cortescombat-server.toml` (`[crossbow]`: `crossbowRework`, `crossbowChargeTicks` 15,
`crossbowBoltSpeed` 1.89, `crossbowBoltDamage` 8.7, `crossbowMoveFactor` 100) y su tabla pura es
`CrossbowRules`, con la identidad `velocidad x dano base == dano` en un test sobre las siete
filas. **La maldicion no usa `isBookEnchantable`**: esa no existe en 1.21.1 y en 1.20.1 es un
metodo de `ItemStack`, asi que las dos patas cierran la mesa con `Item#isEnchantable` y el yunque
con `Enchantment#canEnchant`. **Los seis kits son un item** (`cortescombat:crossbow_module`) con
el componente `CROSSBOW_MODULE`; la punta de la ballesta y la gema del kit son una segunda capa en
escala de grises tintada por `CrossbowColors`, que devuelve **alfa cero** cuando no hay modulo
(el tinte multiplica RGB y no habia otra forma de apagar la capa). **Se instalan en la mesa de
herreria sin plantilla** (`CrossbowKitRecipe`, tipo `cortescombat:crossbow_kit`): base ballesta +
kit, plantilla vacia, y el resultado es la ballesta que entro con el modulo -- durabilidad y nombre
viajan. Reemplazar devuelve el kit anterior. **Dos ballestas, una en cada mano:** `CrossbowDuel`
reparte el `useItem` de `startUseItem` -- dispara la main si esta cargada, si no la off, y el turno
alterna la carga al sostener el boton. La ballesta cargada de la main se dibuja **en la esquina**
(`CrossbowHoldMixin` contesta que no a `isCharged` en la llamada que la centra). Falta el playtest
de: el tinte de los seis, la mesa, el reemplazo, el ritmo de las dos y el alcance de 1.89.
**Falta:** el playtest (los 16 ticks, la linea, el anillo y la desviacion), y el preview de
la **ballesta** y del **Colimador**, que necesitan sus armas (rondas B y D).
