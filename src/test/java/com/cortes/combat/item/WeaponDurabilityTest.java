package com.cortes.combat.item;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La durabilidad de las armas del catalogo: un factor por familia sobre los usos del tier. (o_o)
 *
 * <p>Las seis familias tienen factor propio y escalan con el tier porque multiplican los usos
 * de {@link WeaponMaterial#uses()}. Los guanteletes entran en 0.70: menos que la ropera (0.80)
 * y mas que la daga (0.60). (⌒‿⌒)</p>
 */
class WeaponDurabilityTest {

    /**
     * Los factores por familia: distintos a proposito, de la daga liviana al martillo costoso.
     * (o_o)
     */
    @ParameterizedTest
    @CsvSource({
            "DAGA, 0.60",
            "ROPERA, 0.80",
            "SHOTEL, 0.90",
            "ALABARDA, 1.25",
            "MARTILLO, 1.50",
            "GUANTES, 0.70"
    })
    @DisplayName("cada familia tiene un factor de durabilidad propio")
    void eachFamilyHasItsOwnFactor(WeaponFamily family, float factor) {
        assertEquals(factor, family.durabilityFactor(), 1.0E-6F,
                family.id() + " deberia tener factor " + factor);
    }

    /** Los usos resultantes de las 36 armas: factor * usos del tier, redondeado, con piso uno. (o_o) */
    @ParameterizedTest
    @CsvSource({
            "DAGA, WOODEN, 35", "DAGA, STONE, 79", "DAGA, COPPER, 192", "DAGA, IRON, 150",
            "DAGA, GOLDEN, 114", "DAGA, DIAMOND, 937", "DAGA, NETHERITE, 1219",
            "ROPERA, STONE, 105", "ROPERA, COPPER, 256", "ROPERA, IRON, 200",
            "ROPERA, GOLDEN, 152", "ROPERA, DIAMOND, 1249", "ROPERA, NETHERITE, 1625",
            "SHOTEL, STONE, 118", "SHOTEL, COPPER, 288", "SHOTEL, IRON, 225",
            "SHOTEL, GOLDEN, 171", "SHOTEL, DIAMOND, 1405", "SHOTEL, NETHERITE, 1828",
            "ALABARDA, STONE, 164", "ALABARDA, COPPER, 400", "ALABARDA, IRON, 313",
            "ALABARDA, GOLDEN, 238", "ALABARDA, DIAMOND, 1951", "ALABARDA, NETHERITE, 2539",
            "MARTILLO, COPPER, 480", "MARTILLO, IRON, 375", "MARTILLO, GOLDEN, 285",
            "MARTILLO, DIAMOND, 2342", "MARTILLO, NETHERITE, 3047",
            "GUANTES, WOODEN, 41", "GUANTES, IRON, 175", "GUANTES, GOLDEN, 133",
            "GUANTES, DIAMOND, 1093", "GUANTES, NETHERITE, 1422", "GUANTES, WARDEN, 1540"
    })
    @DisplayName("los usos son el factor de la familia sobre los del tier")
    void theUsesScaleWithFamilyAndTier(WeaponFamily family, WeaponMaterial material, int expected) {
        assertTrue(family.existsIn(material), family.id() + " no existe en " + material.id());
        assertEquals(expected, family.durabilityFor(material),
                family.id() + " de " + material.id() + " deberia durar " + expected);
    }

    /** Los guanteletes se gastan entre la daga y la ropera y apilan de a dos. (o_o) */
    @Test
    @DisplayName("guantes: factor entre daga y ropera y stack de dos")
    void theGlovesWearBetweenDaggerAndRopera() {
        assertTrue(WeaponFamily.DAGA.durabilityFactor() < WeaponFamily.GUANTES.durabilityFactor(),
                "el guantelete tiene que durar mas que la daga");
        assertTrue(WeaponFamily.GUANTES.durabilityFactor() < WeaponFamily.ROPERA.durabilityFactor(),
                "el guantelete tiene que durar menos que la ropera");
        assertTrue(WeaponFamily.GUANTES.hasDurability(),
                "el guantelete ahora se gasta como cualquier arma");
        assertEquals(175, WeaponFamily.GUANTES.durabilityFor(WeaponMaterial.IRON),
                "hierro: 250 * 0.70 = 175");
        assertEquals(2, WeaponFamily.GUANTES.stackSize(),
                "el par apila de a dos pese a la durabilidad");
        assertEquals(1, WeaponFamily.DAGA.stackSize(), "las demas familias apilan de a una");
    }

    /** Las dos patas pasan los usos de la familia al tier del item, guantes incluidos. (o_o) */
    @Test
    @DisplayName("CortesWeaponItem, GloveItem y ModItems cablean la durabilidad en las dos patas")
    void bothLegsWireTheFamilyDurability() {
        for (String leg : new String[]{"main", "v120"}) {
            String item = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                            "item", "CortesWeaponItem.java")).replaceAll("\\s+", "");
            String glove = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                            "item", "GloveItem.java")).replaceAll("\\s+", "");
            String tier = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                            "registry", "CortesTier.java")).replaceAll("\\s+", "");
            String items = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                            "registry", "ModItems.java")).replaceAll("\\s+", "");
            assertTrue(item.contains("CortesTier.of(material,family.durabilityFor(material))"),
                    leg + ": el item no le pasa los usos de la familia a su tier");
            assertTrue(item.contains("properties.durability(family.durabilityFor(material))"),
                    leg + ": las properties no llevan la durabilidad de la familia");
            assertTrue(glove.contains("extendsTieredItem")
                            && glove.contains("CortesTier.of(material,family.durabilityFor(material))"),
                    leg + ": GloveItem tiene que ser TieredItem con el tier de la familia");
            assertFalse(glove.contains("stacksTo("),
                    leg + ": GloveItem no puede llamar stacksTo: con durabilidad lo tumba en 1.20.1");
            assertTrue(glove.contains("getMaxStackSize(ItemStackstack)")
                            && glove.contains("returnfamily.stackSize();"),
                    leg + ": GloveItem tiene que responder el stack de dos en getMaxStackSize(ItemStack)");
            assertTrue(items.contains("family!=WeaponFamily.GUANTES"),
                    leg + ": ModItems tiene que seguir registrando GloveItem para GUANTES");
            assertTrue(tier.contains("publicrecordCortesTier(WeaponMaterialmaterial,intuses)"),
                    leg + ": CortesTier tiene que llevar los usos ademas del material");
            assertTrue(tier.contains("returnuses;"),
                    leg + ": getUses tiene que devolver los usos del record");
        }
    }
}
