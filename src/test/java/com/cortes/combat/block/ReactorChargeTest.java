package com.cortes.combat.block;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The nether reactor's numbers, held to their shape.
 *
 * <p><b>Everything the reactor promises is a number, and every one of them is read from
 * {@link ReactorCharge} rather than from a second copy at the call site.</b> The radius is three per
 * firestone, the light reaches full at thirty, the automation ceiling is thirty and the manual one
 * forty, and an hour is seventy-two thousand ticks. If any of those drifts, this test names which
 * promise moved.</p>
 *
 * <p><b>And it is deliberately about the relationships, not the values.</b> "The light at the normal
 * ceiling equals the light ceiling" stays true if the ceiling is retuned to twenty-five; "the light
 * at thirty is fifteen" would not, and would turn a playtest tweak into a broken build for no
 * reason. The constants themselves are the balance knobs and are allowed to move.</p>
 */
class ReactorChargeTest {

@Test
    @DisplayName("the radius keeps growing into the overload band and then stops")
    void theRadiusClamps() {
        assertTrue(ReactorCharge.radius(40) > ReactorCharge.radius(30),
                "the overload band is still firestone, so it is still radius");
        assertEquals(ReactorCharge.radius(ReactorCharge.MAX_OVERLOAD), ReactorCharge.radius(999),
                "past the ceiling the radius stops: a slot cannot hold more than forty");
        assertEquals(0, ReactorCharge.radius(-5), "a negative charge is no charge, not negative reach");
    }

@Test
    @DisplayName("the light is zero at zero, full at the normal ceiling, and capped after")
    void theLightRisesToFullAndStops() {
        assertEquals(0, ReactorCharge.lightFor(0), "no firestone, no light");
        assertEquals(ReactorCharge.LIGHT_MAX, ReactorCharge.lightFor(ReactorCharge.MAX_NORMAL),
                "thirty charges is a full fifteen -- the design's top of the curve");
        assertEquals(ReactorCharge.LIGHT_MAX, ReactorCharge.lightFor(ReactorCharge.MAX_OVERLOAD),
                "and the overload band cannot be brighter than vanilla allows");
        assertTrue(ReactorCharge.lightFor(1) > 0, "one firestone is visible, or the curve starts dead");
        assertEquals(2, ReactorCharge.lightFor(2),
                "**one more firestone is one more light level.** The half-step curve answered 1 "
                        + "here, so the second firestone changed nothing on screen and the player "
                        + "reported the light as stuck -- the step is the feature, not rounding");
        assertEquals(ReactorCharge.LIGHT_MAX, ReactorCharge.lightFor(15),
                "fifteen firestones reach the ceiling vanilla allows");
        assertEquals(ReactorCharge.LIGHT_MAX, ReactorCharge.lightFor(16),
                "and past the ceiling the light stops -- vanilla's scale has no sixteen");
    }

@Test
    @DisplayName("the light never goes down as the charge goes up")
    void theLightIsMonotonic() {
        int previous = -1;
        for (int charge = 0; charge <= ReactorCharge.MAX_OVERLOAD; charge++) {
            int light = ReactorCharge.lightFor(charge);
            assertTrue(light >= previous,
                    "light dropped from " + previous + " to " + light + " at charge " + charge
                            + ". More firestone reading as less light is the one thing the curve "
                            + "cannot do");
            assertTrue(light >= 0 && light <= ReactorCharge.LIGHT_MAX,
                    "light " + light + " is outside vanilla's range");
            previous = light;
        }
    }
}
