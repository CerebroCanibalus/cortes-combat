# Ranged: brainstorm (2026-11-20) -- SIN CODIGO

> **Estado: ideas, no diseño cerrado.** Nada de lo que aca se dice esta implementado ni
> comprometido. Es el material para decidir antes de escribir la primera linea del pendiente #15.
>
> **Fuentes (web):** el buscador ARGOS devolvio "no usable results" con los proveedores
> alcanzables, asi que la busqueda se hizo con el buscador de reserva y las fuentes van citadas:
> [Minecraft Feedback, "Rebalancing Bows and Crossbows"](https://feedback.minecraft.net/hc/en-us/community/posts/360043237151-Rebalancing-Bows-and-Crossbows),
> [BisectHosting, comparativa bow vs crossbow 2025](https://www.bisecthosting.com/blog/minecraft-bow-vs-crossbow-stats-which-is-better),
> [4NetPlayers, guia de combate a distancia 2025](https://www.4netplayers.com/en/blog/minecraft/minecraft-ranged-combat-bow-crossbow-trident).
> Lo que dice la comunidad es **sintoma**, no verdad de diseno: se usa para elegir que problema
> merece arreglo, no para copiar la solucion de un foro.

---

## 1. Los problemas reales que la gente reporta

1. **Arco y ballesta son el mismo arma con distinta recarga.** El hilo de Minecraft Feedback lo
   dice con todas las letras: "bows and crossbows are too similar as weapons". El arco carga y
   dispara; la ballesta carga, espera, y dispara. La decision del jugador es de inventario, no
   de combate.
2. **La ballesta sin encantar no justifica su coste.** Es mas cara, mas lenta descargada y su
   Dano medio es menor que la del arco. Lo que la hace buena son los encantamientos, no el arma.
3. **El "rate of fire" de la ballesta es un exploit de hotbar.** Llenar la barra de ballestas
   precargadas convierte un arma lenta en un arma de un tiro por tick. El feedback oficial ya
   proponia descargar las que no estan en la mano. Es la prueba mas clara de que su cadencia no
   esta gobernada por el arma, sino por el inventario.
4. **Dano inconsistente.** La ballesta sin encantar a veces mata en dos golpes y nunca en cuatro;
   el arco siempre en tres. La consistencia del arco es una virtud oculta: el jugador puede
   aprender el numero. La inconsistencia de la ballesta quita esa posibilidad.
5. **Los picos de encantamiento hacen el balance inutil.** Power V + critico llega a ~12,5
   corazones; Multishot convierte un tiro en tres. Al final la conversacion no es "que arma uso",
   es "que encantamiento tengo".
6. **La mira miente sobre el proyectil.** La cruz senala el centro, pero la flecha cae, tarda en
   llegar y un blanco en movimiento puede salir del camino despues del disparo. El HUD del mod ya
   es honesto con el cuerpo a cuerpo (el cono, el alcance, la cadencia); con el proyectil no
   puede serlo today.

## 2. Lo que NO se puede romper

Estas son las reglas del proyecto, no preferencias:

| Regla | Consecuencia para el ranged |
|---|---|
| **Cooldown duro** | La cadencia la decide el arma, no el numero de ballestas en la barra ni el tick del click. |
| **La carga suma, nunca resta** | Si la ballesta tiene carga, el piso de dano se fuerza en codigo. |
| **Click derecho = movimiento especial por arma** | El zoom, el "enfocar" o el "preparar perno" van ahi, no en el mouse hardcodeado. |
| **El cono es la medida del cuerpo a cuerpo** | DESIGN 6bis deja los proyectiles **fuera** del cono. Meterlos adentro obliga a rebalancear todo el ranged en el mismo commit. |
| **El cliente nunca decide** | El servidor resuelve el disparo, el dano y la trayectoria; el cliente predice para dibujar. |
| **Dos indicadores separados** | Carga (bajo la cruz) y cooldown (barra lateral) no se mezclan, tambien en un arma de distancia. |
| **Ningun numero hardcodeado de gameplay** | Va en data component o en el balance YAML, para que un mod externo no rompa la carga. |
| **Un payload nuevo es opcional y pregunta el canal** | La leccion de la ronda 9: un canal obligatorio tumba la conexion con un jar anterior. |

**La pregunta de arquitectura que hay que responder primero:** los proyectiles hoy estan fuera
del sistema. Las tres salidas son

- **(A) reintegrarlos** al cono y al cooldown duro: coherente con el resto del mod, pero es un
  cambio grande y toca todo el ranged de una vez;
- **(B) dejarlos fuera y arreglar solo la ballesta**: barato, pero el arma nueva seguiria siendo
  una isla;
- **(C) camino medio**: el *disparo* entra al cooldown duro y a la mira reactiva, pero el
  *proyectil* sigue siendo vanilla (gravedad, colision). Es la que recomiendo para un primer
  corte: resuelve el exploit de la hotbar y la mira que miente, sin reescribir el vuelo.

## 3. Palancas para el arco

| Palanca | Que problema arregla | Coste / riesgo |
|---|---|---|
| **Carga con intencion**: mantener el boton tensa y soltar dispara, con piso de dano | El arco hoy no decide nada durante la carga | Cambia el autoataque del mod (que carga y dispara con la misma mano). Hay que decidir si el arco es la excepcion. |
| **Cooldown duro compartido** con el resto de armas | El arco dispara tan rapido como carga; no hay ritmo propio | Necesita un perfil de carga nuevo y su barra; el HUD ya esta preparado para dos cargas. |
| **Dano consistente por "tier de tension"**, con critico como recompensa por tiempo, no por azar | Los picos de Power V + critico | Toca los 42 encantamientos: los que hoy son multiplicativeos hay que reescribirlos. |
| **Flecha como recurso de ciclo cerrado** (se gasta al disparar, se regenera al recoger) | El inventario como sistema de cadencia | Es la misma idea que la comida del mod; hay que no repetir el bug del archivo YAML que pisaba lo que el jugador edito. |
| **Mira que anuncia el alcance real del tiro** con la carga actual | La mira miente sobre la caida | Es client-only y encaja con la crosshair reactiva que recien se implemento. |

## 4. Palancas para la ballesta

| Palanca | Que problema arregla | Coste / riesgo |
|---|---|---|
| **Descargar al guardar / al cambiar de slot** | El exploit de la hotbar de ballestas precargadas | Es un cambio de comportamiento vanilla visible para el jugador; hay que anunciarlo en el tooltip. |
| **Un solo "perno listo" por arma**, con recarga gobernada por cooldown | La cadencia deja de depender del inventario | Rompe el flujo de "tengo 9 ballestas"; es la decision mas politica del rework. |
| **Multishot como especial del click derecho**, no como encantamiento pasivo | El pico de tres flechas por tiro | Hay que mover un encantamiento de vanilla al sistema de especiales del mod (son registros Java, no datos). |
| **Piercing como "atravesar conos"**, no como atravesar entidades | Darle una identidad que no sea dano | Solo tiene sentido si el proyectil entra al sistema de cono (opcion A). |
| **Dano base mas alto y menor dependencia de encantamientos** | La ballesta sin encantar no sirve | Hay que rebalancear Power sobre ballesta por separado. |

## 5. El arma nueva: **el Colimador** (nombre provisional)

**Fantasia:** una amatista no dispara: *enfoca*. Tres caras del cristal actuan como espejos y
concentran la luz en un punto. Es un rifle de francotirador **disenado para Minecraft**: no tiene
mira telescopica, no tiene balas, no tiene retroceso de arma de fuego. Lo que tiene es un **haz
de luz que tarda en formarse**, y un castigo claro por perder la paciencia.

**Por que no es el arcabuz:** el arcabuz es un cano de mano -- proyectil lento con gravedad,
mecha, municion de Firestone, bayoneta y explosion de asedio (Mungus). El Colimador es lo
contrario: **haz instantaneo, sin gravedad, sin area, sin romper bloques**, y con un punto debil
en vez de una explosion. Si los dos se parecen, sobra uno.

### Mecanica propuesta (numeros de partida, no compromiso)

- **Ataque principal (click izquierdo): disparo de precisión.** Alcance ~24 bloques, cono ~1,5
  grados, dano base ~6.0 (3 corazones) con bonus x1,5 si el impacto es en la cabeza. Sin caida:
  el rayo llega donde la mira dice, que es exactamente el problema del arco que queremos arreglar.
- **"Enfoque" es la carga.** ~30 ticks (1,5 s) para llegar al dano completo. Suelto antes, el rayo
  sale mas debil pero sale: la carga **nunca resta**, el piso se fuerza en codigo. La barra de
  carga de siempre muestra el enfoque; no se inventa una segunda barra.
- **Cooldown duro ~50 ticks** entre disparos, con la misma barra lateral que el resto de armas.
- **Tres caras del cristal** (el "espejo" convertido en mecanica), se cambian con el boton
  secundario:
  1. **Foco** -- el disparo de precision descrito arriba.
  2. **Prisma** -- el rayo rebota **una vez** en un bloque solido y puede girar una esquina. Dano
     menor; sirve para pelear sin exponerse.
  3. **Diafragma** -- rafaga de tres rayos debiles en abanico de 6 grados; el mismo cooldown.
- **Sobrecalentamiento:** despues de 4 disparos el cristal tarda ~3 s en enfriarse. Es el
  castigo por spam y la razon para no ser un arcabuz. Se muestra con el color del bracket, no con
  un widget nuevo.
- **Amatista como material:** se fabrica con amatista y algo que justifique el "espejo" (vidrio
  o cuarzo). Su rareza temprana cuida que no aparezca en el primer dia.

### Lo que la hace encajar con el mod

- Entra en `WeaponFamily` con su perfil, su textura y su fila del balance YAML, igual que los
  guanteletes.
- Su especial es el cambio de cara, en `SpecialInputHandler` (mouse **o tecla**, nunca hardcodeado
  al click).
- Su "cabeza" y su "cono" son datos del servidor; el cliente solo dibuja lo que el servidor
  resolvio.
- La crosshair reactiva recien hecha sirve para que el foco del disparo se lea: ocho segundos al
  apuntar y treinta despues de un impacto de combate. No hace falta un HUD nuevo.

### Alternativas descartadas por ahora

- **Rebote multiple tipo laser:** se ve bien en un video, es un infierno de sincronizar y no tiene
  respuesta defensiva clara. Una cara que rebota **una** vez alcanza.
- **Munición de amatista consumible:** convierte la precision en gestion de inventario, que es
  justo el problema de la ballesta que queremos evitar.
- **Mira telescopica / FOV propio:** el proyecto ya tiene `ChargeFovEffect`; un segundo sistema de
  FOV competiria con el primero y con las opciones de accesibilidad.

## 6. Decisiones que faltan

1. **Camino A, B o C** del apartado 2 (reintegrar al cono / arreglar solo ballesta / camino
   medio). Recomendacion: **C**.
2. **¿Descargar las ballestas al cambiar de slot?** Es la decision mas visible y la que mas
   quejas puede generar si no se avisa.
3. **¿El Colimador es de una o dos manos?** `HandPolicy` dice hoy que dos manos son alabarda,
   arcabuz y mazo. Un rifle de precision pide dos; pero el duelo del mod ya es delicado.
4. **¿Las tres caras son el especial o son tres armas?** Un especial con tres estados es mas
   barato de mantener; tres armas dan tres items en el creativo y tres recetas.
5. **¿Sobrecalentamiento o cooldown largo?** Los dos evitan el spam; el sobrecalentamiento anade
   una variable que el jugador tiene que aprender.
6. **¿Dano de cabeza?** Vanilla ya lo tiene para proyectiles; aca habria que definirlo en el
   servidor para que no sea una decision del cliente.

## 7. Riesgos que hay que cerrar antes de codificar

- **Dos patas:** todo lo nuevo nace portable (las tres facades y `ModPlatform` existen para eso),
  con su gemelo en `src/v120`. El server 1.20.1 real arranca antes de dar nada por cerrado.
- **Red:** cualquier mensaje nuevo va al final del enum y es opcional en las dos direcciones;
  el que lo manda pregunta `hasChannel` primero.
- **HUD:** la barra de carga ya esta a su techo de campos en el payload de estado; si el
  Colimador necesita un numero nuevo, va en mensaje propio.
- **Encantamientos:** los 42 actuales estan escritos para cuerpo a cuerpo; los que dependan de
  durabilidad no aplican a armas que no se gastan (leccion de los guanteletes).
- **Tests:** la logica de las tres caras, el sobrecalentamiento y el cono de precision tienen que
  ser clases puras y testeables sin Minecraft, como `ConeMath` o `GloveCombo`.

---

## 8. Plan de visuales y prediccion de impacto (2026-11-22) -- IMPLEMENTADO PARA EL ARCO

> **Estado (2026-12-06): la mitad del arco esta hecha, con otro lenguaje visual.** `ProjectilePreview`
> + `TrajectoryRules` + `ProjectilePreviewRenderer` y las llaves del §8.7 estan en el mod, pero
> el dueno **rechazo los puntos y el disco**: lo que se dibuja es **una linea fina de un pixel que
> sale del arco en la mainhand** y un **anillo** en el impacto (ver `docs/ranged-design.md` §15). El
> §8.2 de abajo queda como la idea que fue; la decision vigente es la linea. La ballesta y el
> Colimador esperan sus armas (rondas B y D).

> **No hay codigo todavia.** Esto es lo que hay que decidir antes de escribir la primera clase.
> El pedido del General: "mejorar los visuales y mostrar donde caera tu proyectil".

### 8.1 El problema que resuelve

Un proyectil de vanilla miente dos veces: la mira senala el centro pero la flecha **cae** con la
gravedad, y ademas tarda en llegar, asi que un blanco que se mueve ya no esta ahi. El jugador no
puede aprender el arma porque nunca ve la relacion entre "donde apunte" y "donde cayo". El HUD del
mod ya es honesto con el cuerpo a cuerpo (cono, alcance y cadencia reales); el disparo es el unico
sitio donde todavia se confia en la cruz.

**Lo que se quiere no es una mira mas grande, es una promesa que el servidor pueda cumplir.**

### 8.2 El lenguaje visual: puntos sueles y un disco, sin cajas

**La referencia (PTP, `maDU59/ProjectilesTrajectoryPreview`):** dibuja la trayectoria como puntos
en el mundo y resalta la zona de impacto con una **caja** de debug (`RenderType.debugFilledBox` y
`renderLineBox`), con color y alpha configurables por separado. Es buena referencia de **que**
informar y mala de **como**: una caja es un rectangulo opaco pegado a una superficie, y a cuarenta
bloques se lee como un bloque raro. El mod ademas tiene un handshake para que no funcione en
servidores sin el mod, por anti-cheat.

**Lo que se decide (General, 2026-11-23):** la misma informacion, con dos elementos y sin ruido de
geometria.

1. **La trayectoria COMPLETA, en puntos.** No un arco corto: la caida entera, que es lo que hay
   que ver para entender el arma. Pero los puntos son **muy transparentes y suaves**: no una linea,
   no una polilinea, una nube de puntos que se desvanecen. El punto no es un pixel: es un quad
   chico con gradiente radial, con alpha bajo.
2. **El disco difuminado** en el punto de impacto. Quad orientado a camara, gradiente radial,
   mezcla aditiva, sin escritura de profundidad. Se lee como una **luz**, no como un bloque.
3. **El disco solo aparece cuando el arma se puede disparar.** Un disco que dice "aca va a caer"
   cuando el arma no puede tirar es ruido, y el jugador ya sabe que no tiene perno.

**La distancia no es un numero ni un radio reservado: es la propia trayectoria.** Los puntos se
esparcen a lo largo del camino, asi que el largo de la nube ES la distancia, y se mueve solo con
la carga y con el arma. El radio del disco queda libre para la **dispersion**.

### 8.3 El disco es reactivo: dos canales, dos variables

- **Radio = incertidumbre.** Chico cuando el tiro es preciso, y crece con la **dispersion** real
  del arma en ese momento (carga incompleta, corriendo, el arma misma). Un disco grande no dice
  "el tiro va lejos": dice "el tiro va a cualquier lado".
- **Color = estado.** Un color por significado, el mismo en todos los widgets del mod:

| Estado | Color |
|---|---|
| Sin blanco (apunta a piedra o al aire) | **Verde apagado** |
| Con blanco vivo en el cono | **Anaranjado suave** |
| Cargando | El mismo color base, mas apagado, con un pulso lento. **La carga no cambia el tono**: el tono es del blanco, el brillo es de la carga. |
| Fuera de alcance o bloqueado por muro | Rojo apagado |
| Sin informacion (sin balance del server) | Gris frio |
| Sobrecalentado o sin perno | **No se dibuja nada**: no se puede disparar |

**El color nunca se pone sobre el blanco.** El color dice "hay algo ahi"; el marcador sigue en el
suelo. Un circulo sobre un mob en movimiento seria una promesa que el server puede refutar, y este
modulo ya pago demasiadas veces por un HUD que prometia un golpe que no iba a pasar.

### 8.4 Por armas

| Arma | Lo que se ve |
|---|---|
| Arco | La caida entera en puntos y el disco donde toca. Con carga parcial la nube se acorta y el disco se acerca: ese par ensena la relacion carga/distancia mejor que cualquier tooltip. |
| Ballesta | Sin caida que ver: la nube es casi recta y el disco mas chico y nitido. Es un arma de punto. El disco aparece **solo con perno listo**. |
| Colimador (amatista) | **Sin nube**: el haz es instantaneo. El disco es el punto final del rayo y cambia con la cara: Foco = punto unico, Prisma = el punto del rebote, Diafragma = un abanico de tres. Es la forma de explicar las tres caras sin texto. |

### 8.5 Multijugador: lo mio y lo de los demas

**Lo que ve cada cliente:**

| | Trayectoria | Disco | Color |
|---|---|---|---|
| **Yo** | Puntos completos, alpha normal | Si, si el arma puede disparar | Verde apagado / anaranjado suave |
| **Otro jugador** | Puntos, **grisaceos y mas tenues** | Si, pero **gris**, y solo cuando el server nos dice que dispara | Gris |

**El de los demas NO es "mi preview con otro color".** Es informacion distinta:

- **No se puede predecir su tiro con exactitud.** Su carga es privada, asi que su nube se
  calcularia con una potencia que no es la suya. **Por eso la nube de otro jugador es solo la
  direccion**: unos puntos tenues desde su boca, que dicen "va para alla", y nada mas.
- **Si dispara, si sabemos donde cayo.** Cuando aparece el proyectil, el cliente ya tiene la
  trayectoria real (el mismo escaneo que usa el zumbido de flecha). Ahi se puede poner el disco
  gris, tenue, en el punto de impacto real. Es el **fantasma del tiro ajeno**: dice "le pegue
  alla", y es la unica version honesta porque es el hecho, no una prediccion.
- **El color gris es una decision de lectura, no de estilo.** El verde y el anaranjado son los que
  significan "esto es lo que YO estoy por pegar". Si el de otro tambien es verde, el jugador no
  distingue su propia mira de la ajena, y el color pierde su unico trabajo: avisar que **alguien
  te esta apuntando**.

### 8.6 Que mas se podria mostrar (candidatos, sin codigo)

Ordenados por lo que el jugador **no puede saber hoy**. Los tres primeros son casi gratis si el
disco ya existe: son el mismo quad con otro color, otro radio u otra animacion.

**Nivel 1 -- informacion que el juego esconde**

1. **La distancia al impacto.** Ya esta implícita en el largo de la nube, pero un numero ayuda al
   que quiere calcular la punteria. El radio esta ocupado por la dispersion, asi que el numero
   tendria que ir aparte.
2. **El tiempo de vuelo.** El disco late al ritmo al que va a llegar el proyectil, o un anillo
   que se cierra. Enseña a liderar el blanco: "va a tardar un segundo, esta mas alla".
3. **El alcance maximo.** Cuando el impacto cae fuera del alcance efectivo del arma, el disco se
   pone rojo apagado. Sin esto el jugador no entiende por que no le pega.
4. **La dispersion real.** Radio del disco = dispersion del arma en este instante. Un disco que se
   agranda cuando estas corriendo o con la carga incompleta ensena a parar y a esperar.
5. **La cara activa del Colimador** en el color del disco (violeta), y el punto de salida del haz
   para el Prisma. Es la unica forma de explicar las tres caras sin texto.

**Nivel 2 -- lo caro, para despues**

6. **El patron de dispersion por pack.** Que cada weapon pack declare su patron (cono, dispersion
   por carga, color) y el preview lo respete. Necesita tocar el loader de packs y las dos patas.
7. **El punto de salida real** cuando el proyectil sale de la mano y no del ojo: el desvio se ve
   como una linea de un pixel, no como una caja.

**Lo que NO se muestra, y por que**

- **El numero de dano, la vida del blanco o si el golpe es letal.** Eso lo decide el server con
  sus reglas (armadura, resistances, el estado de guardia del otro) y prometerlo en el HUD es la
  via corta a que el HUD mienta. El mod ya se quemo con esa clase de promesa.
- **El fantasma del ULTIMO TIRO PROPIO.** Descartado: es un widget mas y el jugador ya ve donde
  cayo (por el proyectil y por el impacto). **El del otro si se muestra**, y solo cuando se ve el
  hecho.

### 8.7 Configuracion (las dos patas, con guard de paridad)

El pedido del General: "que sea configurable". Todo esto vive en `ClientConfig` (1.21.1 y su gemelo
de 1.20.1), con el guard de paridad que ya existe:

| Clave | Default | Que hace |
|---|---|---|
| `hud.projectilePreview` | true | Maestro: apaga todo el preview |
| `hud.projectilePreviewOthers` | true | Ver el preview de los demas |
| `hud.projectilePreviewDots` | true | La linea de la trayectoria |
| `hud.projectilePreviewDisc` | true | El anillo de impacto |
| `hud.projectilePreviewAlpha` | 0.6 | Alpha de mi linea y mi anillo |
| `hud.projectilePreviewOthersAlpha` | 0.3 | Alpha de la linea ajena y su anillo fantasma |
| `hud.projectilePreviewMaxBlocks` | 96 | Distancia maxima simulada (el anillo marca el final) |
| `hud.projectilePreviewDotSpacing` | 0.5 | Separacion entre vertices de la linea |
| `hud.projectilePreviewColor` | `#7DFF7D` | Color sin blanco (verde fluorescente) |
| `hud.projectilePreviewTargetColor` | `#FF8A1E` | Color con un cuerpo vivo en el camino |
| `hud.projectilePreviewOthersColor` | `#C9CBD6` | Color de la linea ajena y su fantasma |
| `hud.hideCrosshairWhenAiming` | true | Apagar la mira entera mientras se apunta: arco tensandose, ballesta cargada, arcabuz listo |

> **El fade y el degradado no son claves.** Entran fijos (3 ticks de entrada, 4 de salida; 8 bloques
> de degradado, con el origen totalmente transparente): son la forma de la linea, no un ajuste.

### 8.8 Rendimiento (la parte que hay que designing bien)

Un preview de trayectoria es tentador de hacer "cada frame, para todos". Eso es exactamente el
error del reactor (247 sonidos simultaneos). Las reglas, antes de la primera linea:

- **La simulacion es un paso fijo, no un frame.** La trayectoria se integra con pasos de 1/3 de
  tick (o el paso que use el server), **una vez cada N ticks**, y el resultado se cachea. El render
  dibuja la cache, no recalcula.
- **Un solo buffer de puntos, reutilizado.** Sin `new` por frame: el buffer se llena y se dibuja.
  El proyecto ya tiene la doctrina de cero allocaciones en el camino caliente.
- **Un solo draw call.** Todos los puntos de todos los jugadores en un `VertexConsumer` y un
  `RenderType` (translucido, aditivo, sin depth write).
- **Tope de puntos.** Un maximo por nube (por ejemplo 96) y un maximo en pantalla (por ejemplo
  256). Cuando hay mas jugadores, el de menor prioridad (el mas lejano) se descarta.
- **Culling por distancia y por visibilidad.** Solo jugadores a menos de 48 bloques y visibles en
  camara. El chequeo de visibilidad va en la **misma cadencia** que la simulacion, nunca por frame.
- **Sin raycast por punto.** El raycast del impacto es **uno** por nube, no uno por punto.
- **El impacto real de los demas se sacude del escaneo de proyectiles** que ya existe
  (`ArrowWhizz`): no hay un segundo escaneo.

### 8.9 Lo que queda por decidir

1. **La lectura del color (lo unico que falta confirmar).** La frase fue "verde apagado,
   anaranjado suave con un objetivo", y el plan la lee asi: **verde apagado = sin blanco**, y
   **anaranjado suave = con blanco**. La carga, entonces, no cambia el tono: cambia el brillo y
   mete un pulso. Si la intencion era al reves (verde = con blanco), se corrige en una linea.
2. **La ruta A/B/C** del apartado 2: si el arco y la ballesta entran al cono de combate o siguen
   fuera (hoy siguen fuera, por DESIGN 6bis).
3. **Si la nube de otro jugador es solo direccion** (como propone 8.5) o se quiere calcular con
   la potencia maxima del arma, asumiendo carga completa. La primera es honesta; la segunda es
   mas bonita y mas falsa.

### 8.10 Criterio de cierre

El plan se da por terminado cuando el General confirme el color, la ruta A/B/C y la nube ajena.
Recien ahi se escribe el diseno de implementacion (textura, capa, cadencia, buffer, estados del
color, que datos del payload de balance entran) y despues el codigo. No antes.