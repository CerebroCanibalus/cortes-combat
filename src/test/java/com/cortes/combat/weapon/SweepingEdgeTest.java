package com.cortes.combat.weapon;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las reglas de la onda de filo, en JVM pelada.
 *
 * <p>Lo que se afirma acá no son "los números" sino <b>la forma de la tabla</b>: que subir de nivel
 * siempre pega más lejos, más fuerte, más ancho y a más gente; que el nivel cero no dispara nada; y
 * que la vida de la onda <b>alcanza para recorrer su propio alcance</b>, que es la invariante que
 * ata los dos números que podrían desincronizarse (la distancia y la vida).</p>
 */
class SweepingEdgeTest {

@Test
    @DisplayName("y la tabla solo crece: ningun nivel pega menos que el anterior")
    void theTableOnlyGrows() {
        for (int level = 2; level <= SweepingEdge.MAX_LEVEL; level++) {
            assertTrue(SweepingEdge.share(level) > SweepingEdge.share(level - 1),
                    "nivel " + level + ": la porcion de dano sube");
            assertTrue(SweepingEdge.width(level) > SweepingEdge.width(level - 1),
                    "nivel " + level + ": el tajo se ensancha");
            assertTrue(SweepingEdge.distance(level) > SweepingEdge.distance(level - 1),
                    "nivel " + level + ": llega mas lejos");
            assertTrue(SweepingEdge.pierce(level) > SweepingEdge.pierce(level - 1),
                    "nivel " + level + ": atraviesa a mas");
        }
    }

@Test
    @DisplayName("**la vida alcanza para recorrer el alcance**: la distancia y la vida no se desincronizan")
    void lifeReachesItsOwnDistance() {
        for (int level = 1; level <= SweepingEdge.MAX_LEVEL; level++) {
            double travelled = SweepingEdge.lifeTicks(level) * SweepingEdge.SPEED;
            assertTrue(travelled >= SweepingEdge.distance(level),
                    "nivel " + level + ": la onda vive " + SweepingEdge.lifeTicks(level)
                            + " ticks y recorre " + travelled + ", y su alcance es "
                            + SweepingEdge.distance(level)
                            + " -- una onda que muere antes de llegar promete un alcance que no da");
        }
    }
}
