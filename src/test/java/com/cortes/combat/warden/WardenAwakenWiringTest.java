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
 * La apertura de la fase 2 y la regla "el jefe solo ataca fuera de la tierra". (o_o)
 *
 * <p><b>Los dos bugs del playtest del 2026-12-10.</b> Uno fue de lectura: la fase 2 empezaba sin
 * ceremonia y el jefe ya estaba eligiendo ataque. El otro fue de espacio: a los dos segundos de
 * abrir la pelea se hundia y salia pegado al jugador, y el golpe caia con el cuerpo todavia
 * saliendo. Los dos se arreglan con numeros y con puertas, y las puertas se pueden mirar en el
 * codigo aunque no se puedan oir. Lo que NO se puede verificar aca es que el rugido suene bien o
 * que el clip se lea: eso es playtest. (o_o)</p>
 */
class WardenAwakenWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest(name = "ahora={0} hasta={1} -> quieto={2}")
    @CsvSource({
            "100, 120, true",
            "119, 120, true",
            "120, 120, false",
            "121, 120, false",
            "100,   0, false",
    })
    @DisplayName("**la quietud dura exactamente hasta su tick**, y el cero es 'no hay quietud'")
    void theHoldWindowIsExact(long now, long until, boolean expected) {
        assertEquals(expected, WardenAwaken.holding(now, until),
                "holding con esos ticks");
    }

    @Test
    @DisplayName("**la apertura suena grave, tiembla, se anima y deja al jefe plantado un segundo**")
    void theOpeningHasEveryLayer() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        assertTrue(engine.contains("awaken(level, warden)"),
                "abrir la fase 2 no llama a la ceremonia: sigue sonando un rugido suelto");
        assertTrue(engine.contains("SoundEvents.WARDEN_ROAR")
                        && engine.contains("WardenAwaken.ROAR_PITCH")
                        && engine.contains("SoundEvents.WARDEN_ANGRY")
                        && engine.contains("WardenAwaken.GROWL_PITCH"),
                "el gruñido perdio una de las dos capas o dejo de ser grave");
        assertTrue(engine.contains("Shake.around(") && engine.contains("ShakeKind.EXPLOSION"),
                "la apertura no tiembla: se pierde el unico aviso que se siente");
        assertTrue(engine.contains("WardenAnimationIds.AWAKEN")
                        && engine.contains("WardenAwaken.CLIP_TICKS"),
                "la apertura no pide su clip");
        assertTrue(engine.contains("setHoldUntil(warden,")
                        && engine.contains("WardenAwaken.holding(")
                        && engine.contains("holdStill("),
                "no hay quietud: el jefe sigue pegando en el mismo tick en que abre la pelea");
        assertTrue(engine.contains("withDigReset(WardenDig.OPENING_GRACE_TICKS)"),
                "la apertura no le da gracia a la excavacion: se vuelve a hundir al empezar");
        assertTrue(engine.contains("setHoldUntil(warden, 0L)"),
                "la vuelta al escondite no limpia la quietud");

        // El nombre del clip viaja del lado compartido y el dibujo vive en el cliente. (o_o)
        assertTrue(source(ROOT.resolve("warden/WardenAnimationIds.java")).contains("warden/awaken"),
                "falta el id del clip de la apertura");
        assertTrue(source(ROOT.resolve("client/WardenAnimations.java"))
                        .contains("EntityAnimationClips.register(WardenAnimationIds.AWAKEN, AWAKEN)"),
                "el clip de la apertura no se registra en el cliente");
    }

    @Test
    @DisplayName("**nunca pega desde el piso**: no excava a lo que ve, y al salir se levanta antes de atacar")
    void theWardenNeverAttacksFromTheGround() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        String dig = source(ROOT.resolve("warden/WardenDig.java"));

        // El disparo: la fisica del desnivel y la ventana de progreso, no el pathfinder. (o_o)
        assertTrue(dig.contains("VERTICAL_REACH") && dig.contains("PROGRESS_WINDOW_TICKS"),
                "el disparo no mide el techo ni el circulo: vuelve a creerle al pathfinder");
        assertTrue(engine.contains("WardenDig.reachesByGap(") && engine.contains("WardenDig.noProgress("),
                "el tick de la excavacion no mide la fisica ni el progreso");
        // La salida: recuperacion antes del primer ataque. (o_o)
        assertTrue(engine.contains("WardenDig.EMERGE_RECOVERY_TICKS"),
                "al terminar de emerger el jefe ya puede atacar: pega con medio cuerpo en la tierra");
        // Y el resto de los ataques, con el cuerpo en el suelo. (o_o)
        assertTrue(engine.contains("boolean grounded = warden.onGround()")
                        && engine.contains("!grounded || !WardenRules.canAttack(")
                        && engine.contains("phase.meleeCooldown() == 0 && grounded"),
                "la eleccion de ataque no pide suelo firme");
    }

    @Test
    @DisplayName("**la pelea que se cierra devuelve el cuerpo entero a la fase 1**")
    void closingTheFightReturnsTheWholeBody() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        int start = engine.indexOf("private static WardenPhase clearBoss");
        int end = engine.indexOf("private static WardenPhase tickDig");
        assertTrue(start >= 0 && end > start, "no se encontro el cuerpo de clearBoss");
        String clear = engine.substring(start, end);

        // **El bug del playtest: \"queda bugeado en la animacion de aggro\".** Cortar la fase no
        // corta el clip, el brazo ni la mirada; el cuerpo seguia donde lo dejo la pelea. (o_o)
        assertTrue(clear.contains("EntityAnimations.stop(warden)"),
                "el clip del ultimo ataque sobrevive a la vuelta al escondite");
        assertTrue(clear.contains("attackAnim = 0.0F") && clear.contains("swingTime = 0"),
                "el brazo queda congelado en el ultimo golpe");
        assertTrue(clear.contains("eraseMemory(MemoryModuleType.LOOK_TARGET)")
                        && clear.contains("eraseMemory(MemoryModuleType.WALK_TARGET)"),
                "el jefe sigue mirando y caminando hacia donde estaba el jugador");
        assertTrue(clear.contains("withMeleeCooldown(0)") && clear.contains("withTimers(0, 0, 0)"),
                "los relojes de la pelea sobreviven: la fase 1 arranca con el descanso del jefe");
        assertTrue(clear.contains("sendAggro(warden, 0)"),
                "el latido del cliente sigue creyendo que hay pelea");

        // **Y sin nadie alrededor, la fase 1 vuelve a ser de vanilla.** (o_o)
        assertTrue(engine.contains("phase.aggro() <= 0 && phase.mobAggro() <= 0")
                        && engine.contains("WardenEngine::livingTarget"),
                "la fase 1 sigue dandole destinos a un jefe que no tiene a quien esconderse");

        // **Un objetivo que se va a mitad del aviso no puede tumbar el server.** El playtest del
        // 2026-12-11 paso a creativo durante una lanza y el log del rechazo midio la distancia de
        // `null`. Las dos puertas: el ataque se cancela y el log no mide a nadie. (o_o)
        assertTrue(engine.contains("!attack.isNone() && target == null"),
                "el ataque en vuelo no se cancela cuando el objetivo desaparece");
        assertTrue(source(ROOT.resolve("warden/WardenAttacks.java"))
                        .contains("target == null ? \"sin objetivo\""),
                "el log del rechazo vuelve a medir la distancia de un objetivo nulo");
    }
}
