package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * La tabla pura de la excavacion: los dos tipos de acercamiento y la ventana de progreso. (o_o)
 *
 * <p><b>Se prueba sin el juego.</b> El disparo dejo de mirar la velocidad y el pathfinder; ahora se
 * apoya en el desnivel, en la ventana de distancia y en la separacion del jugador, que son cuentas.
 * (^_^)</p>
 */
class WardenDigRulesTest {

@ParameterizedTest(name = "stuck {0}, hard {1}, soft {2}, flat {3}, horizontal {4}, 3D {5}, "
            + "cooldown {6}, max {7} -> {8}")
    @CsvSource({
            // Sin evidencia no hay excavacion, por mas que este lejos. (o_o)
            "0,   false, false, false, 10.0, 10.0, 0, 40.0, false",
            "200, false, false, false, 10.0, 10.0, 0, 40.0, false",
            // La fisica es certeza y corre en un segundo. (o_o)
            "19,  true,  false, false, 10.0, 10.0, 0, 40.0, false",
            "20,  true,  false, false, 10.0, 10.0, 0, 40.0, true",
            // Un techo a dos bloques de horizontal entra por la excepcion del desnivel. (o_o)
            "20,  true,  false, false,  2.0,  4.0, 0, 40.0, true",
            // La pista del pathfinder pide sus cuatro segundos. (o_o)
            "79,  false, true,  false, 10.0, 10.0, 0, 40.0, false",
            "80,  false, true,  false, 10.0, 10.0, 0, 40.0, true",
            // La ventana sin progreso es su propio reloj. (o_o)
            "0,   false, false, true,  10.0, 10.0, 0, 40.0, true",
            // A tiro no se excava, salvo que el desnivel lo impida. (o_o)
            "80,  false, true,  false,  6.0,  6.0, 0, 40.0, false",
            // El techo duro y el enfriamiento cierran las dos puertas. (o_o)
            "20,  true,  false, false, 10.0, 41.0, 0, 40.0, false",
            "20,  true,  false, false, 10.0, 10.0, 1, 40.0, false",
    })
    @DisplayName("**excavar para alcanzar pide evidencia sostenida, distancia y enfriamiento limpio**")
    void theReachDigNeedsEvidence(int stuck, boolean hard, boolean soft, boolean flat,
                                  double horizontal, double distance, int cooldown, double max,
                                  boolean expected) {
        assertEquals(expected, WardenDig.shouldReach(stuck, hard, soft, flat, horizontal, distance,
                cooldown, max), "shouldReach con esos numeros");
    }

@ParameterizedTest(name = "hasta {0}, ahora {1} -> vencido {2}")
    @CsvSource({
            // Cero es "no esta excavando": nunca vence. (o_o)
            "0,    1000, false",
            "1000,  999, false",
            "1000, 1000, true",
            "1000, 1200, true",
    })
    @DisplayName("**el plazo de la tierra solo vence si hay excavacion y ya paso**")
    void theEarthDeadlineIsStrict(long until, long now, boolean expected) {
        assertEquals(expected, WardenDig.earthExpired(until, now), "earthExpired");
    }
}
