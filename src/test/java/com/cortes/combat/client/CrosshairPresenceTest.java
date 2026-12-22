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
    @DisplayName("mining lights the crosshair - the report was that it did not")
    void miningLightsTheCrosshair() {
        for (int i = 0; i < LOOK + 10; i++) {
            CrosshairPresence.onTick(false, true, 0L);
            assertTrue(CrosshairPresence.shown(), "mining went dark at tick " + i);
        }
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
}
