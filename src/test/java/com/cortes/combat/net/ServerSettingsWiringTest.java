package com.cortes.combat.net;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Que la config del server llegue al cliente, y que el cliente no lea la suya.
 *
 * <h2>Por que estos guards son textuales</h2>
 *
 * <p>Porque lo que se pregunta aqui es <b>donde esta escrito</b>, y nada en runtime puede
 * observar donde esta escrito: un lector queTodavia pregunta la config local produce el mismo
 * numero que un lector que pregunta la puerta, y el bug aparece solo cuando el admin cambia el
 * valor en el server. Lo unico que se puede cerrar es el camino.</p>
 *
 * <p><b>Y los archivos se leen sin comentarios.</b> Este proyecto ya pago tres veces el mismo
 * bug: un guard que busca una cadena en la prosa y encuentra su propia explicacion. El archivo
 * se lee pelado y la pregunta se le hace al codigo. (???)</p>
 */
class ServerSettingsWiringTest {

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
    private static String code(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static String codeOf(Path root, String relative) {
        return code(read(root.resolve(Path.of(relative))));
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
    @DisplayName("la puerta responde con lo que le mandaron, y con su copia local si no le mandaron nada")
    void theDoorHasOneRule() {
        String door = codeOf(MAIN, "com/cortes/combat/client/SyncedSettings.java");

        assertTrue(door.contains("settings != null ?"),
                "**la puerta tiene una regla y es una**: si tengo el valor del server, ese; si "
                        + "no, mi copia local");
        assertTrue(door.contains("ServerConfig.combatRework()")
                        && door.contains("ServerConfig.particles()")
                        && door.contains("ServerConfig.warhammerTuning()"),
                "y el fallback es la copia local del cliente, que es lo que el cliente hacia "
                        + "siempre: el cambio no rompe a nadie que entre antes de que llegue el "
                        + "mensaje");
    }

    @Test
    @DisplayName("ningun lector del cliente pregunta la config directamente")
    void noReaderAsksTheConfigDirectly() {
        List<String> offenders = new ArrayList<>();
        for (Path root : List.of(MAIN, V120)) {
            Path client = root.resolve(Path.of("com", "cortes", "combat", "client"));
            if (!Files.isDirectory(client)) {
                continue;
            }
            try (Stream<Path> files = Files.list(client)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String name = file.getFileName().toString();
                    // La puerta SI puede mirar la config: es su fallback.
                    if (name.equals("SyncedSettings.java")) {
                        continue;
                    }
                    if (code(read(file)).contains("ServerConfig.")) {
                        offenders.add(root.getFileName() + "/" + name);
                    }
                }
            } catch (IOException e) {
                throw new AssertionError("could not walk " + client, e);
            }
        }

        assertEquals(List.of(), offenders,
                "**un lector del cliente que pregunta la config local lee la copia del cliente, "
                        + "no la del server.** Estos tienen que preguntar la puerta: "
                        + offenders);
    }

    @Test
    @DisplayName("la puerta se limpia cuando se termina el mundo")
    void theDoorIsCleanedOnUnload() {
        String cleanup = codeOf(MAIN, "com/cortes/combat/client/ClientWorldCleanup.java");

        assertTrue(cleanup.contains("SyncedSettings.clear()"),
                "**sin esto la puerta sigue respondiendo con los numeros del ultimo server** en el "
                        + "inventario creativo, que no tiene server");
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
    @DisplayName("en 1.21.1 el payload se registra POR EL REGISTRAR OPCIONAL, no por el original")
    void theNewLegPayloadIsOptional() {
        String networking = codeOf(MAIN, "com/cortes/combat/net/ModNetworking.java");

        // **El metodo devuelve una COPIA**, no el mismo registrar: clona con la bandera puesta
        // y devuelve el clon (verificado en el fuente de NeoForge 21.1.250,
        // PayloadRegistrar#optional). Un `registrar.optional();` solo deja la copia en el aire,
        // y el payload queda OBLIGATORIO: el handshake de NeoForge cae la conexion de un cliente
        // con un jar anterior en vez de ignorarlo. Eso es exactamente el bug que el mensaje
        // queria evitar, y el codigo lo tenia.
        //
        // **Por que este guard no mira el texto "registrar.optional()"**: el guard anterior lo
        // hacia, y el codigo roto lo pasaba igual. Un guard que no puede fallar no protege
        // nada -- la misma leccion que el refmap residuo y que el guard que findsu su propia
        // explicacion.
        java.util.regex.Matcher clone = java.util.regex.Pattern
                .compile("(\\w+)\\s*=\\s*registrar\\.optional\\(\\)\\s*;")
                .matcher(networking);
        assertTrue(clone.find(),
                "**el registro tiene que pasar por el registrar que devuelve optional()**");

        String variable = clone.group(1);
        assertTrue(networking.contains(variable + ".playToClient(ServerSettingsPayload.TYPE"),
                "**y el payload tiene que registrarse por ESE clon.** `optional()` devuelve una "
                        + "copia (fuente de NeoForge 21.1.250, PayloadRegistrar#optional): "
                        + "registrar por el original deja el payload OBLIGATORIO, y un cliente "
                        + "con un jar anterior no lo tiene -- el handshake cae la conexion en "
                        + "vez de ignorarlo");
    }

    @Test
    @DisplayName("la pata de 1.20.1 no llama a optional(): ese metodo no existe en Forge")
    void theOldLegHasNoNeoForgeOnlyCall() {
        String networking = codeOf(V120, "com/cortes/combat/net/ModNetworking.java");

        assertTrue(!networking.contains(".optional("),
                "**Forge 1.20.1 no tiene `PayloadRegistrar#optional`**: su canal es un "
                        + "SimpleChannel, donde un id desconocido se loguea y se tira "
                        + "(verificado en el fuente de 47.4.28, IndexedMessageCodec#consume). "
                        + "Copiar la llamada de NeoForge aca no compila, y por eso la "
                        + "compatibilidad del cliente viejo en esta pata no depende de "
                        + "marcarla: no hay nada que marcar");
    }

    @Test
    @DisplayName("la pata de 1.20.1 tiene su propio cuerpo del mensaje")
    void theOldLegHasItsOwnBody() {
        Path twin = V120.resolve(Path.of("com", "cortes", "combat", "net",
                "ServerSettingsPayload.java"));
        assertTrue(Files.isRegularFile(twin),
                "**falta el gemelo de 1.20.1.** 1.20.1 no tiene CustomPacketPayload: el mensaje "
                        + "es un record con encode/decode a mano");

        String source = code(read(twin));
        assertTrue(source.contains("ServerSettings.encode(buf, settings)"),
                "y delega en la clase que tiene el orden de los campos, para que las dos patas no "
                        + "tengan dos opiniones");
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
