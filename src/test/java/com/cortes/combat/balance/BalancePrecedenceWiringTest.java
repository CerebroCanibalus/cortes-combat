package com.cortes.combat.balance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Who wins when two things want to set the same number: the YAML or the rebalance of vanilla.
 *
 * <p><b>The General decided that the YAML wins</b>, and the order that makes it true is the
 * priority of the event handler: the rebalances run at the default priority and the pack runs
 * at {@code LOWEST}, which is last. A pack that declares a damage replaces the modifier
 * outright, so what it says is what the weapon does.</p>
 *
 * <p><b>These are guards of source, and the reason is the event.</b> The attribute event needs
 * an item stack and a game; a bare-JVM test cannot fire it. What <em>can</em> be asserted is
 * the shape of the wiring, and that is exactly what would break silently: a handler moved to
 * {@code LOWEST} next to the pack's, or the pack's replaced without removing first, and the
 * symptom would be a weapon that hits for a number nobody wrote down.</p>
 */
class BalancePrecedenceWiringTest {

    private static final Path MAIN_ATTRIBUTES = Path.of("src", "main", "java", "com", "cortes",
            "combat", "weaponpack", "WeaponPackAttributes.java");
    private static final Path V120_ATTRIBUTES = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "weaponpack", "WeaponPackAttributes.java");

    @Test
    @DisplayName("the pack writes the attribute last, in both legs")
    void thePackWritesLast() {
        for (Path file : new Path[]{MAIN_ATTRIBUTES, V120_ATTRIBUTES}) {
            String code = code(file);
            assertTrue(code.contains("@SubscribeEvent(priority = EventPriority.LOWEST)"),
                    file + " no longer writes the attribute last: the rebalance of vanilla "
                            + "would run after it and the YAML would not be what the weapon does");
            assertTrue(code.contains("pack.damagePoints()"),
                    file + " stopped asking the pack for the damage in points");
            assertTrue(code.contains("pack.damage()"),
                    file + " stopped asking the pack for the legacy damage in hearts");
        }
    }

    @Test
    @DisplayName("the pack's number replaces the modifier instead of adding to it")
    void thePackReplacesAndNotAdds() {
        for (Path file : new Path[]{MAIN_ATTRIBUTES, V120_ATTRIBUTES}) {
            String body = methodBody(file, "private static void replace(");
            assertTrue(body.contains("removeModifier("),
                    file + " stopped removing the base modifier before adding its own: the "
                            + "number would be added to the rebalanced one instead of replacing "
                            + "it, and every weapon would be one point too strong");
            assertTrue(body.contains("addModifier("),
                    file + " does not add the modifier it wrote");
        }
    }

    @Test
    @DisplayName("the rebalances of vanilla run before the YAML, not with it")
    void theRebalancesRunBefore() {
        for (String leg : new String[]{"main", "v120"}) {
            for (String rebalance : new String[]{"SwordRebalance", "HoeRebalance", "MaceRebalance", "AxeRebalance"}) {
                Path file = Path.of("src", leg, "java", "com", "cortes", "combat", "attack",
                        rebalance + ".java");
                if (!Files.exists(file)) {
                    continue;
                }
                String code = code(file);
                assertFalse(code.contains("EventPriority.LOWEST"),
                        file + " writes the attribute at the same priority as the pack: two "
                                + "handlers at LOWEST run in registration order, and the one that "
                                + "runs last wins. The YAML has to be the last one");
            }
        }
    }

    private static String methodBody(Path file, String method) {
        String source = code(file);
        int start = source.indexOf(method);
        assertFalse(start < 0, file + " lost " + method);
        return source.substring(start);
    }

    /** The file without line or block comments: what the assertions read is code. */
    private static String code(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }
}
