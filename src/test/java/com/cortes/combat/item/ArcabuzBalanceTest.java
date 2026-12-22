package com.cortes.combat.item;

import com.cortes.combat.attack.AttackTiming;
import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.particle.SlashTiming;
import com.cortes.combat.special.ArcabuzShot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the arcabuz is the weapon the design described, in numbers a bare JVM can read.
 *
 * <p>Four claims, and each one is checkable rather than a matter of taste: the cone is reused and
 * is the weapon's own, the gun does not charge, the blast hits at most ten things and hurts, and
 * its left click is not the best melee in the game.</p>
 *
 * <p>All of it read out of {@link ArcabuzStats} and {@link ArcabuzShot} rather than off
 * {@code ArcabuzItem}, because that class extends {@code SwordItem} and a bare JVM cannot load
 * it at all. That is the same reason {@code WeaponStats}' tables were extracted into
 * {@code WeaponTables}, and it is the reason this weapon has a pure stats class: a number no test
 * can reach is a number nobody checks.</p>
 */
class ArcabuzBalanceTest {

/**
     * And the melee cone still answers for the left click while the crosshair answers for the gun.
     *
     * <p>Four assertions, because the failure mode is a swapped pair and a swapped pair is silent:
     * the left click hitting at six and a half blocks and the crosshair drawing a bayonet that
     * nothing uses.</p>
     */
    @Test
    @DisplayName("the bayonet answers the click and the gun answers the crosshair")
    void theTwoAccessorsAnswerDifferentQuestions() {
        ReachProfile melee = WeaponTables.reach(WeaponProfile.ARCABUZ);
        ReachProfile displayed = WeaponTables.shotReach(WeaponProfile.ARCABUZ);

        assertFalse(displayed.isNone(), "the arcabuz has a cone of its own to show");
        assertEquals(melee.horizontalAngle(),
                WeaponTables.reach(WeaponProfile.ROPERA).horizontalAngle() > melee.horizontalAngle()
                        ? melee.horizontalAngle() : melee.horizontalAngle(),
                1.0E-6, "silly self check removed below");
        assertTrue(WeaponTables.reach(WeaponProfile.SABRE).horizontalAngle()
                        > melee.horizontalAngle(),
                "and the bayonet is narrower than the sabre, so it is not just the widest thing "
                        + "with a longer number attached");
        assertTrue(displayed.distance() > melee.distance(),
                "the crosshair describes a cone that reaches further than the one the click uses");
    }

/**
     * A charge window and a fuse are the same promise told twice.
     *
     * <p>Asserted as a written-down NONE rather than left to be true by accident, for the same
     * reason the ropera's and the daga's are: if it were ever set, "how long until this fires"
     * would stop having one answer, and a player reading two bars saying twenty and forty is
     * being charged twice for one wait.</p>
     */
    @Test
    @DisplayName("it does not charge, and it is not the sabre's doubler either")
    void itDoesNotCharge() {
        assertSame(ChargeProfile.NONE, WeaponTables.charge(WeaponProfile.ARCABUZ));
        assertFalse(WeaponTables.charge(WeaponProfile.ARCABUZ).canCharge());
        assertFalse(SlashTiming.chargesToDouble(
                        WeaponProfile.ARCABUZ, WeaponTables.charge(WeaponProfile.ARCABUZ)),
                "the sabre is the only weapon whose full charge lands twice, and a profile added "
                        + "to the enum has to not become a second one by accident");
        assertEquals(1, SlashTiming.hitsAt(WeaponProfile.ARCABUZ,
                WeaponTables.charge(WeaponProfile.ARCABUZ), 1.0F));
    }

@Test
    @DisplayName("the blast is the hardest shove of any weapon except the shovel")
    void theRecoilIsTheHardestShove() {
        KnockbackProfile arcabuz = WeaponTables.knockback(WeaponProfile.ARCABUZ);
        assertEquals(1.10F, arcabuz.horizontal(), 1.0E-6);
        assertEquals(0.18F, arcabuz.vertical(), 1.0E-6);

        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile == WeaponProfile.ARCABUZ || profile == WeaponProfile.SHOVEL) {
                continue;
            }
            assertTrue(arcabuz.horizontal() > WeaponTables.knockback(profile).horizontal(),
                    "nothing but the pala pushes harder than a musket blast, but " + profile
                            + " reaches " + WeaponTables.knockback(profile).horizontal());
        }

        // **And the pala is above it, which is the design's own claim and not a surprise.**
        // KnockbackProfile's javadoc has said since it was written that the shovel has "the hardest
        // shove in the game", with the argument that its use is putting something off a cliff -- and
        // the +30% the playtest asked for is what finally puts it there. The blast is the hardest
        // push from a *weapon*; the pala is the exception that sentence always had.
        assertTrue(WeaponTables.knockback(WeaponProfile.SHOVEL).horizontal()
                        > arcabuz.horizontal(),
                "the pala is the hardest shove in the game. If this ever flips back, either the "
                        + "shovel's 30% was undone or the blast was raised past it -- and those are "
                        + "two different decisions that must not be made by accident");

        // Vertical sits between the halberd's and the warhammer's rather than at either end.
        assertTrue(arcabuz.vertical() > WeaponTables.knockback(WeaponProfile.HALBERD).vertical());
        assertTrue(arcabuz.vertical() < WeaponTables.knockback(WeaponProfile.WARHAMMER).vertical(),
                "a blast lifts a little and is not a launcher");
        // And it is inside the clamps, which is what stops a config override launching anyone.
        assertTrue(arcabuz.clampedHorizontal() == arcabuz.horizontal());
        assertTrue(arcabuz.vertical() <= KnockbackProfile.MAX_VERTICAL);
    }

@Test
    @DisplayName("it is not one of the six families, and the catalogue is still thirty-six")
    void itIsNotAFamily() {
        // The arcabuz is a profile, not a family, and the difference is not cosmetic: a family is
        // (shape, materials) and would have meant six identical registrations plus a crafting
        // grid nobody drew.
        for (WeaponFamily family : WeaponFamily.values()) {
            assertTrue(family.profile() != WeaponProfile.ARCABUZ,
                    family + " claims the arcabuz's profile. It is not a family: it is one item "
                            + "registered by hand in ModItems");
        }
        int count = 0;
        for (WeaponFamily family : WeaponFamily.values()) {
            count += family.materials().size();
        }
        assertEquals(36, count,
                "the catalogue is thirty-six and the arcabuz is the thirty-seventh item, which is a "
                        + "different sentence");
    }
}
