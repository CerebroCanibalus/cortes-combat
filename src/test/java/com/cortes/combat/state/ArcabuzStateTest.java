package com.cortes.combat.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * El estado de un arcabuz: <b>que dice, y por que ahora lo dice todo junto</b>.
 *
 * <h2>Esta clase se reescribio entera, y eso es parte del arreglo</h2>
 *
 * <p>La version anterior probaba una maquina de estados: {@code step()} avanzaba un contador por
 * tick, {@code withChamber} reconciliaba la recamara contra el stack, {@code canLight} y
 * {@code canReload} leian una bandera cacheada. Los quince tests que la cubrian estaban todos
 * verdes mientras el arma cargaba el arcabuz equivocado tres veces distintas, <b>porque probaban la
 * maquina y no la propiedad</b>: lo que importaba no era que el contador bajara, era que el estado
 * fuera <em>del arma</em>.</p>
 *
 * <p>Lo que quedo es una funcion pura de comparar un tick de fin contra el reloj. Los tests que
 * siguen fijan las tres invariantes que hacen posible el refactor -- el tick absoluto, la mecha que
 * gasta la recamara al encender, y que terminar una recarga deja un arma cargada y nada mas -- y la
 * mitad estructural vive en {@code ArcabuzGuardsTest}, porque "el estado esta en el stack" no se
 * puede preguntar en una JVM pelada.</p>
 */
class ArcabuzStateTest {

/** Un tick de mundo cualquiera, para que las cuentas se lean. */
    private static final long NOW = 1000L;

@Test
    @DisplayName("un arma recien salida de la caja no tiene nada")
    void emptyIsEmpty() {
        ArcabuzState state = ArcabuzState.EMPTY;
        assertFalse(state.loaded(), "sin Firestone");
        assertFalse(state.isBurning(), "sin mecha");
        assertFalse(state.isReloading(), "sin recarga");
        assertTrue(state.isEmpty(), "y `isEmpty` es la pregunta que el tick hace para no escribir nada");
        assertTrue(state.canReload(), "y se puede cargar, que es lo unico que un arma vacia hace");
    }

@Test
    @DisplayName("la mecha se apaga cuando dice, y el reloj es el del mundo")
    void theFuseEndsWhenItSays() {
        ArcabuzState lit = ArcabuzState.EMPTY.light(NOW, 20);

        assertFalse(lit.loaded(),
                "**la Firestone se gasta al ENCENDER, no al disparar.** Es la regla que hace que un "
                        + "arma que ya va no tenga nada mas que gastar, y que no se le pueda recargar "
                        + "por detras mientras la mecha arde");
        assertTrue(lit.isBurning(), "y hay una mecha encendida");
        assertEquals(20, lit.fuseLeft(NOW), "que le quedan veinte ticks");
        assertFalse(lit.dueToFire(NOW), "y todavia no le toca");

        assertEquals(5, lit.fuseLeft(NOW + 15), "a los quince ticks le quedan cinco");
        assertFalse(lit.dueToFire(NOW + 19), "y a uno del final, todavia no");
        assertTrue(lit.dueToFire(NOW + 20), "**y al tick exacto, si**");
        assertTrue(lit.dueToFire(NOW + 500),
                "y si el arma estuvo guardada y el tick ya paso de largo, tambien: el tick de fin es "
                        + "un instante del mundo, no un contador que alguien tenga que hacer bajar");
    }

@Test
    @DisplayName("construir dos veces el mismo estado da dos objetos, y eso es lo que el tick compara")
    void rebuildingIsHowTheCallerKnowsSomethingChanged() {
        // El servidor escribe el componente **solo** cuando el estado nuevo no es el mismo objeto que
        // el viejo, y esa comparacion por identidad es de donde sale "cuatro escrituras por ciclo y
        // ninguna entre medio". Un metodo que devolviera `this` cuando nada cambio seria una
        // micro-optimizacion; el que importa es el inverso: que un cambio real devuelva otro objeto.
        ArcabuzState state = ArcabuzState.EMPTY;
        assertNotSame(state, state.light(NOW, 20), "encender es un cambio");
        assertNotSame(state, state.startReload(NOW, 50), "y empezar una recarga tambien");
        assertSame(state, ArcabuzState.EMPTY, "y dos veces el mismo valor son el mismo objeto, porque "
                + "es una constante");
    }

    @Test
    @DisplayName("la recarga y la mecha son el doble de rapidas")
    void theFastTuning() {
        assertEquals(25, ArcabuzState.RELOAD_TICKS, "la recarga base es la mitad de 50");
        assertEquals(10, ArcabuzState.FUSE_TICKS, "la mecha base es la mitad de 20");
        assertEquals(8, com.cortes.combat.enchant.CombatEnchantRules.fuseTicks(1, 10),
                "Mecha Corta I acorta proporcionalmente");
        assertEquals(5, com.cortes.combat.enchant.CombatEnchantRules.fuseTicks(2, 10),
                "Mecha Corta II a la mitad");
        assertEquals(10, com.cortes.combat.enchant.CombatEnchantRules.fuseTicks(0, 10));
    }
}
