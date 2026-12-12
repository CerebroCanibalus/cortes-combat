package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Que provoca al Warden y que no: <b>solo el jugador</b>. (o_o)
 *
 * <p><b>Dos reglas del playtest del 2026-12-10 y las dos son de justicia.</b> Una caida, el fuego o
 * un mob no pueden abrir la pelea: el jefe enojandose solo es una derrota que el jugador no causo.
 * Y el ruido de un objeto arrojado es un <em>senuelo</em>: sirve para que el jefe vaya a mirar, no
 * para delatarte. (o_o)</p>
 */
class WardenProvocationTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**solo el dano DEL JUGADOR abre la fase 2**")
    void onlyPlayerDamageOpensTheFight() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        assertTrue(engine.contains("if (playerCaused && phase.hiding())"),
                "el dano de una caida, el fuego o un mob abre la pelea: frustrante y sin culpa");
        assertTrue(engine.contains("withAggro(WardenRules.AGGRO_MAX)"),
                "un golpe del jugador ya no lleva el aggro al tope");
        // **Y el puente tiene que contestar bien la pregunta.** Un flechazo del jugador llega con el
        // tirador como causante; el de un esqueleto, no. (o_o)
        assertTrue(engine.contains("source.getEntity() instanceof Player"),
                "el motor no distingue el dano del jugador de una caida o un mob");
        for (String leg : new String[] { "main", "v120" }) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("onWardenDamaged(level, warden") && events.contains("getSource()"),
                    leg + ": el puente no le pasa la fuente del dano al motor");
        }
    }

    @Test
    @DisplayName("**el ruido de un objeto arrojado es un senuelo, no una delacion**")
    void thrownThingsAreDecoys() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        // El swing se prende al lanzar: no puede ser el ruido del medidor de jugador. (o_o)
        assertFalse(engine.contains("player.swinging"),
                "lanzar una bola de nieve delata al jugador otra vez");
        assertTrue(engine.contains("isNoisy(Player player)"),
                "no quedo ninguna lectura del cuerpo del jugador");
        // Y el sensor alimenta al de mobs, no al del jugador. (o_o)
        assertTrue(engine.contains("tuning.aggroPerSensorBreak()"),
                "el sensor dejo de alimentar el medidor de mobs");
        assertFalse(engine.contains("playerAtCue"),
                "un objeto que hace sonar un sensor sostiene el aggro del jugador");
    }
}
