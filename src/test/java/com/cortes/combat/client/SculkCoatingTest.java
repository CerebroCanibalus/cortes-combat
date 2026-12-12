package com.cortes.combat.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El pulso del recubrimiento de sculk. (o_o)
 *
 * <p>Dos hechos: el RGB queda blanco (la textura del bloque manda el color, el vertice solo la
 * intensifica) y la alpha se mueve dentro de una banda legible. Una capa que no respira se ve como
 * una calco; una que llega a cero desaparece, y una opaca tapa la forma del mob. (o_o)</p>
 */
class SculkCoatingTest {

    @Test
    @DisplayName("**la capa y las venas respiran sin tintar la textura ni tapar al mob**")
    void thePulseStaysInsideItsRangeAndKeepsTheTextureColour() {
        int coatMin = 255;
        int coatMax = 0;
        int veinsMin = 255;
        int veinsMax = 0;

        for (long time = 0; time < 600; time++) {
            int coat = SculkCoating.coat(time);
            assertEquals(0xFFFFFF, coat & 0xFFFFFF,
                    "la capa no puede tintar la textura del bloque");
            int coatAlpha = (coat >>> 24) & 0xFF;
            coatMin = Math.min(coatMin, coatAlpha);
            coatMax = Math.max(coatMax, coatAlpha);

            int veins = SculkCoating.veins(time);
            assertEquals(0xFFFFFF, veins & 0xFFFFFF,
                    "las venas tampoco pueden tintar su textura");
            int veinAlpha = (veins >>> 24) & 0xFF;
            veinsMin = Math.min(veinsMin, veinAlpha);
            veinsMax = Math.max(veinsMax, veinAlpha);
        }

        assertTrue(coatMin >= 0x60 && coatMax <= 0xC0,
                "la capa tiene que quedar entre 37 % y 75 %: " + coatMin + ".." + coatMax);
        assertTrue(veinsMin >= 0x70 && veinsMax <= 0xF0,
                "las venas tienen que quedar entre 44 % y 94 %: " + veinsMin + ".." + veinsMax);
        assertTrue(coatMax - coatMin > 0x40, "la capa no respira");
        assertTrue(veinsMax - veinsMin > 0x50, "las venas no laten");
    }
}
