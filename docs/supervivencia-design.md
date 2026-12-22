# Rework del hambre y los consumibles — diseño (2026-12-17, v2)

> **Estado: HECHO 2026-12-17** (implementado en la ronda del hambre y los consumibles; ver
> `AGENTS.md`). Reemplaza a `DESIGN.md` §5 en la parte de comida y consumibles.
> v2: ritmo mucho más rápido (daño ≫ curación > penalización), pociones apilables y
> no interrumpibles, tabla completa de comidas con tiempo de masticar por coste.
>
> **Ajuste de playtest (2026-12-17, aplicado)** — pisa los números de las tablas de abajo; lo
> vigente es `MealTable.Course`:
> - **+20 % de tiempo de masticar** en todos los tipos: 19 t (snack) / 29 t (normal) / 38 t
>   (plato) / 48 t (banquete).
> - **Cooldown de item tras comer** (el overlay de ranura, como el escudo deshabilitado de
>   vanilla): **2 s** snack, **6 s** normal, **10 s** plato/banquete; **3 s** tras beber una
>   poción. Es por ítem: otra comida distinta no está bloqueada, y estar en cooldown impide
>   empezar a comer/beber.
> - **Tope de pila de las comidas**: snacks **24**, normales **16**, platos/banquete **6**.
>   (Las pociones siguen apilando 8.)

## 1. Qué queremos que sea Cortés Combat en este aspecto

Tres carriles, cada uno con una función distinta en la partida:

| Carril | Qué es | Cuándo se usa | Por qué no pisa al otro |
|---|---|---|---|
| **Comida** | preparación y sostén: llena la **reserva de curación** con el tiempo | antes de pelear, o cuando hay calma | no cura en el instante: la reserva se cura a su ritmo y curarse gasta comida |
| **Poción** | respuesta de emergencia: cura **de golpe** | en plena pelea | cuesta un frasco del inventario y 10 ticks de bebida; una poción de curación hace en 0,5 s lo que una comida tarda ~13 s en rendir |
| **Manzana dorada** | híbrido de emergencia (la encantada) | en plena pelea | la **encantada** es consumible de combate: rápida y sin digestión; la **normal** es comida normal con sus efectos |

Reglas de oro:

1. **Ninguna comida cura directamente.** Comer no sube la barra de hambre: arranca la digestión.
2. **Ninguna poción da digestión ni llena la barra de hambre.**
3. La regeneración natural (de vida) sigue siendo la de hoy: cuesta `healFoodCost` (1) de comida
   por hp, corre con comida ≥ `minFoodToHeal` (6), respeta la gamerule `naturalRegeneration`, y
   **el daño no la interrumpe**.

## 2. Ritmo: el daño manda, curarse acompaña

En Cortés Combat un golpe hace 6–14 y con varios atacantes el daño se acumula a **>10 hp/s**. La
curación tiene que ser **más lenta que el daño** pero no una condena. Números propuestos (todo
configurable; los definitivos salen del playtest):

| Parámetro | Antes | Ahora | Efecto |
|---|---|---|---|
| `healInterval` | 40 t (1 hp / 2 s) | **10 t** (1 hp / 0,5 s) | **2 hp/s** (4× más rápido) |
| `healFoodCost` | 1 | 1 | 2 comida/s mientras cura |
| `minFoodToHeal` | 6 | 6 | piso |
| `foodRegenInterval` (lento) | 80 t | **20 t** (1 punto / s) | el ciclo cerrado vuelve solo 4× más rápido |
| `digestionInterval` (rápido) | 40 t | **10 t** (1 punto / 0,5 s) | 2 puntos/s base con digestión |
| `satietyTicksPerNutrition` | 60 t | **20 t** (1 s por punto de nutrición) | ventanas de 1–10 s en vez de 3–30 s |

Cómo se siente el ciclo:

- **Barra llena, sin digestión**: 20 → 6 da **14 hp en 7 s**; en el piso 6 la cura sostenible es
  **1 hp/s** (el reloj lento repone 1 comida/s y curar gasta 1/hp).
- **Con digestión**: la saciedad acelera el reloj a 2 puntos/s, y la saturación suma +1 por pulso
  (hasta 4 comida/s). Sostenido: **2 hp/s** mientras dure la ventana, con la barra rellenándose
  mientras curas si sobra saturación.
- **Un bistec** llena la barra vacía en **~5 s**; una galleta da **4 puntos**. Lo que separa comer
  mal de comer bien sigue siendo de 4 a 20 puntos.
- **Contraste con la poción**: poción de curación II = **12 hp en 0,5 s**. Un bistec = 1,6 s de
  masticar + 5 s de llenar la barra + 7 s de curar 14 hp = **~13,6 s**. Comer no es una poción.

## 3. Los tres números del jugador

| Número | Rango | Qué hace | Dónde vive (implementación) |
|---|---|---|---|
| **Hambre** (`foodLevel`) | 0..20 | reserva de curación: la única que se gasta al curar | `FoodData` (vanilla, ya sincronizado) |
| **Saciedad** | ticks | tiempo de digestión: mientras > 0 el reloj de comida es **rápido** | `SurvivalState` (attachment, persistido) |
| **Saturación** | puntos | puntos extra que entrega cada pulso de comida durante la digestión | `FoodData.saturation` (float, ya sincronizado) o `SurvivalState` |

Cualquier comida vanilla o de otro mod se deriva sola de `FoodProperties.nutrition()` (1..10) y
`FoodProperties.saturation()` = `nutrition × saturationModifier × 2` (0..14,4). Sin datapack ni
registro.

## 4. Comer (decisiones cerradas)

- **Comer no da puntos de hambre.** Comer fija (o renueva) los dos medidores:
  - `saciedad_ticks = nutrition × satietyTicksPerNutrition` (20 t por punto → **1 s por punto de nutrición**)
  - `saturación = round(FoodProperties.saturation())`
- Se aplica como **máximo**, no suma: **no apila**; un plato mejor renueva a lo mejor que ya tenías.
- **Se puede comer con la barra llena** si la comida mejoraría saciedad o saturación (p. ej.
  preparar la digestión antes de pelear); si todo está al tope, no se puede (la comida no se
  desperdicia). Seam sobre `Player#canEat`/`FoodData#needsFood`; los `alwaysEdible` siguen igual.
- **Tiempo de masticar por comida**: ver §5 (la tabla completa). Por defecto, un ítem de otro mod
  con `FoodProperties` mantiene su `eatSeconds` vanilla.
- **Comer y cubrirse a la vez** sigue siendo legal con orden fijo (primero cubrirse, después comer).
  **El daño interrumpe el acto de comer sólido (EAT) salvo que estés cubierto**; **no** interrumpe
  la digestión.
- **Beber (DRINK) no se interrumpe por ninguna clase de daño** (pociones, miel, leche, botella
  ominosa). Regla en `EatInterruptHandler`: el corte sólo aplica a `UseAnim.EAT`.

## 5. Todas las comidas: nutrición, digestión y tiempo de masticar

Fórmula con los números nuevos (barra vacía, sin Hambre): `saciedad = nutrición` en segundos;
pulsos = `2 × nutrición`; cada pulso da **1 + 1** mientras quede saturación (se consume 1); tope
de barra 20. "Llena en" = tiempo hasta 20 puntos. "Comer" = ticks de masticar decididos por
coste/dificultad: **snack común o basura 0,8 s**, **normal 1,2 s**, **plato fuerte 1,6 s**,
**banquete 2,0 s**.

### 5.1 Snacks y cosas de desesperación (0,8 s)

| Comida | nutrición | saturación | saciedad | pulsos | puntos | comer | nota |
|---|---|---|---|---|---|---|---|
| DRIED_KELP | 1 | 1 | 1 s | 2 | 3 | 16 t (0,8 s) | basura de pesca; vanilla ya lo come en 0,8 s |
| POTATO | 1 | 1 | 1 s | 2 | 3 | 16 t (0,8 s) | cultivo, gratis |
| BEETROOT | 1 | 1 | 1 s | 2 | 3 | 16 t (0,8 s) | cultivo, gratis |
| TROPICAL_FISH | 1 | 0 | 1 s | 2 | 2 | 16 t (0,8 s) | pesca basura |
| COOKIE | 2 | 0 | 2 s | 4 | 4 | 16 t (0,8 s) | trigo + cacao, barata |
| SWEET_BERRIES | 2 | 0 | 2 s | 4 | 4 | 16 t (0,8 s) | arbusto, gratis |
| GLOW_BERRIES | 2 | 0 | 2 s | 4 | 4 | 16 t (0,8 s) | cuevas de Lush, gratis |
| MELON_SLICE | 2 | 1 | 2 s | 4 | 5 | 16 t (0,8 s) | bloque de sandía, barato |
| SPIDER_EYE | 2 | 3 | 2 s | 4 | 7 | 16 t (0,8 s) | araña + **veneno** |
| POISONOUS_POTATO | 2 | 1 | 2 s | 4 | 5 | 16 t (0,8 s) | suerte de cultivo + **veneno** |
| PUFFERFISH | 1 | 0 | 1 s | 2 | 2 | 16 t (0,8 s) | **veneno + náusea + Hambre** |
| ROTTEN_FLESH | 4 | 1 | 4 s | 8 | 9* | 16 t (0,8 s) | zombi, gratis + **Hambre** (apaga la digestión) |
| APPLE | 4 | 2 | 4 s | 8 | 10 | 16 t (0,8 s) | roble, gratis |
| CARROT | 3 | 4 | 3 s | 6 | 10 | 16 t (0,8 s) | cultivo, gratis |
| CHORUS_FRUIT | 4 | 2 | 4 s | 8 | 10 | 16 t (0,8 s) | End, teletransporta; *siempre comestible* |
| ENCHANTED_GOLDEN_APPLE | 4 | — | — | — | — | **16 t (0,8 s)** | **sin digestión**; efectos vanilla; *siempre comestible* |

### 5.2 Normales (1,2 s)

| Comida | nutrición | saturación | saciedad | pulsos | puntos | comer | nota |
|---|---|---|---|---|---|---|---|
| COD | 2 | 0 | 2 s | 4 | 4 | 24 t (1,2 s) | crudo, pesca común |
| SALMON | 2 | 0 | 2 s | 4 | 4 | 24 t (1,2 s) | crudo, pesca común |
| MUTTON | 2 | 1 | 2 s | 4 | 5 | 24 t (1,2 s) | cruda, común |
| CHICKEN | 2 | 1 | 2 s | 4 | 5 | 24 t (1,2 s) | cruda, común + 30 % **Hambre** |
| BEEF | 3 | 2 | 3 s | 6 | 8 | 24 t (1,2 s) | cruda, común |
| PORKCHOP | 3 | 2 | 3 s | 6 | 8 | 24 t (1,2 s) | cruda, común |
| RABBIT | 3 | 2 | 3 s | 6 | 8 | 24 t (1,2 s) | crudo, común |
| BREAD | 5 | 6 | 5 s | 10 | 16 | 24 t (1,2 s) | 3 trigo, barata |
| BAKED_POTATO | 5 | 6 | 5 s | 10 | 16 | 24 t (1,2 s) | patata al horno, barata |
| COOKED_COD | 5 | 6 | 5 s | 10 | 16 | 24 t (1,2 s) | cocina común |
| COOKED_RABBIT | 5 | 6 | 5 s | 10 | 16 | 24 t (1,2 s) | cazado + horno |
| COOKED_CHICKEN | 6 | 7 | 6 s | 12 | 19 | 24 t (1,2 s) | cocina común |
| GOLDEN_CARROT | 6 | 14 | 6 s | 12 | 20 (tope) | 24 t (1,2 s) | 8 pepitas de oro, premium; **llena en ~5 s**; efecto compensatorio (§5.6): **Visión nocturna 45 s** |

### 5.3 Platos fuertes (1,6 s)

| Comida | nutrición | saturación | saciedad | pulsos | puntos | comer | nota |
|---|---|---|---|---|---|---|---|
| COOKED_BEEF | 8 | 13 | 8 s | 16 | 20 (tope) | 32 t (1,6 s) | el plato estrella; **llena en ~5 s** |
| COOKED_PORKCHOP | 8 | 13 | 8 s | 16 | 20 (tope) | 32 t (1,6 s) | el plato estrella; **llena en ~5 s** |
| COOKED_MUTTON | 6 | 10 | 6 s | 12 | 20 (tope) | 32 t (1,6 s) | cordero; **llena en ~5 s** |
| COOKED_SALMON | 6 | 10 | 6 s | 12 | 20 (tope) | 32 t (1,6 s) | pesca buena; **llena en ~5 s** |
| PUMPKIN_PIE | 8 | 5 | 8 s | 16 | 20 (tope) | 32 t (1,6 s) | calabaza + azúcar + huevo + trigo; **llena en ~7,5 s**; efecto compensatorio (§5.6): **Absorción I 20 s** |
| BEETROOT_SOUP | 6 | 7 | 6 s | 12 | 19 | 32 t (1,6 s) | cuenco + remolachas (devuelve el cuenco) |
| MUSHROOM_STEW | 6 | 7 | 6 s | 12 | 19 | 32 t (1,6 s) | cuenco + hongos (devuelve el cuenco) |
| SUSPICIOUS_STEW | 6 | 7 | 6 s | 12 | 19 | 32 t (1,6 s) | cuenco + flor; efecto variable; *siempre comestible* |
| GOLDEN_APPLE | 4 | 10 | 4 s | 8 | 16 | 32 t (1,6 s) | **normal: como siempre** + su digestión; efectos vanilla; *siempre comestible* |

### 5.4 Banquete (2,0 s)

| Comida | nutrición | saturación | saciedad | pulsos | puntos | comer | nota |
|---|---|---|---|---|---|---|---|
| RABBIT_STEW | 10 | 12 | 10 s | 20 | 20 (tope) | 40 t (2,0 s) | el más caro: conejo + patata + zanahoria + 2 hongos + cuenco; **llena en ~5 s** y la ventana dura 10 s; efecto compensatorio (§5.6): **Regeneración I 5 s** |

### 5.5 Líquidos (DRINK; las pociones van aparte, ver §6)

Los líquidos no se interrumpen por daño (ventaja), y los que dan mucho se pagan con tiempo:

| Consumible | digestión | beber | nota |
|---|---|---|---|
| HONEY_BOTTLE | sí: n=6, sat=1 → 6 s, 12 pulsos, 13 puntos | **60 t (3,0 s)** | quita el veneno (vanilla); **lenta a propósito**: miel espesa y da mucha comida |
| MILK_BUCKET | no aplica | **40 t (2,0 s)** | quita efectos (vanilla); lenta porque limpiar todo efecto es fuerte; no toca digestión |
| OMINOUS_BOTTLE | **no** (no es comida: da Mal Presagio) | 20 t (1,0 s) | queda en el default de líquidos |

También es comida la **rebanada de pastel** (se come de un clic en el bloque, como vanilla): n=2,
sat=0, saciedad 2 s, 4 pulsos, 4 puntos. No lleva efecto ni tiempo de masticar (vanilla la come
al instante; ver §9 para el camino de `FoodData.eat(int, float)`).

### 5.6 Efectos compensatorios de comidas especiales

Las comidas que exigen un **material que no se farmea en una granja común** o un **plato
elaborado de 4+ ingredientes** reciben un efecto de poción para compensar su coste. Las que ya
traían efectos de vanilla se quedan exactamente igual.

**Entran (nuevos):**

| Comida | Material único / por qué | Efecto que recibe |
|---|---|---|
| GOLDEN_CARROT | 8 pepitas de oro (y es el ingrediente de la poción de Visión nocturna) | **Visión nocturna 45 s** |
| PUMPKIN_PIE | calabaza + azúcar + huevo + trigo: postre elaborado de granja | **Absorción I 20 s** (4 hp amarillos) |
| RABBIT_STEW | el plato más caro: conejo + patata + zanahoria + 2 hongos + cuenco | **Regeneración I 5 s** (~2 hp en el tiempo) |

**No entran (y por qué):**

| Comida | Motivo |
|---|---|
| BEETROOT_SOUP, MUSHROOM_STEW | cuenco + 2-3 ingredientes de granja/cueva baratos |
| BREAD, BAKED_POTATO, COOKIE, CAKE_SLICE | trigo/patata/cacao/lácteos de granja; baratas por unidad |
| COOKED_* (carne/pescado), RAW_* | cocina común; ya se compensan con nutrición y tiempo |
| CHORUS_FRUIT, HONEY_BOTTLE, SUSPICIOUS_STEW, GOLDEN_APPLE, ENCHANTED_GOLDEN_APPLE | **ya tienen efecto vanilla** (teletransporte, quitar veneno, flor, Absorción+Regeneración): se mantienen |
| ROTTEN_FLESH, CHICKEN, POISONOUS_POTATO, SPIDER_EYE, PUFFERFISH | **ya tienen efecto negativo vanilla** (Hambre, veneno, náusea): se mantienen |

\* `ROTTEN_FLESH`: los 9 puntos son si no tuviera Hambre; con Hambre la digestión se apaga.

Huecos de la lista vanilla: lo que no está en la tabla es un ítem de otro mod y usa sus
`FoodProperties` y su `eatSeconds` tal cual. Un tag opcional `cortescombat:no_digestion` saca a un
consumible de la digestión (como la encantada); el efecto compensatorio se aplica al terminar de
comer, como los efectos vanilla de `FoodProperties`.

## 6. Pociones y otros consumibles

### 6.1 Pociones (carril de emergencia)

| Consumible | Vanilla | Cortés Combat |
|---|---|---|
| Poción de curación I / II | 4 / 8 hp | **6 / 12 hp** (instantánea, arrojadiza igual, cuenta como `heal()`) |
| Poción de daño I / II | 6 / 12 hp | **6 / 12 (se queda)**; se corrige la fila errónea de DESIGN §5 |
| Poción de regeneración | 1 hp / 2,5 s (I), /1,25 s (II), 45 s | **igual**; cura **sin gastar comida** (su nicho), no da digestión |
| Resto de pociones | — | sin tocar |

Ventajas nuevas de las pociones:

1. **Se apilan hasta 8** (bebibles, arrojadizas y persistentes). El mismo contenido apila; dos
   pociones distintas no (el componente de contenido las separa).
2. **Beber no se interrumpe por ninguna clase de daño** (regla por `UseAnim.DRINK`, ver §4).

Y además:

3. **Se beben en 10 t (0,5 s)**: nueva clave `potionDrinkTicks`; **miel 60 t (3,0 s)** y **leche
   40 t (2,0 s)** (`honeyDrinkTicks`/`milkDrinkTicks`), y el resto de líquidos en `drinkTicks` =
   20 t (botella ominosa y líquidos de otros mods).
4. **Sin enfriamiento**: el coste es el inventario y los 10 t de bebida.

### 6.2 Manzanas doradas

- **Manzana dorada normal**: es una **comida normal**: 32 t de masticar (como siempre), digestión
  4 s / 16 puntos, y sus efectos vanilla (Absorción I 2 min + Regeneración II 5 s). `alwaysEdible`.
- **Manzana dorada encantada**: es **consumible de combate**: **sin digestión**, se come en
  **16 t (0,8 s)**, efectos vanilla (Absorción IV 2 min + Regeneración II 20 s + Resistencia I +
  Resistencia al fuego 5 min). `alwaysEdible`.

### 6.3 Reglas que cruzan todo

- **Cicatrizador** sigue reduciendo toda curación que pase por `heal()` (natural, poción de
  curación, regeneración, manzana dorada); no toca la digestión.
- **Absorción** no cuenta como vida curada y no gasta comida.
- **Efecto Hambre**: apaga la digestión (reloj lento, sin punto extra) y la saciedad se descuenta
  al doble; la saturación se conserva para cuando pase el efecto.
- **Muerte**: se pierden saciedad y saturación (respawn limpio).
- **Desconexión**: saciedad y saturación persisten (son progreso pagado con el ítem); los dos
  relojes cortos no.
- **Sin digestión y con hambre 0**: inanición vanilla (mismas condiciones de vida/dificultad);
  con saciedad > 0 el reloj repone en vez de matar.

## 7. HUD y lectura

- La barra de hambre queda igual (10 muslos = 20 puntos, la reserva de curación).
- Mientras hay **digestión** (saciedad > 0): **subrayado plateado** bajo la barra, proporcional a
  la saciedad restante, y los muslos se van rellenando con su animación de siempre en cada pulso.
  Sin barras nuevas ni números en pantalla.
- **Tooltip de cada comida** (cliente, `ItemTooltipEvent`, es/en): **con íconos sprite** (16×16,
  como la lente del Colimador) y texto — `Saciedad: +12 s de digestión` y
  `Saturación: +2 puntos extra`. Así se compara una manzana con un bistec sin abrir la wiki.
- Las manzanas doradas encantadas no muestran líneas de digestión; la normal sí.

## 8. Config (server, TOML) — claves

| Clave | Default | Qué es |
|---|---|---|
| `healInterval` | **10** (antes 40) | ticks por hp curado (existente) |
| `healFoodCost` | 1 | comida por hp curado (existente) |
| `minFoodToHeal` | 6 | piso para que cure (existente) |
| `foodRegenInterval` | **20** (antes 80) | reloj **lento** (sin digestión) y ritmo de inanición (existente) |
| `digestionInterval` | **10** (nueva) | reloj **rápido** con digestión |
| `satietyTicksPerNutrition` | **20** (nueva) | ticks de saciedad por punto de nutrición |
| `potionDrinkTicks` | **10** (nueva) | duración de beber pociones |
| `honeyDrinkTicks` | **60** (nueva) | duración de beber miel (lenta a propósito) |
| `milkDrinkTicks` | **40** (nueva) | duración de beber leche |
| `drinkTicks` | 20 | duración del resto de líquidos (botella ominosa, líquidos de mods) (existente) |
| `survivalRework` | true | interruptor maestro (existente); también gamerule por mundo |

"Cuánto extra da la saturación": **1 punto por pulso mientras quede** (fijo; si el playtest pide
más, se agrega clave).

## 9. Implementación — mapa y contratos (sin código todavía)

- **Reglas puras (`SurvivalRules`)**: extender `step` con `satietyTicks`, `saturationUnits`,
  `hungerEffect`, y devolver `pointsAdded`, `saturationSpent`, `satietyLeft`. Sigue sin importar
  Minecraft (contrato de portabilidad).
- **Comer**: seam sobre `FoodData.eat(FoodProperties)` (1.21.1; verificar la firma de 1.20.1 con
  `javap`) para **cancelar** la suma vanilla de nutrición/saturación y fijar los medidores desde
  `FoodProperties`.
- **`canEat`**: seam sobre `FoodData.needsFood()` / `Player.canEat` para permitir comer con la
  barra llena si falta digestión.
- **Tick**: sigue siendo el reemplazo total de `FoodData.tick` (`FoodDataMixin` +
  `SurvivalTicker`), con las dos velocidades y las reglas nuevas.
- **Interrupción**: `EatInterruptHandler` pasa a cortar sólo `UseAnim.EAT` (la comida sólida);
  `UseAnim.DRINK` (pociones y líquidos) nunca se corta por daño. Ojo: `GuardHandler.isEating`
  incluye EAT y DRINK para bloquear levantar la guardia; eso se queda.
- **Duración de uso**: el seam de `ItemStack#getUseDuration` (hoy `ItemStackDrinkDurationMixin`)
  pasa a leer una **tabla pura** por ítem: pociones (`PotionItem`) → `potionDrinkTicks` (10 t);
  miel → `honeyDrinkTicks` (60 t); leche → `milkDrinkTicks` (40 t); resto de `DRINK` →
  `drinkTicks` (20 t); y **tabla de masticar** para `EAT` (§5: 16/24/32/40 t; la manzana dorada
  normal queda en 32 t, la encantada en 16 t, el calamar seco/fruta del coro y snacks en 16 t).
- **Efectos compensatorios** (§5.6): se aplican al terminar de comer, junto a los efectos vanilla
  de `FoodProperties` (mismo punto de enganche que el eat/finishUsingItem), y son
  `MobEffectInstance` normales (Visión nocturna 45 s, Absorción I 20 s, Regeneración I 5 s).
- **Pastel**: la rebanada no pasa por `FoodProperties` sino por `FoodData.eat(int, float)` desde
  `CakeBlock#eat` (verificado en la fuente de 1.21.1). El seam de comer cubre **las dos firmas**:
  `eat(FoodProperties)` y `eat(int, float)`, para que la rebanada también fije saciedad/saturación
  y no sume nutrición.
- **Apilar pociones a 8**: seam sobre el tamaño máximo de pila (`Item#getDefaultMaxStackSize` o
  el equivalente de 1.20.1, a verificar con `javap`) devolviendo 8 para `PotionItem`,
  `SplashPotionItem` y `LingeringPotionItem`.
- **Estado**: `saciedad` (int, persistido) y `saturación` (float, persistido). Confirmar con
  `javap` si `FoodData.setSaturation` viaja al cliente en 1.20.1; si no, se sincroniza aparte.
- **HUD**: la capa `FOOD_LEVEL` para el subrayado plateado.
- **Tooltip**: cliente, `ItemTooltipEvent`, es/en, con dos sprites 16×16 (saciedad/saturación)
  dibujados junto al texto, como `ColimadorLensTooltip`.
- **Compat con AppleSkin**: si está, su overlay de saturación mostrará nuestro pool de saturación
  (justo lo que interesa: los puntos extra). Interacción conocida.

## 10. Decisiones cerradas (2026-12-17)

1. Comer con la barra llena permitido si saciedad/saturación no están al tope. **Sí**
2. Comer renueva por **máximo** (no apila). **Sí**
3. Saciedad y saturación se pierden al morir y persisten al reconectar. **Sí a las dos**
4. Ritmo: daño ≫ curación > penalización; los números de §2 son la base a playtestear.
5. Manzana dorada: **normal como siempre (32 t, con digestión)**; **sólo la encantada** tiene
   trato especial (16 t y sin digestión).
6. El efecto **Hambre apaga la digestión** y drena la saciedad al doble. **Sí**
7. HUD: **subrayado plateado** + **tooltip con íconos sprite**. **Sí**
8. Poción de daño queda en 6/12; curación I/II = 6/12. **Sí**
9. Las comidas con material único o plato de 4+ ingredientes reciben efecto compensatorio; las
   que ya traen efecto vanilla se mantienen: zanahoria dorada → Visión nocturna 45 s, tarta de
   calabaza → Absorción I 20 s, guiso de conejo → Regeneración I 5 s. **Sí** (§5.6)
10. Los líquidos no se interrumpen por daño, pero la **miel tarda 60 t (3 s)** y la **leche 40 t
    (2 s)**: la ventaja se paga con tiempo. **Sí**

Pendiente de playtest (ajustable por config, sin recompilar): `healInterval`,
`foodRegenInterval`, `digestionInterval`, `satietyTicksPerNutrition`, `potionDrinkTicks`.
