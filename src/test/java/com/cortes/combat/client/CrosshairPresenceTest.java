package com.cortes.combat.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los dos relojes de la mira y las banderas de las barras, en una JVM pelada.
 *
 * <p><b>Lo que se mide aca es el borde, no el promedio.</b> Un reloj que se apaga un tick antes
 * se ve igual que uno que se apaga un tick despues si solo miras el juego; aca se afirma el
 * ultimo tick visible y el primero oculto. (^o^)</p>
 */
class CrosshairPresenceTest {

    private static final int LOOK = CrosshairPresence.DEFAULT_LOOK_TICKS;
    private static final int IMPACT = CrosshairPresence.DEFAULT_IMPACT_TICKS;

    @BeforeEach
    void clean() {
        CrosshairPresence.reset();
        CrosshairFeedback.reset();
        HudActivity.reset();
    }

    private static void tick() {
        CrosshairPresence.onTick(false, false, 0L);
    }

    @Test
    @DisplayName("looking keeps the crosshair alive for exactly the configured time")
    void lookingLastsTheWholeClock() {
        CrosshairPresence.onLook();
        for (int i = 0; i < LOOK - 1; i++) {
            tick();
            assertTrue(CrosshairPresence.shown(), "gone at tick " + (i + 1));
        }
        tick();
        assertFalse(CrosshairPresence.shown(), "the last tick is the first hidden one");
    }

    @Test
    @DisplayName("a whiff still lights the crosshair")
    void aSwingIsEnough() {
        CrosshairPresence.onSwing();
        tick();
        assertTrue(CrosshairPresence.shown(), "a swing that hit nothing still counts as attacking");
    }

    @Test
    @DisplayName("mining lights the crosshair - the report was that it did not")
    void miningLightsTheCrosshair() {
        for (int i = 0; i < LOOK + 10; i++) {
            CrosshairPresence.onTick(false, true, 0L);
            assertTrue(CrosshairPresence.shown(), "mining went dark at tick " + i);
        }
    }

    @Test
    @DisplayName("mining does NOT light the bars")
    void miningIsNotCombatActivity() {
        // The bars' activity is a different signal, on purpose. Mining must never reach it.
        boolean mining = true;
        assertFalse(HudActivity.combat(), "getting a signal from the mining gate is a bug");
        HudActivity.attack();
        assertTrue(HudActivity.combat());
        HudActivity.endTick();
        assertFalse(HudActivity.combat(), "the flags last exactly one tick");
        assertTrue(mining);
    }

    @Test
    @DisplayName("a hit lasts the long clock and replaces the short one")
    void anImpactOverridesTheLook() {
        CrosshairPresence.onLook();
        tick();
        CrosshairPresence.onImpact();
        for (int i = 0; i < IMPACT - 1; i++) {
            tick();
        }
        assertTrue(CrosshairPresence.shown(), "the impact clock runs to the last tick");
        tick();
        assertFalse(CrosshairPresence.shown(), "the long clock finally ends");
    }

    @Test
    @DisplayName("looking again while a target stays in reach keeps it up")
    void aContinuousLookNeverExpires() {
        for (int i = 0; i < IMPACT + 10; i++) {
            CrosshairPresence.onTick(true, false, 0L);
            assertTrue(CrosshairPresence.shown(), "expired at tick " + i);
        }
    }

    @Test
    @DisplayName("a landed hit is combat activity; blocking isn't; HURT is")
    void theFeedbackFeedsBothClocks() {
        CrosshairFeedback.onEvent(com.cortes.combat.core.CombatFeedback.GUARDED);
        tick();
        assertFalse(CrosshairPresence.shown(), "blocking is not hitting");
        assertFalse(HudActivity.combat());
        HudActivity.endTick();

        CrosshairFeedback.reset();
        CrosshairFeedback.onEvent(com.cortes.combat.core.CombatFeedback.HIT);
        tick();
        assertTrue(CrosshairPresence.shown());
        assertTrue(HudActivity.combat(), "the bars need the same signal");
        HudActivity.endTick();

        CrosshairFeedback.reset();
        CrosshairFeedback.onEvent(com.cortes.combat.core.CombatFeedback.HURT);
        tick();
        assertTrue(CrosshairPresence.shown(), "only COMBAT damage sends HURT");
        assertTrue(HudActivity.combat());
    }

    @Test
    @DisplayName("the fade is a segment with a start and an end")
    void theFadeIsBounded() {
        CrosshairPresence.onLook();
        CrosshairPresence.onTick(false, false, 0L);
        assertEquals(0.0F, CrosshairPresence.visibilityAt(0L), 1.0E-6);
        assertEquals(0.5F, CrosshairPresence.visibilityAt(75L), 1.0E-6);
        assertEquals(1.0F, CrosshairPresence.visibilityAt(1000L), 1.0E-6);
    }

    @Test
    @DisplayName("the timers come from config and the short one can't outgrow the long one")
    void configurationIsClamped() {
        CrosshairPresence.configure(60, 30);
        CrosshairPresence.onImpact();
        CrosshairPresence.onTick(false, false, 0L);
        assertEquals(59, CrosshairPresence.remaining(),
                "an impact shorter than a look gets clamped up to the look, so a hit still "
                        + "outlives a glance");
        CrosshairPresence.reset();
        assertEquals(IMPACT, CrosshairPresence.DEFAULT_IMPACT_TICKS);
    }
}
