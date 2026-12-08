package com.cortes.combat.ranged;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * El largo de la estela segun la velocidad, en JVM pelada.
 *
 * <p><b>El pedido del dueno, literal:</b> una bola de nieve es lenta y deja una cola corta; una
 * flecha es rapida y deja una larga. La regla vive en {@link TrailLength} justamente para poder
 * fijarla sin abrir el juego. (o_o)</p>
 */
class TrailLengthTest {

    @ParameterizedTest(name = "{0} bloques/tick -> {1} ticks")
    @CsvSource({
            "3.75, 10",   // la referencia: una flecha a plena carga
            "1.5, 4",     // una bola de nieve: corta
            "2.5, 7",     // un tridente lanzado: intermedia
            "0.0, 4",     // quieto: el piso igual deja una marca
            "100.0, 14",  // el techo: mas es una cortina
            "-2.0, 4",    // una velocidad negativa no rompe la cuenta
    })
    void theLengthFollowsTheSpeed(double blocksPerTick, int ticks) {
        assertEquals(ticks, TrailLength.ticksFor(blocksPerTick));
    }
}
