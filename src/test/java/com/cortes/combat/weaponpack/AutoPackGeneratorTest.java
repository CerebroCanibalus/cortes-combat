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
}
