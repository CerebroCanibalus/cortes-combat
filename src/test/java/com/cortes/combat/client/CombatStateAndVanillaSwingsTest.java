package com.cortes.combat.client;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.pose.PoseSolver;
import com.cortes.combat.pose.PoseState;
import com.cortes.combat.support.SourceCode;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El estado "en Combate" que gobierna los punos, y las animaciones vanilla de minar e interactuar.
 * (o_o)
 */
class CombatStateAndVanillaSwingsTest {

    private static final ChargeProfile CHARGES = new ChargeProfile(true, 1.0F, 40);

    @Test
    @DisplayName("en Combate se enciende y se apaga con los mismos criterios que la mira reactiva")
    void inCombatFollowsTheReactiveCrosshairCriteria() {
        CrosshairPresence.reset();
        assertFalse(CrosshairPresence.inCombat(), "una partida nueva arranca fuera de combate");

        CrosshairPresence.onSwing();
        assertTrue(CrosshairPresence.inCombat(), "el click enciende el estado en el acto");
        int look = CrosshairPresence.DEFAULT_LOOK_TICKS;
        for (int i = 0; i < look; i++) {
            CrosshairPresence.onTick(false, false, 0L);
        }
        assertFalse(CrosshairPresence.inCombat(), "el reloj corto se apaga al terminar");

        CrosshairPresence.onTick(false, true, 0L);
        assertTrue(CrosshairPresence.inCombat(), "minar tambien enciende el estado, como la mira");

        CrosshairPresence.reset();
        CrosshairPresence.onImpact();
        assertTrue(CrosshairPresence.inCombat(), "un golpe de combate enciende el reloj largo");

        CrosshairPresence.reset();
        assertFalse(CrosshairPresence.inCombat(), "reset apaga el estado");
    }

    @Test
    @DisplayName("sin armas fuera de combate el cuerpo es vanilla; en combate toma la postura de punos")
    void unarmedBodyIsVanillaOutOfCombat() {
        PoseState rest = new PoseState(WeaponProfile.UNARMED, CHARGES, GuardProfile.NONE, false,
                ViewModelInput.RESTING, ViewModelDefaults.of(WeaponProfile.UNARMED),
                false, 0.0F, 0.0F, null);
        assertEquals(BodyPose.NONE, PoseSolver.body(rest.withInCombat(false)),
                "sin arma y fuera de combate el cuerpo no se toca: es la pose de vanilla");

        BodyPose fighting = PoseSolver.body(rest.withInCombat(true));
        assertTrue(fighting.rightArmPitch() < 0.0F && fighting.leftArmPitch() < 0.0F,
                "en combate los punos toman la postura de pelea, como el guantelete: " + fighting);
        assertNotEquals(BodyPose.NONE, fighting);

        ViewModelInput swinging = new ViewModelInput(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, 3,
                0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, true);
        assertEquals(BodyPose.NONE, PoseSolver.body(rest.withChannels(swinging).withInCombat(false)),
                "ni siquiera el reloj del golpe enciende los punos si el estado esta apagado");
    }

    @Test
    @DisplayName("las dos patas gatean la mano vacia y dejan pasar el golpe vanilla de minar y usar")
    void bothLegsGateUnarmedAndVanillaSwings() {
        String solver = flat("src/main/java/com/cortes/combat/pose/PoseSolver.java");
        assertTrue(solver.contains("state.weapon()==WeaponProfile.UNARMED&&!state.inCombat()"),
                "el solver no devuelve la pose vanilla para la mano vacia fuera de combate");
        String state = flat("src/main/java/com/cortes/combat/pose/PoseState.java");
        assertTrue(state.contains("withInCombat(booleannext)"),
                "PoseState no expone el estado en Combate");
        String presence = flat("src/main/java/com/cortes/combat/client/CrosshairPresence.java");
        assertTrue(presence.contains("publicstaticbooleaninCombat()"),
                "CrosshairPresence no ofrece el estado en Combate");

        for (String leg : new String[]{"main", "v120"}) {
            String item = flat("src/" + leg + "/java/com/cortes/combat/client/ItemViewModel.java");
            assertTrue(item.contains("!CrosshairPresence.inCombat()"),
                    leg + ": la mano vacia no consulta el estado en Combate");
            assertTrue(item.contains("player.getAttackAnim(partial)>0.0F"),
                    leg + ": el viewmodel no deja paso a la animacion vanilla de minar/interactuar");
            String model = flat("src/" + leg
                    + "/java/com/cortes/combat/mixin/PlayerModelMixin.java");
            assertTrue(model.contains("BodyPoseDispatcher.drawingOwnSwing(player)"),
                    leg + ": el modelo cancela el swing vanilla sin preguntar si es nuestro golpe");
            assertTrue(model.contains("attackTime>0.0F"),
                    leg + ": la pose pisa la animacion vanilla de minar/interactuar");
        }
    }

    private static String flat(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }
}
