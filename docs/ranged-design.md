# Ranged: el reparto y el disparo (2026-11-30, rev 2026-12-04) -- DISENO PROPUESTO (v3)

> **Estado: propuesta, sin aprobar y sin codigo.** Los numeros son proporciones; los valores van al
> balance YAML, como todos los demas.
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
| **Colimador** | **Ametralladora / arma de apoyo** | Plantado, sostenido, castiga al que se queda quieto |

**El Colimador es el arma de supresion**, no el laser de fantasia: se planta, enfoca y **castiga al
que se queda en el campo abierto**. Su coste no es el escenario (eso era lo situacional): es que
**no puede moverse**. Es el unico del cuarteto que gana por **posicion estatica**, y el unico que un
cuerpo a cuerpo alcanza sin que pueda huir.

---

## 1. La regla: **un verbo por arma**

| Arma | Su verbo | La decision que toma el jugador |
|---|---|---|
| Arco | **La presion** | Disparo rapido y barato y me quedo expuesto |
| Ballesta | **El modulo** | Que le instalo antes de salir; adentro del combate es el arma honesta |
| Arcabuz | **La mecha** | Preparo con tiempo y municion, o no disparo |
| Colimador | **La fidelidad** | Me planto y mantengo el foco sobre el blanco, o no pego |
| Tridente | **El retorno** | Lo tiro (y me quedo sin arma) o lo guardo |

---

## 2. La prueba de solapamiento

| Arma | Lo que solo ella puede decir |
|---|---|
| **Arco** | "Puedo presionar a media distancia sin parar: disparo rapido y no me quedo sin nada." |
| **Ballesta** | "Puedo pegar el golpe mas fuerte de corta distancia y soy el unico que se configura." |
| **Arcabuz** | "Puedo romper la pared y pegarle a tres a la vez." |
| **Colimador** | "Puedo castigar a cualquiera que se quede quieto, y mi disparo no viaja." |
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
| **Colimador** | 4 (**no puede moverse**) | 5 | 5 | 2 | haz que **ignora armadura** | quietud | **acercarse**: no puede huir |
| **Tridente** | 2 | 2 | 3 | 2 | 1, y vuelve | durabilidad | el retorno lo deja sin arma |
| **Bola de nieve** | 1 | 2 | 2 | 3 | empujon, sin dano | 16 por stack | ignorarla: no mata |
| **Pocion** | 1 | 2 | 1 | 2 | area + estado | ingredientes | no estar en el charco |

---

## 4. El triangulo

| | Le gana a | Por que |
|---|---|---|
| **Arco** | Ballesta | Manteniendo la distancia: el perno no llega |
| **Ballesta** | Arco | Acercandose: cada golpe le corta el tensado |
| **Colimador** | Los dos | En campo abierto: el haz no viaja y no se esquiva |
| **Cualquiera** | **Colimador** | **Acercandose**: esta plantado y no puede huir |

El Colimador es el mas fuerte **a distancia** y el mas fragil **de cerca**. Los otros dos se pelean
posicion; el Colimador **te obliga a entrar**. Ese es su trato.

---

## 5. El arco: **el rapido y fragil**

| Numero (proporcion) | Valor propuesto | Por que |
|---|---|---|
| Tensado | **~12 ticks** (vanilla 20) | "Rapidamente tensable": se siente dinamico |
| Velocidad de la flecha | **~1.25x la vanilla** | Menos caida y menos tiempo de vuelo: media distancia comoda |
| Dano a tension plena | **~70% del vanilla** | El nerfeo que paga la cadencia |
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

### 6.3 De donde salen

**Todos los Illager** los sueltan, como rareza (mismo pool, tirada baja). El origen del arma hace
juego con la maldicion: los Illager maldicen la ballesta para que no se encante, y son los que
guardan los modulos.

**El grupo, en el codigo:** el tag `EntityTypeTags.RAIDERS` -- **verificado que existe en las dos
patas** (`ILLAGER` solo esta en 1.21.1). Ojo: `RAIDERS` incluye al Ravager y a la Bruja, que no son
Illager; si el General quiere solo Illagers, se filtra en el handler.

---

## 7. El Colimador: **el arma de apoyo**

**El verbo: la fidelidad.** No hay luz que buscar ni escenario que elegir: lo que hay es **un punto
que hay que mantener sobre el blanco**. Es el unico del cuarteto que premia **seguir apuntando**, no
disparar.

### 7.1 La mecanica

1. **Enfocar** (mantener): el foco sube mientras **la mira esta sobre una entidad**. Si el blanco
   sale del punto, el foco **decae** (no se resetea de golpe): perderlo cuesta, pero no borronea.
2. **Plantarse**: mientras enfoca, el jugador **no se mueve** (o se mueve muy poco). Es el coste,
   y no depende del mundo: depende de la posicion.
3. **Soltar**: sale el haz, **instantaneo** (no hay tiempo de vuelo: por eso le pega a quien corre).
   El dano va de ~40% (foco cero) a 100% (foco pleno).
4. **A foco pleno, ignora ~50% de la armadura.** La luz no ve el hierro, y es la respuesta del
   reparto al melee acorazado del mod.
5. **Cooldown** ~25 ticks. Sin sobrecalentamiento ni luz: dos capas de castigo eran demasiado.

**La fantasia visual:** una lente de amatista montada en cobre y vidrio, el mismo lenguaje del
catalejo y de la geoda. El haz es una linea fina y caliente, no un laser de neon: **luz de sol
concentrada**, aunque no necesite sol para funcionar.

### 7.2 Sus encantamientos (propios)

El Colimador no acepta los encantamientos del arco ni de la ballesta: tiene **su familia**, como el
resto de las armas del mod tiene la suya.

| Encantamiento | Que hace | Por que existe |
|---|---|---|
| **Prisma** | El haz rebota una vez en una superficie solida | Girar una esquina sin exponerse; la vieja idea del prisma, ahora como encantamiento |
| **Difraccion** | Tres haces en abanico, cada uno mas debil | Volumen a costa de precision |
| **Foco profundo** | El foco llega mas alto y decae mas lento | Premia al que aguanta; el techo de dano sube |
| **Lente limpia** | El cooldown se reduce a la mitad | El unico que hace al Colimador "rapido" |

**Por que no hay "sobrecalentamiento" como encantamiento:** el cooldown ya es el castigo; un
encantamiento que lo quita se llama `Lente limpia` y es un techo, no un sistema.

### 7.3 Como se resuelve (server, no cliente)

El foco lo avanza **el servidor**: cada dos o tres ticks hace el mismo raycast que el preview del
§8 y sube o baja el foco segun si la mira esta sobre una entidad. El cliente **predice para
dibujar** (el anillo de foco, el color del disco), como ya hace con la carga. Si el cliente y el
servidor discrepan, gana el servidor, y el jugador lo ve en el anillo.

---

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
| El foco del Colimador | Server: raycast con cadencia (2-3 ticks) + estado en el jugador | El cliente predice para dibujar |
| Haz instantaneo | `ClipContext` en el server | Raycast, no proyectil |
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

## 11. Decisiones abiertas

1. **El Colimador: el foco exige la mira sobre el blanco (recomendado), o solo exige aguantar?**
   La primera es el verbo nuevo; la segunda es una carga mas.
2. **A foco pleno, cuanto de armadura ignora?** (recomiendo 50%: es su identidad, no un extra).
3. **Los seis modulos: entra Sigilo o lo dejamos para despues?** (cubre el hueco de la cerbatana)
4. **La tirada de los modulos en los Illager**: que tan raro (recomiendo ~3% por Illager, con
   garantia en el capitan de la incursion).
5. **Numeros de partida**: arco 12 / x1.25 / x0.7 / x0.45; ballesta 15 / x1.4 / alcance corto;
   tridente +25% dano y 10% mas lento; Colimador foco ~24 ticks, cooldown ~25.
6. **El encantamiento Prisma**: rebote de verdad (raycast reflejado) o solo visual? El rebote real
   es sincronizable pero hay que resolverlo en el server, no en el cliente.