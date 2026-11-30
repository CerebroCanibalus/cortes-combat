# Ranged: el reparto y el disparo (2026-11-30) -- DISENO PROPUESTO

> **Estado: propuesta, sin aprobar y sin codigo.** Los numeros de aca son proporciones, no
> valores: los valores van al balance YAML (`config/cortescombat/weapons/*.yaml`), como todos los
> demas. Lo que se verifica en este documento es **el reparto** (que ninguna arma haga el trabajo de
> otra) y **la forma de disparar**.
>
> Viene de `docs/ranged-brainstorm.md` (§1-8) y de las respuestas del General del 2026-11-23.

---

## 1. La regla que evita el solapamiento: **un verbo por arma**

Cinco armas a distancia con cinco sistemas distintos son cinco tutoriales. La regla del proyecto
("intuitivo para cualquiera, con profundidad que aparece al aprenderlo") se traduce en una sola
frase:

> **Cada arma a distancia tiene UN verbo propio, y ese verbo es todo lo que hay que aprender de
> ella.** Si dos armas comparten verbo, una sobra.

El verbo no es el dano: es **la decision que el arma te obliga a tomar**.

| Arma | Su verbo | La decision que toma el jugador |
|---|---|---|
| Arco | **La tension** | Suelto rapido y flojo, o aguanto y pego fuerte (y me quedo quieto) |
| Ballesta | **La recarga** | Me expongo dos etapas para tener un tiro que mata |
| Arcabuz | **La mecha** | Preparo el tiro con tiempo y municion, o no disparo |
| Colimador | **El enfoque** | Aguanto el pulso para tener el haz, y pago el sobrecalentamiento |
| Tridente | **El retorno** | Lo tiro (y me quedo sin arma hasta que vuelve) o lo guardo |

Todo lo demas (dano, alcance, cadencia) son **consecuencias** del verbo, no sistemas aparte.

---

## 2. La prueba de solapamiento: una frase que solo uno puede decir

Antes de la tabla, la prueba. Cada arma tiene que poder decir algo que **ninguna otra** puede decir.
Si dos dicen lo mismo, una de las dos no tiene identidad.

| Arma | Lo que solo ella puede decir |
|---|---|
| **Arco** | "Puedo seguir disparando para siempre: sin municion, sin recargar, sin enfriarme." |
| **Ballesta** | "Puedo matar de un solo golpe a cuarenta bloques." |
| **Arcabuz** | "Puedo romper la pared y pegarle a tres a la vez." |
| **Colimador** | "Puedo pegarle a alguien que corre, porque mi disparo no viaja." |
| **Tridente** | "Puedo pegar en el cuerpo a cuerpo y a distancia con la misma arma." |
| **Bola de nieve** | "Puedo interrumpir a alguien sin hacerle dano." |
| **Pocion arrojadiza** | "Puedo negar una zona sin estar parado en ella." |

**Resultado de la prueba:** con las siete no hay dos frases iguales. **La honda sobra** (diria
"puedo molestar barato", que ya dice la bola de nieve) y **la cerbatana es opcional** (diria "puedo
matar sin que sepa de donde", que hoy no dice ninguna: es el unico hueco real del reparto).

---

## 3. La matriz del reparto

Escalas de 1 a 5, **relativas entre si** (no son numeros de gameplay; los numeros van al YAML).
"Compromiso" = cuanto tiempo estas expuesto por un disparo. "Contra-juego" = que hace el otro.

| Arma | Compromiso | Alcance | Precision | Cadencia | Payload | Coste | Contra-juego |
|---|---|---|---|---|---|---|---|
| **Arco** | 2 (tensar frena) | 4 | 5 al tensar / 2 al soltar | 3 | 1 flecha | ninguno | acercarse: tiene rango minimo |
| **Ballesta** | 5 (recarga de dos etapas) | 5 | 3 (dispersa) | 1 | 1 perno que atraviesa | tiempo | forzar el fallo; mientras recarga esta vendida |
| **Arcabuz** | 4 (mecha) | 3 | 2 | 1 | area + estructuras | Firestone | acercarse mientras ceba |
| **Colimador** | 3 (enfoque) | 5 | 5 | 2 (cooldown + sobrecalentamiento) | haz puntual | ninguno | romper la linea de vision |
| **Tridente** | 2 | 2 | 3 | 3 | 1, y vuelve | durabilidad | el retorno lo deja sin arma |
| **Bola de nieve** | 1 | 2 | 2 | 3 | empujon, sin dano | 16 por stack | ignorarla: no mata |
| **Pocion** | 1 | 2 | 1 | 2 | area + estado | ingredientes | no estar en el charco |
| *(Cerbatana)* | 1 | 3 | 2 | 4 | estado + silencio | dardos | el veneno tarda |

**Lectura de la matriz:** no hay dos filas iguales, y las tres armas "grandes" (arco, ballesta,
colimador) se separan por los tres ejes que importan: **compromiso** (2 vs 5 vs 3), **precision**
(5 vs 3 vs 5, pero el arco depende de la carga y el colimador no) y **cadencia** (3 vs 1 vs 2). El
arco y el colimador empatan en precision a proposito: se separan por el **tiempo de vuelo** (la
flecha viaja, el haz no), que es el eje que la tabla no puede mostrar y el que define al Colimador.

---

## 4. El arco: como se dispara (rediseno)

**El diagnostico:** el disparo de vanilla tiene **un solo verbo** -- mantener y soltar. No hay
decision en ningun momento: la carga solo espera, el piso es el mismo, el movimiento no cuesta y el
rango no importa.

### 4.1 La maquina de estados

1. **Apretar**: empieza el tensado. El jugador **frena** (sin sprint, velocidad reducida) mientras
   el arco esta tensado. Es el coste visible del verbo.
2. **Tension**: dos zonas, no un continuum.
   - **Suelto** (por debajo del umbral): **tiro rapido**. Sale enseguida, con dano bajo y
     dispersion grande. Es el boton de panico: castiga una retirada, no mata.
   - **Tenso** (umbral o mas): **tiro pleno**. Dano completo, dispersion casi nula.
3. **Fatiga**: aguantar tenso **no es gratis**. Pasado un tiempo, la mano tiembla (la dispersion
   crece, y se ve en la nube de puntos del §8) y pasado un poco mas el arco **se suelta solo**, con
   el tiro flojo. El vanilla deja aguantar para siempre; esto convierte "esperar" en una decision.
4. **Soltar**: dispara. Y suelta el jugador: durante unos ticks despues del disparo no puede
   esprintar (**seguimiento del disparo**).
5. **Apoyar** (click derecho): mientras el arco esta tensado, el especial lo **afirma**: se planta,
   no se mueve, y la dispersion baja mucho. Es la eleccion "precision o movilidad" en un boton, y
   se ve en tercera persona (pose nueva, `BodyPoses`).

### 4.2 Lo que esto arregla (mapeado al reporte del General)

| Lo que hoy pasa | Lo que cambia |
|---|---|
| El arco no arriesga nada | Tensar frena y el aliento se agota: **aguantar es una decision** |
| El arco es bueno a cualquier distancia | **Rango minimo**: dentro de N bloques la flecha sale debil (y el disco del §8 lo pinta en rojo apagado) |
| El disparo no tiene momentos | **Dos salidas**: suelto (rapido, flojo) y tenso (lento, pleno) |
| El arco no tiene identidad | **El unico sostenido**: no tiene municion, ni recarga, ni enfriamiento. Su coste es *tiempo y quietud* |

### 4.3 Por que el §8 puede ser exacto con esto

La flecha de vanilla sale a `power x 3.0` con gravedad 0.05 y arrastre 0.99, y el cliente ya conoce
la carga. **Si el rework cambia el dano y el alcance pero NO la velocidad de salida, el preview del
§8 calcula la misma parabola que el servidor** y no miente. Si se tocara la velocidad, el preview
necesitaria un numero nuevo del balance y dejaria de ser exacto.

> **Regla de diseno que sale de esto: el arco se rebalancea en dano y en alcance, nunca en
> velocidad.**

---

## 5. La ballesta: como se dispara (rediseno)

**El diagnostico:** la ballesta tiene **un verbo a medias**: cargar (mantener) y disparar. La
recarga es una espera opaca -- no se ve, no se puede interrumpir, y el castigo de esperar se puede
esquivar con nueve ballestas en la hotbar.

### 5.1 La maquina de estados

1. **Tensionar** (etapa 1, mantener): la cuerda va atras. Se ve en el modelo (item property, como la
   mecha del arcabuz).
2. **Montar** (etapa 2, mantener): el perno entra en la guia. Recien aca el arma esta **cargada**.
   Si se suelta a mitad, queda **a medio montar**: mas rapido de terminar, pero no dispara.
3. **Disparar** (click): instantaneo. No hay tensado: por eso la ballesta es de un golpe.
4. **Recargar** (despues del disparo): vuelve a etapa 1. **Se puede interrumpir y retomar** --
   igual que la mecha del arcabuz -- asi que llevar una ballesta cargada es una decision de
   inventario **visible**, no un truco.
5. **Perno pesado** (especial, click derecho estando cargada): un unico disparo mas lento, que
   **atraviesa** y empuja. Es el especial del arma, y su coste es el mismo cooldown del tiro normal
   mas el tiempo de apuntar.

### 5.2 Lo que esto arregla

| Lo que hoy pasa | Lo que cambia |
|---|---|
| La recarga es una espera opaca | **Dos etapas visibles**, interrumpibles y retomables |
| El exploit de la hotbar decide la cadencia | La recarga es del **jugador** (el cooldown duro del mod), no del stack: nueve ballestas cargadas no disparan mas rapido |
| La ballesta no tiene retorno por su coste | **Un tiro que mata**: el perno pega mas que la flecha plena y atraviesa |
| La ballesta es "el arco pero peor" | **Es el unico de un golpe**: nadie mas puede matar a cuarenta bloques de una |

---

## 6. El resto del reparto (lo que NO se toca de fondo)

- **Arcabuz**: ya tiene su verbo (la mecha) y su contra-juego (acercarse mientras ceba). Lo unico
  que cambia es que su disparo **entra en el mismo sistema de cooldown duro** que el resto, si no
  lo hace ya.
- **Colimador**: su verbo es el enfoque; su identidad es **no tener tiempo de vuelo**. Las tres
  caras (Foco, Prisma, Diafragma) no son tres verbos: son tres **alcances del mismo verbo**
  (punto, rebote, abanico). Su castigo es el sobrecalentamiento, visible en la barra de carga.
- **Tridente**: su verbo es el **retorno**. Es el unico puente cuerpo a cuerpo / distancia, y por
  eso su `WeaponProfile` tiene cono *y* lanzamiento. Lo que hay que decidir es si el lanzamiento
  entra en el cooldown duro del mod (recomiendo que si) y si su dano de lanzamiento sale del cono
  o de la tabla.
- **Bola de nieve, huevo, pocion**: no son armas, son **utilidad**. Su unico ajuste es que su
  cadencia entre en el cooldown duro (hoy se pueden spamear). No se les agrega dano: su frase es
  "interrumpir", no "matar".
- **Cerbatana (opcional)**: el unico hueco real del reparto es "matar sin que se sepa de donde". Es
  un arma de **estado + silencio**: dardo que aplica veneno o lentitud, sin sonido de disparo y sin
  tracer visible. Si entra, entra **sin dano directo** (el dano lo hace el estado), para no pisar
  al arco.

---

## 7. Lo que hace falta en el codigo (mapa, no compromiso)

| Pieza | Donde | Nota |
|---|---|---|
| Daño y rango del arco/ballesta por carga | Handler nuevo al estilo `SwordRebalance` (el mod ya rebalancea vanilla por **delta**, no por tabla) | **No hay `ProjectileShootEvent` en NeoForge 21.1.250** (verificado); el evento de proyectil que existe en **las dos patas** es `ProjectileImpactEvent` (el renombrador de paquetes lo vuelve portable) |
| Freno al tensar, fatiga, seguimiento | Server: velocidad del jugador mientras `isUsingItem`; cliente: la nube de puntos | Son estado del jugador, no del item |
| Dos etapas de la ballesta | Item property + estado en el jugador | El arcabuz ya tiene mecha y `ArcabuzModelProperties` como precedente |
| Datos por arma | Balance YAML (packs) | Ya acepta ids ajenos: `minecraft:bow`, `minecraft:crossbow` entran como entradas |
| Cono de tiro / dispersion | El §8 (`hud.projectilePreview`) | El ancho de la nube ES la dispersion |
| Pose de 3ª persona del arco tensado y del apoyar | `BodyPoses` | Ya existe para el astil |
| Especial del arco (apoyar) y de la ballesta (perno pesado) | `SpecialInputHandler` + `SpecialType` | Mouse **o tecla**: el reparto ya funciona con los dos |

**Riesgo tecnico unico:** el freno al tensar y la fatiga son **server-side** (el cliente nunca
decide), y el freno se aplica sobre la velocidad del jugador: hay que no pisar `TrabazonSprintMixin`
ni el sistema de sprint del mod.

---

## 8. Descartes (con el motivo)

- **Honda**: su frase la dice la bola de nieve. Sobra.
- **Zoom / FOV propio**: el mod ya tiene `ChargeFovEffect`; un segundo sistema compite con las
  opciones de accesibilidad.
- **Municion consumible como sistema**: convierte la cadencia en gestion de inventario, que es
  exactamente el problema de la ballesta vanilla.
- **Escopeta / corto alcance**: el mod ya tiene el cuerpo a cuerpo; un arma de distancia que premia
  estar pegado borronea las dos cosas.
- **Recarga "en el cinturon" o automatica**: es la hotbar otra vez con otro nombre.

---

## 9. Decisiones abiertas

1. **El freno al tensar (A1): cuanto frena?** Recomiendo velocidad x0.6 y sin sprint. Es lo que hace
   que acercarse al arquero sea una amenaza real.
2. **La fatiga: entra en la v1?** Recomiendo si, con auto-soltar a los ~3 s. Sin ella, "aguantar
   para siempre" sigue siendo gratis y el verbo no existe.
3. **El rango minimo del arco: cuantos bloques?** Recomiendo 6-8. Menos, no se siente; mas, el arco
   deja de servir en interiores.
4. **La cerbatana: entra al reparto?** Es el unico hueco de identidad real, pero es un arma nueva
   entera (item, receta, textura, efecto). Recomiendo **no** en esta ronda.
5. **El tridente: el lanzamiento entra al cooldown duro?** Recomiendo si: hoy es el unico
   "proyectil" que se puede spamear.
6. **El "apoyar" del arco es el especial, o es un modificador de la mira?** Recomiendo especial:
   ocupa el click derecho que el resto de las armas ya usa, y se ve en tercera persona.