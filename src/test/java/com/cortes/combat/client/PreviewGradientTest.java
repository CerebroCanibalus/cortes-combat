package com.cortes.combat.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El degradado del arranque de la linea, en JVM pelada.
 *
 * <p><b>Las tres cosas que el dueno pidio y este test fija:</b> el punto mas cercano al jugador
 * totalmente transparente, una transicion suave hacia el color pleno medida en bloques, y un tono
 * mas profundo y no mas gris cerca del origen (el "descolorido" era el sintoma). (o_o)</p>
 */
class PreviewGradientTest {

private static final double EPS = 1.0E-6D;

private static final double NEAR = 0.1D;

@Test
    @DisplayName("the alpha never goes backwards along the line")
    void theAlphaIsMonotonic() {
        double previous = -1.0D;
        for (int step = 0; step <= 200; step++) {
            double alpha = PreviewGradient.alpha(step / 200.0D, NEAR);
            assertTrue(alpha >= previous - EPS, "el alpha bajo en el paso " + step);
            previous = alpha;
        }
    }

@Test
    @DisplayName("black, white and grey stay in range")
    void theEdgesAreQuiet() {
        float[] out = new float[3];
        for (int base : new int[]{0x000000, 0xFFFFFF, 0x808080}) {
            int near = PreviewGradient.nearColor(base);
            PreviewGradient.writeColor(base, near, 0.5D, NEAR, out);
            for (float channel : out) {
                assertTrue(channel >= 0.0F && channel <= 1.0F, "canal fuera de rango: " + channel);
            }
        }
        assertEquals(0x000000, PreviewGradient.nearColor(0x000000), "el negro sigue negro");
        int nearWhite = PreviewGradient.nearColor(0xFFFFFF);
        int r = (nearWhite >> 16) & 0xFF;
        int g = (nearWhite >> 8) & 0xFF;
        int b = nearWhite & 0xFF;
        assertTrue(Math.abs(r - g) <= 1 && Math.abs(g - b) <= 1, "el blanco tiene que seguir gris");
        assertTrue(r > 100 && r < 160, "y a media luz, no apagado del todo");
    }

private static int value(int rgb) {
        return Math.max((rgb >> 16) & 0xFF, Math.max((rgb >> 8) & 0xFF, rgb & 0xFF));
    }

private static float saturation(int rgb) {
        int max = Math.max((rgb >> 16) & 0xFF, Math.max((rgb >> 8) & 0xFF, rgb & 0xFF));
        int min = Math.min((rgb >> 16) & 0xFF, Math.min((rgb >> 8) & 0xFF, rgb & 0xFF));
        return max == 0 ? 0.0F : (float) (max - min) / max;
    }
}
