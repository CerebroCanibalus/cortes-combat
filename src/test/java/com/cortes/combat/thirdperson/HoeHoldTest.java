package com.cortes.combat.thirdperson;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La azada en tercera persona: erguida en reposo, acostada al frente al golpear y barriendo con
 * la mocion del brazo. (o_o)
 */
class HoeHoldTest {

    @ParameterizedTest(name = "avance {0} -> inclinacion {1} Y {2} Z {3}")
    @CsvSource({
            "0.0, 0.0, -0.26517, 0.0",
            "0.5, 45.0, -0.28125, -0.28125",
            "1.0, 90.0, 0.0, -0.53033",
    })
    @DisplayName("el agarre pasa de la posicion erguida (hoja arriba) a la acostada al frente")
    void fromUprightToForward(float amount, float tilt, float shiftY, float shiftZ) {
        assertEquals(tilt, HoeHold.tiltX(amount), 1.0E-3F, "inclinacion en X");
        assertEquals(shiftY, HoeHold.shiftY(amount), 1.0E-3F, "corrimiento en Y");
        assertEquals(shiftZ, HoeHold.shiftZ(amount), 1.0E-3F, "corrimiento en Z (adelante)");
        // **El giro de Z es el de la hoja arriba**: 45 (enderezar el PNG) + 180 (el marco del
        // modelo tiene +Y abajo, asi que sin el se veia cabeza al suelo). (o_o)
        assertEquals(225.0F, HoeHold.UPRIGHT_Z, 1.0E-6F);
        assertTrue(HoeHold.gripReach(0.0F) < HoeHold.gripReach(1.0F),
                "en reposo se agarra por la mitad del mango y al atacar mas cerca del regaton");
    }

    @Test
    @DisplayName("el barrido sigue la pose: el amague de un lado y el tajo para el contrario")
    void theSweepFollowsTheArm() {
        BodyPose rest = BodyPoses.onTheHaft();
        BodyPose cocked = BodyPoses.hoeSwing(0, 1.0F, 0.0F);
        BodyPose extended = BodyPoses.hoeSwing(0, 0.0F, 1.0F);
        float windup = HoeHold.sweepDegrees(cocked.rightArmYaw(),
                rest.rightArmYaw(), cocked.bodyYaw(), 1.0F);
        float strike = HoeHold.sweepDegrees(extended.rightArmYaw(),
                rest.rightArmYaw(), extended.bodyYaw(), 1.0F);
        assertTrue(windup * strike < 0.0F,
                "el tajo tiene que cruzar al lado contrario del amague: " + windup + " -> " + strike);
        assertEquals(0.0F, HoeHold.sweepDegrees(cocked.rightArmYaw(),
                rest.rightArmYaw(), cocked.bodyYaw(), 0.0F), 1.0E-6F,
                "en reposo no hay giro de barrido");
        assertEquals(0.0F, HoeHold.slashAmount(0.0F, 0.0F), 1.0E-6F, "en reposo el arma va erguida");
        assertEquals(1.0F, HoeHold.slashAmount(0.6F, 0.6F), 1.0E-6F, "en el tajo va acostada");
    }

    @Test
    @DisplayName("el mixin dibuja la azada con HoeHold y el estado del reloj del cuerpo")
    void theMixinDrawsTheHoeWithItsOwnHold() {
        String mixin = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "GloveInHandLayerMixin.java")).replaceAll("\\s+", "");
        assertTrue(mixin.contains("stack.is(ItemTags.HOES)"), "no hay rama de azada en la capa");
        assertTrue(mixin.contains("BodyPoseDispatcher.hoeSlashAmount("),
                "el tajo de la azada no sale del reloj del cuerpo");
        assertTrue(mixin.contains("HoeHold.sweepDegrees(") && mixin.contains("HoeHold.tiltX(")
                        && mixin.contains("HoeHold.shiftY(") && mixin.contains("HoeHold.shiftZ("),
                "la azada no se apoya en las constantes de HoeHold");
        String dispatcher = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes",
                "combat", "thirdperson", "BodyPoseDispatcher.java"));
        assertTrue(dispatcher.contains("hoeSlashAmount"));
    }
}
