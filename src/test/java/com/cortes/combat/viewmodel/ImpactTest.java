package com.cortes.combat.viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * La reacción de impacto: el arma hace algo distinto cuando el golpe ENTRA. (o_o)
 *
 * <p><b>Qué separa este canal de todos los demás.</b> Los otros salen de la carga o del botón y
 * los dibuja un frame; el impacto llega del servidor cuando confirma el hit, y por eso no viaja
 * en {@link ViewModelInput}. Lo que se puede probar en una JVM pelada es que el canal no
 * contamina el swing (si lo hiciera, se vería al aire), y que cada arma que pelea tiene su propio
 * gesto y no dos iguales.</p>
 */
class ImpactTest {

    private static void tick(ViewModelMotion motion) {
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false, 0.0F);
    }

    @Test
    @DisplayName("el impacto arranca lleno en el frame del golpe y se apaga solo")
    void theImpactIsFullOnTheHitAndDies() {
        ViewModelMotion motion = new ViewModelMotion();
        assertEquals(0.0F, motion.impactAt(0.0F), 1e-6,
                "en reposo el canal vale cero, como todos");

        motion.onImpact();
        assertEquals(1.0F, motion.impactAt(0.0F), 1e-6,
                "el frame del impacto está al máximo: es una sacudida, no una rampa");

        float previous = motion.impactAt(0.0F);
        for (int i = 0; i < ViewModelMotion.IMPACT_TICKS; i++) {
            tick(motion);
            float now = motion.impactAt(0.0F);
            assertTrue(now <= previous, "el impacto sólo baja, en el tick " + i
                    + ": " + now + " contra " + previous);
            previous = now;
        }
        assertEquals(0.0F, motion.impactAt(0.0F), 1e-6,
                "se apaga solo en IMPACT_TICKS, así que ninguna arma necesita un track de deshacer");
    }

    @Test
    @DisplayName("el impacto no viaja en el frame: un golpe al aire no lo enciende")
    void theImpactIsNotPartOfTheFrame() {
        assertEquals(0.0F, Channel.IMPACT.read(ViewModelInput.of(1.0F, 1.0F)), 1e-6,
                "si el canal leyera algo del frame, el swing lo mostraría siempre, diera o no");
    }

    @Test
    @DisplayName("**cada arma que pelea tiene un impacto propio, y no hay dos iguales**")
    void everyFighterHasItsOwnImpact() {
        Set<String> seen = new HashSet<>();
        int armed = 0;
        for (WeaponProfile profile : WeaponProfile.values()) {
            ViewModelProfile view = ViewModelDefaults.of(profile);
            if (view == ViewModelProfile.NONE) {
                continue;
            }
            assertTrue(view.hasImpact(), profile + " pelea y no tiene gesto de impacto");
            Offset atHit = view.impactAt(1.0F, 0.0F, 1);
            assertFalse(atHit.isZero(), profile + " tiene un impacto que no mueve nada");
            assertTrue(seen.add(atHit.toString()),
                    profile + " comparte impacto con otra arma: " + atHit);
            armed++;
        }
        assertTrue(armed >= 10, "se esperaban muchas armas con gesto de impacto, hay " + armed);
    }

    @Test
    @DisplayName("el feedback del servidor enciende el impacto de la mano que golpeó")
    void theServerFeedbackDrivesTheImpact() {
        String net = com.cortes.combat.support.SourceCode.strip(
                java.nio.file.Path.of("src/main/java/com/cortes/combat/net/ModNetworking.java"));
        assertTrue(net.contains("ItemViewModel.onImpact()"),
                "**el gesto de impacto existe y nadie lo enciende**: sin esta llamada el arma "
                        + "nunca reacciona al golpe que entra");
        assertTrue(net.contains("OffhandViewModel.onImpact()"),
                "la mano izquierda del duelo también tiene que reaccionar a su propio golpe");
        assertTrue(net.contains("CombatFeedback.HIT") && net.contains("CombatFeedback.KILL"),
                "sólo un golpe que ENTRA (HIT/KILL) enciende el impacto, nunca GUARDED ni HURT");
    }
}
