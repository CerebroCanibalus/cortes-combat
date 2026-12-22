package com.cortes.combat.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * La cuenta del contador de carga: lo que decide cuánto acelera el ataque un mod ajeno.
 * Ver {@link TickerDelta} para por qué se mide el contador y no se pregunta por el mod.
 */
class TickerDeltaTest {

    @ParameterizedTest
    @CsvSource({
            // delta, ticks, esperado
            "1, 1, 1.0",    // vanilla, un tick por tick
            "10, 10, 1.0",  // vanilla, medido en una ventana larga
            "3, 1, 3.0",    // un mod que suma dos por tick
            "10, 5, 2.0",   // el promedio, no el pico
            "0, 5, 0.0",    // sin avance: no es una medición
            "-3, 1, 0.0",   // reinicio al golpear
            "2, 4, 0.0",    // más lento que vanilla: no se cobra (el piso es uno)
            "100, 1, 0.0",  // salto absurdo: techo en MAX_GAIN
    })
    void onlyAPlausibleAdvanceIsAMeasurement(int delta, long ticks, double expected) {
        assertEquals(expected, TickerDelta.averageGain(delta, ticks), 1.0E-9);
    }

    @ParameterizedTest
    @CsvSource({
            // promedio previo, muestra, esperado
            "1.0, 3.0, 1.30",  // sube hacia 3 pero suave
            "1.0, 0.0, 1.00",  // un reinicio no arrastra el promedio
            "2.0, 0.0, 2.00",  // ni lo borra
            "3.0, 3.0, 3.00",  // ya estable
    })
    void aResetIsNotASlowdown(double previous, double observed, double expected) {
        assertEquals(expected, TickerDelta.smooth(previous, observed), 1.0E-9);
    }

    @ParameterizedTest
    @CsvSource({
            // promedio, factor esperado
            "1.0, 1.0",
            "2.0, 0.5",
            "4.0, 0.25",
            "0.5, 1.0",   // debajo de uno no acelera: el piso es vanilla
            "99, 0.125",  // techo en MAX_GAIN
    })
    void theFactorIsTheInverseCappedAtBothEnds(double gain, double expected) {
        assertEquals(expected, TickerDelta.factor(gain), 1.0E-9);
    }
}
