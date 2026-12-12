package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El salto con garra y su animacion, cableados en las dos patas. (o_o)
 *
 * <p><b>Nada de esto falla con un error.</b> Si el salto no se engancha, el Warden vuelve a pegar
 * de pie; si el clip no llega a la libreria, no hay animacion; si el sprite no esta en la lista, el
 * corte azul se dibuja con el generico. Por eso cada pieza tiene su guard sobre el codigo. (o_o)</p>
 */
class WardenClawWiringTest {

    private static final Path ATTACKS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenAttacks.java");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**el salto, el clip y el corte azul estan cableados en las dos patas**")
    void theLeapAndTheAnimationAreWiredOnBothLegs() {
        String attacks = source(ATTACKS);

        assertTrue(attacks.contains("clawLeapStart(") && attacks.contains("clawLeapTick(")
                        && attacks.contains("tuning.clawLeapDamage()"),
                "la garra no despega, no vuela o no usa su dano de aterrizaje");
        assertTrue(attacks.contains("MobEffects.WEAKNESS"),
                "el garrazo no deja debilidad");
        assertTrue(attacks.contains("SlashSprite.CLAW_BLUE")
                        && attacks.contains("SlashParticles.sweep("),
                "el corte azul no se dibuja");
        assertTrue(attacks.contains("EntityAnimations.play(")
                        && attacks.contains("WardenAnimationIds.CLAW_LEAP"),
                "el aviso de la garra no manda su clip a la libreria de animaciones");

        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "textures", "particle", "claw_blue.png")),
                "falta el PNG del corte azul");
        String json = source(Path.of("src", "main", "resources", "assets", "cortescombat",
                "particles", "slash.json"));
        assertTrue(json.contains("claw_blue"),
                "el sprite azul no esta en la lista del atlas de particulas");
        String sprite = source(Path.of("src", "main", "java", "com", "cortes", "combat", "particle",
                "SlashSprite.java"));
        assertTrue(sprite.contains("\"claw_blue\""),
                "el sprite azul no esta en la lista de SlashSprite");

        Path animationsPath = Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "WardenAnimations.java");
        assertTrue(Files.exists(animationsPath), "falta la definicion de la garra");
        String animations = source(animationsPath);
        assertTrue(animations.contains("CLAW_LEAP")
                        && animations.contains("right_arm") && animations.contains("left_arm"),
                "la animacion de la garra no existe o no mueve una sola mano");
        assertTrue(animations.contains("EntityAnimationClips.register(")
                        && animations.contains("WardenAnimationIds.CLAW_LEAP"),
                "la definicion de la garra no se registra en la libreria");

        String client = source(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "CortesCombatClient.java"));
        assertTrue(client.contains("WardenAnimations.register()"),
                "el arranque del cliente no registra los clips del Warden");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("EntityAnimationRendererMixin"),
                    leg + ": el mixin generico de animaciones no esta en la lista de cliente");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("EntityAnimationPayload") && net.contains("handleEntityAnimation"),
                    leg + ": el payload de la libreria no esta registrado o no tiene handler");
            String server = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(server.contains("\"wardenClawLeapDamage\""),
                    leg + ": falta la clave del dano del garrazo");
            assertTrue(Files.exists(Path.of("src", leg, "java", "com", "cortes", "combat", "anim",
                            "EntityAnimationPayload.java")),
                    leg + ": falta el gemelo del payload de la libreria");
        }
    }
}
