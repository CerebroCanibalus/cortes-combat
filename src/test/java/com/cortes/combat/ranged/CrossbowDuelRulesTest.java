package com.cortes.combat.ranged;

import com.cortes.combat.ranged.CrossbowDuelRules.Action;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * La tabla del boton derecho con ballestas, en JVM pelada.
 *
 * <p><b>El pedido:</b> "se puede recargar una detras de otra, la mainhand siempre lleva prioridad",
 * mas las dos reglas nuevas: recargar antes que disparar cuando solo una esta llena, y disparar
 * las dos juntas cuando las dos lo estan (una sola si se esta agachado). (o_o)</p>
 */
class CrossbowDuelRulesTest {

    /**
     * Columnas: ballesta y estado de la main, lo mismo de la off, agachado, y la accion.
     *
     * <p>Cada fila es una de las cinco reglas de {@link CrossbowDuelRules#decide}; las de en medio
     * son las que el playtest pidio y no existian. (o_o)</p>
     */
    @ParameterizedTest(name = "main[{0},{1},{2}] off[{3},{4},{5}] agachado={6} -> {7}")
    @CsvSource({
            // Las dos cargadas: salen las dos, salvo agachado.
            "true, true, true, true, true, true, false, FIRE_BOTH",
            "true, true, true, true, true, true, true, FIRE_MAIN",
            // Solo la off cargada: cargar la main gana al disparo de la off.
            "true, false, true, true, true, true, false, LOAD_MAIN",
            // Pero agachado se dispara la que tiene el perno.
            "true, false, true, true, true, true, true, FIRE_OFF",
            // Solo la main cargada: cargar la off gana al disparo de la main.
            "true, true, true, true, false, true, false, LOAD_OFF",
            // Agachado, la main cargada dispara sin esperar a la otra.
            "true, true, true, true, false, true, true, FIRE_MAIN",
            // La otra no puede cargarse: no hay nada que recargar, dispara la llena.
            "true, true, true, true, false, false, false, FIRE_MAIN",
            "true, false, false, true, true, true, false, FIRE_OFF",
            // Una sola ballesta: la de siempre.
            "true, true, false, false, false, false, false, FIRE_MAIN",
            "true, false, true, false, false, false, false, LOAD_MAIN",
            "false, false, false, true, false, true, false, LOAD_OFF",
            "false, false, false, true, true, true, false, FIRE_OFF",
            // Sin ballestas, o sin pernos, el boton es de vanilla.
            "false, false, false, false, false, false, false, NONE",
            "true, false, false, true, false, false, false, NONE",
    })
    @DisplayName("reload before shooting, both when both are loaded, one when sneaking")
    void theTable(boolean mainBow, boolean mainLoaded, boolean mainAmmo,
                  boolean offBow, boolean offLoaded, boolean offAmmo,
                  boolean sneaking, Action expected) {
        assertEquals(expected, CrossbowDuelRules.decide(
                mainBow, mainLoaded, mainAmmo, offBow, offLoaded, offAmmo, sneaking));
    }
}
