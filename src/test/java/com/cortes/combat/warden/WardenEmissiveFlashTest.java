package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El brillo del Warden no se apaga con el golpe. (o_o)
 *
 * <p><b>El bug se vio en el playtest como un shader roto.</b> Las capas emisivas piden el overlay de
 * dano y lo meten en sus vertices; nuestro flash es un frame negro de tres ticks y un rojo fuerte
 * despues, asi que al recibir un golpe el brillo de sculk <em>desaparecia</em> -- justo cuando el
 * jugador lo estaba mirando. El cuerpo tiene que flashar; el material que brilla, no.</p>
 *
 * <p><b>Y este guard tiene que mirar las dos cosas que fallan en silencio:</b> que el mixin este en
 * el config del cliente de cada pata (un mixin escrito y no listado no se aplica nunca, sin error) y
 * que el redirect devuelva {@code NO_OVERLAY} en vez de llamar al metodo original con los mismos
 * argumentos (eso seria el bug otra vez, con una clase nueva). (o_o)</p>
 */
class WardenEmissiveFlashTest {

    private static final Path MIXIN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "mixin", "WardenEmissiveLayerMixin.java");

    @Test
    @DisplayName("**el mixin del brillo esta en el cliente de las dos patas**")
    void theEmissiveMixinIsRegisteredOnBothLegs() throws Exception {
        for (String config : new String[] {
                Path.of("src", "main", "resources", "cortescombat.mixins.json").toString(),
                Path.of("src", "v120", "resources", "cortescombat.mixins.json").toString() }) {
            String json = Files.readString(Path.of(config));
            int client = json.indexOf("\"client\"");
            assertTrue(client >= 0, config + ": no hay bloque de cliente");
            assertTrue(json.substring(client).contains("\"WardenEmissiveLayerMixin\""),
                    config + ": el mixin del brillo no esta listado y no se aplica nunca");
        }
    }

    @Test
    @DisplayName("**el brillo se tine y no se apaga**: usa las filas tenues y el neutro solo sin golpe")
    void theGlowTintsWithTheFlash() {
        String source = SourceCode.strip(MIXIN);

        assertTrue(source.contains("@Redirect"), "la llamada se resuelve con un redirect de una linea");
        assertTrue(source.contains("WardenEmissiveLayer"),
                "el target dejo de ser la capa emisiva del Warden");
        // La firma del objetivo: si cambia, el injector falla al arrancar en vez de callarse. (o_o)
        assertTrue(source.contains("getOverlayCoords(Lnet/minecraft/world/entity/LivingEntity;F)I"),
                "el redirect no apunta a la llamada real de vanilla");
        // **El tinte.** La fila sale de la paleta pura y el mixin la empaqueta. (o_o)
        assertTrue(source.contains("DamageFlash.emissiveRow(entity.hurtTime)"),
                "el brillo no pregunta que fila le toca: volvio a ser sordo o a apagarse");
        assertTrue(source.contains("OverlayTexture.pack(0, row)"),
                "la fila tenue no se empaqueta: el mixin no pinta nada");
        assertTrue(source.contains("row < 0 ? OverlayTexture.NO_OVERLAY"),
                "sin golpe el brillo tiene que quedar intacto");
        assertFalse(source.contains("return LivingEntityRenderer.getOverlayCoords"),
                "el handler devuelve el overlay original: es el bug con una clase nueva");
    }
}
