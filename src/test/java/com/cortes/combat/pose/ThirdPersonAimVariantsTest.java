package com.cortes.combat.pose;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.support.SourceCode;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.thirdperson.BodyPoses;
import com.cortes.combat.viewmodel.Channel;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelProfile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tercera persona: la mirada inclina los brazos, los golpes melee varian, el agarre de dos
 * manos va centrado y la alabarda cambia de postura en el cuerpo. (o_o)
 */
class ThirdPersonAimVariantsTest {

    private static final ChargeProfile CHARGES = new ChargeProfile(true, 1.0F, 40);

    private static ViewModelInput chopping(int seed) {
        return new ViewModelInput(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, seed);
    }

    private static ViewModelInput striking(int seed) {
        return new ViewModelInput(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, seed);
    }

    private static BodyPose body(WeaponProfile weapon, ViewModelProfile viewmodel,
                                 boolean twoHanded, ViewModelInput frame, float lookPitch,
                                 String stance) {
        return PoseSolver.body(new PoseState(weapon, CHARGES, GuardProfile.NONE, false,
                frame, viewmodel, twoHanded, lookPitch, stance));
    }

    @ParameterizedTest
    @CsvSource({"SWORD,8.8", "DAGGER,8.8", "HALBERD,8.8", "ARCABUZ,40.0", "COLIMADOR,40.0"})
    @DisplayName("la mirada mueve los brazos, mucho en lo al hombro y poco en melee")
    void theLookPitchMovesTheArms(String name, float expectedDelta) {
        boolean colimador = "COLIMADOR".equals(name);
        WeaponProfile weapon = colimador ? WeaponProfile.NONE : WeaponProfile.valueOf(name);
        ViewModelProfile viewmodel = colimador
                ? ViewModelDefaults.colimador()
                : ViewModelDefaults.of(weapon);
        boolean twoHanded = colimador || weapon == WeaponProfile.HALBERD;
        ViewModelInput rest = ViewModelInput.RESTING;

        float straight = body(weapon, viewmodel, twoHanded, rest, 0.0F, null).rightArmPitch();
        float down = body(weapon, viewmodel, twoHanded, rest, 40.0F, null).rightArmPitch();
        float up = body(weapon, viewmodel, twoHanded, rest, -40.0F, null).rightArmPitch();

        assertTrue(Math.abs((down - straight) - expectedDelta) < 0.01F,
                name + ": mirar abajo 40 grados movio el brazo " + (down - straight)
                        + " en vez de " + expectedDelta + " (o_o)");
        assertTrue(Math.abs((straight - up) - expectedDelta) < 0.01F,
                name + ": mirar arriba 40 grados deberia levantar lo mismo (o_o)");
    }

    @ParameterizedTest
    @CsvSource({"SWORD", "AXE", "PICKAXE", "SHOVEL", "MACE", "TRIDENT", "ROPERA", "HALBERD",
            "WARHAMMER", "DAGGER", "SABRE", "GUANTES", "HOE", "UNARMED"})
    @DisplayName("cada arma melee tiene tres golpes distintos segun el seed")
    void everyMeleeWeaponHasThreeSwings(String name) {
        WeaponProfile weapon = WeaponProfile.valueOf(name);
        ViewModelProfile viewmodel = ViewModelDefaults.of(weapon);
        ViewModelInput frame = viewmodel.reads(Channel.CHOP) ? chopping(0) : striking(0);
        ViewModelInput alternative = viewmodel.reads(Channel.CHOP) ? chopping(1) : striking(1);
        ViewModelInput third = viewmodel.reads(Channel.CHOP) ? chopping(2) : striking(2);
        boolean twoHanded = weapon == WeaponProfile.HALBERD;

        String[] variants = new String[3];
        int i = 0;
        for (ViewModelInput seedFrame : new ViewModelInput[]{frame, alternative, third}) {
            BodyPose pose = body(weapon, viewmodel, twoHanded, seedFrame, 0.0F, null);
            variants[i++] = pose.rightArmPitch() + "," + pose.rightArmYaw() + ","
                    + pose.rightArmRoll() + "," + pose.leftArmPitch();
        }
        assertTrue(!variants[0].equals(variants[1]) && !variants[1].equals(variants[2])
                        && !variants[0].equals(variants[2]),
                name + ": las tres variantes de golpe dieron la misma pose " + variants[0]);
    }

    @Test
    @DisplayName("el agarre de dos manos centra las dos manos con yaws opuestos")
    void theTwoHandedGripIsCentered() {
        BodyPose grip = BodyPoses.onTheHaft();
        assertTrue(grip.rightArmPitch() < 0.0F
                        && Math.abs(grip.rightArmPitch() - grip.leftArmPitch()) < 0.01F,
                "las dos manos tienen que estar a la misma altura del mango");
        assertTrue(grip.rightArmYaw() * grip.leftArmYaw() < 0.0F,
                "los yaws tienen que cruzar en signos opuestos para juntar las manos al centro");

        BodyPose halberd = body(WeaponProfile.HALBERD, ViewModelDefaults.of(WeaponProfile.HALBERD),
                true, ViewModelInput.RESTING, 0.0F, null);
        assertTrue(Math.abs(halberd.rightArmPitch() - grip.rightArmPitch()) < 0.01F
                        && Math.abs(halberd.leftArmPitch() - grip.leftArmPitch()) < 0.01F,
                "la alabarda en reposo no sale con el agarre centrado");

        BodyPose shouldered = body(WeaponProfile.ARCABUZ, ViewModelDefaults.of(WeaponProfile.ARCABUZ),
                false, ViewModelInput.RESTING, 0.0F, null);
        assertTrue(shouldered.rightArmPitch() < -30.0F,
                "el arcabuz conserva el hombro y no recibe el agarre melee (o_o)");
    }

    @Test
    @DisplayName("la postura de la alabarda cambia el cuerpo y lo remoto lee la postura")
    void halberdStanceShowsInThirdPerson() {
        ViewModelProfile cut = ViewModelDefaults.halberdFor("corte");
        ViewModelProfile lance = ViewModelDefaults.halberdFor("lanza");
        BodyPose cutPose = body(WeaponProfile.HALBERD, cut, true, ViewModelInput.RESTING,
                0.0F, "corte");
        BodyPose lancePose = body(WeaponProfile.HALBERD, lance, true, ViewModelInput.RESTING,
                0.0F, "lanza");
        assertTrue(Math.abs(cutPose.rightArmPitch() - lancePose.rightArmPitch()) > 1.0F,
                "corte y lanza tienen que verse distintas en tercera persona en reposo");

        for (String file : new String[]{
                "src/main/java/com/cortes/combat/thirdperson/BodyPoseDispatcher.java",
                "src/main/java/com/cortes/combat/client/RemotePoseStates.java"}) {
            String code = SourceCode.strip(Path.of(file));
            assertTrue(code.contains("ItemStances.modeId") && code.contains("halberdFor"),
                    file + ": no lee la postura activa para la tercera persona (o_o)");
        }
    }
}
