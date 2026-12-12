package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El cableado de la ronda del sonic: control mental, limpieza del jefe y excavacion. (o_o)
 *
 * <p><b>Son tres funciones nuevas cuyo fallo no rompe nada.</b> Si el payload no se registra, el
 * haz pega y no pasa nada; si el boss-clear no se llama, el jefe se queda enojado para siempre; si
 * la excavacion se olvida de una pata, el Warden camina contra el techo. Ninguna tira un error, y
 * por eso cada una tiene su guard sobre el codigo. (o_o)</p>
 */
class WardenMindWiringTest {

    private static final Path ENGINE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenEngine.java");
    private static final Path ATTACKS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenAttacks.java");
    private static final Path MIND = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenMind.java");
    private static final Path CLIENT = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "WardenMindClient.java");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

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

    @Test
    @DisplayName("**el sonic de vanilla queda apagado cuando el rework esta encendido**")
    void theVanillaSonicIsDisabled() {
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "SonicBoomBehaviorMixin.java"));

        assertTrue(mixin.contains("checkExtraStartConditions"),
                "el mixin no cancela el arranque de la conducta de vanilla");
        assertTrue(mixin.contains("setReturnValue(false)"),
                "el mixin se aplica pero no dice que no");
        assertTrue(mixin.contains("ServerConfig.wardenTuning().enabled()"),
                "el sonic de vanilla se apaga tambien con el rework apagado");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("SonicBoomBehaviorMixin"),
                    leg + ": el mixin del sonic de vanilla no esta en la lista");
        }
    }

    @Test
    @DisplayName("**la pelea se limpia sin jugadores y la excavacion es telegrafiada y con enfriamiento**")
    void theBossClearsAndTheDigIsTelegraphed() {
        String engine = source(ENGINE);

        assertTrue(engine.contains("tuning.bossClearTicks()") && engine.contains("clearBoss("),
                "el boss-clear no consulta su reloj o no existe");
        assertTrue(engine.contains("withStage(WardenStage.HIDING)")
                        && engine.contains("WardenMusicPayload.CALM"),
                "volver a escondite tiene que bajar la musica y cambiar la fase");
        assertTrue(engine.contains("player.isAlive()"),
                "un cadaver no puede sostener la pelea de jefe");
        assertTrue(engine.contains("WardenDig.shouldReach(")
                        && engine.contains("WardenDig.shouldChase("),
                "la excavacion no separa el bloqueo de la persecucion");
        assertTrue(engine.contains("tuning.digCooldownTicks()")
                        && engine.contains("tuning.chaseDigCooldownTicks()"),
                "la excavacion no cobra el enfriamiento que corresponde");
        // **El pathfinder no es la fuente de verdad.** Se apoya en la fisica del desnivel y en la
        // ventana de progreso; el grafo y `isStuck` solo adelantan la decision. (o_o)
        assertTrue(engine.contains("WardenDig.reachesByGap(")
                        && engine.contains("WardenDig.noProgress(")
                        && engine.contains("CANT_REACH_WALK_TARGET_SINCE"),
                "la excavacion volvio a creerle al pathfinder: el techo y el circulo no se detectan");
        assertTrue(engine.contains("WardenAim.lagged(") && engine.contains("WardenDig.AIM_LAG_TICKS")
                        && engine.contains("WardenDig.EMERGE_MIN_BLOCKS"),
                "el punto de salida no va medio segundo por detras o puede caer en el jugador");
        assertEquals(725.0F, WardenTuning.DESIGN.maxHealth(), 0.001F,
                "la vida del Warden no es la base nueva (+100 sobre los 625 de la fase 2)");
        assertTrue(engine.contains("Pose.DIGGING") && engine.contains("Pose.EMERGING")
                        && engine.contains("Pose.STANDING"),
                "la excavacion no usa la pose de vanilla o no vuelve a estar de pie");
        assertTrue(engine.contains("SoundEvents.WARDEN_DIG") && engine.contains("SoundEvents.WARDEN_EMERGE"),
                "sin sonido el aviso no se lee");
        assertTrue(engine.contains("setDigTarget(") && engine.contains("digTarget("),
                "el punto de salida no se congela al empezar");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            for (String key : new String[] { "wardenMindTicks", "wardenMindSlowness",
                    "wardenBossClearTicks", "wardenDigCooldownTicks", "wardenDigRadius",
                    "wardenDigMaxBlocks", "wardenChaseDigMinBlocks",
                    "wardenChaseDigCooldownTicks" }) {
                assertTrue(config.contains("\"" + key + "\""),
                        leg + ": falta la clave " + key + " en el TOML");
            }
            for (String getter : new String[] { "WARDEN_MIND_TICKS.get()",
                    "WARDEN_MIND_SLOWNESS.get()", "WARDEN_BOSS_CLEAR_TICKS.get()",
                    "WARDEN_DIG_COOLDOWN_TICKS.get()", "WARDEN_DIG_RADIUS.get()",
                    "WARDEN_DIG_MAX.get()", "WARDEN_CHASE_DIG_MIN.get()",
                    "WARDEN_CHASE_DIG_COOLDOWN.get()" }) {
                assertTrue(config.contains(getter), leg + ": " + getter + " no llega a wardenTuning()");
            }
            // Un Warden ya guardado tiene que recibir la vida nueva sin curarse ni perder estado. (o_o)
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenEngine.migrateHealth(")
                            && events.contains("loadedFromDisk()"),
                    leg + ": la vida vieja no se migra al cargar el Warden del disco");
        }

        // El estado nuevo tambien tiene que sobrevivir al codec, o un guardado lo pierde. (o_o)
        WardenPhase phase = WardenPhase.IDLE.withDig(new WardenPhase.Dig(12,
                WardenPhase.DIG_SINKING, 300, 1200, 40, 7, 1234, 56));
        var json = WardenPhase.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, phase)
                .getOrThrow();
        WardenPhase back = WardenPhase.CODEC
                .parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(WardenPhase.DIG_SINKING, back.digStage(), "la fase de excavacion no viaja");
        assertEquals(12, back.digTicks(), "los ticks de excavacion no viajan");
        assertEquals(300, back.digCooldown(), "el enfriamiento no viaja");
        assertEquals(1200, back.digChaseCooldown(), "el enfriamiento de la persecucion no viaja");
        assertEquals(40, back.digFlee(), "los ticks de fuga no viajan");
        assertEquals(7, back.stuck(), "el contador de evidencia no viaja");
        assertEquals(1234, back.progress().refCm(), "la referencia de distancia no viaja");
        assertEquals(56, back.progress().flat(), "la ventana sin progreso no viaja");
    }

}
