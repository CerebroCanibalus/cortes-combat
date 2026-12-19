package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Picar con un solo click en creativo: el press de la mina llega a vanilla y ningun veredicto
 * viejo lo cancela. (o_o)
 *
 * <p>Lee la fuente porque `press` y `tick` toman un `Minecraft` y no se pueden ejercitar en JVM
 * pelada. Los dos sintomas que cubre son invisibles en supervivencia: ahi un click no rompe nada
 * igual, y el que se siente irresponsivo es el creativo. (⌒‿⌒)</p>
 */
class CreativeMiningWiringTest {

    private static final Path SWING = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "SwingInputHandler.java");
    private static final Path OFFHAND = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "OffhandSwing.java");

    @Test
    @DisplayName("**picar sin objetivo va antes de la guardia y del cooldown**: las dos devuelven REFUSED")
    void miningComesBeforeTheGuardAndCooldownGates() {
        String code = SourceCode.strip(SWING);
        int scan = code.indexOf("ConeTargeting.findTargetForHeldItem(player)");
        int mine = code.indexOf("if (target.isEmpty() && isOnBlock(mc))");
        int guard = code.indexOf("if (GuardInputHandler.predictedHolding())");
        int cooldown = code.indexOf("if (!ready())");
        assertTrue(scan > 0 && mine > scan,
                "el escape de minado tiene que estar y despues de buscar el objetivo");
        assertTrue(guard > mine && cooldown > mine,
                "**la mina va antes de la guardia y del cooldown.** Si el click en un bloque"
                        + " muere REFUSED, `startAttack` de vanilla se cancela y en creativo el"
                        + " click solo no rompe: hay que dejar el boton apretado");
    }

    @Test
    @DisplayName("**el veredicto de la offhand se limpia en el tick y al soltar**: un click no mata el siguiente")
    void theOffhandClaimIsOneShot() {
        String code = SourceCode.strip(OFFHAND);
        int tick = code.indexOf("public static void tick()");
        int tickEnd = code.indexOf("}", code.indexOf("OffhandViewModel.tick();", tick));
        assertTrue(tick > 0 && tickEnd > tick
                        && code.substring(tick, tickEnd).contains("claimed = false;"),
                "**el tick de la offhand tiene que limpiar `claimed`.** Dejarlo prendido hace que"
                        + " `SwingInputHandler.claim()` devuelva OURS y `startAttack` de vanilla se"
                        + " cancele en cada click izquierdo siguiente: el picado de un click muere");
        int release = code.indexOf("public static void release(");
        int firstClosing = code.indexOf("if (!holding)", release);
        assertTrue(release > 0 && firstClosing > release
                        && code.substring(release, firstClosing).contains("claimed = false;"),
                "el release tambien tiene que limpiar el veredicto, por si el tick se pierde");
    }
}
