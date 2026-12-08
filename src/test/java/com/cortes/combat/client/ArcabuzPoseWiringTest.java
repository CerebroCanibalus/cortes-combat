package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La pose cargada del arcabuz cuando el arma <b>vuelve a la mano</b>.
 *
 * <h2>El bug que escribe este guard</h2>
 *
 * <p>"Cargo el arcabuz, lo dejo cargado, agarro otro item y vuelvo: se muestra en posicion de
 * descargado." El contador de la recamara ({@code loaded}) se limpiaba al cambiar de item y
 * ningun paquete lo reponia: la pose se quedaba en descargada hasta la recarga siguiente. La
 * fuente correcta es el pestillo que se recalcula del stack cada tick, que es el mismo que ya
 * usaba el modelo. (o_o)</p>
 */
class ArcabuzPoseWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("a loaded gun keeps its pose when it comes back to the hand")
    void theLoadedPoseReadsTheStack() {
        String fuse = code("src/main/java/com/cortes/combat/client/ArcabuzFuseState.java");
        int method = fuse.indexOf("publicstaticbooleanisLoaded()");
        assertTrue(method >= 0, "el cliente perdio isLoaded()");
        String body = fuse.substring(method, Math.min(fuse.length(), method + 80));
        assertFalse(body.contains("returnloaded;"),
                "isLoaded() volvio al contador del paquete: cambiar de item borra la pose cargada");
        assertTrue(body.contains("returnchamberLatched;"),
                "isLoaded() no lee el pestillo del stack: la pose cargada no vuelve al reequipar");
        assertTrue(fuse.contains("latchChamber()"),
                "nadie recalcula el pestillo desde el stack");
        String item = code("src/main/java/com/cortes/combat/client/ItemViewModel.java");
        assertTrue(item.contains(
                        "MOTION.observeLoaded(com.cortes.combat.client.ArcabuzFuseState.isLoaded())"),
                "el viewmodel no lee la pose del pestillo: la animacion queda en descargado");
    }

    @Test
    @DisplayName("the model predicate and the viewmodel ask the same latch")
    void theModelAndThePoseAgree() {
        String props = code("src/main/java/com/cortes/combat/client/ArcabuzModelProperties.java");
        assertTrue(props.contains("ArcabuzFuseState.chamberVisible()"),
                "el modelo dejo de pintar el flintlock abajo desde el pestillo");
        String fuse = code("src/main/java/com/cortes/combat/client/ArcabuzFuseState.java");
        assertTrue(fuse.contains("chamberLatched=(st!=null&&st.loaded())||fuseTicks>0"),
                "el pestillo no sale del stack (y de la mecha viva): el modelo volvio a adivinar");
    }
}
