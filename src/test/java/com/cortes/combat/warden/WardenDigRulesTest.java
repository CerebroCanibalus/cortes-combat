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

    @ParameterizedTest(name = "flee {0}, 3D {1}, cooldown {2}, min {3}, max {4} -> {5}")
    @CsvSource({
            // La fuga tiene que estar sostenida. (o_o)
            "39, 30.0, 0, 24.0, 40.0, false",
            "40, 30.0, 0, 24.0, 40.0, true",
            // Y la ventana de distancia es [min, max]. (o_o)
            "40, 23.9, 0, 24.0, 40.0, false",
            "40, 24.0, 0, 24.0, 40.0, true",
            "40, 40.0, 0, 24.0, 40.0, true",
            "40, 40.1, 0, 24.0, 40.0, false",
            // El minuto de enfriamiento es la otra puerta. (o_o)
            "40, 30.0, 1, 24.0, 40.0, false",
            "40, 30.0, 1200, 24.0, 40.0, false",
    })
    @DisplayName("**la persecucion pide fuga sostenida, rango y su propio enfriamiento**")
    void theChaseDigHasItsOwnGate(int flee, double distance, int cooldown, double min, double max,
                                  boolean expected) {
        assertEquals(expected, WardenDig.shouldChase(flee, distance, cooldown, min, max),
                "shouldChase con esos numeros");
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

    @ParameterizedTest(name = "ref {0}cm, flat {1}, 3D {2} -> ref {3}cm, flat {4}, sin progreso {5}")
    @CsvSource({
            // La primera muestra arranca la ventana. (o_o)
            "-1,   0, 10.0, 1000,   0, false",
            // Un bloque para arriba o para abajo la reinicia: kiteo y freno no clavan el minimo. (o_o)
            "1000, 50, 11.0, 1100,   0, false",
            "1000, 50,  9.0,  900,   0, false",
            // Medio bloque adentro acumula. (o_o)
            "1000, 50, 10.5, 1000,  51, false",
            "1000, 98,  9.51, 1000,  99, false",
            "1000, 99, 10.5, 1000, 100, true",
    })
    @DisplayName("**la ventana de progreso se corre cuando el objetivo cambia la distancia**")
    void theProgressWindowSlides(int refCm, int flat, double distance, int expectedRef,
                                 int expectedFlat, boolean expectedNoProgress) {
        WardenDig.Progress next = WardenDig.track(new WardenDig.Progress(refCm, flat), distance);
        assertEquals(expectedRef, next.refCm(), "la referencia de distancia");
        assertEquals(expectedFlat, next.flat(), "los ticks sin progreso");
        assertEquals(expectedNoProgress, WardenDig.noProgress(next), "si ya no hay progreso");
    }
}
