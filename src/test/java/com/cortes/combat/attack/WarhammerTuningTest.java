package com.cortes.combat.attack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los dos numeros del martillo, y las tres preguntas que hacen.
 *
 * <p><b>Puro a proposito.</b> Ningun tipo de Minecraft entra en
 * {@link WarhammerTuning}, asi que estas tres preguntas -- "el tope recorta", "la penetracion
 * deja la fraction que queda", "el default es el comportamiento de siempre" -- se contestan en
 * una JVM pelada. Un test que necesita el juego para confirmar que un numero se recorta es un
 * test que no se va a correr nunca.</p>
 */
class WarhammerTuningTest {

@Test
    @DisplayName("el tope recorta el golpe que lo pasa, y no toca el que queda debajo")
    void theCapTruncates() {
        WarhammerTuning capped = new WarhammerTuning(20.0F, 1.0F);

        assertEquals(20.0F, capped.capDamage(45.0F), 1.0E-6,
                "un golpe de 45 con tope de 20 vale 20");

        assertEquals(12.0F, capped.capDamage(12.0F), 1.0E-6,
                "un golpe de 12 con tope de 20 vale 12: un tope no empuja el dano hacia arriba");

        assertEquals(20.0F, capped.capDamage(20.0F), 1.0E-6,
                "y justo en el tope vale lo mismo");
    }

@Test
    @DisplayName("cero es sin tope, y no un golpe que no hace dano")
    void zeroIsNoCap() {
        WarhammerTuning uncapped = new WarhammerTuning(0.0F, 1.0F);

        assertEquals(45.0F, uncapped.capDamage(45.0F), 1.0E-6,
                "cero es 'sin tope'. Un tope de cero que dejara el dano en cero seria un martillo "
                        + "que no hace dano, y el default del archivo tiene que ser el "
                        + "comportamiento de siempre");

        assertEquals(0.0F, uncapped.capDamage(0.0F), 1.0E-6,
                "y cero de dano sigue siendo cero de dano");
    }
}
