package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cuatro reglas del Warden que se pueden probar sin mundo. (o_o)
 *
 * <p>La quinta cosa que este archivo cuida sin decirlo es que <b>nada de esto importe Minecraft</b>:
 * si algun dia alguien mete una entidad en {@link WardenRules} o en {@link WardenTuning}, los tests
 * dejan de compilar en JVM pelada y el aviso es ese. (^_^)</p>
 */
class WardenRulesTest {

    private static final WardenTuning DESIGN = WardenTuning.DESIGN;

    /** Todas las habilidades disponibles: lo que el motor arma cuando ninguna enfria. (o_o) */
    private static final int ALL = 0x1FF;

    @ParameterizedTest(name = "aggro {0} -> el punto de interes cae a {1} bloques")
    @CsvSource({
            "0,   28.0",
            "25,  18.375",
            "50,  11.5",
            "75,  7.375",
            "100,  6.0",
    })
    @DisplayName("**el punto de interes se acerca con el aggro**: a mas ruido, mas cerca lo intuye")
    void thePointOfInterestGetsCloser(double aggro, double expectedBlocks) {
        assertEquals(expectedBlocks, WardenRules.poiDistance((int) aggro, DESIGN), 1.0E-6,
                "la curva ease-out va de poiFarBlocks a poiNearBlocks");
    }

    @ParameterizedTest(name = "vida {0} -> umbral de fatiga {1}")
    @CsvSource({
            "1.0, 90",
            "0.75, 78",
            "0.5, 65",
            "0.25, 53",
            "0.0, 40",
    })
    @DisplayName("**el umbral de fatiga baja con la vida**: su cuerpo roto se cansa antes")
    void theFatigueThresholdFallsWithHealth(float healthRatio, int expected) {
        assertEquals(expected, WardenRules.fatigueThreshold(healthRatio, DESIGN),
                "la recta va de fatigueThresholdEmpty a fatigueThresholdFull");
        assertTrue(WardenRules.tires(WardenRules.FATIGUE_MAX, healthRatio, DESIGN),
                "la fatiga llena agota a cualquier vida");
        assertFalse(WardenRules.tires(0, healthRatio, DESIGN), "y sin fatiga no se agota nunca");
    }

    @ParameterizedTest(name = "vida {0} -> {1} ataques disponibles")
    @CsvSource({
            "1.0,  2",
            "0.9,  2",
            // **La embestida entra a los dos tercios y no a los tres**: es la excepcion de la
            // escalada y por eso el escalon de 0,66 ahora suma tres. (o_o)
            "0.66, 5",
            "0.5,  5",
            "0.33, 7",
            "0.1,  7",
    })
    @DisplayName("**la escalada es por vida**: arranca con dos y se vuelve mas rico al morirse")
    void theAttackCountEscalatesWithHealth(float healthRatio, int expected) {
        assertEquals(expected, WardenRules.attackCount(healthRatio),
                "los base a 1.00, tres mas a 0.66 (la embestida incluida), los ultimos dos a 0.33");
    }

    @Test
    @DisplayName("**el selector solo devuelve ataques desbloqueados y que lleguen** y usa los dos ejes (vida y distancia)")
    void thePickerOnlyReturnsUnlockedAttacks() {
        // Vida llena, a doce bloques: solo los base que llegan pueden salir, por muchos tiros. (o_o)
        for (int roll = 0; roll < 100; roll++) {
            WardenAttack attack = WardenRules.pickAttack(1.0F, 12.0D, roll, DESIGN, ALL);
            assertTrue(attack.unlockedAt(1.0F), "a vida llena no puede salir " + attack);
            assertTrue(attack.fits(12.0D, DESIGN), "ni uno que no llegue a doce bloques: " + attack);
            assertFalse(attack.isNone(), "y como hay peso, nunca cae en NONE");
        }

        // Casi muerto, a dos bloques: los tres que tienen ventana ahi. El vomito ya no: es un
        // proyectil y a dos bloques no hay vuelo que esquivar. (^_^)
        Set<WardenAttack> seen = EnumSet.noneOf(WardenAttack.class);
        for (int roll = 0; roll < 100; roll++) {
            WardenAttack attack = WardenRules.pickAttack(0.2F, 2.0D, roll, DESIGN, ALL);
            seen.add(attack);
            assertTrue(attack.fits(2.0D, DESIGN), "a dos bloques no sale " + attack);
        }
        assertEquals(3, seen.size(), "garra, pisoton y horda son los que sirven a quemarropa");

        // Y el aggro no se sale de su rango por ningun lado. (o_o)
        assertEquals(WardenRules.AGGRO_MAX, WardenRules.addAggro(95, 50), "el tope es duro");
        assertEquals(0, WardenRules.decayAggro(0, DESIGN.aggroDecay()), "el piso es cero");
        assertTrue(WardenRules.isFar(20.0D, DESIGN), "veinte bloques es lejos");
        assertFalse(WardenRules.isFar(2.0D, DESIGN), "dos bloques es cerca");
    }
}
