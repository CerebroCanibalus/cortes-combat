package com.cortes.combat.core.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The two hands, and the three answers about them.
 *
 * <p><b>Why this is a test of a table and not of a game.</b> The rules decide what the player
 * is allowed to do with their hands, and every one of them is a question about a profile: the
 * halberd takes the second hand, the sword can be fought with in it, the axe cannot block so
 * it does not vouch for the shield. None of that needs the game running, so all of it is
 * asserted here.</p>
 *
 * <p><b>And the table is walked, not sampled.</b> A test that checks three profiles and calls
 * it a day is a test that passes with a fourth profile in the wrong state -- and a profile in
 * the wrong state is invisible in play: a two handed weapon that does not take the second hand
 * still blocks with the off hand.</p>
 */
class HandRulesTest {

    @Test
    @DisplayName("every profile has hands, and none of them is missing")
    void everyProfileHasAPolicy() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertNotNull(HandRules.policyOf(profile),
                    "the profile " + profile.id() + " has no hands: it would be an accident waiting "
                            + "to happen");
        }
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(null),
                "and no profile at all is one hand, which is the answer that takes nothing away");
    }

    @Test
    @DisplayName("the three lists are the General's, and they are the ones written")
    void theListsAreTheOnesWritten() {
        // **El arco tambien, y por clase de item.** No tiene perfil porque no pelea, asi que su
        // politica vive al lado de la tabla y no adentro. (o_o)
        assertEquals(HandPolicy.TWO_HANDED, HandRules.BOW,
                "el arco ocupa las dos manos: la derecha tensa y la izquierda sostiene");
        // Two handed: the halberd and the arcabuz.
        assertEquals(HandPolicy.TWO_HANDED, HandRules.policyOf(WeaponProfile.HALBERD));
        assertEquals(HandPolicy.TWO_HANDED, HandRules.policyOf(WeaponProfile.ARCABUZ));
        // **La maza volvio a una mano**: ocupa la offhand y le apaga la carga de viento, que es
        // la sinergia con la que el juego base la diseno. (o_o)
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.MACE));

        // Dual: the sword, the sabre, the warhammer and the axe.
        assertEquals(HandPolicy.DUAL, HandRules.policyOf(WeaponProfile.SWORD));
        assertEquals(HandPolicy.DUAL, HandRules.policyOf(WeaponProfile.SABRE));
        assertEquals(HandPolicy.DUAL, HandRules.policyOf(WeaponProfile.WARHAMMER));
        assertEquals(HandPolicy.DUAL, HandRules.policyOf(WeaponProfile.AXE));

        // Everything else holds one hand.
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.DAGGER));
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.UNARMED));
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.NONE));
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.PICKAXE));
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.SHOVEL));
        assertEquals(HandPolicy.TWO_HANDED, HandRules.policyOf(WeaponProfile.HOE));
        assertEquals(HandPolicy.SINGLE, HandRules.policyOf(WeaponProfile.TRIDENT));
    }

    @Test
    @DisplayName("a two handed weapon takes the off hand away")
    void theTwoHandedOnesOccupy() {
        assertTrue(HandRules.offhandOccupied(HandPolicy.TWO_HANDED));
        assertFalse(HandRules.offhandOccupied(HandPolicy.DUAL),
                "a dual weapon LEAVES the off hand free: that is the whole difference");
        assertFalse(HandRules.offhandOccupied(HandPolicy.SINGLE));
        assertFalse(HandRules.offhandOccupied(null));
    }

    @Test
    @DisplayName("the off hand's block is disabled when the main hand is not blockable")
    void theOffhandBlockNeedsAMainHandThatVouches() {
        // An axe in the main hand and a shield in the off hand: the axe fights and cannot
        // cover, so it does not vouch for the shield's three points.
        assertFalse(HandRules.offhandMayBlock(HandPolicy.DUAL, true, false),
                "an axe in the main hand does not make the off hand's shield work");

        // A sword in the main hand and a shield in the off hand: the sword covers on its own,
        // so the two hands agree and the shield works.
        assertTrue(HandRules.offhandMayBlock(HandPolicy.DUAL, true, true),
                "a sword in the main hand can cover, so the shield in the off hand works");

        // An empty main hand: nothing is fighting, so the classic kit still covers.
        assertTrue(HandRules.offhandMayBlock(HandPolicy.SINGLE, false, false),
                "an empty main hand does not stand in the way of the shield");

        // A two handed weapon took the second hand: there is no second hand to cover with.
        assertFalse(HandRules.offhandMayBlock(HandPolicy.TWO_HANDED, true, true),
                "the halberd is holding the off hand");
    }

    @Test
    @DisplayName("two weapons are fought when both hands are dual")
    void theDuelNeedsTwoDualHands() {
        assertTrue(HandRules.dualMode(HandPolicy.DUAL, HandPolicy.DUAL));
        assertFalse(HandRules.dualMode(HandPolicy.DUAL, HandPolicy.SINGLE),
                "a sword and a shield is the ordinary kit, not a duel");
        assertFalse(HandRules.dualMode(HandPolicy.SINGLE, HandPolicy.DUAL),
                "and it does not work the other way around either");
        assertFalse(HandRules.dualMode(HandPolicy.TWO_HANDED, HandPolicy.DUAL),
                "a weapon that took the off hand cannot fight with it");
    }

    @Test
    @DisplayName("the duel slows both weapons down, and only the duel")
    void theDuelCostsSpeed() {
        assertEquals(1.0F, HandRules.speedFactor(HandPolicy.DUAL, HandPolicy.SINGLE), 1e-6F,
                "one weapon is one weapon: no penalty");
        assertEquals(HandRules.DUAL_SPEED_FACTOR,
                HandRules.speedFactor(HandPolicy.DUAL, HandPolicy.DUAL), 1e-6F,
                "two weapons are two weapons: both are slower");
        assertTrue(HandRules.DUAL_SPEED_FACTOR < 1.0F,
                "and the factor makes them slower: a duel is a cost, not a bonus");
    }

    @Test
    @DisplayName("the off hand attacks only if it is free and dual")
    void theOffhandAttackHasTwoGates() {
        assertTrue(HandRules.offhandCanAttack(HandPolicy.DUAL, HandPolicy.DUAL),
                "the duel: the off hand swings");
        assertFalse(HandRules.offhandCanAttack(HandPolicy.TWO_HANDED, HandPolicy.DUAL),
                "a two handed weapon is already using that hand");
        assertFalse(HandRules.offhandCanAttack(HandPolicy.DUAL, HandPolicy.SINGLE),
                "and a shield in the off hand is not a weapon that swings");
        assertFalse(HandRules.offhandCanAttack(HandPolicy.DUAL, null),
                "an empty off hand swings at nothing");
    }

    @Test
    @DisplayName("the off hand attacks only with a WEAPON, and never with a block")
    void theOffhandIsForWeaponsOnly() {
        // **La regla del General: "solo se da para ARMAS".** Un bloque, una antorcha o un
        // escudo en la offhand no atacan nunca, ni en el cliente ni en el server.
        assertTrue(HandRules.offhandIsWeapon(WeaponProfile.SWORD),
                "una espada en la offhand ataca");
        assertTrue(HandRules.offhandIsWeapon(WeaponProfile.SABRE));
        assertFalse(HandRules.offhandIsWeapon(WeaponProfile.NONE),
                "un bloque no es un arma");
        assertFalse(HandRules.offhandIsWeapon(WeaponProfile.PICKAXE),
                "el pico no pelea: eso es una decision del proyecto");
        assertFalse(HandRules.offhandIsWeapon(WeaponProfile.HALBERD),
                "la alabarda es de dos manos: ocupa la offhand, no la usa");
        assertFalse(HandRules.offhandIsWeapon(null),
                "una mano vacia no ataca");
    }

    @Test
    @DisplayName("a duel needs two armed dual hands")
    void theDuelNeedsTwoDualWeapons() {
        assertTrue(HandRules.isDuel(WeaponProfile.SWORD, WeaponProfile.SABRE),
                "espada y shotel es el duelo");
        assertFalse(HandRules.isDuel(WeaponProfile.SWORD, WeaponProfile.NONE),
                "espada y bloque no es un duelo: el bloque no pelea");
        assertFalse(HandRules.isDuel(WeaponProfile.HALBERD, WeaponProfile.SWORD),
                "una alabarda ocupa la offhand: no hay duelo");
    }

    @Test
    @DisplayName("placing blocks always wins, and the attack beats the interaction")
    void thePrioritiesAreInTheOrderTheGeneralAsked() {
        // **1. Poner bloques SIEMPRE es prioridad.** Aunque el ataque sea posible, el bloque se
        // coloca: el jugador que quiere colocar esta colocando.
        assertEquals(HandRules.PressOutcome.BLOCK_INTERACTION,
                HandRules.decide(true, true, true),
                "colocar gana contra todo");
        assertEquals(HandRules.PressOutcome.BLOCK_INTERACTION,
                HandRules.decide(true, false, true),
                "colocar gana tambien sin interaccion y con ataque posible");

        // **2. Atacar tiene prioridad sobre interactuar.** En plena pelea el boton es un
        // ataque, y el cofre no se abre.
        assertEquals(HandRules.PressOutcome.ATTACK,
                HandRules.decide(false, true, true),
                "el ataque le gana a la interaccion");
        assertEquals(HandRules.PressOutcome.ATTACK,
                HandRules.decide(false, false, true));

        // **3. Y lo demas es de vanilla.**
        assertEquals(HandRules.PressOutcome.ITEM_USE,
                HandRules.decide(false, true, false),
                "sin ataque posible, la interaccion es de vanilla");
        assertEquals(HandRules.PressOutcome.VANILLA,
                HandRules.decide(false, false, false));
    }

    @Test
    @DisplayName("the duel makes the swing slower, and the slower part is the tempo")
    void theDuelCostsTempo() {
        // The number that decides it is the tempo, and the tempo is a multiplier on the
        // speed: a factor below one makes the swing LONGER, not shorter.
        double swordSpeed = 1.6;
        int alone = com.cortes.combat.attack.AttackTiming.scaleFor(swordSpeed, 1.0F);
        int duel = com.cortes.combat.attack.AttackTiming.scaleFor(swordSpeed,
                HandRules.DUAL_SPEED_FACTOR);
        assertTrue(duel > alone,
                "the duel has to cost tempo: " + alone + " ticks alone and " + duel
                        + " ticks in a duel");
    }

    @Test
    @DisplayName("a weapon of two hands takes the off hand, and never goes into it")
    void twoHandsTakeTheOffHand() {
        // **La main se lleva las dos: la offhand no puede tener nada.**
        assertFalse(HandRules.offhandAccepts(HandPolicy.TWO_HANDED, HandPolicy.SINGLE),
                "una alabarda en la main y un escudo en la offhand es un estado que el juego "
                        + "tiene que negar: el escudo ahi no hace nada y el jugador no lo sabe");
        assertFalse(HandRules.offhandAccepts(HandPolicy.TWO_HANDED, HandPolicy.DUAL),
                "ni un segundo arma: la offhand esta ocupada por el astil");

        // **Y un arma de dos manos no va en la offhand: necesita las dos manos.**
        assertFalse(HandRules.offhandAccepts(HandPolicy.SINGLE, HandPolicy.TWO_HANDED),
                "una alabarda en la offhand es un arma a la que le falta la mitad");
        assertFalse(HandRules.offhandAccepts(HandPolicy.DUAL, HandPolicy.TWO_HANDED),
                "tampoco con un arma dual en la otra mano");

        // **Y lo demas entra.**
        assertTrue(HandRules.offhandAccepts(HandPolicy.SINGLE, HandPolicy.SINGLE),
                "una antorcha en la offhand no molesta: la regla es sobre el arma que pelea");
        assertTrue(HandRules.offhandAccepts(HandPolicy.DUAL, HandPolicy.DUAL),
                "y dos armas duales son el duelo, que es lo que la offhand es para");
    }

    @Test
    @DisplayName("the swap is judged on the state it would leave behind")
    void theSwapIsJudgedOnTheStateAfter() {
        // **Alabarda en la main y escudo en la offhand: el swap es ilegal**, porque dejaria la
        // alabarda en la offhand, que es un arma a la que le falta la mitad.
        assertFalse(HandRules.swapIsLegal(HandPolicy.TWO_HANDED, HandPolicy.SINGLE),
                "el swap de una alabarda con un escudo deja las dos mitades separadas");

        // **Y el caso normal: dos espadas se pueden intercambiar.**
        assertTrue(HandRules.swapIsLegal(HandPolicy.DUAL, HandPolicy.DUAL),
                "dos armas duales se cambian de mano sin problema");
        assertTrue(HandRules.swapIsLegal(HandPolicy.SINGLE, HandPolicy.SINGLE),
                "y dos cosas de una mano tambien");
        assertFalse(HandRules.swapIsLegal(HandPolicy.SINGLE, HandPolicy.TWO_HANDED),
                "pero un arma de dos manos no se puede mandar a la offhand ni por el swap");
    }

    @Test
    @DisplayName("the two handed question is asked through the rules")
    void twoHandedIsAskedThroughTheRules() {
        assertTrue(HandRules.isTwoHanded(WeaponProfile.HALBERD));
        assertTrue(HandRules.isTwoHanded(WeaponProfile.ARCABUZ));
        assertFalse(HandRules.isTwoHanded(WeaponProfile.MACE),
                "la maza de dos manos le saca la carga de viento de la offhand");
        assertFalse(HandRules.isTwoHanded(WeaponProfile.SWORD));
        assertFalse(HandRules.isTwoHanded(WeaponProfile.ROPERA));
        assertFalse(HandRules.isTwoHanded((WeaponProfile) null));
        assertTrue(HandRules.isTwoHanded(HandPolicy.TWO_HANDED));
        assertFalse(HandRules.isTwoHanded(HandPolicy.SINGLE));
        assertFalse(HandRules.isTwoHanded((HandPolicy) null));
    }

    @Test
    @DisplayName("the policy survives its own codec")
    void theCodecRoundTrips() {
        for (HandPolicy policy : HandPolicy.values()) {
            var encoded = HandPolicy.TYPE.encodeStart(
                    com.mojang.serialization.JsonOps.INSTANCE, policy);
            assertTrue(encoded.result().isPresent(),
                    "the policy " + policy.id() + " did not encode: "
                            + encoded.error().map(Object::toString).orElse("?"));
            var decoded = HandPolicy.TYPE.decode(com.mojang.serialization.JsonOps.INSTANCE,
                    encoded.result().get());
            assertTrue(decoded.result().isPresent(),
                    "the policy " + policy.id() + " did not come back: "
                            + decoded.error().map(Object::toString).orElse("?"));
            assertEquals(policy, decoded.result().get().getFirst(),
                    "and what came back is not the same policy");
        }
        // And an unknown id is a refusal, not a crash.
        var unknown = HandPolicy.TYPE.decode(com.mojang.serialization.JsonOps.INSTANCE,
                new com.google.gson.JsonPrimitive("una_que_no_existe"));
        assertFalse(unknown.result().isPresent(),
                "an unknown policy is a refusal: the caller falls back");
    }
    /**
     * <b>Un guante sin pareja es medio arma, y el precio es el tempo.</b>
     *
     * <p>El reporte del playtest: "cuando llevas un solo guante golpeas muy rapido". El arma es el
     * PAR -- el turno, el remate y los dos botones son del par -- y el guante solo se quedaba con
     * la velocidad de las dos manos. (o_o)</p>
     */
    @Test
    @DisplayName("un guante sin pareja pelea mucho mas lento que el par")
    void aLoneGloveIsSlower() {
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.GUANTES), 1e-6F,
                "el par no paga nada: es el arma completa");
        assertEquals(HandRules.LONE_GLOVE_FACTOR,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.UNARMED), 1e-6F,
                "un guante y una mano vacia es un guante suelto");
        assertEquals(HandRules.LONE_GLOVE_FACTOR,
                HandRules.loneGloveFactor(WeaponProfile.GUANTES, WeaponProfile.SWORD), 1e-6F,
                "un guante y una espada tampoco es el par");
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.SWORD, WeaponProfile.GUANTES), 1e-6F,
                "la espada no es un guante: la pregunta es del guante, no de la otra mano");
        assertEquals(1.0F,
                HandRules.loneGloveFactor(WeaponProfile.DAGGER, WeaponProfile.UNARMED), 1e-6F,
                "y una daga sola no paga el precio de un guante");
        assertTrue(HandRules.LONE_GLOVE_FACTOR < 1.0F,
                "por debajo de uno FRENA: multiplicar la velocidad y multiplicar los ticks es la "
                        + "trampa que la espada ya pago un round entero");
    }

    @ParameterizedTest
    @CsvSource({
            // count, offhandEmpty, splits
            "2, true,  true",   // el caso del General: media pareja en la main y la otra mano libre
            "1, true,  false",  // un solo guante ya cabe entero, no hay nada que partir
            "2, false, false",  // hay un escudo en la offhand: mover uno lo desplazaria
            "0, true,  false"   // mano vacia: no es un guante
    })
    @DisplayName("el F sobre un stack de 2 guantes con la offhand libre parte el stack")
    void gloveSwapOnlySplitsWithRoomForTheOtherOne(int count, boolean offhandEmpty,
                                                   boolean splits) {
        assertEquals(splits, HandRules.splitsGloveSwap(count, offhandEmpty),
                "count=" + count + " offhandEmpty=" + offhandEmpty
                        + ": partir el stack sin lugar es una perdida silenciosa, no comodidad");
    }
}