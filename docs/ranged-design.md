# Ranged: el reparto y el disparo (2026-11-30) -- DISENO PROPUESTO (v2)

> **Estado: propuesta, sin aprobar y sin codigo.** Los numeros son proporciones; los valores van al
> balance YAML, como todos los demas.
>
> **v2 (misma fecha):** el General redefinio el triangulo. El arco pasa a ser **el rapido y
> fragil**, la ballesta **el martillo modular de corta distancia** y el Colimador queda abierto
> con la amatista como tema. El tridente se deja igual, con un poco mas de dano y un poco mas
> lento.

---

## 1. La regla: **un verbo por arma**

Cinco sistemas distintos son cinco tutoriales. Cada arma tiene **un** verbo, y ese verbo es todo lo
que hay que aprender de ella.

| Arma | Su verbo | La decision que toma el jugador |
|---|---|---|
| Arco | **La presion** | Disparo rapido y barato y me quedo expuesto: cualquier golpe me corta el tiro |
| Ballesta | **El modulo** | Que le instalo antes de salir; adentro del combate es el arma honesta |
| Arcabuz | **La mecha** | Preparo con tiempo y municion, o no disparo |
| Colimador | **La luz** (propuesta) | Peleo donde hay luz, o no peleo |
| Tridente | **El retorno** | Lo tiro (y me quedo sin arma) o lo guardo |

Dos de esos verbos son **de combate** (la presion, la mecha), dos son **de preparacion** (el modulo,
la luz) y uno es **de compromiso** (el retorno). Eso es lo que hace que no se pisen: no compiten por
el mismo momento del juego.

---

## 2. La prueba de solapamiento: una frase que solo uno puede decir

| Arma | Lo que solo ella puede decir |
|---|---|
| **Arco** | "Puedo presionar a media distancia sin parar: disparo rapido y no me quedo sin nada." |
| **Ballesta** | "Puedo pegar el golpe mas fuerte de corta distancia y soy el unico que se configura." |
| **Arcabuz** | "Puedo romper la pared y pegarle a tres a la vez." |
| **Colimador** | "Puedo pegarle a alguien que corre, desde lejos, si hay luz donde estoy parado." |
| **Tridente** | "Puedo pegar en el cuerpo a cuerpo y a distancia con la misma arma." |
| **Bola de nieve** | "Puedo interrumpir a alguien sin hacerle dano." |
| **Pocion arrojadiza** | "Puedo negar una zona sin estar parado en ella." |

**Resultado:** siguen siendo siete frases distintas. **La honda sobra** (la dice la bola de nieve) y
**la cerbatana sigue siendo el unico hueco** ("matar sin que se sepa de donde"), opcional y fuera
de esta ronda.

---

## 3. La matriz del reparto

Escalas 1-5, **relativas entre si**. "Compromiso" = cuanto tiempo/riesgo pagas por un disparo.

| Arma | Compromiso | Alcance | Precision | Cadencia | Payload | Coste | Contra-juego |
|---|---|---|---|---|---|---|---|
| **Arco** | 2 (pero se rompe al ser danado) | 3 | 4 | 4 | 1 flecha | tiempo + exposicion | **pegarle**: le cortas el tiro |
| **Ballesta** | 2 (carga rapida y comoda) | 2 | 3 | 3 | 1 perno | **durabilidad** (no se puede encantar) | **mantener distancia** |
| **Arcabuz** | 4 (mecha) | 3 | 2 | 1 | area + estructuras | Firestone | acercarse mientras ceba |
| **Colimador** | 3 (foco) | 5 | 5 | 2 (sobrecalentamiento) | haz puntual que quema | **necesita luz** | apagar la luz: noche, techo, cueva |
| **Tridente** | 2 | 2 | 3 | 2 | 1, y vuelve | durabilidad | el retorno lo deja sin arma |
| **Bola de nieve** | 1 | 2 | 2 | 3 | empujon, sin dano | 16 por stack | ignorarla: no mata |
| **Pocion** | 1 | 2 | 1 | 2 | area + estado | ingredientes | no estar en el charco |

**Lo que la matriz dice:** el arco y la ballesta ya **no compiten por el mismo eje**. El arco es
**media distancia y cadencia**; la ballesta es **corta distancia y golpe**. La precision no los
separa (4 vs 3), el **alcance** si.

---

## 4. El triangulo (lo que hace que elegir importe)

| | Le gana a | Por que |
|---|---|---|
| **Arco** | Ballesta | Manteniendo la distancia: el perno no llega y el arco sigue disparando |
| **Ballesta** | Arco | Acercandose: cada golpe le corta el tensado, y de cerca el perno duele |
| **Colimador** | Los dos | A distancia y con luz: el haz no viaja, no se puede esquivar |
| **Arco + Ballesta** | Colimador | Apagando la luz (pelear de noche, bajo techo, en una cueva) |

Es un triangulo real, no una tabla de "mas dano": cada uno tiene un **lugar donde gana** y un
**lugar donde no sirve**. El contra-juego es de posicion, no de numeros, que es la unica clase de
contra-juego que este mod puede prometer.

---

## 5. El arco: **el rapido y fragil**

**La fantasia:** el arquero que mantiene al otro a raya a fuerza de flechas. No mata de un golpe;
obliga a moverse. Y vive con miedo de un solo golpe bien puesto.

| Numero (proporcion) | Valor propuesto | Por que |
|---|---|---|
| Tensado | **~12 ticks** (vanilla 20) | "Rapidamente tensable": se siente dinamico |
| Velocidad de la flecha | **~1.25x la vanilla** | Menos caida y menos tiempo de vuelo: media distancia comoda |
| Dano a tension plena | **~70% del vanilla** | El nerfeo que paga la cadencia |
| Movimiento al tensar | **x0.45** (vanilla x0.2) | "Alenta un poco menos que vanilla, pero suficiente para no dar ventaja" |
| Al ser danado | **se rompe el tensado** | La desventaja grande: un golpe cancela el disparo |
| Municion / recarga | **ninguna** | Sigue siendo el unico sostenido |

**El tensado se rompe con dano de COMBATE, no con cualquier dano.** La clasificacion ya existe:
`CombatDamage.isCombat(source)` (la misma que usa el HUD reactivo). Caerse por un barranco no te
cancela el tiro; una flecha enemiga si.

**Lo que el arco NO tiene:** rango minimo. Con el dano bajo y la velocidad alta, el arco ya pierde
de cerca por numeros; un minimo artificial seria un castigo de mas. (Decision a confirmar.)

**Su contra-juego, en una frase:** *pegarle al arquero*. Es el unico del triangulo que se derrota
atacandolo, y eso lo vuelve el arma mas "de pelea" de las tres.

---

## 6. La ballesta: **el martillo modular**

**La fantasia:** el arma comoda. Carga rapida, pega fuerte, y la configuras antes de salir. Su
debilidad no es un tiempo de espera: es que **no llega lejos**.

| Numero (proporcion) | Valor propuesto | Por que |
|---|---|---|
| Carga | **~15 ticks** (vanilla 25) | "Mas rapida de cargar que vanilla" |
| Movimiento al cargar | **sin penalidad** | "Cargarla no supone lentitud" |
| Dano del perno | **~1.4x la flecha del arco a tension plena** | El golpe mas fuerte del reparto a corta |
| Alcance | **mucho menos que el arco** (velocidad baja + caida rapida) | Realista: las ballestas alcanzaban menos |
| Encantamientos | **ninguno** | Maldicion Illager: la ballesta no se encanta |
| Coste | **durabilidad** | Sin Unbreaking ni Mending: la ballesta se gasta |
| Modulos | **uno por ballesta**, por mesa de herreria | Su profundidad vive fuera del combate |

### 6.1 Que significa "la ballesta no se encanta"

No es un detalle de sabor: es **la moneda del sistema de modulos**. La ballesta pierde `Quick
Charge`, `Multishot`, `Piercing`, `Unbreaking` y `Mending`, y a cambio puede llevar **un modulo**.
La mesa de encantamientos la rechaza y el yunque no le aplica libros. En el tooltip se dice una
linea ("Maldita por los Illager: no acepta encantamientos") y no se explica mas.

**Efecto secundario buscado:** sin `Mending`, la durabilidad es un coste real. La ballesta es el
unico arma a distancia **que se gasta**, y los modulos son la inversion.

### 6.2 Los modulos (v1, tres)

Cada modulo es un item, se instala en la **mesa de herreria** (plantilla + ballesta + modulo) y
**reemplaza** al que hubiera. Son **excluyentes**: una ballesta, un modulo.

| Modulo | Que hace | Que cambia el juego |
|---|---|---|
| **Repeticion** | Tres pernos en rafaga antes de recargar, cada uno mas lento | Volumen a corta; el arma de "entrar a una habitacion" |
| **Perno pesado** | El perno atraviesa y empuja | La respuesta a la fila y al que corre |
| **Arpon** | El perno se clava y **trae** al blanco (o te lleva a vos si da en un bloque) | La unica arma a distancia que **mueve** a alguien |

**Por que estos tres:** cada uno cambia **como se usa** el arma (volumen / linea / movimiento), no
cuanto pega. Un modulo que solo da `+2 de dano` es un encantamiento con otro nombre.

**De donde salen (propuesta):** los sueltan los Illager (el origen del arma hace juego con la
maldicion). Decision abierta.

---

## 7. El Colimador: la amatista como **luz**, no como laser

**El problema a resolver:** "arma de luz pero no futurista". La respuesta esta en vanilla: el
catalejo ya es **cobre + vidrio + amatista**. El Colimador es la version belica de ese objeto.

### 7.1 La propuesta recomendada: **el espejo ustorio**

**El objeto:** una lente de amatista montada en cobre, con el vidrio por delante. Una lupa, un
espejo ustorio, el vidrio de Arquimedes. **Cero ciencia ficcion**: es el mismo lenguaje visual que
el catalejo y la geoda.

**El verbo: la luz.** El haz no se genera: se **concentra**. Y por eso el arma **depende del mundo**:

| Situacion | Que pasa |
|---|---|
| Cielo despejado, de dia | Alcance y dano plenos |
| Noche, lluvia, tormenta | El haz baja a ~40% |
| Bajo techo / cueva, con antorchas | Funciona, mas corto |
| Cueva oscura (sin luz) | **No dispara** |

Se mide con la **luz del mundo en el ojo del jugador** (la misma que el juego ya calcula). No hay
municion, no hay combustible: el coste es **donde estas parado**, y ese coste se ve.

**La mecanica:**
- **Enfocar** (mantener): el punto de luz crece y se concentra. Es la carga, con la barra de siempre.
- **Soltar**: sale el haz, **instantaneo** (no hay tiempo de vuelo: por eso le pega a quien corre).
- **Quema**: prende fuego al blanco. Nada de neon: luz de sol.
- **Ignora parte de la armadura**: la luz no ve el hierro. Es su unica ventaja "gratis" y la razon
  de existir contra el melee del mod.
- **Se nubla**: tras tres disparos la lente pierde foco ~3 s (sobrecalentamiento), visible en la
  barra de carga.

**El contra-juego:** pelear en la oscuridad. Una cueva, una noche, una casa: el Colimador se apaga
y el arco no. Es el unico del triangulo que se derrota **cambiando el escenario**, y eso lo hace el
arma mas "de mundo" de las tres.

### 7.2 Las otras dos ideas (por si el espejo no convence)

- **El prisma**: el haz rebota una vez en una superficie y gira la esquina. Muy lindo, muy
  sincronizable mal; sirve como **una cara del espejo** o como modulo, no como arma propia.
- **El resonador** (amatista = vibracion): un pulso que atraviesa. **Descartado**: el Warden ya
  tiene el sonic boom y el mod ya tiene su tier; seria el mismo chiste dos veces.

---

## 8. El arcabuz y el tridente (cambios minimos)

- **Arcabuz**: ya tiene verbo (la mecha) y contra-juego (acercarse mientras ceba). Lo unico que
  cambia es que su disparo entre al mismo cooldown duro que el resto, si no lo hace ya.
- **Tridente**: se deja igual, **con un poco mas de dano a cambio de ser un poco mas lento**
  (pedido del General). Mismo cono, mismo retorno, mismo especial. Su unico ajuste de sistema: el
  **lanzamiento** entra al cooldown duro (hoy es el unico proyectil spameable).

---

## 9. Lo que hace falta en el codigo (mapa, no compromiso)

| Pieza | Donde | Nota |
|---|---|---|
| Dano, velocidad y caida por arma | Balance YAML (packs) | Los packs ya aceptan ids ajenos: `minecraft:bow`, `minecraft:crossbow` |
| Aplicar esos numeros al proyectil | Handler al estilo `SwordRebalance` | **NeoForge 21.1.250 no tiene `ProjectileShootEvent`** (verificado). El evento de proyectil que existe en **las dos patas** es `ProjectileImpactEvent` |
| Romper el tensado al recibir dano | Server, `CombatDamage.isCombat` | Reusa la clasificacion del HUD (2026-11-22) |
| Sin penalidad de movimiento al cargar la ballesta | Server: velocidad del jugador | Vanilla frena x0.2 con cualquier item en uso; la ballesta lo exceptua y el arco usa x0.45 |
| La ballesta no se encanta | Server: mesa de encantamientos + yunque | Un `Item` que responde que no, mas el tooltip |
| Modulos por mesa de herreria | Data component (`MODULE`) + receta de smithing | Reemplaza al modulo anterior; los modulos son items |
| El Colimador necesita luz | Server: `getMaxLocalRawBrightness` en el ojo | El cliente dibuja el estado (apagado = gris) |
| Haz instantaneo | `ClipContext` en el server | Raycast, no proyectil; el cliente solo lo dibuja |
| Preview y dispersion | El §8 de `ranged-brainstorm.md` | **La velocidad ya no es fija de vanilla**: el preview tiene que usar el numero del balance, el mismo que el server |

**La regla del §8 se actualiza:** antes era "el arco no cambia la velocidad para que el preview sea
exacto". Ahora las dos armas la cambian, asi que la regla correcta es **"el cliente dibuja con el
mismo numero que el server usa, y ese numero viaja en el balance"**. Sigue sin mentir, pero el
numero deja de ser la constante de vanilla.

---

## 10. Descartes (con el motivo)

- **Honda**: su frase la dice la bola de nieve. Sobra.
- **Zoom / FOV propio**: el mod ya tiene `ChargeFovEffect`; un segundo sistema compite con las
  opciones de accesibilidad.
- **Municion consumible como sistema**: convierte la cadencia en gestion de inventario, que es el
  problema de la ballesta vanilla. (La ballesta paga **durabilidad**, no balas.)
- **Escopeta / corto alcance**: la ballesta de corta ya ocupa ese lugar.
- **Resonador sonico**: el Warden ya lo tiene.

---

## 11. Decisiones abiertas

1. **El Colimador: el espejo ustorio (recomendado) o el prisma?** Si es el espejo, la luz es el
   coste y el contra-juego es el escenario.
2. **Los tres modulos de la v1**: repeticion / perno pesado / arpon. Entra alguno mas o alguno
   sobra?
3. **Los modulos se pierden al reemplazarlos, o vuelven?** (recomiendo que vuelvan: perder un item
   por probar se siente como castigo).
4. **El arco mantiene rango minimo?** (recomiendo no: con el dano bajo ya pierde de cerca).
5. **Numeros de partida**: tensado 12, velocidad x1.25, dano x0.7, movimiento x0.45; ballesta
   carga 15, dano x1.4, alcance corto. Se ajustan en el YAML, pero conviene fijar el punto de
   partida.
6. **El tridente**: cuanto mas de dano y cuanto mas lento.