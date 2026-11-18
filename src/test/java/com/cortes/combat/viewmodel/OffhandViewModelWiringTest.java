package com.cortes.combat.viewmodel;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The off hand's viewmodel is wired into the places that have to obey it.
 *
 * <p><b>Why these are guards of source and not of behaviour.</b> The mirror itself is pure and
 * is asserted by {@code OffsetMirrorTest}. What a bare JVM cannot assert is that the game asks
 * for it: that the seam hands the off hand to the off hand's own profile, that the offset goes
 * in mirrored, and that the off hand's charge is read before the swing closes. Every one of
 * those fails <em>silently</em> -- an off hand that does not animate looks exactly like an off
 * hand whose profile is empty.</p>
 *
 * <p><b>And the calls are asserted at ras.</b> A call that starts the line is loose; a call
 * behind an {@code if (false)} is not. This project has paid that hole three times, so the
 * guards here look at the shape.</p>
 */
class OffhandViewModelWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java");
    private static final Path V120 = Path.of("src", "v120", "java");

    private static final Path MIXIN = MAIN.resolve(
            Path.of("com", "cortes", "combat", "mixin", "ItemInHandRendererMixin.java"));
    private static final Path ITEM_MODEL = MAIN.resolve(
            Path.of("com", "cortes", "combat", "client", "ItemViewModel.java"));
    private static final Path V120_ITEM_MODEL = V120.resolve(
            Path.of("com", "cortes", "combat", "client", "ItemViewModel.java"));
    private static final Path OFFHAND_MODEL = MAIN.resolve(
            Path.of("com", "cortes", "combat", "client", "OffhandViewModel.java"));
    private static final Path OFFHAND_SWING = MAIN.resolve(
            Path.of("com", "cortes", "combat", "client", "OffhandSwing.java"));
    private static final Path V120_TASKS = V120.resolve(
            Path.of("com", "cortes", "combat", "client", "ClientTasks.java"));

    @Test
    @DisplayName("the seam hands the hand over, and not a guessed arm")
    void theSeamHandsTheHandOver() {
        String mixin = code(MIXIN);
        // **La mano, y no un brazo adivinado.** La version anterior traducía MAIN_HAND a RIGHT
        // y OFF_HAND a LEFT, y eso miente cuando el jugador tiene la mano principal izquierda
        // en las opciones: vanilla dibuja la main con `player.getMainArm()`, y el viewmodel se
        // aplicaba a la mano equivocada.
        assertTrue(mixin.contains("\n        ItemViewModel.applyInHand(pose, hand);"),
                "the seam still guesses the arm from the hand: with the main arm set to left, "
                        + "the viewmodel is applied to the wrong hand (or to none at all)");
        for (Path file : new Path[]{ITEM_MODEL, V120_ITEM_MODEL}) {
            String model = code(file);
            assertTrue(model.contains(
                            "\n            OffhandViewModel.apply(pose);"),
                    file + " does not hand the off hand to its own viewmodel: the weapon in the "
                            + "left hand is drawn by vanilla while the one in the right hand "
                            + "animates");
        }
    }

    @Test
    @DisplayName("the offset goes in mirrored")
    void theOffsetGoesInMirrored() {
        String offhand = code(OFFHAND_MODEL);
        assertTrue(offhand.contains("\n        ViewModelPose.apply(pose, offset.mirrored());"),
                "**the off hand's offset is not mirrored**: the two hands make the same movement "
                        + "in the same direction, which reads as one arm reaching twice instead "
                        + "of two arms cutting opposite");
    }

    @Test
    @DisplayName("the off hand has its own swing clock")
    void theOffHandHasItsOwnClock() {
        String offhand = code(OFFHAND_MODEL);
        assertTrue(offhand.contains(
                        "\n    private static final ViewModelMotion MOTION = new ViewModelMotion();"),
                "the off hand borrows the main hand's motion: one clock cannot draw two swings, "
                        + "and the charge that is lost is the one the player is looking at");
        assertTrue(offhand.contains(
                        "\n        MOTION.tick(OffhandSwing.holding(), OffhandSwing.rawRatio(),"),
                "the off hand's wind-up does not read the off hand's own charge: the weapon in "
                        + "the left hand winds up with the number of the one in the right hand");
        assertFalse(offhand.contains("ClientCombatState.chargeRatio()"),
                "the off hand reads the main hand's charge: the two numbers are different "
                        + "objects and the duel has one of each");
    }

    @Test
    @DisplayName("the charge is read before the swing closes")
    void theChargeIsReadBeforeTheSwingCloses() {
        String swing = code(OFFHAND_SWING);
        String release = between(swing, "public static void release(Minecraft mc)",
                "public static void tick()");
        // **El orden, que es la regla entera.** `predictedRatio` devuelve cero cuando no hay un
        // swing abierto: leerla despues de cerrar el swing daba cero SIEMPRE, y cada golpe de
        // la offhand era un tap para el cliente aunque el server cobrara la carga completa.
        int read = release.indexOf("float charge = predictedRatio();");
        int close = release.indexOf("holding = false;");
        assertTrue(read >= 0 && close >= 0,
                "the release does not read the charge and close the swing: one of the two lines "
                        + "is gone");
        assertTrue(read < close,
                "**the charge is read after the swing closes**: the off hand's swing is always a "
                        + "tap on the client, whatever the server charged");
    }

    @Test
    @DisplayName("the off hand's clock advances in both legs")
    void theOffHandClockAdvancesInBothLegs() {
        String swing = code(OFFHAND_SWING);
        assertTrue(swing.contains("\n        OffhandViewModel.tick();"),
                "the off hand's viewmodel is never advanced: the weapon in the left hand has a "
                        + "profile but no motion");
        // **La pata 1.20.1 no contaba los ticks de la offhand.** El duelo existia ahi (el
        // payload, el server, el click) pero el reloj del cliente no corria, asi que la carga
        // de la izquierda era cero en el cliente: la barra no se llenaba y el viewmodel no se
        // movia, con el server cobrando la carga bien.
        String tasks = code(V120_TASKS);
        assertTrue(tasks.contains("\n        com.cortes.combat.client.OffhandSwing.tick();"),
                "the 1.20.1 leg never ticks the off hand's swing: the charge on the left is "
                        + "always zero there, and only the server knows better");
    }

    /** The part of a file between two markers. */
    private static String between(String source, String from, String to) {
        int start = source.indexOf(from);
        if (start < 0) {
            return "";
        }
        int end = source.indexOf(to, start);
        return end < 0 ? source.substring(start) : source.substring(start, end);
    }

    /** The file without its comments: what the assertions read is code. */
    private static String code(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }
}
