package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.AutoProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El contrato del generador: un YAML que escribe el mod y que <b>el loader de al lado acepta
 * sin una sola advertencia</b>.
 *
 * <p><b>El test es el round-trip y no la forma del texto.</b> Afirmar "el archivo dice
 * version: 1" no prueba que se pueda cargar; afirmar que {@code WeaponPackLoader.fromYaml}
 * sobre la salida del generador vuelve con cero warnings y las entradas correctas prueba lo
 * unico que importa: el archivo que el mod escribe es un archivo que el mod lee. Es la misma
 * pregunta que la ronda del sprite del arcabuz contesto mal una vez -- un archivo que existe y
 * un archivo que el juego usa son dos cosas.</p>
 *
 * <p><b>Y por eso el test habla con {@link AutoPackYaml} y no con {@code AutoPackGenerator}:</b>
 * el generador importa {@code Item}/{@code ItemStack} y esta JVM no tiene Minecraft. El cuerpo
 * puro vive separado justamente para que este archivo exista. (⌒‿⌒)</p>
 */
class AutoPackGeneratorTest {

    private static AutoPackYaml.Detected detected(String id, String archetype, Float longReach,
                                                  AutoProfile.OreTier tier) {
        return detected(id, archetype, longReach, tier, 7.0F, 1.6F);
    }

    /** Con los numeros que trae el item: el dano ya con nuestro rebalance aplicado. */
    private static AutoPackYaml.Detected detected(String id, String archetype, Float longReach,
                                                  AutoProfile.OreTier tier, float damage,
                                                  float speed) {
        return new AutoPackYaml.Detected(id, archetype, longReach, tier, damage, speed);
    }

    @Test
    @DisplayName("a spear is the trident's molde")
    void aSpearIsTheTridentMolde() {
        // La decision del dueno, afirmada en el builtin y no solo en el javadoc: "las lanzas
        // usan automaticamente el sistema del tridente".
        ArchetypeSpec spear = ArchetypeSpec.builtins().get("spear");
        assertNotNull(spear, "el arquetipo spear existe");
        assertEquals(WeaponProfile.TRIDENT, spear.profile(),
                "una lanza se mueve, alcanza y carga como el tridente");
        assertEquals(SpecialType.NONE, spear.special(),
                "el especial es NONE, como el tridente: el lanzamiento es de vanilla");
    }

    @Test
    @DisplayName("the generated file is a file the loader accepts, with the entries in it")
    void theLoaderAcceptsWhatTheGeneratorWrites() {        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:steel_halberd", "polearm", null, AutoProfile.OreTier.STEEL),
                detected("testmod:iron_dagger", "dagger", null, AutoProfile.OreTier.IRON),
                detected("testmod:wood_longsword", "sword", AutoProfile.LONGSWORD_REACH,
                        AutoProfile.OreTier.WOODEN)));

        WeaponPackLoader.Result parsed = WeaponPackLoader.fromYaml("auto-testmod.yaml", yaml);
        assertTrue(parsed.warnings().isEmpty(),
                "el generador escribe lo que el loader lee: " + parsed.warnings());
        assertTrue(parsed.errors().isEmpty(), "y sin errores: " + parsed.errors());
        assertEquals(1, parsed.packs().size(), "un archivo, un pack");

        WeaponPackSpec pack = parsed.packs().get(0);
        assertEquals(3, pack.weapons().size(), "las tres armas detectadas estan");
        // Secciones ordenadas por arquetipo (dagger, sword, polearm) e ids alfabeticos adentro.
        assertEquals("dagger", pack.weapons().get(0).archetype(), "la daga abre el archivo");
        assertEquals("testmod:iron_dagger", pack.weapons().get(0).id());
        assertEquals("sword", pack.weapons().get(1).archetype(), "despues la larga");
        assertEquals(4.1F, pack.weapons().get(1).reach().distance(), 1.0E-4F,
                "la espada larga lleva su alcance, escrito y editable");
        assertEquals("polearm", pack.weapons().get(2).archetype(), "y la alabarda cierra");
        // **El alcance y el cono SI se escriben, y por pedido del General:** el archivo
        // tiene que mostrar los stats para que el jugador solo tenga que cambiar numeros.
        // El precio es que el archivo congela el valor del molde: un cambio futuro en el
        // molde no llega a las armas ajenas que ya tienen su archivo. Es el canje que el
        // General eligio: que el jugador pueda tocar los numeros.
        assertNotNull(pack.weapons().get(2).reach(),
                "la alabarda lleva su alcance escrito: el jugador tiene que poder tocarlo");
        assertEquals(5.0F, pack.weapons().get(2).reach().distance(), 1.0E-4F,
                "y es el alcance del molde, el mismo que se usaria sin escribirlo");
    }

    @Test
    @DisplayName("the tier rides along as a comment, and never as a stat")
    void theTierIsACommentAndNotANumber() {
        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:diamond_spear", "spear", null, AutoProfile.OreTier.DIAMOND)));

        assertTrue(yaml.contains("# tier: DIAMOND"),
                "el material se anota para que el usuario sepa que linea tocar");
        assertTrue(yaml.contains("AUTOGENERADO POR CORTES COMBAT"),
                "y el archivo dice quien lo escribio y como se regenera");
        assertTrue(yaml.contains("version: 1"), "la version es obligatoria para el loader");
        // **El dano Y la velocidad se declaran, por pedido del General:** el archivo
        // automatico es para que el jugador cambie numeros, y el dano es el que mas se toca.
        // El numero que se escribe ya lleva nuestro rebalance (lo calcula el generador),
        // porque declarar el dano original le devolveria el punto a las espadas ajenas.
        assertTrue(yaml.contains("damage_points:"),
                "el generador no escribe el dano: el jugador tiene que poder cambiarlo");
        assertTrue(yaml.contains("attack_speed:"),
                "ni la velocidad: es el otro numero que el jugador toca");
        assertFalse(yaml.contains("damage: "),
                "el campo viejo (en corazones) no se escribe: el archivo habla en puntos");
    }

    @Test
    @DisplayName("no entry writes the same key twice")
    void noEntryHasADuplicatedKey() {
        // **La espada larga escribe su alcance y el arquetipo escribia el suyo: dos claves
        // `reach` en la misma entrada.** Nuestro loader tolera la duplicada y se queda con la
        // ultima, asi que el archivo "funcionaba" -- y un parser estricto lo rechaza. El
        // archivo que el mod escribe tiene que ser un archivo que cualquier parser acepta.
        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:wood_longsword", "sword", AutoProfile.LONGSWORD_REACH,
                        AutoProfile.OreTier.WOODEN)));

        int reaches = 0;
        for (String line : yaml.split("\n", -1)) {
            if (line.trim().startsWith("reach:")) {
                reaches++;
            }
        }
        assertEquals(1, reaches,
                "la entrada escribe el alcance mas de una vez: " + yaml);
    }

    @Test
    @DisplayName("the charge is written with the tier already applied")
    void theChargeIsWrittenWithTheTierApplied() {
        // **El tier escala la carga en el codigo, y un pack que declara la carga dice 'este
        // es el numero'.** Un archivo que escribiera el numero SIN el tier apagaria el
        // escalado por material para seiscientas armas: el mejor material dejaria de cargar
        // antes. El archivo tiene que decir el numero con el que el juego va a terminar.
        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:netherite_spear", "spear", null, AutoProfile.OreTier.NETHERITE),
                detected("testmod:wooden_spear", "spear", null, AutoProfile.OreTier.WOODEN)));

        WeaponPackLoader.Result parsed = WeaponPackLoader.fromYaml("auto-testmod.yaml", yaml);
        WeaponPackSpec pack = parsed.packs().get(0);
        int netherite = -1;
        int wooden = -1;
        for (int i = 0; i < pack.weapons().size(); i++) {
            String id = pack.weapons().get(i).id();
            if (id.contains("netherite")) {
                netherite = i;
            } else {
                wooden = i;
            }
        }
        int base = com.cortes.combat.item.WeaponTables
                .charge(com.cortes.combat.core.weapon.WeaponProfile.TRIDENT).fullChargeTicks();
        assertEquals(AutoProfile.tieredChargeTicks(base, AutoProfile.OreTier.NETHERITE),
                pack.weapons().get(netherite).stats().fullChargeTicks(),
                "el netherite carga antes: el tier ya esta escrito en el archivo");
        assertEquals(AutoProfile.tieredChargeTicks(base, AutoProfile.OreTier.WOODEN),
                pack.weapons().get(wooden).stats().fullChargeTicks(),
                "y la madera carga despues, no antes");
    }

    @Test
    @DisplayName("the sections walk the archetype order, and the ids are alphabetical")
    void theSectionsAreOrdered() {
        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:z_axe", "axe", null, AutoProfile.OreTier.IRON),
                detected("testmod:b_dagger", "dagger", null, AutoProfile.OreTier.IRON),
                detected("testmod:a_dagger", "dagger", null, AutoProfile.OreTier.IRON)));

        int daggers = yaml.indexOf("# ---- dagger");
        int axes = yaml.indexOf("# ---- axe");
        assertTrue(daggers > 0 && axes > daggers,
                "la seccion de dagas va antes de la de hachas: el orden de la portada");
        assertTrue(yaml.indexOf("testmod:a_dagger") < yaml.indexOf("testmod:b_dagger"),
                "y los ids adentro, alfabeticos: el archivo se lee de arriba abajo");
    }

    /**
     * <b>La version del generador viaja en el archivo y decide si se reescribe.</b>
     *
     * <p>Es la unica excepcion a "nunca piso el archivo del usuario", y sin ella las reglas
     * nuevas de deteccion no llegan a una partida ya creada: el reporte "solo la mitad de Simply
     * Swords tiene stats" era un archivo viejo con un clasificador nuevo. El respaldo `.bak` es
     * lo que hace segura la excepcion. (μ_μ)</p>
     */
    @Test
    @DisplayName("the file carries its generator version, and an old one is not current")
    void theGeneratorVersionDecides(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws java.io.IOException {
        String yaml = AutoPackYaml.of("testmod", List.of(
                detected("testmod:iron_dagger", "dagger", null, AutoProfile.OreTier.IRON)));
        assertTrue(yaml.contains("#  generator: " + AutoPackYaml.GENERATOR_VERSION),
                "el archivo tiene que decir con que reglas se escribio");

        java.nio.file.Path current = dir.resolve("auto-current.yaml");
        java.nio.file.Files.writeString(current, yaml, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(AutoPackYaml.isCurrent(current), "el archivo recien generado es actual");

        java.nio.file.Path old = dir.resolve("auto-old.yaml");
        java.nio.file.Files.writeString(old,
                yaml.replace("#  generator: " + AutoPackYaml.GENERATOR_VERSION,
                        "#  generator: 0"),
                java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(AutoPackYaml.isCurrent(old),
                "un archivo de una version anterior tiene que regenerarse (con respaldo)");

        java.nio.file.Path unmarked = dir.resolve("auto-unmarked.yaml");
        java.nio.file.Files.writeString(unmarked, "version: 1\nweapons:\n",
                java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(AutoPackYaml.isCurrent(unmarked),
                "el formato viejo no traia marcador y tambien se actualiza");
    }

    @Test
    @DisplayName("the generated files never count as coverage for the next generation")
    void theGeneratorsOwnFilesAreNotCoverage() {
        // El generador se abstenia de su propia salida: al regenerar, la version vieja seguia
        // cargada, todos los items parecian "ya contestados" y un pack de ~170 entradas salia
        // con 1. Medido en el server de prueba, no deducido.
        assertTrue(AutoPackYaml.isAutoGenerated("auto-simplyswords.yaml"));
        assertFalse(AutoPackYaml.isAutoGenerated("compat_simply_swords.yaml"),
                "un pack del usuario SI es cobertura");
        assertFalse(AutoPackYaml.isAutoGenerated("builtin.yaml"),
                "el builtin tambien: un datapack con categoria manda sobre lo automatico");
    }
}
