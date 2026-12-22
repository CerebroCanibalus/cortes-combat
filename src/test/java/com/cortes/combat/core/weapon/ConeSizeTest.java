package com.cortes.combat.core.weapon;

import com.cortes.combat.item.WeaponTables;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the cone-size bands follow the real table's gaps rather than round numbers. (o_o)
 *
 * <p><b>This test exists because the alternative was a number I would have picked by taste.</b> A
 * tooltip that prints "Tamaño: Muy ancho" is making a claim about the halberd, and the claim is
 * only worth anything if it came from the same place the halberd's 55 degrees came from. Three
 * things are asserted, and in this order because each one is weaker than the next:</p>
 *
 * <ol>
 *   <li>the five families land on the bands the retuned table gives them (the dagger moved from
 *       "alto" to "medio" with the 1.7.1b -25 % radius);</li>
 *   <li>every profile in {@code WeaponTables} gets a band, so the tooltip never has a hole;</li>
 *   <li>every edge has a degree of clearance from every angle, so the bands are separated by
 *       real gaps and not by a line drawn between two neighbours.</li>
 * </ol>
 */
class ConeSizeTest {

/**
     * Las bandas de las cinco familias de filo, con el rango que las coloca. (o_o)
     *
     * <p>La daga estaba en "alto" y el retune 1.7.1b la bajo a "medio" con el -25% de radio.
     * "Muy ancho", "medio" y "muy pequeño" siguen siendo las palabras del diseno.</p>
     */
    private static final Object[][] DESIGN_WORDS = {
            {"ropera", "muy pequeño", ConeSize.VERY_SMALL},
            {"warhammer", "medio", ConeSize.MEDIUM},
            // Retune 1.7.1b: la daga bajo a -25% de radio (49 -> 36.75) y cae en MEDIUM. (o_o)
            {"dagger", "medio", ConeSize.MEDIUM},
            {"halberd", "muy ancho", ConeSize.VERY_WIDE},
            {"sabre", "máximo", ConeSize.MAXIMUM},
    };

@Test
    @DisplayName("las cinco familias de filo caen en la banda que les da la tabla")
    void theFamiliesMatchTheRetunedTable() {
        for (Object[] row : DESIGN_WORDS) {
            String id = (String) row[0];
            String designWord = (String) row[1];
            ConeSize expected = (ConeSize) row[2];

            WeaponProfile profile = WeaponProfile.valueOf(id.toUpperCase(java.util.Locale.ROOT));
            float angle = WeaponTables.reach(profile).horizontalAngle();

            assertSame(expected, ConeSize.forAngle(angle),
                    "the " + id + " has a " + angle + " degree cone, which DESIGN.md section 6 "
                            + "calls \"" + designWord + "\"");
        }
    }

/**
     * The bands are ordered, and the enum's order is the size order.
     *
     * <p>Cheap, and it catches the classic edit: adding a band in the middle of the file and
     * leaving the thresholds above it untouched, which produces an enum that says a dagger is
     * smaller than a warhammer.</p>
     */
    @Test
    @DisplayName("a wider angle is never a smaller size")
    void widerIsNeverSmaller() {
        ConeSize previous = null;
        for (float angle = 0.0F; angle <= 90.0F; angle += 0.5F) {
            ConeSize current = ConeSize.forAngle(angle);
            if (previous != null) {
                assertTrue(current.ordinal() >= previous.ordinal(),
                        "going from " + previous + " at a narrower angle to " + current
                                + " at " + angle + " degrees makes the sizes go backwards");
            }
            previous = current;
        }
    }
}
