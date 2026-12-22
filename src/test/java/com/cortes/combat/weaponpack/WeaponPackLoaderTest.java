package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La frontera entre un archivo escrito por una persona y los DTOs: aquí se afirma qué se acepta,
 * qué avisa y qué se niega.
 *
 * <p>El contrato entero es de tres filas: <b>version obligatoria</b>, <b>tipo equivocado =
 * warning con nombre de archivo y el campo se cae</b>, <b>sintaxis rota = excepción que nombra
 * el archivo</b>. Nada de esto es Minecraft, y por eso corre en JVM pelada.
 */
class WeaponPackLoaderTest {

@TempDir
    Path tempDir;

private static final String FULL = """
            # Cabecera de comentario: sobrevive, no es campo.
            version: 1
            archetypes:
              chef:
                profile: dagger
                special: parry
                charge: false
            weapons:
              - match: { tag: "#mymod:knives" }
                archetype: chef
                stats:
                  damage: 4.5
                  attack_speed: 1.6
                  charge: { can_charge: false, bonus: 1.0, full_charge_ticks: 25 }
                  knockback: { horizontal: 1.2, vertical: 0.3 }
                reach: { distance: 2.6 }
                cone: { horizontal: 22, vertical: 18 }
                special: lunge
                texture: { slash: mymod:slash.png }
                sounds: { swing: mymod:sw }
                animation: { pose: mymod:chef }
                display: { name: "Cuchillo de Rubí", tab: cortescombat }
            """;

/** `version` obligatoria y sólo la 1: parsear a medias un formato que va a crecer es trampa. */
    @Test
    void versionIsMandatoryAndOnlyOneIsKnown() {
        WeaponPackLoader.ParseException missing = assertThrows(
                WeaponPackLoader.ParseException.class,
                () -> WeaponPackLoader.fromYaml("sin-version.yaml", "weapons: []\n"));
        assertEquals("sin-version.yaml", missing.origin(),
                "la excepción nombra el archivo: sin eso el jugador no sabe qué abrir");
        assertTrue(missing.getMessage().contains("version"));

        WeaponPackLoader.ParseException future = assertThrows(
                WeaponPackLoader.ParseException.class,
                () -> WeaponPackLoader.fromYaml("futuro.yaml", "version: 2\n"));
        assertTrue(future.getMessage().contains("futuro.yaml"));
        assertTrue(future.getMessage().contains("2"));
    }

/** Sintaxis rota: la excepción de SnakeYAML (con su línea) envuelta en el nombre del archivo. */
    @Test
    void syntaxErrorNamesTheFile() {
        WeaponPackLoader.ParseException broken = assertThrows(
                WeaponPackLoader.ParseException.class,
                () -> WeaponPackLoader.fromYaml("roto.yaml", "version: 1\nweapons: [\n"));
        assertTrue(broken.getMessage().contains("roto.yaml"));
    }

/** `strict` con campo desconocido: el archivo no carga y el error lo dice. */
    @Test
    void strictUnknownFieldFailsTheFile() {
        WeaponPackLoader.ParseException strict = assertThrows(
                WeaponPackLoader.ParseException.class,
                () -> WeaponPackLoader.fromYaml("estricto.yaml", """
                        version: 1
                        strict: true
                        potencia: 9000
                        weapons:
                          - match: { id: x }
                        """));
        assertTrue(strict.isStrict());
        assertTrue(strict.getMessage().contains("estricto.yaml"));
        assertTrue(strict.getMessage().contains("potencia"));
    }

/** `strict` con tipo que no corresponde: también es error de carga, no warning. */
    @Test
    void strictWrongTypeFailsTheFile() {
        assertThrows(WeaponPackLoader.ParseException.class,
                () -> WeaponPackLoader.fromYaml("tipos.yaml", """
                        version: 1
                        strict: true
                        weapons:
                          - match: { id: x }
                            stats: { damage: alto }
                        """));
    }
}
