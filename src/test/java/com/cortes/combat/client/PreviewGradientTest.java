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
    @DisplayName("the nearest point to the player is fully transparent")
    void theNearestPointIsInvisible() {
        assertEquals(0.0F, PreviewGradient.alpha(0.0D, NEAR), EPS);
        assertEquals(0.0F, PreviewGradient.alpha(-0.5D, NEAR), EPS);
        assertTrue(PreviewGradient.alpha(0.02D, NEAR) > 0.0F, "un paso despues ya se ve algo");
        assertTrue(PreviewGradient.alpha(0.03D, NEAR) < 0.1F,
                "y todavia muy poco: 'mucho mas transparente' es el pedido");
    }

    @Test
    @DisplayName("the alpha is full from the end of the near stretch onwards")
    void theAlphaIsFullPastTheNearStretch() {
        assertEquals(1.0F, PreviewGradient.alpha(NEAR, NEAR), EPS);
        assertEquals(1.0F, PreviewGradient.alpha(1.0D, NEAR), EPS);
        assertEquals(1.0F, PreviewGradient.alpha(NEAR * 2.0D, NEAR), EPS);
    }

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
    @DisplayName("the gradient is measured in blocks, not as a fraction of the shot")
    void theNearFractionIsMeasuredInBlocks() {
        // Un tercio de un tiro de 96 bloques son 32 bloques de degradado: eso ya no esta "cerca
        // del jugador". Ocho bloques se ven igual con cualquier carga. (o_o)
        assertEquals(PreviewGradient.NEAR_BLOCKS / 40.0D,
                PreviewGradient.nearFraction(40.0D), 1.0E-9D);
        assertEquals(PreviewGradient.MAX_NEAR_FRACTION, PreviewGradient.nearFraction(4.0D),
                EPS, "un tiro corto no puede quedar entero transparente");
        assertEquals(PreviewGradient.MAX_NEAR_FRACTION, PreviewGradient.nearFraction(0.0D), EPS,
                "un largo invalido no puede tirar");
        assertEquals(PreviewGradient.MIN_NEAR_FRACTION,
                PreviewGradient.nearFraction(10000.0D), EPS,
                "un tiro larguisimo conserva una rampa visible");
        // **La rampa se acorto por pedido.** Ocho bloques de transparencia se leian como una linea
        // cortada; la transparencia total tiene que terminar cerca del jugador. (o_o)
        assertTrue(PreviewGradient.NEAR_BLOCKS <= 4.0D,
                "la rampa volvio a ser larga: la linea se lee cortada cerca del arco");
    }

    @Test
    @DisplayName("the near tone is darker, more saturated and shifted")
    void theNearToneIsDeeper() {
        int base = 0x7DFF7D;
        int near = PreviewGradient.nearColor(base);
        assertTrue(value(near) < value(base), "el tono cercano tiene que ser mas oscuro");
        assertTrue(saturation(near) >= saturation(base) - 0.02F,
                "y no menos saturado: menos saturado es exactamente el descolorido a evitar");
        // El corrimiento de tono, medido como hecho: un rojo puro gana verde al correrse de tono.
        int nearRed = PreviewGradient.nearColor(0xFF0000);
        assertTrue((nearRed & 0x00FF00) > 0, "el tono no se corrio: el rojo puro sigue sin verde");
    }

    @Test
    @DisplayName("the far end is exactly the configured colour")
    void theFarEndIsTheConfiguredColour() {
        int base = 0x7DFF7D;
        float[] out = new float[3];
        PreviewGradient.writeColor(base, PreviewGradient.nearColor(base), 1.0D, NEAR, out);
        assertEquals(0x7D / 255.0F, out[0], 1.0E-4F);
        assertEquals(0xFF / 255.0F, out[1], 1.0E-4F);
        assertEquals(0x7D / 255.0F, out[2], 1.0E-4F);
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
