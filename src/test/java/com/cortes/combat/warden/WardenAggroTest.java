package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * El tipo de aggro: el de jugador manda sobre el de mob. (o_o)
 *
 * <p>Es lo que decide la musica (la de jefe solo suena con aggro de jugador) y quien abre la pelea
 * de jefe, asi que es exactamente el hecho que no puede salir al reves. Puro: dos enteros y un
 * enum, sin mundo. (o_o)</p>
 */
class WardenAggroTest {

    @ParameterizedTest(name = "jugador {0}, mob {1} -> {2}")
    @CsvSource({
            "0,   0,   NONE",
            "0,   40,  MOB",
            "50,  0,   PLAYER",
            "1,   99,  PLAYER",
            "100, 100, PLAYER",
    })
    @DisplayName("**el aggro de jugador manda sobre el de mob**: es el que abre la pelea y la musica")
    void playerAggroOutranksMobAggro(int playerAggro, int mobAggro, WardenAggro expected) {
        assertEquals(expected, WardenRules.aggroKind(playerAggro, mobAggro));
    }
}
