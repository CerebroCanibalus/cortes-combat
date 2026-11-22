package com.cortes.combat.net;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El dano del HUD lo clasifica el SERVIDOR, y la caida y el ahogamiento no cuentan.
 *
 * <p><b>Por que un guard de fuente:</b> el sintoma ("se enciende al caerme") solo aparece cuando
 * el jugador se cae, y un test de runtime con un DamageSource exige Minecraft en el classpath de
 * test, que este proyecto no tiene. Lo que se puede cerrar aca es el cable: quien decide, que
 * manda y que el cliente ya no adivina por `hurtTime`. (o_O)</p>
 */
class HurtFeedbackWiringTest {

    private static final Path MAIN_HANDLER = Path.of("src", "main", "java", "com", "cortes",
            "combat", "net", "HurtFeedback.java");
    private static final Path V120_HANDLER = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "net", "HurtFeedback.java");
    private static final Path CLASSIFIER = Path.of("src", "main", "java", "com", "cortes",
            "combat", "core", "CombatDamage.java");
    private static final Path FEEDBACK = Path.of("src", "main", "java", "com", "cortes",
            "combat", "core", "CombatFeedback.java");

    private static String code(Path path) {
        assertTrue(Files.isRegularFile(path), "falta " + path);
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("both legs classify the damage on the server before telling the client")
    void bothLegsClassifyOnTheServer() {
        for (Path handler : new Path[]{MAIN_HANDLER, V120_HANDLER}) {
            String source = code(handler);
            assertTrue(source.contains("CombatDamage.isCombat("),
                    handler + " no clasifica el dano: cualquier caida encenderia la mira");
            assertTrue(source.contains("CombatFeedback.HURT"),
                    handler + " no manda la senal de golpe recibido");
            assertTrue(source.contains("ServerPlayer"),
                    handler + " no esta en el servidor, que es el unico lugar con DamageSource");
        }
        String classifier = code(CLASSIFIER);
        assertTrue(classifier.contains("DamageTypes.FALL"), "la caida no esta excluida");
        assertTrue(classifier.contains("DamageTypes.DROWN"), "el ahogamiento no esta excluido");
        assertTrue(classifier.contains("return !environmental(source)"),
                "tiene que ser deny-list: un ataque nuevo de otro mod cuenta por defecto");
    }

    @Test
    @DisplayName("the client no longer guesses from hurtTime")
    void theClientDoesNotGuess() {
        for (String leg : new String[]{"main", "v120"}) {
            Path tasks = Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java");
            assertFalse(code(tasks).contains(".hurtTime"),
                    tasks + " sigue leyendo hurtTime: eso enciende la mira al caerse o ahogarse");
        }
        String feedback = code(FEEDBACK);
        assertTrue(feedback.indexOf("HURT(") > feedback.indexOf("GUARDED("),
                "HURT tiene que ir AL FINAL del enum: el ordinal viaja en el payload y un cliente "
                        + "viejo debe leerlo como HIT, no reordenar los demas");
    }
}
