package com.cortes.combat.hands;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El Colimador es un arma de dos manos y el brazo izquierdo agarra como el del arcabuz. (o_o)
 * El sonido del cebado se dispara antes de la puerta del haz, que antes lo tapaba. (^_^)
 */
class ColimadorHandsTest {

    @Test
    @DisplayName("el Colimador ocupa las dos manos y su agarre usa la pose del astil")
    void theDrillTakesBothHandsAndHoldsLikeTheArcabuz() {
        String hands = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "hands", "Hands.java"));
        assertTrue(hands.contains("instanceof com.cortes.combat.item.ColimadorItem"),
                "Hands no reconoce al Colimador por item: queda de una mano");
        assertTrue(hands.contains("HandRules.COLIMADOR"),
                "la politica del Colimador no sale de HandRules");
        String rules = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "core", "weapon", "HandRules.java"));
        assertTrue(rules.contains("COLIMADOR = HandPolicy.TWO_HANDED"),
                "HandRules no declara al Colimador de dos manos");
        String solver = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "pose", "PoseSolver.java"));
        assertTrue(solver.contains("state.twoHanded()") && solver.contains("BodyPoses.onTheHaft()"),
                "la pose del cuerpo no le pone la segunda mano al Colimador");
        String dispatcher = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "thirdperson", "BodyPoseDispatcher.java"));
        assertTrue(dispatcher.contains("Hands.policyOf(stack)"),
                "el dispatcher no pregunta por las manos del item en la main");
        assertTrue(solver.contains("BodyPoses.aiming(1.0F, state.lookPitch(), state.lookYaw())")
                        && solver.contains("state.reads(Channel.IGNITE)"),
                "en tercera persona el Colimador no sigue la mirada con el hombro exacto de la ballesta");
        assertTrue(!solver.contains("BodyPoses.loweredForColimador()")
                        && solver.contains("state.weapon() == WeaponProfile.ARCABUZ")
                        && solver.contains("BodyPoses.supportingHaft()"),
                "el apoyo de la mano izquierda va solo para el arcabuz; el Colimador conserva el hombro puro de la ballesta");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String mixin = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "mixin",
                    "PlayerModelMixin.java"));
            assertTrue(mixin.contains("IDLE_ARM_PITCH") && mixin.contains("weaponArm.xRot ="),
                    leg + ": una pose activa no cancela el vaiven de los brazos al caminar");
        }
        String packPose = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes",
                "combat", "client", "PackPose.java"));
        assertTrue(packPose.contains("WeaponData.viewmodelProfile(stack)"),
                "PackPose no lee el componente del item: el cuerpo del Colimador queda en NONE y"
                        + " no se lleva al hombro en tercera persona");
    }

    @Test
    @DisplayName("el sonido del cebado suena antes de la puerta del haz")
    void theChargeSoundIsNotBehindTheFiringGate() {
        String code = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "special", "Colimador.java"));
        int charge = code.indexOf("cortescombat:colimador_charge");
        int gate = code.indexOf("if (!next.firing())");
        assertTrue(charge > 0, "el sonido de cebado no esta en el tick");
        assertTrue(gate > 0, "falta la puerta del haz");
        assertTrue(charge < gate,
                "el sonido del cebado quedo despues del return que sale mientras carga: no suena");
    }
}
