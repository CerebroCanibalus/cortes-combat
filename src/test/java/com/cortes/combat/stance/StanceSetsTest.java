package com.cortes.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.weaponpack.WeaponPackSpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * El puente del YAML al motor: un bloque {@code modes} se vuelve un {@link StanceSet}. (o_o)
 */
class StanceSetsTest {

    @Test
    @DisplayName("**un bloque modes del pack se vuelve un StanceSet con sus verbos y numeros**")
    void aModesBlockBecomesAStanceSet() {
        WeaponPackSpec.Modes modes = new WeaponPackSpec.Modes("corte", List.of(
                new WeaponPackSpec.Mode("corte", "sweep_on_charge", "estandar", "halberd_cut", null,
                        List.of(new WeaponPackSpec.Stance("estandar", 4.2F,
                                new WeaponPackSpec.Cone(58.0F, 35.0F), 44, 16, null, null))),
                new WeaponPackSpec.Mode("lanza", "thrust", "estandar", "halberd_lance", null,
                        List.of(new WeaponPackSpec.Stance("estandar", 6.0F,
                                new WeaponPackSpec.Cone(30.0F, 35.0F), 22, 22, null, null)))));

        StanceSet set = StanceSets.from(modes);

        assertEquals(new ActiveStance("corte", "estandar"), set.start(),
                "nace en el modo por defecto y su stance de nacimiento");
        assertEquals(StanceVerb.SWEEP_ON_CHARGE, set.verb("corte"));
        assertEquals(StanceVerb.THRUST, set.verb("lanza"));
        assertEquals(4.2F, set.spec("corte", "estandar").reachDistance(), 1.0E-4);
        assertEquals(16, set.spec("corte", "estandar").interval());
        assertEquals(58.0F, set.spec("corte", "estandar").coneHorizontal(), 1.0E-4);
    }

    @Test
    @DisplayName("sin bloque o vacio, el arma no tiene stances")
    void withoutModesThereAreNoStances() {
        assertTrue(StanceSets.from(null).isEmpty());
        assertTrue(StanceSets.from(new WeaponPackSpec.Modes(null, List.of())).isEmpty());
    }
}
