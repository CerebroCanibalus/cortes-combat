package com.cortes.combat.item;

import com.cortes.combat.core.weapon.WeaponProfile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That {@link WeaponKinds} draws the line where the design says it does, and that something asks.
 *
 * <h2>Why every profile is asserted by name</h2>
 *
 * <p>Because "a set of profiles fights" is only a fact if you know which ones, and a set that
 * grows by accident is a set nobody decided.</p>
 */
class WeaponKindsTest {

/**
     * The whole set, by name.
     *
     * <p><b>The two absences are the interesting part.</b> {@code NONE} is what every unrecognised
     * item resolves to, so if it were in the set a block would swing; {@code PICKAXE} is the one
     * deliberate exclusion, and it is a decision rather than an oversight.</p>
     */
    @Test
    @DisplayName("the profiles that fight, named one by one")
    void theProfilesThatFight() {
        for (WeaponProfile fights : new WeaponProfile[]{
                WeaponProfile.UNARMED, WeaponProfile.SWORD, WeaponProfile.AXE,
                WeaponProfile.SHOVEL, WeaponProfile.MACE, WeaponProfile.TRIDENT,
                WeaponProfile.ROPERA, WeaponProfile.HALBERD, WeaponProfile.WARHAMMER,
                WeaponProfile.DAGGER, WeaponProfile.SABRE, WeaponProfile.ARCABUZ,
                WeaponProfile.GUANTES}) {
            assertTrue(WeaponKinds.fights(fights), fights + " is meant to fight");
        }

        for (WeaponProfile notAWeapon : new WeaponProfile[]{
                WeaponProfile.NONE, WeaponProfile.PICKAXE}) {
            assertFalse(WeaponKinds.fights(notAWeapon),
                    notAWeapon + " does not fight. **NONE is what an unrecognised item resolves "
                            + "to**, so a block or a potion with it would otherwise swing; and the "
                            + "pickaxe is a deliberate exclusion, not an oversight");
        }
    }

/**
     * Everything the project declared has an opinion, and both ways of asking agree.
     *
     * <p><b>Walks the enum</b>, the same lesson as {@code LanguageFilesTest}. A hand-written list
     * of the same thirteen is a second thing to forget: the day someone adds a weapon and does not
     * add it here, nothing fails &mdash; the weapon simply does not fight, and the report is "the
     * new sword does nothing".</p>
     */
    @Test
    @DisplayName("every profile has an answer, and the two ways of asking agree")
    void everyProfileHasAnAnswer() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertEquals(WeaponKinds.combatProfiles().contains(profile), WeaponKinds.fights(profile),
                    "the set and the question disagree for " + profile);
        }
        assertEquals(14, WeaponKinds.combatProfiles().size(),
                "fourteen fight. **The hoe is the one that was added late**: its "
                        + "profile, all four table rows and the tag existed, and it was still not "
                        + "in this list -- so a profile can be complete everywhere else and still "
                        + "not fight. The named test above needs the new name in it");
    }

/**
     * The set handed out is a copy, not the one that decides.
     *
     * <p><b>Returning the mutable set would make this a second place where the line can be
     * moved</b>, one that no test reads and that nobody remembers.</p>
     */
    @Test
    @DisplayName("the set handed out is a copy, not the one that decides")
    void theSetHandedOutIsACopy() {
        var handed = WeaponKinds.combatProfiles();

        assertFalse(handed.contains(WeaponProfile.PICKAXE),
                "sanity: the pickaxe is not in it to begin with");
        assertEquals(14, handed.size(), "and the copy has the same fourteen");

        // **The first version of this asserted `handed.add(...) == false || true`, which is true
        // whatever happens.** I wrote it because asserting that a set is immutable sounded like it
        // needed no thought. It needed one: the answer is that it throws.
        assertThrows(UnsupportedOperationException.class,
                () -> handed.add(WeaponProfile.PICKAXE),
                "adding to the copy throws, so it is not the set this class decides with");
    }

private static String readSource(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }
}
