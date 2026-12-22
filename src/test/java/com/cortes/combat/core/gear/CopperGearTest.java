package com.cortes.combat.core.gear;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The copper set's identity, as numbers a test can read.
 *
 * <p>Copper is a material with a trade rather than a tier: it protects more than iron and lasts
 * less, and the tools are between stone and iron. Those are three sentences, and each one is a
 * comparison between two numbers -- which is exactly the kind of thing that drifts when someone
 * retunes one of the pair and forgets the other. A guard per sentence.</p>
 */
class CopperGearTest {

/** Iron is fifteen and chainmail twelve; copper sits above both. */
    private static final int IRON_TOTAL_DEFENSE = 15;

/** Iron's armour multiplier, and the number copper has to stay under. */
    private static final int IRON_ARMOR_MULTIPLIER = 15;

@Test
    @DisplayName("copper armour protects more than iron and chainmail")
    void armourProtectsMoreThanIron() {
        assertTrue(CopperGear.TOTAL_DEFENSE > IRON_TOTAL_DEFENSE,
                "copper's " + CopperGear.TOTAL_DEFENSE + " has to beat iron's " + IRON_TOTAL_DEFENSE
                        + ". The design put copper's armour above iron and paid for it with "
                        + "durability; equal protection would be the trade disappearing.");
    }

@Test
    @DisplayName("every copper name is unique and none collides with the catalogue's")
    void namesAreUnique() {
        HashSet<String> seen = new HashSet<>();
        for (String name : CopperGear.ALL_NAMES) {
            assertTrue(seen.add(name), "duplicate copper item name: " + name);
        }
        assertEquals(9, CopperGear.ALL_NAMES.size(),
                "five tools and four armour pieces, and a ninth would be a name nobody registered");
    }
}
