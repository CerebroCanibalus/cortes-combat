package com.cortes.combat.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The cooldown brackets: how far out they sit, and how the bar between them looks.
 *
 * <p>Both halves of the widget are here, and both are pure arithmetic over a cone angle, so they
 * run without the game. That matters more than usual for this class: every number in it has to
 * be right on a screen the author does not own, at a GUI scale the author does not use, with a
 * field of view the player chose. Those are exactly the conditions under which looking at it
 * once proves nothing.</p>
 *
 * <p>The geometry lives in {@link ConeGauge}, not in the layer, because the layer implements
 * {@code LayeredDraw.Layer} and a test that touches it dies with a class loading error before
 * a single assertion runs.</p>
 */
class CooldownBracketLayerTest {

/** The reference screen the one-argument calls stand in for: 1080p at GUI scale two. */
    private static final int REF_HEIGHT = 540;

private static final int REF_WIDTH = 960;

private static final double REF_FOV = 90.0;

@Test
    @DisplayName("a wider cone always draws wider, at every screen and FOV")
    void monotonic() {
        // The one invariant the widget rests on. If it ever inverts the indicator is lying: a
        // sabre would draw tighter than a dagger.
        for (int height : new int[] {360, 540, 720}) {
            for (double fov : new double[] {60, 90, 120}) {
                int previous = 0;
                for (float angle = 0.0F; angle <= 140.0F; angle += 1.0F) {
                    int span = ConeGauge.halfSpan(angle, height, fov, height * 2);
                    assertTrue(span >= previous,
                            "at height " + height + " and " + fov + " FOV, " + angle
                                    + " degrees drew tighter than a narrower cone: "
                                    + previous + " -> " + span);
                    previous = span;
                }
            }
        }
    }

@Test
    @DisplayName("a very wide cone still fits on the screen")
    void screenCap() {
        // The backstop. A wide cone on a narrow window would otherwise run the brackets off the
        // edge, and a bracket drawn off the screen is worse than one at the margin.
        for (int guiWidth : new int[] {320, 480, 640, 960, 1920}) {
            int span = ConeGauge.halfSpan(89.0F, guiWidth / 2, REF_FOV, guiWidth);
            int cap = Math.round(guiWidth * ConeGauge.MAX_SCREEN_FRACTION);
            assertTrue(span <= cap,
                    "span " + span + " exceeds the cap of " + cap + " on a " + guiWidth
                            + " wide GUI");
            assertTrue(span * 2 < guiWidth, "the brackets must not meet across the screen");
        }
    }

@Test
    @DisplayName("the screen cap never makes a wide cone tighter than a narrow one")
    void capPreservesOrder() {
        // A cap that reordered the weapons would be worse than no cap: the indicator would show
        // a halberd tighter than a sword, which is a straight lie.
        for (int guiWidth : new int[] {200, 320, 480, 960, 1920}) {
            int previous = 0;
            for (float angle = 0.0F; angle <= 140.0F; angle += 1.0F) {
                int span = ConeGauge.halfSpan(angle, guiWidth / 2, REF_FOV, guiWidth);
                assertTrue(span >= previous,
                        "on a " + guiWidth + " wide GUI, " + angle
                                + " degrees drew tighter than a narrower cone: "
                                + previous + " -> " + span);
                previous = span;
            }
        }
    }

@Test
    @DisplayName("the brackets never sit on top of the crosshair")
    void clearsTheCrosshair() {
        // The crosshair is 15 pixels and grows on a hit. A bracket inside its silhouette makes
        // the two merge into one blob at exactly the moment the player is trying to aim.
        for (float angle = 0.0F; angle <= 90.0F; angle += 1.0F) {
            int span = ConeGauge.halfSpan(angle);
            assertTrue(span > 30,
                    "a bracket at " + span + "px is too close to the 15px crosshair, cone " + angle);
        }
    }

@Test
    @DisplayName("el emphasis baja de a uno, sin saltos")
    void theEmphasisFallsBackToOne() {
        float previous = ConeGauge.reloadEmphasis(0.0F);
        for (int step = 1; step <= 20; step++) {
            float ratio = step / 20.0F;
            float emphasis = ConeGauge.reloadEmphasis(ratio);
            assertTrue(emphasis <= previous,
                    "el emphasis tiene que bajar de a uno, y en " + ratio + " subio");
            assertTrue(emphasis >= 1.0F,
                    "y nunca puede estar por debajo de uno: " + emphasis);
            previous = emphasis;
        }
        assertEquals(1.0F, ConeGauge.reloadEmphasis(1.0F), 1.0E-6);
    }

@Test
    @DisplayName("the bar never steps: no column is more than a soft gradient from the next")
    void noSteps() {
        // A gradient in even a handful of bands reads as bands. Checked across the range of
        // lengths the widget can produce, from the tightest cone with the crosshair and its
        // bracket subtracted, through to the widest.
        for (int length = 25; length <= 150; length += 5) {
            int biggest = 0;
            for (int i = 0; i < length - 1; i++) {
                biggest = Math.max(biggest,
                        Math.abs(ConeGauge.barAlpha(i + 1, length, length)
                                - ConeGauge.barAlpha(i, length, length)));
            }
            // A smoothstep peaks at about ALPHA * 1.5 / (length - 1), so the bound sits just
            // above the worst case rather than at an arbitrary round number.
            assertTrue(biggest <= 14,
                    "a " + length + " long bar bands instead of fading, biggest jump was "
                            + biggest);
        }
    }

@Test
    @DisplayName("the bar only ever grows: drawn columns keep their brightness and gain one more")
    void fillOnlyGrows() {
        // The bar has to get better, not worse, as the weapon gets ready. "Better" is strictly
        // one more column: no column that was already lit may change brightness, or the player
        // watches the line they are tracking shift under them.
        int length = 40;
        for (int filled = 1; filled <= length; filled++) {
            for (int i = 0; i < filled - 1; i++) {
                assertEquals(ConeGauge.barAlpha(i, length, filled - 1),
                        ConeGauge.barAlpha(i, length, filled),
                        "lit column " + i + " changed brightness when the fill grew to " + filled);
            }
            assertEquals(0, ConeGauge.barAlpha(filled, length, filled),
                    "the bar must stop at the front, not run past it");
        }
    }
}
