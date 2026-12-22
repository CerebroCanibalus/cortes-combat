package com.cortes.combat.guard;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The block arc, in a bare JVM.
 *
 * <p>Every coordinate is explicit on purpose: the bug this class is most likely to have is
 * getting the sign of "in front of me" backwards, and a test that hides its geometry behind a
 * helper cannot catch that. It did. The first version of this class pointed the vector from
 * the attacker to the player, which inverts the rule: you block what is behind you and eat
 * what is in front of you.</p>
 */
class GuardRulesTest {

/** Player at the origin, looking down +Z. That is what "facing" means here. */
    private static final double ARC = GuardRules.GUARD_ARC_DEGREES;

@Test
    @DisplayName("a full block stops the WHOLE hit -- and this is the inverted formula's grave")
    void fullBlockStopsEverything() {
        // **El invariante del proyecto: cubrirse es 100 % de reduccion.** El bug que esto guarda
        // escribia `incoming * (1 - fraccion)`, que con fraccion 1 da CERO: un golpe frontal no
        // paraba nada. Se leia como dos bugs -- "me hacen el dano" y "los efectos tambien pasan" --
        // y era uno solo, porque `hurt` devolvia `true` y el motor aplicaba los efectos de un
        // golpe que creia aterrizado. Sabotear la cuenta a la forma vieja mata esta asercion.
        assertEquals(10.0F, GuardRules.blockedAmount(10.0F, 1.0F), 0.0001F);
    }

@Test
    @DisplayName("an explosion blocks half, and the half that gets through is the whole point")
    void explosionBlocksHalf() {
        // La mitad que pasa es lo que mantiene a un creeper valiendo la pena esquivar.
        assertEquals(5.0F, GuardRules.blockedAmount(10.0F, 0.5F), 0.0001F);
    }

@Test
    @DisplayName("no fraction is no block, and a fraction out of range cannot turn a hit into healing")
    void nothingBlockedAndOutOfRange() {
        assertEquals(0.0F, GuardRules.blockedAmount(10.0F, 0.0F), 0.0001F);
        // Clampeado arriba y abajo: el evento lo clampea igual, pero un 4.0 aca seria una cuenta
        // mal escrita en otro lado y no un golpe que cura.
        assertEquals(10.0F, GuardRules.blockedAmount(10.0F, 4.0F), 0.0001F);
        assertEquals(0.0F, GuardRules.blockedAmount(10.0F, -2.0F), 0.0001F);
        // Un dano de cero no bloquea nada, ni siquiera con fraccion entera.
        assertEquals(0.0F, GuardRules.blockedAmount(0.0F, 1.0F), 0.0001F);
    }
}
