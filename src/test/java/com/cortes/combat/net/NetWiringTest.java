package com.cortes.combat.net;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.cortes.combat.support.SourceCode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Los guards de cableado de `com/cortes/combat/net`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class NetWiringTest {

private static final Path STATS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "attack", "WeaponStats.java");

private static final Path TOOLTIP = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "CombatTooltipHandler.java");

private static final Path TASKS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "ClientTasks.java");

private static final Path CLEANUP = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "ClientWorldCleanup.java");

private static final Path MAIN_NET = Path.of("src", "main", "java", "com", "cortes", "combat",
            "net", "ModNetworking.java");

private static final Path V120_NET = Path.of("src", "v120", "java", "com", "cortes", "combat",
            "net", "ModNetworking.java");

private static final Path BRIDGE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "platform", "BalanceBridge.java");

@Test
    @DisplayName("both legs register the two messages")
    void bothLegsRegister() {
        for (Path file : new Path[]{MAIN_NET, V120_NET}) {
            String networking = code(file);
            assertTrue(networking.contains("BalanceRequestPayload"),
                    file + " no registra el pedido del cliente");
            assertTrue(networking.contains("BalancePayload"),
                    file + " no registra la respuesta del server");
        }
    }

/** The file without line or block comments: what the assertions read is code. */
    private static String code(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }

private static final Path MAIN_HANDLER = Path.of("src", "main", "java", "com", "cortes",
            "combat", "net", "HurtFeedback.java");

private static final Path V120_HANDLER = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "net", "HurtFeedback.java");

private static final Path CLASSIFIER = Path.of("src", "main", "java", "com", "cortes",
            "combat", "core", "CombatDamage.java");

private static final Path FEEDBACK = Path.of("src", "main", "java", "com", "cortes",
            "combat", "core", "CombatFeedback.java");

private static String code_hurtFeedbackWiring(Path path) {
        assertTrue(Files.isRegularFile(path), "falta " + path);
        return SourceCode.strip(path);
    }

@Test
    @DisplayName("the client no longer guesses from hurtTime")
    void theClientDoesNotGuess() {
        for (String leg : new String[]{"main", "v120"}) {
            Path tasks = Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ClientTasks.java");
            assertFalse(code_hurtFeedbackWiring(tasks).contains(".hurtTime"),
                    tasks + " sigue leyendo hurtTime: eso enciende la mira al caerse o ahogarse");
        }
        String feedback = code_hurtFeedbackWiring(FEEDBACK);
        assertTrue(feedback.indexOf("HURT(") > feedback.indexOf("GUARDED("),
                "HURT tiene que ir AL FINAL del enum: el ordinal viaja en el payload y un cliente "
                        + "viejo debe leerlo como HIT, no reordenar los demas");
    }

private static final Path MAIN = Path.of("src", "main", "java");

private static final Path V120 = Path.of("src", "v120", "java");

private static String read(Path path) {
        assertTrue(Files.isRegularFile(path), "missing: " + path);
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path, e);
        }
    }

/** El archivo sin sus comentarios: la pregunta se le hace al codigo, no a la prosa. */
    private static String code_serverSettingsWiring(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

private static String codeOf(Path root, String relative) {
        return code_serverSettingsWiring(read(root.resolve(Path.of(relative))));
    }

@Test
    @DisplayName("el server manda su config cuando el jugador entra")
    void theServerSendsOnJoin() {
        for (Path root : List.of(MAIN, V120)) {
            String ticker = codeOf(root, "com/cortes/combat/attack/CombatTicker.java");
            assertTrue(ticker.contains("ServerSettingsPayload"),
                    "**el server tiene que mandar la config al entrar.** Sin esto el cliente usa "
                            + "su propia copia del archivo y los dos lados cuentan cosas distintas");
            assertTrue(ticker.contains("ServerConfig.settings("),
                    "y lo que manda es la config DEL SERVER, no una reimplementacion");
        }
    }

@Test
    @DisplayName("los mensajes nuevos van al final de la lista del canal")
    void theNewMessagesAreAtTheEnd() {
        String networking = codeOf(V120, "com/cortes/combat/net/ModNetworking.java");

        int settings = networking.indexOf("messageBuilder(ServerSettingsPayload.class");
        int request = networking.indexOf("messageBuilder(BalanceRequestPayload.class");
        int balance = networking.indexOf("messageBuilder(BalancePayload.class");
        int offhand = networking.indexOf("messageBuilder(OffhandSwingPayload.class");
        int offhandState = networking.indexOf("messageBuilder(OffhandStatePayload.class");
        int offhandDuel = networking.indexOf("messageBuilder(OffhandCombatStatePayload.class");
        int warden = networking.indexOf("messageBuilder(WardenSonicPayload.class");
        int wardenState = networking.indexOf("messageBuilder(WardenSonicStatePayload.class");
        int wardenTell = networking.indexOf("messageBuilder(WardenTellPayload.class");
        int wardenInfest = networking.indexOf("messageBuilder(WardenInfestPayload.class");
        int wardenMusic = networking.indexOf("messageBuilder(WardenMusicPayload.class");
        int wardenMind = networking.indexOf("messageBuilder(WardenMindPayload.class");
        int wardenEmerge = networking.indexOf("messageBuilder(WardenEmergePayload.class");
        int entityAnim = networking.indexOf("messageBuilder(EntityAnimationPayload.class");
        int wardenAggro = networking.indexOf("messageBuilder(WardenAggroPayload.class");
        int stanceToggle = networking.indexOf("messageBuilder(StanceTogglePayload.class");
        int colimadorBeam = networking.indexOf("messageBuilder(ColimadorBeamPayload.class");
        int colimadorTrigger = networking.indexOf("messageBuilder(ColimadorTriggerPayload.class");
        int desfaseSync = networking.indexOf("messageBuilder(DesfaseSyncPayload.class");
        int wardenDebug = networking.indexOf("messageBuilder(WardenDebugPayload.class");
        int mealSettings = networking.indexOf("messageBuilder(MealSettingsPayload.class");
        int mealState = networking.indexOf("messageBuilder(MealStatePayload.class");
        int wardenMove = networking.indexOf("messageBuilder(WardenMovePayload.class");
        assertTrue(settings > 0, "el mensaje tiene que estar registrado en el canal");
        assertTrue(request > settings,
                "**el mensaje de la config no se puede mover.** Los ids se asignan por posicion, "
                        + "asi que uno nuevo en el medio desplaza los de atras y un cliente con "
                        + "un jar anterior leeria un mensaje con el nombre de otro");
        assertTrue(balance > request, "y el del balance va despues, no antes");
        assertTrue(offhand > balance, "y el del swing de la offhand, al final de todos");
        assertTrue(offhandState > offhand, "y el del estado de la offhand, despues");
        assertTrue(offhandDuel > offhandState,
                "y el del estado de la offhand de otro jugador (el duelo en tercera persona)");
        assertTrue(warden > offhandDuel,
                "y el de la intencion del golpe sonico, despues del duelo");
        assertTrue(wardenState > warden, "y el del estado del golpe sonico, despues");
        assertTrue(wardenTell > wardenState, "y el del aviso de ataque del Warden, despues");
        assertTrue(wardenInfest > wardenTell,
                "y el del tinte de los infestados, despues del aviso");
        assertTrue(wardenMusic > wardenInfest, "y el de la musica del Warden, despues del tinte");
        assertTrue(wardenMind > wardenMusic, "y el del control mental, despues de la musica");
        assertTrue(wardenEmerge > wardenMind, "y el de la salida de la tierra, despues del control");
        assertTrue(entityAnim > wardenEmerge, "y el de las animaciones por entidad, despues del control");
        assertTrue(wardenAggro > entityAnim,
                "y el del aggro del latido (el corazon del Warden en la fase 1), despues");
        assertTrue(stanceToggle > wardenAggro,
                "y el del cambio de stance, despues del aggro");
        assertTrue(colimadorBeam > stanceToggle,
                "y el haz del Colimador, despues del cambio de stance");
        assertTrue(colimadorTrigger > colimadorBeam,
                "y el gatillo del boton izquierdo del Colimador, despues del haz");
        assertTrue(desfaseSync > colimadorTrigger,
                "y el espejo del Desfase Astral, despues del gatillo");
        assertTrue(wardenDebug > desfaseSync,
                "y el debug visual del Warden, el ultimo que se agrego antes de la comida");
        assertTrue(mealSettings > wardenDebug,
                "y la config de comida, despues del debug del Warden");
        assertTrue(mealState > mealSettings,
                "y el estado de digestion, despues de la config de comida");
        assertTrue(wardenMove > mealState,
                "y el movimiento propio del jugador para el Warden, despues de la digestion");

        assertEquals(-1, networking.substring(wardenMove).replace(
                        "messageBuilder(WardenMovePayload.class", "").indexOf("messageBuilder("),
                "**y el ULTIMO tiene que ser el movimiento propio del jugador para el Warden.** Un id desconocido en un "
                        + "canal de Forge se loguea y se tira (verificado en el fuente de 47.4.28, "
                        + "IndexedMessageCodec#consume), asi que un cliente con un jar anterior no "
                        + "se desconecta -- pero solo si el id que le llega es el nuevo y no uno "
                        + "que el viejo ya usaba para otra cosa");
    }

@Test
    @DisplayName("el gemelo esta en la lista de archivos con cuerpo propio")
    void theTwinIsListedInTheBuild() {
        String build = read(Path.of("build.gradle"));
        assertTrue(build.contains("'com/cortes/combat/net/ServerSettingsPayload.java'"),
                "**el archivo compartido tiene que estar en `v120Replaces`.** Sin eso la pata de "
                        + "1.20.1 compila el cuerpo de 1.21.1 -- que no tiene CustomPacketPayload "
                        + "-- y el error apunta al archivo equivocado");
    }
}
