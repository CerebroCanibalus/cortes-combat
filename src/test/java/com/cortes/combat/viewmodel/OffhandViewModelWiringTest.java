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
