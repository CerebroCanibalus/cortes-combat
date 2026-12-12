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
 * El requiem del Warden: <b>la vida de 725, el cadaver que no se borra y el show de las almas</b>.
 * (o_o)
 *
 * <p><b>Ninguna de las tres puede fallar con un error.</b> Si el mixin no se aplica, el cadaver
 * desaparece a los veinte ticks y la animacion se ve un segundo; si el archivo de mixins no lo
 * lista, lo mismo pero sin aviso; si el clip no se registra, el cuerpo se queda quieto mientras el
 * servidor cree que esta muriendo. Los tres sintomas son "no paso nada", que es lo que un guard de
 * fuente tiene que convertir en un test rojo. (o_o)</p>
 */
class WardenDeathWiringTest {

    private static final Path DEATH = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenDeath.java");
    private static final Path ENGINE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenEngine.java");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    /** Texto crudo, para los JSON de mixins: no son Java y no hay comentarios que sacar. (o_o) */
    private static String text(Path path) {
        try {
            return java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("archivo ilegible: " + path, e);
        }
    }

    @ParameterizedTest(name = "{0} dice {1}")
    @CsvSource(delimiter = '|', value = {
            "src/main/java/com/cortes/combat/warden/WardenTuning.java        | 725.0F",
            "src/main/java/com/cortes/combat/config/ServerConfig.java        | \"wardenHealth\", 725.0D",
            "src/v120/java/com/cortes/combat/config/ServerConfig.java        | \"wardenHealth\", 725.0D",
    })
    @DisplayName("**la vida sube a 725 en el diseno y en las dos patas**")
    void theHealthIsSevenTwentyFiveEverywhere(String file, String needle) {
        String text = source(Path.of(file.trim()));
        assertTrue(text.contains(needle), file.trim() + " no dice " + needle);
    }

    @Test
    @DisplayName("**el cadaver espera el show**: el contador de muerte se congela en las dos puntas")
    void theCorpseWaitsForTheRequiem() {
        String engine = source(ENGINE);
        String death = source(DEATH);
        String common = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenDeathMixin.java"));
        String client = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenDeathClientMixin.java"));
        String mainMixins = text(Path.of("src", "main", "resources",
                "cortescombat.mixins.json"));
        String v120Mixins = text(Path.of("src", "v120", "resources",
                "cortescombat.mixins.json"));

        // **El servidor congela por el estado y el cliente por el clip.** El NBT no viaja al
        // cliente y el clip no existe en el servidor: cada punta pregunta lo que tiene. (o_o)
        assertTrue(common.contains("tickDeath()V") && common.contains("WardenStore.deathUntil(warden)")
                        && common.contains("callback.cancel()"),
                "el mixin del servidor no congela el contador de muerte del cadaver");
        assertTrue(client.contains("tickDeath()V")
                        && client.contains("EntityAnimationClient.isPlaying(warden, WardenAnimationIds.DEATH)")
                        && client.contains("callback.cancel()"),
                "el cliente tira el cuerpo de costado a los veinte ticks aunque el requiem siga");
        // **Y los dos tienen que estar listados.** Un mixin escrito y no declarado no se aplica y
        // nadie se entera. (o_o)
        for (String json : new String[] {mainMixins, v120Mixins}) {
            assertTrue(json.contains("WardenDeathMixin"), "falta el mixin comun en un mixins.json");
            assertTrue(json.contains("WardenDeathClientMixin"), "falta el mixin del cliente");
        }
        // **El motor pregunta por el requiem ANTES de elegir ataque.** Si la puerta queda despues,
        // un cadaver sigue eligiendo ataques durante los cuatro segundos del show. (o_o)
        int gate = engine.indexOf("WardenDeath.tick(level, warden)");
        int phase = engine.indexOf("WardenPhase phase = WardenStore.phase(warden);", gate);
        assertTrue(gate > 0 && phase > gate,
                "el motor no tickea el requiem antes de la fase, o no lo tickea en absoluto");
        assertTrue(engine.contains("WardenDeath.start(level, warden)"),
                "morir no arranca el requiem: no hay show");
        // **El que lo retira es el requiem, no vanilla.** El contador nunca llega a veinte. (o_o)
        assertTrue(death.contains("warden.remove(Entity.RemovalReason.KILLED)"),
                "nadie retira el cadaver: queda congelado para siempre");
        assertTrue(death.contains("WardenStore.setDeathUntil(warden, 0L)"),
                "el reloj no se limpia: un cadaver recargado repetiria el show");
        // Y el premio: bastante mas que los cinco de vanilla, en tandas para que sea una lluvia.
        assertTrue(death.contains("ExperienceOrb.award(level, spot, perWave)"),
                "el jefe no suelta experiencia extra al terminar el requiem");
        assertTrue(death.contains("REQUIEM_XP = 320"), "el premio no es 'bastante': no son 320");
    }

    @Test
    @DisplayName("**las almas salen, siembran y el final explota en fuego azul**")
    void theSoulsSowAndTheShowBurns() {
        String death = source(DEATH);
        String ids = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenAnimationIds.java"));
        String animations = source(Path.of("src", "main", "java", "com", "cortes", "combat",
                "client", "WardenAnimations.java"));
        String shake = source(Path.of("src", "main", "java", "com", "cortes", "combat", "fx",
                "ShakeKind.java"));

        // El clip propio: existe, se registra y mueve el cuerpo Y las piernas (hermanas del body).
        assertTrue(ids.contains("\"warden/death\""), "falta el id del clip de la muerte");
        assertTrue(animations.contains("register(WardenAnimationIds.DEATH, DEATH)"),
                "el clip de la muerte no se registra: el cadaver no se mueve");
        assertTrue(animations.contains("withLength(4.8F)")
                        && animations.contains("\"left_leg\"")
                        && animations.contains("AnimationChannel.Targets.POSITION"),
                "el clip de la muerte no dura lo del show o no hunde las piernas con el cuerpo");

        // Las tres cosas del pedido: almas, polvo teal y fuego azul en el estallido.
        assertTrue(death.contains("ParticleTypes.SCULK_SOUL"),
                "las almas no se dibujan");
        assertTrue(death.contains("ParticleTypes.SOUL_FIRE_FLAME"),
                "el estallido final no tiene fuego azul");
        assertTrue(death.contains("DustParticleOptions") && death.contains("0.13F, 0.72F, 0.70F"),
                "no hay polvo del color del Warden");
        // Donde caen, infectan: el sembrador del catalizador, el mismo de los infestados.
        assertTrue(death.contains("WardenHorde.spreadSculk(level, BlockPos.containing(at)"),
                "las almas caen sin sembrar sculk: el pedido entero se pierde");
        // Salen "una tras otra": el intervalo y la fila estan en el codigo, no en un solo tick.
        assertTrue(death.contains("SOUL_INTERVAL") && death.contains("for (int index = 0; index < SOULS"),
                "las almas no salen en fila");
        // **El temblor lento y el remate.** El pulso es de la tabla y el final es el reventon
        // comun: el ultimo tick tiene que pesar mas que los otros. (o_o)
        assertTrue(shake.contains("WARDEN_DEATH(3.2F, 18, 40.0F)"),
                "no hay fila de temblor para la muerte");
        assertTrue(death.contains("Shake.around(level, warden.getX(), warden.getY(), warden.getZ(), ShakeKind.WARDEN_DEATH)"),
                "la muerte no tiembla");
        assertTrue(death.contains("ShakeKind.EXPLOSION"),
                "el estallido final no sacude mas que el resto");
        // Y el show se recompone del reloj: sin contador mutable que se pierda al descargar.
        assertTrue(death.contains("WardenStore.deathStart(warden)")
                        && death.contains("int elapsed = (int) (now - start)"),
                "el show guarda un contador que baja en vez de derivarlo del reloj");
    }
}
