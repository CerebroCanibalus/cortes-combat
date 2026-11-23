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

## 8. Plan de visuales y predicción de impacto (2026-11-22) -- SOLO PLAN

> **No hay codigo todavia.** Esto es lo que hay que decidir antes de escribir la primera clase.
> El pedido del General: "mejorar los visuales y mostrar donde caera tu proyectil".

### 8.1 El problema que resuelve

Un proyectil de vanilla miente dos veces: la mira senala el centro pero la flecha **cae** con la
gravedad, y ademas tarda en llegar, asi que un blanco que se mueve ya no esta ahi. El jugador no
puede aprender el arma porque nunca ve la relacion entre "donde apunte" y "donde cayo". El HUD del
mod ya es honesto con el cuerpo a cuerpo (cono, alcance y cadencia reales); el disparo es el unico
sitio donde todavia se confia en la cruz.

**Lo que se quiere no es una mira mas grande, es una promesa que el servidor pueda cumplir.**

### 8.2 Que se va a dibujar (propuesta)

Tres capas, todas client-only, todas con el mismo ciclo de vida que la crosshair reactiva:

1. **Trayectoria corta** desde la boca del arma hasta el primer punto interesante: una linea
   punteada, no un rayo solido. Se calcula con la misma velocidad inicial y gravedad que el
   servidor usara; si el balance del server es distinto, el numero viene del payload de balance,
   no de una constante del cliente.
2. **Marcador de impacto en bloques**: un arito pequeno donde la trayectoria toca una superficie.
   Es el unico punto que se puede prometer con certeza, porque un bloque no se mueve.
3. **Estado del blanco vivo**: si en el cono hay una entidad, el marcador NO se pone sobre ella.
   Se pinta el bracket de aim (que ya existe) y punto. Poner un circulo sobre un mob en movimiento
   seria una promesa que el servidor puede refutar, y este modulo ya pago demasiadas veces por
   un HUD que prometia un golpe que no iba a pasar.

**Colores (propuesta):** neutro cuando no hay nada, calido cuando el impacto esta en un bloque,
y el color de aim del mod cuando hay un objetivo vivo. Nunca "verde de golpe seguro".

### 8.3 Por armas

| Arma | Lo que se ve |
|---|---|
| Arco | Linea con caida visible y arito en el suelo o en la pared. Con carga parcial, el arito se mueve: ese movimiento ensena la relacion carga/distancia mejor que cualquier tooltip. |
| Ballesta | Linea mas corta y recta (menos caida) y arito mas grande: es un arma de punto, no de arco. Si se descartan las ballestas precargadas, el marcador aparece **solo cuando el arma tiene un perno listo**. |
| Colimador (amatista) | **No hay trayectoria**: el haz es instantaneo. El marcador es el punto final del rayo, y cambia con la cara: Foco = un punto, Prisma = el segmento reflejado, Diafragma = un abanico de tres puntos. Es la forma de explicar las tres caras sin texto. |

### 8.4 Reglas que no se pueden romper

- **No es un tercer indicador permanente.** El preview comparte el ciclo de vida de la crosshair
  reactiva: aparece al mirar/atacar, se queda al golpear y se desvanece con ella. Un marcador
  siempre en pantalla competiria con la mira y con las barras.
- **El servidor sigue resolviendo.** Esto es prediccion para dibujar -- permitida y ya usada por
  el viewmodel --, nunca autoridad. El "arito" no dania, no selecciona objetivo y no entra en
  `ConeTargeting`.
- **Nada de escaneo por frame.** `CombatAim` ya escanea con cadencia; el preview se calcula a la
  misma frecuencia y se guarda. La leccion del reactor (247 sonidos por un escaneo sin liberar)
  aplica igual a un raycast largo por frame.
- **Un toggle por widget**, como todos los del HUD, en las dos patas: `hud.projectilePreview`.
  Apagado, el juego queda como hoy. Y con guard de paridad de config, porque las dos patas tienen
  `ClientConfig` escrito a mano.
- **Dos capas gemelas**: `LayeredDraw.Layer` en 1.21.1, `IGuiOverlay` en 1.20.1, con el mismo
  cuerpo y un guard que lea el codigo sin comentarios.
- **El arco y la ballesta siguen fuera del cono** (DESIGN 6bis) salvo que se elija el camino A.
  El preview es un dibujo del proyectil, no una razon para meterlo adentro.

### 8.5 Lo que queda por decidir

1. **¿Linea completa o solo el ultimo tramo?** La completa ensena la caida; la corta ensena el
   impacto sin llenar la pantalla. Recomendacion: completa mientras se carga, corta cuando no.
2. **¿El arito aparece siempre que miras o solo al cargar?** Siempre ensena; solo al cargar es mas
   limpio. Recomendacion: siempre que la crosshair reactiva este viva, con alpha bajo.
3. **¿Mostrar caida sobre entidades?** Recomendacion: no, por la razon de honestidad del 8.2.
4. **¿El preview del Colimador rompe bloques?** No. El arito se detiene en la primera superficie
   y punto; si el Prisma rebota, el rebote se dibuja sobre superficies, nunca a traves.
5. **¿Se muestra el punto donde cayo el ultimo tiro?** Es la mejor herramienta de aprendizaje
   ("dispare aqui, cayo alla"), pero es un widget mas. Recomendacion: un fantasma muy tenue que
   dure lo mismo que la crosshair reactiva, y solo si el toggle de preview esta encendido.

### 8.6 Criterio de cierre

El plan se da por terminado cuando el General elija las cinco respuestas de arriba **y** la ruta
A/B/C del apartado 2. Recien ahi se escribe el diseno de implementacion (datos, payloads y capas),
y despues el codigo. No antes.