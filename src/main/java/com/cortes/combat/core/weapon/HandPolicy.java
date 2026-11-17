package com.cortes.combat.core.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Locale;
import java.util.function.Function;

/**
 * How a weapon occupies the two hands.
 *
 * <p><b>Why this is its own thing and not a boolean.</b> There were two questions hiding in
 * one: "can this weapon be swung with the off hand" (dual combat) and "does this weapon take
 * the off hand away" (two handed weapons). A boolean cannot answer both: a halberd and a
 * greatsword are both "two hands", but only one of them can be fought with two weapons at
 * once, and the difference is not a flag, it is a different kind of hand.</p>
 *
 * <p><b>The three answers, and what each one means in play.</b></p>
 *
 * <ul>
 *   <li>{@link #SINGLE} -- one hand. The other hand is free for a shield, for a second
 *       weapon, or for nothing.</li>
 *   <li>{@link #DUAL} -- the weapon can be fought with in either hand. Two of them and the
 *       player fights with both, at the cost of the speed of both.</li>
 *   <li>{@link #TWO_HANDED} -- the weapon takes both hands. The off hand is occupied: it
 *       cannot guard, it cannot fight, and the player is told so.</li>
 * </ul>
 *
 * <p><b>It comes from the profile, not from the item.</b> The profile is the mould ("the tag
 * carries the mould, never the numbers"), and a weapon's hands are part of its shape, not one
 * of its numbers: the halberd is two handed whether it is made of wood or of netherite. A
 * pack that wants a two handed weapon declares a profile that is two handed, exactly the way
 * it declares a reach.</p>
 *
 * <p><b>Pure on purpose.</b> No Minecraft type in here, so a bare JVM test can walk the
 * whole table and assert the rules -- and the rules are the thing that has to be right,
 * because they decide what the player is allowed to do with their hands.</p>
 */
public enum HandPolicy {

    /**
     * One hand. The other one is the player's to use.
     *
     * <p>The default for everything that is not named below, and the safe answer: an item
     * that says nothing about its hands holds one.</p>
     */
    SINGLE("single"),

    /**
     * The weapon can be fought with in either hand.
     *
     * <p>Two of these and the player has both hands armed. The cost is the speed of both
     * weapons, which is where the balance of the mode lives.</p>
     */
    DUAL("dual"),

    /**
     * The weapon takes both hands.
     *
     * <p>The off hand is occupied while it is held: it does not guard and it does not fight.
     * The player is told, because a shield that silently does nothing is the worst kind of
     * item: it looks like it is doing something.</p>
     */
    TWO_HANDED("two_handed");

    private static final Function<String, DataResult<HandPolicy>> BY_ID = id -> {
        String key = id.toLowerCase(Locale.ROOT);
        for (HandPolicy policy : values()) {
            if (policy.id.equals(key)) {
                return DataResult.success(policy);
            }
        }
        return DataResult.error(() -> "Unknown hand policy: " + id);
    };

    /**
     * The codec, hand written like {@link WeaponProfile}'s.
     *
     * <p>Not {@code StringRepresentable}: that is a Minecraft class, and holding one would
     * put the game on the classpath of anything that touches this enum.</p>
     */
    public static final Codec<HandPolicy> TYPE = Codec.STRING.comapFlatMap(
            BY_ID, policy -> policy.id);

    private final String id;

    HandPolicy(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /**
     * Whether this weapon takes the off hand away.
     *
     * <p><b>Only the two handed ones do.</b> A dual weapon leaves the off hand free -- that
     * is the whole difference between the two kinds, and collapsing them into "needs two
     * hands" would make every dual weapon unusable with a shield, which is the opposite of
     * what dual combat is for.</p>
     */
    public boolean occupiesOffhand() {
        return this == TWO_HANDED;
    }

    /**
     * Whether this weapon can be fought with in the off hand.
     *
     * <p>The question the dual attack asks of the weapon in the off hand, and the answer for
     * a two handed weapon is no: it is already using that hand.</p>
     */
    public boolean canFightInOffhand() {
        return this == DUAL;
    }

    /**
     * The policy at that position in the declaration, or {@code null} if there is none.
     *
     * <p><b>Same rule as {@link WeaponProfile#byOrdinal(int)}:</b> returns null rather than
     * throwing, because a payload from a server whose enum is longer than the client's must
     * not take the connection down.</p>
     */
    public static HandPolicy byOrdinal(int ordinal) {
        HandPolicy[] all = values();
        return ordinal < 0 || ordinal >= all.length ? null : all[ordinal];
    }
}
