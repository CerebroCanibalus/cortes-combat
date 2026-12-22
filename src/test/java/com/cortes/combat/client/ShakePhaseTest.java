package com.cortes.combat.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * La fase de los temblores. Pura, así que corre en una JVM pelada -- que es lo que hace falta, porque
 * {@code Mth} es de Minecraft y no se puede cargar acá.
 *
 * <p>El bug que esta clase guarda: {@code Mth.sin} es una tabla y su índice <b>satura</b> con ángulos
 * grandes, así que el temblor de matar no hacía <b>nada</b> en un mundo con el reloj alto. Ver
 * {@link ShakePhase} para las cuentas y el dato medido.</p>
 */
class ShakePhaseTest {

/** El reloj del mundo de prueba, leído del {@code level.dat}: {@code Time = 285340}. */
    private static final float WORLD_CLOCK = 285340.0F;

/** Las cuatro frecuencias que el proyecto usa: dos del temblor de matar, dos del reactor. */
    private static final float[] FREQUENCIES = {0.7F, 1.9F, 3.1F, 4.7F};

/** La edad más larga que un impulso puede tener, en ticks. */
    private static final float LONGEST_AGE = 6.0F;

/** Y envuelto nunca satura, con ninguna de las cuatro frecuencias ni con el reloj del mundo. */
    @Test
    void theWrappedAngleCannotSaturate() {
        for (float frequency : FREQUENCIES) {
            float wrapped = ShakePhase.angle(WORLD_CLOCK, frequency);
            assertTrue(wrapped >= 0.0F && wrapped < ShakePhase.TURN,
                    "con frecuencia " + frequency + " el angulo envuelto salio " + wrapped);
            assertTrue(wrapped < ShakePhase.MAX_SAFE_ANGLE,
                    "con frecuencia " + frequency + " el angulo " + wrapped + " todavia satura");
        }
    }

/**
     * Y envolver <b>no deja escalón</b>, que es la trampa de este arreglo.
     *
     * <p>El período del ángulo es {@code 2π} y <b>no</b> {@code 65536}: ese número es el tamaño de la
     * tabla, no su período. Envolver con {@code 65536} dejaría un salto de {@code 2,376} radianes --
     * un tirón de hasta 2,0 en el seno --, así que este test lo muerde: con un paso de 0,001 ticks el
     * salto legítimo es de 0,0094, y el del error sería de hasta 2,0.</p>
     */
    @Test
    void theWrapLeavesNoStepInTheSine() {
        for (float frequency : FREQUENCIES) {
            float turn = ShakePhase.TURN / frequency;
            double before = Math.sin(ShakePhase.angle(turn - 0.001F, frequency));
            double after = Math.sin(ShakePhase.angle(turn + 0.001F, frequency));
            assertTrue(Math.abs(after - before) < 0.02,
                    "con frecuencia " + frequency + " el seno pega un escalon de "
                            + Math.abs(after - before) + " al envolver");
        }
    }
}
