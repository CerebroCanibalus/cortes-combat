package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La excavacion como mecanica de pelea: <b>el viaje bajo tierra y el enfriamiento corto</b>. (o_o)
 *
 * <p><b>Las tres reglas del playtest del 2026-12-10 (segunda vuelta).</b> Bajo tierra no se ataca ni
 * se lo ataca; mientras viaja se ve el suelo moverse y se oye; y si el jugador es inalcanzable el
 * enfriamiento se acorta, porque un jefe que no puede llegar ni pegar esperando dieciocho segundos
 * es un jefe apagado. Lo que este archivo no puede ver es si se SIENTE bien: eso es playtest. (o_o)</p>
 */
class WardenDigUndergroundTest {

private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

private static String source(Path path) {
        return SourceCode.strip(path);
    }

/**
     * El cuerpo de un metodo, desde su firma hasta la siguiente. (o_o)
     *
     * <p>Sin esto la puerta tendria que preguntarle al archivo entero, y el archivo ahora tiene
     * usos legitimos de las poses de vanilla (la retirada y la emergencia). Lo que no se permite es
     * que la excavacion propia las use. (o_o)</p>
     */
    private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "no se encontro el metodo " + signature);
        int end = source.indexOf("private static", start + signature.length());
        return end < 0 ? source.substring(start) : source.substring(start, end);
    }

@Test
    @DisplayName("**bajo tierra esta escondido, sin IA y sin poder pegar ni que le peguen**")
    void undergroundIsHiddenAndUntouchable() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        assertTrue(engine.contains("WardenPhase.DIG_UNDERGROUND"),
                "el motor no tiene el tramo del viaje: el teletransporte sigue siendo instantaneo");
        assertTrue(engine.contains("setInvisible(underground)")
                        && engine.contains("setInvulnerable(underground)"),
                "bajo tierra no se esconde o no se vuelve invulnerable");
        // **Y la IA tambien se apaga.** La invisibilidad tapa el modelo, no el brain: el bug del
        // 2026-12-11 fue justamente un jefe enterrado que seguia atacando. (o_o)
        assertTrue(engine.contains("setNoAi(underground)"),
                "bajo tierra el brain de vanilla sigue decidiendo");
        // **La puerta se pregunta por las tres funciones de la MECANICA**, no por el archivo entero:
        // la retirada y la emergencia si usan las poses de vanilla, y ahi es correcto porque las
        // tickea el motor y las saca (ver `theWardenLeavesWhenNothingIsHappening`). (o_o)
        for (String function : new String[] {"void startDig(", "boolean emergeAt(", "WardenPhase tickDig("}) {
            String body = method(engine, function);
            assertFalse(body.contains("setPose(Pose.DIGGING)") || body.contains("setPose(Pose.EMERGING)"),
                    function + " volvio a la pose de vanilla: el modelo se queda hundido");
        }
        assertTrue(engine.contains("WardenAnimationIds.SINK")
                        && engine.contains("WardenAnimationIds.RISE"),
                "la excavacion no usa sus clips propios de hundirse y salir");
        String ids = source(ROOT.resolve("warden/WardenAnimationIds.java"));
        assertTrue(ids.contains("\"warden/sink\"") && ids.contains("\"warden/rise\""),
                "faltan los ids de los clips de la excavacion");
        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("register(WardenAnimationIds.SINK, SINK)")
                        && animations.contains("register(WardenAnimationIds.RISE, RISE)")
                        && animations.contains("AnimationChannel.Targets.POSITION"),
                "los clips de la excavacion no se registran o no mueven el cuerpo en vertical");
        // **La puerta del tick.** El tick de la excavacion no puede colgar de la rama "sin ataque".
        // (o_o)
        assertTrue(engine.contains("if (phase.digging()) {\n            return tickDig(")
                        || engine.contains("if (phase.digging()) {"),
                "el tick de la excavacion puede ser salteado por una salida temprana");
        // Y el que se guardo a mitad de viaje no puede quedar invisible para siempre. (o_o)
        assertTrue(engine.contains("warden.level().getGameTime() + WardenDig.DIG_DEADLINE_TICKS"),
                "un Warden guardado a mitad de viaje no recibe plazo al cargar");
        assertTrue(engine.contains("setUnderground(warden, false)"),
                "ninguna salida devuelve al Warden al mundo");
        // El viaje se paga con polvo de verdad y ruido de excavacion. (o_o)
        assertTrue(engine.contains("BlockParticleOption") && engine.contains("ParticleTypes.BLOCK"),
                "bajo tierra no sale tierra: el jugador no ve donde esta");
        assertTrue(engine.contains("SoundEvents.SCULK_BLOCK_BREAK"),
                "el viaje es mudo");
        assertTrue(engine.contains("WardenDig.quickCooldown("),
                "el motor no usa el enfriamiento corto");

        // **La ida y la vuelta si se castigan; el viaje no.** El mixin preguntaba `digging()` a
        // secas y abria la ventana tambien abajo. (o_o)
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenBehaviorMixin.java"));
        assertTrue(mixin.contains("phase.digging() && !phase.underground()"),
                "el mixin de la excavacion deja pegarle tambien durante el viaje bajo tierra");

        // El estado tiene que distinguir el viaje de la ida y la vuelta. (o_o)
        WardenPhase phase = WardenPhase.IDLE.withDig(WardenPhase.DIG_UNDERGROUND, 8, 0, 0);
        assertTrue(phase.underground(), "el tramo del viaje no se reconoce");
        assertFalse(phase.withDig(WardenPhase.DIG_SINKING, 8, 0, 0).underground(),
                "hundirse no es estar bajo tierra: ahi el jugador todavia puede pegarle");
    }

@Test
    @DisplayName("**un jefe mas lento que el jugador, y la velocidad viaja por config**")
    void theWardenIsSlowerThanThePlayer() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        assertTrue(engine.contains("Attributes.MOVEMENT_SPEED") && engine.contains("tuning.speed()"),
                "la velocidad del Warden no sale del balance");
        assertTrue(WardenTuning.DESIGN.speed() <= 0.2496D
                        && WardenTuning.DESIGN.speed() >= 0.24D,
                "la velocidad de diseno no es el +30% aprobado (0,192 -> 0,2496)");
        // **Y la de la pelea, tambien +30 % y todavia por debajo.** Las dos tienen que viajar. (o_o)
        assertTrue(WardenTuning.DESIGN.bossSpeed() > WardenTuning.DESIGN.speed()
                        && WardenTuning.DESIGN.bossSpeed() <= 0.2704D
                        && WardenTuning.DESIGN.bossSpeed() >= 0.26D,
                "la fase 2 no tiene su velocidad del +30% (0,208 -> 0,2704)");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenSpeed\""), leg + ": falta la clave de la velocidad");
            assertTrue(config.contains("WARDEN_SPEED.get()"),
                    leg + ": la clave de la velocidad no llega a wardenTuning()");
            assertTrue(config.contains("\"wardenBossSpeed\"")
                            && config.contains("WARDEN_BOSS_SPEED.get()"),
                    leg + ": la velocidad de la fase 2 no viaja");
        }
    }
}
