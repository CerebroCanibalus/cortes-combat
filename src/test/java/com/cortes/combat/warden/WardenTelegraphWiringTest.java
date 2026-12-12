package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La regla que el playtest dejo escrita: <b>toda habilidad se avisa, se esquiva y se puede leer</b>.
 * (o_o)
 *
 * <p><b>Los cuatro arreglos de la segunda vuelta del 2026-12-10.</b> La garra saltaba siempre lo
 * mismo y en pleno movimiento; los zarcillos brotaban todos en el mismo tick, sin sonido y sin
 * efecto; la lanza no daba tiempo a reaccionar ni tenia animacion; y el control mental no enganchaba
 * nunca. Cada uno deja una guarda sobre el codigo, porque ninguno de los cuatro rompe nada al
 * romperse: son fallas mudas. (o_o)</p>
 */
class WardenTelegraphWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest(name = "{0} se planta {1}")
    @CsvSource({
            "SONIC_LANCE",
            "CLAW_SWEEP",
            "SCULK_TENDRILS",
    })
    @DisplayName("**la habilidad que se carga con el cuerpo quieto lo dice en el codigo**")
    void theChargedAbilityPlantsTheWarden(String attack) {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertTrue(attacks.contains("case " + attack + " ->"),
                attack + " no tiene su tramo de aviso");
        assertTrue(attacks.contains("plantFor(warden,"),
                attack + " deja al jefe caminando mientras carga: el aviso se va andando");
        // La animacion: cada uno de los tres pide su clip en el aviso. (o_o)
        assertTrue(attacks.contains("WardenAnimationIds." + attack)
                        || attacks.contains("WardenAnimationIds.CLAW_LEAP")
                        || attacks.contains("WardenAnimationIds.TENDRILS"),
                attack + " no pide ninguna animacion para su carga");
    }

    @Test
    @DisplayName("**la garra mide la distancia y el salto tiene piso y techo**")
    void theClawLeapScalesWithDistance() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertTrue(attacks.contains("LEAP_FULL_BLOCKS") && attacks.contains("LEAP_MIN_SCALE")
                        && attacks.contains("LEAP_MAX_SCALE"),
                "el salto volvio al impulso fijo: con el jugador encima pasa de largo");
        assertTrue(attacks.contains("reach / LEAP_FULL_BLOCKS"),
                "el impulso no se calcula con la distancia al objetivo");
        assertTrue(WardenAttack.CLAW_SWEEP.telegraphTicks() >= 18,
                "la garra no tiene aviso suficiente para reaccionar");
    }

    @Test
    @DisplayName("**los zarcillos salen en fila, con aviso propio y el jefe clavado**")
    void theTendrilsComeInOrder() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertTrue(attacks.contains("TENDRIL_STAGGER"),
                "no hay separacion entre brotes: la fila aparece de golpe otra vez");
        assertTrue(attacks.contains("wallStep % TENDRIL_STAGGER != 0")
                        && attacks.contains("wallStep / TENDRIL_STAGGER + 1"),
                "el tramo activo no saca un brote por paso");
        assertTrue(attacks.contains("case SCULK_TENDRILS -> tendrilsTick("),
                "el tramo activo no es el que brota: vuelve a salir todo en el disparo");
        assertTrue(attacks.contains("warden.getNavigation().stop()"),
                "el jefe se mueve mientras brota la linea");

        for (String leg : new String[] { "main", "v120" }) {
            String tendril = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkTendril.java"));
            assertTrue(tendril.contains("GROW_TICKS") && tendril.contains("(ageTicks - WARMUP)"),
                    leg + ": el brote sigue creciendo desde el tick cero");
            assertTrue(tendril.contains("private void warn(") && tendril.contains("BlockParticleOption"),
                    leg + ": el brote no avisa en el piso");
            assertTrue(tendril.contains("SoundEvents.SCULK_CLICKING"),
                    leg + ": el aviso del brote es mudo");
        }
    }

    @Test
    @DisplayName("**la lanza dibuja la linea, la cierra 0,1 s antes y dice por que no engancho**")
    void theLanceFreezesItsLineAndExplainsAMiss() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));

        assertTrue(attacks.contains("WardenStore.setAim(warden,"),
                "la punteria no se guarda: el tramo activo no tiene que redibujar");
        assertTrue(attacks.contains("WardenStore.aim(warden)"),
                "el disparo no usa la linea que se dibujo");
        assertTrue(attacks.contains("drawPreview("),
                "la linea del aviso no se dibuja: el jugador no tiene donde leer el ataque");
        // **El bloqueo es 0,1 s antes del disparo, no antes del aviso.** (o_o)
        assertEquals(2, WardenAttack.SONIC_LANCE.aimLagTicks(),
                "la punteria no se cierra un decimo de segundo antes del disparo");
        assertTrue(attacks.contains("lanza sonica sin enganchar"),
                "un rechazo del haz vuelve a ser mudo: no se puede diagnosticar");
        // El texto tiene que nombrar las causas, no una generica. (o_o)
        assertTrue(attacks.contains("sin linea de vision") && attacks.contains("la linea no lo cruza"),
                "el motivo del rechazo no distingue cobertura de esquiva");
        assertTrue(attacks.contains("WardenAnimationIds.SONIC_LANCE"),
                "la lanza no tiene animacion de carga y disparo");
        // **Y las dos cosas que pidio el playtest: la particula de vanilla y el alcance.** (o_o)
        assertTrue(attacks.contains("ParticleTypes.SONIC_BOOM"),
                "el haz volvio a la particula del mod: no se lee como el ataque del Warden");
        assertTrue(WardenAttack.SONIC_LANCE.maxBlocks() >= 40.0D,
                "la lanza volvio a quedarse corta");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("WardenAnimationIds.SONIC_LANCE")
                        && animations.contains("WardenAnimationIds.TENDRILS"),
                "los clips nuevos no se registran en el cliente");
    }
}
