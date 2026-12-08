package com.cortes.combat.hands;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El turno de los guanteletes, dibujado por UNA puerta.
 *
 * <h2>El bug que cierra</h2>
 *
 * <p>El primer golpe de un boton sostenido se anunciaba a mano en la main
 * ({@code ItemViewModel.onStrike} + {@code swing(MAIN_HAND)}) en vez de pasar por el turno. El
 * cliente, entonces, no gastaba el turno en ese golpe: el server cobraba "main, offhand, main" y
 * el cliente dibujaba "main, main, offhand, main". El jugador reporto exactamente eso, y desde el
 * juego no hay forma de saber que el desfasaje esta en el cliente y no en el dano.</p>
 *
 * <p><b>La forma que se afirma es la llamada AL RAS</b>, sin comentarios: un
 * {@code if (false) announceStrike(...)} deja el nombre en el archivo y la puerta abierta.</p>
 */
class GloveTurnWiringTest {

    private static final Path CLIENT = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client");

    private static String code(String name) {
        Path file = CLIENT.resolve(name);
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

    private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start > 0, "the method " + signature + " is not there");
        int end = source.indexOf("\n    }", start);
        return end > start ? source.substring(start, end) : source.substring(start);
    }

    @Test
    @DisplayName("the fire-on-press strike goes through the turn, not straight to the main hand")
    void thePressEdgeAnnoncesTheTurn() {
        String tick = method(code("SwingInputHandler.java"), "public static void tick()");
        int block = tick.indexOf("if (pressStrikePending)");
        assertTrue(block > 0, "the fire-on-press block is gone: the press's strike has no owner");
        String body = tick.substring(block, Math.min(tick.length(), block + 400));
        assertTrue(body.contains("announceStrike("),
                "the press's strike has to be announced by the same door as the repeat's, or the "
                        + "client does not spend the gloves' turn on it and the arm it draws is "
                        + "not the hand the server charges");
        assertFalse(body.contains("swing(InteractionHand.MAIN_HAND)"),
                "this block was the bug: announcing the main hand by hand skips the turn");
    }

    @Test
    @DisplayName("the repeat and the press share one announce")
    void theRepeatAndThePressShareOneAnnounce() {
        String swing = code("SwingInputHandler.java");
        String strikeNow = method(swing, "private static void strikeNow(");
        assertTrue(strikeNow.contains("announceStrike("),
                "the repeat has to announce through the same door");
        assertFalse(strikeNow.contains("ItemViewModel.onStrike("),
                "and not carry its own copy: two copies of 'who strikes' is how the draw and the "
                        + "damage end up disagreeing");
        int announces = swing.split("announceStrike\\(", -1).length - 1;
        assertTrue(announces >= 3,
                "one definition plus the two call sites; found " + announces);
    }

    @Test
    @DisplayName("the arm that swings is the hand the turn chose")
    void theArmIsTheHandTheTurnChose() {
        String announce = method(code("SwingInputHandler.java"),
                "private static void announceStrike(");
        assertTrue(announce.contains("Gloves.strikeHand("),
                "the announced strike asks the turn: with a pair of gloves the hand is the "
                        + "weapon's, not the button's");
        assertTrue(announce.contains("OffhandViewModel.onStrike("),
                "and the off hand has its own viewmodel: drawing the left swing with the right "
                        + "one is the duel bug this project already paid for once");
        assertTrue(announce.contains("swing(InteractionHand.OFF_HAND)"),
                "the vanilla arm, when the off hand's profile does not own the swing");
    }
}
