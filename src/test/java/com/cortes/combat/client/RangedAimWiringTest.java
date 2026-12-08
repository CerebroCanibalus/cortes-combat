package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La cadena de "apuntar con un arma a distancia esconde la mira", en las dos patas.
 *
 * <p><b>Se mira el CODIGO sin comentarios</b>: los javadocs nombran las clases que este guard
 * busca, y un guard que lee prosa se muerde su propia explicacion. (⌒‿⌒)</p>
 */
class RangedAimWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("both legs hide the crosshair while aiming, ours and vanilla's")
    void bothLegsHideTheCrosshair() {
        for (String leg : List.of("main", "v120")) {
            String layer = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CombatCrosshairLayer.java");
            assertTrue(layer.contains("RangedAim.hidesCrosshair()"),
                    leg + ": la capa de la mira no pregunta si hay un arma a distancia apuntando");

            String tasks = code("src/" + leg + "/java/com/cortes/combat/client/ClientTasks.java");
            assertTrue(tasks.contains("RangedAim.tick("),
                    leg + ": nadie actualiza el estado de apuntado, el cache queda en NONE");
        }
        // **La vanilla tambien se apaga.** En 1.21.1 lo decide el wrapper de la capa; en 1.20.1,
        // la cancelacion del evento. Sin esto, con `combatCrosshair` apagado la mira sigue ahi.
        String main = code("src/main/java/com/cortes/combat/client/CortesCombatClient.java");
        assertTrue(main.contains("wrapLayer(VanillaGuiLayers.CROSSHAIR"),
                "la 1.21.1 perdio el wrapper de la mira");
        assertTrue(main.contains("RangedAim.hidesCrosshair()"),
                "la 1.21.1 apaga la nuestra pero deja la vanilla cuando el toggle esta apagado");

        String v120 = code("src/v120/java/com/cortes/combat/client/CortesCombatClient.java");
        int cancel = v120.indexOf("hideVanillaCrosshair");
        assertTrue(cancel >= 0, "la 1.20.1 perdio la cancelacion de la vanilla");
        assertTrue(v120.substring(cancel).contains("RangedAim.hidesCrosshair()"),
                "la 1.20.1 cancela la vanilla solo por el toggle: apuntando queda la mira vanilla");
    }

    @Test
    @DisplayName("the client reads the three facts and the table decides")
    void theClientReadsTheThreeFacts() {
        String client = code("src/main/java/com/cortes/combat/client/RangedAim.java");
        assertTrue(client.contains("RangedState.classify("),
                "el cliente no usa la tabla pura: la regla quedo duplicada");
        assertTrue(client.contains("isUsingItem()"), "no detecta el arco tensandose");
        assertTrue(client.contains("CrossbowItem.isCharged("), "no detecta la ballesta cargada");
        assertTrue(client.contains("ArcabuzFuseState.chamberVisible()"),
                "no detecta el arcabuz listo");
        assertTrue(client.contains("HUD_HIDE_CROSSHAIR_WHEN_AIMING"), "no consulta el toggle");
        assertTrue(Files.exists(Path.of("src", "test", "java", "com", "cortes", "combat",
                        "ranged", "RangedStateTest.java")),
                "la tabla pura no tiene su test");
    }

    @Test
    @DisplayName("the state is cleared when the world unloads")
    void theStateIsCleared() {
        String cleanup = code("src/main/java/com/cortes/combat/client/ClientWorldCleanup.java");
        assertTrue(cleanup.contains("RangedAim.reset()"),
                "un cambio de mundo con la ballesta cargada deja la mira escondida para siempre");
    }
}
