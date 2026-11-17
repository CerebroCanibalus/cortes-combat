package com.cortes.combat.net;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The balance has to travel from the server to the client, and the three doors of that trip
 * are asserted here.
 *
 * <p><b>Why these are guards of source and not of behaviour.</b> The trip needs a game: a
 * server, a client, a config with the balance changed and a tooltip to read. What a bare-JVM
 * test <em>can</em> assert is the shape of the wiring, and that is exactly what breaks
 * silently: a tooltip that keeps reading the client's own file is a tooltip that is one
 * number off, with nothing in the log to say so.</p>
 */
class BalanceSyncWiringTest {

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
    @DisplayName("the numbers the server sent win over the client's own files")
    void theServerWins() {
        String stats = code(STATS);
        assertTrue(stats.contains("BalanceBridge.synced("),
                "**WeaponStats no pregunta al server**: el cliente leeria su propia config y el "
                        + "tooltip mostraria un numero que el server no aplica");
        int of = stats.indexOf("public static WeaponStats of(");
        int synced = stats.indexOf("BalanceBridge.synced(");
        assertTrue(synced > of, "la pregunta va dentro de of(), no en otro metodo");
    }

    @Test
    @DisplayName("the server never takes the balance from the client")
    void theServerDoesNotAsk() {
        String bridge = code(BRIDGE);
        assertTrue(bridge.contains("FMLEnvironment.dist != Dist.CLIENT"),
                "**el server no puede tomar el balance de la red**: el cliente le diria cuanto "
                        + "dano hace su arma");
    }

    @Test
    @DisplayName("the client asks, and asks only once per item")
    void theClientAsks() {
        assertTrue(code(TOOLTIP).contains("BalanceAsk.ask("),
                "el tooltip tiene que preguntar: es el numero que el jugador lee");
        assertTrue(code(TASKS).contains("BalanceAsk.ask("),
                "y el HUD lee el arma de la mano en cada frame: tambien tiene que preguntar");
        assertTrue(code(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                        "BalanceAsk.java")).contains("isPending"),
                "sin el estado de pendientes, el evento del tooltip mandaria un paquete por frame");
    }

    @Test
    @DisplayName("the server answers only for what the player can see")
    void theServerChecks() {
        String answers = code(Path.of("src", "main", "java", "com", "cortes", "combat", "net",
                "BalanceAnswers.java"));
        assertTrue(answers.contains("getMainHandItem()"),
                "el server tiene que comprobar que el item es del jugador");
        assertTrue(answers.contains("getInventory()"),
                "y que esta en su inventario: sin esto, el mensaje pregunta por todo el registro");
    }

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

    @Test
    @DisplayName("the numbers of the last world do not survive")
    void theCacheIsCleaned() {
        assertTrue(code(CLEANUP).contains("SyncedBalance.clear()"),
                "**sin esto, el inventario creativo -- que no tiene server -- muestra el "
                        + "balance del ultimo server en el que estuvimos**");
    }

    @Test
    @DisplayName("no comment was taken for code")
    void theGuardsReadCode() throws IOException {
        String stripped = code(STATS);
        assertFalse(stripped.contains("/**"), "el strip dejo javadoc adentro");
        assertFalse(stripped.contains("// "), "el strip dejo comentarios de linea adentro");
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
}
