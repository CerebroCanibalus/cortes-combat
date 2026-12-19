package com.cortes.combat.thirdperson;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El mango de la pica cae en la mano y no flota: el tridente y la alabarda en tercera persona.
 * (o_o)
 */
class PikeHoldTest {

    @ParameterizedTest(name = "spear={0} ataque={1} -> {2} px")
    @CsvSource({
            "false, false, 14.5", // reposo: por la mitad
            "true,  false, 14.5", // cargando el tiro: por la mitad
            "false, true,  25.0", // atacando: por la parte inferior
            "true,  true,  14.5", // cargar el tiro manda la mitad
    })
    @DisplayName("el agarre del tridente cambia con el estado")
    void theGripFollowsTheState(boolean usingSpear, boolean attacking, float expected) {
        assertEquals(expected, PikeHold.tridentGrip(usingSpear, attacking), 1.0E-6F,
                "el agarre del tridente no es el del estado pedido");
    }

    @Test
    @DisplayName("el agarre cae en la mano y el brazo reposa a escala vanilla")
    void theGripLandsOnTheHand() {
        float trident = PikeHold.TRIDENT_SCALE;
        assertEquals(1.0F, trident, 0.0F,
                "el tridente va a escala vanilla: con 0.55 se veia chiquito");
        // El punto de agarre (0, g, 0) en pixeles del modelo queda, tras T(-0.5) y el espejo del
        // renderer, en y = -0.5 - g/16; el giro Rx(-90) lo manda a z = 0.5 + g/16 y el corrimiento
        // en Z (negado) lo devuelve al origen: la mano. (o_o)
        float g = PikeHold.TRIDENT_GRIP_CENTER;
        float afterFlip = 0.5F + g / 16.0F;
        assertEquals(0.0F, afterFlip + PikeHold.tridentShiftZ(trident, g), 1.0E-6F,
                "el agarre del tridente tiene que caer en la mano");
        assertEquals(0.5F, PikeHold.tridentShiftX(trident), 1.0E-6F,
                "el corrimiento en X cancela el -0.5 con que el renderer centra el modelo");
        assertEquals(0.5F, PikeHold.tridentShiftY(trident), 1.0E-6F,
                "y el de Y cancela el -0.5 que el giro lleva al otro eje");

        float halberd = PikeHold.HALBERD_SCALE;
        assertEquals(PikeHold.HAND_Y,
                PikeHold.halberdY(halberd) + PikeHold.HALBERD_GRIP_LOCAL_Y * halberd,
                1.0E-6F, "el mango de la alabarda tiene que caer en la mano");
    }

    @Test
    @DisplayName("el mixin dibuja las picas con PikeHold, el tridente a la mirada y el agarre por estado")
    void theMixinUsesTheSameHold() {
        String mixin = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "GloveInHandLayerMixin.java")).replaceAll("\\s+", "");
        assertTrue(mixin.contains("PikeHold.tridentShiftX(") && mixin.contains("PikeHold.tridentShiftY(")
                        && mixin.contains("PikeHold.tridentShiftZ("),
                "el tridente no se apoya en las constantes del agarre");
        assertTrue(mixin.contains("PikeHold.tridentGrip("),
                "el agarre del tridente no depende del estado");
        assertTrue(mixin.contains("rotationY(lookYaw).mul(newQuaternionf().rotationX(lookPitch))"),
                "el tridente no se orienta a la mirada del jugador");
        assertTrue(mixin.contains("PikeHold.halberdY(") && mixin.contains("PikeHold.armCenterX("),
                "la alabarda no se apoya en las constantes del agarre");
        assertFalse(mixin.contains("0.55F"), "volvio la escala chica del tridente");
    }

    @Test
    @DisplayName("cargar el tiro del tridente no frena al jugador")
    void chargingTheTridentDoesNotSlow() {
        String mixin = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "LocalPlayerBowMixin.java")).replaceAll("\\s+", "");
        assertTrue(mixin.contains("instanceofTridentItem"),
                "el freno de usar item no contempla el tridente");
        assertTrue(mixin.contains("correction=1.0F/VANILLA_USE_SLOWDOWN;"),
                "la correccion del tridente tiene que deshacer el x0.2 de vanilla");
    }
}
