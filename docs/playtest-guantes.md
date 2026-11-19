# Playtest de los guanteletes y de todo lo demás que quedó sin probar

> **Cómo se lee esta lista:** cada bloque es una cosa que se prueba, **cómo se prueba** y **qué
> tiene que pasar**. Lo que está en negrita es lo que *no* puede fallar.
> **El cliente de dev** (`gradlew :1.21.1:runClient`) y el **server 1.20.1 de prueba** son los
> dos lugares. El mundo del cliente de dev está en `run/`.
> **Los comandos** son `/cc ...` (todos con permiso de op).

---

## 0. Antes de nada

- [ ] El cliente abre **sin crash** y el mod aparece en la lista de mods.
- [ ] `/cc weapons` → tiene que listar los 36 del catálogo **más** el arcabuz (hoy la lista está
      desactualizada: es deuda #12, si sale corta, no es este bug).
- [ ] `/cc status` → el server ve la config de combate.

### Atajos (para no perder tiempo con la mesa)

```
/give @s cortescombat:copper_guantes     (o iron_, golden_, diamond_, netherite_, warden_)
/give @s cortescombat:warden_core
/gamemode creative
```

Los ids son `<material>_guantes`: `copper_guantes`, `iron_guantes`, `golden_guantes`,
`diamond_guantes`, `netherite_guantes`, `warden_guantes`.

---

## 1. Los guanteletes (lo nuevo)

### 1.1 El ítem y la receta

- [ ] **Craftear unos de cobre**: 3 piezas de cobre en `XX` / `X#` (esquina inferior izquierda
      vacía) → **la receta da 2** guanteletes, no 1.
- [ ] El ítem **apila de a dos**: en el inventario, dos guanteletes ocupan **un** slot.
- [ ] **No se gastan**: pegale 500 veces a un zombi. La barra de durability **no aparece** y el
      ítem no se rompe. *(Es el precio del stack de 2: en 1.21.1 un ítem con durabilidad no
      puede apilar de a dos.)*
- [ ] **Se pueden encantar**: mesa de encantamientos → el guante es encantable (42 del mod).
      **Unbreaking y Mending no hacen nada** (dependen de la durabilidad) — eso es lo esperado.
- [ ] Los 6 tiers existen: cobre, hierro, oro, diamante, netherite, **warden**.
- [ ] `/cc weapon <id>` con un guante en la mano → el daño y la velocidad **coinciden con el
      tooltip** (el tooltip muestra 1.5 de daño + el bonus del material).

### 1.2 El material del Guardián

- [ ] Matar un **Guardián** → a veces (35%) suelta el **Núcleo del Guardián** (una esquirla
      turquesa).
- [ ] El Guardián **sigue sueltaando el catalizador de sculk** (el de vanilla). Si disappeared,
      es un bug mío.
- [ ] **Receta del tier Guardián**: 2 lingotes de netherite en `XX` + el núcleo abajo a la
      izquierda → 2 guanteletes del Guardián.
- [ ] El **Guante del Guardián** es el mejor: más daño que el de netherite.

### 1.3 El par y el turno de las manos

- [ ] Un guante en **cada** mano (main + offhand).
- [ ] **Click izquierdo** → golpea. **Click derecho** → golpea también. Los dos.
- [ ] **Mantener** cualquiera de los dos botones → **autogolpe** (el arma más rápida del juego:
      un golpe cada **6 ticks**).
- [ ] **El turno**: los golpes se turnan entre las dos manos (izquierda, derecha, izquierda,
      derecha). En **primera persona** se nota en el brazo que se dibuja.
- [ ] **Un solo cooldown**: el anillo de cooldown es **uno solo**, no dos. El ritmo NO se
      duplica (6 ticks entre golpes, no 3).
- [ ] Con **un solo guante** (la otra mano con un escudo o vacía) → los guantes se portan como un
      arma normal de una mano: el click derecho **no** golpea (hace lo de siempre) y no hay turno.

### 1.4 La combo de cuatro

- [ ] Golpear 4 veces seguidas (sin fallar) → el **cuarto** pega **el doble de daño** que los
      otros tres.
- [ ] El cuarto golpe trae: **partículas de crítico** y **empujón** más fuerte.
- [ ] El cuarto golpe aplica **lentitud** (4 s) y **debilidad** (4 s) al enemigo.
- [ ] El enemigo sale **despedido** (el derribo).
- [ ] Pasados **3 segundos** sin golpear, la cadena se reinicia (el siguiente 4º golpe vuelve a
      ser el 4º, no el 1º).
- [ ] Un golpe que **falla** (al aire) **no** rompe la cadena, pero **sí** consume el turno.

### 1.5 Lo que NO tiene que pasar

- [ ] Los guanteletes **no cargan** (no hay barra de carga ni ventana).
- [ ] Los guanteletes **no guardan** (no levantan el escudo).
- [ ] Los guanteletes **no tiran el click derecho como especial** (no hayspecial).
- [ ] Con el par de guantes, la **guardia no se levanta** (ocupa las dos manos).

---

## 2. Lo de las rondas anteriores (todo sigue sin playtest)

### 2.1 El duelo (ofensiva de la offhand)

- [ ] **Espada en las dos manos** → click izquierdo pega con la **offhand**, click derecho con la
      main, y **ambos** hacen golpe.
- [ ] El **duelo** frena a las dos armas (0.75 del tempo).
- [ ] La **barrita chica** de la offhand aparece debajo de las de cooldown y marca su propio
      número.
- [ ] Con la offhand vacía o con un escudo → el click izquierdo es un ataque normal y la guardia
      funciona.

### 2.2 Las armas de dos manos

- [ ] Con una alabarda (o el arcabuz o la maza) en la main, **no se puede poner nada en la
      offhand** (el slot se niega, el cliente lo grissee).
- [ ] El **swap** se cancela.
- [ ] Si por lo que sea hay algo en la offhand (hotbar), **se va al inventario**, y al piso si no
      cabe.
- [ ] El widget de la offhand se apaga y aparece la **marca de ocupada**.
- [ ] En **tercera persona** el brazo izquierdo se pone en el astil.

### 2.3 Solo UN arma carga a la vez

- [ ] Con la alabarda cargando (manteniendo el click), la **pala antimaterial** no carga al mismo
      tiempo (la exclusividad también es del special).
- [ ] La barra de carga de siempre muestra la carga de la **mano que está cargando**.

### 2.4 El balance en YAML

- [ ] `config/cortescombat/weapons/auto-*.yaml` → el archivo de los guantes existe y el server
      **solo lo reescribe si el balance se movió** (la huella SHA-256).
- [ ] Editar a mano un `auto-*.yaml` y reiniciar → **el server respeta tu edit**.
- [ ] El **tooltip** muestra el alcance y el daño del **server**, no los del cliente.

### 2.5 La conexión (el bug de ayer)

- [ ] Con el jar **1.7.0** en los dos lados → entrás sin problema.
- [ ] Con un jar **1.6.1** en el cliente y el 1.7.0 en el server → **entrás igual** (ya no
      aparece la pantalla de mismatch). *(Si el server es el 1.7.0.)*

---

## 3. Cosas que NO son de esta ronda (deuda conocida, no las busques)

- [ ] `/cc weapons` desactualizado (11 armas de vanilla).
- [ ] Los 4 perfiles (pico, pala, maza, tridente) **sin viewmodel** — por decisión.
- [ ] Los 30 advancements "Hecho a mano".
- [ ] El **render propio del guante** (los nudillos): hoy se ve el item de vanilla.

---

## 4. Lo que hay que mirar en el log

El log del cliente de dev está en **`run/logs/latest.log`** y el del server 1.20.1 en
`test-server-1.20.1/logs/latest.log`.

Si algo se rompe, lo que sirve es **la línea de ERROR/WARN con la clase del mod** y el
contexto de 5 líneas alrededor. Y el comando `/cc trace` dice qué está pasando con el input.
