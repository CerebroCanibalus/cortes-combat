package com.cortes.combat.sound;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That every weapon answers every moment with a real sound, and that the shotel is the shotel.
 *
 * <p>Silence is the failure mode here. A sound that resolves to nothing produces no error, no
 * warning and nothing on screen, and the only way a playtest finds it is by saying "the halberd
 * sounds like nothing", which is a slow way to find a missing line in a table.</p>
 */
class ModSoundsTest {

@Test
    @DisplayName("the weapons that own a charged recording play it as written")
    void chargedHitsAreReplacedNotStacked() {
        // "Replaces", not "on top of". A charged hit that played both the recording and the
        // vanilla one would be the same slash twice at two pitches, which is not a bigger sound,
        // it is a broken one.
        //
        // The sabre is deliberately NOT in this loop even though it has a charged entry, because
        // its entry borrows the sword's recording and is played sharper. An earlier version of
        // this test listed it and asserted a pitch of 1.0, which contradicted the test below that
        // asserts 1.2 -- and the code was right both times. Having an entry is not owning a file.
        for (WeaponProfile profile : EnumSet.of(WeaponProfile.SWORD, WeaponProfile.AXE,
                WeaponProfile.HALBERD, WeaponProfile.WARHAMMER)) {
            assertTrue(ModSounds.of(profile, ModSounds.Kind.CHARGED_HIT)
                            .startsWith("cortescombat:"),
                    profile + " has a charged recording and should be using it");
            assertEquals(1.0F, ModSounds.pitch(profile, ModSounds.Kind.CHARGED_HIT),
                    profile + " plays its own charged recording as written");
        }

        // And the sabre's is the sword's, at the sword's own name.
        assertEquals(ModSounds.of(WeaponProfile.SWORD, ModSounds.Kind.CHARGED_HIT),
                ModSounds.of(WeaponProfile.SABRE, ModSounds.Kind.CHARGED_HIT),
                "the sabre points at the sword's recording rather than owning one");
        assertEquals(ModSounds.SHOTEL_PITCH,
                ModSounds.pitch(WeaponProfile.SABRE, ModSounds.Kind.CHARGED_HIT),
                "and plays it sharper, which is the whole of the shotel's voice");
    }

@Test
    @DisplayName("borrowing vanilla is one shared recording, dropped a fifth when charged")
    void theVanillaBorrow() {
        // **The maza is not in this set any more, and that is the borrowing that changed.** It used
        // to borrow vanilla like the pickaxe and the shovel; it now borrows the warhammer and is
        // played down at MaceFallMeterTest's half pitch, which is the same move the shotel makes off
        // the sword. A profile with art of its own cannot also be one of "the ones with none".
        for (WeaponProfile profile : EnumSet.of(WeaponProfile.UNARMED, WeaponProfile.PICKAXE,
                WeaponProfile.SHOVEL, WeaponProfile.TRIDENT, WeaponProfile.NONE)) {
            assertEquals(ModSounds.VANILLA_HIT, ModSounds.of(profile, ModSounds.Kind.HIT),
                    profile + " borrows vanilla for the ordinary swing");
            assertEquals(ModSounds.VANILLA_CHARGED_HIT,
                    ModSounds.of(profile, ModSounds.Kind.CHARGED_HIT),
                    profile + " borrows vanilla for the charged one too");
            assertEquals(ModSounds.VANILLA_CHARGED_PITCH,
                    ModSounds.pitch(profile, ModSounds.Kind.CHARGED_HIT),
                    "and the pitch is the only thing telling two borrowings apart");
            assertEquals(1.0F, ModSounds.pitch(profile, ModSounds.Kind.HIT),
                    "the ordinary swing is played as written");
        }
    }
}
