package com.cortes.combat.core.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Locale;
import java.util.function.Function;

/**
 * Which hand a swing came from.
 *
 * <p><b>Not {@code InteractionHand}, and that is deliberate.</b> The vanilla enum is a
 * Minecraft type, and everything that travels has to be loadable by a bare JVM test: the
 * payload that carries a hand is pure on purpose, so a test can write a swing, read it back
 * and see what it says without the game on the classpath.</p>
 *
 * <p><b>Two values, and the mapping is fixed.</b> The main hand is the one every existing
 * swing uses, and it stays the default everywhere: a swing that does not say which hand it
 * is was a main hand swing.</p>
 */
public enum Hand {

    MAIN("main"),
    OFF("off");

    private static final Function<String, DataResult<Hand>> BY_ID = id -> {
        String key = id.toLowerCase(Locale.ROOT);
        for (Hand hand : values()) {
            if (hand.id.equals(key)) {
                return DataResult.success(hand);
            }
        }
        return DataResult.error(() -> "Unknown hand: " + id);
    };

    public static final Codec<Hand> TYPE = Codec.STRING.comapFlatMap(BY_ID, hand -> hand.id);

    private final String id;

    Hand(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean isMain() {
        return this == MAIN;
    }

    public boolean isOff() {
        return this == OFF;
    }

    /** The other hand, which is the whole point of having two of them. */
    public Hand other() {
        return this == MAIN ? OFF : MAIN;
    }
}
