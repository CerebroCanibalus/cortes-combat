package com.cortes.combat.hands;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A weapon of two hands takes both, and the game is told.
 *
 * <p><b>Why these are guards of source and not of behaviour.</b> The rules themselves are pure
 * and are asserted by {@code HandRulesTest}. What a bare JVM cannot assert is that the game
 * asks them: that the off hand slot refuses, that the swap is cancelled, that the server checks
 * every tick, and that the body puts the second hand on the haft. Every one of those fails
 * <em>silently</em> -- a player holding two things at once looks exactly like a player who
 * knows the rules.</p>
 *
 * <p><b>And the calls are asserted at ras.</b> A call that starts the line is loose; a call
 * behind an {@code if (false)} is not.</p>
 */
class TwoHandedWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java");
    private static final Path V120 = Path.of("src", "v120", "java");

    private static final Path HANDS = MAIN.resolve(
            Path.of("com", "cortes", "combat", "hands", "Hands.java"));
    private static final Path ENFORCEMENT = MAIN.resolve(
            Path.of("com", "cortes", "combat", "hands", "HandEnforcement.java"));
    private static final Path SLOT_MIXIN = MAIN.resolve(
            Path.of("com", "cortes", "combat", "mixin", "OffhandSlotMixin.java"));
    private static final Path MAIN_MIXINS = Path.of("src", "main", "resources",
            "cortescombat.mixins.json");
    private static final Path V120_MIXINS = Path.of("src", "v120", "resources",
            "cortescombat.mixins.json");

    @Test
    @DisplayName("the off hand slot refuses what does not fit in it")
    void theOffHandSlotRefuses() {
        String mixin = code(SLOT_MIXIN);
        assertTrue(mixin.contains("\n        if (!Hands.offhandAccepts(player, stack)) {"),
                "el slot de la offhand no pregunta la regla: el jugador puede meter un escudo "
                        + "al lado de una alabarda, y ese escudo no hace nada");
        assertTrue(mixin.contains("\n            ci.setReturnValue(false);"),
                "y la pregunta no cancela: el slot acepta lo que no cabe");
        // **Y el mixin esta registrado en las dos patas**, que es lo que hace que el cliente
        // lo grissee y el server lo niegue. Un mixin registrado en una pata y no en la otra
        // compila en las dos y no hace nada en una.
        for (Path file : new Path[]{MAIN_MIXINS, V120_MIXINS}) {
            assertTrue(read(file).contains("\"OffhandSlotMixin\""),
                    file + " no registra el mixin del slot de la offhand");
            assertTrue(read(file).contains("\"SlotAccessor\""),
                    file + " no registra el accessor que lee el indice privado del slot");
        }
    }

    @Test
    @DisplayName("the swap is refused when it would leave the player holding two things")
    void theSwapIsRefused() {
        String enforcement = code(ENFORCEMENT);
        assertTrue(enforcement.contains("if (!Hands.swapIsLegal(player)) {"),
                "el swap no se pregunta: cambiar de mano una alabarda y un escudo deja las dos "
                        + "mitades separadas, y el juego no lo impede");
        assertTrue(enforcement.contains("event.setCanceled(true);"),
                "y la pregunta no cancela: el swap sigue adelante");
    }

    @Test
    @DisplayName("the server checks the hands every tick")
    void theServerChecksEveryTick() {
        for (Path file : new Path[]{MAIN.resolve(Path.of("com", "cortes", "combat", "attack",
                        "CombatTicker.java")),
                V120.resolve(Path.of("com", "cortes", "combat", "attack", "CombatTicker.java"))}) {
            assertTrue(code(file).contains("\n        com.cortes.combat.hands.Hands.enforce(player);"),
                    file + " no revisa las manos cada tick: hay caminos que no pasan por el slot "
                            + "ni por el swap (elegir en la hotbar un arma de dos manos con un "
                            + "escudo en la offhand) y el juego no los va a impedir por si solo");
        }
    }

    @Test
    @DisplayName("the body puts the second hand on the haft")
    void theBodyPutsTheSecondHandOnTheHaft() {
        String solver = code(MAIN.resolve(
                Path.of("com", "cortes", "combat", "pose", "PoseSolver.java")));
        assertTrue(solver.contains("HandRules.isTwoHanded(state.weapon())"),
                "la pose del cuerpo no pregunta si el arma es de dos manos: el brazo izquierdo "
                        + "cuelga como si el arma fuera de una mano");
        assertTrue(solver.contains("BodyPoses.onTheHaft()"),
                "y la pose del astil no se aplica");
    }

    @Test
    @DisplayName("the off hand widget says that the off hand is not free")
    void theOffHandWidgetSaysItIsNotFree() {
        for (Path file : new Path[]{MAIN.resolve(Path.of("com", "cortes", "combat", "client",
                        "OffhandCooldownLayer.java")),
                V120.resolve(Path.of("com", "cortes", "combat", "client",
                        "OffhandCooldownLayer.java"))}) {
            String layer = code(file);
            assertTrue(layer.contains("if (Hands.offhandOccupied(player)) {"),
                    file + " no dice que la offhand esta ocupada: el widget desaparece y el "
                            + "jugador no sabe por que no puede meter un escudo");
            assertTrue(layer.contains("drawOccupied(graphics, visibility);"),
                    file + " y no dibuja la marca de ocupada");
        }
    }

    /** The file without its comments: what the assertions read is code. */
    private static String code(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }

    /** A file read as it is, comments and all: this one is JSON. */
    private static String read(Path file) {
        try {
            return java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("unreadable: " + file, e);
        }
    }
}
