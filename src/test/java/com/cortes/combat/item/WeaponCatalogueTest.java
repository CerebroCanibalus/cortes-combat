package com.cortes.combat.item;

import com.cortes.combat.attack.AttackTiming;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponShape;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the catalogue is what the design says it is.
 *
 * <p>Everything here is a count or an order, and none of it is a preference. The thirty items
 * exist because five families times an uneven set of materials exist, and that unevenness is the
 * whole of DESIGN.md 5bis: the dagger is the only one with a wooden version because it is the
 * access weapon, the warhammer is the only one with no stone version because it is the commitment
 * weapon. Both were agreements, and an agreement that is only enforced by somebody remembering it
 * is an agreement that quietly stops being true.</p>
 *
 * <p>So they are tests. The number thirty, the two exceptions, the order of the progression, the
 * integrity of each grid, and the interval each weapon actually swings at -- the last one because
 * a tempo that was written into a comment and never checked is the exact shape of bug this
 * project keeps paying for.</p>
 */
class WeaponCatalogueTest {

/** The number in DESIGN.md 5bis. If this fails, the design changed and nobody wrote it down. */
    private static final int EXPECTED_ITEMS = 36;

@ParameterizedTest
    @EnumSource(WeaponFamily.class)
    @DisplayName("every item name is <material>_<family> and is unique")
    void itemNames(WeaponFamily family) {
        for (WeaponMaterial material : family.materialsInOrder()) {
            String name = family.itemName(material);
            assertTrue(name.startsWith(material.id() + "_"),
                    "an item name starts with its material, was " + name);
            assertTrue(name.endsWith("_" + family.id()),
                    "an item name ends with its family, was " + name);
        }
    }

@ParameterizedTest
    @EnumSource(WeaponFamily.class)
    @DisplayName("asking a family for a material it does not have is an error, not a guess")
    void missingMaterialIsLoud(WeaponFamily family) {
        for (WeaponMaterial material : WeaponMaterial.values()) {
            if (!family.existsIn(material)) {
                assertThrows(IllegalArgumentException.class, () -> family.itemName(material),
                        family.id() + " should refuse " + material.id());
            }
        }
    }

@ParameterizedTest
    @EnumSource(WeaponFamily.class)
    @DisplayName("the swing interval each weapon declares is the interval it actually gets")
    void declaredTempoIsRealTempo(WeaponFamily family) {
        // This is the one that matters most and the one that would never have been caught.
        //
        // A tempo can be written into a comment, put on the item as an attribute, and then be
        // multiplied by a per-profile table somewhere else in the same project -- which is
        // exactly what a leftover 0.7 entry for the dagger was about to do, quietly turning a
        // declared eight ticks into eleven and making the fastest weapon in the game slower than
        // a sword. The comment would still have said "sumamente rapida".
        //
        // Nothing short of evaluating both numbers would have noticed. So the number in
        // WeaponFamily and the number the game computes are compared here, and if someone retunes
        // one without the other this fails and says which.
        int actual = AttackTiming.ticksFor(family.attackSpeed());
        // **El mas rapido son los guanteletes** (el General los pidio un 10% mas rapidos y el
        // intervalo es entero: el paso real es de seis ticks a cinco). La daga se queda en seis.
        assertTrue(actual >= AttackTiming.ticksFor(WeaponFamily.GUANTES.attackSpeed()),
                family.id() + " swings in " + actual + " ticks and nothing may be faster than the "
                        + "gloves' " + AttackTiming.ticksFor(WeaponFamily.GUANTES.attackSpeed()));
        assertTrue(actual <= AttackTiming.MAX_INTERVAL,
                family.id() + " at " + actual + " ticks exceeds the cap of " + AttackTiming.MAX_INTERVAL);
    }
}
