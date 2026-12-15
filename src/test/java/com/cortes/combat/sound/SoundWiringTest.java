package com.cortes.combat.sound;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los sonidos que el dueno del proyecto grabo: cada nombre tiene que existir en
 * {@code sounds.json} <b>y</b> su archivo tiene que estar en el disco. (o_o)
 *
 * <p><b>Un nombre sin archivo es silencio, y el silencio no se reporta</b>: no hay error, no hay
 * linea en el log y el juego anda. Es la mitad de la leccion que el proyecto ya tiene escrita sobre
 * los sonidos de un mod -- la otra mitad es que {@code BuiltInRegistries.SOUND_EVENT} no conoce los
 * sonidos de un mod --, y este guard es lo que la vuelve verificable en vez de una convencion.</p>
 *
 * <p>La lista es explicita y no un barrido de las fuentes: el codigo nombra decenas de ids de
 * {@code cortescombat:} que no son sonidos (items, texturas, perfiles), y un guard que los mezcle
 * falla por lo que no le importa.</p>
 */
class SoundWiringTest {

    private static final Path SOUNDS = Path.of("src", "main", "resources", "assets",
            "cortescombat", "sounds.json");

    private static final Path DIR = Path.of("src", "main", "resources", "assets",
            "cortescombat", "sounds", "weapons");

    @ParameterizedTest
    @CsvSource({
            // key en sounds.json, archivo
            "guante_hit, guante_hit.ogg",
            "guante_hit_combo, guante_hit_combo.ogg",
            "warden_guante_charge, warden_guante_charge.ogg",
            "bow_shoot, bow.ogg",
            "crossbow_shoot, crossbow_shoot.ogg",
            "arrow_hit, bowhit1.ogg",
            "arrow_hit, bowhit4.ogg",
            "sonic_beam, sonic_beam.ogg",
            "sculk_tendril_emerge, sculk_tendril_emerge.ogg",
            "sculk_spit, sculk_spit.ogg",
            "sculk_gob_fly, sculk_gob_fly.ogg",
            "sculk_gob_impact, sculk_gob_impact.ogg",
            "colimador_beam, colimador_beam.ogg",
            "colimador_charge, colimador_charge.ogg",
            "colimador_fire, colimador_fire.ogg",
            "colimador_hit, colimador_hit1.ogg",
            "colimador_hit, colimador_hit2.ogg",
            "colimador_shatter, colimador_shatter.ogg",
            "colimador_install, colimador_install.ogg",
            "desfase_mark, desfase_mark.ogg",
    })
    @DisplayName("cada sonido nuevo esta declarado y su archivo esta en el disco")
    void everyNewSoundIsDeclaredAndPresent(String key, String file) throws Exception {
        String json = Files.readString(SOUNDS);
        assertTrue(json.contains("\"" + key + "\""),
                "sounds.json no declara la clave " + key);
        assertTrue(json.contains("cortescombat:weapons/" + file.replace(".ogg", "")),
                "sounds.json no nombra weapons/" + file + " bajo " + key);
        assertTrue(Files.exists(DIR.resolve(file)),
                "falta el archivo " + DIR.resolve(file) + ": " + key + " seria silencio");
    }
}
