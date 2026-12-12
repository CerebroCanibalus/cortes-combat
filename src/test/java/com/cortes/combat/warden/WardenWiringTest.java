package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los dos hechos del rework que se rompen en silencio: a quien se le puede pegar y el rastro.
 * (o_o)
 *
 * <p><b>El primero se rompio de verdad.</b> Las metas de vanilla preguntan por creativo y
 * espectador, pero el motor elige el objetivo a mano con {@code getNearestPlayer} y {@code
 * setTarget}: un zombi infestado mordia a un jugador en creativo, inmune pero rodeado. El guard
 * pide que <em>toda</em> eleccion de jugador pase por {@code attackable}. (o_o)</p>
 *
 * <p><b>El segundo es una funcion nueva sin consumidor visible en la bateria.</b> Si el motor deja
 * de llamar a {@code infectTrail} o la config se olvida de una pata, el juego no falla: el Warden
 * camina y no deja nada, que es exactamente el bug que nadie reporta. (o_o)</p>
 */
class WardenWiringTest {

    private static final Path ENGINE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenEngine.java");
    private static final Path HORDE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenHorde.java");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**ningun jugador creativo o espectador se vuelve objetivo**, ni de la horda ni del jefe")
    void creativePlayersAreNeverTargets() {
        String engine = source(ENGINE);
        String horde = source(HORDE);

        // Las tres elecciones de jugador del motor: punto de interes, sensores e infestado. (o_o)
        int picks = count(engine, "WardenEngine::attackable");
        assertTrue(picks >= 3, "el motor elige jugador en tres lugares y solo " + picks
                + " preguntan por attackable");
        assertTrue(engine.contains("attackable(mob.getTarget())"),
                "un infestado con objetivo creativo se queda pegado: falta el limpiado");
        assertTrue(horde.contains("WardenEngine::attackable"),
                "la horda le pone de objetivo al jugador mas cercano sin preguntar el modo");
        assertTrue(engine.contains("player.isCreative()") && engine.contains("player.isSpectator()"),
                "attackable tiene que mirar los dos modos, no solo creativo");
    }

    @Test
    @DisplayName("**el rastro de sculk esta cableado y expuesto en las dos patas**")
    void theTrailIsWiredOnBothLegs() {
        String engine = source(ENGINE);
        String horde = source(HORDE);

        assertTrue(engine.contains("tuning.infectTrail()"),
                "el motor no consulta el interruptor del rastro");
        assertTrue(engine.contains("WardenHorde.infectTrail("),
                "nadie llama a infectTrail: el Warden camina y el suelo queda limpio");
        assertTrue(horde.contains("BlockTags.DIRT") && horde.contains("Blocks.SCULK"),
                "infectTrail no tiene la lista corta o no escribe sculk");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenInfectTrail\""),
                    leg + ": falta la clave wardenInfectTrail en el TOML");
            assertTrue(config.contains("WARDEN_INFECT_TRAIL.get()"),
                    leg + ": la clave existe pero no llega a wardenTuning()");
        }
    }

    @Test
    @DisplayName("**la conversion de mobs y la explosion de sculk estan cableadas en las dos patas**")
    void theConversionIsWiredOnBothLegs() {
        String engine = source(ENGINE);
        String horde = source(HORDE);

        assertTrue(engine.contains("tuning.infectMobs()"),
                "el motor no consulta el interruptor de la conversion");
        assertTrue(engine.contains("WardenHorde.infectMobs("),
                "nadie llama a infectMobs: los mobs cercanos se quedan de vanilla");
        assertTrue(horde.contains("EntityType.CREEPER"),
                "el Creeper de Sculk no esta en TYPES: la conversion nunca lo elige");
        assertTrue(horde.contains("mob instanceof Enemy"),
                "la conversion no filtra por Enemy: aldeanos y animales se vuelven infestados");
        assertTrue(horde.contains("mob instanceof Warden") || horde.contains("!(mob instanceof Warden)"),
                "la conversion puede infestar al propio Warden");
        assertTrue(engine.contains("blocks.clear()"),
                "la explosion de un infestado rompe el mundo: el Creeper de Sculk no siembra");
        assertTrue(engine.contains("WardenStore.infested(victim)"),
                "el sculk no protege a los suyos: un esbirro puede matar al Warden");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenInfectMobs\""),
                    leg + ": falta la clave wardenInfectMobs en el TOML");
            assertTrue(config.contains("WARDEN_INFECT_MOBS.get()"),
                    leg + ": la clave existe pero no llega a wardenTuning()");
            assertTrue(config.contains("WARDEN_INFECT_MOBS_RADIUS.get()")
                            && config.contains("WARDEN_INFECT_MOBS_INTERVAL.get()"),
                    leg + ": el radio o el intervalo no llegan a wardenTuning()");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("ExplosionEvent.Detonate")
                            && events.contains("WardenEngine.onExplosion("),
                    leg + ": la explosion no esta conectada al motor");
        }
    }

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

    private static int count(String text, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = text.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }
}
