package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La red de sensores del Warden: <b>cerca de el, con tope, y con algo que decir</b>. (o_o)
 *
 * <p><b>Los dos problemas del playtest del 2026-12-10.</b> Uno era de cantidad: se sembraban
 * alrededor del jugador cada quince o veinte segundos y el terreno se cubria. El otro era de
 * utilidad: el sensor disparado solo subia el medidor de mobs, asi que el Warden sabia que habia
 * algo y no donde, y la red entera era un adorno. Ahora son cuatro como maximo, rodean al jefe, y
 * un sensor disparado le da la POSICION para investigar. (o_o)</p>
 */
class WardenSensorWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**la red es del jefe: se siembra a su alrededor, con tope, y nunca encima**")
    void theSensorsAreTheWardensOwnWeb() {
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));

        assertTrue(horde.contains("plantSensor(level, warden.blockPosition(), SEED_RADIUS, random)"),
                "los sensores no se siembran alrededor del Warden");
        assertFalse(horde.contains("player.blockPosition()"),
                "los sensores volvieron a sembrarse alrededor del jugador: el terreno se cubre");
        assertTrue(horde.contains("SENSOR_CAP") && horde.contains("sensorsAround("),
                "no hay tope: cada siembra suma uno para siempre");
        assertTrue(horde.contains("SEED_MIN"),
                "la red puede plantar un sensor encima del propio jefe");
    }

    @Test
    @DisplayName("**un sensor disparado le dice DONDE**: camina al bloque y no inventa aggro de jugador")
    void aFiredSensorGivesTheLocation() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        assertTrue(engine.contains("record Cue(") && engine.contains("cue.at()"),
                "el sensor sigue siendo un entero: cuenta pero no dice donde");
        assertTrue(engine.contains("warden.getNavigation().moveTo(at.x, at.y, at.z"),
                "el Warden no camina hacia el ruido que detecto");
        // **El sensor es actividad de CRIATURA, y eso no se toca.** Atribuirle aggro de jugador
        // volveria a "aggro sin oido": el jefe camina sobre su propia red. (o_o)
        assertTrue(engine.contains("tuning.aggroPerSensorBreak() * Math.min(cue.count()"),
                "un sensor disparado dejo de alimentar el medidor de mobs");
        assertFalse(engine.contains("aggro = WardenRules.addAggro(aggro, tuning.aggroPerSensorBreak()"),
                "un sensor disparado vuelve a sumar aggro de JUGADOR: el jefe se abre con sus pasos");
        // **Un sensor es actividad de ENTIDAD y no sostiene al jugador.** El ruido de un mob, un
        // objeto arrojado o el propio jefe no delata al jugador: es un senuelo. (o_o)
        assertFalse(engine.contains("playerAtCue"),
                "un sensor disparado volvio a sostener el aggro de jugador: lanzar objetos delata");
        assertTrue(engine.contains("if (held) {"),
                "la gracia del jugador ya no depende solo de su cuerpo");
        // Y el barrido tiene que ser el del jefe: los sensores viven donde el camina. (o_o)
        assertTrue(engine.contains("BlockPos center = warden.blockPosition()"),
                "el barrido de sensores no esta centrado en el Warden");
    }

    @Test
    @DisplayName("**la siembra es lenta en las dos patas y el respaldo puro dice lo mismo**")
    void theSeedingIsSlowInBothLegs() {
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenSensorMinTicks\", 900"),
                    leg + ": la siembra sigue en 300 ticks (quince segundos)");
            assertTrue(config.contains("\"wardenSensorMaxTicks\", 1500"),
                    leg + ": la siembra sigue en 500 ticks");
        }
        assertEquals(900, WardenTuning.DESIGN.sensorMinTicks(),
                "el respaldo puro no coincide con la config");
        assertEquals(1500, WardenTuning.DESIGN.sensorMaxTicks(),
                "el respaldo puro no coincide con la config");
    }
}
