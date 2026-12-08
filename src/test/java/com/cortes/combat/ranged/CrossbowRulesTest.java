package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cuentas de la ballesta, en JVM pelada.
 *
 * <p><b>El test que mas importa es el de la identidad.</b> El dano de un proyectil es velocidad por
 * dano base, y el diseno pide el dano FINAL; si alguien "arregla" el factor de velocidad o el del
 * dano por separado, el perno pega el cuadrado del factor y el numero del archivo deja de ser el que
 * el jugador recibe. Es la misma trampa que el arco ya pago. (o_o)</p>
 */
class CrossbowRulesTest {

    private static final CrossbowTuning DESIGN = CrossbowTuning.DESIGN;

    @ParameterizedTest(name = "{0}: velocidad x dano base = el dano del diseno")
    @EnumSource(CrossbowModule.class)
    @DisplayName("the damage is the FINAL damage, for all seven rows")
    void theDamageIsTheFinalDamage(CrossbowModule module) {
        float speed = CrossbowRules.boltSpeed(DESIGN, module);
        float base = CrossbowRules.baseDamage(DESIGN, module);
        assertEquals(DESIGN.boltDamage() * module.damage(), speed * base, 1.0E-4F,
                module + ": el producto tiene que ser el dano del diseno, no el cuadrado");
    }

    @ParameterizedTest(name = "{0} carga en {1} ticks")
    @CsvSource({
            "NONE, 15",
            "REPETICION, 13",   // +15% cadencia
            "MIRA, 18",         // -15% cadencia
            "SIGILO, 13",
    })
    @DisplayName("the charge of each module, in ticks")
    void theChargeOfEachModule(CrossbowModule module, int ticks) {
        assertEquals(ticks, CrossbowRules.chargeTicks(DESIGN, module));
    }

    @ParameterizedTest(name = "{0} con {1} de dano gasta {2}")
    @CsvSource({
            // El Arpon abarata: cero de cada tres.
            "ARPON, 0, 1", "ARPON, 1, 1", "ARPON, 2, 0", "ARPON, 3, 1",
            // El Detonante encarece: doble de cada cuatro.
            "DETONANTE, 2, 1", "DETONANTE, 3, 2", "DETONANTE, 7, 2",
            // Sin modulo, uno por disparo.
            "NONE, 0, 1", "NONE, 5, 1",
    })
    @DisplayName("the durability pattern is stateless and deterministic")
    void theDurabilityPattern(CrossbowModule module, int damageValue, int expected) {
        assertEquals(expected, CrossbowRules.durabilityUse(DESIGN, module, damageValue));
    }

    @Test
    @DisplayName("off is vanilla, and the curse and the free movement belong to the design")
    void theSwitchAndTheTwoExtremes() {
        assertEquals(25, CrossbowRules.chargeTicks(CrossbowTuning.VANILLA, CrossbowModule.MIRA),
                "apagado, la carga es la de vanilla aunque el stack tenga un modulo");
        assertEquals(3.15F, CrossbowRules.boltSpeed(CrossbowTuning.VANILLA, CrossbowModule.MIRA),
                0.0F);
        assertEquals(2.0F, CrossbowRules.baseDamage(CrossbowTuning.VANILLA, CrossbowModule.MIRA),
                1.0E-6F, "y el dano base es el de una flecha");
        assertEquals(1.0F, CrossbowRules.moveCorrection(CrossbowTuning.VANILLA), 0.0F);
        assertFalse(CrossbowRules.cursed(CrossbowTuning.VANILLA), "apagado, se encanta como siempre");

        assertTrue(CrossbowRules.cursed(DESIGN), "encendido, la maldicion Illager esta puesta");
        assertEquals(5.0F, CrossbowRules.moveCorrection(DESIGN), 1.0E-6F,
                "la ballesta no frena: 1.0 / 0.2, que es lo que hay que deshacer");
        assertEquals(0.0F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.MIRA), 0.0F,
                "la Mira es el unico con dispersion cero");
        assertEquals(1.0F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.NONE), 0.0F);
        assertEquals(3, CrossbowRules.bolts(CrossbowModule.REPETICION));
        assertEquals(1, CrossbowRules.bolts(CrossbowModule.NONE));
    }
}
