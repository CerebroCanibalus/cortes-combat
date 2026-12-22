package com.cortes.combat.item;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La clasificacion automatica de armas ajenas, y la linea que la calibra: la espada de hierro
 * de vanilla (6/1.6) no se mueve, y alrededor suyo caen las demas.
 *
 * <p>Todos los numeros de estos tests son de la <b>escala del tooltip</b> (dano = 1 + sumas
 * del item, velocidad = 4 + sumas), que es la misma escala que lee el dueno cuando calibra a
 * ojo. Un clasificador en otra escala clasificaria contra un arma que no existe.</p>
 */
class AutoProfileTest {

private final float SWORD_DAMAGE = 6.0F;

private final float SWORD_SPEED = 1.6F;

@Test
    @DisplayName("the vanilla sword stays the vanilla answer")
    void theVanillaSwordStaysASword() {
        // La linea de calibracion ES la espada de vanilla. Si esta asercion se mueve, la
        // clasificacion ya no ordena alrededor de lo que todos conocen.
        assertEquals(WeaponProfile.SWORD,
                AutoProfile.refineForeignSword(SWORD_DAMAGE, SWORD_SPEED),
                "la linea de calibracion es la espada: 6/1.6 no se mueve de SWORD");
    }

@Test
    @DisplayName("a fast foreign blade is a dagger")
    void fastMeansDagger() {
        // Simply Swords katana: 6 de dano, 2.0 de velocidad. Su forma de pelear ES la daga:
        // golpes cortos seguidos, sin carga -- y el molde de la daga es exactamente eso.
        assertEquals(WeaponProfile.DAGGER, AutoProfile.refineForeignSword(6.0F, 2.0F),
                "katana de Simply Swords: rapida sin importar su dano mediano");
        assertEquals(WeaponProfile.DAGGER, AutoProfile.refineForeignSword(3.0F, 3.0F),
                "daga de Spartan: velocidad de daga, dano de daga");
        // Y una "excavadora" con velocidad de daga pero mucho dano SIGUE siendo daga -- la
        // velocidad es lo que el jugador maneja, y el molde se la entrega entera.
        assertEquals(WeaponProfile.DAGGER, AutoProfile.refineForeignSword(15.0F, 3.0F),
                "la velocidad domina: un fast-grinder es daga aunque duela");
    }

@Test
    @DisplayName("a better ore charges faster and harder, and never below the floors")
    void theTierScalesTheCharge() {
        // El numero del molde del tridente: 25 ticks y +0.5. Netherite: 21 ticks y +0.8;
        // madera: 29 y +0.2. El dano no esta aca (el arma ya trae el suyo por material).
        assertEquals(21, AutoProfile.tieredChargeTicks(25, AutoProfile.OreTier.NETHERITE));
        assertEquals(29, AutoProfile.tieredChargeTicks(25, AutoProfile.OreTier.WOODEN));
        assertEquals(25, AutoProfile.tieredChargeTicks(25, AutoProfile.OreTier.IRON),
                "el cero del tier es identidad, no una ventana distinta");
        assertEquals(0.8F, AutoProfile.tieredChargeBonus(0.5F, AutoProfile.OreTier.NETHERITE),
                1.0E-4F);
        assertEquals(0.2F, AutoProfile.tieredChargeBonus(0.5F, AutoProfile.OreTier.WOODEN),
                1.0E-4F);
        // Los dos pisos, los dos afirmados: la ventana no baja de 5 ticks y el bono no resta.
        assertEquals(AutoProfile.MIN_FULL_CHARGE_TICKS,
                AutoProfile.tieredChargeTicks(4, AutoProfile.OreTier.NETHERITE),
                "una carga instantanea no es carga");
        assertEquals(0.0F, AutoProfile.tieredChargeBonus(0.1F, AutoProfile.OreTier.WOODEN),
                1.0E-4F, "el bono nunca resta -- el piso es el mismo de la columna del YAML");
    }

// --------------------------------------------------------------------------------
    // La ronda de compatibilidad ancha: Simply Swords y lo que llega sin tag.
    // --------------------------------------------------------------------------------

    @Test
    @DisplayName("the Simply Swords families the old list did not name now land")
    void theMissingSimplySwordsFamiliesLand() {
        // El reporte "solo la mitad de Simply Swords" tenia dos causas: el mod declara en
        // #c:swords (que ahora WeaponStats pregunta) y cuatro nombres no estaban en la lista.
        assertEquals("dagger", AutoProfile.archetypeOf("iron_sai"),
                "un sai es una daga de parada, no una espada");
        assertEquals("dagger", AutoProfile.archetypeOf("gold_chakram"),
                "el chakram es ligero y rapido; el ejemplo de compat ya lo trataba asi");
        assertEquals("dagger", AutoProfile.archetypeOf("netherite_twinblade"),
                "la twinblade es la variante de dos hojas de la daga larga");
        assertEquals("polearm", AutoProfile.archetypeOf("diamond_warglaive"),
                "warglaive ya caia en glaive, y se afirma para que no se rompa al reordenar");
        assertEquals("axe", AutoProfile.archetypeOf("netherite_greataxe"),
                "greataxe es un hacha por nombre, y el tier lo escala igual");
    }
}
