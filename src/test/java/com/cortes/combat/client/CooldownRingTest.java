package com.cortes.combat.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * El aro de recarga del sonico: ocho por ocho, sin centro, y lleno en sentido horario. (o_o)
 *
 * <p>Puro, asi que corre en una JVM pelada. Lo que estos tests defienden es que el aro <b>diga la
 * verdad</b>: que el centro quede libre (si no, tapa la mira), que a cero no haya nada pintado y
 * que la vuelta empiece arriba y gire hacia la derecha, que es como se lee un reloj en pantalla.
 * (⌒‿⌒)</p>
 */
class CooldownRingTest {

    @ParameterizedTest
    @CsvSource({
            // progress, dx, dy, lit
            "0.05, 0, -4, true",   // arriba y apenas arrancada: ya encendido
            "0.05, 3, 0, false",   // la derecha llega con un cuarto de vuelta
            "0.30, 3, 0, true",
            "0.30, -4, 0, false",  // la izquierda es lo ultimo
            "1.00, -4, 0, true",   // lleno: todo el aro
            "1.00, 0, 0, false",   // y el CENTRO sigue apagado: ahi esta la mira
            "1.00, 3, 3, false",   // la esquina queda fuera del circulo
    })
    void theSweepIsAClock(float progress, int dx, int dy, boolean expected) {
        boolean lit = CooldownRing.lit(dx, dy, progress);
        if (expected) {
            assertTrue(lit, "el pixel (" + dx + "," + dy + ") deberia estar encendido a "
                    + progress);
        } else {
            assertFalse(lit, "el pixel (" + dx + "," + dy + ") no deberia estar encendido a "
                    + progress);
        }
    }

    /** A cero no se pinta nada: un aro que aparece lleno antes de empezar es un aro que miente. */
    @org.junit.jupiter.api.Test
    void nothingIsDrawnBeforeTheSweepStarts() {
        for (int dy = -4; dy < 4; dy++) {
            for (int dx = -4; dx < 4; dx++) {
                assertFalse(CooldownRing.lit(dx, dy, 0.0F),
                        "el pixel (" + dx + "," + dy + ") se pinta con avance cero");
            }
        }
    }

    /** Lo que se encendio no se apaga: el avance es un reloj, no un parpadeo. */
    @ParameterizedTest
    @CsvSource({"0.01,0.02", "0.25,0.5", "0.5,0.9"})
    void theSweepNeverGoesBack(float before, float after) {
        for (int dy = -4; dy < 4; dy++) {
            for (int dx = -4; dx < 4; dx++) {
                if (CooldownRing.lit(dx, dy, before)) {
                    assertTrue(CooldownRing.lit(dx, dy, after),
                            "el pixel (" + dx + "," + dy + ") se apago al avanzar de " + before
                                    + " a " + after);
                }
            }
        }
    }
}
