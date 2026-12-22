package com.cortes.combat.weapon;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.sound.ModSounds;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The meter the player reads on the way down, and the voice it lands with.
 *
 * <h2>The two halves of the same complaint</h2>
 *
 * <p>The playtest asked for both at once: "faltó la animación de la maza cargando a medida que
 * caes, debe ser una forma visual para que el jugador mida la cantidad de daño", and a smash whose
 * pitch falls as the damage climbs. They are one problem -- <b>the fall was invisible</b> -- with a
 * picture and a sound for an answer, and the shared number between them is
 * {@link MaceFall#progressFor}.</p>
 *
 * <h2>Why the meter is the fall and not the damage</h2>
 *
 * <p>Because it was the damage's ratio first, and the playtest could not see it. The damage is zero
 * until one and a half blocks -- that is where a smash begins -- and an ordinary jump falls about
 * one and a quarter, so the needle sat at rest for the whole of every jump and the report was
 * "no aparece la animación". <b>The meter's question is how much of the fall you have; the
 * threshold is a rule about a hit.</b> Those are two questions and a meter has to answer the first
 * one or it is not a meter.</p>
 */
class MaceFallMeterTest {

private static final boolean AIR = true;

private static final boolean GROUND = false;

@Test
    @DisplayName("it climbs with the fall, never past full")
    void itClimbsWithTheFall() {
        float previous = -1.0F;
        for (float fall = 0.0F; fall <= 60.0F; fall += 0.25F) {
            float ratio = MaceFall.progressFor(WeaponProfile.MACE, fall, AIR);
            assertTrue(ratio >= 0.0F && ratio <= 1.0F,
                    "a meter outside 0..1 is a cock driven past its stop at " + fall + " blocks");
            assertTrue(ratio >= previous - 1.0E-6F,
                    "**it cannot go down as the fall grows.** At " + fall + " blocks it read "
                            + ratio + " after " + previous + ", so the cock would unwind on the way "
                            + "down -- the one direction a fall never goes");
            previous = ratio;
        }
    }

@Test
    @DisplayName("it is dead on the ground, and dead for every other weapon")
    void nothingElseMoves() {
        assertEquals(0.0F, MaceFall.progressFor(WeaponProfile.MACE, 40.0F, GROUND), 1.0E-6F,
                "**on the ground the cock is at rest however far the player fell.** The fall is "
                        + "over by then, and `airborne` is what says so -- it is also the half that "
                        + "stops swimming from driving it");
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile == WeaponProfile.MACE) {
                continue;
            }
            assertEquals(0.0F, MaceFall.progressFor(profile, 40.0F, AIR), 1.0E-6F,
                    profile + " reads a fall and must not: the channel is shared, and a sword "
                            + "cocking itself on a fall is a pose nobody asked for");
        }
    }
}
