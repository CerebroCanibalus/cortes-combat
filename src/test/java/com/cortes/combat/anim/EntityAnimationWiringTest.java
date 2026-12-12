package com.cortes.combat.anim;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La libreria de animaciones por entidad: generica y cableada en las dos patas. (o_o)
 *
 * <p><b>Este archivo cuida dos cosas que se rompen en silencio.</b> Que la libreria no vuelva a
 * depender de un bicho concreto (el dia que lo haga deja de servir para otro proyecto) y que el
 * unico mixin de renderer siga siendo uno para todos los seres vivos, no uno por modelo. (o_o)</p>
 */
class EntityAnimationWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**la libreria no nombra al Warden y esta cableada como una sola pieza**")
    void theLibraryIsGenericAndWiredOnBothLegs() {
        String[] library = {
                "anim/EntityAnimations.java",
                "anim/EntityAnimationClient.java",
                "anim/EntityAnimationClips.java",
                "anim/EntityAnimationPayload.java",
                "mixin/EntityAnimationRendererMixin.java",
        };
        for (String file : library) {
            Path path = ROOT.resolve(file);
            assertTrue(Files.exists(path), "falta " + file + " en la libreria");
            String code = source(path);
            assertTrue(!code.contains("Warden") && !code.contains("warden"),
                    file + ": la libreria no puede depender de un bicho concreto");
        }

        String client = source(ROOT.resolve("anim/EntityAnimationClient.java"));
        assertTrue(client.contains("HierarchicalModel")
                        && client.contains("KeyframeAnimations.animate"),
                "el cliente no aplica clips a los modelos jerarquicos");
        String mixin = source(ROOT.resolve("mixin/EntityAnimationRendererMixin.java"));
        assertTrue(mixin.contains("LivingEntityRenderer")
                        && mixin.contains("EntityModel;setupAnim"),
                "el mixin generico no se engancha despues del setupAnim del renderer base");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("EntityAnimationRendererMixin"),
                    leg + ": el mixin generico no esta en la lista de cliente");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("EntityAnimationPayload") && net.contains("handleEntityAnimation"),
                    leg + ": el payload de la libreria no esta registrado o no tiene handler");
            assertTrue(Files.exists(Path.of("src", leg, "java", "com", "cortes", "combat", "anim",
                            "EntityAnimationPayload.java")),
                    leg + ": falta el gemelo del payload de la libreria");
        }

        String build = source(Path.of("build.gradle"));
        assertTrue(build.contains("com/cortes/combat/anim/EntityAnimationPayload.java"),
                "la pata 1.20.1 no excluye el payload compartido: el gemelo choca o falta");
    }
}
