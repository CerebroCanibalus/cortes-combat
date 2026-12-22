package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El guantelete de tercera persona se lleva puesto, no agarrado.
 *
 * <p><b>Lo que atrapa.</b> El marco del item sostenido es de vanilla y empuja la pieza
 * {@code -0.625} delante de la palma: cualquier cosa dibujada ahi se lee como un objeto en el puño.
 * El guard pide las tres cosas juntas, porque con dos se vuelve al bug: el mixin redirigiendo la
 * llamada, los numeros del marco del BRAZO, y el {@code display} de tercera persona en identidad
 * -- si el JSON vuelve a empujar, el guante se separa de la mano otra vez aunque el mixin exista.
 * (o_o)</p>
 *
 * <p>Se mira el CODIGO sin comentarios: la prosa de estas clases nombra justo lo que el guard
 * prohibe. (mu)</p>
 */
class GloveWornWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("the gauntlet is redrawn in the arm's frame, in both legs")
    void theGauntletRidesTheArm() throws IOException {
        Path mixin = Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "GloveInHandLayerMixin.java");
        assertTrue(Files.isRegularFile(mixin), "falta el mixin del guante en la mano");
        String body = code(mixin.toString());
        // La forma exacta de la anotacion cambia (la prioridad 1500 es parte del arreglo de
        // convivencia con mods de viewmodel), lo que no cambia es el objetivo. (o_o)
        assertTrue(body.contains("@Mixin(ItemInHandLayer.class)")
                        || body.contains("@Mixin(value=ItemInHandLayer.class,priority="),
                "el mixin no apunta a la capa que dibuja el item en la mano");
        assertTrue(body.contains("renderArmWithItem"), "el punto de inyeccion no es el de la mano");
        // **No estatico**: Forge 1.20.1 trae Mixin 0.8.5 y ahi el handler de un @Redirect tiene
        // que coincidir en `static` con el metodo objetivo (renderArmWithItem es de instancia).
        // (o_o)
        assertTrue(body.contains("privatevoidcortescombat$wornInsteadOfHeld(")
                        && !body.contains("privatestaticvoidcortescombat$wornInsteadOfHeld("),
                "**el handler del guante no puede ser static**: en Mixin 0.8.5 (Forge 1.20.1)"
                        + " un @Redirect estatico a renderArmWithItem es InvalidInjectionException"
                        + " al arrancar el cliente");
        assertTrue(body.contains("instanceofGloveItem"),
                "el mixin no distingue al guantelete: reescribiria todas las armas");
        // Los tres numeros que definen el marco del brazo: el hombro, la mano y el giro del puno.
        assertTrue(body.contains("9.0F/16.0F"),
                "la pieza no se apoya en la mano: sigue flotando delante de la palma");
        assertTrue(body.contains("rotationDegrees(180.0F)"),
                "**el puno tiene que girar**: su extremo vive en -Y, sin el giro apunta al hombro");
        // **Y la mano izquierda da media vuelta sobre el eje del brazo.** El espejo de vanilla
        // niega `x`, `Ry` y `Rz`; este marco propio no tiene Y ni Z que negar, asi que sin el giro
        // las dos manos salian con el pulgar del MISMO lado (el bug del playtest). (o_o)
        assertTrue(body.contains("Axis.YP.rotationDegrees(180.0F)") && body.contains("if(leftHand)"),
                "la mano izquierda no se espeja: los dos guanteletes apuntan al mismo lado");
        // Las dos patas registran el mixin en el lado cliente.
        for (String leg : List.of("main", "v120")) {
            Path config = Path.of("src", leg, "resources", "cortescombat.mixins.json");
            String json = Files.readString(config, StandardCharsets.UTF_8);
            assertTrue(json.contains("\"GloveInHandLayerMixin\""),
                    leg + ": el mixin no esta registrado: el guante se sigue agarrando");
        }
    }

    @Test
    @DisplayName("third person is identity in the model and in the converter")
    void theThirdPersonFrameIsIdentity() throws IOException {
        // **Dos archivos y el generador.** Si el JSON queda en identidad pero el conversor sigue
        // emitiendo el empujon, la proxima regeneracion deshace el arreglo en silencio. (o_o)
        for (String name : List.of("guantes", "guantes_warden")) {
            Path model = Path.of("src", "main", "resources", "assets", "cortescombat", "models",
                    "weapon", name + ".json");
            String json = Files.readString(model, StandardCharsets.UTF_8);
            for (String hand : List.of("thirdperson_righthand", "thirdperson_lefthand")) {
                int at = json.indexOf("\"" + hand + "\"");
                assertTrue(at > 0, name + ": falta " + hand);
                String block = json.substring(at, Math.min(json.length(), at + 260));
                assertTrue(block.contains("\"translation\""),
                        name + ": " + hand + " no declara traslacion");
                String tail = block.substring(block.indexOf("\"translation\""));
                assertTrue(tail.replaceAll("\\s+", "").startsWith("\"translation\":[0.0,0.0,0.0]"),
                        name + ": " + hand + " empuja el guante fuera de la mano (tiene que ser "
                                + "identidad; el marco lo pone el mixin sobre el brazo)");
            }
        }
        String converter = Files.readString(Path.of("tools", "bbmodel-to-json.py"),
                StandardCharsets.UTF_8);
        assertTrue(converter.contains("\"thirdperson_righthand\": display_entry((0.0, 0.0, 0.0), "
                        + "(0.0, 0.0, 0.0), 1.0)"),
                "el conversor volvio a emitir la traslacion de tercera persona: regenerar rompe "
                        + "el guante puesto");
    }
}
