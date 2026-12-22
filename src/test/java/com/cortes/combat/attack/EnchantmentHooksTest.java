package com.cortes.combat.attack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.cortes.combat.enchant.CombatEnchantRules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the three enchantment hooks a replaced attack flow drops are actually called, and that
 * Sweeping Edge's wave has one caller that fires it once per swing.
 *
 * <h2>The hole this exists for, which this project has paid for four times</h2>
 *
 * <p><b>A tested function with no caller, and a caller with no test.</b> The maza's fall, the
 * sword's subtraction, the wear-on-hit and the trident's pull all shipped that way: the arithmetic
 * was verified by hand, the engine computed its own copy or none at all, and the build was green.
 * The enchantment hooks are the same shape one level up: {@code EnchantmentHelper} is a library of
 * correct functions nobody in this mod calls, because {@code Player#attack} was replaced whole.
 * Reading the source is brittle by design, and the alternative is a playtest with an enchanted
 * sword and no way to tell "Smite did nothing" from "the mob was not undead".</p>
 */
class EnchantmentHooksTest {

@Test
    @DisplayName("the post-attack effects run once per body that took the hit")
    void oncePerLandedBody() {
        String engine = read();
        int guard = engine.indexOf("if (anyLanded)");
        int effects = engine.indexOf("EnchantView.postAttackEffects(");

        assertTrue(guard > 0 && effects > 0);
        assertTrue(guard < effects,
                "**inside the landed branch.** Firing it for a swing that hit nothing would set "
                        + "the attacker's hands' enchantments loose on a whiff, and the guard is "
                        + "what says the hook is about a hit");
    }

/**
     * Sweeping Edge ya no es un bonus de daño: es una onda que vuela.
     *
     * <p>El test cambia con el encantamiento y conserva lo que lo hacía útil: <b>una fórmula pura
     * sin llamador es el bug que esta clase sigue encontrando</b>. La tabla de niveles puede estar
     * perfecta y el encantamiento no hacer nada si nadie dispara la onda.</p>
     *
     * <p>Y afirma la invariante que el gap destapó: <b>una onda por tajo, no por acierto</b>. El
     * llamador tiene que estar en {@code resolveSwing} y no en {@code landTheHit}, porque
     * {@code landTheHit} corre dos veces cuando la ventana de coyote confirma el golpe diferido --
     * un tajo al aire tiene que soltar la onda, y un tajo que confirma tarde no tiene que soltar
     * dos.</p>
     */
    @Test
    @DisplayName("Sweeping Edge dispara la onda: una por tajo, y saltea al objetivo del golpe")
    void sweepingEdgeFiresTheWave() {
        String engine = read();

        assertTrue(engine.contains("SlashWave.fire("),
                "**la onda tiene que tener llamador.** Una fórmula pura sin nadie que la dispare es "
                        + "el bug que esta clase sigue encontrando: la tabla quedaría bien y el "
                        + "encantamiento no haría nada");

        // **Un solo llamador, y en resolveSwing.** Tres aserciones que dicen lo mismo desde tres
        // lados: la posición prueba dónde está, el conteo prueba que no hay un segundo, y el conteo
        // cuenta el NOMBRE del método y no el texto de una llamada -- la primera versión de este
        // guard afirmaba el string exacto del llamador y un segundo llamador con otro argumento se
        // le colaba. Se verificó saboteando: metido un segundo llamador en `landTheHit`, el guard
        // tiene que morir.
        int call = engine.indexOf("fireSweepingWave(player, targetId");
        int land = engine.indexOf("static void landTheHit(");
        assertTrue(call > 0 && land > 0 && call < land,
                "**la onda sale con el tajo, no con el acierto**: el llamador tiene que estar en "
                        + "`resolveSwing` (que corre una vez por tajo) y no en `landTheHit` (que "
                        + "corre dos veces cuando la ventana de coyote confirma el golpe diferido)");
        int occurrences = 0;
        for (int i = engine.indexOf("fireSweepingWave("); i >= 0;
                i = engine.indexOf("fireSweepingWave(", i + 1)) {
            occurrences++;
        }
        assertTrue(occurrences == 2,
                "**una declaración y UN llamador**, y el conteo da " + occurrences + ". Un segundo "
                        + "cobro del mismo tajo saldría de un segundo llamador, no de un bug en la "
                        + "onda -- y un llamador con otro argumento es exactamente cómo se escapaba "
                        + "la versión anterior de esta aserción");

        // El cono del golpe sigue contando lo que siempre contó: la onda es un proyectil aparte y
        // no le suma objetivos a la espada.
        assertTrue(engine.contains("WeaponTables.maxTargets(stats.profile())"),
                "el número de cosas que pega UN golpe sigue siendo `maxTargets`; la onda no le "
                        + "agrega objetivos al cono");
        assertFalse(engine.contains("maxTargets(profile, ") || engine.contains("maxTargets(profile,"),
                "y la tabla no toma un encantamiento: el conteo es un hecho del arma, no del item's "
                        + "enchantments");
    }

/**
     * **Retirada, y la trampa de orden que tiene.**
     *
     * <p>Cuatro hechos, y el cuarto es el que no se ve leyendo el codigo una sola vez: el golpe
     * previo se registra en {@code Lunge.prehit}, que limpia el conjunto <b>mientras el lunge no
     * este activo</b>. Un golpe registrado antes de {@code Lunge.begin} se borraria en el primer
     * tick sin que nada falle, sin error y sin golpe -- que es la forma de fallar que este proyecto
     * ya pago varias veces.</p>
     */
    @Test
    @DisplayName("Retirada: el impulso se invierte y el golpe va ANTES de abrir la ventana")
    void theRetreatLeavesBackwardsAndHitsFirst() {
        String special = readSpecial();

        assertTrue(special.contains("Lunge.begin(player, tierOf(player));"),
                "**el lunge ya no abre su ventana**, asi que no hay marcha atras que medir");
        assertTrue(special.contains("retreat(player, level, stats);"),
                "**Retirada no golpea al frente**: el encantamiento se puede poner en la ropera y el "
                        + "jugador que se agacha sale corriendo sin haber pegado nada");
        assertTrue(special.contains("player.isShiftKeyDown() && CombatEnchantments.level("),
                "**y el agachado es la puerta.** Sin leer el agachado, Retirada seria el lunge "
                        + "normal apagado para todo el mundo");

        // El orden, que es la trampa: `prehit` limpia su conjunto si el lunge no esta activo. Se
        // busca por la llamada y no por su indentacion, porque un sabotaje que mueve la linea la
        // mueve de columna tambien -- y un guard que depende del espaciado muerde por la razon
        // equivocada, que es la mitad del problema.
        int opensWindow = special.indexOf("Lunge.begin(player, tierOf(player));");
        int hitsFront = special.indexOf("retreat(player, level, stats);");
        assertTrue(opensWindow >= 0 && hitsFront > opensWindow,
                "**el golpe del frente tiene que venir DESPUES de abrir la ventana.** Llama a "
                        + "`Lunge.prehit` antes y `wasHit` limpia el conjunto en el primer tick: el "
                        + "barrido vuelve a cobrar el mismo cuerpo y Retirada se vuelve el lunge "
                        + "normal con dos golpes");

        String lunge = readFile("src/main/java/com/cortes/combat/special/Lunge.java");
        assertTrue(lunge.contains("\n        wasHit(player).add(target);"),
                "**el golpe previo no se registra en el conjunto.** La firma de `prehit` seguiria "
                        + "ahi, compilaria y no haria nada -- y el cubo, centrado en el jugador y "
                        + "sin direccion, le cobraria otra vez al mismo cuerpo en el primer tick");

        // **Y la fraccion tiene que MULTIPLICAR, no solo existir.** Un 1,0 declarado y no aplicado
        // es una constante que nadie lee: el dia que se baje el numero en el playtest no hay donde
        // tocarlo, y lo que el jugador ve seria distinto de lo que el archivo dice. Es el mismo
        // shape que un canal con su consumidor muerto, que es lo que mas veces pago este proyecto.
        assertTrue(special.contains("* CombatEnchantRules.RETIRADA_FORWARD_HIT_SHARE;"),
                "**la fraccion de Retirada esta declarada y no se aplica**, asi que el golpe pegaria "
                        + "lo que diga `LungeDamage` y el numero del diseño no tendria efecto en el "
                        + "juego");

        // Y el cliente tiene que recibir la orden de invertir, no la vieja de dos argumentos.
        String motion = readFile("src/main/java/com/cortes/combat/client/LungeMotion.java");
        assertFalse(motion.contains("public static void begin(LocalPlayer player, int materialRank) {"),
                "**el impulso quedo sin la bandera de inversion**: el metodo viejo de dos argumentos "
                        + "compila, se ve correcto, y la marcha atras nunca sale para atras");
        assertTrue(motion.contains("double sign = retreating ? -1.0 : 1.0;"),
                "**y la inversion es el signo del impulso**, no de la mirada: voltearse para huir "
                        + "regalaria la espalda, que es exactamente lo que el encantamiento existe "
                        + "para no hacer");
        String input = readFile("src/main/java/com/cortes/combat/client/SpecialInputHandler.java");
        assertTrue(input.contains("LungeMotion.begin(player, tier, retreating);"),
                "**el cliente no le pasa la bandera al impulso**");

        assertEquals(1.0F, CombatEnchantRules.RETIRADA_FORWARD_HIT_SHARE, 1.0E-6,
                "**y la fraccion es 1,0 porque el golpe del frente NO es un bonus: es el golpe del "
                        + "lunge adelantado al press.** Una fraccion menor seria un nerf sobre un "
                        + "golpe que ya estaba pagado");
    }

/**
     * **Rey de las Moscas, y su cadena entera.**
     *
     * <p>Lo que importa no es que la nube exista sino que <b>se dibuje</b>: un EntityType sin
     * renderer no es una entidad invisible, es un NPE en el render thread, y eso se cayo en las
     * fuentes antes que en un cliente.</p>
     */
    @Test
    @DisplayName("Rey de las Moscas deja una nube que se dibuja y que lastima")
    void theFlyLordLeavesAWorkingCloud() {
        String arcabuz = readArcabuz();
        assertTrue(arcabuz.contains("CombatEnchantments.REY_DE_LAS_MOSCAS"),
                "**El disparo nunca pregunta por Rey de las Moscas**, asi que el encantamiento se "
                        + "puede poner en el arcabuz y el disparo hace lo de siempre");
        assertTrue(arcabuz.contains("com.cortes.combat.registry.ModEntities.MOB_CLOUD.get()"),
                "**El disparo no suelta la nube**");

        // **Y cambia la munición, que es su identidad entera.** Sin esto el encantamiento era el
        // mismo disparo con otro resultado: cuesta lo mismo, hay que fabricar lo mismo, y lo unico
        // que cambiaba era un detalle visual. Le paso en un playtest -- se puso el encantamiento,
        // se aprieto el boton cuarenta veces y las cuarenta salio "sin Firestone".
        assertTrue(arcabuz.contains("return AmmoProfile.of(ROTTEN_FLESH_AMMO, 1);"),
                "**Rey de las Moscas no cambia la munición**: sigue gastando Firestone, asi que el "
                        + "jugador tiene que craftear lo mismo y el encantamiento no compra nada");
        // Y el orden: el encantamiento se pregunta ANTES que el componente, porque es lo que el
        // jugador eligio poner y lo que el tooltip promete. La lectura va por la facade para que
        // la pata 1.20.1 la traduzca, asi que el guard nombra la puerta y no el mecanismo.
        assertTrue(arcabuz.indexOf("CombatEnchantments.REY_DE_LAS_MOSCAS) > 0")
                        < arcabuz.indexOf("WeaponData.ammoProfile"),
                "**El componente manda sobre el encantamiento**, y seria al reves: un arma que "
                        + "declarara su propia municion y tuviera el encantamiento gastaria la suya "
                        + "y no la que el jugador eligio");

        String cloud = readFile("src/main/java/com/cortes/combat/entity/MobCloud.java");
        assertTrue(cloud.contains("CombatEnchantRules.MOSCAS_DAMAGE"),
                "**La nube no lastima**: es un enjambre de moscas que no le hace nada a nadie");
        assertTrue(cloud.contains("MoscaParticles.swarm("),
                "**Y no suelta moscas**, asi que es una caja invisible y silenciosa");
        assertTrue(cloud.contains("if (age % DAMAGE_TICKS != 0)"),
                "**Y lastima cada tick** en vez de cada diez, que es un disparo que mata solo");

        // El renderer, que no dibuja nada y aun asi tiene que existir. EntityRenderDispatcher
        // dereferencia el renderer en shouldRender y en render SIN GUARDA de nulo, asi que un
        // EntityType sin renderer registrado no es una entidad invisible: es un NPE en el render
        // thread la primera vez que alguien mira hacia ahi.
        //
        // Se afirma por separado y no el emparejamiento exacto: casar la indentacion y el fin de
        // linea hace un guard que falla por una razon que no tiene nada que ver con lo que afirma
        // -- que en este repo es CRLF en unos archivos y LF en otros.
        String client = readFile("src/main/java/com/cortes/combat/client/CortesCombatClient.java");
        assertTrue(client.contains("ModEntities.MOB_CLOUD.get(),"),
                "**La nube no esta registrada como entidad**, asi que el disparo no tiene nada "
                        + "que soltar");
        assertTrue(client.contains("MobCloudRenderer::new);"),
                "**Nadie le registra un renderer a la nube**, y un EntityType sin renderer es un "
                        + "NPE en el cliente, no una entidad invisible");
    }

private static String read() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "attack",
                "CombatEngine.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

/**
     * The other file these hooks live in.
     *
     * <p>The parry and the lunge are specials, not swings, so their cooldowns are paid in
     * {@code SpecialHandler} and not in the engine. Reading it from here rather than from a second
     * test class keeps the "a hook with no caller" question in one place.</p>
     */
    private static String readSpecial() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "special",
                "SpecialHandler.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

/**
     * **Los tres bonus por objetivo llegan al motor, y salen de las reglas puras.**
     *
     * <p>El mismo agujero que los otros: la tabla puede estar perfecta y el hacha pegar igual. Y una
     * aserción sobre la forma: los tres se cobran por <b>un solo canal</b>, porque tres call sites
     * son tres lugares donde olvidarse de llamarlo.</p>
     */
    @Test
    @DisplayName("Punta Fina, Filo Astillado y Apuñalar llegan al motor, por un solo canal")
    void thePerTargetBonusesReachTheEngine() {
        String engine = read();

        for (String fn : new String[] {"puntaFina", "filoAstillado", "apunalar"}) {
            assertTrue(engine.contains("CombatEnchantRules." + fn + "("),
                    "**" + fn + " no tiene llamador.** El encantamiento existe, tiene archivo, tiene "
                            + "idioma, se puede poner en el arma -- y no hace nada. Es el modo de "
                            + "falla que este proyecto ya pago con el track BREAK del sable: el build "
                            + "queda verde");
        }
        assertTrue(engine.contains("enchanted + perTargetBonus("),
                "**el canal tiene que estar CONECTADO, no solo existir.** La funcion puede estar "
                        + "escrita, tener sus tres llamadas adentro y estar perfecta, y el bonus no "
                        + "llegar nunca al numero porque nadie la suma -- que es exactamente el bug "
                        + "del track BREAK del sable, un nivel mas arriba. Saboteado quitando la "
                        + "suma: el guard tiene que morir");
        assertTrue(engine.contains("fromBehind("),
                "y Apunalar necesita la geometria de las reglas puras, no una cuenta escrita al lado "
                        + "en el motor");
    }

/** Un archivo del repo, leido como texto: para los hooks que viven fuera del motor. */
    private static String readFile(String relative) {
        Path file = Path.of(relative);
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

/**
     * **Barredor: el nivel tiene que llegar al servidor Y al indicador.**
     *
     * <p>Es el unico encantamiento del proyecto con un <b>veto</b> escrito para el, el C4 del
     * documento de diseno: "alcance extendido: obliga al HUD del cono a releer el nivel; si se
     * olvida, <em>el indicador miente</em>". Asi que este guard no pregunta si el encantamiento
     * existe: pregunta por las dos mitades, y por <b>todos</b> los sitios que dibujan el cono.</p>
     */
    @Test
    @DisplayName("Barredor: el servidor agranda el barrido y los cuatro sitios de display lo dicen")
    void barredorReachesBothSides() {
        String special = readFile("src/main/java/com/cortes/combat/special/SpecialHandler.java");
        assertTrue(special.contains("HalberdSweep.reachFor(stats.reach(), barredor)"),
                "**el servidor no agranda el barrido**: el encantamiento existe, se puede poner en "
                        + "la alabarda, y el area no cambia");
        assertTrue(special.contains("CombatEnchantments.BARREDOR"),
                "y el nivel sale del stack que tiro el barrido");

        String air = readFile("src/main/java/com/cortes/combat/attack/MaceAir.java");
        assertTrue(air.contains("HalberdSweep.reachFor(shown, sweepLevel)"),
                "**y el indicador no lo dibuja.** Un alcance que crece y un crosshair que no lo dice "
                        + "es la mentira que el veto C4 existe para prevenir, y se reporta como 'no "
                        + "noto el encantamiento' y no como un bug");

        // **Y los cuatro, no uno.** El veto habla del HUD, pero el cono lo dibujan cuatro sitios y
        // el que se olvide es el que miente: el crosshair, los corchetes, `/cc cone` y `/cc hud`.
        List<String> blind = new ArrayList<>();
        for (String file : List.of("CombatAim.java", "CooldownBracketLayer.java",
                "ConeDebugRenderer.java", "HudGeometryDump.java")) {
            if (!readFile("src/main/java/com/cortes/combat/client/" + file).contains("barredorLevel(")) {
                blind.add(file);
            }
        }
        assertTrue(blind.isEmpty(),
                "**estos sitios siguen dibujando el cono viejo: " + blind + ".** El alcance del "
                        + "barrido crece con Barredor y el marcador tiene que crecer con el, o el "
                        + "jugador se cree fuera de rango de un barrido que lo alcanza");
    }

/** Y el arcabuz, donde vive la recarga que Pólvora Seca acorta. */
    private static String readArcabuz() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "special",
                "Arcabuz.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

/** Y el de la guardia, que es donde Contragolpe arma su ventana. */
    private static String readGuard() {        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "guard",
                "GuardHandler.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }
}
