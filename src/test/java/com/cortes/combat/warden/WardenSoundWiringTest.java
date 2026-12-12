package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La sonorizacion del kit: <b>cada habilidad tiene que sonar en cada uno de sus tramos</b>. (o_o)
 *
 * <p><b>Lo que este archivo puede y no puede ver.</b> Puede ver que la firma sonora de cada ataque
 * siga nombrada en el codigo, y que las dos piezas custom del mod esten enganchadas; no puede ver
 * que suenen fuerte, ni que el tono sea el justo, ni que no se tapen entre si. Eso es playtest. Lo
 * que si evita es la falla silenciosa: un ataque que se queda sin su sonido no rompe nada, no
 * imprime nada y se juega peor sin que nadie sepa por que. (o_o)</p>
 */
class WardenSoundWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest(name = "{0} suena a {1}")
    @CsvSource({
            // El aviso es el sonido que se aprende; el disparo, el que confirma. (o_o)
            "SONIC_LANCE,     WARDEN_SONIC_CHARGE",
            "SONIC_LANCE,     WARDEN_SONIC_BOOM",
            "CLAW_SWEEP,      WARDEN_ANGRY",
            "CLAW_SWEEP,      WARDEN_ATTACK_IMPACT",
            "SCULK_TENDRILS,  WARDEN_TENDRIL_CLICKS",
            "SEISMIC_STOMP,   SCULK_BLOCK_CHARGE",
            "SEISMIC_STOMP,   WARDEN_STEP",
            "HORDE_CALL,      SCULK_SHRIEKER_SHRIEK",
            "HORDE_CALL,      WARDEN_ROAR",
            "CHARGE,          WARDEN_AGITATED",
            "SCULK_VOMIT,     WARDEN_SNIFF",
            "SCULK_VOMIT,     WARDEN_HURT",
            // La maul del golpe basico, que no es una habilidad pero comparte el kit. (o_o)
            "MAUL,            WARDEN_ATTACK_IMPACT",
    })
    @DisplayName("**cada ataque conserva su firma sonora** en el aviso y en el disparo")
    void everyAttackKeepsItsSignatureSound(String attack, String sound) {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertTrue(attacks.contains("SoundEvents." + sound),
                attack + " perdio " + sound + ": ese tramo quedo mudo");
    }

    @Test
    @DisplayName("**las dos piezas custom y los tramos que no son el golpe tambien estan**")
    void theCustomSoundsAndTheInBetweenPartsAreWired() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertTrue(attacks.contains("\"warden_guante_charge\"") && attacks.contains("\"sonic_beam\""),
                "la lanza sonica no usa los dos sonidos custom del mod (carga y haz)");
        assertTrue(attacks.contains("CombatSounds.event("),
                "no hay forma de tocar un sonido propio desde el jefe");
        // Los tramos que no son el impacto: la carga del pisoton, el frente de la ola, las pasos
        // de la carrera y el aire del salto. (o_o)
        assertTrue(attacks.contains("float progress = 1.0F - remaining"),
                "la carga del pisoton no tiene sonido propio");
        assertTrue(attacks.contains("Math.cos(angle) * front") && attacks.contains("0.45F"),
                "la ola del pisoton no se oye avanzar");
        assertTrue(attacks.contains("tickCount % 4 == 0") && attacks.contains("0.55F"),
                "la embestida no tiene pisadas: veintidos ticks de carrera en silencio");
        assertTrue(attacks.contains("SoundEvents.PLAYER_ATTACK_SWEEP"),
                "el salto de la garra no tiene el aire del despegue");

        for (String leg : new String[] { "main", "v120" }) {
            String gob = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkGob.java"));
            assertTrue(gob.contains("SoundEvents.SCULK_CLICKING")
                            && gob.contains("SoundEvents.SCULK_CATALYST_BLOOM")
                            && gob.contains("SoundEvents.SCULK_BLOCK_BREAK"),
                    leg + ": el gob no suena en vuelo o en el impacto");
            // El zarcillo suena al brotar y al pegar; el pegado en el jugador lo pone vanilla con
            // su sonido de dano, que es del cuerpo y no del ataque. (o_o)
            String tendril = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkTendril.java"));
            assertTrue(tendril.contains("SoundEvents.SCULK_CATALYST_BLOOM")
                            && tendril.contains("SoundEvents.SCULK_VEIN_BREAK"),
                    leg + ": el zarcillo no suena al brotar o al pegar");
            // **La capa propia del brote.** El bloom de vanilla dice "algo broto"; el archivo
            // nuevo dice con que peso. Un zarcillo sin el suena a bloque. (o_o)
            assertTrue(tendril.contains("ModSounds.SCULK_TENDRIL_EMERGE")
                            && tendril.contains("CombatSounds.event("),
                    leg + ": el brote no toca el golpe de salida propio");
        }
        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "sounds", "weapons", "sonic_beam.ogg")),
                "falta el ogg del haz custom");
        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "sounds", "weapons", "warden_guante_charge.ogg")),
                "falta el ogg de la carga custom");
        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "sounds", "weapons", "sculk_tendril_emerge.ogg")),
                "falta el ogg del golpe de salida del zarcillo");
    }
}
