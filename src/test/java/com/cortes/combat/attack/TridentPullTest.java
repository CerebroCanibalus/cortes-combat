package com.cortes.combat.attack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the trident's two halves are opposites, and that only the charged one is.
 *
 * <h2>The design in one sentence</h2>
 *
 * <p>Its reach is the longest in the game and its charged thrust <b>drags the target in</b>. Those
 * two facts are one weapon: five and a half blocks of corridor is a reach the target leaves before
 * the player can use it again, and pulling brings the second cut back inside. Break either and the
 * other stops making sense &mdash; a trident that reaches far and pushes away spends its range on
 * a gap it just made.</p>
 */
class TridentPullTest {

/** One weapon drags, and the drag is one and a third blocks. */
    @Test
    @DisplayName("one weapon pulls, and it pulls one and a third blocks")
    void onlyTheTridentPulls() {
        assertEquals(1.3F, WeaponTables.pullFor(WeaponProfile.TRIDENT), 1.0E-6F,
                "the number the design settled on");

        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile != WeaponProfile.TRIDENT) {
                assertEquals(0.0F, WeaponTables.pullFor(profile), 1.0E-6F,
                        profile + " drags its target in. The pull is the trident's whole argument "
                                + "and a weapon that also had it would have two ways of being close "
                                + "and neither would be special");
            }
        }
    }

/**
     * The sword loses one point, and only to its own modifier.
     *
     * <p>Vanilla's six materials all read {@code 3 + tier bonus}: four, five, six, seven and
     * eight, plus gold at four. One off each is three, four, five, six and seven. <b>The test
     * asserts the arithmetic and not a table</b>, because the code subtracts from whatever the item
     * says &mdash; which is the whole reason it cannot drift when a mod ships an eighth sword.</p>
     */
    @Test
    @DisplayName("a sword loses one point from its own number, floored at zero")
    void aSwordLosesOne() {
        // Vanilla's six, in the order Tiers declares them.
        float[] vanillaOffsets = {0.0F, 1.0F, 2.0F, 3.0F, 0.0F, 4.0F};
        float[] expected = {2.0F, 3.0F, 4.0F, 5.0F, 2.0F, 6.0F};
        for (int i = 0; i < vanillaOffsets.length; i++) {
            float swordOffset = 3.0F + vanillaOffsets[i];
            assertEquals(expected[i], SwordRebalance.reduced(swordOffset), 1.0E-6F,
                    "the sword whose offset is " + swordOffset + " ends at " + expected[i]);
        }
        assertEquals(0.0F, SwordRebalance.reduced(0.5F), 1.0E-6F,
                "**and it floors at zero rather than going negative.** A mod's sword may declare "
                        + "less than one point of damage, and a negative attack damage is a weapon "
                        + "that heals with a swing animation");
    }

private static String readEvent() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "attack",
                "SwordRebalance.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

private static String read() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "attack",
                "CombatEngine.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }
}
