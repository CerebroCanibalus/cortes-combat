package com.cortes.combat.attack;

import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El duelo no carga, y la respuesta no se escribe cuatro veces.
 *
 * <h2>Por que un guard de fuente</h2>
 *
 * <p>Porque el defecto que cierra no se ve en el codigo: los cuatro caminos de la carga (el dano
 * del server, el ratio que se sincroniza, la prediccion de la main y la de la offhand) son
 * correctos <b>por separado</b> y se contradicen entre si. El jugador ve una barra que se llena y
 * pega plano, o al reves, y desde una captura no se puede decir cual de los cuatro miente.</p>
 *
 * <p><b>La fuente se lee SIN comentarios</b> ({@link SourceCode#strip}): este proyecto ya pago
 * tres veces por un guard que encuentra su propia explicacion.</p>
 */
class DuelChargeTest {

    private static final Path SRC = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String code(String relative) {
        Path file = SRC.resolve(relative);
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

    @Test
    @DisplayName("a duel never charges, and that is a rule of the table")
    void aDuelDoesNotCharge() {
        assertFalse(HandRules.chargeAllowed(WeaponProfile.SWORD, WeaponProfile.SWORD),
                "dos espadas son un duelo: no hay mano con la que sostener el golpe");
        assertFalse(HandRules.chargeAllowed(WeaponProfile.AXE, WeaponProfile.WARHAMMER),
                "el duelo es de las duales, no de las espadas: cualquier par dual no carga");
        assertTrue(HandRules.chargeAllowed(WeaponProfile.SWORD, WeaponProfile.NONE),
                "una espada y la otra mano vacia no son un duelo: la espada carga como siempre");
        assertTrue(HandRules.chargeAllowed(WeaponProfile.SWORD, WeaponProfile.DAGGER),
                "una daga no es dual, asi que no hay duelo y no hay nada que apagar");
        assertTrue(HandRules.chargeAllowed(WeaponProfile.GUANTES, WeaponProfile.GUANTES),
                "el par de guanteletes no es un duelo (tiene su propia pregunta): lo suyo es el "
                        + "turno, y su perfil no carga de por si");
    }

    @Test
    @DisplayName("the four charge paths ask the same door")
    void everyChargePathAsksTheSameDoor() {
        // El dano del server y el ratio que se sincroniza: los dos leen el perfil de la carga.
        assertTrue(code("attack/CombatEngine.java").contains("chargeFor("),
                "the server's damage has to ask the duel-aware charge, or a duel pays a charge "
                        + "bonus for a hold the design says cannot exist");
        assertTrue(code("net/ModNetworking.java").contains("chargeFor("),
                "the synced ratio is what draws the bar: if it skips the door the bar fills for "
                        + "a swing that will land flat");
        assertTrue(code("client/SwingInputHandler.java").contains("chargeFor("),
                "the main hand's prediction: the wind-up, the FOV and the bar all hang off it");
        assertTrue(code("client/OffhandSwing.java").contains("chargeFor("),
                "and the offhand's prediction, which is the other half of the same duel");
    }

    @Test
    @DisplayName("the ticker drives BOTH hands, or the off hand's clock never recovers")
    void theTickerDrivesBothHands() {
        // **El bug que reporto el playtest: "la espada de la offhand no pega".** El duelo tiene
        // un cooldown por mano, y el reloj de la offhand no se tickeaba: despues del primer golpe
        // de la izquierda quedaba clavado para siempre y el server rechazaba todos los siguientes
        // en silencio. Lo mismo con la carga, que se quedaba en cero ticks. (^_^)
        for (String leg : List.of("src/main/java/com/cortes/combat/attack/CombatTicker.java",
                "src/v120/java/com/cortes/combat/attack/CombatTicker.java")) {
            String ticker = SourceCode.strip(Path.of(leg));
            assertTrue(ticker.contains("tickCooldown(player, com.cortes.combat.core.weapon.Hand.OFF)"),
                    leg + ": el cooldown de la offhand no se tickea, asi que no se recupera nunca");
            assertTrue(ticker.contains("tickCharge(player, com.cortes.combat.core.weapon.Hand.OFF)"),
                    leg + ": y la carga de la offhand se queda en cero ticks");
        }
    }

    @Test
    @DisplayName("the duel gate is written once, in the table")
    void theDuelGateIsWrittenOnce() {
        String rules = code("core/weapon/HandRules.java");
        assertTrue(rules.contains("public static boolean chargeAllowed("),
                "the rule lives in HandRules, which is pure and testable on a bare JVM");
        // Y nadie lo decide por su cuenta comparando políticas.
        for (String file : List.of("attack/CombatEngine.java", "client/SwingInputHandler.java",
                "client/OffhandSwing.java", "net/ModNetworking.java")) {
            assertFalse(code(file).contains("HandPolicy.DUAL"),
                    file + " decides the duel by comparing the policy: that is a second opinion "
                            + "about the table, and the table is written once");
        }
    }
}
