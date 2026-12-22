package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import java.nio.charset.StandardCharsets;
import com.cortes.combat.boss.TargetScore;

/**
 * Los guards de cableado de `com/cortes/combat/warden`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class WardenWiringTest {

private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

private static String source(Path path) {
        return SourceCode.strip(path);
    }

private static final Path MIXIN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "mixin", "WardenEmissiveLayerMixin.java");

@Test
    @DisplayName("**el mixin del brillo esta en el cliente de las dos patas**")
    void theEmissiveMixinIsRegisteredOnBothLegs() throws Exception {
        for (String config : new String[] {
                Path.of("src", "main", "resources", "cortescombat.mixins.json").toString(),
                Path.of("src", "v120", "resources", "cortescombat.mixins.json").toString() }) {
            String json = Files.readString(Path.of(config));
            int client = json.indexOf("\"client\"");
            assertTrue(client >= 0, config + ": no hay bloque de cliente");
            assertTrue(json.substring(client).contains("\"WardenEmissiveLayerMixin\""),
                    config + ": el mixin del brillo no esta listado y no se aplica nunca");
        }
    }

/** La carpeta de vanilla que el mod pisa: `assets/minecraft`, no `assets/cortescombat`. (o_o) */
    private static final Path ROOT_wardenTextureOverride = Path.of("src", "main", "resources", "assets", "minecraft",
            "textures", "entity", "warden");

/** Pixeles con algo dibujado (alfa mayor que cero). (o_o) */
    private static int painted(BufferedImage art) {
        int count = 0;
        for (int x = 0; x < art.getWidth(); x++) {
            for (int y = 0; y < art.getHeight(); y++) {
                if ((art.getRGB(x, y) >>> 24) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

private static String text(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("archivo ilegible: " + path, e);
        }
    }

private static String source_sculkHearing(Path path) {
        return com.cortes.combat.support.SourceCode.strip(path);
    }

@ParameterizedTest(name = "{0} bloques -> {1}")
    @CsvSource({"8, 11", "16, 21"}

    )
    @DisplayName("**el radio entero se redondea para arriba para dar el 30 % o mas**")
    void theListenerRadiusRoundsUp(int base, int expected) {
        assertEquals(expected, SculkHearing.listenerRadius(base),
                base + " tiene que crecer un 30 % y no quedarse corto");
        assertTrue(SculkHearing.listenerRadius(base) >= base * 1.30D,
                "el redondeo para abajo seria menos de un 30 %");
    }

@Test
    @DisplayName("**los cinco listeners de sculk y el Warden estan en el mixin y en las dos listas**")
    void theSculkListenersAreScaledOnBothLegs() {
        String mixin = source_sculkHearing(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "SculkHearingMixin.java"));
        for (String target : new String[] {
                "Warden$VibrationUser",
                "SculkSensorBlockEntity$VibrationUser",
                "CalibratedSculkSensorBlockEntity$VibrationUser",
                "SculkShriekerBlockEntity$VibrationUser" }) {
            assertTrue(mixin.contains(target),
                    "el mixin no escala el listener " + target);
        }
        assertTrue(mixin.contains("method = \"getListenerRadius\"")
                        && mixin.contains("SculkHearing.listenerRadius("),
                "el mixin no escala la respuesta de getListenerRadius");
        String catalyst = source_sculkHearing(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "SculkCatalystHearingMixin.java"));
        assertTrue(catalyst.contains("SculkCatalystBlockEntity$CatalystListener")
                        && catalyst.contains("SculkHearing.listenerRadius("),
                "el catalizador de sculk tiene que escalar su radio en su propio mixin");
        for (String leg : new String[] { "main", "v120" }) {
            String json = text(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(json.contains("\"SculkHearingMixin\""),
                    leg + ": el mixin del oido no esta en cortescombat.mixins.json");
            assertTrue(json.contains("\"SculkCatalystHearingMixin\""),
                    leg + ": el mixin del catalizador no esta en cortescombat.mixins.json");
        }
    }

private static final Path ATTACKS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenAttacks.java");

@Test
    @DisplayName("**el salto, el clip y el corte azul estan cableados en las dos patas**")
    void theLeapAndTheAnimationAreWiredOnBothLegs() {
        String attacks = source(ATTACKS);

        assertTrue(attacks.contains("clawLeapStart(") && attacks.contains("clawLeapTick(")
                        && attacks.contains("tuning.clawLeapDamage()"),
                "la garra no despega, no vuela o no usa su dano de aterrizaje");
        assertTrue(attacks.contains("MobEffects.WEAKNESS"),
                "el garrazo no deja debilidad");
        assertTrue(attacks.contains("SlashSprite.CLAW_BLUE")
                        && attacks.contains("SlashParticles.sweep("),
                "el corte azul no se dibuja");
        assertTrue(attacks.contains("EntityAnimations.play(")
                        && attacks.contains("WardenAnimationIds.CLAW_LEAP"),
                "el aviso de la garra no manda su clip a la libreria de animaciones");

        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "textures", "particle", "claw_blue.png")),
                "falta el PNG del corte azul");
        String json = source(Path.of("src", "main", "resources", "assets", "cortescombat",
                "particles", "slash.json"));
        assertTrue(json.contains("claw_blue"),
                "el sprite azul no esta en la lista del atlas de particulas");
        String sprite = source(Path.of("src", "main", "java", "com", "cortes", "combat", "particle",
                "SlashSprite.java"));
        assertTrue(sprite.contains("\"claw_blue\""),
                "el sprite azul no esta en la lista de SlashSprite");

        Path animationsPath = Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "WardenAnimations.java");
        assertTrue(Files.exists(animationsPath), "falta la definicion de la garra");
        String animations = source(animationsPath);
        assertTrue(animations.contains("CLAW_LEAP")
                        && animations.contains("right_arm") && animations.contains("left_arm"),
                "la animacion de la garra no existe o no mueve una sola mano");
        assertTrue(animations.contains("EntityAnimationClips.register(")
                        && animations.contains("WardenAnimationIds.CLAW_LEAP"),
                "la definicion de la garra no se registra en la libreria");

        String client = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "CortesCombatClient.java"));
        assertTrue(client.contains("WardenAnimations.register()"),
                "el arranque del cliente no registra los clips del Warden");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("EntityAnimationRendererMixin"),
                    leg + ": el mixin generico de animaciones no esta en la lista de cliente");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("EntityAnimationPayload") && net.contains("handleEntityAnimation"),
                    leg + ": el payload de la libreria no esta registrado o no tiene handler");
            String server = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(server.contains("\"wardenClawLeapDamage\""),
                    leg + ": falta la clave del dano del garrazo");
            assertTrue(Files.exists(Path.of("src", leg, "java", "com", "cortes", "combat", "anim",
                            "EntityAnimationPayload.java")),
                    leg + ": falta el gemelo del payload de la libreria");
        }
    }

@Test
    @DisplayName("**la embestida gira con tope, rompe lo que tiene adelante y no frena por nadie**")
    void theChargeSteersSmashesAndDoesNotStop() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        int from = attacks.indexOf("private static boolean charge(");
        int to = attacks.indexOf("private static void steer(");
        assertTrue(from > 0 && to > from, "no se encuentra el cuerpo de la embestida");
        String body = attacks.substring(from, to);

        assertTrue(attacks.contains("WardenAim.steer(") && attacks.contains("CHARGE_TURN_DEGREES"),
                "la embestida perdio el giro con tope y se volvio teledirigida (o recta)");
        assertTrue(body.contains("smashAhead(level, warden)"),
                "la embestida no rompe lo que tiene adelante");
        assertTrue(attacks.contains("GameRules.RULE_MOBGRIEFING"),
                "la embestida rompe bloques aunque el servidor tenga el mobGriefing apagado");
        assertTrue(attacks.contains("CHARGE_BREAK_RESISTANCE")
                        && attacks.contains("getExplosionResistance()")
                        && attacks.contains("level.destroyBlock("),
                "no hay filtro de dureza: la embestida se comeria la obsidiana y el bedrock");
        assertTrue(!body.contains("WardenStore.infested("),
                "la embestida sigue salteando a los infestados: tiene que pasarles por encima");
        assertTrue(!body.contains("return true"),
                "la embestida se corta con el primer cuerpo que toca");
        assertTrue(!body.contains("invulnerableTime = 0"),
                "la embestida resetea la invulnerabilidad y cobra veinte veces por pasada");
        // **El ariete clava.** Lentitud II (amplificador 1) por sesenta ticks: el que sobrevive
        // queda frenado debajo del jefe, que es la ventana del cuerpo a cuerpo. (o_o)
        assertTrue(body.contains("MobEffects.MOVEMENT_SLOWDOWN, 60, 1"),
                "la embestida no deja lentitud II por tres segundos");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("charge()") && animations.contains("withLength(2.0F)"),
                "falta el clip de la embestida o su largo (aviso + carrera = 2 s)");
        assertTrue(animations.contains("EntityAnimationClips.register(WardenAnimationIds.CHARGE"),
                "el clip de la embestida no se registra en el arranque del cliente");
        assertTrue(attacks.contains("WardenAnimationIds.CHARGE"),
                "el aviso de la embestida no manda su clip");
    }

private static final Path ENGINE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenEngine.java");

private static final Path DAMAGE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenDamage.java");

@Test
    @DisplayName("**la barra de jefe, la huida y la salida de la tierra estan cableadas**")
    void theBossBarFlightAndRiseAreWired() {
        String engine = source(ENGINE);
        String bossBar = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenBossBar.java"));
        String horde = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenHorde.java"));
        String render = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "LivingEntityRenderMixin.java"));
        String build = source(Path.of("build.gradle"));

        assertTrue(bossBar.contains("ServerBossEvent") && bossBar.contains("BossBarColor.PURPLE"),
                "la barra de jefe no usa una ServerBossEvent violeta");
        assertTrue(engine.contains("WardenBossBar.show(") && engine.contains("WardenBossBar.hide("),
                "el motor no abre o no cierra la barra");
        assertTrue(engine.contains("scareTheLiving(") && engine.contains("tuning.fleeRadius()"),
                "los mobs no infestados no huyen del Warden");
        assertTrue(horde.contains("WardenEmergePayload") && horde.contains("setRiseUntil("),
                "la conversion o la invocacion no avisan la salida de la tierra");
        assertTrue(engine.contains("WardenStore.riseUntil("),
                "el servidor no congela al infestado mientras sale");
        assertTrue(render.contains("ClientEmerging.offset("),
                "el renderer no dibuja la salida de la tierra");
        assertTrue(build.contains("com/cortes/combat/net/WardenEmergePayload.java"),
                "la pata 1.20.1 no excluye el payload de salida: el gemelo choca o falta");

        for (String leg : new String[] { "main", "v120" }) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenBossBar.addPlayer(") && events.contains("WardenBossBar.hide(")
                            && events.contains("WardenBossBar.clearAll("),
                    leg + ": la barra no se agrega al entrar, ni se quita al morir o al parar");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenEmergePayload") && net.contains("handleWardenEmerge"),
                    leg + ": el payload de salida no esta registrado o no tiene handler");
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenFleeRadius\"") && config.contains("\"wardenFleeInterval\""),
                    leg + ": faltan las claves de la huida");
        }
    }

@Test
    @DisplayName("**los zarcillos son una entidad propia y el ataque ya no usa los colmillos del evoker**")
    void theTendrilWallIsItsOwnEntity() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertFalse(attacks.contains("EvokerFangs"),
                "el ataque volvio a los colmillos de vanilla: sin modelo propio ni golpe bajo");
        assertTrue(attacks.contains("SculkTendril tendril = ")
                        && attacks.contains("ModEntities.SCULK_TENDRIL.get()")
                        && attacks.contains("level.addFreshEntity(tendril)"),
                "el ataque no crea zarcillos propios");
        assertTrue(attacks.contains("lagged(warden.getTarget(), WardenAttack.SCULK_TENDRILS")
                        && attacks.contains("tuning.tendrilDamage()"),
                "la linea no apunta a la posicion vieja o no cobra el dano del balance");
        assertTrue(attacks.contains("Math.sin(index * 1.35D) * TENDRIL_ZIGZAG"),
                "la linea perdio el zigzag y volvio a ser una regla");
        // **Mas comunes, mas largos, mas rapidos y con mas homing.** Los cuatro numeros que el
        // playtest pidio mover viven en un bloque del codigo y ninguno falla en silencio: una pared
        // corta se ve corta, una lenta se siente lenta y un homing flojo se esquiva caminando. (o_o)
        assertTrue(attacks.contains("TENDRIL_MAX = 28"),
                "la pared quedo corta de brotes para treinta bloques");
        assertTrue(attacks.contains("TENDRIL_STAGGER = 1"),
                "la fila sigue saliendo lenta: dos ticks por brote");
        assertTrue(attacks.contains("TENDRIL_HOMING = 0.72F"),
                "el homing volvio a ser demasiado sutil");
        assertTrue(attacks.contains("TENDRIL_ZIGZAG = 1.25D"),
                "el zigzag quedo demasiado apretado");
        assertTrue(attacks.contains("TENDRIL_STEP = 2.5D"),
                "los brotes volvieron a salir pegados: el zarcillo crecio un 25 % y la separacion no");
        // **La rafaga.** De una a cinco paredes, en abanico, y hasta un 50 % mas de rango con la
        // vida baja. Es la misma escalada que el vomito, con la secuencia mucho mas rapida. (o_o)
        assertTrue(attacks.contains("TENDRIL_WALLS_MAX = 5"),
                "la rafaga de zarcillos no llega a cinco paredes");
        assertTrue(attacks.contains("TENDRIL_FAN_DEGREES = 7.0D"),
                "las paredes se pisan: sin abanico la rafaga es una sola linea repetida");
        assertTrue(attacks.contains("WardenRules.volleyCount(health, 1, TENDRIL_WALLS_MAX"),
                "la cantidad de paredes no escala con la vida");
        assertTrue(attacks.contains("WardenRules.tendrilRange(health, attack.unlockRatio())"),
                "el rango de la pared no crece con la vida");
        assertTrue(attacks.contains("flat.length() + TENDRIL_OVERSHOOT"),
                "la pared vuelve a terminar en los pies del jugador: le falta la cola");
        assertTrue(attacks.contains("SoundEvents.SCULK_CLICKING")
                        && attacks.contains("SoundEvents.WARDEN_TENDRIL_CLICKS")
                        && attacks.contains("SoundEvents.SCULK_BLOCK_CHARGE"),
                "el aviso y el brote perdieron las dos capas de sonido (sculk + vanilla)");

        // **El trabajo de la Trombosis vive en el efecto.** Corre o salta: se pregunta cada pulso;
        // un dote ciego cobraria tambien al jugador quieto. El gemelo de 1.20.1 solo cambia la
        // firma del tick. (o_o)
        for (String leg : new String[] { "main", "v120" }) {
            String effect = source(Path.of("src", leg, "java", "com", "cortes", "combat", "effect",
                    "TrombosisEffect.java"));
            assertTrue(effect.contains("isSprinting()") && effect.contains("!entity.onGround()"),
                    leg + ": la Trombosis no cobra al correr o saltar");
            assertTrue(effect.contains("INTERVAL_TICKS = 10"),
                    leg + ": el pulso de la Trombosis no es de medio segundo");
        }

        for (String leg : new String[] { "main", "v120" }) {
            Path entity = Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkTendril.java");
            assertTrue(Files.exists(entity), leg + ": falta la entidad del zarcillo");
            String tendril = source(entity);
            assertTrue(tendril.contains("defineSynchedData"),
                    leg + ": la entidad no cubre la firma de datos sincronizados de su pata");
            assertTrue(tendril.contains("ModEffects.trombosis()")
                            && tendril.contains("TROMBOSIS_TICKS = 100")
                            && !tendril.contains("MOVEMENT_SLOWDOWN"),
                    leg + ": el golpe no deja Trombosis de cinco segundos (o volvio a frenar)");
            String effect = source(Path.of("src", leg.equals("main") ? "main" : "v120", "java",
                    "com", "cortes", "combat", "registry", "ModEffects.java"));
            assertTrue(effect.contains("TROMBOSIS") && effect.contains("trombosis()"),
                    leg + ": el efecto Trombosis no esta registrado o no tiene fachada");
            assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                    "textures", "mob_effect", "trombosis.png")),
                    "falta el sprite template de la Trombosis");
            assertTrue(tendril.contains("JUMP_CLEAR") && tendril.contains("victim.getY() >"),
                    leg + ": el golpe perdio el veredicto por los pies y ya no se salta");
            assertTrue(tendril.contains("WardenStore.infested(victim)"),
                    leg + ": el zarcillo lastima a los infestados del Warden");
            assertTrue(tendril.contains("ModSounds.SCULK_TENDRIL_EMERGE"),
                    leg + ": el brote no toca el golpe de salida propio");

            String registry = source(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "registry", "ModEntities.java"));
            assertTrue(registry.contains("sculk_tendril") && registry.contains("SculkTendril::new"),
                    leg + ": el tipo del zarcillo no esta registrado");

            String client = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(client.contains("SCULK_TENDRIL.get()")
                            && client.contains("SculkTendrilRenderer::new"),
                    leg + ": el cliente no dibuja el zarcillo");
            assertTrue(client.contains("registerLayerDefinition(")
                            && client.contains("SculkTendrilModel.LAYER"),
                    leg + ": falta la capa del modelo, y sin ella el cliente revienta al hornear");

            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenTendrilDamage\""),
                    leg + ": falta la clave del dano del zarcillo");
            assertFalse(config.contains("wardenClawDamage"),
                    leg + ": quedo la clave vieja del barrido de garra, que ya nadie lee");
        }
    }

@Test
    @DisplayName("**el eco se fue: el vomito se planta, apunta al punto viejo y escupe un gob**")
    void theVomitReplacedTheEcho() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        String table = source(ROOT.resolve("warden/WardenAttack.java"));

        assertFalse(attacks.contains("BLINDING_ECHO") || table.contains("BLINDING_ECHO"),
                "quedo el eco cegador: la fase 6 lo reemplaza por el vomito");
        assertTrue(table.contains("SCULK_VOMIT"), "no existe el ataque del vomito");
        assertTrue(attacks.contains("case SCULK_VOMIT ->"), "el ataque no esta cableado");
        assertTrue(attacks.contains("WardenAnimationIds.VOMIT"),
                "el aviso del vomito no manda su clip");
        assertTrue(attacks.contains("gob.spit(chest(warden), aim)")
                        && attacks.contains("ModEntities.SCULK_GOB.get()"),
                "el vomito no escupe el gob, o no sale del pecho del Warden");
        assertTrue(attacks.contains("lagged(target, WardenAttack.SCULK_VOMIT, true)"),
                "el gob no apunta a la posicion vieja: seria imposible de esquivar");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("vomit()")
                        && animations.contains("EntityAnimationClips.register(WardenAnimationIds.VOMIT"),
                "falta el clip del vomito o no se registra");
    }

private static final Path HORDE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenHorde.java");

@Test
    @DisplayName("**el tinte de los infestados viaja al cliente y el cliente lo consulta en el render**")
    void theTintIsWiredOnBothLegs() {
        String horde = source(HORDE);
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "LivingEntityRenderMixin.java"));
        String cleanup = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "ClientWorldCleanup.java"));
        String build = source(Path.of("build.gradle"));

        assertTrue(horde.contains("new WardenInfestPayload("),
                "nadie manda el id del infestado: el cliente no puede pintarlo");
        assertTrue(horde.contains("CombatPackets.sendToPlayersTrackingEntity("),
                "el aviso del tinte no llega a los que ven a la criatura");
        assertTrue(mixin.contains("ClientInfested.is(") && mixin.contains("SculkFlowBuffer("),
                "el renderer no pregunta por el infestado o no envuelve el buffer");
        assertTrue(mixin.contains("entityTranslucentEmissive(")
                        && mixin.contains("sculk_coat.png") && mixin.contains("sculk_veins.png"),
                "el recubrimiento no usa las texturas del bloque de sculk");
        assertTrue(mixin.contains("SculkCoating.coat(") && mixin.contains("SculkCoating.veins("),
                "la capa y las venas no tienen su pulso");
        assertTrue(cleanup.contains("ClientInfested.clear()"),
                "los ids del mundo viejo sobreviven al cambio de mundo");
        assertTrue(build.contains("com/cortes/combat/net/WardenInfestPayload.java"),
                "la pata 1.20.1 no excluye el payload de 1.21.1: el gemelo choca o falta");

        for (String leg : new String[] { "main", "v120" }) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("PlayerEvent.StartTracking")
                            && events.contains("new WardenInfestPayload("),
                    leg + ": el que empieza a trackear no recibe el tinte de un infestado viejo");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenInfestPayload") && net.contains("handleWardenInfest"),
                    leg + ": el payload del tinte no esta registrado o no tiene handler");
        }
    }

private static int count(String text_wardenBrainWiring, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = text_wardenBrainWiring.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }

private static Path warden(String name) {
        return Path.of("src", "main", "java", "com", "cortes", "combat", "warden", name + ".java");
    }

@Test
    @DisplayName("**la musica esta cableada en las dos patas**: registro, tick del cliente, loop y las dos pistas")
    void theMusicIsWiredOnBothLegs() {
        String music = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "WardenMusicClient.java"));
        assertTrue(music.contains("isLooping()"), "la pista no esta en loop");
        assertTrue(music.contains("warden_music_calm") && music.contains("warden_music_boss"),
                "no estan las dos pistas (calma y jefe)");
        assertTrue(music.contains("fadeTo("), "no hay crossfade entre las dos pistas");
        assertTrue(music.contains("SoundSource.MUSIC"), "la musica no usa el canal de musica");

        String build = source(Path.of("build.gradle"));
        assertTrue(build.contains("com/cortes/combat/net/WardenMusicPayload.java"),
                "el payload de musica no tiene gemelo en la pata 1.20.1");

        for (String leg : new String[] { "main", "v120" }) {
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenMusicPayload") && net.contains("handleWardenMusic"),
                    leg + ": el payload de musica no esta registrado o no tiene handler");
            String tasks = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java"));
            assertTrue(tasks.contains("WardenMusicClient.tick("),
                    leg + ": el cliente no tickea la musica (nunca sonaria)");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenMusicPayload") && events.contains("StartTracking"),
                    leg + ": el que empieza a trackear un Warden no recibe su estado de musica");
        }
    }

@Test
    @DisplayName("**el aggro sangra fuera del radio de presion**: la presencia lejana ya no lo sostiene para siempre")
    void theAggroBleedsUnlessThePlayerIsPressing() {
        String engine = source(warden("WardenEngine"));

        // **La mitad del bug era el reloj de la gracia.** La presencia a cincuenta bloques
        // recargaba `playerCalm` cada segundo, y el medidor no bajaba nunca. (o_o)
        assertFalse(engine.contains("playerNear"),
                "volvio la presencia a secas: el aggro se queda pegado mientras el jugador este en el rango");
        assertTrue(engine.contains("tuning.aggroPressBlocks()"),
                "la gracia no se pregunta por el radio de presion");
        assertTrue(engine.contains("boolean noise = distanceSqr <= hearingSqr && isNoisy(player);"),
                "el ruido dejo de contar como sostener el medidor");
        assertTrue(engine.contains("if (distanceSqr <= pressSqr || noise)"),
                "ni la presion ni el ruido sostienen la gracia: el aggro baja estando encima");
        // **Y la otra mitad: el sangrado tiene que verse.** Un paso cada medio segundo, y la gracia
        // de tres segundos: baja lento pero empieza enseguida. (o_o)
        assertTrue(engine.contains("DECAY_INTERVAL = 10"),
                "el aggro no baja de a un punto cada medio segundo");
        assertEquals(0, WardenRules.decayAggro(3, 3), "el sangrado no llega a cero");
        assertEquals(100, WardenRules.decayAggro(100, 0), "un sangrado de cero no puede tocar el medidor");

        // **El Warden siente el paso propio a menos de 1.5 bloques**, con el input del cliente:
        // rotar la camara no cuenta y un empujon ajeno tampoco. (o_o)
        assertTrue(engine.contains("WardenRules.feelsMovement(")
                        && engine.contains("WardenMoveInput.selfMoving(")
                        && engine.contains("FEEL_MOVE_THREAT"),
                "el Warden no siente el paso propio del jugador a corta distancia");
        assertEquals(34, WardenRules.FEEL_MOVE_THREAT,
                "tres muestreos de 34 llenan los 100 de aggro en unos 3 s");
        String moveInput = source(warden("WardenMoveInput"));
        assertTrue(moveInput.contains("selfMoving(") && moveInput.contains("setMoving(")
                        && moveInput.contains("clear("),
                "el input de movimiento no distingue paso propio de empujon ajeno");
        assertTrue(WardenRules.feelsMovement(0.25D, true),
                "moverse a menos de 1.5 bloques tiene que contar");
        assertFalse(WardenRules.feelsMovement(0.25D, false),
                "un empujon ajeno o estar quieto no cuenta");
        assertFalse(WardenRules.feelsMovement(2.25D, true),
                "a 1.5 bloques o mas ya no cuenta");
        // **El input de a pie no viaja en vanilla**: lo manda nuestro payload de bordes.
        String mover = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "WardenMoveClient.java"));
        assertTrue(mover.contains("player.xxa") && mover.contains("player.zza")
                        && mover.contains("new WardenMovePayload("),
                "el cliente no manda su movimiento propio");
        for (String leg : new String[] { "main", "v120" }) {
            String tasks = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java"));
            assertTrue(tasks.contains("WardenMoveClient.tick("),
                    leg + ": el cliente no lee el movimiento propio");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenMovePayload") && net.contains("WardenMoveInput.setMoving("),
                    leg + ": el payload del movimiento propio no esta cableado");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenMoveInput.clear(")
                            && events.contains("WardenMoveInput.clearAll("),
                    leg + ": el estado de movimiento no se limpia al salir");
            String cfg = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertFalse(cfg.contains("ServerPlayerInputMixin"),
                    leg + ": el mixin viejo no recibia input del cliente a pie");
        }
    }

@Test
    @DisplayName("**el corazon late al ritmo del aggro y esta cableado en las dos patas**")
    void theHeartbeatFollowsTheAggro() {
        String heartbeat = source(Path.of("src", "main", "java", "com", "cortes", "combat",
                "client", "WardenHeartbeatClient.java"));
        assertTrue(heartbeat.contains("SLOW_TICKS = 64"),
                "el latido calmo no es mas lento que el de vanilla (40)");
        assertTrue(heartbeat.contains("FAST_TICKS = 14") && heartbeat.contains("AGGRO_MAX"),
                "el latido no escala con el aggro");
        assertTrue(heartbeat.contains("WardenAggroPayload.VANILLA")
                        || heartbeat.contains("aggro < 0"),
                "sin dato no vuelve al reloj de vanilla: el rework apagado latiria distinto");
        assertTrue(heartbeat.contains("getClientAngerLevel()"),
                "el respaldo no es la cuenta de vanilla");

        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenHeartbeatMixin.java"));
        assertTrue(mixin.contains("getHeartBeatDelay()I"),
                "el mixin no redirige la pregunta del reloj: no cambia nada");
        assertTrue(mixin.contains("WardenHeartbeatClient.delay("),
                "el mixin no consulta nuestro aggro");
        assertTrue(heartbeat.contains("SINCE_BEAT") && heartbeat.contains("since >= target"),
                "el latido vuelve al modulo sobre un intervalo cambiante y se salta el tramo rapido");

        String build = source(Path.of("build.gradle"));
        assertTrue(build.contains("com/cortes/combat/net/WardenAggroPayload.java"),
                "el payload del aggro no tiene gemelo en la pata 1.20.1");

        for (String leg : new String[] { "main", "v120" }) {
            String cfg = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(cfg.contains("WardenHeartbeatMixin"),
                    leg + ": el mixin del latido no esta en la config");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenAggroPayload") && net.contains("handleWardenAggro"),
                    leg + ": el aggro no esta registrado o no tiene handler");
            String tasks = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java"));
            assertTrue(tasks.contains("WardenHeartbeatClient.tick("),
                    leg + ": el cliente no limpia el mapa del latido (fuga de ids)");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("new WardenAggroPayload("),
                    leg + ": el que empieza a trackear un Warden no recibe su latido");
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenAggroPress\"") && config.contains("WARDEN_AGGRO_PRESS"),
                    leg + ": falta la clave del radio de presion");
        }
        String cleanup = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "ClientWorldCleanup.java"));
        assertTrue(cleanup.contains("WardenHeartbeatClient.clear()"),
                "un cambio de mundo deja el aggro del anterior");
    }

private static final Path MIND = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenMind.java");

private static final Path CLIENT = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "WardenMindClient.java");

@Test
    @DisplayName("**el control mental viaja y lo ejecuta el cliente, en las dos patas**")
    void theMindControlIsWiredOnBothLegs() {
        String attacks = source(ATTACKS);
        String mind = source(MIND);
        String client = source(CLIENT);
        String build = source(Path.of("build.gradle"));

        assertTrue(attacks.contains("warden.hasLineOfSight(player)"),
                "el haz tiene que preguntar por la cobertura antes de atrapar");
        assertTrue(attacks.contains("WardenEngine.attackable(player)"),
                "un creativo o espectador no puede quedar atrapado");
        assertTrue(attacks.contains("WardenMind.apply(player"),
                "el disparo no aplica el control: el haz queda de adorno");
        assertFalse(attacks.contains("damageSources().sonicBoom"),
                "el sonic del jefe volvio a hacer dano: el control es la habilidad, no el rayo");
        assertTrue(mind.contains("new WardenMindPayload(") && mind.contains("CombatPackets.sendToPlayer("),
                "el estado del control no llega al cliente");
        assertTrue(client.contains("onMovementInput") && client.contains("input.forwardImpulse")
                        && client.contains("player.setYRot("),
                "el cliente no mueve el cuerpo ni la camara");
        assertTrue(build.contains("com/cortes/combat/net/WardenMindPayload.java"),
                "la pata 1.20.1 no excluye el payload de 1.21.1: el gemelo choca o falta");

        for (String leg : new String[] { "main", "v120" }) {
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenMindPayload") && net.contains("handleWardenMind"),
                    leg + ": el payload del control no esta registrado o no tiene handler");
            String tasks = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java"));
            assertTrue(tasks.contains("WardenMindClient.tick("),
                    leg + ": el reloj del cliente no avanza");
            String setup = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(setup.contains("register(WardenMindClient.class)"),
                    leg + ": la clase del evento no esta en el bus del cliente");
        }
    }

private static final Path DEATH = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenDeath.java");

/** Texto crudo, para los JSON de mixins: no son Java y no hay comentarios que sacar. (o_o) */
    private static String text_wardenBrainWiring(Path path) {
        try {
            return java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("archivo ilegible: " + path, e);
        }
    }

@Test
    @DisplayName("**el cadaver espera el show**: el contador de muerte se congela en las dos puntas")
    void theCorpseWaitsForTheRequiem() {
        String engine = source(ENGINE);
        String death = source(DEATH);
        String common = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenDeathMixin.java"));
        String client = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenDeathClientMixin.java"));
        String mainMixins = text_wardenBrainWiring(Path.of("src", "main", "resources",
                "cortescombat.mixins.json"));
        String v120Mixins = text_wardenBrainWiring(Path.of("src", "v120", "resources",
                "cortescombat.mixins.json"));

        // **El servidor congela por el estado y el cliente por el clip.** El NBT no viaja al
        // cliente y el clip no existe en el servidor: cada punta pregunta lo que tiene. (o_o)
        assertTrue(common.contains("tickDeath()V") && common.contains("WardenStore.deathUntil(warden)")
                        && common.contains("callback.cancel()"),
                "el mixin del servidor no congela el contador de muerte del cadaver");
        assertTrue(client.contains("tickDeath()V")
                        && client.contains("EntityAnimationClient.isPlaying(warden, WardenAnimationIds.DEATH)")
                        && client.contains("callback.cancel()"),
                "el cliente tira el cuerpo de costado a los veinte ticks aunque el requiem siga");
        // **Y los dos tienen que estar listados.** Un mixin escrito y no declarado no se aplica y
        // nadie se entera. (o_o)
        for (String json : new String[] {mainMixins, v120Mixins}) {
            assertTrue(json.contains("WardenDeathMixin"), "falta el mixin comun en un mixins.json");
            assertTrue(json.contains("WardenDeathClientMixin"), "falta el mixin del cliente");
        }
        // **El motor pregunta por el requiem ANTES de elegir ataque.** Si la puerta queda despues,
        // un cadaver sigue eligiendo ataques durante los cuatro segundos del show. (o_o)
        int gate = engine.indexOf("WardenDeath.tick(level, warden)");
        int phase = engine.indexOf("WardenPhase phase = WardenStore.phase(warden);", gate);
        assertTrue(gate > 0 && phase > gate,
                "el motor no tickea el requiem antes de la fase, o no lo tickea en absoluto");
        assertTrue(engine.contains("WardenDeath.start(level, warden)"),
                "morir no arranca el requiem: no hay show");
        // **El que lo retira es el requiem, no vanilla.** El contador nunca llega a veinte. (o_o)
        assertTrue(death.contains("warden.remove(Entity.RemovalReason.KILLED)"),
                "nadie retira el cadaver: queda congelado para siempre");
        assertTrue(death.contains("WardenStore.setDeathUntil(warden, 0L)"),
                "el reloj no se limpia: un cadaver recargado repetiria el show");
        // Y el premio: bastante mas que los cinco de vanilla, en tandas para que sea una lluvia.
        assertTrue(death.contains("ExperienceOrb.award(level, spot, perWave)"),
                "el jefe no suelta experiencia extra al terminar el requiem");
        assertTrue(death.contains("REQUIEM_XP = 320"), "el premio no es 'bastante': no son 320");
    }

@Test
    @DisplayName("**el ballestero pega de cerca, la crisalida reclama el piso y el acarreador mueve**")
    void theThreeNewRolesAreWired() {
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        // **El ballestero.** Sin ballesta no tiene NINGUNA meta de ataque en vanilla.
        assertTrue(horde.contains("Items.CROSSBOW"),
                "el pillager vuelve a salir desarmado: no puede hacer nada");
        assertTrue(engine.contains("tickSwarmCrossbow(") && engine.contains("CROSSBOW_KEEP"),
                "el ballestero no mantiene su distancia de tres bloques");

        // **La crisalida.** La mecha de vanilla se apaga todos los ticks o explota igual.
        assertTrue(engine.contains("tickCradle(") && engine.contains("setSwellDir(-1)"),
                "el creeper infestado conserva la mecha de vanilla: es un creeper mejorado");
        assertTrue(engine.contains("CRADLE_TICKS") && engine.contains("cradlePulse("),
                "el creeper no carga antes de reventar");
        // **La crisalida ya no se clava: persigue mientras carga.** El playtest la reporto como
        // una torreta que se rodea y se mata. Lo que la vuelve una amenaza es que se te pegue. (o_o)
        int cradleStart = engine.indexOf("private static void tickCradle");
        int cradleEnd = engine.indexOf("private static void cradleRing");
        assertTrue(cradleStart >= 0 && cradleEnd > cradleStart,
                "no se encontro el cuerpo de la crisalida");
        String cradle = engine.substring(cradleStart, cradleEnd);
        assertFalse(cradle.contains("setNoAi(true)"),
                "el creeper volvio a congelarse: es una torreta, no una crisalida");
        assertFalse(cradle.contains("getNavigation().stop()"),
                "la carga le vuelve a cortar la navegacion: no persigue");
        assertTrue(cradle.contains("setNoAi(false)"),
                "falta el salvavidas del creeper que quedo clavado por la version anterior");
        assertTrue(engine.contains("CRADLE_SLOW") && engine.contains("MOVEMENT_SLOWDOWN"),
                "el creeper que persigue carga a la misma velocidad que sin cargar");
        assertTrue(engine.contains("creeper.setTarget(player)"),
                "la crisalida se enciende pero no elige a quien perseguir");
        assertTrue(engine.contains("removeEffect(MobEffects.MOVEMENT_SLOWDOWN)"),
                "el freno de la carga no se va con el pulso: el creeper queda lento para siempre");
        // **El rango sube con la conducta**: el pulso tiene que perdonar que el cuerpo se mueva. (o_o)
        assertTrue(engine.contains("CRADLE_TRIGGER = 4.0D"),
                "la crisalida se enciende a la distancia vieja: 4 es estar cerca del jugador");
        assertTrue(engine.contains("CRADLE_RADIUS = 4.5D"),
                "el pulso perdio el rango extra que compensa el movimiento");
        // **Y ya no es tan lenta.** Slowness V la dejaba sin alcanzar ni al que camina; Slowness II
        // la vuelve una persecucion que hay que correr. (o_o)
        assertTrue(engine.contains("CRADLE_SLOW = 2"),
                "la crisalida volvio a arrastrarse mientras carga");
        // **La mecha de vanilla tiene que estar cerrada en las DOS puertas.** El tick del motor
        // corre antes que la IA; sin el mixin, `SwellGoal` reenciende la mecha y a veces revienta
        // como un creeper normal. (o_o)
        assertTrue(Files.exists(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "CreeperSwellMixin.java")), "falta el mixin que apaga la mecha del infestado");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("CreeperSwellMixin"),
                    leg + ": el mixin de la mecha no esta en la lista");
        }
        assertTrue(engine.contains("MobEffects.DARKNESS"),
                "el pulso de la crisalida no deja oscuridad");
        assertTrue(engine.contains("WardenHorde.plantSensor("),
                "la crisalida no siembra sensores");
        assertFalse(engine.contains("createExplosion("),
                "la crisalida volvio a ser una explosion de verdad");

        // **El acarreador.**
        assertTrue(engine.contains("tickCarrier(") && engine.contains("CARRIER_COOLDOWN"),
                "el enderman no acarrea al enjambre o no tiene reloj");
        assertTrue(engine.contains("load.randomTeleport("),
                "el acarreador no mueve a un infestado cerca del jugador");
        assertTrue(engine.contains("staredAt(") && engine.contains("getViewVector(1.0F)"),
                "mirar al acarreador no lo frena: perdio la contra de su bicho");
    }

@Test
    @DisplayName("**illagers, golems, evoker y aggro de mobs estan cableados en el motor**")
    void alliesAndMobAggroAreWired() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));
        String allies = source(ROOT.resolve("warden/WardenIllagers.java"));
        String scare = engine.substring(engine.indexOf("private static void scareTheLiving("),
                engine.indexOf("private record Cue("));
        assertTrue(scare.contains("IronGolem") && scare.contains("AbstractIllager"),
                "los golems o los illagers volvieron a huir con la manda generica");
        assertTrue(engine.contains("WardenIllagers.tick(") && engine.contains("ILLAGER_TICK_INTERVAL"),
                "el motor no corre el grupo de illagers");
        assertTrue(engine.contains("phase.mobAggro() > 0")
                        && engine.contains("source.getEntity() instanceof Mob attacker")
                        && engine.contains("focus(warden, attacker)")
                        && engine.contains("withMobAggro(WardenRules.AGGRO_MAX)"),
                "un mob que pega al Warden no activa su aggro ni lo toma de objetivo en el acto");
        // **La furia vanilla es la puerta de la actividad FIGHT.** Si es cero, el cerebro borra
        // el ATTACK_TARGET en el tick siguiente; el foco la sube a 100 y el mixin la deja pasar
        // para mobs (solo cancela al jugador en el escondite). (o_o)
        assertTrue(engine.contains("increaseAngerAt(target, 100")
                        && engine.contains("warden.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target)"),
                "focus no enoja de verdad al Warden: FIGHT le borra el objetivo al mob");
        String behavior = source(ROOT.resolve("mixin/WardenBehaviorMixin.java"));
        assertTrue(behavior.contains("entity instanceof Player") && behavior.contains("target instanceof Player"),
                "el mixin sigue cancelando la furia/objetivo de mobs en el escondite");
        assertTrue(allies.contains("AbstractIllager") && allies.contains("setTarget(warden)"),
                "el grupo sano no ataca al Warden");
        assertTrue(allies.contains("protectedByEvoker(") && allies.contains("clearInfested(")
                        && allies.contains("EVOKER_CAST_SPELL")
                        && allies.contains("instanceof Evoker"),
                "el evoker no cura ni da inmunidad a los illagers infestados");
        assertTrue(horde.contains("WardenIllagers.groupFights(")
                        && horde.contains("WardenIllagers.protectedByEvoker(")
                        && horde.contains("mob instanceof Raider"),
                "infectMobs se sigue comiendo a los illagers del grupo o del aura del evoker");
        // **Voladores: no se persiguen ni se excava por ellos; solo si estan cerca.**
        assertTrue(horde.contains("FLYING_PREY_RADIUS = 8.0D")
                        && horde.contains("isFlying(")
                        && horde.contains("FlyingMob")
                        && horde.contains("mob.getNavigation() instanceof FlyingPathNavigation"),
                "WardenHorde no reconoce ni limita a los mobs voladores");
        assertTrue(engine.contains("WardenHorde.isFlying(currentMob)")
                        && engine.contains("WardenHorde.FLYING_PREY_RADIUS")
                        && engine.contains("phase.attack().isNone() && !flying"),
                "el Warden sigue persiguiendo/excavando por un mob volador");
        // **Illagers: infectables salvo el Evoker, y solo por conversion (no en la horda).**
        assertTrue(horde.contains("INFECTABLE_ILLAGERS") && horde.contains("EntityType.VINDICATOR")
                        && horde.contains("EntityType.ILLUSIONER")
                        && horde.contains("EntityType.WITCH")
                        && horde.contains("EntityType.RAVAGER")
                        && horde.contains("!(mob instanceof Evoker)"),
                "faltan los illagers infectables o el Evoker no es inmune");
        assertTrue(horde.contains("roster.contains(mob.getType())")
                        && horde.contains("INFECTABLE_ILLAGERS.contains(mob.getType())"),
                "los infectables extra tienen que seguir siendo SOLO de conversion");
        // **Un infestado nunca ataca a su Warden (ni a otro infestado).**
        assertTrue(horde.contains("mob.setTarget(null);"),
                "la conversion no borra el objetivo anterior del illager");
        assertTrue(engine.contains("mob.getTarget() instanceof Warden")
                        && engine.contains("WardenStore.infested(mob.getTarget())"),
                "un infestado puede seguir con el Warden (o un aliado) como objetivo");
        // **Pistas**: primera certera y despues aggro; mas frecuentes con aggro.
        assertTrue(engine.contains("WardenStore.firstHintDone(warden)")
                        && engine.contains("WardenRules.poiDistance(aggro, tuning, firstHint)")
                        && engine.contains("WardenRules.poiInterval(phase.aggro())")
                        && engine.contains("setFirstHintDone(warden, false)"),
                "las pistas no dependen del aggro ni regalan la primera certera");
        // **Sonidos fuertes + racha + emision**.
        assertTrue(engine.contains("onPlayerSound(ServerLevel level, Player player, int baseThreat)")
                        && engine.contains("WardenRules.soundStreak(")
                        && engine.contains("WardenRules.soundThreat(")
                        && engine.contains("gainPlayerThreat(")
                        && engine.contains("onHardFall(")
                        && engine.contains("onExplosionNoise(")
                        && engine.contains("clearSoundHistory()")
                        && engine.contains("signalHeardSound(")
                        && engine.contains("SoundEvents.WARDEN_LISTENING_ANGRY")
                        && engine.contains("getLookControl().setLookAt(x, y + 0.5D, z"),
                "falta el sistema de sonidos con racha o la senal visible del Warden");
        String arcabuz = source(Path.of("src/main/java/com/cortes/combat/special/Arcabuz.java"));
        String colimador = source(Path.of("src/main/java/com/cortes/combat/special/Colimador.java"));
        assertTrue(arcabuz.contains("shotNoise(level, player)")
                        && arcabuz.contains("SOUND_ARCABUZ_RELOAD_THREAT")
                        && arcabuz.contains("GameEvent.ITEM_INTERACT_FINISH")
                        && arcabuz.contains("GameEvent.PROJECTILE_SHOOT")
                        && colimador.contains("SOUND_COLIMADOR_SHOT_THREAT")
                        && colimador.contains("SOUND_LENS_INSTALL_THREAT")
                        && colimador.contains("GameEvent.ITEM_INTERACT_FINISH"),
                "recargar/colocar lente no emite sonido ni los disparos alimentan al Warden");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("onHardFall(level, player")
                            && events.contains("onExplosionNoise(")
                            && events.contains("clearSoundHistory()"),
                    leg + ": los eventos de sonido del Warden no estan cableados");
        }
        // **Shriekers: 30 % invocables y solo los nuevos.**
        assertTrue(horde.contains("SHRIEKER_SUMMON_CHANCE = 0.30D")
                        && horde.contains("CAN_SUMMON")
                        && horde.contains("shriekersAround("),
                "los shriekers sembrados no llevan can_summon al 30 %");
        assertFalse(engine.contains("WardenStore.clearInfested("),
                "la curacion deberia vivir en WardenIllagers, no en el motor");
        for (String leg : new String[]{"main", "v120"}) {
            String command = source(Path.of("src", leg, "java", "com", "cortes", "combat", "command",
                    "CortesCommand.java"));
            assertTrue(command.contains("literal(\"warden\")")
                            && command.contains("WardenDebug.toggle(")
                            && command.contains("WardenDebug.lines("),
                    leg + ": falta el comando /cc warden (toggle + foto)");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenDebug.tick(level, warden)"),
                    leg + ": el tick del Warden no actualiza el debug vivo");
        }
        String debug = source(ROOT.resolve("warden/WardenDebug.java"));
        assertTrue(debug.contains("ClientboundSetActionBarTextPacket")
                        && debug.contains("getActiveNonCoreActivity")
                        && debug.contains("MemoryModuleType.WALK_TARGET")
                        && debug.contains("getNextNodeIndex")
                        && debug.contains("WardenDebugPayload")
                        && debug.contains("GLOWING")
                        && !debug.contains("ParticleTypes"),
                "el debug vivo no muestra ruta, actividad y objetivo, o volvio a mandar particulas");
        for (String leg : new String[]{"main", "v120"}) {
            String client = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(client.contains("register(WardenDebugRenderer.class)"),
                    leg + ": el renderer del debug del Warden no esta registrado en el cliente");
            String renderer = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "WardenDebugRenderer.java"));
            assertTrue(renderer.contains("RenderType.lines()")
                            && renderer.contains("box(")
                            && renderer.contains("bar(")
                            && renderer.contains("getBoundingBox"),
                    leg + ": el debug del Warden no dibuja ruta, cajas y barra con lineas");
            String payload = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "WardenDebugPayload.java"));
            assertTrue(payload.contains("walkTarget") && payload.contains("threatIds")
                            && payload.contains("MAX_PATH"),
                    leg + ": el paquete del debug no lleva ruta, tabla y tope");
        }
        String mirror = source(ROOT.resolve("client/WardenDebugClient.java"));
        assertTrue(mirror.contains("accept(WardenDebugPayload") && mirror.contains("clear()"),
                "el cliente no guarda ni limpia las fotos del debug del Warden");
        for (String leg : new String[]{"main", "v120"}) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("RoarBehaviorMixin"),
                    leg + ": el rugido de vanilla no esta apagado en el config de mixins");
        }
        String roar = source(ROOT.resolve("mixin/RoarBehaviorMixin.java"));
        assertTrue(roar.contains("Roar.class") && roar.contains("ROAR_TARGET")
                        && roar.contains("ROAR_SOUND_COOLDOWN"),
                "el mixin del rugido no borra la memoria ni bloquea el sonido");
        assertTrue(engine.contains("eraseMemory(MemoryModuleType.ROAR_TARGET)")
                        && engine.contains("previous != target")
                        && engine.contains("SoundEvents.WARDEN_ANGRY"),
                "focus no limpia el rugido ni avisa con un gruñido el cambio de objetivo");
        // **Perf y fugas de la IA del Warden**: el infestado resuelve su jefe por id (no barre 64
        // bloques por tick), la proteccion de evoker se toma una vez, el debug suelta al que se va
        // y el cliente recibe el unmark del infestado muerto. (o_o)
        assertTrue(engine.contains("homeWarden(level, mob)")
                        && engine.contains("WardenStore.homeWarden(mob)")
                        && engine.contains("new WardenInfestPayload(-entity.getId())")
                        && horde.contains("WardenStore.setHomeWarden(mob, warden.getId())")
                        && horde.contains("WardenIllagers.evokersAround(")
                        && horde.contains("protectedByEvoker(evokers, mob)"),
                "la IA del Warden volvio a barrer entidades por tick o el cliente no suelta el id del muerto");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenDebug.stop(player)")
                            && events.contains("WardenDebug.clear()"),
                    leg + ": el debug vivo del Warden no suelta al jugador que se va");
        }
        // **Caza de mobs: radio 30, calma real, habilidades a distancia y excavacion.**
        assertTrue(engine.contains("MOB_CHASE_RADIUS = 30.0D")
                        && engine.contains("countPrey(level, warden, Math.min(sustain, MOB_CHASE_RADIUS))")
                        && engine.contains("tuning.aggroDecay() * 2"),
                "el aggro de mobs no se calma: radio de presa o sangrado sin tocar");
        assertTrue(engine.contains("MOB_HUNT_ATTACKS") && engine.contains("WardenAttack.SCULK_TENDRILS")
                        && engine.contains("WardenAttack.SCULK_VOMIT")
                        && engine.contains("tickMobHunt(")
                        && engine.contains("tickDig(level, warden, tuning, phase, current)"),
                "el escondite no usa habilidades a distancia ni excava para alcanzar mobs");
        assertTrue(engine.contains("warden.distanceTo(current) > (flying")
                        && engine.contains("? WardenHorde.FLYING_PREY_RADIUS : MOB_CHASE_RADIUS)"),
                "el Warden sigue persiguiendo un mob a 30+ bloques (u 8 si vuela)");
        // **Un solo Warden natural por zona.**
        String spawn = source(ROOT.resolve("warden/WardenSpawn.java"));
        assertTrue(spawn.contains("EXCLUSION_RADIUS = 100.0D") && spawn.contains("TRIGGERED"),
                "falta la regla de exclusion del Warden natural a 100 bloques");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("setSpawnCancelled(true)")
                            && events.contains("anotherWardenNear(")
                            && events.contains("WardenSpawn.isNatural("),
                    leg + ": el spawn natural del segundo Warden no se bloquea");
        }
    }
}
