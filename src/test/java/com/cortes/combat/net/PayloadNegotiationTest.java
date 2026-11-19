package com.cortes.combat.net;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The channels that the handshake can refuse.
 *
 * <h2>Por que estos guards son textuales</h2>
 *
 * <p>Porque lo que se pregunta aqui es <b>como esta registrado cada payload</b>, y nada en
 * runtime lo puede observar: un payload obligatorio y uno opcional se ven igual hasta que un
 * cliente con un jar anterior se acerca, y en ese momento lo que se ve es una pantalla de
 * mismatch y una conexion muerta. Lo unico que se puede cerrar antes es el camino.</p>
 *
 * <p><b>Y los archivos se leen sin comentarios</b> (helper SourceCode), porque un guard que
 * busca un nombre en la prosa encuentra su propia explicacion: este proyecto ya pago esa
 * tres veces.</p>
 *
 * <h2>La regla</h2>
 *
 * <p><b>Todo payload NUEVO es opcional, en las DOS direcciones.</b> Un componente no opcional
 * que falta en el otro lado da success=false en la negociacion (verificado en el fuente de
 * NeoForge 21.1.250, NetworkComponentNegotiator#negotiate) y el cliente ve la pantalla de
 * mismatch. Y "opcional" tampoco es una locomora: el que manda tiene que <b>preguntar el
 * canal</b> antes de enviar, porque NeoForge lanza UnsupportedOperationException al mandar
 * por un canal que no esta negociado (fuente de 21.1.250, checkPacket).</p>
 */
class PayloadNegotiationTest {

    private static final Path MAIN = Path.of("src", "main", "java");
    private static final Path V120 = Path.of("src", "v120", "java");

    /**
     * Los payloads que ya estan en la rama de releases (main): los dos lados los tienen, asi
     * que pueden seguir siendo obligatorios. Un payload NUEVO nunca puede estar en esta lista.
     *
     * <p>Verificado con {@code git ls-tree -r main -- src/main/java/com/cortes/combat/net/}:
     * los que faltan aca son los que nacieron en dev (Balance*, Offhand*), y esos son
     * justamente los que tienen que ser opcionales.</p>
     */
    private static final Set<String> LEGACY_REQUIRED = Set.of(
            "SwingPayload", "GuardInputPayload", "SpecialPayload", "SpecialHeldPayload",
            "CombatStatePayload", "DebugTogglePayload", "CombatFeedbackPayload",
            "ParryStatePayload", "ArcabuzFusePayload", "CameraShakePayload",
            "PlayerCombatStatePayload", "CombatEventPayload", "ArcabuzShotPayload",
            "DelayedSoundPayload", "ServerSettingsPayload");

    private static String code(Path root, String relative) {
        Path file = root.resolve(Path.of(relative));
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

    @Test
    @DisplayName("en 1.21.1 todo payload nuevo va por un clon de optional()")
    void everyNewPayloadIsOptional() {
        String networking = code(MAIN, "com/cortes/combat/net/ModNetworking.java");

        Set<String> optionalVars = new LinkedHashSet<>();
        Matcher clones = Pattern.compile("(\\w+)\\s*=\\s*registrar\\.optional\\(\\)\\s*;").matcher(networking);
        while (clones.find()) {
            optionalVars.add(clones.group(1));
        }
        assertTrue(!optionalVars.isEmpty(),
                "**tiene que haber al menos un clon de optional()**: el metodo devuelve una COPIA "
                        + "del registrar (fuente de NeoForge 21.1.250, PayloadRegistrar#optional)");

        List<String> offenders = new ArrayList<>();
        Matcher registrations = Pattern
                .compile("(\\w+)\\.playTo(?:Client|Server)\\((\\w+)\\.TYPE").matcher(networking);
        while (registrations.find()) {
            String receiver = registrations.group(1);
            String payload = registrations.group(2);
            if (optionalVars.contains(receiver)) {
                continue;
            }
            if (LEGACY_REQUIRED.contains(payload)) {
                continue;
            }
            offenders.add(payload + " (por " + receiver + ")");
        }

        assertEquals(List.of(), offenders,
                "**un payload obligatorio que el otro lado no tiene tumba la conexion.** El "
                        + "handshake de NeoForge exige los canales no opcionales (fuente de "
                        + "21.1.250, NetworkComponentNegotiator#negotiate) y el cliente ve la "
                        + "pantalla de mismatch. Estos payloads se tienen que registrar por un "
                        + "clon de optional(): " + offenders);
    }

    @Test
    @DisplayName("el pedido del balance (cliente a server) es opcional")
    void theBalanceRequestIsOptional() {
        String networking = code(MAIN, "com/cortes/combat/net/ModNetworking.java");

        assertTrue(!networking.contains("registrar.playToServer(BalanceRequestPayload.TYPE"),
                "**el pedido del balance NO puede ir por el registrar original.** Era el unico "
                        + "playToServer no opcional, y por eso un cliente con un jar anterior se "
                        + "caia con la pantalla de mismatch del canal balance_request");

        Matcher clones = Pattern
                .compile("(\\w+)\\s*=\\s*registrar\\.optional\\(\\)\\s*;").matcher(networking);
        boolean found = false;
        while (clones.find()) {
            if (networking.contains(clones.group(1)
                    + ".playToServer(BalanceRequestPayload.TYPE")) {
                found = true;
            }
        }
        assertTrue(found,
                "**y tiene que ir por un clon de optional()**, no por el registrar original");
    }

    @Test
    @DisplayName("el cliente pregunta el canal antes de mandar el pedido")
    void theClientAsksTheChannelBeforeSending() {
        String ask = code(MAIN, "com/cortes/combat/client/BalanceAsk.java");

        int check = ask.indexOf("hasChannel(");
        int pending = ask.indexOf("markPending(");
        int send = ask.indexOf("sendToServer(");
        assertTrue(check > 0, "**el pedido tiene que preguntar si el otro lado tiene el canal**");
        assertTrue(pending > check,
                "**y el item no se marca pendiente hasta despues de la pregunta**: si el server "
                        + "no tiene el canal, la respuesta no va a llegar nunca y el item se "
                        + "quedaria esperando para siempre");
        assertTrue(send > check,
                "**y no se manda antes de preguntar**: NeoForge lanza "
                        + "UnsupportedOperationException al enviar por un canal que no esta "
                        + "negociado (fuente de 21.1.250, checkPacket)");
    }

    @Test
    @DisplayName("la pregunta del canal existe en las dos patas")
    void bothLegsHaveTheQuestion() {
        String modern = code(MAIN, "com/cortes/combat/platform/CombatPackets.java");
        assertTrue(modern.contains("hasChannel"),
                "**1.21.1 tiene que preguntar**: ahi el envio se revisa contra los canales "
                        + "negociados y sin la pregunta el cliente revienta al pedir el tooltip");
        assertTrue(modern.contains(".hasChannel(msg)") || modern.contains("hasChannel(msg)"),
                "**y la pregunta tiene que ser la del listener** (ICommonPacketListener"
                        + "#hasChannel), no una copia local");

        String old = code(V120, "com/cortes/combat/platform/CombatPackets.java");
        assertTrue(old.contains("hasChannel"),
                "**1.20.1 tambien tiene que tener el metodo**, porque el codigo compartido lo "
                        + "llama: ahi la respuesta es si (Forge tira el id desconocido y no "
                        + "desconecta a nadie), pero el metodo tiene que existir para que las dos "
                        + "patas compilen el mismo codigo compartido");
    }
}
