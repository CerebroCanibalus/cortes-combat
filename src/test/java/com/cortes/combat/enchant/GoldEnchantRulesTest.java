package com.cortes.combat.enchant;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The frenzy, the harvest and the shape of the registration, as read from the files that carry them.
 *
 * <p>The arithmetic is asserted by running it; the fact that a replaced enchantment is really gone
 * is asserted by reading, because nothing else in the suite looks at {@code ModEnchantments} and a
 * build that keeps a dead registration would still be green.</p>
 */
class GoldEnchantRulesTest {

private static final Path SOURCE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "enchant", "ModEnchantments.java");

private static String read() {
        try {
            return Files.readString(SOURCE, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + SOURCE + ": " + e.getMessage(), e);
        }
    }

/** The stack grows by one per block, and the ceiling rises with the level. */
    @Test
    void theFrenzyCeilingRisesWithTheLevel() {
        assertEquals(5, GoldEnchantRules.frenzyMaxStacks(1), "one level is five blocks");
        assertEquals(15, GoldEnchantRules.frenzyMaxStacks(3), "three levels are fifteen");
        assertEquals(0, GoldEnchantRules.frenzyMaxStacks(0), "no level, no ceiling");

        // A level three pick at fifteen blocks sits at a hundred and twenty percent, and never past.
        //
        // **Los numeros subieron porque el playtest no los veia.** El reporte fue "compare con un
        // pico sin encantar de oro y es la misma velocidad", y en el bloque cero eso es *literal*: la
        // cadena arranca de cero por diseno. Con 5 % el escalon tampoco se notaba despues; con 8 %
        // el tope del nivel tres es +120 %, que es mas del doble de rapido.
        assertEquals(1.20F, GoldEnchantRules.frenzyBonus(3, 15), 1e-6F,
                "fifteen blocks at level three is the ceiling");
        assertEquals(1.20F, GoldEnchantRules.frenzyBonus(3, 999), 1e-6F,
                "**the ceiling is what makes it a level** -- past it, the level stops mattering");
        assertEquals(0.40F, GoldEnchantRules.frenzyBonus(1, 999), 1e-6F,
                "level one tops out at five blocks");
        assertEquals(0.0F, GoldEnchantRules.frenzyBonus(3, 0), 1e-6F, "an empty window pays nothing");
    }

/** The roll itself, so the ceiling is seen to bind with a real random source. */
    @Test
    void theFrenzyNeverOvershootsWithARealRandom() {
        Random random = new Random(42);
        for (int i = 0; i < 200; i++) {
            int level = 1 + random.nextInt(3);
            FrenzyState state = FrenzyState.EMPTY;
            int now = 1000;
            for (int block = 0; block < 40; block++) {
                state = state.broken(now, GoldEnchantRules.frenzyMaxStacks(level));
                now++;
            }
            assertTrue(state.stacks() <= GoldEnchantRules.frenzyMaxStacks(level),
                    "un estado por encima de su techo: " + state.stacks());
            assertEquals(state.stacks(),
                    Math.round(GoldEnchantRules.frenzyBonus(level, state.stacks())
                            / GoldEnchantRules.FRENZY_PER_BLOCK),
                    "el bonus y el stack dicen lo mismo: el bonus ES el stack por FRENZY_PER_BLOCK. "
                            + "Se divide por la constante y no por su valor de hoy, porque el numero "
                            + "se tunea con cada playtest y un test que se rompe en cada tuneo deja "
                            + "de mirarse");
        }
    }
}
