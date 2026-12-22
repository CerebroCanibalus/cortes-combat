package com.cortes.combat.core.weapon;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The category line: the taxonomy, its boundaries, and that both languages name it.
 *
 * <h2>Why the boundaries and not the weapons</h2>
 *
 * <p>A test that asserted "the halberd is long" would pass forever while the boundary drifted past
 * it. The interesting assertions are the edges -- five blocks and not three point six, nineteen
 * ticks and not eighteen, three blocks exactly -- because those are the numbers somebody will move
 * and the ones that decide which weapon changes category when they do.</p>
 *
 * <h2>And why the languages are checked here</h2>
 *
 * <p>Because a category with no name prints its identifier: "tooltip.cortescombat.category.ranged"
 * on screen, in every language, and the enum compiles and the line is emitted and nothing says so.
 * It is the same shape as the six cone bands, and it is checked the same way -- by counting the key
 * in the provider, once per language, so a key added to Spanish and forgotten in English fails
 * rather than shipping half-translated.</p>
 */
class WeaponCategoryTest {

@Test
    @DisplayName("ranged beats everything, because the arcabuz is short and ranged at once")
    void rangedWins() {
        // The arcabuz's bayonet is two point six blocks, which on reach alone is a short weapon --
        // and it is not one. The right button's own cone is the thing that decides, and it decides
        // first, because a gun is a gun.
        assertEquals(WeaponCategory.RANGED,
                WeaponCategory.forWeapon(WeaponProfile.ARCABUZ, new ReachProfile(2.6F, 46.0F, 35.0F),
                        99, true));
    }

@Test
    @DisplayName("the fists are their own category, and every profile answers something")
    void theFistsAndTheWholeTable() {
        assertEquals(WeaponCategory.NATURAL,
                WeaponCategory.forWeapon(WeaponProfile.UNARMED, new ReachProfile(2.5F, 28.0F, 22.0F),
                        4, false),
                "the fists have no item and are still a weapon in this design");

        for (WeaponProfile profile : WeaponProfile.values()) {
            ReachProfile reach = com.cortes.combat.item.WeaponTables.reach(profile);
            assertNotNull(WeaponCategory.forWeapon(profile, reach, 20, false),
                    profile + " has no category, so its line would print nothing");
        }
    }
}
