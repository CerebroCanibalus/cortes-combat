package com.cortes.combat.item;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import static org.junit.jupiter.api.Assertions.assertFalse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tables are complete.
 *
 * <p><b>This class is the answer to a bug that shipped.</b> {@code WeaponProfile.ROPERA} had no row
 * in the special table, a {@code putIfAbsent} loop at the bottom of the static block filled the gap
 * with {@code NONE}, and the ropera's right button was dead -- while the family enum one field away
 * said {@code LUNGE} and a test read the family. The declared number and the number that ran had
 * been different for the whole life of the feature, and nothing could see it.</p>
 *
 * <p>Two things make it seeable now, and only the second one is the test:</p>
 *
 * <ol>
 *   <li>The tables moved into a class a bare JVM can load, so they can be asserted at all.</li>
 *   <li>Every profile must have a row in every table, <b>explicitly</b>. Not "has a default" --
 *       an actual entry. The empty row is a decision somebody wrote down; the missing row is the
 *       bug, and only the second one is what happened.</li>
 * </ol>
 */
class WeaponTablesTest {

@Test
    @DisplayName("every profile has a charge, and NONE is a written-down answer")
    void everyProfileHasACharge() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertNotNull(WeaponTables.charge(profile), profile + " has no charge row");
            assertNotNull(WeaponTables.knockback(profile), profile + " has no knockback row");
        }
        // Two of the mod's own weapons deliberately do not charge, and that is a decision rather
        // than a gap. Asserted so that "NONE here" reads as a choice: it is what makes the ropera
        // and the daga fall out of the charge system without an if anywhere.
        assertSame(ChargeProfile.NONE, WeaponTables.charge(WeaponProfile.ROPERA));
        assertSame(ChargeProfile.NONE, WeaponTables.charge(WeaponProfile.DAGGER));
    }

@Test
    @DisplayName("every profile has a special, and the ropera's is the lunge")
    void everyProfileHasASpecial() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertNotNull(WeaponTables.special(profile),
                    profile + " has NO special row. This is the ropera's bug: the row was missing, "
                            + "a putIfAbsent filled it with NONE, and the right button did nothing "
                            + "while the family enum said LUNGE");
        }
        // The three that answer the right button, by name, because a count cannot say which.
        assertSame(SpecialType.LUNGE, WeaponTables.special(WeaponProfile.ROPERA));
        assertSame(SpecialType.PARRY, WeaponTables.special(WeaponProfile.SABRE));
        assertSame(SpecialType.MULTI_HIT, WeaponTables.special(WeaponProfile.HALBERD));
        // And the two that deliberately do not: a dagger that lunges is a ropera that is worse.
        assertSame(SpecialType.NONE, WeaponTables.special(WeaponProfile.DAGGER));
        assertSame(SpecialType.NONE, WeaponTables.special(WeaponProfile.WARHAMMER),
                "the warhammer is the commitment weapon, and a right button would take that away");
        assertSame(SpecialType.NONE, WeaponTables.special(WeaponProfile.HOE),
                "la azada tenia el MULTI_HIT de la alabarda y el playtest lo reporto: sin click derecho");
    }

/**
     * The family asks the table, and this is what makes that true.
     *
     * <p>Asserted in both directions, because the failure was a pair of copies that agreed about
     * nothing: the family said LUNGE and the table said NONE, and each looked correct on its own.
     * A test that only checked the family would have stayed green through all of it.</p>
     */
    @Test
    @DisplayName("a family and its profile answer the same question the same way")
    void theFamilyIsNotASecondCopy() {
        for (WeaponFamily family : WeaponFamily.values()) {
            assertSame(WeaponTables.special(family.profile()), family.special(),
                    family + " disagrees with the table for " + family.profile()
                            + ". If the family stores a special again, that is a second copy and "
                            + "this is the test that would have caught it");
        }
    }

/**
     * The vanilla six answer NONE, and that has to be deleted by hand.
     *
     * <h2>Why a test insists on an absence</h2>
     *
     * <p>Because the absence is the finding. The vanilla arms did not all read NONE before the
     * rework: the shovel carried the halberd's sweep and the pickaxe the ropera's lunge, both
     * copied without anybody deciding them, and "vanilla throws the mace" is an argument about how
     * vanilla works rather than about what these should do here.</p>
     *
     * <p>So this is deliberately annoying in the good way. <b>Giving the shovel its special back
     * has to be the deletion of one line in {@link WeaponTables} and of one name here</b> &mdash;
     * which means the diff that introduces it says "the shovel sweeps now, on purpose", next to
     * the number it is using. A copied special is the expensive kind: a NONE is an absence and a
     * copy looks chosen.</p>
     */
    @Test
    @DisplayName("the vanilla six have no special, and that has to be deleted by hand")
    void theVanillaSixHaveNoSpecial() {
        for (WeaponProfile profile : new WeaponProfile[]{
                WeaponProfile.SWORD, WeaponProfile.AXE, WeaponProfile.PICKAXE,
                WeaponProfile.SHOVEL, WeaponProfile.MACE, WeaponProfile.TRIDENT}) {
            assertSame(SpecialType.NONE, WeaponTables.special(profile),
                    profile + " has a special again: " + WeaponTables.special(profile)
                            + ". **If this is the decision, it has to cost a line in WeaponTables "
                            + "and a name here**, so the diff says it was chosen. What it had "
                            + "before was a copy -- the shovel had the halberd's sweep, the "
                            + "pickaxe the ropera's lunge -- and a copy looks like a decision "
                            + "nobody took");
        }
    }
}
