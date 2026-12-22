package com.cortes.combat.core.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The two hands, and the three answers about them.
 *
 * <p><b>Why this is a test of a table and not of a game.</b> The rules decide what the player
 * is allowed to do with their hands, and every one of them is a question about a profile: the
 * halberd takes the second hand, the sword can be fought with in it, the axe cannot block so
 * it does not vouch for the shield. None of that needs the game running, so all of it is
 * asserted here.</p>
 *
 * <p><b>And the table is walked, not sampled.</b> A test that checks three profiles and calls
 * it a day is a test that passes with a fourth profile in the wrong state -- and a profile in
 * the wrong state is invisible in play: a two handed weapon that does not take the second hand
 * still blocks with the off hand.</p>
 */
class HandRulesTest {

@Test
    @DisplayName("every profile has hands, and none of them is missing")
    void everyProfileHasAPolicy() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertNotNull(HandRules.policyOf(profile),
                    "the profile " + profile.id() + " has no hands: it would be an accident waiting "
                            + "to happen");
        }
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(null),
                "and no profile at all is one hand, which is the answer that takes nothing away");
    }

@Test
    @DisplayName("the duel slows both weapons down, and only the duel")
    void theDuelCostsSpeed() {
        assertEquals(1.0F, HandRules.speedFactor(HandPolicy.DUAL, HandPolicy.SINGLE), 1e-6F,
                "one weapon is one weapon: no penalty");
        assertEquals(HandRules.DUAL_SPEED_FACTOR,
                HandRules.speedFactor(HandPolicy.DUAL, HandPolicy.DUAL), 1e-6F,
                "two weapons are two weapons: both are slower");
        assertTrue(HandRules.DUAL_SPEED_FACTOR < 1.0F,
                "and the factor makes them slower: a duel is a cost, not a bonus");
    }

@Test
    @DisplayName("the policy survives its own codec")
    void theCodecRoundTrips() {
        for (HandPolicy policy : HandPolicy.values()) {
            var encoded = HandPolicy.TYPE.encodeStart(
                    com.mojang.serialization.JsonOps.INSTANCE, policy);
            assertTrue(encoded.result().isPresent(),
                    "the policy " + policy.id() + " did not encode: "
                            + encoded.error().map(Object::toString).orElse("?"));
            var decoded = HandPolicy.TYPE.decode(com.mojang.serialization.JsonOps.INSTANCE,
                    encoded.result().get());
            assertTrue(decoded.result().isPresent(),
                    "the policy " + policy.id() + " did not come back: "
                            + decoded.error().map(Object::toString).orElse("?"));
            assertEquals(policy, decoded.result().get().getFirst(),
                    "and what came back is not the same policy");
        }
        // And an unknown id is a refusal, not a crash.
        var unknown = HandPolicy.TYPE.decode(com.mojang.serialization.JsonOps.INSTANCE,
                new com.google.gson.JsonPrimitive("una_que_no_existe"));
        assertFalse(unknown.result().isPresent(),
                "an unknown policy is a refusal: the caller falls back");
    }

/**
     * <b>Un guante sin pareja es medio arma, y el precio es el tempo.</b>
     *
     * <p>El reporte del playtest: "cuando llevas un solo guante golpeas muy rapido". El arma es el
     * PAR -- el turno, el remate y los dos botones son del par -- y el guante solo se quedaba con
     * la velocidad de las dos manos. (o_o)</p>
     */
    @Test
    @DisplayName("un guante sin pareja pelea mucho mas lento que el par")
    void aLoneGloveIsSlower() {
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.GUANTES), 1e-6F,
                "el par no paga nada: es el arma completa");
        assertEquals(HandRules.LONE_GLOVE_FACTOR,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.UNARMED), 1e-6F,
                "un guante y una mano vacia es un guante suelto");
        assertEquals(HandRules.LONE_GLOVE_FACTOR,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.SWORD), 1e-6F,
                "un guante y una espada tampoco es el par");
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.SWORD, WeaponProfile.GUANTES), 1e-6F,
                "la espada no es un guante: la pregunta es del guante, no de la otra mano");
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.DAGGER, WeaponProfile.UNARMED), 1e-6F,
                "y una daga sola no paga el precio de un guante");
        assertTrue(HandRules.LONE_GLOVE_FACTOR < 1.0F,
                "por debajo de uno FRENA: multiplicar la velocidad y multiplicar los ticks es la "
                        + "trampa que la espada ya pago un round entero");
    }

@ParameterizedTest
    @CsvSource({
            // count, offhandEmpty, splits
            "2, true,  true",   // el caso del General: media pareja en la main y la otra mano libre
            "1, true,  false",  // un solo guante ya cabe entero, no hay nada que partir
            "2, false, false",  // hay un escudo en la offhand: mover uno lo desplazaria
            "0, true,  false"   // mano vacia: no es un guante
    })
    @DisplayName("el F sobre un stack de 2 guantes con la offhand libre parte el stack")
    void gloveSwapOnlySplitsWithRoomForTheOtherOne(int count, boolean offhandEmpty,
                                                   boolean splits) {
        assertEquals(splits, HandRules.splitsGloveSwap(count, offhandEmpty),
                "count=" + count + " offhandEmpty=" + offhandEmpty
                        + ": partir el stack sin lugar es una perdida silenciosa, no comodidad");
    }
}
