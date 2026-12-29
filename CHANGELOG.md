# Changelog

Historia del mod. `AGENTS.md` tiene lo que hay que saber **ahora**; esto es lo que se pensó y se
midió en el camino. Los números de las decisiones racionales están en `AGENTS.md`; los de los bugs
que las costaron están acá.

Las tres cuentas largas que se movieron acá son **el riptide del tridente** (el dash de vanilla
leído entero), **el lunge de la ropera** (cinco bugs del mismo tipo) y **la tanda de las siete
armas** (doce bugs, cinco rondas de playtest). Las tres tienen la misma forma: **un número que
parece controlar algo y no lo controla.**

## Versión de broma del Día de los Inocentes: UltraHotMaximusFurFun2026 (2026-12-28, rama `fools-2026-furfun`)

Versión secreta de broma, **solo 1.21.1**, en su propia rama local (no se pushea ni toca `main`).

- **Vida = amor**: la barra de vida vanilla se reemplaza por corazones de amor que empiezan
  vacíos y se llenan al recibir daño o besos. Al llenarse, el jugador explota (partículas de
  corazón, sonido de explosión), suelta corazones y cubetas de leche al piso, muere con el tipo
  de daño `cortescombat:love_explosion` (mensaje "explotó de amor") y revive con el amor en cero.
  Todo daño al jugador se convierte en amor (`LivingIncomingDamageEvent`, prioridad HIGHEST).
- **Barra de hambre fuera**: la capa vanilla `FOOD_LEVEL`, el subrayado de digestión y el hambre
  se apagan; el estómago se mantiene lleno cada tick.
- **Todos los mobs son furros besucones**: cualquier `Mob` que entra al mundo se cancela y se
  reemplaza por un `cortescombat:furro` (también los que ya estaban en el mundo, cada segundo a
  48 bloques). Los furros son `Monster` con melee vanilla; su daño se convierte en amor. Un
  spawner ambiental suelta furros alrededor del jugador cada 10 s (tope 8 cerca).
- **PNGs billboard**: furro, Antonieta y vendedor se dibujan con un quad billboard que mira a la
  cámara. El jefe (Helluva Bunny) es un conejo de Minecraft de verdad con sombrero de bruja modelado (`WitchHatModel`/`WitchHatLayer`), escala x3.
- **Clases**: pantalla al entrar a un mundo sin clase (Chud, Bogus, Pingus y Tripalopus) que
  fija stats por modificadores de atributo (daño, velocidad, armadura, amor máximo) y entrega un
  arma única del mod (martillo de hierro, daga de diamante, arcabuz + 8 firestones, alabarda de
  hierro). La clase sobrevive a la muerte; el amor no.
- **Vendedor IA**: NPC que aparece cada tanto cerca de un jugador (primero a los 20 s, luego cada
  2 min, dura 3 min). Al click derecho abre una pantalla con ofertas: armas de más tier del mod,
  armaduras de diamante/netherite, firestones y el Bálsamo Antiamor (baja 3 corazones de amor).
  Se paga con **RAM**, item que cae de los furros al morir (1-3).
- **Helluva Bunny**: jefe final (200 de vida) que aparece a los 30 minutos de juego; un contador avisa a los 10 y 20 minutos de que "se acerca el Fin". Suelta 16-32 RAM, tiene sermón de amor (pulso de 8 bloques con aviso) y camada de furros, y muere de forma ridículamente épica (rayos, totems, dragón, explosión) con mensaje final ridículo y créditos todos de "Mateo O Algo".
- **Antonieta**: perro trajeado que persigue, se planta totalmente y se infla con la mecha; al explotar sale volando sin morir y puede volver a explotar.
- **Nombres/versión**: `mod_name` = "Cortés Combat UltraHotMaximusFurFun2026";
  `mod_version` = `2026.12.28-furfun`.
- **Red**: 5 payloads nuevos opcionales (`love_state`, `open_class`, `choose_class`,
  `open_vendor`, `vendor_buy`), todos por clones de `registrar.optional()`.
- **Advertencia antes de entrar**: antes de cargar un mundo existente (lista de mundos o Quick
  Play) sale una confirmacion (`WorldOpenFlowsFurFunMixin` sobre `openWorld`) que avisa que es
  una broma del Dia de los Inocentes (en ingles "Day of the Innocents", no April Fools) y que
  todos los mobs del mundo se vuelven furros; confirmar entra y cancelar vuelve atras sin cargar
  nada (`screen.cortescombat.furfun.warning.{title,body,confirm,cancel}`).
- **Ronda de la tienda por páginas y los juguetes de Ali BaBá**: la tienda del robot ahora se
  pagina (16 ofertas por página, flechas < > y rueda del mouse) y vende mucho más: 7
  herramientas/armas encantadas (pico, hacha, pala, espada, arco y dos roperas), 7 pociones
  (curación, rapidez, fuerza, regeneración, visión nocturna, resistencia al fuego y daño arrojadizo)
  y 5 objetos divertidos únicos: **Sombrero de Ali BaBá** (25 % de descuento mientras esté en el
  inventario), **Micrófono de Napoleoco** (16 flechas por click), **Mecha de Antonieta** (explosión
  que sacude mobs y te lanza por el aire), **Mando del Vendedor** (abre la tienda desde cualquier
  lado) y **Paquete Sorpresa** (8 resultados al azar). Las ofertas pueden llevar encantamientos o
  pociones y se hornean en pilas reales (VendorStacks). El **Arcabuz** recarga la mitad (25 t) y
  la mecha dura la mitad (10 t; Mecha Corta escala proporcional). Se quitó el mod Punchy del
  cliente de desarrollo.
- **Ronda del vendedor robot y el Invocador**: el vendedor IA ahora es un robot mecánico de 4
  patas modelado en 3D (cuerpo = cámara de vidrio con el logo de QwenAI flotando y girando
  adentro), animado (patas, balanceo, antena, cabeza que sigue al jugador), con sonidos mecánicos
  sintetizados con ffmpeg (idle, servo, beep, apertura, compra y paso) y 14 frases sobre QwenAI y
  AliBaBa. Su tienda se rediseñó con un close up animado de la cara, la frase del momento, tu RAM
  y ofertas en filas con icono y precio. Además vende el **Invocador de Helluva Bunny** por 300
  RAM: click derecho llama al jefe al lado tuyo y congela el reloj del Fin.
- **Ronda de Napoleoco, el vaciado del amor y el arreglo de créditos**: cuando algo que no es el
  jugador mata al Helluva Bunny igual salen la muerte épica y los créditos (y al salir los créditos
  desaparecen todos los mobs del mod y el jugador no puede morir). Matar un mob baja 1 corazón de
  amor y el amor se vacía 1 cada 10 s. Nuevo mob **Napoleoco**: orbita al jugador como un esqueleto
  durante 5 s, se planta 1,5 s y dispara 2 flechas por tick con la mira girando muy despacio hacia
  el jugador, y repite; suena con 
apoleoco.ogg igual que el furro. Antonieta usa sus sonidos
  propios (ntonieta_idle.ogg y ntonieta_explosion.ogg).
- **Ronda de la empatía básica y Antonieta**: los textos del jefe ahora satirizan la falsa empatía
  sin nombrarla (el "don de la empatía básica, la solidaridad y el amor" repetido como eslogan, con "o algo"/"or something" suelto),
  el jefe es grande de verdad (escala 3.0) con el nombre arriba del sombrero;
  muerte épica + mensaje final centrado en `CreditsScreen` con los créditos todos de "Mateo O Algo" (`OpenCreditsPayload` y
  `CreditsScreen`, que al cerrarse saca al jugador del mundo); Antonieta nueva (explota, sale volando, no muere y repite); el jefe nace en
  piso firme cercano también bajo tierra y los furros de su camada ya no nacen dentro de la piedra.: el furro tiene voz propia (`inocentes/furry_sound.ogg`, mono: idle, daño y

- **Ajustes de playtest**: el furro tiene voz propia (`inocentes/furry_sound.ogg`, mono: idle, daño y
  ataque con pitch propio y variacion), corre mas y pega menos lejos, y cada uno sale de un tono
  distinto (hue por UUID) con el sprite real. El amor se convierte despues del bloqueo y la armadura:
  escudo y guardia cubren los besos y la armadura reduce el amor recibido. El HUD de corazones va en
  una fila y la barra de armadura queda encima. Fix: crash al golpear con drops (RAM) en el cono.- **Verificación**: 1055 tests verdes (27 nuevos en 4 clases), build limpio del jar 1.21.1,
  server dev con RCON (28 furros convertidos al cargar el mundo, `summon minecraft:zombie` →
  furro, atributos 8/200/20), cliente dev con Quick Play sin errores.

## Ronda del crash de Opposing Force y el spam de consola (2026-12-28)

- **Crash del pack de prueba (1.20.1) localizado**: `ArrowCritTrailMixin` era `@Redirect(require = 1)`
  sobre `AbstractArrow#tick -> Level#addParticle`. Opposing Force 2.0.3
  (`opposing_force.mixins.json:AbstractArrowMixin`) tiene un redirect identico con la misma
  prioridad (1000): Mixin loguea `@Redirect conflict. Skipping cortescombat...` y el nuestro queda
  sin targets -> `InjectionError: Critical injection failure: Redirector
  cortescombat$noVanillaCritTrail ... (0/1) succeeded` -> `MixinTransformerError` y el cliente
  muere. **La traza sale por stderr, no por `latest.log`**: el log se corta en el WARN del conflicto
  y no hay FATAL, que es el "log sin senal" del reporte. Reproducido con los 25 jars del
  `manifest.json` del pack (Forge 47.4.28, Java 17): crash a los ~13 s con el jar 1.7.1b; con
  `require = 0` llega al titulo (`Sound engine started`, `[onda] horneado=true`), stderr vacio.
  Ahora cede el target: Opposing Force apaga las estrellitas a su manera y nuestro rastro
  (`ProjectileTrail`) no depende de ese redirect.
- **Spam de consola del arcabuz**: `[arcabuz] held=...` (y los otros 8 `LOG.info` de Arcabuz, 4 de
  Lunge, 4 de WardenSonicHandler y 1 de WardenSonicClient) salian en INFO incondicional; en un
  servidor publico cada press/release del boton derecho llenaba la consola. Pasan por `diag(...)`,
  detras de `CombatTrace.on()` (`/cc trace` o `debug = true`), igual que `[guardia]`. Guard en
  `ClientWiringTest.theLeftoverTracesAreGated` (un solo `LOG.info` por archivo y el helper gated).
- **Ojo con el otro spam de la captura**: `co.co.co.bl.ReactorNetworkKt` (`[red] rebuild en
  minecraft:the_nether: 0 cables ...`) NO es de Cortes Combat; es un mod Kotlin aparte del servidor.
- **Clave con Clockwork (Umbra)**: el conflicto de `CrossbowHoldMixin` con `clockwork` que si
  aparece en el `latest.log` de Umbra es `require = 0` y no tumba nada; la partida de Umbra muere
  sin linea FATAL (misma firma: mirar stderr/consola de CurseForge, no `latest.log`).

## Ronda de rebalanceo 1.7.1b (2026-12-22)

Rebalanceo numerico pedido antes de lanzar 1.7.1b y durabilidad propia por familia para las armas
del mod. Los porcentajes se aplicaron literalmente sobre el numero vigente de cada perfil.

- **Pala**: radio +20 % (35/30 -> 42/36 grados), rango +10 % (3.0 -> 3.3), dano -0.5 (nuevo
  `ShovelRebalance`, delta -0.5 en `RebalanceMath.SHOVEL_REMOVED`, en las dos patas y sobre el tag
  `#minecraft:shovels`), knockback +10 % (1.365/0.156 -> 1.5015/0.1716) y velocidad de carga +20 %
  (33 / 1.20 = 27.5 -> **28 ticks**; el bono 0.4 sigue igual).
- **Hoz**: radio -10 % (60/50 -> 54/45) y rango +5 % (3.2 -> 3.36). Dano, tempo y resto sin tocar.
- **Daga**: rango +15 % (2.9 -> 3.335), radio -25 % (49/31 -> 36.75/23.25), knockback -30 %
  (0.14/0.03 -> 0.098/0.021) y dano de familia +0.5 (1.0 -> 1.5).
- **Shotel**: knockback +5 % (0.38/0.06 -> 0.399/0.063), velocidad de carga +20 % (20 / 1.20 =
  16.67 -> **17 ticks**) y dano de familia -0.5 (2.0 -> 1.5).
- **Hacha**: radio -50 % (35/25 -> 17.5/12.5), rango -10 % (3.4 -> 3.06) y velocidad de carga +10 %
  (66 / 1.10 = **60 ticks**).
- **Ropera**: radio +5 % (13/16 -> 13.65/16.8), rango +10 % (3.6 -> 3.96), cooldown del lunge
  -25 % (`LungeDamage.COOLDOWN_FACTOR` 8.0 -> 6.0; 80 -> 60 ticks base), knockback -50 %
  (0.16/0.03 -> 0.08/0.015) y dano de familia +0.5 (6.5 -> 7.0).
- **Velocidad de ataque cargado**: se lee como velocidad de carga; `ticks = round(previos / (1 +
  %/100))`. Con 20 % y 33 ticks el medio punto redondea para arriba (28); con 66 y 10 % cae en 60
  exacto.
- **Durabilidad por familia (36 armas)**: cada familia tiene su factor sobre los usos del tier
  (`Math.round(usos_material * factor)`, piso 1): **daga 0.60, ropera 0.80, shotel 0.90,
  alabarda 1.25, martillo 1.50 y guanteletes 0.70** (menos que la ropera y mas que la daga).
  Ejemplos de hierro: daga 150, ropera 200, shotel 225, alabarda 313, martillo 375 y guanteletes
  175; netherite: 1219 / 1625 / 1828 / 2539 / 3047 / 1422. El arcabuz (250) y el colimador (2000)
  ya tenian la suya. Implementacion: `WeaponFamily#durabilityFactor` y `durabilityFor`,
  `CortesTier` ahora es `(material, uses)` con overload `of(material, uses)`, y tanto
  `CortesWeaponItem` como `GloveItem` pasan `CortesTier.of(material, family.durabilityFor(material))`
  en las dos patas. En 1.21.1 `GloveItem` extiende `TieredItem` (no `SwordItem`), gana reparacion y
  valor de encantamiento.
- **Guanteletes: durabilidad y stack de dos**: la validacion de vanilla no deja un item con
  durabilidad y MAX_STACK_SIZE mayor a uno en las properties, asi que el componente queda en 1 y
  `GloveItem#getMaxStackSize(ItemStack)` devuelve **2** (`WeaponFamily.stackSize()` es 2 para
  GUANTES), sin mixin ni `stacksTo`. La receta usa `stackSize()` y entrega el par en una sola pila;
  un par intacto se apila y, dañado, vanilla ya no lo fusiona. `GloveItem` sigue siendo su propia
  clase para las reglas de manos duales y el nombre del Guardian.
- **Encantamientos genericos de los guanteletes**: Unbreaking, Mending y Vanishing (por
  `#minecraft:enchantable/durability`), Sharpness/Smite/Bane of Arthropods (por `blade`/`all`) y
  **Knockback** (se agrega `#cortescombat:profile/guantes` a `enchantable/shove` en las dos patas).
  En 1.21.1 lo resuelven los tags existentes + `shove`; en 1.20.1 `GloveItem#canApplyAtEnchantingTable`
  enumera esos siete porque la categoria vanilla solo mira `SwordItem`/durabilidad. Tambien se
  corrigio el factor x0.8 de dano de los guantes en la pata 1.20.1, que habia quedado sin aplicar
  (ahora 4.8 de ataque con guantelete de hierro en las dos, modificador 1.8).
- **Consecuencias de bandas**: el -25 % de radio de la daga la baja de la banda `WIDE` a `MEDIUM`
  (36.75 grados) y `ConeSize` re-deriva sus bordes a los huecos nuevos (21.25 / 29 / 39.375 / 50 /
  67.5); la daga (+15 % rango = 3.335) y el hacha (-10 % rango = 3.06) pasan a categoria `MEDIUM`
  por los umbrales automaticos de `WeaponCategory`.
- **Trampa 1.20.1 (crash arreglado antes de publicar)**: el primer intento puso un `switch (this)`
  en `WeaponFamily#durabilityFactor`; javac 17 lo junto con el switch de `WeaponProfile` de
  `materialsFor` en el sintetico `WeaponFamily$1`, cuyo `<clinit>` llama a `WeaponFamily.values()`
  y en la pata 1.20.1 reventaba la inicializacion del enum (`$VALUES is null`) durante el
  `CONSTRUCT`. Ahora el factor es un campo de cada constante.
- **Bug del duelo: la offhand no se gastaba**: el desgaste del golpe siempre cobraba la mano
  principal (`ItemDamage.damageMainHand`), asi que en un duelo el arma de la izquierda quedaba con
  la barra intacta para siempre. Ahora `ItemDamage.damage(player, 1, hand)` cobra la mano que
  golpeo (la misma que ya decide el arma, la carga y el cooldown), con el `EquipmentSlot` correcto
  en las dos patas; el par de guanteletes se desgasta por turno, un guante por golpe.
- **Guardas**: `WeaponDurabilityTest` (4 metodos: factores, 36 usos, guantes entre daga y ropera
  con stack de dos, cableado en las dos patas), `GloveEnchantmentsTest` (4: lista de 1.20.1, tags
  generados en las dos patas, factor x0.8 de dano en las dos patas, receta de a dos),
  `WeaponRetuneTest` (4: reach, carga/knockback, dano/lunge, ShovelRebalance en las dos patas);
  actualizados `WeaponTablesTest`, `AxeBalanceTest`, `SabreDoubleTest`, `ConeSizeTest`,
  `ChaoticArchetypeTest`, `AutoCompatWiringTest`, `BalanceFilesTest` y `LungeSweepTest`.
  **2252 tests verdes** (316 suites); ambas patas compilan; server 1.20.1 real `Done (3.610s)` con
  solo los avisos ajenos de siempre (simplyswords y HammerLib); los YAML de balance de
  ropera/daga/shotel se regeneran con `.bak`. Verificado por RCON en las dos patas: zombi con pala
  de hierro 6.0 de ataque (base 3 + modificador 3.0 tras -0.5) contra 3.0 de manos vacias; en
  1.20.1 ademas ropera de hierro 12.0 (7+2+3), daga 6.5 (1.5+2+3) y shotel 6.5 (1.5+2+3);
  guantelete de hierro 4.8 en las dos (modificador 1.8 = (1+0.5+2)*0.8-1) y `/enchant` por RCON:
  Unbreaking, Mending, Vanishing, Sharpness, Smite, Bane y Knockback entran; Fire Aspect, Looting
  y Sweeping Edge no. Stack verificado en las dos patas por RCON: tres guanteletes de a uno
  tirados juntos se fusionan en una pila de **2** y otra de 1 (con `Damage: 0`, durabilidad viva).
  Clientes dev 1.20.1 y 1.21.1 hasta `Sound engine started` sin errores del mod
  (el 1.20.1 con HammerLib/ImprovableSkills movidos un momento porque HammerLib crashea solo en
  dev, y restaurados; el 1.21.1 con Punchy cediendo el redirect como esta disenado).

## Release 1.7.0 (2026-12-18)

**Publicada:** https://github.com/CerebroCanibalus/cortes-combat/releases/tag/v1.7.0
(tag `v1.7.0`, rama `main`).

**La nota publica para el jugador y el modder** es `docs/release-notes-1.7.0.md` (en ingles) y es
el cuerpo de la release de GitHub. Cubre Dreadlens (el rework del Colimador), el Warden nuevo,
la ballesta modular, los guanteletes, la doble mano y las dos manos, el HUD/arco/preview, la
supervivencia nueva, la seccion de autores de packs y los bugs historicos arreglados.

| Archivo | Bytes | SHA-256 |
|---|---|---|
| `cortescombat-1.7.0-1.20.1.jar` | 15.350.146 | `75C3C216662240D93F67042DE95BB93805304CB93331A2C0C321DDED8BD397A4` |
| `cortescombat-1.7.0-1.21.1.jar` | 15.332.432 | `24187D2B1E09837C58EEE2E368F1BE042D25867C4DF260056CEB4D4265EE0457` |

- **Mini ronda de oido (misma 1.7.0):** +30 % al rango de escucha del Warden y de los sculk:
  `wardenHearing` 32 -> **41.6** en las dos configs y en `WardenTuning.DESIGN`; `SculkHearing`
  redondea para arriba los radios enteros (8 -> 11, 16 -> 21) via `SculkHearingMixin` (Warden,
  sensor, calibrado y shrieker; metodo m_280351_) y `SculkCatalystHearingMixin` (catalizador;
  m_142078_, porque un solo mixin multi-target no compila en 1.20.1 por el conflicto de SRG).
  `SculkHearingTest` nuevo (4 casos, total **2163 verdes**); TOMLs runtime parcheados a 41.6.
- Build de las dos patas; **2163 tests verdes**; `mods.toml` y `neoforge.mods.toml` con
  `version="1.7.0"`, `displayName` en UTF-8 real, cero clases de test, refmap presente en el jar
  de 1.20.1 (con los dos mixins nuevos), y el `META-INF/jarjar/snakeyaml` adentro en las dos.
- Server 1.20.1 real con el jar final: `Done (3.706s)`, `Summoned new Arrow`, cero `Caused by`
  (solo el error ajeno de `simplyswords`). Server 1.21.1 dev `Done (1.480s)` con 0 problemas.
- `en_us` del jar dice `Dreadlens` y `es_es` conserva `Colimador`; sin restos de `Starlens`.
- Los dos jars reemplazados como assets de la misma release `v1.7.0`; en `dist/` con el nombre
  publico, y el tag `v1.7.0` movido al commit final.
- **Fix de minado en creativo (misma 1.7.0)**: un solo click en un bloque no rompia; habia que
  sostener el boton. Dos causas: `OffhandSwing.claimed` quedaba prendido tras un press de la
  offhand (el `claim()` de `SwingInputHandler` devolvia OURS para siempre y `MinecraftAttackMixin`
  cancelaba `startAttack`), y el escape de minado en `SwingInputHandler.press` estaba despues de
  la guardia y del cooldown, devolviendo REFUSED. Ahora `claimed` se limpia en `OffhandSwing.tick`
  y en `release`/`abandon`, y `target.isEmpty() && isOnBlock` corre antes de esas puertas.
  `CreativeMiningWiringTest` nueva (2); **2165 verdes**; build limpio de las dos patas; server 1.20.1
  `Done (3.608s)` + `Summoned new Arrow`; server 1.21.1 `Done (1.354s)` 0 problemas; jars
  `cortescombat-1.7.0-1.21.1.jar` (`0135C433...`) y `cortescombat-1.7.0-1.20.1.jar` (`107F82DE...`).
- **Fix de crash de cliente Forge 1.20.1 (misma 1.7.0)**: `GloveInHandLayerMixin` tenia el handler
  `@Redirect` de `ItemInHandLayer#renderArmWithItem` como `static` con el receptor primero; el
  Mixin 0.8.5 de Forge 1.20.1 exige que `static` coincida con el metodo objetivo (de instancia) y
  lanzaba `InvalidInjectionException` al registrar renderers (el 1.21.1 con Mixin 0.8.7 no lo
  notaba). Ahora es de instancia; `GloveWornWiringTest` lo guarda. **2165 verdes**; build limpio;
  cliente dev 1.20.1 arranca hasta el titulo sin errores de mixin (con los mods de prueba viejos
  movidos temporalmente y restaurados); server 1.20.1 `Done (4.012s)` + `Summoned new Arrow`;
  server 1.21.1 `Done (1.784s)` 0 problemas; jar 1.21.1 `5F3BE4B9...`, 1.20.1 `3231E977...`.
- **Fix de render 1.20.1: Colimador y rastro (misma 1.7.0)**: crash al disparar el Colimador
  (`Not filled all elements of the vertex` en `ColimadorBeamRenderer.vertex`): en 1.20.1
  `BufferBuilder` descarta en silencio el elemento fuera de turno y `POSITION_TEX_COLOR` pide
  posicion -> **uv** -> color; estaba color -> uv. Mismo orden corregido en
  `ProjectileTrailRenderer` (mismo formato, crash latente al dibujar rastros) y `.endVertex()`
  agregado en las lineas de `ConeDebugRenderer`/`WardenDebugRenderer`. `V120VertexOrderWiringTest`
  nueva (2). **2167 verdes**; ambas patas compilan; server 1.20.1 `Done (4.067s)` + `Summoned new
  Arrow`; jar 1.20.1 `907224F3...` (1.21.1 sin cambios `5F3BE4B9...`).
- **Fix de crash al golpear en 1.20.1 (misma 1.7.0)**: `CopperEffects.isCopperWeapon` del gemelo
  v120 no tenia la guarda `if (!family.existsIn(WeaponMaterial.COPPER)) continue;` que el main si
  tiene; al iterar GUANTES (sin cobre) `family.itemName(COPPER)` tiraba `no guantes in copper` en
  cada golpe (stack en `Arcabuz.fire` -> `LivingHurtEvent` -> `CopperEffects.onIncomingDamage`).
  Guarda agregada; `CopperGuardWiringTest` nueva (1). Tambien se agrego diagnostico temporal del
  haz del Colimador (log de shader cargado y primer trazo) para investigar su invisibilidad.
  **2168 verdes**; server 1.20.1 `Done (3.793s)` + `Summoned new Arrow`; jar 1.20.1 `441A6977...`.
- **Fix de arranque en Kilt/Fabric (misma 1.7.0)**: `LocalPlayerBowMixin` usaba `@Redirect` sobre
  `aiStep` `isUsingItem` con `ordinal = 1`, la segunda llamada que agrega el parche de NeoForge
  (el `aiStep` vanilla solo tiene la del freno); en Kilt el bytecode vanilla no la tiene y Mixin
  escaneaba 0 objetivos y tumbaba el arranque. Ahora ese redirect lleva `require = 0` (en NeoForge
  aplica igual; en Kilt se saltea sin crashear). `BowWiringTest` guarda el `require = 0`.
  **2165 verdes**; build limpio de las dos patas; server 1.20.1 `Done (3.769s)` + `Summoned new
  Arrow`; server 1.21.1 `Done (1.452s)` 0 problemas; jar 1.21.1 `B33D544A...`, 1.20.1 `2A277CB0...`.
- **Paridad 1.20.1 (misma 1.7.0, ronda final)**: cuatro fallos que solo la pata vieja tenia, con la
  regla nueva de **verificar toda funcion en las dos patas** ya anotada en `AGENTS.md`:
  1. **Shaders propios sin `attributes`**: en 1.20.1 `ShaderInstance` solo ata los atributos del
     `VertexFormat` si el JSON trae la llave `"attributes"`; `astral.json`, `trail.json` y
     `astral_block.json` no la tenian y uv/color quedaban cruzados (haz del Colimador y estela de
     flechas invisibles). Agregada con el orden de cada formato; en 1.21.1 es inocua.
  2. **Camara de 1.20.1**: mira hacia +Z con yaw/pitch invertidos; el lente del Colimador se
     rotaba en el espacio local y el haz nacia detras del jugador (log: 1,59 bloques atras). El
     gemelo v120 pasa el lente por `(-x, y, -z)` antes de rotar (`ColimadorLens` v120, sin el
     conjugado de camara).
  3. **Alabarda**: al gemelo v120 de `SpecialInputHandler` le faltaba la rama que manda
     `StanceTogglePayload` (el paquete, `StanceHandler` y `StanceSwitch` ya existian) mas las
     guardas de duelo/guanteletes y comida en offhand; portada: boton derecho alterna
     `corte`/`lanza` con bloqueo de 8 t.
  4. **Capas de la ballesta**: el renderer de items de 1.20.1 ignora el alpha del tinte, asi que la
     punta de modulo y la capa de nivel se veian sin modulo/plantilla; `CrossbowLayerVisibilityMixin`
     (solo v120, cliente) saltea tintindex 1 sin modulo y 2 con nivel <= 0 en `renderQuadList`.
- **Guardas**: `V120FullParityWiringTest`, `V120ClientParityWiringTest` y
  `V120VertexOrderWiringTest`; **2173 verdes** (311 suites, 0 fallos); ambas patas compilan; server
  1.20.1 real `Done (3.677s)` + solo el error ajeno de `simplyswords`; server 1.21.1 por RCON
  `Done (1.446s)`, `Summoned new Arrow` x2 y 0 errores en `latest.log`; cliente dev 1.20.1 y
  1.21.1 hasta `Sound engine started` sin errores del mod (el 1.20.1 sin lineas de diagnostico).
  El asset 1.20.1 es el jar **`-all`** (jarJar con SnakeYAML; el plano no lo trae y el server cae
  en el `CONSTRUCT` con `NoClassDefFoundError: org/yaml/snakeyaml/Yaml`). Jars finales en `dist/`
  y assets reemplazados del release `v1.7.0`. SHA-256: 1.20.1 `75C3C216...`, 1.21.1 `24187D2B...`.

## Cierre de idiomas de la 1.7.0 (2026-12-18)

- **El Colimador se llama Dreadlens en ingles**: interpretacion propia con el peso opresivo e
  imponente del nombre espanol y no el calco tecnico "Collimator"; en espanol y sus siete variantes
  sigue siendo Colimador. **Larvikita** se mantiene igual en todos los idiomas a proposito.
- Revision de los ocho archivos de idioma por pata: mismas 256 claves en todos, sin restos en
  espanol en el ingles, y `enchantment.cortescombat.horizonte.desc` usa el nombre nuevo.
- Changelog publico de la version preparado en `docs/release-notes-1.7.0.md` (ingles, para
  jugadores y modders).

## Ronda del hambre y los consumibles (2026-12-17)

- **La comida deja de dar puntos de hambre**: comer fija **saciedad** (duracion de la digestion:
  `nutricion * 20 t`) y **saturacion** (`round(saturacion vanilla)`, por maximo y no por suma). El
  reloj de comida corre lento (1 punto / s) y, con digestion, rapido (1 punto / 0,5 s) con **+1
  punto extra por pulso** mientras quede saturacion. Hambre apaga la digestion y drena la saciedad
  al doble. La barra llena descansa y no gasta saturacion.
- **Curar 4x mas rapido**: 1 hp cada 0,5 s (2 hp/s) gastando 1 comida por hp; piso 6. El reloj
  lento vuelve a 1 punto/s; el rapido a 2 puntos/s (+ extra). El dano de una pelea sigue muy por
  encima de la curacion.
- **Pociones**: curan 6/12, **apilan hasta 8**, se beben en **10 t** y **no se interrumpen por
  dano**. El resto de liquidos tampoco; la **miel** tarda 60 t (3 s) y la **leche** 40 t (2 s).
- **Manzanas doradas**: la normal es comida normal (32 t y digestion); solo la **encantada** es
  consumible de combate: 16 t y sin digestion.
- **Comidas especiales**: zanahoria dorada -> Vision nocturna 45 s; tarta de calabaza -> Absorcion
  I 20 s; guiso de conejo -> Regeneracion I 5 s. Las que ya tenian efecto vanilla se mantienen.
- **Tiempo de masticar por coste**: 0,8 s snacks/basura, 1,2 s normales, 1,6 s platos fuertes,
  2,0 s guiso de conejo; tabla completa de comidas en `docs/supervivencia-design.md`.
- **HUD y tooltip**: subrayado **plateado** bajo la barra de hambre (fraccion de saciedad) y

### Ajuste de playtest (2026-12-17)

- **No se come seguido**: tras comer queda un cooldown de item (la carga de la ranura, como el
  escudo deshabilitado): **2 s** snack, **6 s** normal, **10 s** plato; y **3 s** tras beber una
  pocion. En cooldown no se puede empezar a comer o beber ese item.
- **Las comidas apilan menos**: snacks **24**, normales **16**, platos **6**.
- **+20 % de tiempo de masticar** en todos los tipos: 19 / 29 / 38 / 48 t.
  tooltip de cada comida con sprites propios (saciedad / saturacion).

## Ajuste de playtest #2 (2026-12-17)

- **Warden**: +15 de dano al golpe basico (13,44 -> 28,44) y +30 % a todas sus habilidades
  (zarcillos 7,8; garra 15,6; pisoton 8,58; embestida 11,7; lanza 3,9; vomito 11,7; grito 10,4).
- **Apagar el rework ahora es vanilla 1:1**: la gamerule `doCortesReworkFood` y la clave
  `survivalRework` de la config apagan de verdad todo (comer, digestion, curacion por comida,
  exhaustion, duraciones, pilas, cooldowns, buffs e interrupcion de comer), y el cliente recibe
  el aviso si se apaga en vivo.
- **Comer manda en el click derecho**: si la offhand trae comida, se come aunque la main tenga un
  tridente, un escudo u otra arma; no se dispara la especial ni se levanta la guardia.
- **Tridente**: la animacion de cargar el lanzamiento (`THROW_SPEAR`) vuelve a verse en tercera
  persona.
- **Hoz**: +1,5 de dano (ahora suma 3,0 sobre la base vanilla).
- **Oro**: la barra de durabilidad de las herramientas de oro ya no se sale de su ranura (medía
  contra 32 usos en vez de los 190 reales); el **pico de oro** ahora mina hierro, cobre,
  lapislazuli y redstone (en piedra y en pizarra profunda).

## Ajuste de playtest #3 (2026-12-17)

- **Se quito la gamerule `doCortesReworkFood`**: el unico interruptor del rework de hambre es la
  clave `survivalRework` de `config/cortescombat-server.toml`; en false el juego queda 1:1
  vanilla. El mundo de prueba habia quedado con la regla en false y apagaba el sistema sin avisar.
- **Tridente de una mano en tercera persona**: el reposo queda casi como sin arma y el brazo se
  estira recien al estocar; al cargar el tiro el brazo va por encima de la cabeza como en vanilla
  (un poco mas atras) con un envion corto al soltarlo; el golpe es una estocada al frente.

## Ajuste de playtest #4 (2026-12-17)

- **Tridente en tercera persona**: ahora apunta siempre hacia donde mira el jugador (los pinchos
  al frente en reposo, al cargar el tiro y al atacar); se agarra por la mitad en reposo y al
  cargar el tiro, y por la parte inferior del cuerpo al estocar.
- **Buff del tridente**: cargar el tiro para lanzarlo ya no frena al jugador.

## Ronda de la azada (2026-12-17)

- **Rework de la azada**: velocidad media-lenta (1,2 golpes/s) y bastante mas dano que crece con
  cada tier (4 / 5 / 6 / 8 / 10 / 12 de wood a netherite) en vez de quedar fijo y correr a 4
  golpes por segundo.
- **Sin habilidad de barrido**: el click derecho ya no hace el barrido de la alabarda.
- **Tajada de hoz en tercera persona**: en reposo se lleva erguida; al golpear se acuesta hacia
  al frente y barre de un lado al otro siguiendo el brazo y el torso.

## Ajuste de la azada (2026-12-18)

- **Hoja arriba en reposo**: la azada se veia al reves en tercera persona; corregido.
- **Agarre**: en reposo por la mitad del mango, al atacar cerca de la punta del mango.
- **Mas lenta**: velocidad media-lenta real (0,9 golpes por segundo) en vez de 1,2.
- **Animaciones nuevas**: guadana de verdad en tercera persona (amague por encima de la cabeza y
  tajo cruzando al lado contrario con el torso) y en primera persona (recorrido mas amplio,
  temblor y gesto de vuelta).

## Buff de escudos (2026-12-18)

- **Escudo 50% mas rapido**: la aguante del escudo se recupera un 50% mas rapido (40 -> 27 ticks
  por punto).
- **Espada por tier**: cada tier de espada que llevas en las manos acelera la recuperacion de tu
  escudo un 5% mas (madera +5%, cobre +7,5%, piedra +10%, hierro +15%, diamante +20%,
  netherite +25%).

## Escudo + espada (2026-12-18)

- **Escudo en la offhand + espada en la main**: los puntos de guardia se suman (3 + 1 = 4).

## Escudo solito en la offhand (2026-12-18)

- **Corregido**: con el escudo en la offhand y la mano principal vacia vuelve a poder cubrirse
  con sus 3 puntos (la mano vacia ya no cuenta como que "pelea").

## Ballesta v2 (2026-12-18)

- **Plantillas de Refuerzo de Ballesta** (nivel 1-4): se instalan en la ranura de plantilla de la
  mesa de herreria (con el kit opcional al lado, sin degradar). Cada nivel suma +1 de dano y +5%
  de velocidad por perno; la ballesta base pierde 2 de dano. Las sueltan los Illagers con una
  probabilidad y calidad mayor cuanto mas dificil el enemigo, y el capitan suma suerte y nivel.
- **Modulos renovados**: Repeticion (rafaga secuencial cargando un solo perno), Perno Pesado
  (atraviesa y sube dano por cuerpo, perforacion escalable), Arpon (cuerda visible y tiron propio
  agachado, fuerza escalable), Detonante (empuje brutal al tirador con dano bajo para saltar),
  Sigilo (emboscada y bonos agachado), Rebote (carambola en bloques y salto entre entidades, con
  asistencia sutil), Carnada de Invocador (ola de Evoker Fangs que cura al tirador), Cepo
  (inmoviliza, lento y corto), Senuelo (caza de animales en radio amplio) y Totem (totem flotante
  al matar con Resistencia y Prisa). Mira sale del catalogo.
- Todos los stats escalables con el nivel de la plantilla; efectos moderados.
- **Correcciones**: la capa de nivel se dibuja en la ballesta (igual que la punta del modulo) y la
  plantilla tiene su propio sprite de nivel; y las ballestas vuelven a disparar (el id sincronizado
  del perno se registraba tarde y hacia saltar la creacion de la flecha).

## Detalles chicos: kits, avisos y el paso junto al Warden (2026-12-18)

- **Kits de mejora**: ahora apilan hasta **8**.
- **Totem**: el aviso es la frase fija *¡Non fuyades, cobardes y viles criaturas, que un solo
  caballero es el que os acomete!*, en dorado y negrita, igual en todos los idiomas (no se traduce).
- **Armas de dos manos**: el aviso pasa a un subtitulo rojo con simbolo:
  `⊘ El arma que llevas ocupa ambas manos`.
- **Warden**: si te moves agachado o de pie a menos de 1,5 bloques, siente tu paso y su aggro sube
  muy rapido (unos 3 s hasta llenarse) y se refleja en su latido, que acelera al instante al
  cambiar el aggro; el cliente manda solo los bordes de tu movimiento propio, asi que mirar
  alrededor o ser empujado por otra causa no cuenta.


## Ajustes de playtest de la ballesta (2026-12-18)

- **Debuff general**: el perno base queda en **5 de dano**.
- **Detonante**: **+25% de dano de flecha**.
- **Repeticion**: su carga es 20% mas lenta (23 ticks), agrega **+10% de dispersion** y **no se
  puede recargar mientras sale la rafaga**.
- **Arpon**: el tiron es 50% mas rapido y conserva un poco de momentum al soltarse; la cuerda se
  mantiene **agachado con la tecla configurada** (sin Shift fijo), se rompe con sonido y
  particulas al levantarse, y suena un roce sutil mientras tira.
- **Rebote**: hereda la velocidad del perno inicial entre entidades, carga 20% mas rapido (-30%
  de alcance para compensar).
- **Totem**: se queda flotando sobre el punto de la muerte, a un bloque del suelo, sin salir
  volando.
- **Hambre natural**: la regeneracion lenta tarda el doble (1 punto cada 2 s).
- **Descripciones de los modulos** actualizadas en todos los idiomas.


## Modulos de la ballesta: segunda vuelta (2026-12-18)

- **Repeticion** ahora dispara la rafaga de verdad, un perno cada 4 ticks, y cada perno cobra su
  dano aunque la victima este en invulnerabilidad. El Reloj de las tareas diferidas es propio: el
  `TickTask` de vanilla corria en el acto si sobraba tiempo, y por eso todo lo diferido pasaba de
  golpe (rafaga, totem, senuelo, cepo).
- **Rebote** se refleja tambien en el cliente (la flecha ya no se clava en la pared) y deshace el
  clavado despues de dejar que la vanilla procese el bloque, asi que el bloque objetivo recibe el
  impacto y su redstone; los rebotes de bloque y entidad suben con el nivel.
- **Detonante** solo empuja al tirador si esta dentro del alcance de dano de la explosion.
- **Arpon**: clavado en un bloque, la cuerda y el tiron viven mientras se sostiene la tecla de
  correr (Ctrl por defecto); el tiron es continuo y suave, dura como maximo 4 s y despues la cuerda
  se rompe.
- **Sigilo**: el disparo no suena ni deja estela, y mientras se lleva la ballesta en la mano los
  mobs lo detectan un 5% menos lejos por nivel de plantilla.
- **Senuelo** pega un 50% mas a los animales; el **Totem** ya dura sus 30 s porque el reloj de las
  tareas diferidas ahora espera de verdad.


## Cuentas largas

### El riptide del tridente — el dash de vanilla, leído entero

Verificado en las fuentes de 21.1.250. **En 1.21.1 no está en `TridentItem`**: el encantamiento `RIPTIDE` solo declara `TRIDENT_SPIN_ATTACK_STRENGTH` (`LevelBasedValue.perLevel(1.5F, 0.75F)`) y `TRIDENT_SOUND` (los 3 sonidos). El movimiento está entero en **`TridentItem#releaseUsing`**, tres líneas:

```java
player.push(f2, f3, f4);                                  // f = spin strength, eje de la mirada
player.startAutoSpinAttack(20, 8.0F, stack);              // 1 s de ventana, daño FIJO 8.0
if (player.onGround()) player.move(MoverType.SELF, new Vec3(0, 1.2, 0));   // el saltito
```

- **`Entity#push(double,double,double)` es dos líneas**: `setDeltaMovement(delta.add(x,y,z))` + `hasImpulse = true`. Aditiva. **⊘ push power, ⊘ clamp, ⊘ control por tick, ⊘ distancia destino.** Vanilla **no sabe ni le importa cuán lejos te lleva**: lo decide el rozamiento.
- **Los dos lados ejecutan el mismo código sin ningún packet.** `MultiPlayerGameMode#releaseUsingItem` manda `ServerboundPlayerActionPacket` **y llama `player.releaseUsingItem()` local**. Esa es la única razón por la que el riptide no tira: el cliente se empuja a sí mismo con el mismo `push`.
- **`use()` falla entero** si hay spin attack y `!player.isInWaterOrRain()` → no podés ni empezar a cargar. Lluvia/agua **deshabilitan** el riptide.
- **El daño es el volumen barrido entre dos ticks**, `LivingEntity#checkAutoSpinAttack(before, after)`: `before.minmax(after)`, o sea **literalmente el camino recorrido**. No es una caja desde el torso ni un cono.
- **Pega UNO y se frena**: `break`, `autoSpinAttackTicks = 0`, y `deltaMovement.scale(-0.2)` (revierte 80% de la velocidad). Una pared también lo corta: `else if (horizontalCollision) ticks = 0`.
- **El daño pasa por `Player#attack`** con `autoSpinAttackDmg` en vez del atributo → encantaciones, `getAttackStrengthScale`, armadura y mensaje de muerte funcionan todos.

**∴ lo que nos cambia el diseño:**Llevamos varias rondas intentando que el lunge tenga una **distancia exacta** por tier (`ticksFor`, `FIRST_STEP`, `RETENTION`, y los dos callejones sin salida de escalar paso o decaimiento). **Vanilla no tiene ese concepto.** Un dash en Minecraft es un impulso y el rozamiento hace el resto. Nuestra `ticksFor` resuelve un problema que el motor no plantea, y es exactamente lo que produjo los dos callejones: el techo de la serie geométrica `FIRST_STEP/(1-decay)` hacía el netherite imposible antes de escribir el código.

Lo que se toma: **un impulso y nada más** (⊘ `LungeMotion` seteando velocidad tick a tick), **volumen barrido** para el golpe (`before.minmax(after)`), **la pared lo corta gratis** porque el movimiento es real, **un solo número** (la magnitud del impulso, 2.25 / 3.75 en vanilla = 1.67:1) en vez de una tabla de distancia, y **el saltito de 1.2**. Lo que **se diverge a propósito**: el escalado ×1→×3 del lunge nuestro (el `break` de vanilla es un one-hit-and-stop; una estocada que atraviesa una línea es la fantasía de la ropera) y que la lluvia lo deshabilite.

**Dos verificaciones que supporteron el plan** (las dos del mismo jar, no de memoria): `LocalPlayer#sendPosition` manda `ServerboundMovePlayerPacket.Pos` **cada tick**, así que el servidor ya sabe dónde está el jugador sin ningún packet nuevo → la medición no cuesta nada. Y `isAutoSpinAttack()` aparece **solo** en `getRopeHoldPosition`: no toca `travel` ni el control de aire → **durante el riptide tenés control de aire normal**, te dirigís con WASD. Eso último mata el `STEER_SHARE`: existía porque nosotros **seteábamos** la velocidad y no había nada contra qué pelear; con un `push` solo, el motor dirige.

### El lunge de la ropera — CERRADO, y las cinco cosas que costó

**Estado: verificado en cliente real.** Distancia, daño, escalonado, inmunidad, y el techo que decide si un lunge cuenta. De abajo está el detalle; lo que va antes de todo es la lista de bugs, porque son el mismo tipo.

**1. El rozamiento que no existe.** `Entity#move` termina en `setDeltaMovement(getDeltaMovement().multiply(getBlockSpeedFactor(), 1, ...))` y el default de `BlockBehaviour.speedFactor` es **1.0**, no 0.6. No hay constante que dividir. `impulso / 0,6` era un número inventado y quedó **cuatro rondas** en el código.

**2. Un número medido con el harness encendido.** `DISTANCE_PER_IMPULSE` se "midió" una vez con `/cc speed` corriendo: 2,12. El playtest siguiente logueó **13 lunge y los 13 cerraron `fin=ilegal`** — el techo derivado daba 7,1 y un lunge real lleva 6-7. El error iba en la dirección que hacía los lunge parecer **cortos**, por un factor de casi 3.

**3. El número bueno, de tres corridas limpias** (parado, sin harness): impulso 1,12 → **6,01**; 1,08 → 6,71; 1,12 → 6,76. **`DISTANCE_PER_IMPULSE = 6.0`.** Y el criterio del jugador lo confirma solo: impulso 2 era "demasiado" y 1 es "excelente", y 6 es la mitad de 12.

**4. El techo se derivaba de un número que no lo controlaba.** `ceilingFor` era su propio par de constantes al lado del impulso: cuatro números describiendo dos curvas, y retunar uno dejaba atrás al otro. Ahora es `estimatedDistance × CEILING_MARGIN` — **un número solo**. `CEILING_MARGIN = 3.0` porque tiene que absorber un lunge tomado a carrera (`push` es aditivo) y el harness.

**5. El corredor era más chico que el cono del swing.** `Reach#inCone` mide desde el ojo hasta el **punto más cercano** de la caja con tope `reach.distance()`; el corredor se inflaba `0.3 + alcance*0.5` = 2,0 contra los 3,4 del arma. **Un lunge que cuesta 8 swings pegaba menos que no hacer nada.** Después se resolvió al revés (alcance entero = 6,8 de caja) y tampoco: la hoja apunta a donde apunta el lunge.

**El orden importa y por eso no lo voy a repetir:** el chequeo de legalidad estaba **antes** del barrido, así que un lunge ilegal no llegaba nunca al daño. Eso explicaba los TRES síntomas reportados ("no hace daño", "falla la inmunidad", "sobre todo rápido") como una sola cosa. **Un bug, tres síntomas, cero pruebas rojas** — porque el código era correcto y el número que decidía no lo era.

**Lo que quedó:**

- **Movimiento:** un `push` (`look plano × impulso`) + saltito de 1.2. `BASE_IMPULSE 1.0`, `PER_TIER_IMPULSE 0.02` — la tabla va de 1,00 a 1,12, o sea **el lunge es el único eje que el material no toca**. Dos reglas murieron acá: "un tier mejor nunca es más rápido" y "un tier mejor lleva más lejos". Ambas protegían un modelo de movimiento que ya no existe.
- **Techo:** `impulso × 6.0 × 3.0`. No es una promesa, es un tope anti-trampas.
- **Golpe:** **un cubo de `alcance × 0.5` centrado en el jugador**, no un corredor barrido. La forma es la misma (un corredor dilatado por `h` es el camino dilatado por `h`) pero sin `minmax` que pueda salir invertido ni tapar la esquina cuando el lunge gira. `CUBE_RADIUS = 0.5`.
- **Fin:** **medido, no contado.** Termina cuando el cuerpo deja de moverse (`STILL = 0.02`), porque 20 ticks era casi el doble del movimiento y la mitad de cada lunge era un jugador parado. Tope duro 20 por si un datapack raro.
- **Inmunidad:** doble mecanismo a propósito. `invulnerableTime` a 12 ticks por tick, **más** un `MobEffect` (`ModEffects.LUNGE`) que cancela en `LivingIncomingDamageEvent`, que dispara **antes** del chequeo de `invulnerableTime` (L1165 vs L1190 en `LivingEntity#hurt`). `clear()` saca el efecto, así que la inmunidad dura **exactamente** lo que el lunge. El efecto además se ve en el HUD, que era lo que `invulnerableTime` no puede hacer — aunque el ícono no apareció en el Atlas y da igual: la mecánica funciona igual.
- **Balance final:** daño del lunge `0.75 × base`, techo `4.0`, paso `0.375` (sube solo con el techo: con 0.25 el tope 4.0 tardaba 12 enemigos y era decorativo), daño base de la ropera `5.0`, cono `3.5` (la espada está en 3.6 y la ropera tiene que seguir siendo la de menor alcance de las armas comprometidas).
- **El cruce a un enemigo:** contra uno el lunge pega 3,75 y un swing 5,0 — **pierde**. Contra dos, 5,16 — **gana**. Un enemigo de diferencia entre perder y ganar, y es un test.

**Lo que quedó afuera y por qué:** el cubo se deriva del alcance del arma, así que subir el cono de 3,4 a 3,5 también ensanchó el cubo de 1,70 a 1,75. Cinco centímetros, imperceptible. Si alguna vez hay que congelarlo, `CUBE_RADIUS` pasa a ser un número absoluto.

### El lunge — 2b, y el bug de diseño que escondía

**Elegido: 2b.** El cliente se mueve, el servidor **mide después**, y si no da no concede nada (sin rollback). La razón de elegirlo sobre "esperar permiso": **el servidor puede reconstruir todo menos el movimiento.** El golpe lo recalcula desde la fórmula, el cooldown lo lleva su reloj, los i-frames los decide `Lunge.tick`. Lo único que existe **solo en el cliente** es a dónde llegó el jugador. ∴ no se le pregunta *"¿puedo moverte?"* (que necesita permiso antes) sino *"¿esto fue legal?"* (que se responde después, gratis, y sin rollback).

**El bug que había debajo, y era de diseño y no de red:** `SpecialHandler.lunge` resolvía el golpe **en el press**, con una caja de la distancia *prometida* dibujada adelante del jugador — **antes de que se moviera un centímetro**. O sea: **la cobertura era gratis.** El diseño dice que el paso es el precio y se paga en posición, y un volumen que no mira dónde fue el cuerpo cobraba por nada. Por eso "el lunge se siente mal" nunca se arreglaba con números: los números estaban bien y la transacción estaba incompleta.

- **Movimiento:** un `push` (`flat look × impulseFor(rank)`) + el saltito de 1.2 si está en el piso. `LungeMotion` perdió su `tick` entero.
- **Techo por material:** `BASE_IMPULSE 2.0` + `0.3/rank` (netherite 3.8 → ~6,3 blocks con rozamiento 0.6, la promesa vieja). `BASE_CEILING 7.0` + `1.2/rank`, que es **un tope anti-trampas y NO una promesa** — deliberadamente ~2× lo que el impulso produce, para que girar, llegar corriendo o bajar una cuesta sigan siendo legales.
- **Golpe:** cada tick, `swept(lastX, lastZ, x, z, reach)` = **el volumen barrido entre dos ticks**, y después `corridor.intersects(candidate.getBoundingBox())` (la forma de vanilla). `lastX/lastZ` están en el estado **a propósito**: una caja de `start → actual` taparía el triángulo de la esquina si el jugador gira, o sea prometería suelo que no cruzó.
- **Fin:** 20 ticks (el número de vanilla), o pared (`horizontalCollision`), o techo pasado.
- **El material se guarda en el estado.** Leer el item vivo dejaría que cambiar a una ropera de madera en el tick 14 colapsara la tolerancia bajo un lunge ya legal — que es el bug de "un número que sobrevive a lo que lo justificaba", corriendo al revés.

**Una regla murió con la cosa que protegía:** *"un tier mejor nunca es más rápido"*. Existía para mantener el paso constante mientras el recorrido se alargaba; con un impulso solo no hay paso, así que no quedaba nada que proteger. Ahora el tier compra velocidad **y** distancia, que es lo que hace vanilla. Anotado porque es el contraejemplo útil de la lección del `* 0.5`: **un número puede estar protegiendo algo que ya no existe, y el test que lo defendía sigue verde.**


## Iteraciones

- **La guía de armas propias, en los dos idiomas, y el ejemplo de config anotado.**
  1. **La guía era un solo archivo en español** (`docs/custom-weapons.md`) y el README en inglés
     apuntaba a ella. Ahora son dos: `docs/custom-weapons.md` (inglés) y `docs/custom-weapons.es.md`
     (español), cada uno con una línea arriba que dice dónde está el otro. **Cada README apunta al
     suyo**, que es la regla del par del repo.
  2. **El ejemplo de config es un archivo nuevo** que el mod escribe en
     `config/cortescombat/weapons/ejemplo.yaml.example`, con cada campo anotado en español y en
     inglés, línea por línea. Antes no había ningún ejemplo: la guía mostraba tres fragmentos y
     el usuario tenía que armarlos.
  3. **La extensión es `.example` y no `.yaml`, y eso es la decisión que importa.** El loader lee
     todos los `*.yaml` y `*.yml` de la carpeta, así que un ejemplo con esa extensión se leía como
     un pack vacío y dejaba un warning **en cada arranque**. Con `.example` el loader ni lo ve.
     El test lo afirma: `loadDirectory` sobre la carpeta del ejemplo devuelve cero packs y cero
     warnings.
  4. **El resource pack ahora tiene dos LEEME**, `LEEME.txt` (español) y `README.txt` (inglés), en
     la misma carpeta. Uno mezclado se lee mal de arriba abajo y quien lee un idioma se queda con
     la mitad de las anotaciones.
  5. **El logger quedó afuera del I/O otra vez.** `writeConfigExample` y `writeResourcePackFiles`
     devuelven un booleano y el log lo pone el wrapper. La primera versión logueaba en el camino
     feliz y el test murió con `NoClassDefFoundError: net/neoforged/fml/config/IConfigSpec`:
     `CortesCombat.LOGGER` carga la clase entera y con ella los tipos de Minecraft.
     **`CortesCombat.MODID` sí se puede usar, porque es una constante y javac la pega adentro.**
  6. **1170 tests verdes.** Los tres del template cubren los dos LEEME, el ejemplo bilingüe, y que
     el loader no lo vea.

- **El README, reescrito por el dueño, y las páginas de las dos plataformas.**
  1. **El README nuevo es del dueño** (voces suyas, "Charge!!!", los chistes) y se respetó tal
     cual. Lo que se corrigió fueron las **rutas absolutas de Windows** en los `![](...)`: en
     GitHub, CurseForge y Modrinth no funcionan, y era el mismo bug en los seis.
  2. **Los medios son 5 GIF y 1 foto**, los que capturó el dueño: `cool_sword_shi`, `reach`,
     `cooldown`, `charged_attack`, `shield` y `reactor.webp`. Los 14 placeholders que había puesto
     antes se borraron, y con ellos la guía de captura que los describía.
  3. **Las páginas de CurseForge y Modrinth están en el mismo formato y el mismo tono** que el
     README, con lo que cada plataforma pide encima: metadatos, galería, changelog. CurseForge
     lleva HTML y Modrinth Markdown, porque es lo que renderiza cada una.
  4. **El peso de los GIF.** `cooldown.gif` pesa 5,8 MB. GitHub aguanta, las galerías tardan.
     **El encoder de GIF de ffmpeg es peor que el de la herramienta con la que se capturaron:**
     a la misma resolución y los mismos fps, **ffmpeg agranda los archivos**. La compresión con
     ruido de captura de pantalla no se deja, y el camino es recapturar con menos fps.
  5. **El `README.es.md` se reescribió como espejo** del nuevo, con las mismas seis imágenes y la
     misma tabla. Y se le corrigió una palabra china que se me había colado en la ronda anterior.

- **El README, las galerías y los 14 slots de captura. Sin tocar código de juego.**
  1. **El README inglés se reescribió entero**, con la estructura de la skill `crear-repo`: título y
     tagline, badges, descripción corta, **el demo visual antes de las features**, la comparativa
     con alternativas, instalación, FAQ, configuración, troubleshooting, la explicación técnica sin
     jerga, el bloque de despedida y el pie de Contributing/Security/License. El español se
     reescribió como espejo, porque el par tiene que decir lo mismo.
  2. **Un número del README viejo estaba mal, y era de los que no se ven.** Decía *"34 NEW
     enchantments"*. Los archivos son **48** en `data/cortescombat/enchantment/` y **6** de vanilla
     reworked (`sharpness`, `smite`, `looting`, `knockback`, `fire_aspect`, `bane_of_arthropods`).
     Lo que decía `AGENTS.md` y `docs/encantamientos.md` §10 (34) era de antes de la tanda de
     encantamientos. **El número del README se verificó contra el disco, no contra la memoria.**
  3. **La receta del arcabuz tampoco era la que decía el README.** Es bambú + tablones +
     dispensador + pedernal, y la **lastima** es pólvora + polvo de piedra luminosa. El README
     viejo decía "una lastima y pólvora" y mentía.
  4. **El `README.es.md` del working tree estaba corrupto**, con un carácter de reemplazo U+FFFD en
     cada acento (`Cortés` salía `Cort?s`, `mecánicas` salía `mec?nicas`, y `había` salía `hab??a`).
     La versión commiteada estaba bien, así que el archivo se regeneró desde cero. **El `write` de
     la herramienta escribe UTF-8 bien y PowerShell no**, y el escaneo de U+FFFD es el que lo
     detecta.
  5. **Los slots de captura existen y están marcados.** 14 GIFs en `docs/media/`, cada uno con un
     placeholder gris que dice qué tiene que mostrar, más el comando de ffmpeg en
     `docs/media/CAPTURE-GUIDE.md`. El README, la página de CurseForge y la de Modrinth apuntan a
     **los mismos nombres de archivo**, así que la captura se graba una vez y se usa en los tres.
  6. **La tabla de armas del README sale de `WeaponTables`.** Alcance, arco y carga de los 13
     perfiles, leídos del código y no del `DESIGN.md`.

- **Las siete armas, el arcabuz, y un tajo que no cabe en el canal de la estocada. 639 tests.** Commit `480fd7f`, el primero desde el lunge. Cinco rondas de playtest y **doce bugs reales**, la mayoría de ellos números que describían algo que ya no era cierto.
  1. **Grados sumados a un campo en radianes.** `ModelPart.xRot` está en radianes y el cuerpo sumaba GRADOS ahí: 46 grados como 46.0 son **46 vueltas completas**. La "voltereta hacia el frente varias veces", en los tres canales a la vez, en cada frame. Un número plausible como número y absurdo como ángulo — y el único test que lo atrapa es uno que convierta a radianes y mire.
  2. **El signo al revés en TRES poses.** `setupAttackAnimation` manda el brazo a **−69°**; positivo es **hacia atrás**. La carga, la guardia y el golpe eran positivas, y dos de las tres se reportaron como "al revés". La tercera se iba a reportar después.
  3. **`attackTime` lo asigna el renderer ANTES de `setupAnim`.** Una inyección al TAIL suma encima del swing de vanilla. Hace falta una al HEAD que lo cancele — **solo si el perfil es nuestro**, o un hacha vanilla pierde el golpe.
  4. **La segunda skin layer no seguía al brazo.** `rightSleeve`/`leftSleeve` son `ModelPart` aparte y vanilla copia el brazo a la manga **antes** de nuestra inyección. `copyFrom` después.
  5. **`BodyPose` arg 7 es `bodyPitch` y el 8 `bodyYaw`.** Intercambiados: el torso de la guardia se iba al eje equivocado y un test verde no lo nombraba porque la aserción estaba escrita sobre el mismo campo.
  6. **Un bump no puede ser un tajo.** `STRIKE` es `released · sin(√fase · π)`: sube y vuelve, que es una estocada — y por eso la ropera y la daga suenan *"exactas"*. El tajo necesita un número que **solo baja**: canal `CHOP` con reloj propio. **La puerta es `reads(CHOP)` y no una lista de armas**, que es la lección que el sable ya dio una vez.
  7. **`pendingStrike` retrasa un tick, y para una ALTURA eso es un frame en reposo.** El release sólo *anuncia* el golpe. Para el bump da igual (arranca en cero igual); para el chop es **un frame con el brazo colgando y después al tope** — literalmente *"empieza desde el estado de reposo hacia el golpe"*. El chop arranca en el release, y `CHOP_START` dejó de ser un número elegido para ser **la razón entre las dos alturas**: dos constantes que coincidían sobreviven exactamente un retune.
  8. **El easing de la caída estaba invertido.** Era `(1−t)²`: pendiente máxima en t=0, nula en t=1. **La hoja salía a tope y se frenaba — un arma arrojada.** Una caída que frena no tiene impacto porque lo más rápido ya pasó cuando el ojo llega. Ahora `1 − smoothstep`. Y **4 ticks de caída, no 6**: el impacto es velocidad sobre distancia, y la distancia nunca fue el problema.
  9. **El tajo levantaba los DOS brazos** — el único pitch de segunda mano que quedaba de cuando era copia del strike. Un golpe se compromete con un brazo; la guardia y la carga usan las dos porque son postura y reunión.
  10. **`ItemPropertyUtils` y `assignIndex` no existen en 1.21.1** (son de 1.20). El API real es `ItemProperties.register(Item, ResourceLocation, ItemPropertyFunction)` y **no hay `assignIndex`**: el modelo no guarda un número, la función lo **calcula** por frame desde la pila — por eso el frame de la mecha va en un **data component** y no en un campo del cliente.
  11. **"No tiene texturas" NO era el `.mcmeta`: era la carpeta.** `blocks.json` de 1.21.1 construye el atlas desde `block/` y `item/` **y nada más**. Bajo `models/` nunca se cose. El archivo existía, el path estaba bien, el modelo era válido, el test de "la textura existe" estaba **verde**. **Tercera vez en el proyecto que un archivo presente ≠ un archivo que el juego mire** (con `particle/`/`particles/` y `sound/`/`sounds/`).
  12. **Once tests fallaron al arreglar las poses, y los once fijaban los bugs.** Uno se llamaba *"un strike va negativo y un wind-up va positivo"* — **afirmaba que un wind-up levanta el brazo hacia atrás**, y estaba verde mientras el playtest reportaba exactamente eso. El techo de 60° además **prohibía la motion que vanilla ya hace** (su swing llega a 68.8), y por eso el golpe era una puñalada.
  - **La daga pegaba con el filo porque el pitch era +14**: sobre una hoja dibujada vertical, +14 es *todavía vertical*, así que la mano empujaba y llegaba el plano. Ahora **−72°** (el de la ropera más lo que una daga más corta se permite) lleva **la punta de arriba a adelante**, y 112° de recorrido total desde el cock.
  - **El barrido de la alabarda tenía todos los signos espejados** por una teoría —"que se lea como un arma golpeada en dos direcciones"— que el jugador no aprobó. Lejos: "hasta casi la off hand y regresar" ⇒ **0,98 de un item** de recorrido lateral.
- **Dos destructive y un `.gitignore` casi commiteado.** Ver la sección de Lecciones: es el costo exacto de no commitear.


- **El lunge de la ropera, cerrado. 503 tests.** Reconstruido entero sobre el riptide de vanilla, que son tres líneas, y la lección central es que **un dash en Minecraft no es una distancia: es un impulso y el rozamiento decide.** Toda la tabla de distancia (`FIRST_STEP`, `RETENTION`, `ticksFor`, `stepFor`, `steered`, `STEER_SHARE`) era aritmética resolviendo por un número que el motor no expone, y por eso el camino era inescapable: dos intentos de escalar el paso o el decaimiento, un techo de serie geométrica que hacía el netherite aritméticamente imposible, y un `* 0.5` que sobrevivió a lo que lo justificaba. **Cinco bugs, todos del mismo tipo — un número que parece controlar algo y no lo controla:**
  1. **`impulso / 0,6` con un rozamiento que no existe.** `Entity#move` multiplica por `getBlockSpeedFactor()` y el default es **1,0**. Cuatro rondas en el código.
  2. **El número "medido" con el harness encendido.** 2,12 en vez de 6,0. El playtest siguiente: **13 lunge, los 13 `fin=ilegal`**, porque el techo daba 7,1 y un lunge real lleva 6-7. Error de casi 3× en la dirección que hacía el lunge parecer corto.
  3. **El techo derivado de un par de constantes propias**, no del impulso: cuatro números describiendo dos curvas. Ahora un número solo, `estimatedDistance × 3.0`.
  4. **El corredor del golpe era más chico que el cono del swing** (2,0 contra 3,4) — un lunge que cuesta 8 swings pegaba menos que no hacer nada. Después se lo\notó al revés (alcance entero = 6,8) y tampoco: **la hoja apunta a donde apunta el lunge**, así que lo correcto es `alcance × 0.5`.
  5. **El orden de las líneas.** El chequeo de legalidad estaba **antes** del barrido, así que un lunge ilegal nunca llegaba al daño. Eso explicaba los tres síntomas reportados —"no hace daño", "falla la inmunidad", "sobre todo rápido"— como **una sola cosa**, con el build verde y 503 tests.
  - **El modelo de autoridad (2b):** el cliente se mueve y el servidor **mide después**. No se le pregunta si puede moverse sino si fue legal, y la medición no cuesta un packet porque el cliente ya manda su posición cada tick. Sin rollback, a costa de que un cliente que mienta se deslice gratis — que es preferible a un jugador invulnerable a voluntad.
  - **El cubo reemplaza al corredor** y cubre la misma forma con menos geometría que pueda salir mal. **La ventana se mide, no se cuenta** (termina cuando el cuerpo para, porque 20 ticks era el doble del movimiento), y la inmunidad dura **exactamente** lo que el lunge porque `clear()` saca el efecto.
  - **Balance:** lunge al 75% del daño base, techo 4,0 con paso 0,375, daño base 5,0, cono 3,5. El cruce queda a un enemigo de distancia: contra uno pierde contra un swing, contra dos gana.
  - Dos reglas de diseño murieron protegiendo cosas que ya no existían: "un tier mejor nunca es más rápido" y "un tier mejor lleva más lejos". `PER_TIER_IMPULSE = 0.02` — **el lunge es el único eje que el material no toca.**
- **Los 35 OGG del mod, q7 mono con ffmpeg.** Re-codificados de la versión mono con libsndfile a Vorbis q7 (≈ 192 kbps mono, VBR) usando el build full de gyan.dev extraído en `tools/ffmpeg/`. **Bitrate efectivo: 130 kbps mono** (Vorbis ahorra en los silencios de cada SFX corto, sin perder calidad en los picos). Tamaño en disco: **414 KB**, dentro del jar **413 KB**. Comparativa: stereo → 668 KB, libsnd mono → 327 KB, ffmpeg q7 mono → 414 KB — ~2.3× más bits que la versión libsnd y **−37%** que el stereo original. Comando: `ffmpeg -i input.ogg -ac 1 -c:a libvorbis -q:a 7 -f ogg tmp` (la `-f ogg` es por el temporal sin extensión). Pipeline PowerShell con `-f ogg` explícito, validación del header Vorbis antes del `Move-Item`. Build OK, 35/35 mono verificados en disco y en el jar.
- **Los 35 OGG del mod, stereo → mono (v1, libsndfile).** Downmix `0.5·(L+R)` con clip, mismo sample rate (44.1 kHz), mismos frames, recomprobación canal por canal antes de mover. **−51.1% en disco** (684 → 335 KB) y **327 KB** dentro del jar. Pipeline: `tools/stereo_to_mono.py` (Python + libsndfile) — backup automático a `sounds.stereo.bak`, verificación de cada `.tmp` antes del `os.replace`. AGENTS.md tenía razón sobre los pools (los 35 `.ogg` son bytes distintos), lo que estaba mal era el **número de canales** que se grabaron.
- **Cierre del paso 9 en cliente real. 407 tests.** Cerrado en una sola ronda: el cono, las partículas, los sonidos, el set de cobre, el click derecho y el tempo. **Cuatro bugs que costaron una vuelta de cliente cada uno y que ninguno era visible leyendo el código:**
  1. **El cono medía el eje vertical desde el horizonte, no desde lo que se apunta.** Apuntar a un zombi a 1 m es mirar 33° hacia abajo contra un límite de 15°, y el punto más cercano de la caja cae a la altura del ojo, así que la altura del bicho no contaba para nada. La ropera necesitaba **2,62 m con 3,4 de alcance**. Ahora la tolerancia es `max(d·tan, min(0,65×semiextensión, 0,8))` y la regla se explica en una frase: *si estás cerca, la tolerancia es el tamaño de lo que estás golpeando*.
  2. **`SwordItem.createAttributes` toma un offset del attack speed del jugador, no el total.** Las treinta armas iban al **doble de ritmo** (ropera a 3 ticks en vez de 10) y el test que existía no podía verlo porque assertaba el número declarado afirmándose a sí mismo.
  3. **`Particle#setSize` no es el tamaño del quad.** Cambia la caja de colisión; lo que dibuja es `quadSize`, con default 0,1–0,2. El slash llevaba `setSize(0.9, 0.9)` y se veía a diez centímetros. Y `registerSpriteSet` **no bindea el sprite** —solo lo hace el registro deprecado— así que llegaba con `sprite == null` y los guardas que evitaban el crash la hacían invisible. Dos hipótesis indistinguibles a simple vista, dos lanzamientos gastados en distinguirlas.
  4. **`BuiltInRegistries.SOUND_EVENT` no tiene los sonidos de un mod.** `SoundManager` los guarda en un `Map` privado; la forma correcta es `SoundEvent.createVariableRangeEvent(id)`. Todo el mod era silencioso con el build verde.
- **El click derecho dejó de estar ocupado por la guardia.** `GuardStats` decidía con `instanceof SwordItem`, y como las treinta armas son `SwordItem` **las treinta cubrían** — incluidas las dos con especial. Ahora el perfil de guardia es un **data component** por familia, y **ninguna de las cinco nuevas cubre**. El especial lo toma solo cuando nada puede cubrir, con escudo en la off sigue siendo bloqueo.
- **La alabarda barre lo que hay en el arco**, con su sonido y su partícula haya o no haya enemigo, gastando el mismo cooldown duro que un golpe.
- **El cobre:** el lingote es el de **vanilla con nuestra textura** (override de `assets/minecraft/models/item/copper_ingot.json`) y **la pepita es un item nuestro**, porque vanilla 1.21.1 no tiene pepita de cobre. Le faltan las dos recetas, que tampoco tenía.
- **Assets del usuario:** 5 `rapier_*` → `ropera_*`, 4 `knife_*` → `daga_*`, 37 `.flp` de FL Studio fuera del árbol de recursos (2,6 MB que iban al jar), `textures/particles` → `textures/particle` y `sound` → `sounds`.
- **Cinco tests que antes no podrían haber atrapar nada:** la aritmética del attack speed pasando por el offset real, la correa del cono con el caso crudo del reporte y el que verifica que ⊘ alcanza atrás, la lista de sprites contra el JSON de descripción, el reparto de la guardia, y los sonidos (que la sable es la espada a 1,2 **salvo en el cargo**).

- **Gate arreglado: la ropera y la daga vuelven al sistema.** `press` devolvía el click a vanilla para todo item sin carga, o sea los dos perfiles con `ChargeProfile.NONE`: sin cono, sin cooldown duro y con el multiplicador de timing de vanilla, que paga más por spamear. El cliente tampoco tenía la guarda de `canCharge`, así que la regla vivía en **cada** call site; ahora vive en `AttackTiming.chargeRatioFor(held, full, canCharge)` y los tres llaman la misma. Cuatro tests. Efecto lateral: los perfiles `ropera()` y `dagger()` **existían desde antes y nunca renderizaron**, porque dependen de `holding`, que el gate nunca dejaba ser `true`.
- Setup: 3 clones en `refs/`, repo del mod en la raíz. `DESIGN.md` v1–v6 c/ las mecánicas acordadas; `ARCHITECTURE.md` aprobado.
- **v6 → arquitectura:** estado por attachments, datos por data components, reemplazo del flujo de ataque vanilla, plan de 15 pasos, framework de viewmodel (capas aditivas, easing, shake determinista), conversión automática de armas ajenas c/ config procedural en dos archivos. Blocklist de incompatibles (se niega a cargar c/ mensaje accionable) en vez de compat list.
- **Fase 1 (esqueleto) verificada:** build OK, jar OK, carga en `runServer`. 4 trampas del build documentadas.
- **Fase 2 (registros) verificada en servidor:** `components=4 attachments=5`. 6 trampas de API documentadas.
- **Fase 3 (`reach/`)**: 21 tests. `ConeMath` en `double` puro s/ tipos de Minecraft → corre en JVM pelada. Bug encontrado: el ángulo vertical medido contra el eje local `up` fallaba al mirar recto arriba.
- **Fase 4 (cooldown duro)**: 35 tests. Resolver de 4 capas c/ derivación por tag (la compat), un solo `CombatTicker` para los 5 estados, `AttackCooldown` como puerta. Bug: `chargeMultiplier` con bonus negativo reducía el daño; el piso ahora se fuerza en código.
- **Fase 5 (flujo de ataque)**: 52 tests. **El vanilla ya no corre en el ataque.** Bug: los enums implementaban `StringRepresentable` y rompían los tests c/ `NoClassDefFoundError` → `Codec` propio.
- **Fase 6 (carga al input)**: jugable. Un payload C2S c/ un bool (⊘ un stream), el cliente predice y el servidor valida, clase `@Mod` client-only separada porque `InputEvent` ⊘ existe en servidor.
- **Fase 7 (HUD + harness)**: 3 capas GUI en el orden correcto + `/cc`.
- **Fase 8 (aguante)**: perfil por item, decisión en `LivingShieldBlockEvent`, stagger reusando el cooldown de vanilla, regen atada al reloj del cooldown. `GuardState` en 4 campos.
- **Reworks de HUD, 8 commits** (`2c2814e`–`632cf5a`), **124 tests**: crosshair de 3 estados c/ shake sembrado por evento, carga bajo la crosshair, `HudAnchor`, corchetes mostrando el **ángulo** del cono y no la distancia, tamaño por proyección angular, el cono siguiendo la mirada, `/cc cone` usando `ConeMath.frame()`. 5 bugs reales: el signo de la barra la dibujaba por fuera del corchete (invisible), el `rimPoint` dibujaba una elipse a 90° del eje, el cono anclado al suelo rechazaba lo que estabas mirando, el socket producía un "listo" falso, y el frente suave apagaba la barra llena justo en el corchete.
- **Optimización del cono:** escaneo throttleado a 3 ticks c/ **revalidación del objetivo cacheado cada tick**. El hallazgo: `CombatAim.target()` no tenía un solo llamador y el HUD solo lee un booleano → se pagaba una resolución completa por tick y se tiraba la entidad. La invalidación es lo que hace segura la frecuencia: lo único que puede quedar viejo es la *llegada* de un target distinto, y eso va a un hint. **La tolerancia es el throttle entero** — en cero, cada vibración del mouse cuenta como girar y la optimización parece gratis.
- **El click unificado, y el bug más grande encontrado.** El golpe cargado **no existía** (`endCharge` tiraba la carga en el release). `ChargeInputPayload` + `WhiffPayload` → un `SwingPayload(entityId, pressed)`, `PlayerAttackMixin` borrado, `MinecraftAttackMixin` en 3 líneas. El cliente manda el objetivo → ⊘ dependencia de orden entre paquetes.
- **Librería de viewmodel, adelantada antes de las 30 armas** (c/ una sola se debuggea fácil; c/ 30 es un desastre). 8 clases puras + 1 que toca Minecraft. **Sin timeline, por decisión.** 77 tests nuevos y 2 bugs reales: **todo se evaluaba a 20 Hz** (el item repetía cada posición 3 veces a 60 fps) → separado en `tick()`/`snapshot(partialTick)`; de paso un **off-by-one en el frame del release** → `pendingStrike`. Y `Curve.LINEAR` no clampeaba, sola entre las seis.
- **Reworks sobre playtest (2ª ronda)**, **228 tests**: el FOV se quedaba **pegado** porque `released` se seteaba una vez en el release y nunca se limpiaba (un follow-through terminado es el final de todo lo que la carga estaba moviendo, FOV incluido). Y "un click normal me lo detecta como cargado" **era la barra, no el umbral**: pintaba el ratio crudo, o sea mentía antes de tiempo. `chargeRatioFor` pasó a ser un remapeo y las dos funciones se fusionaron en una.
- **Tercera ronda — la guardia como postura. 292 tests.** Cinco bugs, cuatro de ellos números que describían algo que ya no era cierto: la regen invertida en el caller (⊘ los 3 escudos), `held` sobreviviendo aturdimiento/muerte/login, la comida cancelada por un scope nuestro, el escudo de vanilla subiendo sin puntos (c/ el arreglo obvio rompiendo el bloqueo), y golpear cubierto. `GUARD_RISE_TICKS` 11 → 2. Corchetes: la transparencia nunca fue el número (el arte se puso más tenue solo, 102 → 38) y el descentrado era un bug de **1px** en la relación entre dos anclajes. **`/cc hud` agregado** y fue lo que destrabó los corchetes.
- **Balance:** espada 3.2 → 3.6, manos desnudas 3.0 → 1.9 de alcance y tempo 1.25, daga tempo 0.7, espada 0.85. `GUARD_RISE_TICKS` 11 → 2. `BRACKET_ALPHA` 0.28 → 0.30 (con normalización contra el pico del arte).
- **DEUDA LEGAL de texturas: RESUELTA.** La viÃ±eta (que era *All Rights Reserved*, sin `LICENSE`) y las dos esferitas de aguante (que eran de otro mod, LGPL-2.1) las redibujÃ³ el autor. Verificado por hash contra los originales: **difieren los dos**. El mod es **GPL-3.0-only de punta a punta** y no queda arte de terceros en el repo.


e no hacía falta pensarlo.

### Lo que sigue

1. **Decidir cada especial** (las 5 preguntas de arriba). Es lo único del rework que es diseño puro.
2. **`REACH.put(NONE, 3.0F)` sigue mintiendo** — ya no se alcanza desde el click, pero un perfil sin
   combate no debería tener número de alcance. Queda pendiente de decidir.
3. El pico conserva sus filas de alcance/carga/knockback: ya no se leen desde el click, pero siguen
   ahí. **Los getters devuelven `null` si falta la fila** → borrarlas es un NPE esperando.
4. **Vanilla armas y herramientas fuera del alcance de `mods.toml`:** las 5 que vuelven a pelear son
   ítems de vanilla, no nuestros, así que `/cc weapons` no las lista.

---

## Ronda del Colimador - taladro laser, Larvikita y Desfase Astral (2026-12-14)

**El Colimador deja de ser la ametralladora de luz y pasa a ser un taladro laser.** Clic
derecho sostenido: 20 t de cebado, rampa de 40 t, haz de 24 bloques (hasta 36 con Horizonte) que
dana y mina a la vez. El mismo rayo corta el primer bloque y una cruz de 5 en el plano de la cara
golpeada (Cascada suma diagonales y una capa mas); los bloques minados dejan **Residuo Astral**,
salvo cofres, menas, interactuables y maquinaria, que el rayo solo rompe si les apunta directo.

- **Lente de amatista** (1 amatista + 2 hierro -> 2 lentes): 800 usos por lente, medio uso por tick
  al arrancar y uno a rampa plena; Pulido ahorra un cuarto por nivel. Se instala agachado + click
  derecho desde el inventario. El saldo vive en el componente `colimador_lens` y se escribe al
  soltar, no cada tick.
- **Receta del arma**: Larvikita + lente + 3 lingotes de cobre + bloque de redstone; el resultado
  sale con la lente llena. La **Larvikita** cae en cofres de cueva (mazmorra, mina, fortaleza; 25%).
- **Desfase Astral** (efecto nuevo): +10% de dano recibido por nivel, hasta 5 niveles (+50%); el
  haz aplica un nivel al primer toque y otro cada 2,5 s sobre la misma entidad; dura 5 s y se
  reinicia al subir. Deriva adelanta la subida (40/30 t).
- **Residuo Astral** (bloque nuevo, sin item y sin loot): caduca a los 40 s en 20 pulsos; cada
  pulso puede criar un endermite o romper un bloque vecino (los contenedores sueltan su contenido);
  parado encima aplica confusion y cobra 2 de dano cada 10 s. El shader es una textura animada
  generada con `tools/gen-astral-textures.py`.
- **Encantamientos** (4 nuevos, reemplazan el juego viejo): **Cascada** (cruz mas ancha y una capa
  mas), **Deriva** (Desfase mas rapido), **Pulido** (lente mas lenta), **Horizonte** (+6 bloques de
  haz por nivel).
- **Shader `astral`**: cosmos negro y rojizo que se derrite; se aplica al haz
  (`ColimadorBeamRenderer`, payload opcional `colimador_beam`), a la gema del modelo (textura
  animada) y al velo de vision (`AstralVisionLayer`).
- **Animaciones del arma (viewmodel propio)**: el Colimador se cuelga su perfil de viewmodel en el item (componente en 1.21.1, fachada en 1.20.1) y anima cuatro momentos: **cebado** (el arma se echa atras y tiembla cada vez mas), **haz** (la rampa la empuja al frente y la hace vibrar), **rotura del cristal** (sacudida seca atras y abajo cuando la lente llega a cero) y **lente nueva** (ladeo corto al instalarla agachado). El cliente predice el boton en `ColimadorClient` y los bordes del cristal se leen del saldo del stack, sin paquete nuevo.
- **Datos**: 1.21.1 **1969 tests verdes** (22 nuevos en `ColimadorViewModelTest`), ambas patas compilan;
  servers 1.21.1 y 1.20.1 arrancan con 0 `Caused by`; `astral` y el modelo cargan en el cliente
  dev sin errores.

---


**Segunda vuelta del Colimador (2026-12-14):**

- **Dispara con el boton izquierdo**, no con el derecho: es un arma de mineria y el click
  derecho abria cofres por accidente. El gatillo viaja por un payload nuevo
  (`ColimadorTriggerPayload`); la instalacion de la lente pasa a agachado + click izquierdo.
  El click izquierdo del Colimador queda tomado por el mod: no mina con vanilla a la vez.
- **Tooltip**: muestra `Lente: N / 800` en aqua o `Sin lente` en rojo.
- **Residuo Astral** mucho mas escaso: 5% por bloque roto (antes cada bloque minado dejaba uno)
  y aparece **alrededor** de la cruz, en una celda vecina del mismo plano, nunca en la celda
  rota. Ahora tiene item y se expone en la pestana de creativo (sin loot table: no cae al
  picarlo).
- **Sonido y temblor**: zumbido en loop (`colimador_beam.ogg`, sintetizado con ffmpeg) pegado
  al tirador mientras el haz sale, e impulsos de camara (`ShakeKind.COLIMADOR_BEAM`, 1.1 grados
  cada 6 ticks).
- **Particula nueva** `colimador_spark`: pixeles que oscilan entre rojo y negro, se atraen al
  rayo y en sus ultimos ticks "caen" hacia arriba y desaparecen. Reemplaza las END_ROD.
- **Haz rectangular como el beacon**: tubo de seccion cuadrada (cuatro caras) que gira sobre su
  eje, en vez de dos quads cruzados.

- **Shader `astral` estilo portal del End con profundidad y parallax reales**: replica el
  truco del portal: coordenadas proyectivas desde el vertex shader (`texProj0`, como
  `rendertype_end_portal`) y 12 capas de un mapa de estrellas 128x128 (mitad del 256 de
  vanilla) muestreadas con `textureProj`, cada una con su rotacion, escala, color y
  velocidad de deriva propios. Se fue el ruido; queda un vacio carmesi oscuro con
  estrellas-pixel en capas que se mueven a distinta profundidad al mover la camara.
  La gema, el bloque de Residuo y el velo de vision se regeneraron con
  `tools/gen-astral-textures.py` como campos de estrellas que parpadean.
- **El Residuo Astral se dibuja como el portal del End**: el bloque ahora tiene una
  entidad vacia y un renderer propio (`ResiduoAstralRenderer`) que dibuja las seis caras con
  el shader nuevo `astral_block` (el mismo `texProj0` proyectivo del portal, doce capas del
  mapa de estrellas 128x128). El modelo del bloque queda solo con la particula.

- **El cosmos en espiral, en la hotbar y en el cristal**: `astral_block` suma una distorsion
  en espiral sutil (el uv proyectivo gira segun el radio y respira con el tiempo). El item del
  Residuo (hotbar y mano) usa el shader por el tipo nombrado `cortescombat:astral`, y el
  modelo del Colimador se parte en un composite (`body` normal + `crystal` con el shader).
  Solo el cristal (`gema`) lleva el shader; la lente del frente conserva su textura de
  amatista. El ítem ya no usa la textura plana.
- **El haz sale del lente**: en primera persona el cliente toma el frame del arma en
  `ItemInHandRendererMixin`, le aplica el display del modelo y calcula la punta del cuadro
  `lente`; el rayo se dibuja desde ahi hasta el destino de la mira.
- **Sonido del haz rehecho**: `colimador_beam.ogg` sintetizado de nuevo con
  `tools/gen-colimador-sound.py` (drone sub-grave, viento de vacio, voces alienigenas con
  portamento y anillo, susurros de radio y pulsos), loop de 6 s a volumen normal (-12 dB de
  media, antes -30.7 dB); los chimes de cebado e instalacion suben de volumen.
- **Vision astral como post-proceso**: parado sobre Residuo Astral la camara entera pasa por
  un PostChain (`shaders/post/astral_vision.json` + `shaders/program/astral_vision.*`):
  espiral viva, ondulacion liquida, pulso radial, aberracion cromatica severa que gira y late,
  vineta y tinte astral. Reemplaza la vieja capa de pantalla (`AstralVisionLayer`); el reloj
  viaja por el uniform `AstralTime` en segundos, asi que no usa el `Time` de vanilla que se
  repite cada segundo.
- **El haz ya no se despega del arma**: el `PoseStack` de la mano que entrega
  `GameRenderer#renderItemInHand` trae la rotacion inversa de la camara a la izquierda; leerlo
  asi y rotarlo otra vez en el renderer aplicaba la rotacion dos veces y el lente quedaba fijo
  al mundo (el haz salia del costado al girar). `ColimadorLens` ahora le saca esa rotacion
  antes de transformar el punto.
- **Sonidos del Colimador**: `colimador_charge` (cebado), `colimador_fire` (el disparo de la
  constelacion), `colimador_hit` (dos tomas, impacto en enemigo), `colimador_shatter` (se
  rompe la lente) y `colimador_install` (lente nueva), sintetizados por
  `tools/gen-colimador-sounds.py`. El impacto de cada pulso ahora tambien suena y estalla en
  pixeles astrales + End Rod + chispas en el punto de contacto; el cuerpo bajo el haz lleva su
  propio enjambre de chispas cada tick.
- **Ambiente del Residuo Astral**: `residuo_loop.ogg` (loop de 8 s, drone sub opresivo, presion
  de ruido marron, gemidos lejanos y latidos) se prende con `ResiduoAmbience` mientras la
  misma condicion de la vision astral es verdadera y se corta al salir.
- **Desfase Astral terminado**: el bono de +10% por nivel se aplica en `LivingDamageEvent.Pre`
  (1.21.1) / `LivingDamageEvent` (1.20.1), **despues de armadura y resistencia**. Antes corria en
  el evento entrante y la reduccion se comia la mayor parte del bono. Ademas el cuerpo marcado
  ahora se ve: `DesfaseAura` (cliente, las dos patas) tira los pixeles astrales del haz
  alrededor del cuerpo, con mas intensidad por nivel y End Rod desde el nivel 3; el primer
  contacto y la subida al nivel maximo suenan `desfase_mark`.

---

## Cerrada: el parry contra jugadores

**Cerrada (2026-12-14): verificado en multijugador, funciona.** El diagnóstico de abajo se conserva
como historia; el log y la sospecha ya no hacen falta.

**El reporte original.** `"NINGÚN ARMA PARREA. Todas pasan totalmente. Solo parrea daños de
mobs, explosiones. Pero lo del jugador queda totalmente a segundo plano."` Playtest 2026-10-04.

Descartado **con motivo**: clase de entidad (`Player` **es** `LivingEntity`, el `instanceof` pasa);
source (las 5 rutas usan `playerAttack(player)` → `getEntity()` **es** el atacante); `invulnerableTime`
(el attachment `PARRY` **no** tiene `.sync()`, el estado vive sólo en el server); orden de handlers
(`GuardHandler` **no** escucha `LivingIncomingDamageEvent`); y "caso raro" (con "ningún arma contra
ningún jugador" es el **100%**).

**Y NO es bug, es diseño**: el puño no puede parrear — `SPECIAL.put(UNARMED, NONE)`. *"Ni con puño
parrea"* **no prueba nada**.

Sospechoso, marcado como hipótesis: `LivingEntity#hurt` **L1153** emite `onEntityIncomingDamage` (el
parry escucha ahí), **L1164** corre `onDamageBlock`/`isDamageSourceBlocked`, y
`isDamageSourceBlocked:1362` decide "¿viene DE FRENTE?" con `damageSource.getSourcePosition()`.

**El log (retirado al cerrar la ronda)**: `[parry] golpe=<msgId> atacante=<nombre> posicion=<Vec3> cantidad=<float>
bloqueando=<bool>`, sólo en el tick con ventana abierta. Recoger con compa, `/cc trace`, parreando a
un jugador. **Sin compa no se cierra, y no se debe escribir el fix a ciegas.**
---

## Ronda del tooltip, la durabilidad y las categorias (2026-10-07)

**Cerro con 841 tests y 1 rojo**, y el rojo es el guard de texturas: son los assets de cobre del
usuario (`copper_axe/boots/chestplate/helmet/leggings/pickaxe/shovel/sword`, `trial_hoe`,
`textures/entity/equipment/armor/copper*`) esperando el rework de oro/cobre. **No se commitean**: son
staging, y en un checkout limpio el guard pasa.

### Lo que entro

- **Tooltip reescrito**: categoria en azul (como vanilla), color por linea, durabilidad como
  contador `actual/max`, empuje base + cargado, numero de objetivos, y la mecanica de cada arma.
  Todo leido del codigo: `WeaponTables`, `Knockback`, `DamageResolver`, `MaceFall`, `ParryState`,
  `StreakState`, `ArcabuzState`, `ArcabuzStats`. Rebalancear = cambiar la tabla.
- **Durabilidad real**: `Item.postHurtEnemy` vive en el item y el flujo de ataque reemplazado nunca
  lo llama -> ninguna arma perdia un punto. 1 punto por golpe aterrizado.
- **Curva de durabilidad nueva**: oro 32 -> **190** (entre piedra y hierro), cobre 190 -> **320**
  (arriba del hierro). El resto en Mojang. Mixin `GoldDurabilityMixin` para el oro de vanilla.
- **Cobre**: dano 1,0 -> **0,5**, por debajo de piedra. Identidad: aguanta y no pega.
- **Maza**: base 10 -> **15**, techo 22 -> **50**, altura 8 -> **31** (derivada), velocidad -10%
  (0,54). El `SCALE` estaba soldado al techo y eso mantenia el tope en 8 bloques.
- **Coyote time**: `resetFallDistance()` en el golpe (lo de vanilla, perdido) + 8 ticks de ventana.
- **Maza en el aire**: `MaceAir.airborne` -- nadar, lava y elytra NO son aire.
- **Pala**: +30% de empuje (1,365), y ahora empuja mas que el arcabuz -- que es lo que
  `KnockbackProfile` decia desde siempre.
- **Categoria** (`WeaponCategory`): por capacidad, no por nombre. "Pesada" pregunta intervalo Y
  alcance, porque la pala de vanilla (20 ticks) es mas lenta que el martillo (19).

### Las tres trampas de esta ronda

1. **`javap` antes de un mixin, siempre.** Me fie de las fuentes decompiladas (`Item.getMaxDamage`)
   y el runtime tiene `ItemStack.getMaxDamage()`. Crash duro en el bootstrap.
2. **Nunca corri `runData`** despues de agregar claves de idioma -> el juego imprime la clave. Un
   `LanguageFilesTest` que lee el *provider* no ve el `.json` generado.
3. **Un tooltip que lee el componente miente sobre lo que el evento cambia.** El mazo decia 6 porque
   `MaceRebalance` mete su 14 por `ItemAttributeModifierEvent`, y el tooltip leia el componente.
   `forEachModifier` es la misma puerta que `getAttributeValue`.

### Los guards que mordieron solos

- `no number carries more than one decimal` cazo `"50.0/31.0"` en un argumento -> partido en dos, que
  ademas es lo correcto: un valor compuesto congela el orden, que es gramatica.
- `the shove is the hardest` cazo que la pala paso al arcabuz -> el test estaba mal, no el +30%.
- `TheCrosshairMeasuresTheSwingTest` (nuevo) lee los 4 sitios de dibujo: si uno vuelve a
  `displayedReach()`, muere.

### Pendiente

- **Rework de oro/cobre**: cerrado en la ronda siguiente ("Ronda del cobre", 2026-10-07).
- **Feedback por objetivo del arcabuz**, y el flash a 1,7 m.
- **Paso 11: supervivencia (`FoodData`)**.
---

## Ronda del cobre — el set que 1.21.1 no tiene (2026-10-07)

**854 tests verdes.** Cobre pasa de material del catalogo a **set completo**: 5 herramientas, 4
piezas de armadura, y sus dos mecanicas.

### Lo que entro

- **`core/gear/CopperGear`** (puro): los numeros y los 9 nombres. Los leen los registros y el test.
- **`ModTools`**: espada, pico, hacha, pala, azada. Clases vanilla (`SwordItem`...), asi que el
  perfil sale de `deriveProfile` — pero **hay que meterlas en los tags vanilla** (`#swords`,
  `#axes`...) o resuelven a `NONE` y no pelean. `CopperToolTier` es un enum aparte porque
  `CortesTier.getSpeed()` es 1.0 a proposito (las armas no minan).
- **`ModArmor`**: el `ArmorMaterial` (record, no interfaz) + 4 piezas. Proteccion **3/6/5/3 = 17**
  (arriba de hierro 15 y cadena 12), durabilidad **x8** (menos de la mitad de hierro 15). El trade.
- **Recetas + advancements**: 9 recetas shiftable + 9 advancements. `RecipeBookEntryTest` exige el
  advancement; mi suposicion de que `RecipeBookPopulation` alcanzaba estaba mal.
- **Efectos**: `ANTISEPTIC` (1 nivel por pieza, I-IV; **9% por nivel = 36%** con las cuatro -- era
  5% y el playtest lo llamo corto) y `PURIFICATION` (dano puro a no-muertos y netherite +
  -30% de dano del objetivo).

### La trampa de la ronda: la ruta de la textura de armadura

`ArmorMaterial.Layer` resuelve a **`textures/models/armor/copper_layer_1.png`** y `_layer_2.png`,
NO a `textures/entity/equipment/armor/` (esa es la ruta de 1.21.2+). **Quinta vez** que un archivo
existe donde el juego no mira. Las texturas del usuario estan en la carpeta nueva.

### La trampa del API: no se puede acortar un `MobEffectInstance`

`mapDuration` **no muta** (bytecode: termina en `ireturn`, sin `putfield`) y no hay setter. Y
`MobEffectEvent.Added` dispara **antes** de guardar. Por eso el antiseptico usa **`Applicable`**
(niega) + **`LivingEntity.forceAddEffect`** (mete la version corta sin recursion). Verificado en el
runtime. `MobType` **no existe** en 1.21.1 (es de otra version): no-muerto se pregunta con
`EntityTypeTags.UNDEAD`. Y `Holder.is(Holder)` si existe — mejor que comparar `value()`.

### Pendiente

- **Iconos de los efectos**: placeholder (no hay `textures/mob_effect/*.png`).
- ~~Mover las texturas de armadura~~ HECHO: `copper_layer_1.png` y `copper_layer_2.png` en
  `textures/models/armor/`.
- **Playtest**: la purificacion (**0,5 cada 10 ticks**, 100 ticks — decision del usuario) y el
  antiseptico.
---

## Ronda de cierre del cobre — tooltip de herramientas, autohit, sonidos (2026-10-07)

**857 tests verdes** (3 guards nuevos). Cierra lo que el playtest reporto.

### Lo que entro

- **Tooltip de herramientas**: `linesFor` gano un 12o arg `fights`. Con `!fights` imprime **solo
  categoria + durabilidad** y sale; el bloque de combate se saltea. `showsTooltip` =
  `fights || WeaponCategory.isTool(profile)`, y los atributos vanilla se ocultan **solo si
  fights** (el pico conserva sus renglones).
- **Autohit de daga/ropera**: `WeaponTables.firesOnPress(profile)` = `fights && !charge.canCharge()`.
  El press manda el paquete resolutivo y queda `claim = OURS`; el release cierra sin cobrar.
  **Bug extra**: `autoStrikeWhileHeld` reabre el swing del servidor antes de cada resolver -- sin
  eso, los repeats 2..N caian en `NO_SWING` y **solo un golpe aterrizaba**. Afectaba tambien a
  hoe/arcabuz. Y `ItemViewModel.tick` borra `pendingStrike` en el borde de press, que corre antes
  del tick: se difiere con `pressStrikePending`.
- **Azada**: `SPECIAL.put(HOE, SpecialType.MULTI_HIT)` (el especial **real** de la alabarda;
  `SWEEP` es un enum muerto del rework de la pala). Pitch del sonido de barrido mas bajo (0.7).
- **Sonidos**: maza + `block.heavy_core.place` (1.0 normal, 0.6 en el smash); miss de pala/azada =
  `sword_miss` (0.8 / 1.2); golpe de pala = `block.lantern.break` (0.8) + `entity.wind_charge.wind_burst`
  (0.6) si cargado.
- **Assets**: iconos `textures/mob_effect/antiseptic.png` y `purification.png` (copiados desde
  `textures/effects/`, original intacto). Particulas `maza_hit` y `shovel` = strips 32x160 nuevas
  filas en `SlashSprite`.

### Pendiente

- ~~`purified_effect.aseprite`~~ HECHO: exportada a `purified_effect.png` (16x64 = 4 frames de 16x16)
  y cableada como particula propia (`PURIFIED`, `SimpleParticleType`, `.mcmeta` frametime 2).
  Spawnea en `PurificationEffect.applyEffectTick` solo si `isPurifiable`. **OJO**: el `.mcmeta` usa
  el reloj del **atlas** (compartido) -- si en juego no anima por particula, partir el PNG en 4
  `purified_effect_0..3.png` y listarlos en el JSON.
- **Barrido de la azada** usa el sprite `barrido_alabarda` (no hay arte propio de azada).
- **Playtest**: quitar el gate `cocks` re-habilita la repeticion de daga/ropera que un playtest
  viejo habia apagado -- hay que verlo en juego.

---

## Playtest de cierre del cobre + auditoria de encantamientos (2026-10-07)

**Confirmado en cliente real, "todo perfecto":** autohit de daga/ropera (el press dispara y
repite), tooltip de herramientas (categoria + durabilidad, sin lineas de combate), sonidos
(maza, pala, azada, miss), particula de purificacion, barrido de la azada, y el special del
shotel sin lag. **857 tests.** Sigue **sin commitear** (nada desde `d5f96e0`).

### Auditoria: encantamientos vs. el flujo reemplazado -- ABIERTO

El flujo reemplazado (`CombatEngine`) **nunca llama a `Player#attack`**, asi que cuatro hooks
de encantamiento de vanilla **no corren**. Verificado leyendo las fuentes de `21.1.250`, no de
memoria:

| Hook perdido | Donde vive en vanilla | Efecto que se pierde |
|---|---|---|
| `getEnchantedDamage` -> `EnchantmentHelper.modifyDamage` (`ServerPlayer:2162`) | `Player:1229` | **Filo, Castigo, Perdicion de artropodos, Empalamiento** |
| **Densidad** -> `EnchantmentHelper.modifyFallBasedDamage` (`SMASH_DAMAGE_PER_FALLEN_BLOCK`) | `MaceItem` | **Densidad (maza)** -- **HECHA (2026-10-07)**: `MaceFall.densityBonus` = `1.0 * nivel * sqrt(caida)`, sin tope, leida en `CombatEngine` y sumada plana por `DamageResolver`. NO es `modifyDamage` |
| **Breach** -> `EnchantmentHelper.modifyArmorEffectiveness` (`ARMOR_EFFECTIVENESS`) | `MaceItem` | **Breach (maza)** -- **NO REQUIERE CODIGO**: su unico consumidor, `CombatRules.getDamageAfterAbsorb`, corre en el DEFENSOR dentro de `target.hurt` y lee el arma del atacante desde la fuente -> sobrevive al flujo reemplazado. NO es `modifyDamage` |
| `getKnockback` -> `EnchantmentHelper.modifyKnockback` | `Player:1292` | **Empuje (Knockback)** |
| `EnchantmentHelper.doPostAttackEffects` | `Player:1331` y `1380` | **Aspecto de fuego, Wind Burst** |
| `SWEEPING_DAMAGE_RATIO` | `Player:1313` | Filo arrasador (el barrido es nuestro, y solo la alabarda/azada lo tienen) |

**Intactos (no tocan el flujo del atacante):** Proteccion/Espinas/armaduras de defensor
(dentro de `LivingEntity#hurt`), Irrompible/Reparacion (`hurtAndBreak` ya re-agregado), Saqueo
(`getKiller` sale de la fuente `playerAttack`), y **todos los encantamientos a distancia**
(arco/ballesta: el flujo reemplazado es melee).

**El arreglo natural:** `CombatEngine` tendria que llamar los tres hooks que le faltan
(`modifyDamage`, `modifyKnockback`, `doPostAttackEffects`) contra `ServerLevel`. La pregunta de
diseno abierta es **si el dano de encantamiento escala con la carga** (vanilla lo escala por el
attack-strength) o se **suma plano** como el golpe de la maza.

## Decisiones nuevas (2026-10-07, post-playtest del cobre)

Cierran la ronda de encantamientos. Todo esto es diseno del usuario, anotado antes de codear.

- **Encantamientos perdidos por el flujo reemplazado** (ver auditoria arriba): al restaurarlos, el
  **dano de encantamiento se SUMA PLANO** -- como el golpe de la maza, no escala con la carga. Los
  tres hooks que faltan: `EnchantmentHelper.modifyDamage`, `modifyKnockback` y `doPostAttackEffects`.
- **Filo arrasador (Sweeping Edge)** -- rework a **carga de multitud**: `+dano por cada enemigo
  pegado al objetivo`, y sigue pegando a **UNO**. Deja de ser area porque la alabarda y la azada ya
  cubren el multiobjetivo.
- **Bloque de firestone** (`cortescombat:firestone_block`, el **primer bloque del mod**):
  - Luz **10** (mediana). Emite luz; **no** es fuente de fuego por si solo.
  - **Inestable**: el **fuego** o una **explosion** lo detonan -> explosion de potencia **8.0**
    (2x la TNT, que es 4.0), **con fuego** (`createFire = true`), que rompe bloques y quema a todos.
    **Cuidar la recursion**: el bloque detona, la explosion lo agarra a el, y no debe re-detonar.
  - **Agua -> obsidiana**: el agua que lo toca se solidifica en obsidiana. Base de granja de
    obsidiana.
  - Receta: **9 firestones -> 1 bloque** (reversible), con su advancement (`RecipeBookEntryTest`).
  - Pendiente de arte: **falta la textura**.

## Ronda de encantamientos -- hooks + Filo arrasador (2026-10-07)

**868 tests verdes** (10 guards nuevos). Restaura lo que el flujo reemplazado perdia.

### Lo que entro

- **Tres hooks restaurados en `CombatEngine`**: `modifyDamage` (Filo/Castigo/Perdicion/Empalamiento),
  `modifyKnockback` (Empuje) y `doPostAttackEffects` (Aspecto de fuego/Wind Burst). El dano de
  encantamiento **se suma plano** (`DamageResolver.resolve` gano un 7o arg `enchantBonus`), **por
  objetivo**, despues del multiplicador y del fall.
- **Empuje del encantamiento**: se suma a la componente **horizontal**, **fuera del piso de carga**
  (`knockbackFor`), escalado x0.5 (vanilla hace `f4 * 0.5`). El piso existe para matar el shove-spam
  del arma; un encantamiento pagado en el yunque no es un tap spameado. La rama del **pull del
  tridente queda intacta** -- un tiron hacia adentro y un empuje hacia afuera son instrucciones
  opuestas y gana el especial.
- **Filo arrasador reworkeado a carga de multitud**: `weapon/SweepingEdge.bonus(level, enemigos) =
  0.5 * level * enemigos`, `CROWD_RADIUS = 3.0`. **Sigue pegando a UNO** (no toca `maxTargets`).
- **`onPlayerAttackTarget` se dispara otra vez** -- es el `AttackEntityEvent` de compat que
  `Player:1223` emitia y habiamos perdido. Solo para el objetivo apuntado; si un mod lo cancela, el
  swing igual cuesta (el cooldown ya se pago antes de mirar el objetivo).

### Leccion: `Enchantments.java` manda, no la intuicion

**Densidad y Breach NO usan `modifyDamage`**: son `SMASH_DAMAGE_PER_FALLEN_BLOCK`
(`modifyFallBasedDamage`) y `ARMOR_EFFECTIVENESS` (`modifyArmorEffectiveness`). Mi tabla de auditoria
los tenia bajo `modifyDamage` y estaba mal; el subagente los cazo leyendo la fuente.

**Densidad: HECHA (2026-10-07).** No es lineal como vanilla (`0.5 * nivel * caida`): el diseño pide
**sin tope pero con raiz cuadrada** (`1.0 * nivel * sqrt(caida)`), porque la caida base SI tiene techo
y una recta encima lo volveria decorativo. `MaceFall.densityBonus` (puro, testeado), leida en
`CombatEngine` con `Enchantments.DENSITY` (patron de `sweepingEdgeLevel`) y sumada plana por
`DamageResolver` **al lado del fall** (no en `enchantBonus`, que se suma para todos los perfiles).
El nivel viaja como 8o arg `int densityLevel`, entre `fallDistance` y `enchantBonus`, para que la
maza y su caida se lean juntas en la firma.

**Breach sigue sin codigo y no lo necesita**: corre del lado del defensor dentro de `target.hurt`,
lee el arma del atacante desde la fuente, y las tres fuentes del mod (`playerAttack`,
`warhammerIgnoredArmour`, `axeCharged`) ponen al jugador como entidad directa. Ver la tabla arriba.

### Pendiente

- **Densidad**: HECHA (ronda 2026-10-07). **Breach**: sin codigo por diseño. Ver la tabla de auditoria.
- **Numeros a playtest**: `SweepingEdge.DAMAGE_PER_ENEMY_PER_LEVEL = 0.5`, `CROWD_RADIUS = 3.0`,
  `MaceFall.DENSITY_PER_LEVEL = 1.0` (la raiz), y el aporte de encantamiento plano por objetivo.
- **El empuje del encantamiento y el bonus por objetivo no son testeables en JVM pelada** (necesitan
  `ServerLevel`): verificados por lectura + compilacion, como la red.

## Ronda de Wind Burst + vapor (2026-10-07)

**878 tests verdes.** Cierra lo que reporto el playtest.

### Wind Burst y el dano de caida

- **El smash de vanilla** (`MaceItem.hurtEnemy:71-97`) hace tres cosas que el flujo reemplazado
  perdia: para la caida (`setDeltaMovement(Y, 0.01)` + `ClientboundSetEntityMotionPacket`), guarda
  `currentImpulseImpactPos` y enciende `setIgnoreFallDamageFromCurrentImpulse(true)`. Y
  `Player.causeFallDamage:1629` usa eso para **perdonar la caida por encima del punto del golpe**,
  **una sola vez** (`tryResetCurrentImpulseContext`).
- **Y Wind Burst la borra**: su explosion pasa por `ServerPlayer.onExplosionHit:1117`, que pisa el
  contexto y deja el flag en `entity.getType() == WIND_CHARGE` -- y el atacante es un jugador, asi
  que queda **false**. Por eso el lanzamiento del encantamiento dolia.
- **`attack/MaceSmash`** (nuevo) replica los estados y los **re-afirma despues** de
  `doPostAttackEffects`. Orden final en `anyLanded`: `notifyHit` -> `onLanding` -> `doPostAttackEffects`
  -> `afterEffects` -> `FallCoyote.landed`. **Antes de los efectos no puede ir**: el `0.01` pisaria
  el lanzamiento de Wind Burst.
- **No es inmunidad permanente** (la regla del javadoc de `FallCoyote`): solo con aterrizar el golpe,
  solo con caida (`> THRESHOLD`), y el impulso es de un solo uso. `MaceFall.smashes(fall, fallFlying)`
  es el gate puro, testeado.
- `smashLanding` se resuelve **una vez por swing**: la maza pega a hasta 3 cuerpos y el fall se
  resetea tras el primero, asi que preguntar por cuerpo daria "no smash" en el 2o/3o.

### Vapor al convertir agua en obsidiana

- Se **reusa el evento de vanilla**: `LevelEvent.LAVA_FIZZ` (1501), verificado en `LevelEvent` y en
  `LevelRenderer#levelEvent, case 1501` -> `SoundEvents.LAVA_EXTINGUISH` + 8 `LARGE_SMOKE` en
  `pos.y+1.2`. `ServerLevel.levelEvent` difunde `ClientboundLevelEventPacket` a 64 bloques.
- **Solo desde las dos conversiones reales** (`neighborChanged` de la celda cambiada y
  `hardenWaterAround`), no en cada `neighborChanged`. `FirestoneBlock.harden` es el unico sitio que
  escribe obsidiana y el unico que emite el fizz.

## Ronda del Reactor del Nether — FASE 1 (2026-10-07)

**894 tests verdes.** El primer `BlockEntity` del mod y el tercer mixin.

### Lo que entro

- **`block/ReactorCharge`** (puro): radio `3 x carga`, `MAX_NORMAL 30`, `MAX_OVERLOAD 40`,
  `HOUR_TICKS 72000`, `LIGHT_MAX 15`, `SIGNAL_STRENGTH 15`, `lightFor` lineal con tope,
  `isActive = powered && charged`.
- **`NetherReactorBlock` + `NetherReactorBlockEntity`**: 2 propiedades (`charged`, `active`),
  inventario de 2 slots (firestone limite 40, estrella limite 1), wrapper de automatizacion que
  frena en **30**, reloj de 1 h solo activo, sync al cliente, drop del contenido al romper.
- **Registro**: `ModBlockEntities` -> `cortescombat:nether_reactor`. Capability `ItemHandler.BLOCK`
  contra el TIPO en `RegisterCapabilitiesEvent`.
- **Datos**: tag `#cortescombat:reactor_powerable` (73 bloques), receta `NPN/COC/NBN` + advancement,
  loot, blockstate multipart, 4 modelos de bloque + item, lang ES/EN. `dead_star` registrado s/ uso.
- **`ModBlocks.REACTOR_SOUND`**: `SoundType(1.0F, 0.5F, NETHERITE_*)` -> colocar/romper/pisar/golpear/
  caer con el sonido del netherite a medio pitch. **Un `SoundType` lleva su propio `pitch` y vanilla
  lo multiplica por 0.8 al colocar (`BlockItem.place:88-95`) y al romper (`LevelRenderer:3151`)** ->
  cero eventos custom. Los 6 `.ogg` del reactor ya estan en `sounds.json` + `ReactorSounds`.

### El mixin — la trampa de la ronda

`hasNeighborSignal` y `getBestNeighborSignal` son **`default` de la interfaz `SignalGetter`** (y
`hasNeighborSignal` NO llama al otro: duplica el loop). **`@Mixin` de una clase a una interfaz NO
funciona**: `InvalidMixinException: @Mixin target type mismatch: ... is an interface`. El mixin es
una **interface** con handlers `private`:

```
@Mixin(SignalGetter.class) public interface SignalGetterMixin
  @Inject(method="hasNeighborSignal",     at=HEAD, cancellable) -> true si cubierto
  @Inject(method="getBestNeighborSignal", at=HEAD, cancellable) -> 15 si cubierto
```

En `"mixins"` (comun). Aplica: `runServer` llega a `Done (1.445s)!` s/ `InjectionError`.
Guard `ReactorWiringTest` afirma que es `public interface`.

### El escaneo, optimizado

**No se escanea el volumen.** El hook de consulta devuelve 15 a quien pregunta dentro de un reactor
activo (O(1), fast-path estatico s/ reactores). El **`ReactorScan`** hace re-evaluar a los
componentes al cambiar de estado (activar/desactivar/radio), **presupuestado** (40.000 pos/tick +
256 `neighborChanged`/tick), por secciones, saltando **chunk no cargado** y **seccion vacia**.
Filtro: `state.is(ReactorTags.POWERABLE)`.
**La llamada correcta es `level.neighborChanged(pos, reactor, center)`** — `updateNeighborsAt`
notifica a los vecinos *de* la posicion, no a la posicion.

### Otras verificaciones

- **`emissiveRendering(StatePredicate)`** existe en NeoForge 1.21.1 y es **por block-state, no por
  modelo**: mientras `active` el bloque rinde full-bright y el overlay suma el glow.
- `getLightEmission(state, level, pos)` esta en **`IBlockExtension`** (no `BlockBehaviour`) y hace
  falta **`hasDynamicLightEmission`**.
- `ItemStackHandler.insertItem` **SI** llama `isItemValid` (la premisa "el hopper no lo consulta" era
  falsa). El cap de 30 va en `insertItem` igual, porque necesita el conteo actual.
- `net/` en la raiz era basura de un `jar xf` viejo (3 `.java` de vanilla) -> **borrado**.

## Ronda del Reactor del Nether -- FASE 2 (2026-10-07)

**907 tests verdes** (+13). La bomba y el espectaculo. Sin commitear.

### Lo que entro

- **`block/ReactorOverload`** (puro): el fusible y todos los numeros. `FUSE_TICKS 300` (15 s = la
  duracion de los dos `reactor_overheat_*`; el sonido ES el timer), `WARNING_CHARGE 31`,
  `DETONATION_CHARGE 40`, `STAR_RADIUS 100`, `STAR_POWER 120` (30xTNT, **no se usa como radio**),
  `STAR_DESTRUCTION_RADIUS 48`, `BLAST_POSITIONS_PER_TICK 24000`, `BLAST_REMOVALS_PER_TICK 6000`,
  `QUAKE_RADIUS 64`, `QUAKE_MAX_DEGREES 1.2`, y `sphereVolume`/`ticksToClear`/`rayMarchSteps`/
  `shakeDegrees`/`energyRadius` puras.
- **FIRESTONE**: 31-39 = aviso (particulas, sin cuenta). 40 ⊕ activo -> fusible + `overheat_firestone`
  una vez. La palanca apaga -> se **borra** el fusible (reactivar reinicia, no reanuda). Detona a
  `FirestoneBlock.BLAST_POWER` (8.0) con fuego, **removiendo el bloque primero**.
- **NETHER STAR**: se mete a mano y arranca en el mismo click; **ignora la palanca**, solo el agua la
  corta (cubo -> `DEAD_STAR` + cubo vacio; y agua que llega sola por `neighborChanged`). Radio de
  energia 100. Al final `nuclear_explosion` a volumen 16 (por mano, no por `explode`: el packet de
  sonido de vanilla topa en 64 bloques), flash, dano/kb/fuego y crater escalonado.
- **`block/ReactorBlast`** (`ServerTickEvent.Post`): el crater es una **esfera explicita** de radio 48
  por cursor de chunk/seccion (salta chunk no cargado y seccion vacia), con dos presupuestos/tick
  compartidos (24000 pos / 6000 remov). Sin drops, sin `explode`, sin encadenar.
- **`client/ReactorShake`**: **`ViewportEvent.ComputeCameraAngles`** (existe, game bus) -- evento, no
  mixin. El BE llena un `Map<BlockPos,dim>` desde `loadAdditional`/`onLoad` (el overload viaja en el
  update tag) y lo borra en `setRemoved`. Config `ClientConfig.REACTOR_SHAKE` (mareo).
- **`/cc reactor`**: `charge <0..40>`, `active <bool>`, `clock <ticks>`, `overload
  firestone|star|none`, `status`; sobre el reactor que miras (`pick(20)`).
- **Sync**: `saveAdditional`/`loadAdditional` guardan `overload`+`fuse`.

### La explosion x30: se midio, y se partio

`Explosion.explode` lanza `16^3-14^3 = 1352` rayos y cada uno camina 0.3 bloques con el presupuesto
bajando 0.225/paso en aire. A potencia 120: `1352 * 120/0.225 ≈ 721.000` pasos, cada uno un
`getBlockState` **y** un `getFluidState`, y cada uno puede sumar una posicion al `toBlow` -> hasta
~721k posiciones en un `ClientboundExplodePacket`. **La cifra real es ~0,72M, no "millones"**: la nota
sobreestimaba, pero cientos de ms en un tick + un packet de ~11 MB igual matan al watchdog. El diseno
pedia "x30 TNT" = potencia 120 -> se conserva como `STAR_POWER` documentado, **no** como radio.
Solucion: esfera de radio 48 (~463k bloques) a 6000/tick -> **78 ticks (~4 s)**. Se salta chunk no
cargado (no genera terreno p/ destruirlo) y bloque con `defaultDestroyTime() < 0`. Diferencia con la
explosion literal: forma material-independiente, sin drops, sin encadenar firestone.
`thePointBlastIsTooBigToRun` afirma el numero medido; volver a `explode` o cambiar la constante mata.

### Trampas de esta ronda

1. **La referencia a una clase cliente tiene que estar en un metodo que el server NUNCA llame.**
   `refreshClientRegistry` corre en el server y retorna temprano; `publishShake` (que nombra
   `ReactorShake` -> `Minecraft`) solo lo invoca el cliente -> nunca se verifica en el server. Metida
   directa en `refreshClientRegistry`: `NoClassDefFoundError` al arrancar.
2. **`Entity.setSecondsOnFire` no existe en 1.21.1** -> `igniteForSeconds(float)`.
3. **El gametest server no sirve p/ verificar arranque aca**: `No test functions were given!` tumba
   `GameTestServer.create` **antes** del mundo. Verificado con `runServer` -> `Done (1.556s)!`.

### Pendiente (fase 2)

- **Playtest**: radio 48 (¿mas grande?), dano/kb/fuego del nucleo, volumen de la explosion, el shake
  (`QUAKE_MAX_DEGREES`) y la duracion de la onda (6000/tick).
- **Fuego del crater**: la esfera no replica `createFire`; solo las entidades se prenden.
- `forceOverload(FIRESTONE)` usa `debugActive` (no se guarda): solo debug.

## Ronda de la pala, la azada y el icono del arcabuz (2026-10-07)

**913 tests verdes** (+19). Sin abrir el cliente: pedido explicito del usuario. Sin commitear.

### Lo que entro

- **Pala**: perfil de viewmodel. Es el UNICO golpe de la tabla que termina subiendo. Carga 0.4/33
  (ya estaba en `WeaponTables`); el cabezal baja y el mango vuelve mientras carga (`WINDUP` +
  temblor EXPO), y el golpe es un **scoop**: adelante (`z` -0.60) y ARRIBA (`y` +0.28, pitch +46).
  Va por `STRIKE`, no por `CHOP`: un lanzamiento sube, una caida baja. La direccion no es gusto:
  coincide con su empuje horizontal (1.365, el mayor del set despues del arcabuz).
- **Azada**: dos movimientos, porque es la unica arma que pega en area con el click izquierdo Y con
  el derecho. El izquierdo es un **tajo que cruza**: `CHOP` con 112 de yaw contra los 62 de la. El criterio es que un test que afirma la convencion equivocada es peor que no tener test.

## Ronda de los tags propios (2026-10-09)

**930 tests verdes** (+17). Sin abrir el cliente.

### Lo que entro

- **`cortescombat:profile/<id>`**, un tag por molde, catorce archivos en
  `data/cortescombat/tags/item/profile/`. Los escribe `CortesItemTagProvider.profileTags()`.
- **Orden de lectura nuevo** en `WeaponStats.deriveProfile`: nuestros tags PRIMERO, los de vanilla
  como fallback, `NONE` al final. Los de vanilla no se tocaron.
- **`WeaponProfile.tagPath()`**, la mitad pura; `WeaponProfileTags`, la mitad que necesita el juego.
  Mismo patron que `WeaponMaterial.repairTag()` / `CortesTier.repairTag()`.
- **`WeaponProfileTagsTest`**, 5 tests: el path, el walk del enum, el archivo en disco, el orden del
  resolver, y que el generador camine el enum.

### Por que existe

La clasificacion corria entera por tags de vanilla. `CortesItemTagProvider` escribia nuestras cinco
herramientas de cobre **dentro** de `#minecraft:swords/axes/pickaxes/shovels/hoes`, y su javadoc lo
decia: sin esas cinco lineas las herramientas de cobre no pelean. O sea que cinco items nuestros
entraban a nuestro propio sistema de combate por una categoria que no es nuestra.

**Los tags mergean aditivamente, que es lo que los hace funcionar -- y el mismo mecanismo deja que
un datapack declare uno con `"replace": true`.** Ahi se caen todos los miembros, los nuestros
incluidos, y la espada de cobre deja de pelear. Sin error y sin aviso: un tag que no matchea nada no
es un error, es un silencio, y esta clase de fallo ya se pago cuatro veces en el proyecto.

**Lo que NO cambio, y es la parte que hay que leer dos veces:** los tags de vanilla siguen ahi,
debajo de los nuestros. Sacarlos mandaria cada arma de cada mod que no conocemos de vuelta a vanilla
sin decir nada, y "no lo reconocemos" es una respuesta peor que "supusimos espada".

### Los sabotajes, verificados uno por uno

Que un guard muerde es parte de escribirlo, no una tarea posterior:

| sabotaje | muere |
|---|---|
| invertir el orden de los dos bucles | `oursIsAskedFirst` (L150) |
| borrar `profile/ropera.json` | `everyProfileHasAFile` |
| `tag(...)` fuera del loop del enum | `theGeneratorWalksTheEnum` |
| renombrar el prefijo `profile/` | `thePathIsThePublicName` |
| un path duplicado | `everyProfileHasAPath` |

### Lo que quedo en el camino, a proposito

- **Los cuatro tags vacios** (`none`, `unarmed`, `mace`, `trident`) son la especificacion, no un
  descuido: es el camino donde se escribe despues. Es lo INVERTIDO del bug de
  `stone_tool_materials` en el mismo archivo, donde llamar `tag(...)` para un tag que nada llenaba
  era el error.
- **Las 30 armas del catalogo van en el archivo igual** aunque llegan por componente. El archivo es
  la lista canonica de "cuales de los nuestros usan cual molde", y es la red debajo del dia que una
  via de registro se olvide el `.component(WEAPON_PROFILE, ...)`.
- **El tag lleva el molde, nunca los numeros.** `profile/halberd` contesta "tratalo como alabarda";
  el alcance, la carga y el empuje siguen saliendo de las cuatro tablas.
- **El `weapon_overrides.json` (paso 12) sigue sin existir**, y el "tags genericos para que el
  usuario meta su arma" quedo fuera por decision del usuario: tiene una idea mejor para eso. Esta
  ronda es mantenibilidad del mod y nada mas.

### La tanda de los encantamientos unicos — tres bugs de los tests, y una regla que crecio

**20 encantamientos en cuatro tandas** (los 6 base mas Punta Fina, Filo Astillado, Apunalar,
Sanguijuela, Aventurero, Culata, Estocada, Segundo Aliento, Guardia Firme, Cicatrizador,
Destripamiento, Quebranto, Desvio Vampirico, Mecha Corta y Barredor). Lo que costo cada uno:

- **`antiHealingReduction` sin clampear**: con un amplifier alto la reduccion **pasaba de 1** y
  `1 - reduccion` daba **negativo** -- o sea, curarse hacia **dano**. El test lo cazo.
- **`DRAIN_PER_LEVEL` en positivo**: el robo **sumaba** vida maxima en vez de restarla. El techo del
  enemigo subia y el robo era un regalo para los dos lados. **La cuenta se ve bien leida y al reves**,
  que es la peor forma de fallar.
- **`GuardFree.READY` en cero**: con cero, "listo" era `now - 0 >= 60` y el primer bloqueo gratis de
  una partida no llegaba hasta el tick sesenta del mundo. Ahora es `-INTERVAL_TICKS` y el test lo
  afirma.

**Y la regla de los tests crecio un grado, que es lo que hay que llevarse de esta ronda:**

- *"Nada en `src/test` puede nombrar un tipo de Minecraft"* **es mas larga de lo que parece: la clase
  que el test CARGA tampoco.** `MaceAir` llamaba a `CombatEnchantments.level(...)`, cuya firma declara
  un `HolderLookup.Provider`, y **los tres tests de `MaceAir` murieron con `NoClassDefFoundError`
  antes de la primera asercion** -- sin que el archivo de test nombrara nada. La regla real es "la
  clase que un test carga no puede **nombrar** un tipo de Minecraft, ni en su firma ni en un metodo al
  que llame".
- **Y el sabotaje puede mentir.** Un `Replace` multi-linea de PowerShell se comio una llamada y dejo
  `MaceAir` **sin compilar**; `gradlew test` fallo en `compileTestJava` y **los XML de resultados
  quedaron los de la corrida anterior**, asi que dos sabotajes reportaron "murio 1 test" cuando en
  realidad **no habian corrido**. La verificacion ahora mira **el exit del build** ademas de los
  muertos. Es la misma leccion de siempre con otra cara: *la salida de los comandos es informacion*.

### La tanda de los "del cliente" — la azada, Mecha Corta y Barredor

- **La animacion de la azada iba al reves** (hacia la derecha). El yaw del tajo paso de 112 a **-112**,
  y **el roll se quedo en negativo** -- que es lo que el test cazo cuando yo lo inverti tambien: el
  roll es lo que hace que la hoja se de vuelta como una guadana en vez de barrer recto. **El test
  estaba bien escrito**: afirma la **magnitud** del yaw (`Math.abs`) y el **signo** del roll por
  separado, asi que invertir la direccion no lo rompio y girar el roll si.
- **Mecha Corta no necesitaba arte**, y el documento decia que si. Los cinco frames del arcabuz son
  **archivos separados** y el que se dibuja lo elige un **predicado**; no hay animacion de atlas que
  re-temporizar. **Lo que si habia era un numero escondido**: `progress()` dividia por la constante
  `ArcabuzState.FUSE_TICKS`, asi que con una mecha de diez ticks el progreso llegaba a 0,5 cuando la
  mecha se apagaba. El total ahora viaja y `light()` lo toma por argumento.
- **Barredor y el veto C4.** El documento tiene un veto escrito para el alcance extendido: *"obliga al
  HUD del cono a releer el nivel; si se olvida, el indicador miente"*. Barredor extiende el cono del
  **barrido** de la alabarda, asi que el guard no pregunta si el encantamiento existe: pregunta por
  **el servidor y los cuatro sitios de display** -- el crosshair, los corchetes, `/cc cone` y
  `/cc hud`. El que se olvide es el que miente.
- **"+1/+2 objetivos" se cayo al escribir el codigo.** El barrido **no tiene tope de objetivos**
  (`targetsInCone` devuelve todos), asi que no hay un numero del que sumar. Lo que hace el
  encantamiento es agrandar el area, y **un area mas grande alcanza mas objetivos por si sola** -- el
  efecto que el jugador ve es el que el documento prometia, por otro mecanismo.

### La tanda de los baratos de la ronda 5 — Astilladora, Mella, Segunda Pasada, Santa Muerte

**El inventario real era 17 y no 11**, que es lo primero que hay que anotar: el documento contaba los
que faltaban de memoria. Los cuatro de esta ronda son los que ya tenian su hook escrito.

- **Astilladora** obligo a que `GuardState.block` tome el **coste** por argumento, y no es un capricho
  de estilo: gastar dos de a uno **bajaria la guardia en el primero** y el segundo punto caeria sobre
  una guardia que ya esta abajo. "Este golpe cuesta dos" es la barra, no la postura. El test lo afirma
  con una barra de tres, que es donde los dos caminos se separan.
- **Mella** es **el unico encantamiento del proyecto que no toca el dano**: toca el desgaste, que es un
  recurso del rival en una escala de minutos. Por eso los numeros son grandes (hasta x6).
- **Segunda Pasada** obligo a que `CooldownState` tenga un `refund`, y el borde es lo unico que importa:
  **una devolucion mayor que lo que queda tiene que caer en cero** y no en un contador negativo -- un
  cooldown negativo no es "muy listo", es un estado donde `isReady` contesta si por una razon que nadie
  escribio. Y la condicion del encantamiento es **"no mato a NADIE"**, que se pregunta por `isAlive`
  despues del `hurt`: `hurt` contesta "el dano paso", que es otra pregunta.
- **Santa Muerte** va en `LivingDeathEvent` por el mismo criterio que Aventurero -- el evento no es del
  golpe, y un mob puede morir de tres formas que no pasan por `CombatEngine`. El Wither va al **radio**
  y **el asesino queda afuera**: un encantamiento que castiga al que lo usa es el veto C2.

**Y la leccion de los sabotajes, otra vez con otra cara.** Dos de los siete **no midieron lo que
creia**: uno rompio la compilacion (`astilladoraCostX` no existe) y reporto "EXIT=1, 0 muertos", y el
otro no revirtio porque el `Replace` buscaba un texto que ya no estaba -- y dejo el archivo saboteado
para el resto de la corrida. **Un sabotaje que rompe la compilacion no es un sabotaje: es un error de
tipografia con el mismo color que un exito.** El script ahora imprime el exit y los muertos juntos, y
la diferencia entre "no compila" y "murio un test" se ve en la primera linea.

1044 tests verdes (eran 1035). 26 encantamientos implementados, 7 sabotajes verificados.

### La tanda de los "del empuje y la linea" — Inercia y Ensarte, y un canal muerto que se fue

- **Inercia va contra un javadoc escrito a proposito.** `Knockback.apply` dice, con esas palabras, que
  mandar un encantamiento al empuje vertical "smuggle the launch back in through the one number that is
  supposed to be a property of the weapon", y esa regla nacio de sacar el empuje vertical de vanilla.
  **La regla sigue siendo cierta y esto es la excepcion con nombre**: lo que estaba mal en vanilla no
  era el aire, era que viniera gratis y sin decirlo en cada golpe de cada arma. Aca lo pide un
  encantamiento que hay que conseguir, con un arma que tiene que construir una cadena primero, y la
  **horizontal queda en cero** -- no es un empuje mas fuerte, es el mismo apuntado a otro lado.
  Por eso es un metodo aparte (`Knockback.applyLift`) y no un parametro: un parametro habria dejado la
  puerta abierta para cualquiera.
- **Y el techo subio a 2,5/0,70 por dos encantamientos y no por un arma.** Con el techo viejo (1,6/0,45)
  Inercia y Paliza habrian quedado clampeadas al mismo numero que la pala alcanza sin encantamiento,
  que es la forma exacta en que un encantamiento deja de existir sin que nada falle. `KnockbackCeilingTest`
  afirma las dos mitades: el techo nuevo **y** que ninguna arma del catalogo lo toca de fabrica.
- **Ensarte necesito un tag de clase nuevo** (`enchantable/reach`), porque es el primer encantamiento
  que llega a **dos items sin un perfil que los una** -- la alabarda tiene `profile/halberd` y el
  tridente `profile/trident`, que esta vacio a proposito. Y es la razon por la que `supported_items` no
  puede llevar una lista de tags.

**Corte Gemelo vivio una hora y se fue, y es la parte que hay que anotar.** Las reglas estaban escritas
(el intervalo del L1, la fraccion del corte), el archivo de datos tambien, y el encantamiento se podia
poner en el sable. Lo que no existia era **el cableado**: nadie leia el intervalo, asi que el L1 y el L2
pegaban lo mismo. **Un encantamiento con reglas, archivo, idioma y tag que no hace nada es la peor clase
de canal muerto, porque el build esta verde** y el unico sintoma es que un jugador pague un nivel que no
recibe. Se retira entero -- no se deja a medias -- y vuelve con su attachment.

**Y el guard de wiring volvio a fallar por la razon de siempre, en la primera pasada de sabotajes.** El
de Ensarte afirmaba `ensarteShare(`, y el sabotaje que envolvia la llamada en un `if (false)` lo dejo
**verde**: la regla existia, se llamaba desde ningun lado y el guard no lo veia. La correccion es que la
asercion pida **la llamada al ras** (`"\n        ensarte(player, target, stats, result);"`), que es la
unica forma de distinguir "esta escrita" de "se ejecuta". Es la tercera vez en el proyecto que un guard
afirma la existencia de una funcion en vez de su uso.

1049 tests verdes. 28 encantamientos implementados. `corte_gemelo` con 0 hits en `src/`.

### Adrenalina reemplaza a Filo Fugaz, y los guards de wiring vuelven a fallar

**Filo Fugaz hacía otra cosa y el nombre del id mentía.** Se llamaba `fleeting_edge`, daba Velocidad al
**conectar**, y el documento lo había rediseñado hacía rondas como **Adrenalina**: una reducción del daño
que **entra**. Las dos son "la daga es rápida", y no son lo mismo -- una llega después del golpe y la
otra **antes**, que es la diferencia entre ganar el intercambio y sobrevivirlo. Se renombró el id (un id
que dice `fleeting_edge` sobre un efecto que reduce daño es la misma clase de mentira que `lastRadius`
sobre un campo que sube), se borró el método viejo y el efecto se mudó a `LivingIncomingDamageEvent`.

- **La reducción va ANTES de que el daño se aplique**, y eso no es un detalle de implementación: una
  curación posterior llega tarde. `event.setAmount(amount - saved)` corre en el único lugar donde el
  golpe que te iba a matar no te mata.
- **El L2 no sube el número: parte el cooldown al medio** (30 s → 15 s). En una pelea larga la frecuencia
  vale más que los diez puntos de reducción que también agrega.
- **La Velocidad dura 5 s y NO el cooldown**, y el test lo afirma: si durara lo mismo el jugador correría
  todo el tiempo, y eso es el veto C5 -- la velocidad de movimiento como estado y no como decisión.
- **El daño ahorrado se cobra en un `hurt` aparte y no sumado al golpe.** El `AttackResult` es un record
  y ya salió del `DamageResolver`: sumarle un número después sería una segunda aritmética del mismo
  golpe, y la segunda copia es la que se desincroniza.

**Y los guards de wiring fallaron por cuarta vez, con la misma forma exacta.** Los dos que escribí
-- `event.setAmount(` y `cashAdrenalina(` -- quedaron **verdes** con la llamada envuelta en un
`if (false)`, porque el string sigue estando. La corrección es pedir **la llamada al ras**, con su
indentación: es lo único que distingue "está escrita" de "se ejecuta". Cuatro casos ya (`perTargetBonus(`,
`ensarteShare(`, `event.setAmount(`, `cashAdrenalina(`), y la regla quedó escrita en `AGENTS.md` con la
forma barata de no repetirla: **copiar la línea del código en vez de escribir el nombre del método**.

1051 tests verdes. 28 encantamientos implementados. `fleeting_edge` con 0 hits en `src/main`.

### La ultima ronda: los seis de estado y evento — y lo que quedo afuera

**Paliza, Sentencia, Trabazon, Gripa, Corte Gemelo (que volvio) y Capacitor.** 34 implementados.

- **Paliza obligo a que el techo de knockback subiera de verdad.** Los 2,4 y 0,6 del diseño no entraban
  en 1,6/0,45, y con el techo viejo el encantamiento habria quedado **clampeado al mismo numero que la
  pala alcanza sin encantamiento** -- la forma exacta en que un encantamiento deja de existir sin que
  nada falle. `KnockbackCeilingTest` afirma las dos mitades: el techo nuevo **y** que ninguna arma del
  catalogo lo toca de fabrica.
- **Sentencia y Santa Muerte comparten una regla que no se puede aflojar**: el radio **no cobra a quien
  lo genera**. El reventon ocurre en un cuerpo a dos bloques del jugador, asi que cobrarle tambien
  seria el veto C2 con otro nombre. El guard afirma `other == player || other == body`.
- **Trabazon no puede cancelar un salto, y eso es un hecho del motor.** `LivingJumpEvent` **no es
  cancelable**: el impulso ya esta puesto cuando el evento corre. Lo que se hace es **deshacerlo** --
  bajar el eje Y a cero -- y esa es la diferencia entre un salto que no sale y uno que sale y se cae.
- **Gripa tuvo un problema que el diseño no preveia**: el documento pide 20 ticks por tick de daño en
  el L1 y 15 en el L2, y **el nivel del encantamiento no viaja en el efecto** -- lo que viaja es el
  `amplifier`, que son los stacks. Se ató el intervalo al unico numero que si esta (un moco que llego al
  tope pega mas seguido) y quedo anotado en la clase.
- **Corte Gemelo volvio con lo que le faltaba**: el reloj. Sin el, el L1 y el L2 habrian sido el mismo
  encantamiento con dos precios.
- **Capacitor se colgo de algo que ya existia**: `ParrySource.cameThroughTheAir`, la rama que la ronda
  del parry dejo formalizada. El daño es una **suma** y no un reemplazo -- el parry ya devolvia el
  proyectil antes del encantamiento.

**Y quedo afuera, a proposito y anotado:** Retirada (invierte el lunge agachado, y eso toca el sistema
de autoridad del movimiento, que es lo mas delicado del proyecto) y los tres que necesitan una entidad
propia y un camino de municion: Pala Antimaterial, Rey de las Moscas y Mungus. **Sus numeros estan
escritos** en `CombatEnchantRules` y **no estan en `IDS`**, porque `IDS` es lo que hace que un test pida
el archivo, el tag, el idioma y la forma del campo -- un encantamiento declarado que no se puede
conseguir es un canal muerto con el build verde.

**Y dos cosas mas que costaron una vuelta cada una:**

- **`MaceFallWiringTest` es fragil por diseño y me rompio el build.** Prohibe un `0.0F` al ras en
  `CombatEngine` porque es como se llama por accidente al overload del resolver que no cobra la caida --
  y mi Paliza terminaba en `0.0F);`. La correccion fue una **constante con nombre**
  (`PALIZA_LIFT_SHARE`), que ademas dice por que el cero esta ahi.
- **Un `Replace` multi-linea de PowerShell volvio a no revertir un sabotaje**, y el `ParryHandler` quedo
  saboteado para el `FINAL`. Es la tercera vez en la sesion: la leccion ya esta escrita en `AGENTS.md` y
  la forma barata de no repetirla es **una linea por `Replace`, o la herramienta de edicion**.

1053 tests verdes. 34 encantamientos implementados, 6 sabotajes verificados en esta ronda.

### Retirada - el primero de los cuatro caros, y el diseno le tenia que corregir una palabra

**La tabla decia "da un ataque EXTRA al frente", y eso no es lo que se implemento, porque no es
cierto.** Antes de escribir una linea hay que leer `LungeDamage.cube`: el cubo que barre la marcha
atras esta **centrado en el jugador y mide medio alcance en TODAS las direcciones**. No tiene
nocio de hacia donde mira nadie. O sea que **una marcha atras ya barria lo que quedaba adelante**,
que es exactamente donde el jugador acababa de golpear.

Un golpe encima habria cobrado dos veces al mismo cuerpo en la misma pulsacion.

**Lo que hace es adelantar el cobro, no agregar uno.** El golpe del frente va al conjunto
`Lunge.prehit`, que es el mismo que el barrido ya no vuelve a tocar, y por eso su fraccion es 1,0 y
no una parte -- no se esta sumando nada, se esta moviendo el pago de "cuando cubris el suelo" a
"cuando te vas". Lo que gana no es dano, es **garantia**: el golpe se cobra aunque la retirada la
corte una pared, que es exactamente lo que el lunge normal no puede prometer, porque su golpe
depende de que el cuerpo llegue. Y el precio es simetrico en las dos direcciones -- dos bloques que
no gastas en acercarte son dos bloques que no te acercan.

**Y el impulso es UN SIGNO.** El lunge es direccion-agnostico de punta a punta: `travelled` mide
desplazamiento, `ceilingFor` es una distancia. Asi que invertirlo fue una linea en `LungeMotion`,
sin una segunda tabla de numeros y sin un segundo camino de legalidad. Que no haya mas que eso es
el diseño, no una economia.

**La trampa que tiene, y esta testeada:** `Lunge.prehit` limpia su conjunto **mientras el lunge no
este activo** (`wasHit` pregunta `Lunge.active`). El golpe del frente tiene que venir **DESPUES** de
`Lunge.begin`; registrado antes se borraria en el primer tick **sin error y sin golpe**. El guard
busca las dos llamadas por su texto -- y no por su indentacion, porque un sabotaje que mueve la
linea la mueve de columna tambien, y un guard que depende del espaciado muerde por la razon
equivocada.

**Y una constante muerta que el build no acusaba.** `RETIRADA_FORWARD_HIT_SHARE` estaba declarada y
**no se aplicaba**: el dano salia de `LungeDamage.damageFor` sin multiplicar. Un 1,0 que no se
aplica es una constante que nadie lee -- el dia que el dueño lo baje en el playtest no habria donde
tocarlo, y lo que el jugador ve seria distinto de lo que el archivo dice. Se conecto y el guard
afirma que **multiplica**, no que existe. Es el mismo shape que un canal con su consumidor muerto.

**Siete sabotajes, y el primero no es un test.** Los cinco de los guards mueren por asercion; el
septimo (quitar la bandera de inversion del call site del cliente) **no compila**, porque el metodo
viejo de dos argumentos ya no existe -- el sistema de tipos es guard mas fuerte que cualquier test,
y anotarlo evita que alguien "arregle" un test que no puede fallar.

Y dos accidentes de Herramienta en la misma ronda, ambos del mismo tipo: **un `Replace` multi-linea
se volvio a comer un revert**, dejando un `;` suelto que no compilo para el FINAL; y **un sabotaje
que no compilo no es sabotaje** -- el primero de la lista reporto `EXIT=1 muertos=0`, que es la
firma exacta de "rompi el codigo en vez de probar el guard".

1054 tests verdes. 35 encantamientos implementados. Faltan tres: Pala Antimaterial, Rey de las
Moscas y Mungus -- los tres con su tabla de numeros escrita y **fuera de `IDS`** hasta que tengan
entidad propia.

### La sangre pesa y las moscas revolotean - y un guard me agarro inventandome una constante del motor

Dos particulas nuevas con su propia fisica, y la mitad del trabajo no estuvo en escribirlas sino en
averiguar que ya estaba escrito en el motor.

**La sangre no tiene codigo que la haga pesada: tiene `gravity` en tres y el motor hace el resto.**
Leido en las fuentes de `Particle#tick`: `yd -= 0.04 * gravity` por tick, y despues `move()`. Con
`hasPhysics` -- que es `true` por defecto y que casi todo el mundo apaga -- `move()` pasa por
`Entity.collideBoundingBox`. Y ahi esta el regalo: `Particle` tiene un campo `stoppedByCollision`
que se pone en el momento exacto en que la gota queria bajar y no pudo, y **a partir de ahi `move()`
no hace nada mas nunca**. O sea que la gota cae rapido, toca el suelo y **se queda clavada donde
cayo**, que es una salpicadura, sin una sola linea de la nuestra. Todo el "peso" son dos numeros y
no apagar algo.

**Y las moscas no flotan: se tiran.** Movimiento aleatorio por tick es estatica -- el ojo ve un
parpadeo, no un insecto. Una mosca elige una direccion, se tira, aguanta tres ticks y cambia de
idea, y eso tiene dos tiempos separados: el **dardo** y el **STEERING** (0,65) que la acelera hacia
el rumbo nuevo en vez de teletransportarla. Sin ese acercamiento el cambio es un salto y se lee
como lag; con movimiento por tick sin dardo es ruido. Y `gravity` en cero a proposito, porque una
mosca con gravedad apila la nube en el piso en dos segundos y deja de ser una nube.

**El hallazgo que hay que anotar: `sendParticles` no puede elegir la direccion.** Verificado en
`ClientPacketListener#handleParticleEvent`: con conteo mayor que cero el cliente calcula la velocidad
como `gaussian() * maxSpeed` **por cada eje**, con el mismo sigma en los tres. Solo existe la nube
**isotropica** -- no hay forma de escribir un chorro hacia atras. Para la sangre no hizo falta (un
salpicon lo es, y despues la gravedad pone la direccion), pero es el numero que hay que recordar
antes de querer un chorro dirigido en el futuro.

### Y una constante que me invente, y el guard la agarro

La primera version de `SangreParticle` tenia un javadoc entero -- y un guard en el test -- que
decian: *`move()` solo resuelve la colision si `x²+y²+z² < 3.0` bloques por tick, pasado ese numero
la gota atraviesa el suelo*. **Eso era falso.** `MAXIMUM_COLLISION_VELOCITY_SQUARED` es
`Mth.square(100.0)`: **cien bloques por tick**, y no hay gravedad razonable que lo toque.

El guard mordio, pero **por el motivo equivocadisimo**: suscribia el limite que yo mismo habia
inventado, asi que fallo contra mi mentira y no contra el motor. Lo que salvo el dia fue que
tuviera que **abrir la constante** para contestarle, y al abrirla estaba escrita otra cosa.

Es la segunda vez en dos rondas que un guard sobre una constante inventada da un resultado
aprovechable por casualidad, y las dos se arreglaron igual: **el guard tiene que medir la pregunta
que importa y no mi version de ella.** El correcto no es "no atraviesa el suelo" -- esa amenaza no
existia -- sino *"cuantos ticks de su vida se pasa clavada en el piso"*, que es lo unico que se lee
como sangre. Con la formula de la distancia (`0.02 * gravity * n²`), 1,5 bloques de cuerpo y
gravedad tres salen **cinco ticks de caida y once de salpicadura**.

### Los iconos de efecto: seis archivos correctos en la carpeta equivocada

El usuario dibujo seis iconos y los dejo en `textures/effects/`. **Esa es la carpeta de staging de
este proyecto y el juego no la lee nunca**: `MobEffect` resuelve en
`assets/<ns>/textures/mob_effect/<id>.png`. Y encima los nombres eran los del **encantamiento** y
no los del **efecto** -- `cicatriz` vive en el efecto `anti_healing`, `gripa` en `moco`. Seis
archivos que existen, pesan bytes, y el HUD los ignora por completo, con el build verde.

Copiados bajo su id (`drained` se llevo una copia de `desvio_vampirico`, porque son dos efectos de
un solo encantamiento y el arte es uno). Y **les faltaba el idioma tambien**: sin
`effect.cortescombat.<id>` el HUD muestra el identificador crudo, que es la misma falla con otro
dibujo. Siete entradas nuevas en los ocho idiomas, **y `lunge`, que tambien se dibujaba en el HUD
durante un segundo como `cortescombat.lunge`** y nadie lo habia notado porque dura un segundo.

`EffectAssetsTest` camina `ModEffects` y afirma las dos mitades por cada id: icono **y** nombre.
Dos guards, y los dos muerden -- uno por cada eslabon.

### Diez sabotajes, y ninguno murio por la razon equivocada

Ocho de las particulas (fisica apagada, gravedad de pluma, drip borrado, gate del `landed` caido,
proveedor del cliente cambiado, JSON borrado, moscas con gravedad, sin STEERING) y dos de los
iconos (icono de `moco` fuera de sitio, nombre de `drained` borrado). Los diez con su muerte, y el
`FINAL` limpio.

Y una mas que no cuenta: el guard de las moscas afirmaba `STEERING` -- **el nombre de la
constante**, que sobrevive a borrar el uso. Es la cuarta vez que este proyecto paga esa diferencia
en la sesion; ahora pide la linea de uso.

1060 tests verdes (eran 1054). Las moscas quedan **listas pero sin cablear**: Rey de las Moscas las
dispara con una llamada, y esta anotado como falta en el guard correspondiente.

### Rey de las Moscas deja la nube - y un EntityType sin renderer no es invisible

La nube existe, se dibuja con las moscas que le suelta adentro, y lastima por proximidad cuatro
segundos. El encantamiento esta declarado, en `IDS`, con archivo, tag e idioma en los ocho.

**Lo que costo no fue la nube: fue descubrir que un EntityType sin renderer registrado no es una
entidad invisible sino un NPE en el cliente.** Verificado en las fuentes de 1.21.1:
`EntityRenderDispatcher#shouldRender` toma `getRenderer(entity)` y lo dereferencia EN LA LINEA
SIGUIENTE, sin guarda -- lo mismo en `render`. El mapa devuelve null para lo que nadie registro, y
null no es "no dibujar". Asi que `MobCloudRenderer` existe, tiene el cuerpo del `render` VACIO, y
ese vacio es correcto: la nube la dibujan las particulas, no el renderer. Diez lineas que son el
precio de no tener un cliente que se cae.

**Y el daño es de la nube, no de un efecto.** "No reinfecta" queda resuelto sin apilar nada: el
cobro sale del reloj de la nube, asi que hay una sola verdad por nube, y dos disparos al mismo
sitio son dos nubes cobrando cada una la suya. El dueño queda afuera (veto C2), igual que en el
reventon de Sentencia y en la nube de Santa Muerte.

**LO QUE NO ESTA HECHO, y es la mitad del diseño: la munición.** El diseño dice que gasta carne
podrida y no Firestone -- que es la identidad entera del encantamiento (munición gratis). Hoy
gasta Firestone igual que un disparo normal, o sea que lo que cambia es QUÉ devuelve (un area que
dura) y no QUÉ cuesta. `firestoneSlot` es el sitio, y es un refactor del bucle del arma que no se
toco en esta ronda.

**Y una trampa de Herramienta, tercera vez en la sesion y la mas cara:** un `String.Replace` de
PowerShell reemplaza TODAS las ocurrencias. El sabotaje del renderer usaba `SlashWaveRenderer::new);`
como texto de reversión, y ese string esta en dos sitios -- asi que la reversión puso el renderer
de la nube donde iba el de la onda, rompió la compilación, y el script reportó `EXIT=1 muertos=0`
cuatro veces seguidas antes de que mirara el archivo. **Un sabotaje que no compila no es sabotaje,
y una reversión que pisa no es una reversión.**

1061 tests verdes. Faltan tres cosas y ninguna es chica: **la munición de Rey de las Moscas**,
**Pala Antimaterial** y **Mungus**.

### Tres correcciones de un playtest: la nube sigue al cuerpo, el disparo suelta moscas, y el rayo es una linea

**La nube de moscas no seguia al enemigo**, y eso la hacia lo contrario de una nube: nacia donde
el cuerpo ESTABA en el tick del disparo, asi que un zombi que daba un paso quedaba afuera -- el
encantamiento estaria castigando al que se mueve. Ahora el servidor le pasa el cuerpo y la nube
se va con el, y **muere con el**: si el infectado cae, el seguimiento se apaga y la nube se queda
donde estaba cobrando a los de alrededor, porque una nube que se fuera a buscar a otro no seria el
remate de un disparo sino una bala teledirigida.

**El disparo ahora suelta moscas y humo en la boca del arcabuz.** Un disparo que no deja nada en
el aire es un sonido: el rayo tiene que salir de algun lado. Van juntos porque son el mismo evento
-- un arcabuz quema polvora y esto no dispara plomo.

**Y Capacitor dibuja la linea entera.** Antes spawnaba END_ROD en el objetivo y se leia como
"particulas que aparecen ahi"; **un rayo sin origen no dice quien lo tiro**, y en un duelo eso es
la mitad de la informacion. `LightningParticles.zigzag` camina la linea a mano -- diez puntos, un
paquete por punto -- porque `sendParticles` sabe mandar UNA CAJA y no una trayectoria. El zigzag
va dentro de una envolvente senoidal que es CERO en los extremos: sin eso el rayo empezaria
flotando en el aire al lado del que lo tiro. Y los dos ejes perpendiculares salen de un producto
cruz, asi que zigzaguea en dos dimensiones y no en un plano, que se lee como un dibujo.

1066 tests verdes.

## Ronda de la comida y la regeneración de vida — paso 11 (2026-10-11)

**Estado: implementado. Servidor de dev arrancando limpio (0 ERROR), 1092 tests verdes, y los 13
sabotajes de esta ronda mataron los 13 guardas. Pendiente de playtest** — que es donde se tunean
los números, y donde se ve el seam de `FoodData` corriendo con un jugador adentro.

### Primero: la documentación se contradecía, y había que resolverlo antes de escribir nada

DESIGN.md §5 y dos bloques de AGENTS.md dicen **"comer se interrumpe al recibir daño"**.
`docs/api-trampas.md` y otros dos bloques dicen **"el daño no interrumpe comer, no lo rompamos"**.
Las dos son ciertas y no son la misma afirmación: la primera es una mecánica que **hay que
agregar**, la segunda es lo que hace **vanilla**.

Verificado contra las fuentes de 1.21.1 (no de memoria): `Player#hurt` son 106 bytes que chequean
invulnerable, escalan y delegan a `super`; `LivingEntity#hurt` y `actuallyHurt` **no llaman nunca**
a `stopUsingItem`. Nada en el juego corta una comida. Por eso el faq de trampas tiene razón y la
fila del diseño también: vanilla no interrumpe, y nosotros tenemos que hacerlo.

Resuelto con el usuario: **el golpe interrumpe sólo si no estás cubierto.** Satisface las dos
reglas a la vez — la fila del diseño y la más vieja, "cubrir y comer es legal". Un gate de una
línea sobre `GuardHandler.isGuarding`.

### La arquitectura, y el contrato de portabilidad

El pedido fue explícito: **que sea fácilmente porteable a otras versiones.** Eso sólo es posible si
la superficie específica de la versión está nombrada y es chica, y lo está:

| Capa | Archivos | Cambia al portar |
|---|---|---|
| Reglas | `SurvivalRules`, `SurvivalTuning`, `SurvivalState` | **Nunca.** Ninguno importa un tipo de Minecraft. El paquete se copia entero y sus tests siguen pasando |
| Adaptador | `SurvivalTicker` | Sólo si renombran un método. Todo lo que llama es API pública de `Player`/`FoodData`, verificada con `javap` contra el jar runtime |
| Seams | `FoodDataMixin`, `ItemStackDrinkDurationMixin` | Dos puntos de inyección, cada uno con su descriptor escrito completo. Es el único sitio donde un cambio de versión puede romper, y rompe fuerte |

El tercer punto es una **línea que está escrita en un test**: `theRulesArePortable` afirma que
ninguno de los tres archivos de reglas importa `net.minecraft` ni `net.neoforged`. Un `Player` que
aparezca en un parámetro de una regla hace fallar el build.

### Por qué se reemplaza el tick entero y no se parchean constantes

`refs/combatify` hace exactamente lo contrario y es la mejor demostración de por qué no: su
`FoodDataMixin` cambia el suelo de curación con `@ModifyExpressionValue` sobre el literal `18`
dentro del método, los timers sobre el `10` y los dos `80`, **cada uno addressed por ordinal**.
Funciona hasta que Mojang mueve un número, y entonces cada inyección **deja de matchear en
silencio**, sobre un método que igual compila y corre.

El nuestro es `@Inject(at = HEAD, cancellable)` sobre `tick`, cancelar, y delegar a
`SurvivalTicker`. Un punto de inyección que aplica o revienta en bootstrap, y el comportamiento
donde se puede leer y testear. `theSeamDoesNotPatchConstants` prohíbe `ModifyExpressionValue` y
`intValue=` en el archivo.

### `javap` antes de cada mixin — los tres, contra el jar runtime

La regla propia del proyecto, y se siguió al pie de la letra (`neoforge-21.1.250-merged.jar`):

```
FoodData.tick(net.minecraft.world.entity.player.Player)
    descriptor: (Lnet/minecraft/world/entity/player/Player;)V
FoodData.addExhaustion(float)      descriptor: (F)V
FoodData.setExhaustion(float)      descriptor: (F)V
ItemStack.getUseDuration(LivingEntity)  descriptor: (Lnet/minecraft/world/entity/LivingEntity;)I
```

Y `Player.isHurt()`, `LivingEntity.heal(F)`, `stopUsingItem()` — los tres públicos, presentes.

**`FoodData` no tiene ningún patch de NeoForge**: leída la clase entera, cero comentarios `// Neo:`.
CONFIRMADO lo que DESIGN.md §5 decía.

### Dos relojes, no uno

Vanilla tiene **un** `tickTimer` porque sus tres ramas son mutuamente excluyentes (curar, morir de
hambre, o ninguna). Las nuestras **no lo son**: un jugador puede estar a mitad del reloj de curar
y a mitad del reloj de comida en el mismo tick. `SurvivalState` son dos ints, y es un attachment
**sin codec y sin `copyOnDeath`** por la misma razón que `ContragolpeWindow`: son contadores de
cuatro segundos, y sobrevivir a un guardado sería progreso que el jugador no ganó.

**Un reloj, dos salidas.** El de comida regenera cuando hay lugar y sólo pide hambre en cero
exacto, así que el ciclo se cierra solo: la curación gasta comida, el reloj la devuelve, y las dos
cosas son mutuamente excluyentes por construcción — un tick nunca regenera y mata a la vez.

### El exhaustion se apaga en su llave, no en su consecuencia

Cancelar sólo el tick habría quitado el **efecto** (es el único lugar donde se lee el número), pero
el número seguiría siendo escrito por `Player#causeFoodExhaustion` — correr, saltar, pegar, romper
bloques — y se subiría al tope de 40 y se quedaría ahí. Cualquier mod que lea
`getExhaustionLevel()` le diría que este juego tiene un sistema de hambre **lleno y sin usar**.

`addExhaustion` es el embudo único por el que pasan todos esos escritores, así que se cancela ahí
**y se pone en cero**, que es lo que limpia un valor que un save viejo ya trae.

### `lastFoodLevel` no se escribe, y por eso está documentado

Es `private` con sólo getter, y **nadie en 1.21.1 lo lee** — verificado buscando
`getLastFoodLevel` en las fuentes del juego entero: sólo la definición. El parpadeo de la barra de
comida lo maneja la saturación, no esto. Escribirlo exigiría un accessor mixin sobre un campo sin
consumidor, que es la sección 9 de ARCHITECTURE.

### `ConfigValue.get()` lanza, no devuelve el default

Verificado en las fuentes de NeoForge: `getRaw()` hace
`Preconditions.checkState(loadedConfig != null, "Cannot get config value before config is loaded")`.
Un config SERVER está atado a un mundo, así que hay una ventana real al arranque en la que nadie lo
cargó. **`ServerConfig` pregunta `SPEC.isLoaded()` antes de leer** y devuelve los defaults: cuesta
un field read y quita una clase de crash que se reportaría como bug del mod. El TOML salió con los
cinco valores y sus rangos.

### El diagnóstico que este round necesitaba y ningún test puede hacer

`FoodData` **no se carga hasta que entra el primer jugador.** Verificado con
`jcmd GC.class_histogram` contra un server dedicado vivo y sin nadie conectado: `FoodData` y
`Player` **no estaban cargados**; `ItemStack` ya tenía 4594 instancias.

O sea que **nada del arranque iba a notar un seam caído**: el primer síntoma habría sido un crash
en la primera conexión. Por eso hay un tercer reporte de arranque, al lado de los dos que ya
existen (`[perfiles]` y `[recetas]`): carga la clase y pregunta `FoodDataSeam.isAssignableFrom`.

**Y es un marker interface, no un class literal**, a propósito: cargar `FoodData` y loguear "seam
en su lugar" sería **verdadero justo en el caso que existe para atrapar** — si el config de mixins
nunca se registró, la clase carga perfecto, no aplica nada, y la línea miente. Preguntarle a la
clase qué se convirtió es la única versión de esa línea que no puede mentir. Y **reporta sin
crashar**: un seam caído deja la comida en vanilla, que funciona.

Ese hueco también cerró la mitad que faltaba de la cadena: `theTomlNamesTheMixinConfig` afirma que
`neoforge.mods.toml` tiene el bloque `[[mixins]]` nombrando `config="${mod_id}.mixins.json"`.
**Esa línea es la que hace que los mixins del jar se apliquen**, y la ausencia no tiene ningún
síntoma — misma forma que el bug de las recetas.

### Dos bugs que salieron de escribir los tests

1. **Un guard que no podía fallar.** `theFloorStopsHealing` afirmaba `healTicks == 0` corriendo
   sólo con la comida ya bajo el piso — donde el reloj **nunca se incrementó**, así que la
   aserción era verdadera con o sin el `else { healTicks = 0; }`. Se reescribió para **cargar el
   reloj arriba del piso primero y después sacarle el piso**: ahora saboteando el reset, muere.
   *Un guard que no puede fallar no afirma nada.*
2. **Un guard que leía prosa.** `theSeamDoesNotPatchConstants` buscaba `ModifyExpressionValue` en
   el archivo — y el **javadoc del propio mixin** nombra esa anotación para explicar por qué no la
   usa. El test falló contra mi explicación de que no lo hago. Arreglo: `read()` **borra los
   comentarios** en los `.java` antes de assertar. *Un test que no distingue código de una
   explicación del código está verde hasta el día que importa.*

### Los sabotajes: 13, y los 13 mataron

Tres rondas, todas verificadas antes de dar por bueno cualquier guarda:

| Ronda | Sabotajes | Guardas que murieron |
|---|---|---|
| A (seams + config) | invertir `ci.cancel()`/delegación, borrar el `cancel()` de `addExhaustion`, sacar `FoodDataMixin` del JSON, borrar `registerConfig` | exactamente 4: `theVanillaTickIsReplacedNotAddedTo`, `exhaustionIsShutOff`, `bothMixinsAreRegistered`, `theConfigIsRegistered` |
| B (handler + adaptador + portabilidad) | borrar el gate de guardia, `heal()`→`setHealth()`, import de Minecraft en `SurvivalState`, descriptor a nombre pelado | exactamente 4: `theGuardGatesTheInterrupt`, `healingGoesThroughHeal`, `theRulesArePortable`, `liquidsAreRecognisedByAnimation` |
| C (reglas + seam) | precio de curación a 0, borrar el reset del reloj, `food > 0`→`>= 0`, barra llena que cuenta en vez de descansar, `@At("HEAD")`→`@At(CONSTANT, "intValue=18")` | 9, y los 5 sabotajes están todos accounting: el de la barra llena mataba **dos** aserciones a la vez, que es correcto — el descanso del reloj es lo que sostiene ambas |

### Tuneo de los dos números, antes del playtest (2026-10-12)

El General pidió **la curación al doble de rápida y la comida al doble de lenta**:
`healInterval` 40 → **20** (1 hp cada segundo) y `foodRegenInterval` 80 → **160** (1 punto cada ocho
segundos). No son dos tweaks sueltos — juntos **cambian de dónde sale la tensión**: una barra entera
compra veinte puntos de vida en veinte segundos y tarda 160 s en volver, así que la comida deja de
ser un reloj que acompaña y pasa a ser lo que decide si se puede volver a pelear ahora o recién
después.

**Y el cambio expuso una segunda verdad que no estaba guardada.** Los defaults viven en dos
sitios: `SurvivalTuning.DEFAULTS` (lo que corre antes de que cargue el config) y el
`defineInRange` de `ServerConfig` (lo que se escribe en el TOML y lo que **todo mundo que ya tiene
un `cortescombat-server.toml` tiene en disco**). Mover uno y no el otro habría dado un juego que
cambia según cuál de los dos mires, sin ningún test que lo dijera. ∴ existe
`theConfigDefaultsAreTheOnlyTruth`, que parsea los dos números del código y los compara contra el
record — que es la misma clase de guard que el de los encantamientos, aplicada a un número en vez
de a un archivo.

Y el TOML de desarrollo se **borró**: NeoForge **no cambia** valores que ya están escritos, sólo
agrega los faltantes, así que sin borrarlo el server de dev seguía corriendo 40/80 y toda
verificación posterior habría mentido.

1093 tests verdes.

### Lo que queda abierto

- **Playtest.** `foodRegenInterval` (160 desde el tuneo de 2026-10-12) es, según el propio diseño,
  el número más importante del proyecto, y sólo se tunea jugando. Y el seam de `FoodData` se ve
  corriendo con un jugador adentro.
- **El golpe que interrumpe comer.** Implementado como `stopUsingItem()` de una sola vez; vanilla
  rearma el click sostenido cada 4 ticks, así que en la práctica **cada golpe pierde el mordisco y
  empieza de cero** — que es la lectura correcta de "se interrumpe", pero si en playtest suena a
  que "sólo parpadea", la ventana de rechazo es una línea más acá.
- **Rebalanceo de pociones y manzana dorada** (I: 6, II: 12, daño I: 6, manzana 8) — decisión
  cerrada del diseño, ronda aparte: necesita otro seam sobre `InstantenousMobEffect`, porque en
  21.1 las pociones no son datapack. **Planificado, no empezado.**
- **La barra de comida ya no tiembla.** El temblor vanilla sale de `saturation <= 0`, y con el
  exhaustion fuera la saturación nunca baja de su inicial 5. Es coherente con "la saturación no es
  mecánica", pero es un cambio visual silencioso que conviene mirar.

1092 tests verdes.

### Nota de honestidad sobre el commit 1134a1b

**Ese commit contiene mas de lo que su mensaje dice, y es un error mio.** El mensaje describe dos
cosas -- el estallido al disparar al aire y los pesos de los encantamientos -- y el commit trae
**13 archivos**, porque corri `git add src` sin listar que habia adentro y barri todo el Paso 11
(supervivencia) que estaba sin trackear en el arbol:

- `survival/` (5 archivos: `SurvivalRules`, `SurvivalState`, `SurvivalTicker`, `SurvivalTuning`,
  `EatInterruptHandler`)
- `mixin/FoodDataMixin`, `mixin/ItemStackDrinkDurationMixin`
- `config/ServerConfig`
- `CortesCombat` (+7, el `registerConfig` del server), `ModAttachments` (+18)

**Ninguno de esos lo escribi yo en esa sesion, y no los revise.** El codigo tiene la voz y las
convenciones del proyecto y el `registerConfig` es el patron documentado, pero eso no es una
revision: es una impresion. Quien lea ese commit tiene que saber que su mensaje no alcanza para
saber que hay adentro.

**La leccion, y es la misma que ya estaba escrita con las texturas:** un `git add` a ciegas le
pone mi nombre a trabajo ajeno. La regla es **listar los archivos antes de commitear**
(`git diff --cached --name-only`), que es una linea y ya la usaba cuando el cambio era mio.

**No se reescribio el historial**: el commit esta pusheado y rehacerlo seria un force-push.
Queda anotado, y si se decide limpiarlo, se hace sabiendo que hay que forzar el remoto.

## Ronda del arcabuz — cuatro rondas, un solo error (2026-10-12)

**30 commits.** La ronda arrancó como "arreglemos el arcabuz" y terminó siendo el bug más caro del
proyecto por una razón que tardó cuatro intentos en aparecer: **el estado del arma estaba guardado en el
jugador.**

### Los tres síntomas, y eran el mismo

| lo que reportó el playtest | lo que era |
|---|---|
| *"si recargás un arcabuz y pasás a uno sin recargar, este podrá disparar como si fuera recargado"* | la **recámara** se heredaba |
| *"al recargar y cambiar... si vuelvo una SEGUNDA VEZ al arma cargada, y luego a la descargada, este se carga"* | la **recarga** se heredaba |
| *"cuando recargás el arma pero la cambiás y volvés... se ve como si estuviera descargado"* | la **mecha** se heredaba |

Los tres son **"cambiar de arma hereda el estado del otro"**, porque el `ArcabuzState` era un
attachment del **jugador** y el stack era "la verdad sobre la recámara" → **dos fuentes de verdad para
la misma pregunta**, reconciliadas a mano en tres lugares.

### Los tres parches, y por qué fallaron

1. **Reconciliar en el `resolve`.** El press corre en el **paquete**, el reset en el **tick**: el press
   puede llegar primero. Y `withChamber` solo podía **llenar**, así que un `loaded=true` viejo no se
   bajaba nunca.
2. **Reconciliar en el `tick`.** Mismo problema al revés, y el reset pisaba la recarga en vuelo.
3. **Anotar contra qué arma iba** (`ARCABUZ_GUN`, por identidad de `ItemStack`). **Empeoró las cosas**:
   la instancia del stack la reemplaza vanilla sola, así que el reset disparaba de más — el log lo
   mostró (`estado reiniciado` 2 a 4 veces por segundo) y **la recarga se moría al cambiar de arma**.

**La señal de que estaba parchando la causa equivocada no fue que los arreglos fallaran: fue que
aparecía un síntoma nuevo de la misma familia cada vez.**

### La asimetría que era el bug, y su justificación falsa

`withChamber` era asimétrico a propósito, con un comentario que lo explicaba:

```java
if (!chamberOnStack) return this;   // "el stack solo puede decir que si"
```

La justificación escrita era: *durante la combustión la recámara ya se gastó del stack, así que releer
`false` "vaciaría un arma a punto de disparar"*. **Es falso** — `light()` **ya devuelve la recámara
vacía**, porque encender la mecha **es** lo que la gasta. Durante la combustión los dos valores ya
coinciden, y la asimetría no protegía nada: **lo único que hacía era que un `true` viejo no se pudiera
limpiar nunca.** Y un valor cacheado que solo puede subir **falla hacia adelante**: no se equivoca al
azar, se equivoca siempre en el mismo sentido.

**Y el guard que exigía la asimetría lo escribí yo**, con un mensaje que la justificaba (*"si alguien lo
hace simétrico para arreglarlo, vacía el arma en cada tick de la mecha"*). Era la razón por la que la
dirección no se podía corregir sin borrarlo. **Un guard puede fijar una equivocación con la misma
firmeza con que fija un invariante.**

### El refactor: el estado se muda al arma

**Un componente `ARCABUZ` en el stack** con las tres cosas: recámara, mecha y recarga. El jugador
guarda **solo el botón**. Desaparecen: la reconciliación, la comparación de identidad, el reset, el
`shouldSnuff` y la máquina de estados `step()`.

**Un arma fuera de la mano no se tickea, así que no hay nada que heredar** — la propiedad sale de la
arquitectura y ⊘ de un chequeo.

**Y lo que lo hizo posible sin pagar el bob del modelo: el tick ABSOLUTO de fin.** Un contador obliga a
escribir el componente **cada tick**, y cada escritura reemplaza el `ItemStack` del cliente y dispara
la animación de cambio de item, que mueve el arma **60 cm**. El proyecto ya lo había pagado con la
animación de la mecha. Con `fuseEndsAt`/`reloadEndsAt` el componente se escribe **4 veces por ciclo de
disparo y nunca entre medio**, y decidir es `now >= fuseEndsAt` contra `level.getGameTime()`: una
función pura.

**Premio inesperado:** un arma guardada en un cofre **conserva su estado**, porque viaja con el item.

**Lo que se pierde, y está documentado:** una mecha cuyo tick ya pasó **dispara al primer tick que el
arma vuelve a la mano** (una demora, ⊘ una ganancia: la Firestone se gastó al encender), y una recarga
con el botón suelto se cancela sola al levantar el arma.

### Dos bugs que ⊘ eran de estado

**Mungus y el tipo que un `super()` pisa.** El playtest: *"se siente mejor pero aún da tirones raros, es
como un problema de sincronización, la física se siente correcta"*. La física **era** correcta — lo que
estaba mal era que **el cliente simulaba otra clase**. `LargeFireball(Level, LivingEntity, Vec3, int)`,
el constructor que **dispara**, hace `super(EntityType.FIREBALL, ...)`: heredar el disparo significa
heredar el tipo de vanilla. Y **el paquete de spawn lleva `getType()`, ⊘ la clase** → el cliente
construía una bola de fuego vanilla (sin gravedad, `accelerationPower` 0,1, inercia 0,95) mientras el
servidor simulaba `MungusShell`. Los tirones eran la distancia entre las dos copias. Se arregla
sobreescribiendo `getType()` (`Entity#getType` no es final; los dos únicos lugares de vanilla que leen
el campo crudo — dimensiones y un tag de *fall damage* — dan igual acá).

Y antes de eso: **la bola de fuego vanilla no vuela, se auto-acelera.** `AbstractHurtingProjectile#tick`
hace `v = (v + v̂·0.1)·0.95` arrancando de **0,1** → la velocidad se multiplica por **19** a lo largo del
vuelo, y como la gravedad dobla la dirección la auto-aceleración empuja **siempre hacia donde la curva
ya va**. **Una flecha no hace eso**: `AbstractArrow` es `v·0,99` + gravedad. Se le puso el modelo de la
flecha (`accelerationPower = 0`, inercia 0,99, velocidad de salida real), y el `accelerationPower` va en
**los dos constructores** porque el cliente entra por `(EntityType, Level)` y ese campo **no viaja en el
paquete de spawn**.

**El humo de la mecha, y el número que cerró la pregunta.** Se reportó **dos veces** como *"sale de en
medio de la pantalla"*, y las dos anclas posibles (cámara fija / matriz del item) ya habían sido
probadas y rechazadas una vez cada una. **Un solo número en el log la cerró:** `distOjo` daba **0,94
constante** (→ está sobre el arma, ⊘ en la lente), y la traslación de la matriz tenía **magnitud
constante 1,08** (= `|ITEM_POS|` 1,05, → la matriz **sí** es la del arma) pero **su Z saltaba entre
−0,92 y +0,71** — y una distancia **al frente** no puede ser negativa. La matriz está en un marco que
**rota con el jugador**, ⊘ en el de la vista, y pasarla por `inViewSpace` aplicaba esa rotación **dos
veces**. Vuelve al marco de la cámara del fogonazo, que lleva dos rondas sin una queja.

### Y la ronda de encantamientos que había antes en el mismo día

- **El orbe de la pala salía en el PRESS y ⊘ al soltar**: el `resolve` todavía llamaba a
  `launchAntimatter`, así que el click disparaba en el mismo tick y la carga nunca contaba.
- **Durabilidad del orbe: 5 → 30.** El playtest la llamó *"muy poquito"* y tenía razón por una cuenta
  que la primera versión no hizo: **cinco sobre 2031 de una pala de netherite son cuatrocientos orbes**
  — o sea, lo mismo que gratis. **Un costo que no cambia ninguna decisión no es un costo, es un
  número.**
- **Rey de las Moscas infestaba uno.** Tomaba `seen.get(0)`: el cono ya decide a quién llega, y dejar
  afuera a los otros siete que el mismo cono eligió es cobrar un disparo por lo que devuelve un golpe.
  Ahora una nube por cuerpo, con **un solo zumbido** aunque haya ocho (ocho copias del mismo archivo
  en el mismo tick ⊘ son ocho enjambres, son uno al doble de volumen).
- **El zumbido de Rey de las Moscas no sonaba NUNCA**: el `.ogg` estaba en `sounds/combat_fx/` y el
  JSON lo declaraba en `sounds/weapons/`. **Y el guard ⊘ lo veía** porque `pools()` y `filesOnDisk()`
  **tiraban la carpeta de los dos lados** (`id.lastIndexOf('/')`) y comparaban el nombre pelado, que es
  idéntico — y **la carpeta era lo único roto**. Es la segunda vez: la primera fue `sweeping_edgeV2`,
  donde lo normalizado era una mayúscula. **La pregunta es siempre la misma: ¿qué está tirando el guard
  antes de comparar?**
- **El culatazo**: el disparo empuja hacia atrás por el suelo (0,25 → ~60 cm medidos: un jugador frena a
  0,6/tick), y **Mungus ×4** (~2,5 bloques). Va **antes** de las dos ramas que hacen `return`, o no
  correría justo en los dos tiros que más lo necesitan.
- **Creativo ⊘ paga munición**, y solo creativo. El modo no abarata el **tiempo** de la recarga.

## Ronda de los dos reportes de playtest: `/kill` y los marcos de ítem (2026-10-16)

Dos bugs sin relación, los dos reportados por un playtester. El primero parecía el shader de golpe y
no lo era; el segundo dejó **inutilizables todos los marcos de ítem del mod**.

### 1. `/kill @e[type=..]` crashea el cliente — el número que satura

**El reporte decía "el shader de golpe".** El shader (los tres mixins del flash, `OverlayTextureMixin`
/ `LivingEntityOverlayMixin` / `LivingEntityRenderMixin`) está bien: se leyó entero buscando el crash
y no participa. **El culpable es un conteo de partículas sin techo.**

La cadena, verificada en las fuentes de 21.1.250:

- `LivingEntity#kill()` es una línea: `hurt(damageSources().genericKill(), Float.MAX_VALUE)`.
- `actuallyHurt` toma `float f1 = damageContainers.peek().getNewDamage()` **sin recortarlo contra la
  vida** (L1793) y dispara `onLivingDamagePost` con ese valor. Hay incluso un guard
  `f < 3.4028235E37F` para el stat de absorción — o sea que **saber que `Float.MAX_VALUE` llega hasta
  acá ya estaba escrito en el motor**.
- `OnAnyDamage.onDamage` (`LivingDamageEvent.Post`) ve `getNewDamage()` = `Float.MAX_VALUE`, no es
  `IS_PLAYER_ATTACK`, y lo manda a `HitParticles.impact`.
- `DamageParticles.countFor(Float.MAX_VALUE)` = `(int)(Float.MAX_VALUE * 0.5F)`, y un **cast
  estrechante de Java satura en `Integer.MAX_VALUE`**.
- Ese número viaja en `ClientboundLevelParticlesPacket` y `handleParticleEvent` lo convierte en
  `for (i = 0; i < count; i++) addParticle(..)`: **~2.100 millones de partículas** = OOM y crash.

**El fix es un techo en `countFor`**, no en cada llamador: es la única función que convierte daño en
un conteo, y los tres que la usan (`HitParticles` ×2 y `SlashParticles.damageIndicator`) quedan
cubiertos solos. `MAX_COUNT = 64`, deliberadamente muy por encima de cualquier golpe real (el arma más
grande del catálogo pega un dígito), así que ⊘ toca un golpe de verdad; por encima de él el jugador
que **cuenta** ya ⊘ puede leer el número exacto, que es el costo honesto de no crashear. El `!(x > 0)`
que ya estaba también atrapa `NaN`, y quedó un test que lo fija.

**La moraleja de la ronda:** un índice/reparto sin tope en un sistema de partículas ⊘ es un número
grande, es una bomba de memoria en el cliente — y el nombre del síntoma ("shader") apuntaba a otro
lado. La mitad que se pagó dos veces es que **`getNewDamage()` ⊘ está recortado a la vida**.

### 2. Los marcos de ítem no reciben el ataque — el cono ⊘ mira lo que ⊘ está vivo

**El reporte:** con un arma en mano, apuntar a un marco de ítem y clickear izquierda ⊘ hacía nada. Ni
soltar el ítem ni romper el marco.

La causa son **dos puertas que dan la misma respuesta equivocada**:

- El cono (`ConeTargeting.findTarget`) escanea **`LivingEntity` y nada más**. Un marco, una pintura,
  un bote, un minecart, un cristal del End, un nudo de correa y las partes del dragón **⊘ son
  `LivingEntity`** → "acá ⊘ hay nada".
- El escape de minado de `press` pregunta `isOnBlock(mc)`, y `mc.hitResult` es **ENTITY**, no BLOCK →
  tampoco dispara.

Así que el press caía hasta `claim = OURS` y `MinecraftAttackMixin` cancelaba `startAttack` en el
HEAD, **antes** del caso ENTITY de vanilla (`gameMode.attack` → `player.attack` → `ItemFrame#hurt`,
que es literalmente la ruta que suelta el ítem). La lógica de vanilla, leída: `hurt` con ítem
→ `dropItem(entity, false)` (suelta el objeto, el marco queda); vacío → `super.hurt` → se rompe.

**El fix:** una puerta en `press`, después del gate `isRanged`, que si `mc.hitResult` es un
`EntityHitResult` cuya entidad **⊘ es `LivingEntity`**, devuelve ⊘ (deja `claim` en `NOT_OURS`) y
vanilla atiende el click. **El cursor gana sobre el cono** para lo sin vida: el cono pregunta "¿hay un
cuerpo al que pegarle", y un marco ⊘ es un cuerpo — su interacción es un click puntual sobre una
superficie, y vanilla ya la resuelve. Una regla con forma de cono para los marcos sería inventar una
segunda versión de algo que el motor ya tiene. Va **antes** de los gates de guardia y cooldown a
propósito: atacar un marco ⊘ es un swing, así que lo dictado por el reporte ("como vanilla") es que ⊘
dependa del cooldown duro y funcione igual con el escudo arriba.

**Cubre de una sola regla** los siete tipos de entidad sin vida del juego, ⊘ sólo los marcos.

**Lo que se revisó y ⊘ era el problema:** el click **derecho** (`SpecialRightClickMixin` /
`SpecialInputHandler`) ⊘ está implicado — la especial sólo dispara cuando la interacción del mundo
**⊘** la consume, y la del marco la consume. Sólo faltaba el click izquierdo.

**Guards:** `DamageParticlesTest.hugeDamageIsCapped` (y `Float.MAX_VALUE`, `+Inf`, `1e9` todos al
techo) y `SwingInputHandlerWiringTest.aBodylessEntityIsVanillas`, un source-read que afirma las **dos**
mitades del fix: la pregunta por lo vivo **negada**, y el `return` **antes** de `claim = OURS`. **Los
dos sabotajes mataron por su razón**: quitar el `Math.min` → rojo en `hugeDamageIsCapped`; invertir el
`!(.. instanceof LivingEntity)` → rojo en el guard de wiring. **1167 tests verdes.**

## Ronda de portabilidad (2026-10-23)

**Motivo:** los usuarios piden 1.20.1 a gritos, y el mod estaba construido sobre cuatro sistemas que
ahi no existen (components, attachments, payloads, encantamientos data-driven). Decision del dueno:
refactor de portabilidad primero, port despues.

**Tres facades, cero logica movida:** `CortesCombat.rl()` (67 `fromNamespaceAndPath` en 47 archivos),
`platform/CombatState` (112 `getData`/`setData` en 18 archivos: los 21 attachments, delegacion pura,
sin computo, sin copia, sin cache) y `platform/EnchantView` (los 3 `EnchantmentHelper` del engine).
16 imports huerfanos de `ModAttachments` limpiados.

**Cuatro guards en `PortabilityGuardsTest`, los cuatro sabotaje-verificados, 1174 tests verdes.**

**Lo que costo y no fue regresion:** la migracion rompio 5 tests textuales que nombraban el mecanismo
en el call site -- los tres de `EnchantmentHooksTest` que pedian `GUARD_FREE`/`SECOND_WINDOW`/
`EnchantmentHelper.*`, el orden de `MaceFallWiringTest` y `DamageTypeDeclarationTest` que afirmaba la
fabrica vieja. Migrar la puerta y no la regla es el fix, y es el que se aplico.

**Nota de sabotaje:** el primer sabotaje del guard de estado reemplazo cinco sitios sin su import y
murio en compilacion antes de llegar al guard -- sabotaje mal disenado, no guard sordo. El bueno es
un solo call site fully-qualified, que compila y el guard nombra.
## Ronda del 2026-10-24 — los tres bugs del playtest 1.20.1, en cliente real

**El playtest en Quick Play (`--quickPlaySingleplayer`, instrumento nuevo en build.gradle con
`-Pquickplay`) encontro y cerro tres cosas:**

1. **El arcabuz revienta al disparar.** En 1.20.1 `Minecraft.getTextureAtlas(LOCATION_PARTICLES)`
   tira NPE porque el atlas de particulas no esta en `VANILLA_ATLASES`. Fix: `SlashParticle.resolveSprite`
   envuelve el lookup en try/catch y cae a `setSpriteByIndex(sprites)`.
2. **El sprite 2D del arcabuz en GUI mostraba el misket 3D.** En 1.20.1 el `BakedModelWrapper`
   delega la textura por `getParticleIcon()` (en 1.21.1 es `getTexture()`); el override del wrapper
   apuntaba a la textura del misket. Fix: override de `getParticleIcon` en `FlatIconFor`.
3. **La HUD congelada: cooldown a 100% siempre, carga que nunca aparece, especiales sin cooldown.**
   La copia v120 de `ModNetworking.syncTo` tenia **la condicion invertida**:
   `if (last.isDirty(...)) return;` en vez de `if (!last.isDirty(...)) return;`. Efecto exacto: si el
   estado CAMBIA -> no manda nada; si NO cambia -> manda siempre el mismo valor congelado del ultimo
   save. Los tres sintomas, un boolean mal puesto. Verificado en bytecode que en 1.20.1 el mapa del
   evento `ModifyBakingResult` es el mapa vivo de `getBakedTopLevelModels` (no copia), y que
   `ForgeItemModelShaper` cachea por item y se reconstruye con el reload -- por eso el wrapper del
   icono funciona.

**Verificado en cliente real** (Quick Play): `[sync] primer envio` salio, disparos, recargas,
`FoodDataMixin aplicado`, cero crash. **1186 tests verdes en 1.21.1.**

## Ronda compat automatica severa + arcabuz GUI (2026-10-27)

1. **Los mods detectados generan su propio weapon pack.** `AutoPackGenerator` (nuevo) escanea el
   registro en `ServerStartedEvent`, clasifica las armas ajenas y escribe
   `config/cortescombat/weapons/auto-<modid>.yaml` con una seccion por arquetipo. Solo se escribe
   si el archivo NO existe (es del usuario desde el primer byte), abstiene del item que un pack
   ya contesta y del que no tiene dano propio. `AutoPackYaml` arma el texto y es puro: el
   generador importa Minecraft y la JVM de tests no puede cargarlo (verificado con el
   `NoClassDefFoundError` real). En el server de prueba: `auto: 3 pack(s) generados` en la
   primera corrida y **cero** en la segunda, con los tres archivos intactos.
2. **Lanzas, alabardas y espadas largas, sin enums nuevos.** `spear` ahora mapea a
   `WeaponProfile.TRIDENT` (era el placeholder de ropera) y el clasificador por nombre cubre
   `spear/lance/pike/javelin/...`, `halberd/glaive/naginata/...` y `longsword/claymore/...`.
   La espada larga se escribe como `archetype: sword` + `reach: {distance: 4.1}` en la entrada
   generada: el alcance es consenso de escritorio, no un dato del juego.
3. **Tiering automatico por ore, en la carga y no en el dano.** `AutoProfile.OreTier` lee el
   material del id (netherite +2 ... wood -2) y `WeaponStats.of` escala la carga de las armas
   ajenas: ticks x (1 - 0.08*delta) con piso 5 y bonus + 0.15*delta con piso 0. Lo que el YAML
   declaro explicito no se toca. **El dano no se escala a proposito:** el arma ajena ya trae el
   suyo por material y el golpe lee `ATTACK_DAMAGE`.
4. **Nerfeo de la daga: -1.2 en todos los tiers.** `WeaponFamily.DAGA.attackDamage` 1.6F -> 0.4F
   es el unico numero que los siete materiales comparten; el bono de `CortesTier` se suma encima.
5. **El sprite del arcabuz en la GUI: era una llave, no un modelo.** En 1.20.1 el parche de
   Forge a `ModelBakery` archiva los modelos adicionales bajo el `ResourceLocation` **pelado**;
   `ModelResourceLocation.hashCode()` suma la variante, asi que el `getModel(MRL standalone)` del
   mixin caia en otro balde y `ModelManager` devolvia el **missing model** — el checkerboard del
   reporte. Fix: `ArcabuzModelProperties.iconModel()` por pata (MRL en 1.21.1, `getModel(RL)` en
   1.20.1) y el mixin pregunta la puerta. El wrapper del mapa se elimino en la 1.20.1: los
   overrides de la mecha resuelven despues, y sin override el wrapper dibujaba el sprite **en la
   mano**.
6. **Hueco del port que el diagnostico destapo:** `Trident=NONE(NO PELEA)` en 1.20.1 —
   `enchantable/trident` es tag de 1.21.1 y no existe alla. Cerrado con
   `instanceof TridentItem` al frente de `deriveProfile`; el log ahora dice `Trident=TRIDENT`.

**1232 tests verdes en 1.21.1** (+18). 1.20.1 compila y el server real arranca `Done (3.072s)`
con 7 packs / 650 entradas, `FoodDataMixin aplicado`, 46 recetas y 48 encantamientos, cero
`Caused by`. Playtest pendiente: sprite del arcabuz en GUI/hotbar, un arma de cada arquetipo
nuevo, la carga por tier y las dagas nerfeadas.

## 1.5.1 — config del HUD y ocultamiento por inactividad (2026-10-27)

1. **`[hud]` ahora se configura.** Tamano de la mira (`crosshairSize`, 0.5–3.0), colores de
   reposo/apuntado para la crosshair, los brackets y las dos barras (`crosshairColor`,
   `crosshairAimColor`, `bracketColor`, `chargeBarColor`, `arcaneBarColor`, en `#RRGGBB`), el
   shake del golpe (`crosshairShake`) y tres toggles por elemento (`combatCrosshair`,
   `cooldownBrackets`, `guardOrbs`) mas `chargeBar`. Un color mal escrito cae a su default con
   un fallback explicito, y el flash de un golpe nunca se tinta: ese color es informacion.
2. **Las barras se ocultan sin pelear.** `hideWhenIdle` + `hideIdleTicks` (default 160 ticks =
   8 s): sin objetivo en el cono, sin golpe recien aterrizado y sin carga en curso, los brackets,
   la barra de carga y los orbes de aguante se van. `hideCrosshairWhenIdle` decide si la mira se
   va con ellos (default no). El borde esta testeado: en el tick del limite ya esta oculto.
3. **Dos bugs que la config destapo.** (a) La pata 1.20.1 declaraba `cooldownBrackets` y
   `guardOrbs` y **ninguna capa las leia**: dos opciones sin efecto. (b) Apagar `combatCrosshair`
   dejaba la pantalla sin mira en las dos patas: la 1.21.1 reemplazaba la capa de vanilla para
   siempre y la 1.20.1 cancelaba su overlay sin preguntar el toggle. Ahora la 1.21.1 la envuelve
   (`wrapLayer`) y la 1.20.1 solo cancela con el toggle encendido -- apagado devuelve la vanilla.
4. **El tamano entra por un solo numero**: `CrosshairSprites.baseSize()` y todo lo que se mide
   desde la mira lee eso, asi que el hueco de la barra de carga sigue el tamano del arte.

**1243 tests verdes** en 1.21.1 (+11). 1.20.1 compila y el server real arranca `Done (4.077s)`
con 7 packs / 650 entradas, `Trident=TRIDENT` y el mixin de comida aplicado, cero `Caused by`.

## Descripciones de encantamiento reescritas, Peso Pluma y el exportador (2026-10-27)

1. **Las descripciones son una tabla.** `data/cortescombat/enchantment_descriptions.yaml` (48
   entradas, es/en, UTF-8 con acentos) es ahora el único lugar donde se escribe una descripción;
   el provider la recorre al generar los idiomas y `EnchantmentDescriptionsTest` exige las dos
   lenguas para los 48 ids. Agregar o corregir una descripción ya no toca Java.
2. **Texto reescrito entero**: cada línea dice el disparador (matar, bloquear, cargado, minar…),
   el efecto y la escala por nivel con los números reales de `CombatEnchantRules` /
   `GoldEnchantRules`. Las anteriores eran tan poéticas que no se entendía qué hacía el
   encantamiento.
3. **Peso Pluma daba velocidad de ataque negativa** (−10 % por nivel). Ahora la da: +0,1 por
   nivel, hasta +0,3.
4. **El exportador de armas base crasheaba en una instalación nueva**: corría en el constructor
   del mod, antes de que los ítems existieran (`unbound value: cortescombat:stone_ropera`). Ahora
   corre en `ServerStartedEvent` y recarga la tienda si escribe el archivo. En la pata 1.20.1 no
   se llamaba nunca: el log de la primera corrida lo confirma (`armas base exportadas … (primera
   ejecución)`, de 7 a 8 packs).

**1257 tests verdes**, datagen de las dos patas con las 48 descripciones acentuadas, jars `1.5.1`
reconstruidos (la 1.20.1 con su refmap) y server real `Done (3.979s)` con el mixin aplicado.

## Auditoría de rendimiento y fugas (2026-10-27)

Cinco hallazgos, todos invisibles desde el juego, todos arreglados:

1. **Tres `clear()` huérfanas** (`CameraShake`, `ReactorShake`, `RemotePoseStates`): existían y
   nadie las llamaba. Los impulsos de temblor vencen contra `gameTime`, que un mundo nuevo vuelve
   a cero — la cámara temblaba al entrar a un mundo sin que nada explotara. Los relojes de poses
   remotas quedaban huérfanos al salir del mundo, con ids de entidad reusadas. Ahora
   `ClientWorldCleanup` los tira en `LevelEvent.Unload`, en las dos patas.
2. **Trazas de playtest encendidas siempre sobre el camino del combate**: `[guardia]` por golpe
   bloqueado, `[curar]` por evento de curación, `[pala]`, `[carga]`, `[frenzy]` y las dos de
   render. Nuevo `debug` en `ServerConfig` (default `false`, las dos patas) y `ClientConfig.DEBUG`
   en los mixins: los nueve call sites preguntan antes de loguear.
3. **`WeaponStats.of` dos veces por frame** en el layer de los brackets → una, reusada.
4. **`WeaponPackStore.resolve` alocaba un `String` por consulta** → cache por item (`ITEM_IDS`).
5. **El cono gastaba el 92 % en trigonometría repetida** (medido: 27,8 ns por candidato, 25,5 de
   `Math.tan`) y además alocaba un `Vec3` por candidato con `getEyePosition`/`getLookAngle`.
   Ahora `ConeMath.prepare` muele las tangentes una vez por barrido y los cuatro barridos
   (servidor ×3 y cliente) sacan ojo/vista del loop. **Bit a bit el mismo resultado**, afirmado
   sobre 8640 casos en `ConeMathPreparedTest`.

Verificado y sin tocar: `RemotePoseStates` borra por stop-tracking, `DelayedSounds` vacía por
tick, `BodyPoseDispatcher` reconstruye por tick, los caches (`TAG_CACHE`, `WARNED`, `CREATED`,
`/cc debug`) están acotados, y `CombatAim` ya estaba throttleado. Queda anotado como deuda el
pase doble de `VertexBounds` (sólo mientras un cuerpo está herido), que pide cliente abierto.

**1252 tests verdes** (+6), 1.20.1 compila, server real `Done (3.899s)`, `Trident=TRIDENT`, cero
`[guardia]` en el log.

## Ronda del crash de caps en VIVO — release 1.5.2 (2026-11-01)

**Dos servidores de terceros cayeron** con `IllegalStateException: cortescombat:state missing on
ServerPlayer` y un jugador **VIVO** (sin `removed=`): uno con Forge 47.4.20 + neruina (que lo
atrapo y pateo al jugador) y otro con Forge 47.4.28 sin neruina (crash real, `Stopping server`),
justo despues de un teletransporte entre dimensiones custom.

**La causa no era un bug nuestro, sino el modelo de capabilities de Forge 1.20.1** (verificado
contra las fuentes 47.4.28): `Entity#setRemoved` invalida las caps y solo `Entity#revive()` las
restaura, y los teletransportes de dimension custom que mueven al jugador a mano no lo llaman --
`invalidateCaps()` es publico y el javadoc de `reviveCaps` documenta el hueco. Our `SurvivalTicker`
(via `FoodDataMixin`, corre por tick) era el PRIMER lector: el que convierte un estado raro en
una excepcion por tick. En 1.21.1 la clase no existe (los attachments viven en el objeto).

**El fix:** `CombatState.bag` (pata v120) lee la capability con `orElse(null)` y cae a `DEAD_BAG`
-- defaults y escrituras al limbo, como un cadaver -- con un aviso **una sola vez**
(`WARNED_MISSING.compareAndSet`). Cero cambios en la facade ni en los 42 accesores.

**El guard (`CapFallbackWiringTest`, 5):** la capacidad no se puede cargar en la JVM de tests, asi
que el guard mira **la forma de la fuente**: sin `orElseThrow`, **dos** salidas a `DEAD_BAG`, el
aviso con latch, `getCapability(STATE)` **una sola vez** en todo el arbol v120, y la pata 1.21.1
sin dead bag. **3 sabotajes, 3 muertes por su razon** (`orElseThrow`, `WARNED_MISSING.get()`,
`return bag`).

**Y el hallazgo que nadie buscaba: un guard que Gradle puede saltarse NO es un guard.** Los guards
leen el codigo como TEXTO y Gradle no lo sabe: con la rama saboteada, `:1.21.1:test` dio
`UP-TO-DATE` y **no ejecuto nada** -- build verde con el fix revertido. Fix en `build.gradle`: los
arboles que los guards leen son **inputs** del task `test`, asi que cualquier cambio de fuente
re-corre la suite. Esto tapa de una vez el mismo punto ciego de los ~15 guards de fuente.

**Y dos trampas del shell en `build.sh`, misma familia:** `unzip -l | grep -q` bajo `pipefail`
mata a `unzip` con SIGPIPE y hacia abortar un jar **PERFECTO** con "no trae el refmap"; y el
primer glob (`*-all.jar`) no existe en la pata 1.21.1, asi que `set -e` mataba el script **antes**
del fallback. Los dos: `grep -c` y `|| true`. *Un guard que bloquea lo sano entrena a la gente a
saltearlo.*

**El release 1.5.2** verificado **sobre el jar**: refmap con 22 mixins mapeados, `mods.toml` con
`version="1.5.2"` y `Cort\xc3\xa9s` en UTF-8, y la clase `CombatState` del jar sin `orElseThrow`.
**1263 tests verdes**, server 1.20.1 real `Done (4.111s)` con el mixin aplicado, 8 packs, 46
recetas, 48 encantamientos y un solo ERROR (el loot table de `simplyswords`, ajeno). Cliente y
server con el **mismo jar**, comprobado por SHA-256.

## 1.6.0 — la tecla de usar, los tags comunes y el boton sostenido (2026-11-04)

**Cuatro bugs y una mejora, y el primero era el que dejaba el mod roto para quien no usa el boton
derecho para "usar".**

### El binding y no el raton

La guardia, la especial y el flag de "boton sostenido" escuchaban `MOUSE_BUTTON_RIGHT` a mano,
mientras vanilla mueve el item con `options.keyUse`. Un jugador que rebindea "usar" quedaba con la
**animacion de escudo sin bloqueo** (la tecla real arrancaba el uso de vanilla, la guardia nunca
subia) y un arcabuz que **solo cargaba mirando un bloque** con el sonido de recarga en bucle.

- `UseInput` pregunta `matchesMouse`, `matches(keysym, scancode)` e `isDown()`, y confirma el
  estado fisico contra GLFW (el release se pierde al perder foco).
- `GuardInputHandler` y `SpecialInputHandler` ganaron `onKey` y perdieron el boton derecho, en las
  dos patas.
- **Un press es UNA especial.** Leido en `Minecraft#handleKeybinds`: sostener `keyUse` repite
  `startUseItem` cada 4 ticks, y el mixin de `useItemOn`/`interact` disparaba la especial cinco
  veces por segundo. Ese era el "spam de sonidos". `firedThisHold` lo hace edge-triggered.

### "Solo la mitad de Simply Swords" era un tag

Ese mod declara sus **167 armas en `#c:swords`**, no en `#minecraft:swords`, y el clasificador
solo preguntaba los tags de vanilla. Ahora `WeaponStats` pregunta `c:swords`, `forge:swords`,
`c:tools/spear`, `forge:tools/tridents`, `c:tools/mace` y `c:tools/melee_weapon` (este ultimo
**ultimo** y con el mapa en `LinkedHashMap`: el tag ancho incluye hachas y espadas juntas).
`AutoProfile` sumo `sai`, `chakram` y `twinblade`, y `archetypeFromStats` clasifica por atributos
lo que no dice su nombre, con `isToolLike` vetando herramientas.

### El generador se abstenia de su propia salida

El marcador `# generator: 2` hace que una partida vieja reciba las reglas nuevas (con respaldo
`.bak`). Al verificarlo: `auto-magistuarmory` de ~170 entradas a **1**. La abstencion por cobertura
consultaba el store con el auto archivo viejo cargado. `resolveForGeneration` filtra los
`auto-*.yaml`; los packs de persona y el builtin siguen mandando. Resultado en el server: **8
packs / 787 entradas** (205 / 94 / 372 generadas).

### El boton sostenido

`attackHeld` + reintento del `press` entero cada 2 ticks mientras el boton siga abajo, con
colchon de 4 ticks sin bloque para no cortar la mineria en el hueco entre bloques. `HudPulse`
hace latir los corchetes (1.0x-1.9x) mientras se espera, y la espera cuenta como actividad para
`HudIdle`.

**1280 tests verdes**, `:1.20.1` compila limpio, server real `Done (3.9s)` con `Trident=TRIDENT`,
`FoodDataMixin aplicado` y cero `Caused by`. Jars `1.6.0` en `dist/`, mismo SHA-256 entre build,
server y `.minecraft`.

## 1.6.0 (bis) - el tope de dano y la penetracion de armadura del martillo (2026-11-05)

**Dos numeros que el administrador controla, y los dos sobre el martillo.**

### El tope de dano

`warhammerDamageCap` (default **0 = sin tope**, que es el comportamiento de siempre). El tope se
aplica al **dano crudo del golpe, antes de la armadura**: un golpe topado que ademas come armadura
queda por debajo del tope.

**El tope vive en la formula, no en el motor.** `DamageResolver.resolve` recibe el
`WarhammerTuning` y recorta ahi, asi que el **tooltip imprime el numero topado**: un martillo con
tope de 5 que dice "45 de dano" seria el bug exacto que la clase del tooltip existe para evitar
(un numero que el jugador lee y el juego no produce). Y el tope es **del martillo, no del juego**:
una espada con el mismo tope hypothetical sigue dando lo que siempre dio.

### La penetracion de armadura

`warhammerArmourPenetration` (default **100 = la armadura no participa**, que es lo de siempre).
El default de 100 es el que mantiene **el camino de hoy intacto**: el tipo de dano
`warhammer_ignored_armour`, que esta en `bypasses_armor`.

Con una penetracion parcial hacen falta **dos cosas**, y por eso hay un **tercer tipo de dano**
(`warhammer_partial`):

- **La etiqueta es binaria.** `bypasses_armor` no sabe decir "la mitad": o la armadura no
  participa o participa entera. Asi que la penetracion parcial usa **otra fuente**, que no ignora
  la armadura, y la armadura del objetivo **se baja por fraccion durante el golpe** --
  `ArmourPierce`, el mismo mecanismo (atributo transitorio, se saca en el `finally`) que usan
  Contragolpe y Estocada Perforante. La cuenta de la armadura la sigue haciendo vanilla.
- **El escudo sigue salvo.** El tipo nuevo esta en `bypasses_shield`, asi que el golpe cargado
  del martillo sigue atravesando un escudo levantado y sigue vaciando la guardia, como siempre.
  Un numero de configuracion que cambiara el escudo seria cambiar el arma entera.

**La lectura del impacto se corrigio con esto.** El `DamageSplit` se corria **despues** del
`finally` que saca los modificadores, asi que leia la armadura **entera** y decia que la armadura
comio mas de lo que comio. Ahora recibe la armadura que el golpe realmente encontro.

### Lo que quedo anotado

- **El cliente 1.20.1 recibe la config del server por el mensaje de la ronda siguiente.** En este
  momento de la historia el cliente usaba su propia copia: NeoForge 1.21.1 sincroniza la config
  del server al cliente (ConfigSync -> ConfigFilePayload -> ConfigTracker.acceptSyncedConfig,
  verificado en el jar), pero Forge 1.20.1 no tiene esa feature. La ronda de abajo lo resuelve
  con un mensaje propio, en las dos patas.

- **`/cc stats` muestra los dos numeros** cuando el arma en mano es del perfil del martillo: es
  el comando del server, asi que lee la config que el server esta usando.

**1298 tests verdes** (+18: `WarhammerTuningTest` 5, `DamageResolverTest` 4, `WarhammerWiringTest`
7, `WeaponTooltipTest` 1, `DamageTypeDeclarationTest` 1), `:1.20.1` compila limpio, server real
`Done (3.198s)` con la config nueva puesta (tope 5, penetracion 50) y **cero `Caused by`**.
Jars `1.6.0` reconstruidos en `dist/`, server y `.minecraft` con el **mismo SHA-256**.

## 1.6.0 (bis 2) - la config del server, sincronizada con el cliente (2026-11-05)

**El bug de fondo: en 1.20.1 el cliente tiene SU PROPIA config del server.**

### El diagnostico

Forge 1.20.1 **carga el spec de SERVER tambien en el cliente**, desde `config/`: el cliente tiene
`%APPDATA%/.minecraft/config/cortescombat-server.toml` con las mismas llaves que el del server
(`world/serverconfig/...`). **Dos copias de un numero que deberia tener un solo dueno**, y nada
las mantiene juntas.

Y el cliente **no solo la leia: la usaba**. Los gates de input (`GuardInputHandler`,
`SpecialInputHandler`, `SwingInputHandler`) leian `combatRework`, y el tooltip leia los numeros
del martillo. Con el server en `combatRework = false` y el cliente en `true`, el cliente mandaba
swings que el server ignoraba; con un tope puesto en el server, el tooltip prometia un dano que
el golpe no hacia. **Dos bugs de la misma familia: dos copias de un numero.**

(NeoForge 1.21.1 ya lo resuelve con su `ConfigSync`; Forge 1.20.1 no tiene esa feature.)

### La solucion: un mensaje y una puerta

- **`net/ServerSettings`**: cuatro valores (`combatRework`, `particles`, tope y penetracion) y
  **el orden en que viajan, escrito en un solo archivo** -- las dos patas leen de aca, asi que no
  hay dos opiniones sobre en que campo va primero.
- **`net/ServerSettingsPayload`**: gemelo por pata (1.21.1 `CustomPacketPayload` + `StreamCodec`;
  1.20.1 un record con `encode`/`decode` a mano).
- **`client/SyncedSettings`**: **la puerta**. Una regla y una: *si el server me mando el valor,
  ese; si no, mi copia local*. El fallback es lo que el cliente hacia siempre, asi que entrar a
  un mundo antes de que llegue el mensaje no cambia nada.
- **El envio**: `PlayerLoggedInEvent` -> `CombatPackets.sendToPlayer`. Una vez al entrar alcanza:
  la config del server no cambia sin reiniciar el server.
- **La limpieza**: `ClientWorldCleanup` -> `SyncedSettings.clear()` (si no, el inventario creativo
  mostraria el numero del ultimo server).

**Los cinco lectores client-side ahora preguntan la puerta** y ninguno dice `ServerConfig.`:
un guard lo verifica sobre el texto del paquete `client`.

### Compatibilidad con un cliente viejo

- **1.20.1**: un id de mensaje desconocido **se loguea y se tira, no desconecta** (verificado en
  el fuente de Forge 47.4.28, `IndexedMessageCodec#consume`). Por eso el mensaje va **al final**
  de la lista del canal.
- **1.21.1**: el payload se registra como **opcional** (`registrar.optional()`), que es lo mismo:
  un cliente con un jar anterior lo ignora y sigue jugando con su copia.

### Verificacion

**1309 tests verdes** (+11: `ServerSettingsTest` 3, `ServerSettingsWiringTest` 8), las dos patas
compilan, y el **server 1.20.1 real arranca limpio** con el mensaje registrado (`Done (3.040s)`,
cero `Caused by`).

**El cierre en cliente quedo pendiente por el entorno**: el cliente de dev no puede autenticarse
sin salida a internet (`Failed to request yggdrasil public key ... Connect timed out`) y el
`runClient` muere antes de cargar un mundo. Para cerrarlo: `debug = true` en la config del
cliente y entrar a un mundo; en el log aparece `[config] server: tope=... penetracion=...%`, que
es la prueba de que el mensaje **llego**.

## 1.6.0 (bis 3) - la revision del codigo nuevo (2026-11-05)

**El pedido: "revisa el codigo nuevo, sobre todo la 1.20.1 que es mas inestable". La revision
encontro UN bug de caida de conexion, y no estaba en la 1.20.1.**

### El bug: `optional()` devuelve una COPIA, y el codigo la tiraba

En 1.21.1 el mensaje de la config del server se registraba asi:

```java
registrar.optional();
registrar.playToClient(ServerSettingsPayload.TYPE, ...);
```

**Verificado en el fuente de NeoForge 21.1.250**: `PayloadRegistrar#optional()` **clona** el
registrar con la bandera puesta y **devuelve el clon**. La llamada sin usar el retorno deja la
copia en el aire, y el payload queda **OBLIGATORIO**: el handshake de NeoForge **cae la conexion**
de un cliente con un jar anterior, en vez de ignorarlo como queria el comentario al lado.

**Fix**: el registro va por el clon (`PayloadRegistrar optional = registrar.optional();`), en una
variable aparte para que un mensaje futuro no sea opcional sin que nadie lo pida.

### El guard que no moria

El guard viejo afirmaba que `registrar.optional()` aparecia **antes** del `playToClient` en el
texto -- y el codigo roto pasaba. **Miraba el TEXTO y el texto estaba bien; lo que estaba mal
era que registro se usaba.** El guard nuevo exige que la variable que recibe el clon sea la que
registra el payload. Saboteado y verificado: `1310 tests completed, 1 failed`.

### La pata de 1.20.1 no necesita (ni puede) marcar nada

Forge 1.20.1 no tiene `optional()`: su canal es un `SimpleChannel`, donde un id desconocido **se
loguea y se tira** (verificado en `IndexedMessageCodec#consume` del fuente de Forge 47.4.28).
Un guard nuevo afirma que la pata de 1.20.1 no llama a `optional()`, para que nadie copie la
llamada de NeoForge ahi.

### El tipo de dano nuevo, verificado en el server real

`cortescombat:warhammer_partial` (el golpe cargado del martillo con penetracion parcial) nunca
se habia ejecutado. Verificado con `/forge tags` del server de Forge 1.20.1, cuyo subcomando
`query` valida el elemento contra el registro:

```
minecraft:damage_type : cortescombat:warhammer_partial
- minecraft:bypasses_shield
- minecraft:is_player_attack
```

El tipo **existe** en el registro de 1.20.1, atraviesa el escudo como el de siempre y **no**
ignora la armadura (que es lo que permite la penetracion parcial). El camino que faltaba
ejecutar ya no puede reventar.

### Estado

**1310 tests verdes** (+1: el guard de la forma del registro), las dos patas compilan, jars
`1.6.0` reconstruidos (el de 1.20.1 queda **byte a byte igual** -- el fix es de la pata de
1.21.1 -- y el de 1.21.1 cambia).

## 1.6.0 (bis 4) - HUD mas transparente, con fade y mas presente recargando (2026-11-05)

**Tres pedidos del dueno, sobre la mira y las barras de cooldown.**

### 1. Fade suave cuando se ocultan

El HUD **se apagaba de golpe**: un elemento que desaparece de un frame al otro se lee como un
fallo de dibujo. Ahora la visibilidad es **un alpha (0 a 1)**, no un booleano, y el HUD se
desvanece en **320 ms** al irse y vuelve en **150 ms** -- volver es mas corto porque es
urgencia: el jugador vuelve a pelear y la informacion tiene que estar ahi cuando la mira.

El fade se calcula **por reloj y no por frame**, y las tres capas (mira, brackets, orbes)
multiplican su alpha por **el mismo numero**: con tres multiplicadores distintos, un HUD que
se desvanece son tres widgets que se desvanecen distinto.

### 2. El HUD no reaparece por golpear ni por picar un bloque

La actividad del reloj de inactividad cambio: **el golpe y el boton sostenido ya no cuentan**.
Cuenta la **intencion de pelear**: un objetivo en el cono o una carga en curso.

El latido de los corchetes mientras se espera la puerta **no se toco**: latir no es volver.

### 3. Mas transparente en reposo, mas presente recargando

| | Antes | Ahora | Recargando |
|---|---|---|---|
| Mira | 0,85 | **0,62** | -- |
| Barra | 0,55 | **0,42** | 73 -> **113**/255 |
| Corchetes | 0,30 | **0,22** | 56 -> **87**/255 |

Mientras el arma se recarga el widget **sube de presencia** (hasta x1,55, proporcional a lo que
falta de cooldown) y **se aclara un poco** hacia el blanco (14 % como maximo): el color sigue
siendo el que eligio el jugador, solo un rato mas brillante.

### Estado

**1324 tests verdes** (+14), las dos patas compilan, server 1.20.1 real `Done (3.287s)` con
cero `Caused by`, jars reconstruidos y desplegados.

## 1.6.0 (release) - publicada en GitHub (2026-11-05)

**La release publica:** https://github.com/CerebroCanibalus/cortes-combat/releases/tag/v1.6.0

**Artefactos** (verificados SOBRE EL JAR, no sobre el codigo):

| Archivo | Bytes | SHA-256 (16) |
|---|---|---|
| `cortescombat-1.6.0-1.20.1.jar` | 4.201.707 | `42CAB053706AA4E6` |
| `cortescombat-1.6.0-1.21.1.jar` | 4.176.675 | `D645CCC8BAC2EBDB` |

- Build **limpio** de las dos patas (el aviso de la ronda del release 1.5.1: un build
  incremental arrastra un residuo y el jar sale verde y roto).
- `META-INF/mods.toml` en la pata de 1.20.1: `modId="cortescombat"`, `version="1.6.0"`,
  `loaderVersion="[47,)"`, `forge [47,)`, `minecraft [1.20.1]`.
- `META-INF/neoforge.mods.toml` en la de 1.21.1: `version="1.6.0"`, `neoforge [21.1.250,)`,
  `minecraft [1.21.1]`.
- **El `displayName` esta en UTF-8 de verdad**: los bytes crudos son `C3 A9` (la `e` con
  acento). La consola lo muestra como `Cort?s` y el archivo esta bien -- verificado por byte.
- **Refmap presente** en el jar de 1.20.1 (10.386 bytes). Es la comprobacion que el
  `build.sh` hace antes de publicar, y la que una vez evito un jar verde y muerto.
- **Cero clases de test** en los dos jars.
- El mismo hash en los tres lugares: build, `dist/` y la carpeta de mods del cliente.

**La nota de release para el jugador** esta en `docs/release-notes-1.6.0.md` y es el cuerpo de
la release de GitHub. **En ingles**, como las notas de la v1.5.1 y como las dos paginas de
plataforma (que son inglesas); el `CHANGELOG.md` sigue siendo la historia interna, en espanol.
Sin jerga interna: ni clases, ni rondas, ni nombres de metodo.

**Y los bloques de changelog para pegar** en `docs/modrinth-page.md` y
`docs/curseforge-page.md`, en ingles como el resto de esas dos paginas.

**Lo que NO se toco**: `main` sigue 51 commits atras (la decision de si `main` recibe la rama
`port/1.20.1` sigue abierta). El precedente manda: el tag v1.5.1 tambien salio de
`port/1.20.1`.

## Ronda del crash del server dedicado - un `instanceof` contra una clase de cliente (2026-11-06)

**El reporte:** un server dedicado de 1.21.1 se caia con el primer jugador que se conectaba.
El log traia la excepcion y el frame:

```
Attempted to load class net/minecraft/client/player/LocalPlayer for invalid dist DEDICATED_SERVER
    at com.cortes.combat.attack.CombatTicker.onStopTracking(CombatTicker.java:92)
Encountered an unexpected exception  ->  Stopping server
```

### La causa

`CombatTicker` esta registrado en el **game bus**, que corre en los dos lados, y su handler
`onStopTracking` comparaba contra `LocalPlayer`:

```java
if (event.getEntity() instanceof net.minecraft.client.player.LocalPlayer) { ... }
```

En un server dedicado cargar esa clase es un error: NeoForge lo convierte en
`RuntimeException` y tumba el tick del jugador; el watchdog termina matando el server.

**Y el evento no llegaba nunca al cliente.** Verificado sobre las fuentes de las dos patas:
`PlayerEvent.StopTracking` lo postea el **server** y el unico que lo dispara es
`ServerEntity.removePairing` (NeoForge 21.1.250: `EventHooks.onStopEntityTracking`; Forge
47.4.28: el parche de `ServerEntity`). O sea que la comparacion se evaluaba siempre en el
servidor, y el reloj de poses que el handler pretendia limpiar jamas se limpio desde el cliente.

**Por que el build verde no lo vio:** el evento necesita un cliente conectado, y el server de
pruebas nunca tuvo uno.

### El arreglo

- `CombatTicker` (las dos patas) pierde el handler: era codigo muerto en el cliente y una mina en
  el servidor.
- La limpieza se mudo a `client/RemotePoseCleanup`, con `EntityLeaveLevelEvent`, que **las dos
  patas** postean desde el `ClientLevel` cuando el cliente deja de trackear una entidad. Es un
  archivo **compartido** (el rename traduce el nombre del evento y la API es la misma) y se
  registra **solo en el cliente**.

### La reproduccion, en un server dedicado de verdad

Una sonda temporal (no commiteada) posteo el evento exacto desde el tick del server, con un
`FakePlayer`, en el `runServer` de la pata 1.21.1:

| Codigo | Resultado |
|---|---|
| con el handler defectuoso | el crash **exacto** del reporte, y `Stopping server` |
| con el arreglo | `[probe] StopTracking posteado y sobrevivido`, el server sigue de pie |

### El guard (4)

`ServerSideSafetyGuardTest` afirma que **ninguna clase que el server registra puede nombrar una
clase de cliente** (la lista se camina del punto de entrada de cada pata, no esta escrita a
mano), que los dos `CombatTicker` no nombran ni `LocalPlayer` ni `StopTracking`, que la limpieza
nueva esta cableada en las dos patas, y que los handlers `playToServer` de `ModNetworking` -- que
corren en el servidor aunque no esten en el game bus -- tampoco.

**Sabotaje verificado (3 de 3):** un `LocalPlayer` de vuelta en el `CombatTicker` mata 2 guards;
desregistrar la limpieza mata el tercero; un `LocalPlayer` en `handleSwing` mata el cuarto.

**La trampa de la ronda:** el `git checkout` de los sabotajes **volvio el arreglo atras**, porque
todavia no estaba commiteado, y el guard "pasaba" con el codigo roto. Commit primero, sabotaje
despues.

### Y el cambio de ramas

- `port/1.20.1` -> `main`: **fast-forward limpio** (52 commits). `main` estaba atras desde la
  ronda de portabilidad, y los tags v1.5.1 y v1.6.0 salieron de `port/1.20.1`.
- **`dev` nace de `main`** para los cambios experimentales.

### Estado

**1328 tests verdes** (+4), las dos patas compilan, `javap` de los dos `CombatTicker.class` da
`LocalPlayer=0 StopTracking=0 RemotePoseStates=0`, server 1.20.1 real `Done (3.675s)` con cero
`Caused by`, server 1.21.1 dev `Done (1.380s)` con el evento que antes lo mataba sobrevivido, y
los jars redesplegados con el mismo hash en los cinco lugares.

## Release 1.6.1 - HOTFIX (2026-11-06)

**Publicada:** https://github.com/CerebroCanibalus/cortes-combat/releases/tag/v1.6.1
(tag `v1.6.1`, rama `main`).

**Un hotfix de verdad:** el contenido de la 1.6.0 entra entero y lo unico que cambia es el crash
del server dedicado de la ronda anterior.

| Archivo | SHA-256 (16) |
|---|---|
| `cortescombat-1.6.1-1.20.1.jar` | `C78FF6EDFF95825E` |
| `cortescombat-1.6.1-1.21.1.jar` | `2C25F645EA85B8C5` |

- Build **limpio** de las dos patas, `mods.toml` con `version="1.6.1"` en las dos, `displayName`
  en UTF-8 real (`C3 A9`), refmap presente en el jar de 1.20.1, **cero clases de test** adentro.
- `javap` del `CombatTicker.class` **del jar**: `LocalPlayer=0 StopTracking=0`.
- **1328 tests verdes**; server 1.20.1 real `Done (3.624s)` con cero `Caused by`.

**La trampa de la ronda:** el cliente quedo con **las dos versiones** (1.6.0 y 1.6.1) en
`%APPDATA%/.minecraft/mods`, que es un "Duplicate mod" y no deja arrancar el juego. El `build.sh`
limpia la carpeta de mods del server y no conoce la del cliente: esa se limpia a mano, siempre.

**Las ramas:** `main` es la de los releases, `dev` la de los cambios experimentales. Las tres
(`main`, `dev`, `port/1.20.1`) quedaron en el mismo commit.
## Ronda del mismatch de canales - la conexion que se caia (2026-11-18)

**El sintoma:** un cliente con un jar anterior se caia al entrar con la pantalla de NeoForge
"This channel is missing on the client side, but required on the server!" (`cortescombat:balance_request`).

**La causa (verificada en el fuente de NeoForge 21.1.250, no de memoria):** `BalanceRequestPayload`
era el unico payload registrado en el registrar **sin** el clon de `optional()`. `optional()`
devuelve una **copia** del registrar, asi que registrar por el registrar original deja el payload
**OBLIGATORIO**, y el handshake **exige** los canales no opcionales
(`NetworkComponentNegotiator#negotiate` -> `success=false`). El comentario del codigo razonaba al
reves: "un cliente viejo que no lo conoce no lo manda nunca" es verdad, pero el handshake razona
sobre lo que esta **registrado** en cada lado, no sobre lo que se mando.

**El arreglo, dos partes:**

1. El pedido del balance se registra por un clon de `optional()` (como todos los payloads nuevos).
2. El cliente **pregunta el canal** antes de mandar (`ICommonPacketListener#hasChannel`) y, si no
   esta, no marca el item pendiente. Opcional no basta solo: mandar por un canal no negociado
   lanza `UnsupportedOperationException` (`checkPacket`), asi que un cliente nuevo contra un
   server viejo se revienta al pedir el tooltip.

En 1.20.1 (Forge) no hay negociacion de canales: un id desconocido se loguea y se tira
(`IndexedMessageCodec#consume`), asi que ahi la pregunta responde "si".

**La regla que queda:** todo payload nuevo es opcional **en las dos direcciones**, y el que manda
un payload opcional pregunta el canal antes de mandarlo. El guard vive en
`src/test/java/com/cortes/combat/net/PayloadNegotiationTest.java` y mira el codigo sin comentarios.

**Ademas:** `mod_version` sube a **1.7.0**. Dos builds distintos con el MISMO numero de version
son indistinguibles para el jugador, y eso fue justo lo que hizo perder la ronda: los dos
lados "tenian la misma version" y no eran el mismo jar.

**Estado:** 1437 tests verdes (+4), las dos patas compilan, server 1.20.1 real `Done (3.786s)` con
cero `Caused by`, y verificado **sobre el jar**: en `Cortes-combat-1.7.0-1.21.1.jar` el
`playToServer` del pedido va por el clon y `BalanceAsk` llama `hasChannel` antes de `markPending`
y de `sendToServer`.
## Ronda de los guanteletes - el arma 32 (2026-11-19)

**Lo que se pidio:** 5 metales y un tier del Guardian (material nuevo que el Guardian suelta),
guanteletes que apilan de a dos y cuya receta rinde dos, duales, sin carga, autogolpe en las dos
manos, los dos clicks haciendo autogolpe y turnandose entre las dos manos, y una combo de cuatro
golpes cuyo cuarto pega el doble, con critico, lentitud, debilidad y derribo.

**Lo que hay:**

- Perfil y familia `GUANTES` con seis tiers (cobre, hierro, oro, diamante, netherite y
  **warden**), grid de tres piezas sin palo, y un material nuevo: el **nucleo del Guardian**, que
  el Guardian suelta con un 35% de chance.
- **El turno de las manos es del servidor**: main, off, main, off. Un estado propio (attachment)
  con dos relojes: los golpes que pegaron y los swings que se tiraron.
- **Un cooldown para el par** (el de la main). Con un cooldown por mano, el turno daria un golpe
  cada tres ticks en vez de cada seis.
- **El remate**: el doble del dano ya resuelto, el efecto del critico de vanilla, lentitud y
  debilidad de cuatro segundos, y el derribo (un empujon fuerte, sin estado nuevo).
- Los dos clicks hacen golpe: el izquierdo deja de ser el camino de la offhand y el derecho
  pasa a ser el golpe, porque los guanteletes no tienen especial.

**Las tres trampas (verificadas en las fuentes de 21.1.250 y de 47.4.28):**

1. **Un item con durabilidad no puede apilar de a dos**, y `TieredItem` (el padre de
   `SwordItem`) escribe la durabilidad en las propiedades: un SwordItem SIEMPRE apila de a uno.
   Los guanteletes son su propia clase (`GloveItem`), no una espada.
2. **Un item que apila de a dos no se puede encantar** (la regla de vanilla es "stack de uno con
   durability"). Los guanteletes la sobreescriben, asi que los encantamientos del mod les
   funcionan; los de vanilla que dependan de la dursbilidad no, porque no se gastan.
3. **La tabla del material del Guardian**: su loot table vanilla suelta un catalizador de sculk,
   asi que el nucleo se agrega con un evento y no con una loot table propia.

**Estado:** 1455 tests verdes (+18), las dos patas compilan, server 1.20.1 real `Done (3.409s)`
con cero `Caused by`, y verificado **sobre el jar**: `GloveItem`, `GloveCombo`, `Gloves`,
`WardenCoreDrops` y `GloveRecipes` estan dentro del jar de 1.21.1, con las seis texturas de los
guanteletes y la del nucleo.

**Falta:** el playtest del par en las dos manos y el render propio del guante.
## Ronda del espejo, del boton derecho y de la linea de vista (2026-12-05)

**Tres reportes del playtest, tres causas.**

- **La espada de la offhand solo pegaba con un objetivo.** El `press` copiaba el escape de minado
  de la maquina de la main: con un bloque bajo la mira, el swing no abria. Un duelo no mina con el
  boton derecho. Se borro la puerta, y un guard nuevo prohibe que el nombre vuelva al archivo.
- **La animacion de la offhand se iba para atras.** `Offset#mirrored()` negaba el pitch, y
  reflejar NO lo niega: `M Rx(t) M = Rx(t)`. El tajo de la espada (140 grados de pitch) salia
  invertido. Es la misma regla que vanilla usa en `applyItemArmAttackTransform` (el signo de la
  mano multiplica solo Y y Z) y la que el `BodyPose` en tercera persona ya usaba. El test ahora
  calcula la matriz `M R M` en vez de tres signos escritos a mano.
- **Se golpeaba a traves de los bloques.** El cono desde el ojo no pregunta si el cuerpo se ve.
  Ahora hay linea de vista en las seis puertas (cliente, server, coyote de las dos patas, el area
  y el barrido del halberd), y el rayo **salta** vallas, rejas, puertas de valla, trampillas y
  vegetacion en vez de cortarse en ellas. Un muro de piedra (tambien `WallBlock`) si corta, y las
  hojas tambien: tapan la vista.

**Estado:** 1494 tests verdes (+12), las dos patas compilan, server 1.20.1 real `Done (3.756s)`
con cero `Caused by`, y `LineOfSight` / `SightPath` verificados dentro de los dos jars de 1.7.0.
## Ronda del arco rapido y la particula de los guanteletes (2026-12-05)

**La particula.** El arte `gauntlet_hit` existia desde la ronda del modelo y no estaba en ninguna
lista: cada punetazo dibujaba el arco de una espada. Faltaban la fila en `SlashSprite` y la entrada
en `slash.json`; el test del catalogo ahora lo exige.

**El arco (ronda A del diseno a distancia).** Ventana de tension 12 ticks (vanilla 20), flecha
x1.25 de velocidad, x0.70 de dano final y el freno de tensar de x0.45 en vez del x0.2 de vanilla.
Y la desventaja que paga la cadencia: **un golpe de combate rompe el tensado**, asi que te cortan
el tiro pegandote.

- **El dano es un factor del dano FINAL.** La flecha pega `velocidad * danoBase`; escalar los dos
  por el numero del diseno lo aplicaria dos veces. El codigo divide el factor de velocidad, y la
  identidad esta en un test.
- **La curva es la de vanilla con otra ventana**, no una curva nueva: lo que el jugador aprendio a
  leer no cambia, solo cuanto tarda en llegar al tope. La cuerda del modelo se tesa al mismo ritmo,
  o el arco miente sobre cuando esta cargado.
- **No hay evento de disparo** en 21.1.250: los dos numeros entran con mixins, y la ventana se
  redirige **solo en la llamada del arco** (la ballesta y los esqueletos usan el mismo metodo).
- **1.20.1**: ahi la flecha se lanza dentro de `releaseUsing` y sobre `AbstractArrow`, asi que el
  mixin tiene su gemelo con el objetivo leido del bytecode.

**Estado:** 1507 tests verdes (+13), las dos patas compilan, server 1.20.1 real `Done (3.460s)` sin
`Caused by`. Los numeros viven en `[bow]` de `cortescombat-server.toml`, con interruptor propio.

**Falta:** el playtest (12 ticks, el vuelo, el dano, el freno y el tiro que se corta).
## Ronda del preview a distancia, mas dano en el arco y el arte del remate (2026-12-06)

**El preview de las armas a distancia, en el arco.** Tensando el arco se dibuja la **trayectoria
entera** como una nube de puntos suaves y **un disco difuminado** donde va a caer. La simulacion usa
los numeros de vanila (el mismo arrastre, la misma gravedad y la misma potencia por 3.0), asi que
la nube es la caida real y no una estimacion. El largo de la nube es la distancia; el **radio del
disco es la incertidumbre** del tiro: chico a carga plena, grande cuando se suelta flojo.

- **El color dice si hay un cuerpo vivo en el camino**: verde apagado cuando no, anaranjado suave
  cuando si. El disco **nunca se pega al cuerpo**: se queda en el suelo, porque un circulo sobre un
  mob en movimiento es una promesa que el servidor puede romper.
- **Debajo de la potencia minima del arco, o sin flechas, no se dibuja nada**: ese tiro no existe.
- **El de otro jugador es solo direccion**: su carga es privada, asi que su nube son unos puntos
  grises y tenues desde su ojo. El disco gris sale cuando **su flecha se clava**, que es el hecho y
  no una prediccion.
- **Ocho ajustes** en `hud.*` del `cortescombat-client.toml`: maestro, ajenos, puntos, disco, dos
  alphas, alcance y separacion.

**El arco pega un poco mas.** El dano a tension plena sube de **70% a 80%** de lo de vanila
(`bowArrowDamage = 80` en `[bow]`). La ventana de 12 ticks, la flecha rapida y el freno no cambian.
Se puede ajustar sin recompilar: el archivo es `config/cortescombat-server.toml`.

**El remate de los guanteletes tiene su arte.** El cuarto golpe pegaba el doble y se dibujaba con
la misma particula que los otros tres. Ahora tiene `gauntlet_combo_hit`, su propia tira de cinco
cuadros: el golpe que mas se mira de la cadena ya dice que fue el cuarto.

**Estado:** 1524 tests verdes (+17), las dos patas compilan, server 1.20.1 real `Done (3.616s)` sin
`Caused by`. **Falta:** el playtest del preview, del remate y del dano nuevo; y el preview de la
ballesta y del Colimador, que necesitan sus armas.
## El preview, fluorescente y mas visible (2026-12-06)

El primer playtest del preview lo dejo claro: **demasiado tenue y sin fluorescencia**. La
particula se dibujaba con la luz del mundo, asi que en una cueva se apagaba hasta desaparecer; y
con alpha 0.35 y puntos de 0.15 bloques tampoco se veia a plena luz.

- **Ahora es fluorescente**: la particula ignora la luz del mundo (`getLightColor` devuelve brillo
  pleno, el mismo recurso que la particula del End Rod). Una marca que promete donde cae un tiro
  no puede depender de que haya una antorcha cerca.
- **Mas presencia**: el alpha por defecto sube a 0.6 (0.22 el de otros jugadores), el punto a 0.22
  bloques y la textura pasa a blanco puro con el gradiente mas ancho. El disco del impacto crece
  un poco (0.16 de radio a carga plena).
- Los dos valores siguen en `hud.projectilePreviewAlpha` y `hud.projectilePreviewOthersAlpha` si
  preferis otra intensidad.
## La particula del guantelete, la linea del arco y el tiro determinista (2026-12-06)

**Las particulas del guantelete ahora se ven, y el motivo era un bug.** La particula del golpe
aparecia en el punto de la caja del objetivo mas cercano a **su propio ojo**, que esta dentro de la
cabeza: el efecto nacia en el centro del craneo y la cara lo tapaba entero. Los arcos anchos de la
espada asomaban por los costados y por eso nadie lo habia notado; el punetazo, centrado, y su
remate, eran los dos unicos que quedaban detras de la cara. Ahora el punto se mide desde el ojo del
**atacante**, sobre la cara que mira al jugador.

**El preview del arco es una linea fina de un pixel.** Se fue la visualizacion de particulas y
entro una pasada de lineas, sin textura y sin luz, que **sale del arco en la mainhand** y termina
exactamente donde va a caer la flecha. Un tiro dibujado desde el ojo se proyecta sobre la mira y en
primera persona no se lee; por eso el origen es el ancla del item y la curva se corrige hasta el
impacto real. El **anillo** del final marca la incertidumbre del tiro.

**El tiro dejo de temblar a carga plena.** El arco de vanila dispara siempre con `inaccuracy = 1.0`,
asi que hasta el tiro perfecto se desvia al azar. Ahora la desviacion sale de la potencia: **cero a
carga plena**, muy poca a media y mucha casi sin tensar. El anillo del preview usa la misma cuenta,
asi que lo que se dibuja es lo que el server cobra.

**El arco tarda un 30% mas en cargar: 16 ticks** (antes 12, vanila 20). La cuerda del modelo y la
curva de potencia siguen el mismo numero.

**Estado:** 1525 tests verdes, las dos patas compilan, server 1.20.1 real sin `Caused by`. **Falta:**
el playtest.

## Ronda del impacto por arma y el F de los guantes (2026-12-13)

**El golpe que entra ahora se ve distinto del que no.** Hasta esta ronda cada arma dibujaba su
swing y ya: pegarle a un zombie y partir el aire eran la misma animacion. Se agrego un canal
nuevo, `Channel.IMPACT`, que **no vive en el frame** (los demas salen de la carga o del boton);
lo enciende el servidor cuando confirma el golpe -- el mismo `HIT`/`KILL` que ya pinta la mira --
y el viewmodel lo suma **aparte** del swing. Un tajo que no encuentra nada no lo dispara, que es
todo el punto.

- **Seis ticks, lleno en el frame del golpe y se apaga solo.** Sin track de deshacer, como el
  resto de los one-shots de la libreria.
- **Un gesto por arma**, en `ViewModelDefaults.impacts()` (la alabarda en sus dos factories): la
  espada muerde y rebota, el martillo rebota fuerte, la maza se clava, la daga se hunde, la ropera
  y el tridente se detienen en la punta, el gancho tira hacia el jugador, la lanza sigue de largo,
  hacha/pala/azada rebote con su peso, los guantes retroceden secos.
- **Que mano golpeo**: `SwingInputHandler` recuerda la mano del ultimo tajo para rutear el
  impacto del feedback, asi en un duelo (o el turno de los guanteletes) no tiemblan las dos.
- Es **solo primera persona**; la pose de tercera persona no lee el canal.

**Los guanteletes se ponen con un solo F.** El stack de dos saltaba entero a la offhand y dejaba
una mano cargada y la otra vacia; ahora, con la offhand libre, el F **parte el stack**: uno a la
offhand y el otro se queda en la main. Se reescribe con `copyWithCount`, asi los componentes
(encantamiento, tier) viajan intactos y la suma sigue siendo la del stack. **Sin offhand libre no
se parte**: mover un guante desplazaria un escudo.

**Estado:** 1919 tests verdes (280 suites, 0 fallos), las dos patas compilan. **Falta:** playtest
del impacto en cada arma (pegar vs. aire, primera persona) y del F con dos guanteletes y la
offhand vacia.

## Ronda del hacha, el coste de cambiar de postura y la alabarda de diamante (2026-12-13)

**El hacha pega como un hacha.** El tajo era un sube-y-baja casi vertical que en un asta se leia
como una pala pesada. Ahora el amague la levanta por encima del hombro y la gira (yaw y roll), el
tajo baja **y cruza** con la hoja rodando por el corte, y la vuelta la sube por el otro lado. El
golpe que entra tiene su propio rebote con retorcion, mas marcado que el del martillo. Numeros
escritos, como siempre.

**Cambiar de postura ya no es gratis.** La ventana dura **8 ticks** (la misma que la mezcla de
pose): al cambiar, el jugador queda **32% mas lento** y **no puede atacar** hasta que termina. El
bloqueo usa el cooldown de la mano (la misma puerta que decide si un swing pega) y el freno es un
modificador transitorio de velocidad que se retira al cerrar la ventana; el cliente lo predice
para no dibujar un golpe que el server va a rechazar.

**La alabarda de diamante: los ids no hablaban el mismo idioma.** El YAML y los componentes
guardados escriben `corte`/`lanza`, y la tabla horneada de respaldo construia sus modos con
`cut`/`lance`. Cuando el set resuelto era el horneado, el id castellano no encontraba el modo y
`normalize` caia a `start()` -- **corte** -- asi que la pose cambiaba (el viewmodel mapea por
alias) pero el cono se quedaba en el del corte. Los ids canonicos pasan a ser `corte`/`lanza` y
los ingleses quedan como alias. El log `[stance]` ahora imprime `alcance` e `intervalo` aplicados,
asi que el proximo playtest lo confirma o lo desmiente con un numero.

**Balance de la alabarda (2026-12-13):** corte **-20% alcance** (4.2 -> 3.36) y **-15% tempo**
(16 -> 19 ticks); lanza **-20% tempo** (22 -> 28 ticks) y **-20% cono horizontal** (30 -> 24). El
vertical no se toca y el alcance de la lanza sigue en 6.0.

**Estado:** 1920 tests verdes (281 suites, 0 fallos), las dos patas compilan y los jars se
verificaron sobre el artefacto (el `builtin.yaml` del jar trae 3.36/19 y 24/28). **Falta:**
playtest del hacha (tajo y golpe), del coste de cambio y de la alabarda de diamante en las dos
posturas.

## Ronda del marcador que mentia (2026-12-13)

**El "desync de la postura" no era un desync.** Un playtest reporto que el servidor cambiaba de
postura y el cliente no lo veia: ni el cono, ni la mira. La instrumentacion del cliente lo cerro en
dos pasos:

1. `[stance/cliente]` imprime, en el mismo instante del cambio, el modo que el cliente LEE del
   stack y el alcance que resuelve con el: `modo=corte 3.36/58 perfil=corte` y
   `modo=lanza 6.0/24 perfil=lanza`. El componente llega y la resolucion es correcta -- el
   servidor rechaza cualquier toque cuyo stack no coincida, y en ~40 toques no hubo un solo
   `ignorado:`.
2. `[cono] hud` / `[cono] mundo` imprimen lo que cada sitio de DIBUJO esta por dibujar. El widget
   estaba **apagado** (`/cc gui` deja `hudVisible=false` y no deja rastro: el `render` corria 60
   veces por segundo y salia por la primera puerta). Con la bandera prendida, el mismo sitio
   imprime `4.536/78.3` en corte y `8.1/32.4` en lanza: **el dibujo sigue la postura**.

Asi que el bug real era otro, y estaba a la vista: para la alabarda el marcador **siempre** aplicaba
el cono del barrido (`x1.35`). En corte es correcto -- el boton derecho carga y barre -- pero en
**lanza el boton derecho es una estocada** y el marcador dibujaba ocho bloques donde la lanza llega
a seis. Es el veto C4 con el signo cambiado: ahi el marcador se quedaba corto con Barredor, aca se
pasaba. La puerta nueva es `HalberdSweep#shows`, que pregunta el **verbo de la postura activa**, no
el perfil del arma.

**Y una leccion de higiene:** `[cc] banderas: hud=… cono=… trace=…` se imprime una vez al entrar al
mundo. Una bandera de depuracion prendida o apagada desde un comando no deja rastro, y una bandera
apagada costo esta ronda entera.

**Estado:** 1921 tests verdes (281 suites, 0 fallos), las dos patas compilan. **Falta:** playtest del
marcador nuevo (que el cono del corte sea mas ancho y mas corto que el de la lanza).

## La postura, con una sola puerta (2026-12-14)

El playtest siguiente reporto que la distancia "golpeable" del crosshair no cambiaba entre posturas
y no coincidia con el cono. La instrumentacion dio el numero exacto: en lanza el sitio de dibujo
resolvia `3.36/58` (el corte) mientras el viewmodel resolvia `6.0/24`.

La causa no era el transporte ni el componente: eran **tres lecturas del mismo estado por tres
puertas distintas**. `WeaponStats` pedia el `StanceSpec`; `ItemStances#verb` pedia el verbo por el
id crudo; y el marcador preguntaba el verbo otra vez. Con un id que el set no tiene, `StanceSet#spec`
cae a la postura de nacimiento **en silencio** y `StanceSet#verb` cae a `THRUST` -- asi que un lado
dibujaba los numeros del corte y el otro decia "no barre", que es exactamente un cono de corte sin el
x1.35 del barrido.

Ahora `ItemStances#resolved` es la unica puerta: normaliza la postura una vez y de ahi salen el spec,
el verbo y el id que usan los tres consumidores. Y cuando el componente pide un modo que el set no
tiene, **lo dice** con los dos ids y la lista de modos del set, en vez de degradar en silencio.

## La causa raiz: el mensaje de balance inventaba un segundo cono (2026-12-14)

La puerta unica arreglo una inconsistencia real, pero no era el bug. La linea del cliente lo
delato en tres numeros:

```
modo=lanza  verb=THRUST  reach=6.0/24.0  shot=3.36/58.0  mostrado=3.36/58.0
```

`reach` estaba perfecto. El que mentia era **`shot`**: `WeaponStats#shotReach()` es un accessor
**con fallback** -- si el arma no tiene cono propio devuelve el de melee, porque un sitio de dibujo
quiere una respuesta usable -- y `BalanceAnswers` mandaba **ese accessor** por la red. Resultado: el
cliente recibia un "segundo cono" para *cada* arma, con el alcance que tenia en el instante de la
pregunta. `displayedReach()` prefiere el segundo cono, y `applyStance` nunca lo toca, asi que el
marcador de la alabarda se quedaba clavado en el alcance del corte mientras el arma pegaba con el de
la lanza. Con Barredor encima, el corte lo escalaba a 4.536/78.3: un cono enorme y corto, que es lo
que se veia en pantalla.

El arreglo es `WeaponStats#declaredShotReach`, que devuelve `NONE` en vez de completar el fallback,
y `BalanceAnswers` pregunta por ese. Un arma sin segundo cono lo dice; el arcabuz sigue mandando el
suyo. `BalanceWireTest` guarda las dos mitades por la forma de la fuente.

**Estado:** 1922 tests verdes (282 suites, 0 fallos), las dos patas compilan.

## El cono del disparo se resuelve, no se hornea (2026-12-14)

La auditoria de la clase de bug del marcador encontro la misma forma, pero en el diseno: un valor
con dos duenios donde uno gana sin decirlo. La cascada declarada es **componente > pack > tabla**, y
para `reach`, `charge`, `special` y `knockback` se cumple. Para `shot` no:

1. `tagArcabuz` horneaba `SHOT_REACH` con una copia de `WeaponTables` -- una tercera copia de los
   mismos numeros.
2. El facade de 1.20.1, `WeaponData#shotReach`, devolvia la tabla directo para el arcabuz.

En los dos casos el item ganaba antes de que `WeaponStats.of` consultara el pack, asi que la clave
`shot:` de `balance_arcabuz.yaml` (y de cualquier pack) se leia como decoracion. El bloque del pack
en `WeaponStats.of` era codigo muerto para el unico arma que tiene segundo cono. El javadoc de
`ArcabuzItem` ya decia la regla correcta ("reach, cone, charge y knockback NO son componentes: hay
una sola tabla"); el bloque de `properties()` la contradecia.

El arreglo quita la copia: `tagArcabuz` ya no hornea el cono y el facade de 1.20.1 devuelve `null`.
El componente `SHOT_REACH` sigue registrado para un arma que de verdad declare un canon propio. El
resultado de hoy es identico (tabla y YAML dicen 6.5/32/24), pero `shot:` pasa a mandar como las
demas claves. Lo guarda `ShotConeLayerTest`, que mira la forma de los dos cuerpos.

**Estado:** 1924 tests verdes, las dos patas compilan.

## Ronda del Manyfold (2026-12-15)

- **El cebado del Colimador suena**: la comprobacion de `colimador_charge` vivia despues del
  `return` que sale mientras el arma todavia carga, asi que nunca se ejecutaba. Ahora el borde
  suena antes de la puerta del haz.
- **Desfase Astral al final y visible**: la parte amplificada (+10 %/nivel) ya no se multiplica
  en el golpe. Se acumula por cuerpo (`DesfaseCollapse`: attachment en 1.21.1, bolsa de
  capacidades en 1.20.1) y, al apagarse el efecto, se cobra en **una capa por nivel y en
  sucesion** (un golpe cada 3 ticks) con estallido de pixeles y `desfase_mark`. La marca del
  cuerpo (`DesfaseAura`) paso de un pixel por pasada en nivel I a `1 + 2*nivel` pixeles y End
  Rod desde el nivel II. Verificado en cliente: golem 100 -> 50.125 por el haz y, al expirar el
  efecto, dos capas que sumaron exactamente 7.238 de deuda (100 -> 42.887).
- **El Colimador es de dos manos** (`HandRules.COLIMADOR`, `Hands.policyOf`): la offhand se
  vacia al inventario con el aviso (y el aviso ya nombra el item, no "Air"); en tercera persona
  el brazo izquierdo agarra el astil (`PoseState.twoHanded` + `BodyPoses.onTheHaft()`).
- **El Residuo Astral se atraviesa**: `noCollission`; dentro frena en camara lenta
  (`makeStuckInBlock` 0.45/0.12) y mantiene confusion + dano cada 10 s; la vision astral y su
  ambiente miran tambien la celda que ocupa el cuerpo. **Totalmente hundido en 2 capas** recibe
  el dano del Manyfold (1000, tipo `cortescombat:manyfold` en `bypasses_armor` y
  `bypasses_shield`, sin inmunidad) y el mensaje de muerte propio:
  `<jugador> dejo de ser alguien, el Manyfold lo ha reclamado.` Verificado en cliente: caida
  lenta de -49 a -50.74 en ~3 s y muerte al quedar cubierto.
- **Libro con pluma en el Residuo**: al caer como item dentro del bloque se convierte en un
  libro escrito (16 paginas: el primer codigo del Manyfold en todas y el segundo al final de la
  ultima; titulo y autor `Manyfold`).
- `docs/colimador-rework.md` al dia; **1994 tests verdes**, ambas patas compilan, jars 1.7.0
  redesplegados.

### Lo que la primera pasada no veia (misma fecha)

- **El cliente no tiene `activeEffects` de un mob.** Vanilla solo manda el paquete de efecto al
  dueno del cuerpo y a los pasajeros; lo unico que llegaba a la vista era la particula vanilla
  teñida. Por eso el aura propia y las replicas no aparecian: `LivingEntity#getEffect` en el
  cliente era null para toda criatura. Ahora el servidor mantiene un espejo
  (`DesfaseSyncPayload`, attachment `DESFASE_SYNC` en 1.21.1 / bolsa de capacidades en 1.20.1,
  `ClientDesfase` en el cliente) que manda id, amplifier y duracion al aplicar, al cambiar y una
  vez por segundo, y manda borrar al apagarse; el aura y el renderer leen de ahi.
- **El modelo se replica por nivel** (`DesfaseEcho` + `LivingEntityRenderMixin`): una copia por
  nivel a los lados del cuerpo, alternando lado y alejandose con la capa, cada una mas oscura
  (rojo 0.95 -> 0.38) y mas transparente (alpha 0.32 -> 0.07), dibujada con
  `RenderType.entityTranslucent` y la textura del modelo original. Se ve sobre el golem en los
  niveles 1, 3 y 5.
- **Particulas violentas al acumular dano**: cada golpe sobre un cuerpo marcado estalla con las
  particulas del rayo (`colimador_spark` + END_ROD + ELECTRIC_SPARK) creciendo con el nivel, y
  el colapso en capas suma un estallido mayor por capa.
- **2010 tests verdes**; ambas patas compilan; jars 1.7.0 redesplegados.

## Ajuste del Colimador y de la Larvikita (2026-12-16)

- **El rayo pega un 30 % menos**: `DAMAGE_LOW` 1.5 -> 1.05 y `DAMAGE_HIGH` 3.75 -> 2.625.
- **El Desfase sube un 20 % mas rapido**: `PROMOTE_TICKS` 50 -> 40 (un nivel cada 2 s; Deriva
  sigue adelantando 10 ticks por nivel, piso 20).
- **Sin lente no hay sonido de cebado**: el tick del Colimador mira el saldo de la lente antes de
  tocar el reloj y del aviso de carga, y `setHeld` ni arranca la pose; con el cristal roto el
  boton de disparo queda mudo.
- **Modelo sin lente**: `models/item/colimador.json` usa el override `cortescombat:empty` (1
  cuando `colimadorLens <= 0`) y cae en `item/colimador_nolente`, el modelo que aporto el usuario
  con la textura corregida. `ColimadorModelProperties` registra el predicado en las dos patas.
- **Agarre de primera persona**: el porte en reposo es el del arcabuz (bajo, punta abajo) y la
  lente es el canal `HELD`: sin lente se ve bajo, con lente sube y apunta al frente. El modelo
  usa los `display` del arcabuz (primera y tercera persona). `tickColimador` alimenta `HELD` con
  `colimadorLens > 0` y el gate del arcabuz deja paso al `laser`.
- **Tercera persona**: el Colimador va al hombro como el arcabuz/ballesta (`BodyPoses.aiming` +
  `onTheHaft`) y `BodyPoses.loweredForColimador` lo baja 8 grados. `PlayerModelMixin` (las dos
  patas) parte los brazos de su reposo quieto cuando hay una pose activa, asi el vaiven de
  caminar ya no sacude armas poseidas como la ballesta cargada.
- **Tooltip**: el nombre del Colimador va en magenta astral (`0xD14EE6`) y la linea de la lente
  es un `ColimadorLensTooltip` con el sprite de la lente de amatista 16x16 al lado del texto
  (`ColimadorLensTooltipClient`, fabrica registrada en el bus del mod); sin lente sigue el texto
  "Sin lente" en rojo.
- **Larvikita animada**: `LarvikitaName` (`DARK_GRAY` / `RED` / `ORANGE`, ciclo de 1,8 s, fase
  por letra, pulso de brillo) pinta el nombre caracter por caracter; `LarvikitaItem` lo
  recalcula al pedir el nombre, asi que el tooltip y la barra del item se mueven suave e
  intermitente.
- **Residuo Astral**: `residuo_place` y `residuo_break` se tocan al colocar y al desaparecer
  (roto a mano, por el rayo o al caducar) en las dos patas.
- **PackPose resuelve primero el componente del item**: `BodyPoseDispatcher` recibia `NONE` para el
  Colimador (no tiene fila en la tabla de perfiles), asi que en tercera persona los brazos seguian
  cayendo; ahora `PackPose.profileFor` lee `WeaponData.viewmodelProfile` antes que la pose del pack.

## Ronda de animaciones en tercera persona (2026-12-16)

- **La mirada mueve los brazos**: `PoseState` lleva `lookPitch` (el `XRot` de la camara) y
  `stanceMode`. `BodyPoses.looking` lo suma a los dos brazos con peso `0.8` en armas al hombro
  (arcabuz, Colimador) y `0.22` en melee; `BodyPoseDispatcher` lo pasa, `OffhandViewModel` tambien
  y `RemotePoseStates` lee la mirada directamente de la entidad remota.
- **Golpes melee con variantes**: `BodyPoses.striking/chopping/thrusting` toman un indice 0..2 y el
  `seed` del `ViewModelInput` elige la variante de cada golpe (diagonal, cruzado, vertical). La
  variante base conserva los numeros probados (`-104`, `-140`, un brazo en el tajo).
- **Agarre de dos manos centrado**: `BodyPoses.onTheHaft` junta las dos manos en el mango (pitch
  `-38`, yaw `+-16`, roll `+-6`) y los golpes melee de dos manos se escalan por `0.68`; las armas
  al hombro conservan `supportingHaft`, que solo mueve el brazo libre.
- **Postura de la alabarda en tercera persona**: `BodyPoses.halberdStance` distingue corte (alta)
  y lanza (al frente) en reposo; `RemotePoseStates` lee `ItemStances.modeId` y resuelve con
  `ViewModelDefaults.halberdFor` para que la postura se vea tambien en otros jugadores.
- **Fix de red**: `RemotePoseStates.strike` manda el golpe de la main a `remote.motion` (antes lo
  hacia a `offhandMotion`, dejando la main sin reloj ni seed).
- **2037 tests verdes**; ambas patas compilan. (o_o)

## Ronda de inercia, apuntado exacto y golpes propios (2026-12-16)

- **Apuntado como la ballesta**: `BodyPoses.aiming` usa los numeros exactos de
  `AnimationUtils.animateCrossbowHold` (`-PI/2 + head.xRot + 0.1`, `-1.5 + head.xRot`,
  `-0.3/0.6 + head.yRot`) y `BodyPoses.aiming(how, lookPitch, lookYaw)` suma pitch y yaw de la
  mirada enteros. `PoseState` gana `lookYaw`; `PlayerModelMixin` arranca el brazo libre desde el
  reposo de item (`-PI/10`) cuando hay algo en la main; se quitaron `supportingHaft` y
  `loweredForColimador` del hombro. En tercera persona el arcabuz/Colimador se orientan a la
  direccion de la mirada desde `GloveInHandLayerMixin` (`ItemDisplayContext.NONE` + marco de
  brazo + cuaternion de la cabeza).
- **Reloj de cuerpo con inercia**: `ViewModelMotion` agrega `bodyWindup`, `bodyStrike` y
  `bodySwinging` (campos al final de `ViewModelInput` con constructores viejos compatibles): un
  tap carga en `BODY_WINDUP_TICKS` (2 ticks), el tajo acelera y frena con smoothstep y vuelve
  suave; el golpe real no manda el tiempo. La carga del boton usa la misma pose de amague y el
  seed del proximo golpe para empalmar sin salto.
- **Golpes unicos por arma (tercera persona)**: tridente y alabarda `lanza` comparten
  `BodyPoses.pikeStance`/`pikeSwing` con el brazo al frente y el cuerpo acompasando; la lanza
  en reposo apunta horizontal. El tridente y la lanza se dibujan en `GloveInHandLayerMixin`
  sobre el eje del brazo, alargandose mas alla de la mano. Los punos tienen `fistsRest` (brazos
  algo al frente) y `fistsSwing` en ganchos que alternan por paridad del seed. El cuchillo usa
  `daggerSwing` (puñalada/tajo segun variante, siempre al frente). La alabarda en corte usa
  `halberdCutSwing` con las dos manos. La hoz (`HOE`) pasa a `HandPolicy.TWO_HANDED` y usa
  `hoeSwing`: slash horizontal con las dos manos que alterna izquierda/derecha por paridad.
- **Tests**: 2041 verdes (`ThirdPersonSwingTest` nueva, 4 metodos; `ThirdPersonAimVariantsTest`
  actualizado al apuntado exacto; `HandRulesTest` y `ColimadorHandsTest` al dia). Ambas patas
  compilan.


## Ronda del estado en Combate y las animaciones vanilla (2026-12-16)

- **Estado "en Combate" unificado**: `CrosshairPresence.inCombat()` usa el mismo reloj que la
  mira reactiva (mirar un objetivo, atacar, minar, golpe de combate; reloj corto o largo) y
  enciende en el acto. Los punos (viewmodel `chargingFist`, cuerpo `fistsRest`/`fistsSwing`)
  solo se activan ahi: sin armas y fuera de combate las manos son vanilla, y al golpear toman la
  postura de pelea hasta que la mira se oculta.
- **Minar e interactuar son vanilla**: `PlayerModelMixin` (las dos patas) solo cancela el
  `attackTime` del modelo cuando `BodyPoseDispatcher.drawingOwnSwing` confirma que el golpe es
  nuestro, y no pisa la pose si el swing vanilla sigue vivo. `ItemViewModel` (las dos patas)
  saltea el perfil cuando `getAttackAnim` esta activo y no es nuestro golpe, y deja la mano
  vacia fuera de combate en la pose original.
- **2044 tests verdes** (`CombatStateAndVanillaSwingsTest` nueva, 3 metodos); ambas patas
  compilan.


## Ronda de la pica en tercera persona (2026-12-16)

- **Tridente**: el renderer 3D propio lo centra en -0.5 y le da vuelta Y/Z; ahora se compensa
  (`PikeHold.tridentX/Y/Z`) y vuelve a escala 1 (antes 0.55, por eso se veia chiquito). El punto
  de agarre (palo en 19/16) cae en la mano (`HAND_Y` 9/16).
- **Alabarda en lanza**: el sprite generado tiene el origen en el centro y el mango en
  `-9/32`; se levanta al punto de agarre (`PikeHold.halberdY`) en vez de empujarse 0.72 bloques
  de mas. Queda agarrada por el mango y con la punta adelante.
- **Stance mas al frente**: `pikeStance` baja el yaw del brazo derecho de -12 a -4 y el roll a
  cero (la mano de apoyo 26 -> 20), asi tridente y lanza apuntan casi paralelos al frente.
- **2046 tests verdes** (`PikeHoldTest` nueva, 2 metodos); ambas patas compilan.


## Ronda del cosmos (2026-12-16)

- **Nombres animados**: `AnimatedName` comparte el pulso de `LarvikitaName`; el item del Residuo
  Astral usa `AnimatedNameBlockItem` y el libro del Manyfold se anima con `WrittenBookNameMixin`
  sobre `WrittenBookItem#getName`.
- **Colimador**: estallido de particulas al disparar (`muzzleBurst`) y vapor en el lente cada
  tick que el haz sale (`muzzleSteam`), chispas del haz mas densas.
- **Receta de la lente**: 4 pepitas de oro en las esquinas + 5 cristales de amatista -> 2 lentes
  (shaped). La receta del Colimador sigue igual.
- **Larvikita**: ahora sale en Stronghold (corridor/crossing/library) y Woodland Mansion al 5%.
- **Zombie legendario**: 0,1% al aparecer con armadura completa de netherite encantada, espada
  de hierro con Empuje IV en la mano principal y Larvikita en la secundaria.
- **Residuo Astral**: la vision/ambiente se activa por cualquier contacto o dentro (AABB), y
  cada pulso rompe un bloque vecino real (35% con candidatos, ya no celdas de aire).
- **2050 tests verdes**; ambas patas compilan.

## Ronda del arco, la ballesta y los canonenes al derecho (2026-12-16)

- **Arco y ballesta de vanilla**: `PoseSolver.body` devuelve solo la guardia cuando el arma es
  `NONE` y no tiene perfil de viewmodel; antes el cuerpo tomaba `windup`/`strike` del frame y
  pisaba la pose vanilla de `BOW_AND_ARROW`, `CROSSBOW_CHARGE` y `CROSSBOW_HOLD`.
- **Arcabuz y Colimador al derecho**: el mixin de la capa giraba 180 sobre X (daba vuelta el
  modelo); los dos modelos tienen la boca en -Z y arriba en +Y, asi que el giro final es sobre Z.
  El cañon ahora tambien sigue el culatazo (`SHOOT`) y la recarga (`RELOAD`) que suben o bajan el brazo.
- **Disparo en tercera persona**: `BodyPoses.recoil` (brazos arriba y torso atras) entra por
  `SHOOT` en el arcabuz; `BodyPoseDispatcher` detecta el borde cargada->descargada de la ballesta
  y le da 6 ticks de culatazo con el hombro a la mirada.
- **Guanteletes del Guardian**: la receta pasa de netherite a echo shards (ambas patas, JSON y
  advancement); el criterio de la receta ahora es `has_echo_shard`.
- **Colimador**: vapor del haz reducido a una nube tenue cada 4 ticks y humo del disparo minimo;
  **icono sprite** `colimador_icon` en ranura/hotbar (registrado standalone, modelo junto a
  `arcabuz_icon.json`, elegido por `ArcabuzGuiIconMixin`).
- **2051 tests verdes**; ambas patas compilan.

## Ronda de los aliados y el disparo (2026-12-16)

- **Arcabuz**: vuelve el apoyo de la mano izquierda sobre el arma (`BodyPoses.supportingHaft`,
  solo para el arcabuz; el Colimador conserva el hombro puro de la ballesta).
- **Arco**: en reposo se sostiene con las dos manos (`BodyPoses.bowHold`, hombro de ballesta al
  80 %); mientras se tensa manda la pose vanilla `BOW_AND_ARROW` ya restaurada.
- **Illagers**: un grupo de 3+ con vida > 25 % ataca al Warden y no puede ser infectado; si son
  menos o alguno esta a punto de caer huyen en el acto (`WardenIllagers`, `IllagerSquad`; radio
  de grupo 24). El evoker cura con su magia al illager infestado mas cercano (quita la marca,
  devuelve vida, id negativo en `WardenInfestPayload` para apagar el tinte del cliente, cooldown
  100 t) y da **inmunidad a los illagers aledanos** (aura 16 bloques) para que no se re-infecten.
- **Golems de hierro**: no huyen del Warden (`scareTheLiving` los saltea).
- **Aggro de mobs**: cualquier mob que pegue al Warden enciende `mobAggro` al tope y en el escondite
  pasa a ser su objetivo en el acto; la caza de mobs corre con `mobAggro > 0` aunque el jugador
  haga ruido (el aggro de jugador domina abriendo la fase 2 y en la tabla de la pelea). En la pelea
  de jefe el target se elige entre jugadores y mobs sin sesgo de tipo: dano acumulado + cercania +
  golpe reciente, con lock aleatorio de 20 a 60 ticks (1 s a 3 s). Config y DESIGN actualizados.
- **Senal al oir un ruido**: el Warden ya no suma aggro en silencio por los sonidos nuevos. Al
  oirlos emite un gruñido de escucha (`WARDEN_LISTENING_ANGRY`, mas grave si el ruido es pesado),
  un pulso de `SCULK_SOUL` en su cuerpo y en el origen del ruido, gira la cabeza y —sin objetivo—
  camina hacia el sonido; ademas el latido del cliente (aggro) se actualiza en el mismo tick.
  Cooldown de 10 ticks por Warden para que una rafaga de disparos no lo vuelva una ametralladora
  de gruñidos.
- **Pistas del Warden**: la **primera pista** tras aparecer es siempre muy certera (3 bloques);
  despues el punto de interes y su frecuencia escalan con el aggro con curva ease-out (28→6
  bloques, 120→40 ticks). `warden_first_hint` viaja en el NBT y se borra al aparecer.
- **Aggro por sonido**: los sonidos discretos del jugador suman amenaza directa a la tabla y al
  medidor de todos los Wardens que los oyen; **sonidos seguidos en menos de 3 s** reciben bono
  creciente (`soundStreak`/`soundThreat`, tope x6 racha) que se reinicia tras 3 s de silencio.
  Explosiones (30), caidas fuertes (18 + 2/dano, max 50), disparos de arcabuz (20) y Colimador
  (18) pesan muchisimo; recargar arcabuz y colocar lente suman 6. La recarga del arcabuz ahora
  **emite sonido server-side** (para otros jugadores/sensores, excluyendo al que recarga) y ambas
  acciones emiten `GameEvent` de interaccion; los disparos emiten `PROJECTILE_SHOOT`.
- **Shriekers sembrados**: los que crea `WardenHorde.spreadSculk` (muerte de infestados) reciben
  `can_summon = true` en el **30 %** de los casos (`SHRIEKER_SUMMON_CHANCE`); los preexistentes no
  se tocan.
- **Mobs voladores**: no se persiguen ni se excava por ellos (`WardenHorde.isFlying`:
  `FlyingMob`/`FlyingAnimal`/`Vex`/navegacion o control de vuelo); solo cuentan como objetivo si
  estan a **8 bloques** o menos (`FLYING_PREY_RADIUS`), tanto para el medidor como para elegirlos
  como presa; mas lejos se sueltan y el Warden sigue sin cavar.
- **Illagers infestados**: la conversion borra el objetivo anterior (`setTarget(null)`) y
  `tickInfested` limpia cualquier target que sea el Warden o un infestado, asi ya no atacan al
  jefe tras cambiar de bando.
- **Illagers infectables**: se suman **Vindicator, Illusioner, Witch y Ravager** solo a la
  conversion (`INFECTABLE_ILLAGERS`), **nunca a las listas de spawn de la horda**; el **Evoker es
  inmune siempre** (`!(mob instanceof Evoker)`); el aura/grupo de illagers (`Raider`) sigue
  protegiendo a los suyos.
- **Aggro de mobs que si baja**: la presa es solo un mob **hostil** (`Enemy`; una vaca ya no
  cuenta), se mide y se persigue dentro de **30 bloques**, el sangrado del medidor de mobs es el
  doble y a 30+ bloques el Warden suelta el objetivo y empieza a calmarse.
- **El escondite tambien ataca a distancia y excava para alcanzar mobs**: cuando el objetivo esta
  fuera del cuerpo a cuerpo (y con linea de vista) usa **zarcillos** o **vomito** (la lanza sonica
  queda afuera: su control es solo de jugador); si no llega caminando, excava con el mismo
  `WardenDig` y emerge junto al objetivo (o en el punto congelado si murio, sin ir a buscar
  jugadores en el escondite).
- **Un solo Warden natural por zona**: un spawn natural (`TRIGGERED`/`NATURAL`) se cancela si ya
  hay otro Warden vivo a **100 bloques** o menos (`WardenSpawn` + `FinalizeSpawnEvent` en 1.21.1 y
  `MobSpawnEvent.FinalizeSpawn` en 1.20.1); `/summon`, huevo y spawner pasan.
- **Cada cambio de objetivo ya no dispara el rugido de vanilla**: la actividad `Roar` (pose
  `ROARING` 40 ticks + `WARDEN_ROAR` a los 25) se apaga en el rework (`RoarBehaviorMixin`, borra
  `ROAR_TARGET` y bloquea el sonido); `focus` limpia `ROAR_TARGET` y, solo si el objetivo cambia,
  suelta un `WARDEN_ANGRY` corto (1.4 / 1.4) sin animacion; la caza de mobs del escondite refresca
  la furia vanilla cada segundo para que el cerebro no suelte el target entre muestreos.
- **Debug visual del Warden con lineas**: fuera las particulas (decenas de paquetes por tick que
  se veian como una nube). El servidor manda un solo `WardenDebugPayload` cada 5 ticks por jugador
  mirando y el cliente dibuja con `RenderType.lines()`: ruta de pathfinding en cian, `WALK_TARGET`
  en ambar, objetivo en rojo (caja + linea), tabla de amenaza en amarillo (lock en magenta),
  illagers del grupo en verde y barra de aggro billboard de dos filas (jugador dorado / mob cian)
  sobre la cabeza. Se conservan la barra de accion y el `GLOWING` renovado.
- **`/cc warden`**: debug visual del Warden mas cercano, ahora **vivo**: el comando prende/apaga
  un seguimiento por jugador (cada 0.25 s barra de accion con fase, aggro J/M, actividad del brain,
  objetivo, ruta de pathfinding, ataque, illagers; en el mundo chispas por nodo de ruta, llama en
  el objetivo, verde en la tabla, notas en illagers, barra de dos filas con aggro de jugador y de
  mob, y `GLOWING` renovado).
- **Causa real del aggro de mobs**: la actividad `FIGHT` de vanilla exige
  `getAngerLevel().isAngry()` (80+ de furia del objetivo) y `WardenBehaviorMixin` cancelaba toda
  furia/objetivo en el escondite, asi que `StopAttackingIfTargetInvalid` borraba el
  `ATTACK_TARGET` del mob al tick siguiente. El mixin ahora solo cancela al **jugador**; el motor
  usa `focus(warden, target)` (`ATTACK_TARGET` + `increaseAngerAt(target, 100, false)`) al elegir
  objetivo o recibir dano de un mob. Verificado en server real: el Warden mata al golem que lo
  ataca.
- **Velocidades del Warden +30 %**: escondite `0.192 -> 0.2496`, pelea `0.208 -> 0.2704`; el
  paseo pre-aggro hacia POI/sensor +40 % (`0.9 -> 1.26`, `PRE_AGGRO_SPEED`). DESIGN, ServerConfig
  de ambas patas y TOMLs de playtest actualizados.
- **Illagers**: la postura usa la vida **promedio** del grupo (un herido ya no raja a todos) y el
  radio de grupo sube a **32**; con 3+ y promedio >= 25 % pelean, si no huyen. `infectMobs` los
  saltea con grupo que pelea o aura de evoker.
- **2060 tests verdes**; ambas patas compilan.
