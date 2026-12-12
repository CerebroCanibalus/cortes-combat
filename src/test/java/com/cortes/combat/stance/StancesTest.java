package com.cortes.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

/**
 * El modelo de stances: números que heredan por campo, y un ciclo que no se pierde. (o_o)
 *
 * <p>Puro, como el resto de lo que decide combate: sin mundo no habría forma de afirmar nada de
 * esto salvo abriendo el juego y cambiando de modo a mano.</p>
 */
class StancesTest {

    /** Alabarda de prueba: corte con dos stances, lanza con una. (o_o) */
    private static StanceSet sample() {
        StanceMode cut = new StanceMode("cut", StanceVerb.SWEEP_ON_CHARGE, List.of(
                new StanceSpec("estandar", 4.2F, 58.0F, 35.0F, 44, 16, null, null),
                new StanceSpec("ancha", 3.8F, 66.0F, 35.0F, 48, 15, null, null)),
                "estandar");
        StanceMode lance = new StanceMode("lance", StanceVerb.THRUST, List.of(
                new StanceSpec("estandar", 6.0F, 30.0F, 35.0F, 22, 22, null, null)),
                "estandar");
        return new StanceSet(List.of(cut, lance), "cut");
    }

    @ParameterizedTest
    @CsvSource({
            "thrust, THRUST",
            "sweep_on_charge, SWEEP_ON_CHARGE",
            "none, NONE",
            "basura, THRUST"
    })
    @DisplayName("el verbo se parsea por id, y lo desconocido cae al golpe simple")
    void verbById(String id, StanceVerb expected) {
        assertEquals(expected, StanceVerb.byId(id));
    }

    @Test
    @DisplayName("**una stance hereda por campo: lo que omite cae al base, lo que declara lo pisa**")
    void stancesInheritPerField() {
        ReachProfile baseReach = new ReachProfile(5.0F, 60.0F, 35.0F);
        ChargeProfile baseCharge = new ChargeProfile(true, 0.6F, 36);
        KnockbackProfile baseKnock = new KnockbackProfile(0.45F, 0.14F);

        StanceSpec none = StanceSpec.empty("x");
        assertEquals(baseReach, none.resolveReach(baseReach), "sin declarar, el alcance del arma");
        assertEquals(baseCharge, none.resolveCharge(baseCharge), "sin declarar, la carga del arma");
        assertEquals(20, none.resolveInterval(20));
        assertEquals(5.0F, none.resolveDamage(5.0F), 1.0E-6);
        assertEquals(baseKnock, none.resolveKnockback(baseKnock));

        StanceSpec partial = new StanceSpec("p", 4.2F, null, null, 44, null, null, null);
        ReachProfile reach = partial.resolveReach(baseReach);
        assertEquals(4.2F, reach.distance(), 1.0E-4, "la distancia declarada gana");
        assertEquals(60.0F, reach.horizontalAngle(), 1.0E-4, "el cono omitido hereda");
        assertEquals(35.0F, reach.verticalAngle(), 1.0E-4);
        assertEquals(44, partial.resolveCharge(baseCharge).fullChargeTicks(),
                "la carga declara solo los ticks");
        assertEquals(0.6F, partial.resolveCharge(baseCharge).bonus(), 1.0E-6,
                "el bono de la carga es del arma, no de la postura");
    }

    @Test
    @DisplayName("**el cambiador recorre las stances del modo y después pasa al modo siguiente, envolviendo**")
    void theSwitcherCyclesWithinAModeThenMovesOn() {
        StanceSet set = sample();
        assertEquals(new ActiveStance("cut", "estandar"), set.start());
        assertEquals(new ActiveStance("cut", "ancha"), set.next("cut", "estandar"));
        assertEquals(new ActiveStance("lance", "estandar"), set.next("cut", "ancha"));
        assertEquals(new ActiveStance("cut", "estandar"), set.next("lance", "estandar"),
                "al agotar el último modo, vuelve al primero");
        assertEquals(StanceVerb.SWEEP_ON_CHARGE, set.verb("cut"));
        assertEquals(StanceVerb.THRUST, set.verb("lance"));
    }

    @Test
    @DisplayName("**un modo o una stance que ya no existen caen al nacimiento, y un arma sin modos no cambia**")
    void unknownStateFallsToBirth() {
        StanceSet set = sample();
        assertEquals(new ActiveStance("cut", "estandar"), set.normalize("nada", "nada"));
        assertEquals(new ActiveStance("cut", "estandar"), set.normalize("cut", "nada"));
        assertEquals(new ActiveStance("lance", "estandar"), set.normalize("lance", "nada"));
        assertEquals(4.2F, set.spec("cut", "nada").reachDistance(), 1.0E-4,
                "la stance caída resuelve la de nacimiento");

        StanceSet empty = StanceSet.none();
        assertTrue(empty.isEmpty());
        assertNull(empty.start());
        assertNull(empty.next("cut", "estandar"));
    }
}
