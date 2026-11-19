package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The duel is split by BUTTON: the main one hits the right hand, the secondary one the left.
 *
 * <h2>Why this is a source guard</h2>
 *
 * <p>Because the thing being checked is <b>where the routing lives</b>, and nothing at runtime
 * can observe it: a client that routes both buttons to the main hand looks exactly like a client
 * that routes them correctly, until the player holds two swords and discovers that the left
 * sword never swings. The only thing that can be closed before that is the path.</p>
 *
 * <p><b>And the source is read WITHOUT its comments</b>, because this project has paid three
 * times for a guard that finds its own explanation: the comment that says "the right button is
 * the offhand" is found by a search for "OffhandSwing" and the guard passes with the code
 * broken.</p>
 *
 * <p><b>The keybind part is the point of the third test.</b> The "use" button can be the right
 * mouse button or a key, and the routing has to work with both: a game that only splits the
 * duel when the player uses the mouse is a game that hardcodes the control.</p>
 */
class DuelButtonMappingTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client");
    private static final Path V120 = Path.of("src", "v120", "java", "com", "cortes", "combat",
            "client");

    private static String code(Path root, String name) {
        Path file = root.resolve(name);
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

    /** The body of a method, from its signature to the next method at the same indentation. */
    private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start > 0, "the method " + signature + " is not there");
        int end = source.indexOf("\n    }", start);
        return end > start ? source.substring(start, end) : source.substring(start);
    }

    @Test
    @DisplayName("the main button is the main hand")
    void theMainButtonIsTheMainHand() {
        // The 1.20.1 leg uses THIS file (it is not one of the twins), so one check covers both.
        String swing = code(MAIN, "SwingInputHandler.java");
        String onMouse = method(swing, "public static void onMouseButton(");
        assertFalse(onMouse.contains("OffhandSwing"),
                "the main button is the MAIN hand. The offhand's attack is the "
                        + "secondary button (the General: principal -> derecha, secundario -> "
                        + "izquierda). Routing the main button to the offhand is what made "
                        + "the left sword the only one that swung");
    }

    @Test
    @DisplayName("the secondary button is the offhand, in both legs")
    void theSecondaryButtonIsTheOffhand() {
        for (Path root : List.of(MAIN, V120)) {
            String special = code(root, "SpecialInputHandler.java");
            assertTrue(special.contains("OffhandSwing.press("),
                    root + ": the secondary button opens the OFFHAND's swing when the two hands "
                            + "are weapons");
            assertTrue(special.contains("OffhandSwing.release("),
                    root + ": and the release closes THAT swing, not the main's");
        }
    }

    @Test
    @DisplayName("the secondary button works with a keybind, not only with the mouse")
    void theSecondaryButtonIsNotHardcodedToTheMouse() {
        for (Path root : List.of(MAIN, V120)) {
            String special = code(root, "SpecialInputHandler.java");
            // The mouse handler AND the keyboard handler: the "use" button is either.
            assertTrue(special.contains("public static void onKey("),
                    root + ": the secondary button can be a key, and the routing has to be in "
                            + "both handlers or the split only works with the mouse");
            assertTrue(special.contains("public static void onMouseButton("),
                    root + ": and the same for the mouse");
            // And both of them route the release the same way, which is what makes a keybind
            // behave like a mouse button.
            int releases = special.split("OffhandSwing.release\\(", -1).length - 1;
            assertTrue(releases >= 2,
                    root + ": the mouse and the keyboard have to release the offhand's swing "
                            + "both of them, or the swing stays open when the button comes back "
                            + "up");
        }
    }
}
