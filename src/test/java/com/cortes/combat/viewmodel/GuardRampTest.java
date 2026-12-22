package com.cortes.combat.viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.WeaponProfile;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The guard ramp, and the reason it is a ramp.
 *
 * <p>Nothing here was broken and then fixed; this is a channel that did not exist, and the
 * properties below are the ones that decide whether the stance reads as a motion or as a
 * toggle.</p>
 */
class GuardRampTest {

/** The item is ready: no cooldown running, which is {@code 0}, not {@code 1}. */
    private static final float READY = 0.0F;

private static ViewModelMotion held(boolean guarding, int ticks) {
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < ticks; i++) {
            motion.tick(false, 0.0F, 0.0F, guarding, READY, false, false);
        }
        return motion;
    }

/**
     * The value this tick produced, as opposed to the last frame's.
     *
     * <p>{@code snapshot(0)} is the value the previous tick ended on, which is the interpolation
     * convention and the right one: at the start of a tick the player is seeing the frame that
     * just finished. A test that means "what does this tick say" asks for {@code snapshot(1)}.</p>
     */
    private static float now(ViewModelMotion motion) {
        return motion.snapshot(1.0F, 0.0F).guard();
    }

@Test
    @DisplayName("the stance comes back down to nothing")
    void itFinishes() {
        ViewModelMotion motion = held(true, ViewModelMotion.GUARD_RISE_TICKS);
        for (int i = 0; i < ViewModelMotion.GUARD_FALL_TICKS; i++) {
            motion.tick(false, 0.0F, 0.0F, false, READY, false, false);
        }
        assertEquals(0.0F, now(motion), 0.0F,
                "the channel rests at zero, so the stance has to come all the way back");
    }

@Test
    @DisplayName("the collapse is a short marker, and not the stagger's length")
    void theCollapseIsAMarkerAndNotTheStagger() {
        // This test used to assert the opposite, and it was the reason the animation was a piece
        // of crap. The collapse was timed by the item's own vanilla cooldown, on the argument that
        // the animation and the stun could then never drift apart -- which is true, and is the
        // wrong question. A sword's stagger is a hundred ticks. Five seconds of the weapon sliding
        // backwards is not a marker saying "your guard broke", it is a fifth animation the player
        // has to sit through.
        //
        // A collapse is a punch: something happens fast, it is over, and then the weapon is at
        // rest while the gameplay consequence plays out on its own clock. The stagger does not
        // need to be told about it -- it has its own HUD element and its own sound.
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < ViewModelMotion.GUARD_RISE_TICKS; i++) {
            motion.tick(false, 0.0F, 0.0F, true, READY, false, false);
        }
        assertTrue(now(motion) > 0.9F, "sanity: the stance is up before it breaks");

        motion.onGuardBreak();
        float peak = 0.0F;
        for (int tick = 0; tick <= ViewModelMotion.BREAK_TICKS; tick++) {
            // The item is staggered the whole time. The collapse must not care.
            motion.tick(false, 0.0F, 0.0F, false, 0.5F, false, false);
            peak = Math.max(peak, motion.guardBreak());
        }

        assertTrue(peak > 0.9F, "a collapse nobody can see is not an animation, it peaked at " + peak);
        assertTrue(ViewModelMotion.BREAK_TICKS <= 12,
                "and it has to be over in well under a second. It is " + ViewModelMotion.BREAK_TICKS
                        + " ticks; the sword's stagger is a hundred, and copying that number is "
                        + "exactly what made the weapon crawl backwards for five seconds.");
        assertEquals(0.0F, motion.guardBreak(), 0.0F,
                "and gone afterwards, or the sword stays knocked off line long after the hit");
    }

@Test
    @DisplayName("zero cooldown means ready, not fully staggered")
    void zeroCooldownIsReady() {
        // The one mistake that hid the guard pose for two playtest rounds.
        //
        // `ItemCooldowns#getCooldownPercent` returns the fraction REMAINING, and returns zero
        // outright when the item has no cooldown at all. Reading it as "one means ready" made
        // every idle tick look like a full stagger, so the guard channel was forced to zero sixty
        // times a second and the weapon never left the vanilla pose -- which the player reported
        // as "I cover and nothing happens", the same sentence as four unrelated bugs.
        //
        // Both facts are pinned here because both were got wrong the same way, and both are
        // readable off the method name, which is exactly why they were got wrong.
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < ViewModelMotion.GUARD_RISE_TICKS; i++) {
            motion.tick(false, 0.0F, 0.0F, true, 0.0F, false, false);
        }
        assertTrue(now(motion) > 0.9F,
                "no cooldown at all is a ready item, so the stance has to be able to come up");

        ViewModelMotion staggered = new ViewModelMotion();
        for (int i = 0; i < ViewModelMotion.GUARD_RISE_TICKS; i++) {
            staggered.tick(false, 0.0F, 0.0F, true, 0.0F, false, false);
        }
        staggered.tick(false, 0.0F, 0.0F, true, 0.5F, false, false);
        assertEquals(0.0F, now(staggered), 0.0F,
                "and a running cooldown drops the stance on the same tick, because a knock that "
                        + "takes a third of a second to land is not a knock");
    }

@Test
    @DisplayName("a broken guard is not a raised guard")
    void theCollapseReplacesTheStance() {
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < ViewModelMotion.GUARD_RISE_TICKS; i++) {
            motion.tick(false, 0.0F, 0.0F, true, READY, false, false);
        }
        motion.onGuardBreak();
        motion.tick(false, 0.0F, 0.0F, false, 0.5F, false, false);

        Offset duringBreak = ViewModelDefaults.of(WeaponProfile.SWORD)
                .evaluate(motion.snapshot(1.0F, 0.0F));
        assertTrue(motion.snapshot(1.0F, 0.0F).guard() <= 0.2F,
                "the guard channel is down while the item is staggered; the collapse is the "
                        + "BREAK track's job, not six more fall ticks of the GUARD one");
        assertFalse(duringBreak.isZero(),
                "and the sword still moves, because the player has to be able to see the hit land");
    }
}
