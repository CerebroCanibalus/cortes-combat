package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La tabla de colores del rastro de una flecha, en JVM pelada.
 *
 * <p><b>Lo que fija:</b> el dueño manda antes que el tipo, la pocion conserva su color, el blanco
 * es el de una flecha normal de jugador, y el rojo enemigo esta lejos del rojo de la curacion --
 * que es la confusion cara: apartarse de una curacion pensando que es un ataque. (o_o)</p>
 */
class ArrowTrailRulesTest {

    @Test
    @DisplayName("an enemy arrow is always red, whatever it carries")
    void theEnemyIsAlwaysRed() {
        assertEquals(ArrowTrailRules.ENEMY,
                ArrowTrailRules.color(false, false, ArrowTrailRules.NO_POTION));
        assertEquals(ArrowTrailRules.ENEMY,
                ArrowTrailRules.color(false, true, ArrowTrailRules.NO_POTION),
                "una espectral enemiga sigue siendo roja: primero se lee de quien es");
        assertEquals(ArrowTrailRules.ENEMY, ArrowTrailRules.color(false, false, 0x3AB3DA),
                "y una de pocion enemiga tambien");
    }

    @Test
    @DisplayName("a player's arrow is white, yellow if spectral, and the potion's colour if tipped")
    void thePlayersArrows() {
        assertEquals(ArrowTrailRules.NORMAL,
                ArrowTrailRules.color(true, false, ArrowTrailRules.NO_POTION));
        assertEquals(ArrowTrailRules.SPECTRAL,
                ArrowTrailRules.color(true, true, ArrowTrailRules.NO_POTION));
        assertEquals(0x3AB3DA, ArrowTrailRules.color(true, false, 0x3AB3DA),
                "una flecha de pocion lleva el color de SU pocion");
        assertEquals(ArrowTrailRules.SPECTRAL,
                ArrowTrailRules.color(true, true, 0x3AB3DA),
                "pero una espectral no: su tipo manda sobre un color de pocion que no tiene");
    }

    @Test
    @DisplayName("the enemy red is not the healing red")
    void theEnemyRedIsNotTheHealingRed() {
        // El rojo de la curacion es brillante; el enemigo es carmesi profundo. La distancia se mide
        // en el peor canal, que es el que el ojo nota.
        assertTrue(ArrowTrailRules.distance(ArrowTrailRules.ENEMY, ArrowTrailRules.HEALING_POTION)
                        >= ArrowTrailRules.MIN_DISTANCE_FROM_HEALING,
                "el rojo enemigo esta demasiado cerca del de curacion: una flecha de curacion se "
                        + "leeria como un ataque");
        assertTrue(ArrowTrailRules.distance(ArrowTrailRules.ENEMY, 0xE11B1B)
                        >= ArrowTrailRules.MIN_DISTANCE_FROM_HEALING,
                "y del flash de dano del mod, por la misma razon");
    }

    @Test
    @DisplayName("the sentinel separates 'no potion' from black")
    void theSentinelIsNotBlack() {
        assertEquals(ArrowTrailRules.NORMAL,
                ArrowTrailRules.color(true, false, ArrowTrailRules.NO_POTION));
        assertEquals(0x000000, ArrowTrailRules.color(true, false, 0x000000),
                "una pocion negra es un color, no la ausencia de pocion");
        assertEquals(0, ArrowTrailRules.distance(0x123456, 0x123456));
        assertEquals(0xFF, ArrowTrailRules.distance(0x000000, 0xFFFFFF), "el peor canal, no la suma");
    }
}
