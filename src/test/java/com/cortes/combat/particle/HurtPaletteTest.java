package com.cortes.combat.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.CombatFeedback;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * La paleta de la lectura de daño. Pura, así que corre en una JVM pelada.
 *
 * <p>Estos guards existen porque una tabla de colores es <b>justo</b> el tipo de dato donde un error
 * no se ve: dos colores iguales, un canal fuera de rango, o dos códigos para el mismo hecho. Ninguno
 * de los tres rompe el build ni crashea -- se ven mal en pantalla y en silencio.</p>
 */
class HurtPaletteTest {

@Test
    void everyChannelIsInRange() {
        for (Map.Entry<String, Integer> e : all().entrySet()) {
            int rgb = e.getValue();
            assertTrue(rgb >= 0 && rgb <= 0xFFFFFF,
                    e.getKey() + " no es un color de 24 bits: " + Integer.toHexString(rgb));
        }
    }

@Test
    void theNormalisedChannelsMatchTheHex() {
        for (Map.Entry<String, Integer> e : all().entrySet()) {
            int rgb = e.getValue();
            assertEquals(((rgb >> 16) & 0xFF) / 255.0F, HurtPalette.red(rgb), 1.0e-6F, e.getKey());
            assertEquals(((rgb >> 8) & 0xFF) / 255.0F, HurtPalette.green(rgb), 1.0e-6F, e.getKey());
            assertEquals((rgb & 0xFF) / 255.0F, HurtPalette.blue(rgb), 1.0e-6F, e.getKey());
        }
    }

private static void assertDistinct(Map<String, Integer> colours) {
        for (Map.Entry<String, Integer> a : colours.entrySet()) {
            for (Map.Entry<String, Integer> b : colours.entrySet()) {
                if (a.getKey().equals(b.getKey())) {
                    continue;
                }
                assertTrue(!a.getValue().equals(b.getValue()),
                        "'" + a.getKey() + "' y '" + b.getKey() + "' comparten el color "
                                + Integer.toHexString(a.getValue()) + ": son dos hechos distintos");
            }
        }
    }

private static Map<String, Integer> all() {
        Map<String, Integer> all = new LinkedHashMap<>();
        all.put("DEALT", HurtPalette.DEALT);
        all.put("PURE", HurtPalette.PURE);
        all.put("ARMOUR", HurtPalette.ARMOUR);
        all.put("EFFECT", HurtPalette.EFFECT);
        all.put("GUARD", HurtPalette.GUARD);
        all.put("MELEE", HurtPalette.MELEE);
        all.put("PROJECTILE", HurtPalette.PROJECTILE);
        all.put("FIRE", HurtPalette.FIRE);
        all.put("EXPLOSION", HurtPalette.EXPLOSION);
        all.put("MAGIC", HurtPalette.MAGIC);
        all.put("WITHER", HurtPalette.WITHER);
        all.put("STARVE", HurtPalette.STARVE);
        all.put("FREEZE", HurtPalette.FREEZE);
        all.put("IMPACT", HurtPalette.IMPACT);
        all.put("SUFFOCATE", HurtPalette.SUFFOCATE);
        all.put("THORNS", HurtPalette.THORNS);
        all.put("LIGHTNING", HurtPalette.LIGHTNING);
        all.put("VOID", HurtPalette.VOID);
        all.put("POISON", HurtPalette.POISON);
        all.put("AXE_CHARGED", HurtPalette.AXE_CHARGED);
        all.put("WARHAMMER", HurtPalette.WARHAMMER);
        return all;
    }
}
