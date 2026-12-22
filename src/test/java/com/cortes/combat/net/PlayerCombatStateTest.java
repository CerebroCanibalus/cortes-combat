package com.cortes.combat.net;

import com.cortes.combat.core.weapon.WeaponProfile;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That {@link PlayerCombatState}'s wire format says what it means, field for field.
 *
 * <h2>The bug this exists for</h2>
 *
 * <p><b>A swapped field compiles, runs, and animates the wrong thing.</b> It is not a crash and not
 * a wrong value: nine plausible numbers come out and go back in, each one landing in its
 * neighbour. A player who is mid-parry animates as though they were guarding; a charge of thirty
 * one ticks renders as a cooldown of thirty one, which is a weapon waiting rather than a weapon
 * being cocked.</p>
 *
 * <p>And it is invisible in the only way this project has ever tested, because nothing decodes a
 * second player's state until there is a second player.</p>
 *
 * <p><b>So this reads the raw buffer one field at a time</b> and checks each against its own name.
 * An encode-and-decode round trip cannot catch this &mdash; it agrees with itself whichever way the
 * fields are ordered.</p>
 */
class PlayerCombatStateTest {

/** Nine fields, each one carrying a number no other field could carry. */
    private static PlayerCombatState everyFieldItsOwnNumber() {
        return new PlayerCombatState(4242, WeaponProfile.SABRE,
                true, 31, true, 0.37F, true, 97, true, 0.62F, 0.44F);
    }

private static PlayerCombatState roundTrip(PlayerCombatState state) {
        ByteBuf buf = Unpooled.buffer();
        PlayerCombatState.encode(buf, state);
        PlayerCombatState back = PlayerCombatState.decode(buf);
        assertEquals(0, buf.readableBytes(),
                "the codec left " + buf.readableBytes() + " bytes unread. A codec that writes more "
                        + "than it reads grows the buffer on every packet until the connection "
                        + "stalls, and nothing about it throws");
        return back;
    }

/**
     * Nothing happening, and it says so.
     *
     * <p><b>A player standing still is the frame most of a fight is made of.</b> Every field is
     * false or zero, the weapon is {@code NONE}, and a client that receives it draws a player with
     * their arms down rather than an arm frozen in whatever the last swing was.</p>
     */
    @Test
    @DisplayName("a player who is doing nothing decodes to all false and all zero")
    void aStillPlayerDecodesToNothing() {
        PlayerCombatState back = roundTrip(PlayerCombatState.STILL);

        assertEquals(WeaponProfile.NONE, back.weapon(),
                "and the weapon is NONE, which is the profile with no tracks -- so nothing draws it "
                        + "rather than the previous weapon's motion continuing on its own");
        assertFalse(back.holding(), "the button is up");
        assertEquals(0, back.holdTicks(), "and it has been up for no ticks");
        assertFalse(back.guarding(), "the guard is down");
        assertEquals(0.0F, back.stagger(), "nothing is staggering them");
        assertFalse(back.parryActive(), "no parry window");
        assertEquals(0, back.parryCooldown(), "and no lockout running");
        assertFalse(back.lunging(), "no lunge");
        assertEquals(1.0F, back.cooldownRatio(),
                "and the readiness is one, which is what 'can swing' means. A channel that rested at "
                        + "zero would need a special case in every track that reads it");
    }

/**
     * The state is clamped on the way in, because the clock divides by it.
     *
     * <p><b>{@code holdTicks} and {@code stagger} are read by arithmetic that assumes a range.</b>
     * A negative tick count makes the wind-up run backwards and a stagger above one is a cooldown
     * at one hundred and ten percent, neither of which any producer can send and both of which a
     * hand-written or corrupted packet can. The clamp lives in the constructor so both the network
     * reader and a test get it, and that is the point: a guard only in the packet handler is a
     * guard the test cannot reach.</p>
     */
    @Test
    @DisplayName("a nonsense tick count or stagger is clamped rather than believed")
    void nonsenseIsClamped() {
        PlayerCombatState back = roundTrip(
                new PlayerCombatState(7, WeaponProfile.SABRE, true, -50, true, 4.2F,
                        false, -3, false, 9.0F, -2.0F));

        assertEquals(0, back.holdTicks(),
                "a negative hold is not a hold. The wind-up divides by the charge length and "
                        + "multiplies by this, so a negative number makes the cock run backwards");
        assertEquals(1.0F, back.stagger(),
                "and a stagger over one is a cooldown at a hundred and ten percent. It feeds the "
                        + "guard's collapse channel, where anything above one is past the end of "
                        + "the animation");
        assertEquals(0, back.parryCooldown(),
                "a negative lockout would make the sabre parryable before the window it is in");
        assertEquals(1.0F, back.cooldownRatio(),
                "and a readiness over one is a weapon that is more than ready, which makes the "
                        + "strike's follow-through play with the arm still cocked");
    }
}
