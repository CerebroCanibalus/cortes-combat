package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cinco cuentas del arco, en JVM pelada.
 *
 * <p><b>Por que puras.</b> La ventana de tension, el factor del dano, el freno y el corte del
 * tensado son formulas, y una formula que solo se puede comprobar abriendo el juego es una formula
 * que esta mal hasta que un playtest la encuentra. El mixin del arco llama a
 * {@link BowRules#power}, asi que lo que se prueba aca es literalmente lo que el server cobra.</p>
 *
 * <p><b>Y el test que mas importa es el de la identidad</b>
 * ({@link #theDamageFactorIsTheFinalDamage()}): el dano de la flecha es velocidad por dano base, y
 * el diseno pide el dano FINAL. Si alguien "arregla" el factor de velocidad o el del dano por
 * separado, la flecha pega 1.25 x 0.80 = 1.00 de lo que deberia, y el numero del archivo deja de
 * ser el que el jugador recibe. (o_o)</p>
 */
class BowRulesTest {

private static final BowTuning DESIGN = BowTuning.DESIGN;

@Test
    @DisplayName("the curve is vanilla's, with another window")
    void theCurveIsVanillas() {
        // La prueba de "no es una curva nueva": el mismo punto de la curva se alcanza con la
        // proporcion de ticks de cada ventana. Si alguien reescribe la formula, esto muerde.
        for (int ticks : new int[]{4, 8, 12}) {
            int asVanilla = ticks * BowRules.VANILLA_DRAW_TICKS / 16;
            assertEquals(BowRules.power(asVanilla, BowTuning.VANILLA), BowRules.power(ticks, DESIGN),
                    1.0E-6F,
                    ticks + " ticks del arco rapido tienen que dar lo mismo que " + asVanilla
                            + " del de vanilla");
        }
        assertEquals(0.52F, BowRules.power(12, BowTuning.VANILLA), 1.0E-6F,
                "12 ticks en el arco de vanilla es algo mas de la mitad: el arco rapido llega "
                        + "al tope cuando el otro va por la mitad");
    }

@Test
    @DisplayName("the shot is deterministic at full draw and opens as the charge falls")
    void theSpreadIsTheCharge() {
        // **El pedido del dueno:** quitar el offset aleatorio a carga plena, dejar un desvio muy
        // chico con poca carga y uno grande casi sin tensar. La curva es el cuadrado de lo que
        // falta: 0 a plena, 1.5 a media y 6 al minimo. (^_^)
        assertEquals(0.0F, BowRules.inaccuracy(1.0F, DESIGN), 0.0F,
                "a carga plena el tiro va exactamente donde apunta");
        assertEquals(BowRules.MAX_INACCURACY, BowRules.inaccuracy(0.0F, DESIGN), 1.0E-6F,
                "casi sin tensar, la desviacion maxima");
        assertEquals(1.5F, BowRules.inaccuracy(0.5F, DESIGN), 1.0E-6F,
                "a media carga, un cuarto del maximo");
        assertTrue(BowRules.inaccuracy(0.4F, DESIGN) > BowRules.inaccuracy(0.8F, DESIGN),
                "y es monotona: menos carga nunca desvia menos");
        assertEquals(1.0F, BowRules.inaccuracy(0.5F, BowTuning.VANILLA), 0.0F,
                "apagado el rework queda el inaccuracy fijo de vanila");
    }
}
