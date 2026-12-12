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
    @DisplayName("the draw is full at the window's last tick and never above it")
    void fullDrawAtTheWindow() {
        assertEquals(0.0F, BowRules.power(0, DESIGN), 0.0F, "sin ticks no hay tiro");
        assertEquals(1.0F, BowRules.power(16, DESIGN), 1.0E-6F,
                "a los 16 ticks (la ventana del diseno) la potencia es plena");
        assertEquals(1.0F, BowRules.power(60, DESIGN), 1.0E-6F,
                "y sostener de mas no la pasa de uno");
    }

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
    @DisplayName("the string fills at the same rate the server charges")
    void theStringFillsWithTheWindow() {
        assertEquals(0.5F, BowRules.pullFraction(8, DESIGN), 1.0E-6F, "media cuerda a la mitad");
        assertEquals(1.0F, BowRules.pullFraction(16, DESIGN), 1.0E-6F, "entera en la ventana");
        assertEquals(1.0F, BowRules.pullFraction(40, DESIGN), 1.0E-6F, "y no pasa de entera");
        assertEquals(0.6F, BowRules.pullFraction(12, BowTuning.VANILLA), 1.0E-6F,
                "con el rework apagado vuelve al denominador de vanilla, que es lo que se veia");
    }

    @Test
    @DisplayName("the damage factor is the FINAL damage, not the base one")
    void theDamageFactorIsTheFinalDamage() {
        // **La identidad que este test existe para cuidar.** Dano = velocidad * dano base, y la
        // velocidad ya viene escalada. El factor del dano base divide el de la velocidad, asi que
        // el producto es el numero del diseno. (^_^)
        // **Y el ultimo pedido lo subio otro 20%:** 1.04 x 1.20 = 1.248. Despues la velocidad
        // subio otra vez, a 1.625, asi que el dano base es 1.248 / 1.625 = 0.768. La cuenta es la
        // misma; los dos numeros del diseno son los que cambiaron. (o_o)
        assertEquals(1.248F, BowRules.speedScale(DESIGN) * BowRules.baseDamageScale(DESIGN), 1.0E-6F,
                "1.625 de velocidad x 0.768 de dano base = 1.248 de dano final");
        assertEquals(0.768F, BowRules.baseDamageScale(DESIGN), 1.0E-6F,
                "y el factor del dano base es el cociente, no el 1.248");
        assertEquals(1.0F, BowRules.speedScale(BowTuning.VANILLA), 0.0F);
        assertEquals(1.0F, BowRules.baseDamageScale(BowTuning.VANILLA), 0.0F,
                "apagado, el arco es el de siempre en los dos factores");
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

    @Test
    @DisplayName("off is vanilla in every number, not only in the switch")
    void offIsVanillaEverywhere() {
        assertFalse(BowRules.interrupts(BowTuning.VANILLA), "apagado no corta el tensado");
        assertTrue(BowRules.interrupts(DESIGN), "y encendido si");
        assertEquals(BowRules.VANILLA_DRAW_TICKS, BowRules.drawTicks(BowTuning.VANILLA), 0);
        assertEquals(0.2F, BowRules.moveFactor(BowTuning.VANILLA), 0.0F);
        assertEquals(1.0F, BowRules.moveCorrection(BowTuning.VANILLA), 0.0F,
                "la correccion de 1.0 es la que hace que el mixin no toque nada");
    }

    @Test
    @DisplayName("the slowdown is corrected over the 0.2 vanilla already applied")
    void theSlowdownIsACorrection() {
        assertEquals(2.25F, BowRules.moveCorrection(DESIGN), 1.0E-6F,
                "0.45 / 0.2: el arco rapido frena menos que el de vanilla");
        assertEquals(0.45F, BowRules.moveFactor(DESIGN), 1.0E-6F);
    }

    @Test
    @DisplayName("a broken number falls back instead of producing NaN")
    void brokenNumbersFallBack() {
        // Un 0 en el TOML es una ventana de cero ticks: division por cero, NaN, y una flecha que
        // no sale sin una linea de error. El record normaliza y las reglas defienden el cociente.
        BowTuning broken = new BowTuning(true, 0, 0.0F, 0.80F, 0.0F);
        assertEquals(1, broken.drawTicks(), "la ventana nunca es cero");
        assertTrue(Float.isFinite(BowRules.power(5, broken)), "y la potencia es un numero");
        assertTrue(Float.isFinite(BowRules.baseDamageScale(broken)),
                "un factor de velocidad de cero no puede dar infinito en el dano");
        assertEquals(BowRules.VANILLA_MOVE_FACTOR, BowRules.moveFactor(broken), 0.0F,
                "ni un freno de cero: se cae al de vanilla");
    }
}
