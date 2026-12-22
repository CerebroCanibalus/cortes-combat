package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las reglas puras de las pistas y del aggro por sonido. (o_o)
 *
 * <p>Sin mundo y sin tipos de Minecraft: la primera pista, la frecuencia por aggro, la racha de
 * sonidos de 3 s y su bono. (o_o)</p>
 */
class WardenCluesAndNoiseTest {

private static final WardenTuning DESIGN = WardenTuning.DESIGN;

@Test
    @DisplayName("**la primera pista es siempre muy certera** y las siguientes vuelven al aggro")
    void theFirstHintIsAlwaysAccurate() {
        double first = WardenRules.poiDistance(0, DESIGN, true);
        assertEquals(3.0D, first, 1.0E-6, "la primera pista cae a la mitad del radio cercano");
        assertEquals(first, WardenRules.poiDistance(100, DESIGN, true), 1.0E-6,
                "da igual el aggro: la primera siempre es muy certera");
        assertEquals(WardenRules.poiDistance(0, DESIGN), WardenRules.poiDistance(0, DESIGN, false),
                1.0E-6, "despues de la primera manda la curva del aggro");
        assertTrue(WardenRules.poiDistance(0, DESIGN, false) > first,
                "con poco aggro las demas pistas son menos certeras");
    }

@Test
    @DisplayName("**las pistas se vuelven mas comunes con el aggro**")
    void hintsGetMoreFrequentWithAggro() {
        assertEquals(WardenRules.POI_SLOW_TICKS, WardenRules.poiInterval(0), "sin aggro: lenta");
        assertEquals(WardenRules.POI_FAST_TICKS, WardenRules.poiInterval(100), "al tope: rapida");
        assertTrue(WardenRules.poiInterval(75) < WardenRules.poiInterval(50), "monotona hacia arriba");
        assertTrue(WardenRules.poiInterval(50) < WardenRules.poiInterval(25), "monotona hacia arriba");
    }
}
