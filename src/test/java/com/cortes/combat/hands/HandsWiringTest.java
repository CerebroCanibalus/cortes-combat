package com.cortes.combat.hands;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Los guards de cableado de `com/cortes/combat/hands`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class HandsWiringTest {

private static final Path CLIENT = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client");

private static String code(String name) {
        Path file = CLIENT.resolve(name);
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start > 0, "the method " + signature + " is not there");
        int end = source.indexOf("\n    }", start);
        return end > start ? source.substring(start, end) : source.substring(start);
    }

private static final Path MAIN = Path.of("src", "main", "java");

private static final Path V120 = Path.of("src", "v120", "java");

private static final Path GUARD_STATS = MAIN.resolve(
            Path.of("com", "cortes", "combat", "guard", "GuardStats.java"));

private static final Path GUARD_HANDLER = MAIN.resolve(
            Path.of("com", "cortes", "combat", "guard", "GuardHandler.java"));

private static final Path V120_GUARD_HANDLER = V120.resolve(
            Path.of("com", "cortes", "combat", "guard", "GuardHandler.java"));

private static final Path COMMAND = MAIN.resolve(
            Path.of("com", "cortes", "combat", "command", "CortesCommand.java"));

private static final Path V120_COMMAND = V120.resolve(
            Path.of("com", "cortes", "combat", "command", "CortesCommand.java"));

private static final Path RULES = MAIN.resolve(
            Path.of("com", "cortes", "combat", "core", "weapon", "HandRules.java"));

private static final Path STATS = MAIN.resolve(
            Path.of("com", "cortes", "combat", "attack", "WeaponStats.java"));

@Test
    @DisplayName("the guard has no source and the guard does not go up")
    void theGuardNeedsSomethingToCoverWith() {
        for (Path file : new Path[]{GUARD_HANDLER, V120_GUARD_HANDLER}) {
            String handler = code_handPolicyWiring(file);
            // **La forma exacta, por la misma razon que arriba:** un `&& false` deja el
            // nombre en el archivo y la puerta abierta.
            assertTrue(handler.contains("if (raising && !bestFor(player).canGuard())"),
                    file + " lets the guard go up with nothing to cover with: the player is "
                            + "punished (he cannot attack) and gets nothing for it");
        }
    }

@Test
    @DisplayName("the server sends the ratio of whoever is charging")
    void theSyncSendsWhoseChargeItIs() {
        for (Path file : new Path[]{
                MAIN.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java")),
                V120.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java"))}) {
            String networking = code_handPolicyWiring(file);
            assertTrue(networking.contains("AttackCooldown.chargingHand(player)"),
                    file + " manda el ratio de la MAIN siempre: con el duelo, la barra de carga "
                            + "mostraria la carga de un golpe que no es el que se esta cargando");
            assertFalse(networking.contains("chargeRatio(player, stats.charge())"),
                    file + " manda el ratio de la main a ciegas: la barra unica tiene que mostrar "
                            + "la de quien este cargando");
        }
    }

@Test
    @DisplayName("the small bar asks the rules, and it draws the server's number")
    void theOffhandBarIsWired() {
        for (Path root : new Path[]{MAIN, V120}) {
            String layer = code_handPolicyWiring(root.resolve(
                    Path.of("com", "cortes", "combat", "client", "OffhandCooldownLayer.java")));
            assertTrue(layer.contains("HandRules.offhandIsWeapon("),
                    root + ": la barrita se dibuja sin preguntar si lo que hay en la offhand es un "
                            + "arma: un widget que dice 'que va a hacer tu boton' para un item que "
                            + "no tiene boton esta inventando un numero");
            assertTrue(layer.contains("ClientCombatState.offhandCooldownRatio()"),
                    root + ": la barrita no dibuja el numero del server, y una barra que el "
                            + "cliente predice sola puede mentir por un par de ticks con lag");
        }
    }

@Test
    @DisplayName("the player is told what the weapon does with its hands")
    void theCommandShowsThePolicy() {
        for (Path file : new Path[]{COMMAND, V120_COMMAND}) {
            assertTrue(code_handPolicyWiring(file).contains("HandRules.policyOf("),
                    file + " does not show the hand policy: the player finds out that the "
                            + "shield does nothing when it is too late to matter");
        }
    }

@Test
    @DisplayName("the off hand attacks only with a weapon, and the server says so")
    void theOffhandIsForWeaponsOnly() {
        // **La puerta del SERVER.** El cliente puede mentir; el server es el que cobra el
        // dano, asi que la pregunta "esto es un arma" tiene que estar de su lado tambien.
        for (Path file : new Path[]{
                MAIN.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java")),
                V120.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java"))}) {
            String networking = code_handPolicyWiring(file);
            // **La forma, no el nombre.** Un `&& false` deja la llamada en el archivo y la
            // puerta abierta: es la forma exacta en que un guard de nombre no protege nada.
            assertTrue(networking.contains(
                            "if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {"),
                    file + " resuelve el swing de la offhand sin preguntar si lo que hay ahi es un "
                            + "arma: un bloque en la offhand golpearia");
        }
    }

private static List<Path> javaFiles(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(path -> path.toString().endsWith(".java")).toList();
        } catch (IOException e) {
            throw new AssertionError("cannot walk " + root, e);
        }
    }

/** The file without line or block comments: what the assertions read is code_handPolicyWiring. */
    private static String code_handPolicyWiring(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }

private static final Path HANDS = MAIN.resolve(
            Path.of("com", "cortes", "combat", "hands", "Hands.java"));

private static final Path ENFORCEMENT = MAIN.resolve(
            Path.of("com", "cortes", "combat", "hands", "HandEnforcement.java"));

private static final Path SLOT_MIXIN = MAIN.resolve(
            Path.of("com", "cortes", "combat", "mixin", "OffhandSlotMixin.java"));

private static final Path MAIN_MIXINS = Path.of("src", "main", "resources",
            "cortescombat.mixins.json");

private static final Path V120_MIXINS = Path.of("src", "v120", "resources",
            "cortescombat.mixins.json");

@Test
    @DisplayName("the off hand slot refuses what does not fit in it")
    void theOffHandSlotRefuses() {
        String mixin = code_twoHandedWiring(SLOT_MIXIN);
        assertTrue(mixin.contains("\n        if (!Hands.offhandAccepts(player, stack)) {"),
                "el slot de la offhand no pregunta la regla: el jugador puede meter un escudo "
                        + "al lado de una alabarda, y ese escudo no hace nada");
        assertTrue(mixin.contains("\n            ci.setReturnValue(false);"),
                "y la pregunta no cancela: el slot acepta lo que no cabe");
        // **Y el mixin esta registrado en las dos patas**, que es lo que hace que el cliente
        // lo grissee y el server lo niegue. Un mixin registrado en una pata y no en la otra
        // compila en las dos y no hace nada en una.
        for (Path file : new Path[]{MAIN_MIXINS, V120_MIXINS}) {
            assertTrue(read(file).contains("\"OffhandSlotMixin\""),
                    file + " no registra el mixin del slot de la offhand");
            assertTrue(read(file).contains("\"SlotAccessor\""),
                    file + " no registra el accessor que lee el indice privado del slot");
        }
    }

/** The file without its comments: what the assertions read is code_twoHandedWiring. */
    private static String code_twoHandedWiring(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }

/** A file read as it is, comments and all: this one is JSON. */
    private static String read(Path file) {
        try {
            return java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("unreadable: " + file, e);
        }
    }
}
