package com.cortes.combat.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * La paleta del flash y su curva. Puras, así que corren en una JVM pelada.
 *
 * <p>Los dos mixins que las usan <b>no arrancan sin el juego</b>, así que si los números vivieran
 * adentro no habría una sola aserción mirándolos -- y este efecto ya se equivocó una vez con el
 * playtest como único test.</p>
 */
class DamageFlashTest {

private static int alpha(int abgr) {
        return (abgr >>> 24) & 0xFF;
    }

private static int channel(int abgr, int shift) {
        return (abgr >>> shift) & 0xFF;
    }

/** Y la curva nunca vuelve al impacto: un solo frame negro por golpe, no dos. */
    @Test
    void theImpactHappensExactlyOnce() {
        int impacts = 0;
        for (int hurtTime = DamageFlash.FLASH_TICKS; hurtTime >= 1; hurtTime--) {
            if (DamageFlash.rowFor(hurtTime) == DamageFlash.IMPACT_ROW) {
                impacts++;
            }
        }
        assertEquals(DamageFlash.IMPACT_TICKS, impacts,
                "el frame de impacto dura lo que dice durar, ni un tick mas");
    }

/** La fila del impacto escribe el negro, con el alpha que el playtest produjo. */
    @Test
    void theImpactRowIsTheBlackFrame() {
        assertEquals(DamageFlash.IMPACT_BLACK, DamageFlash.texturePixel(DamageFlash.IMPACT_ROW,
                DamageFlash.VANILLA_RED));
        assertEquals(DamageFlash.IMPACT_ALPHA, alpha(DamageFlash.IMPACT_BLACK));
        // **Y los canales en cero, que es lo que lo hace negro.** Estaban en rojo: el valor era
        // `(0x20 << 24) | 0x0000FF`, o sea el mismo rojo del otro renglón con menos alpha, así que el
        // shader hacía `mix(rojo, textura, 0.125)` = 87,5 % de rojo. **"El flash negro" no existía**,
        // y el nombre de la constante ya decía cuál era la intención.
        for (int shift : new int[]{16, 8, 0}) {
            assertEquals(0, channel(DamageFlash.IMPACT_BLACK, shift),
                    "el canal " + shift + " del frame de impacto no es negro");
        }
    }

/** Y la línea sólo baja al perder vida: la cobertura se retira, nunca crece. */
    @Test
    void theLineOnlyEverFalls() {
        float previous = Float.MAX_VALUE;
        for (float health = 20.0F; health >= 0.0F; health -= 0.5F) {
            float cut = DamageFlash.barCut(0.0F, 32.0F, health, 20.0F);
            assertTrue(cut <= previous,
                    "con " + health + " de vida el corte subió a " + cut
                            + " desde " + previous + ": la barra se llenaría en vez de vaciarse");
            previous = cut;
        }
    }

/**
     * <b>La columna del blanco está DENTRO de la textura, y esa es la mitad que faltaba.</b>
     *
     * <p>El mixin empaquetaba con {@code OverlayTexture.pack(OverlayTexture.u(white), false)}. Con un
     * {@code int} y un {@code boolean} la sobrecarga que resuelve es {@code pack(float, boolean)}, que
     * <b>vuelve a aplicar {@code u()}</b> -- así que la columna salía {@code u(u(white))}, hasta
     * <b>225</b> en una textura de 16. Un {@code texelFetch} fuera de rango es indefinido, y el
     * playtest lo vio: el mob se ponía <b>negro</b> al morir en vez de blanco, que es exactamente lo
     * que devuelve muestrear un texel transparente.</p>
     */
    @Test
    void theWhiteColumnStaysInsideTheTexture() {
        for (int hurtTime = 0; hurtTime <= DamageFlash.FLASH_TICKS; hurtTime++) {
            int column = DamageFlash.whiteColumn(hurtTime);
            assertTrue(column >= 0 && column <= 15,
                    "con hurtTime " + hurtTime + " la columna del blanco salio " + column
                            + ", fuera de la textura de 16");
        }
        // Y crece con la muerte: el ultimo tick es el blanco mas fuerte, y mientras el rojo sigue no hay blanco.
        assertEquals(0, DamageFlash.whiteColumn(DamageFlash.FLASH_TICKS));
        assertTrue(DamageFlash.whiteColumn(1) > DamageFlash.whiteColumn(DamageFlash.DEATH_WHITE_TICKS),
                "el blanco no crece hacia el final de la ventana");
        assertEquals(15, DamageFlash.whiteColumn(1));

        // Y la columna del cadaver tambien esta dentro, y es la mas fuerte que la fila blanca sabe dar.
        assertTrue(DamageFlash.DEATH_WHITE_COLUMN >= 0 && DamageFlash.DEATH_WHITE_COLUMN <= 15,
                "la columna del cadaver sale de la textura");
        assertEquals(15, DamageFlash.DEATH_WHITE_COLUMN,
                "la muerte tiene que ser el blanco mas fuerte que la fila sabe dar");
    }
}
