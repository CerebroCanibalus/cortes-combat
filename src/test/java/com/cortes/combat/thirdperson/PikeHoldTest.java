package com.cortes.combat.thirdperson;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El mango de la pica cae en la mano y no flota: el tridente y la alabarda en tercera persona.
 * (o_o)
 */
class PikeHoldTest {

    @Test
    @DisplayName("el punto de agarre de cada arma cae en la mano")
    void theGripLandsOnTheHand() {
        float trident = PikeHold.TRIDENT_SCALE;
        assertEquals(PikeHold.HAND_Y,
                PikeHold.tridentY(trident)
                        - (PikeHold.TRIDENT_GRIP_BLOCK + 0.5F) * trident,
                1.0E-6F, "el palo del tridente tiene que pasar por la mano");
        assertEquals(1.0F, trident, 0.0F,
                "el tridente va a escala vanilla: con 0.55 se veia chiquito");

        float halberd = PikeHold.HALBERD_SCALE;
        assertEquals(PikeHold.HAND_Y,
                PikeHold.halberdY(halberd) + PikeHold.HALBERD_GRIP_LOCAL_Y * halberd,
                1.0E-6F, "el mango de la alabarda tiene que caer en la mano");
    }

    @Test
    @DisplayName("el mixin dibuja las picas con PikeHold y no con la escala vieja")
    void theMixinUsesTheSameHold() {
        String mixin = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "GloveInHandLayerMixin.java")).replaceAll("\\s+", "");
        assertTrue(mixin.contains("PikeHold.tridentX(") && mixin.contains("PikeHold.tridentY(")
                        && mixin.contains("PikeHold.tridentZ("),
                "el tridente no se apoya en las constantes del agarre");
        assertTrue(mixin.contains("PikeHold.halberdY(") && mixin.contains("PikeHold.armCenterX("),
                "la alabarda no se apoya en las constantes del agarre");
        assertFalse(mixin.contains("0.55F"), "volvio la escala chica del tridente");
    }
}
