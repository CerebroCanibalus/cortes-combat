package com.cortes.combat.effect;

import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La guarda de cobre en {@code CopperEffects}: <b>los guanteletes no existen en cobre</b> y
 * {@code WeaponFamily#itemName} tira si se le pide. (o_o)
 *
 * <p>El gemelo de 1.21.1 tenia la guarda y el de 1.20.1 se quedo atras; el crash era "no guantes
 * in copper" en cada golpe, y el stack apuntaba al Arcabuz porque disparar es pegar. (⌒‿⌒)</p>
 */
class CopperGuardWiringTest {

    private static String code(String leg) {
        return SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat", "effect",
                "CopperEffects.java")).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("**las dos patas saltan la familia que no existe en cobre antes de pedirle el nombre**")
    void theCopperGuardIsInBothLegs() {
        assertFalse(WeaponFamily.GUANTES.existsIn(WeaponMaterial.COPPER),
                "los guanteletes no tienen cobre; si vuelven a tenerlo, revisar la guarda");
        for (String leg : new String[] { "main", "v120" }) {
            String source = code(leg);
            int loop = source.indexOf("for(WeaponFamilyfamily:WeaponFamily.values()){");
            int guard = source.indexOf(
                    "if(!family.existsIn(WeaponMaterial.COPPER)){continue;}", loop);
            int name = source.indexOf("family.itemName(WeaponMaterial.COPPER)", guard);
            assertTrue(loop > 0 && guard > loop && name > guard,
                    leg + ": falta `if (!family.existsIn(WeaponMaterial.COPPER)) continue;`"
                            + " antes de `family.itemName(...)`; sin eso cada golpe tira"
                            + " \"no guantes in copper\"");
        }
    }
}
