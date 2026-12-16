package com.cortes.combat.pose;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.HandPolicy;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.thirdperson.BodyPoses;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelMotion;
import com.cortes.combat.viewmodel.ViewModelProfile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El golpe del cuerpo con inercia y las animaciones propias de cada arma. (o_o)
 */
class ThirdPersonSwingTest {

    private static final ChargeProfile CHARGES = new ChargeProfile(true, 1.0F, 40);

    private static ViewModelInput swing(float windup, float strike, int seed) {
        return new ViewModelInput(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, seed,
                0.0F, 0.0F, 0.0F, 0.0F, windup, strike, true);
    }

    private static BodyPose body(WeaponProfile weapon, ViewModelProfile viewmodel,
                                 boolean twoHanded, ViewModelInput frame, String stance) {
        return PoseSolver.body(new PoseState(weapon, CHARGES, GuardProfile.NONE, false,
                frame, viewmodel, twoHanded, 0.0F, 0.0F, stance));
    }

    private static BodyPose pose(WeaponProfile weapon, ViewModelInput frame, String stance) {
        return body(weapon, ViewModelDefaults.of(weapon), weapon == WeaponProfile.HALBERD,
                frame, stance);
    }

    @Test
    @DisplayName("el reloj del cuerpo carga rapido antes del tajo, y el tajo no salta")
    void theBodyClockAnticipatesBeforeTheCut() {
        ViewModelMotion motion = new ViewModelMotion();
        motion.onStrike(0.0F, 6);

        ViewModelInput release = motion.snapshot(0.0F, 0.0F);
        assertTrue(release.bodySwinging(), "el frame del click tiene que tener el reloj del cuerpo vivo");
        assertEquals(0.0F, release.bodyWindup(), 1.0E-6, "un tap arranca la carga desde cero");
        assertEquals(0.0F, release.bodyStrike(), 1.0E-6, "el tajo no puede saltar en el click");

        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        ViewModelInput first = motion.snapshot(0.0F, 0.0F);
        assertTrue(first.bodyWindup() > 0.5F && first.bodyStrike() == 0.0F,
                "el primer tick carga rapido pero todavía no pega: " + first.bodyWindup());
        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        ViewModelInput cocked = motion.snapshot(0.0F, 0.0F);
        assertTrue(cocked.bodyWindup() > 0.95F && cocked.bodyStrike() == 0.0F,
                "la carga llega al tope antes del tajo: " + cocked.bodyWindup());

        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        ViewModelInput firstCut = motion.snapshot(0.0F, 0.0F);
        assertTrue(firstCut.bodyStrike() > 0.0F && firstCut.bodyStrike() < 0.5F,
                "el tajo arranca con inercia, no en uno: " + firstCut.bodyStrike());

        float peak = 0.0F;
        for (int i = 0; i < 14; i++) {
            motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
            peak = Math.max(peak, motion.snapshot(0.0F, 0.0F).bodyStrike());
        }
        assertTrue(peak > 0.95F, "el tajo llega al fondo, pico " + peak);
        assertEquals(0.0F, motion.snapshot(0.0F, 0.0F).bodyStrike(), 1.0E-6,
                "y vuelve al reposo cuando termina");
    }

    @Test
    @DisplayName("el hombro del arma al hombro sigue pitch y yaw exactos de la ballesta")
    void theCrossbowAimFollowsTheLookExactly() {
        ViewModelInput rest = ViewModelInput.RESTING;
        BodyPose arc = PoseSolver.body(new PoseState(WeaponProfile.ARCABUZ, CHARGES,
                GuardProfile.NONE, false, rest, ViewModelDefaults.of(WeaponProfile.ARCABUZ),
                false, 25.0F, -35.0F, null));
        BodyPose base = BodyPoses.aiming(1.0F);
        assertEquals(base.rightArmPitch() + 25.0F, arc.rightArmPitch(), 1.0E-4,
                "el pitch de la mirada entra entero en el brazo del arma (o_o)");
        assertEquals(base.leftArmPitch() + 25.0F, arc.leftArmPitch(), 1.0E-4,
                "y tambien en el otro brazo");
        assertEquals(base.rightArmYaw() - 35.0F, arc.rightArmYaw(), 1.0E-4,
                "el yaw de la mirada entra en los dos yaws del hombro");
        assertEquals(base.leftArmYaw() - 35.0F, arc.leftArmYaw(), 1.0E-4,
                "como en animateCrossbowHold de vanilla");

        BodyPose colimador = PoseSolver.body(new PoseState(WeaponProfile.NONE, CHARGES,
                GuardProfile.NONE, false, rest, ViewModelDefaults.colimador(), true,
                25.0F, -35.0F, null));
        assertEquals(arc, colimador,
                "el Colimador usa el mismo hombro exacto que el arcabuz y la ballesta");
    }

    @Test
    @DisplayName("tridente y lanza comparten estocada al frente, y el cuchillo apunta al frente")
    void pikeAndDaggerPointForward() {
        BodyPose lanceIdle = pose(WeaponProfile.HALBERD, ViewModelInput.RESTING, "lanza");
        assertTrue(lanceIdle.rightArmPitch() <= -68.0F,
                "la lanza en reposo tiene que apuntar totalmente al frente: " + lanceIdle.rightArmPitch());

        BodyPose trident = pose(WeaponProfile.TRIDENT, swing(0.0F, 1.0F, 1), "corte");
        BodyPose lance = pose(WeaponProfile.HALBERD, swing(0.0F, 1.0F, 1), "lanza");
        assertEquals(trident, lance, "tridente y alabarda en lanza usan la misma estocada");
        assertTrue(trident.rightArmPitch() <= -80.0F,
                "la estocada sale al frente con el brazo extendido: " + trident.rightArmPitch());
        assertTrue(trident.bodyPitch() > 5.0F,
                "y el cuerpo acompana hacia adelante: " + trident.bodyPitch());

        for (int seed = 0; seed < 3; seed++) {
            BodyPose dagger = pose(WeaponProfile.DAGGER, swing(0.0F, 1.0F, seed), null);
            assertTrue(dagger.rightArmPitch() < -55.0F,
                    "cada variante del cuchillo sale al frente (seed " + seed + "): "
                            + dagger.rightArmPitch());
        }
        assertNotEquals(pose(WeaponProfile.DAGGER, swing(0.0F, 1.0F, 0), null),
                pose(WeaponProfile.DAGGER, swing(0.0F, 1.0F, 1), null),
                "las apuñaladas y los tajos del cuchillo tienen que verse distintos");
    }

    @Test
    @DisplayName("puños en gancho, alabarda de corte con dos manos y hoz horizontal alternada")
    void fistsHalberdAndHoeHaveTheirOwnSwings() {
        BodyPose fistsRest = pose(WeaponProfile.UNARMED, ViewModelInput.RESTING, null);
        assertTrue(fistsRest.rightArmPitch() < 0.0F && fistsRest.leftArmPitch() < 0.0F,
                "en reposo los puños van un poco al frente (o_o)");

        BodyPose rightHookCocked = pose(WeaponProfile.UNARMED, swing(1.0F, 0.0F, 0), null);
        BodyPose rightHook = pose(WeaponProfile.UNARMED, swing(0.0F, 1.0F, 0), null);
        BodyPose leftHook = pose(WeaponProfile.UNARMED, swing(0.0F, 1.0F, 1), null);
        assertTrue(rightHook.rightArmPitch() < leftHook.rightArmPitch(),
                "el gancho derecho mueve el brazo derecho por delante");
        assertTrue(leftHook.leftArmPitch() < rightHook.leftArmPitch(),
                "y el izquierdo mueve el izquierdo");
        assertTrue(rightHookCocked.rightArmYaw() > 0.0F && rightHook.rightArmYaw() < 0.0F,
                "el gancho arranca afuera y cruza al frente en arco");

        BodyPose cutIdle = pose(WeaponProfile.HALBERD, ViewModelInput.RESTING, "corte");
        BodyPose cutCock = pose(WeaponProfile.HALBERD, swing(1.0F, 0.0F, 1), "corte");
        BodyPose cutOut = pose(WeaponProfile.HALBERD, swing(0.0F, 1.0F, 1), "corte");
        assertTrue(cutCock.rightArmPitch() < cutOut.rightArmPitch() - 60.0F,
                "el tajo de la alabarda baja desde arriba: " + cutCock.rightArmPitch()
                        + " -> " + cutOut.rightArmPitch());
        assertTrue(Math.abs(cutCock.leftArmPitch() - cutOut.leftArmPitch()) > 30.0F,
                "y la segunda mano baja con la hoja");
        assertTrue(cutIdle.rightArmPitch() < 0.0F && cutIdle.leftArmPitch() < 0.0F,
                "las dos manos van al mango en la alabarda");

        assertEquals(HandPolicy.TWO_HANDED, HandRules.policyOf(WeaponProfile.HOE),
                "la hoz ahora es de dos manos");
        BodyPose hoeWindup0 = pose(WeaponProfile.HOE, swing(1.0F, 0.0F, 0), null);
        BodyPose hoeWindup1 = pose(WeaponProfile.HOE, swing(1.0F, 0.0F, 1), null);
        BodyPose hoeOut0 = pose(WeaponProfile.HOE, swing(0.0F, 1.0F, 0), null);
        BodyPose hoeOut1 = pose(WeaponProfile.HOE, swing(0.0F, 1.0F, 1), null);
        assertTrue(hoeWindup0.rightArmYaw() > hoeWindup1.rightArmYaw(),
                "la hoz alterna el lado del amague con la paridad del seed");
        assertTrue(hoeOut0.rightArmYaw() < hoeOut1.rightArmYaw(),
                "y el slash sale al otro lado en la siguiente pasada");
        assertTrue(hoeOut0.bodyYaw() * hoeOut1.bodyYaw() < 0.0F,
                "el torso gira hacia lados opuestos");
        for (BodyPose hoe : new BodyPose[]{hoeWindup0, hoeOut0}) {
            assertTrue(hoe.rightArmPitch() <= -64.0F && hoe.rightArmPitch() >= -82.0F,
                    "la hoz barre en horizontal, no en diagonal: " + hoe.rightArmPitch());
            assertTrue(Math.abs(hoe.rightArmPitch() - hoe.leftArmPitch()) < 0.01F,
                    "las dos manos van juntas en el slash de la hoz");
        }
    }
}
