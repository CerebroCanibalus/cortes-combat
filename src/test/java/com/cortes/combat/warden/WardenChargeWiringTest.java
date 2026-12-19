package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La embestida: homing leve, ariete, y el agotamiento que la paga. (o_o)
 *
 * <p><b>Las cuatro cosas se rompen sin un error.</b> Si la direccion se recalculara entera, el
 * ataque seria imposible de esquivar; si no rompiera nada, seria una carrera contra una pared; si
 * frenara con el primer cuerpo, no seria una embestida; y si no cobrara el cansancio, seria dano
 * gratis en un ataque de tres segundos. Cada una tiene su guard sobre el codigo, y el giro tiene su
 * cuenta pura en {@code WardenAimTest}. (o_o)</p>
 */
class WardenChargeWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**la embestida gira con tope, rompe lo que tiene adelante y no frena por nadie**")
    void theChargeSteersSmashesAndDoesNotStop() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        int from = attacks.indexOf("private static boolean charge(");
        int to = attacks.indexOf("private static void steer(");
        assertTrue(from > 0 && to > from, "no se encuentra el cuerpo de la embestida");
        String body = attacks.substring(from, to);

        assertTrue(attacks.contains("WardenAim.steer(") && attacks.contains("CHARGE_TURN_DEGREES"),
                "la embestida perdio el giro con tope y se volvio teledirigida (o recta)");
        assertTrue(body.contains("smashAhead(level, warden)"),
                "la embestida no rompe lo que tiene adelante");
        assertTrue(attacks.contains("GameRules.RULE_MOBGRIEFING"),
                "la embestida rompe bloques aunque el servidor tenga el mobGriefing apagado");
        assertTrue(attacks.contains("CHARGE_BREAK_RESISTANCE")
                        && attacks.contains("getExplosionResistance()")
                        && attacks.contains("level.destroyBlock("),
                "no hay filtro de dureza: la embestida se comeria la obsidiana y el bedrock");
        assertTrue(!body.contains("WardenStore.infested("),
                "la embestida sigue salteando a los infestados: tiene que pasarles por encima");
        assertTrue(!body.contains("return true"),
                "la embestida se corta con el primer cuerpo que toca");
        assertTrue(!body.contains("invulnerableTime = 0"),
                "la embestida resetea la invulnerabilidad y cobra veinte veces por pasada");
        // **El ariete clava.** Lentitud II (amplificador 1) por sesenta ticks: el que sobrevive
        // queda frenado debajo del jefe, que es la ventana del cuerpo a cuerpo. (o_o)
        assertTrue(body.contains("MobEffects.MOVEMENT_SLOWDOWN, 60, 1"),
                "la embestida no deja lentitud II por tres segundos");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("charge()") && animations.contains("withLength(2.0F)"),
                "falta el clip de la embestida o su largo (aviso + carrera = 2 s)");
        assertTrue(animations.contains("EntityAnimationClips.register(WardenAnimationIds.CHARGE"),
                "el clip de la embestida no se registra en el arranque del cliente");
        assertTrue(attacks.contains("WardenAnimationIds.CHARGE"),
                "el aviso de la embestida no manda su clip");
    }

    @Test
    @DisplayName("**la embestida termina expuesta y su dano es el caro del kit, en las dos patas**")
    void theChargePaysWithExhaustion() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        assertTrue(engine.contains("attack == WardenAttack.CHARGE")
                        && engine.contains("withExposed(tuning.exposedTicks())"),
                "la embestida no termina expuesta: no tiene contra");
        assertFalse(engine.contains("la embestida choco"),
                "quedo el camino viejo del choque contra la pared, que ya no aplica");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenChargeDamage\""),
                    leg + ": falta la clave del dano de la embestida");
            assertTrue(config.contains("\"wardenChargeDamage\", 11.7D"),
                    leg + ": el dano de la embestida tiene que ser 11,7");
        }
        assertEquals(11.7F, WardenTuning.DESIGN.chargeDamage(), 1.0E-4F,
                "el diseno y la config se separaron en el dano de la embestida");
        assertTrue(WardenTuning.DESIGN.exposedTicks() > 0,
                "sin expuesto no hay cansancio que cobrar");
    }
}
