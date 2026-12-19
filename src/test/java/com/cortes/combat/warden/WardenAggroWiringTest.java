package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El aggro tipado y la musica: dos cosas que fallan en silencio si se desconectan. (o_o)
 *
 * <p><b>Por que guardas.</b> Si el motor deja de mirar el ruido del jugador, el Warden se queda
 * quieto y nadie ve un error: solo un aggro que nunca sube. Si el cliente deja de llamar a
 * {@code WardenMusicClient.tick}, el juego anda igual y no suena nada. La bateria no puede abrir un
 * cliente, asi que pregunta por la FORMA del cableado. (o_o)</p>
 */
class WardenAggroWiringTest {

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    private static Path warden(String name) {
        return Path.of("src", "main", "java", "com", "cortes", "combat", "warden", name + ".java");
    }

    @Test
    @DisplayName("**el aggro de jugador sale del ruido y del dano, no de la presencia ni del rumor de infestados**")
    void playerAggroComesFromNoiseAndDamage() {
        String engine = source(warden("WardenEngine"));
        String horde = source(warden("WardenHorde"));

        assertTrue(engine.contains("sampleTypedAggro("),
                "no hay muestreo del aggro tipado");
        assertTrue(engine.contains("BossTargeting.update(") && engine.contains("noisy"),
                "el ruido del jugador no alimenta la tabla de amenaza");
        assertTrue(source(Path.of("src", "main", "java", "com", "cortes", "combat", "boss",
                        "BossTargeting.java")).contains("tuning.noiseThreat()"),
                "la tabla no suma ruido por jugador");
        assertTrue(engine.contains("isNoisy(") && engine.contains("player.isSprinting()"),
                "no se pregunta si el jugador se mueve: un quieto subiria el aggro");
        // **El brazo NO es ruido.** `swinging` tambien se prende al lanzar una bola de nieve: ese
        // ruido es un senuelo, no una delacion. (o_o)
        assertFalse(engine.contains("player.swinging"),
                "el swing volvio a contar como ruido: lanzar objetos delataria al jugador");
        assertFalse(engine.contains("WardenHorde.countInfested("),
                "el rumor de infestados todavia alimenta el aggro: es el bug de 'aggro sin ruido'");
        assertTrue(engine.contains("withMobAggro(") && engine.contains("nearestPrey("),
                "no hay aggro de mob ni caza de la clase no-sculk");
        assertTrue(horde.contains("nearestPrey(") && horde.contains("isPrey("),
                "la horda no sabe quien es presa");
        assertTrue(engine.contains("WardenMusicPayload.BOSS"),
                "abrir la pelea de jefe no avisa la musica de jefe");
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
}
