package com.cortes.combat.client;

import com.cortes.combat.core.CombatFeedback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los dos relojes de la mira, en una JVM pelada.
 *
 * <p><b>Lo que se mide aca es el borde, no el promedio.</b> Un reloj que se apaga un tick antes
 * se ve igual que uno que se apaga un tick despues si solo miras el juego; aca se afirma el
 * ultimo tick visible y el primero oculto. (^o^)</p>
 */
class CrosshairPresenceTest {

    @BeforeEach
    void clean() {
        CrosshairPresence.reset();
        CrosshairFeedback.reset();
    }

    /** Un tick sin eventos, con un reloj de mentira que no se mueve. */
    private static void tick() {
        CrosshairPresence.onTick(false, 0, 0L);
    }

    @Test
    @DisplayName("looking keeps the crosshair alive for exactly two seconds")
    void lookingLastsFortyTicks() {
        CrosshairPresence.onLook();
        for (int i = 0; i < CrosshairPresence.LOOK_TICKS - 1; i++) {
            tick();
            assertTrue(CrosshairPresence.shown(), "gone at tick " + (i + 1));
        }
        tick();
        assertFalse(CrosshairPresence.shown(), "the fortieth tick is the first hidden one");
    }

    @Test
    @DisplayName("a swing lights it too, even when nothing was hit")
    void aSwingIsEnough() {
        CrosshairPresence.onSwing();
        tick();
        assertTrue(CrosshairPresence.shown(), "a whiff still counts as attacking");
    }

    @Test
    @DisplayName("a hit lasts ten seconds and replaces the short clock")
    void anImpactOverridesTheLook() {
        CrosshairPresence.onLook();
        tick();
        CrosshairPresence.onImpact();
        for (int i = 0; i < CrosshairPresence.IMPACT_TICKS - 1; i++) {
            tick();
        }
        assertTrue(CrosshairPresence.shown(), "the impact clock runs to tick 199");
        tick();
        assertFalse(CrosshairPresence.shown(), "tick 200 is the first hidden one");
    }

    @Test
    @DisplayName("looking again while a target stays in reach keeps it up")
    void aContinuousLookNeverExpires() {
        for (int i = 0; i < 500; i++) {
            CrosshairPresence.onTick(true, 0, 0L);
            assertTrue(CrosshairPresence.shown(), "expired at tick " + i);
        }
    }

    @Test
    @DisplayName("a hurt counter that only goes down is not a new hit")
    void hurtIsAnEdgeNotALevel() {
        CrosshairPresence.onTick(false, 10, 0L);
        for (int i = 2; i <= CrosshairPresence.IMPACT_TICKS; i++) {
            CrosshairPresence.onTick(false, 7, 0L);
        }
        assertFalse(CrosshairPresence.shown(), "a falling hurt counter renewed the clock");
    }

    @Test
    @DisplayName("a rising hurt counter is a hit taken")
    void aRisingHurtTimeIsAnImpact() {
        CrosshairPresence.onTick(false, 0, 0L);
        CrosshairPresence.onTick(false, 10, 0L);
        for (int i = 0; i < 150; i++) {
            CrosshairPresence.onTick(false, 7, 0L);
        }
        assertTrue(CrosshairPresence.shown());
    }

    @Test
    @DisplayName("a landed hit goes through the feedback packet, a block does not")
    void onlyRealHitsExtend() {
        CrosshairFeedback.onEvent(CombatFeedback.GUARDED);
        tick();
        assertFalse(CrosshairPresence.shown(), "blocking is not hitting");

        CrosshairFeedback.reset();
        CrosshairFeedback.onEvent(CombatFeedback.HIT);
        tick();
        assertTrue(CrosshairPresence.shown(), "the server's HIT keeps the crosshair up");
    }

    @Test
    @DisplayName("the fade is a segment with a start and an end")
    void theFadeIsBounded() {
        CrosshairPresence.onLook();
        CrosshairPresence.onTick(false, 0, 0L);
        assertEquals(0.0F, CrosshairPresence.visibilityAt(0L), 1.0E-6);
        assertEquals(0.5F, CrosshairPresence.visibilityAt(75L), 1.0E-6);
        assertEquals(1.0F, CrosshairPresence.visibilityAt(1000L), 1.0E-6);
    }
}
