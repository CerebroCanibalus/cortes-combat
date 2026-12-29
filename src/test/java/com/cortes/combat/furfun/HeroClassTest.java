package com.cortes.combat.furfun;

import com.cortes.combat.item.WeaponFamily;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cuatro clases de la broma: ids, armas unicas y maximo de amor. (o_o)
 */
class HeroClassTest {

    @Test
    @DisplayName("las cuatro clases tienen id y arma unicos, y el arma existe en el mod")
    void theFourClassesAreDistinct() {
        assertEquals(4, HeroClass.values().length);
        Set<String> ids = new HashSet<>();
        Set<String> weapons = new HashSet<>();
        Set<String> knownWeapons = new HashSet<>(WeaponFamily.allItemNames());
        knownWeapons.add("arcabuz");
        knownWeapons.add("colimador");
        for (HeroClass hero : HeroClass.values()) {
            assertTrue(ids.add(hero.id()), "id repetido: " + hero.id());
            assertTrue(weapons.add(hero.weaponId()), "arma repetida: " + hero.weaponId());
            String path = hero.weaponId().substring("cortescombat:".length());
            assertTrue(knownWeapons.contains(path), "arma desconocida: " + hero.weaponId());
            assertNotNull(HeroClass.byId(hero.id()));
        }
    }

    @ParameterizedTest(name = "{0} -> {1} corazones de amor")
    @CsvSource({
            "chud, 12",
            "bogus, 8",
            "pingus, 10",
            "tripalopus, 14",
    })
    @DisplayName("el maximo de amor es la base mas el bono de la clase")
    void theMaxLoveFollowsTheClass(String id, int expected) {
        HeroClass hero = HeroClass.byId(id);
        assertNotNull(hero);
        assertEquals(expected, LoveRules.maxFor(hero));
    }

    @Test
    @DisplayName("sin clase la base es diez y un id desconocido no es una clase")
    void withoutClassItIsTheBase() {
        assertEquals(LoveRules.BASE_MAX, LoveRules.maxFor(null));
        assertNull(HeroClass.byId("no_existe"));
        assertNull(HeroClass.byId(null));
    }
}
