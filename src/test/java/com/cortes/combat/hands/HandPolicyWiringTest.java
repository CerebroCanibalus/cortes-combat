package com.cortes.combat.hands;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hand policy is wired into the places that have to obey it.
 *
 * <p><b>Why these are guards of source and not of behaviour.</b> The rules themselves are
 * pure and are asserted by {@code HandRulesTest}. What a bare JVM cannot assert is that the
 * game asks those rules: the guard has to consult the table before it lets the off hand
 * block, and the raise has to be refused when there is nothing to cover with. Both of those
 * are one line of wiring, and both of them fail <em>silently</em> -- a shield that does not
 * cover looks exactly like a shield that is on cooldown.</p>
 *
 * <p><b>The comments do not count.</b> The source is read without them, because a guard that
 * reads prose finds its own explanation: this project has paid that three times.</p>
 */
class HandPolicyWiringTest {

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
    @DisplayName("the guard asks the rules before it lets the off hand block")
    void theGuardAsksTheRules() {
        String stats = code(GUARD_STATS);
        // **La forma, no la presencia.** Un `if (false && ...)` o un `if (algo && ...)`
        // dejan el nombre de la regla en el archivo y no la consultan: el guard que
        // buscaba el nombre solo pasaria. La forma exacta es la que decide.
        assertTrue(stats.contains("if (!offhandMayBlock(main))"),
                "**the guard does not ask the hand rules**: the off hand's shield would block "
                        + "even while the main hand swings an axe, which is the free block the "
                        + "unified guard was built to prevent");
        int best = stats.indexOf("public static Resolved best(");
        int ask = stats.indexOf("HandRules.offhandMayBlock(");
        assertTrue(ask > best,
                "the question belongs inside best(), which is the one door of the guard source");
    }

    @Test
    @DisplayName("the guard has no source and the guard does not go up")
    void theGuardNeedsSomethingToCoverWith() {
        for (Path file : new Path[]{GUARD_HANDLER, V120_GUARD_HANDLER}) {
            String handler = code(file);
            // **La forma exacta, por la misma razon que arriba:** un `&& false` deja el
            // nombre en el archivo y la puerta abierta.
            assertTrue(handler.contains("if (raising && !bestFor(player).canGuard())"),
                    file + " lets the guard go up with nothing to cover with: the player is "
                            + "punished (he cannot attack) and gets nothing for it");
        }
    }

    @Test
    @DisplayName("the duel slows the swing down, and it is asked at the one door")
    void theDuelCostsTempoAtTheDoor() {
        String stats = code(STATS);
        // **La forma, otra vez:** el factor tiene que estar multiplicando el tempo, que es
        // lo que decide cada cuanto se puede golpear.
        assertTrue(stats.contains("* duelFactor(holder, profile)"),
                "**the duel does not cost tempo**: two weapons at the speed of one is not a "
                        + "duel, it is a free second weapon");
        assertTrue(stats.contains("!HandRules.isDual(mainProfile)"),
                "the other hand is resolved even when a duel is impossible: that is a "
                        + "resolution per frame for every weapon that is not part of a duel");
    }

    @Test
    @DisplayName("only one weapon charges at a time, and the one bar shows it")
    void onlyOneChargeAtATime() {
        // **La regla del General: "solo UN ARMA pueda cargar el golpe a la vez y siempre se usa
        // la misma barra de carga".** Es lo que hace falta para que la barra de siempre
        // pueda mostrar la carga que esta pasando sin una segunda barra para el lado
        // izquierdo.
        String cooldown = code(Path.of("src", "main", "java", "com", "cortes", "combat",
                "attack", "AttackCooldown.java"));
        assertTrue(cooldown.contains("\n        cancelOtherCharges(player, hand);"),
                "**una carga no cancela a las otras**: dos barras con vida al mismo tiempo, y la "
                        + "de la main seria la de un golpe que ya no existe. Y la llamada va AL "
                        + "RAS, con su sangria: dentro de un `if (false)` el nombre esta pero la "
                        + "regla no");
        assertTrue(cooldown.contains("public static Hand chargingHand("),
                "nadie pregunta quien esta cargando: la barra unica no tiene de donde sacar el "
                        + "numero");
        String special = code(Path.of("src", "main", "java", "com", "cortes", "combat",
                "special", "SpecialCharges.java"));
        assertTrue(special.contains(
                        "\n            com.cortes.combat.attack.AttackCooldown.cancelHitCharges(player);"),
                "**la especial queda fuera de la exclusividad**: la pala cargando mientras un "
                        + "golpe carga son dos barras con vida");
    }

    @Test
    @DisplayName("the server sends the ratio of whoever is charging")
    void theSyncSendsWhoseChargeItIs() {
        for (Path file : new Path[]{
                MAIN.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java")),
                V120.resolve(Path.of("com", "cortes", "combat", "net", "ModNetworking.java"))}) {
            String networking = code(file);
            assertTrue(networking.contains("AttackCooldown.chargingHand(player)"),
                    file + " manda el ratio de la MAIN siempre: con el duelo, la barra de carga "
                            + "mostraria la carga de un golpe que no es el que se esta cargando");
            assertFalse(networking.contains("chargeRatio(player, stats.charge())"),
                    file + " manda el ratio de la main a ciegas: la barra unica tiene que mostrar "
                            + "la de quien este cargando");
        }
    }

    @Test
    @DisplayName("the client abandons the other hand's charge when the button goes down")
    void theClientDropsTheOtherCharge() {
        String swing = code(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "SwingInputHandler.java"));
        assertTrue(swing.contains("\n        OffhandSwing.abandon(\"carga de la main\");"),
                "la main no abandona la carga de la offhand: el HUD mostraria dos cargas");
        String offhand = code(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "OffhandSwing.java"));
        assertTrue(offhand.contains("\n        SwingInputHandler.abandon(\"carga de la offhand\");"),
                "la offhand no abandona la carga de la main: lo mismo del otro lado");
    }

    @Test
    @DisplayName("the small bar asks the rules, and it draws the server's number")
    void theOffhandBarIsWired() {
        for (Path root : new Path[]{MAIN, V120}) {
            String layer = code(root.resolve(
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
            assertTrue(code(file).contains("HandRules.policyOf("),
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
            String networking = code(file);
            // **La forma, no el nombre.** Un `&& false` deja la llamada en el archivo y la
            // puerta abierta: es la forma exacta en que un guard de nombre no protege nada.
            assertTrue(networking.contains(
                            "if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {"),
                    file + " resuelve el swing de la offhand sin preguntar si lo que hay ahi es un "
                            + "arma: un bloque en la offhand golpearia");
        }
    }

    @Test
    @DisplayName("the client asks the rules before it gives the button to the off hand")
    void theClientAsksTheRules() {
        String duel = code(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "DuelInput.java"));
        assertTrue(duel.contains("HandRules.offhandIsWeapon("),
                "el cliente no pregunta si lo de la offhand es un arma");
        assertTrue(duel.contains("HandRules.decide("),
                "**el reparto de botones no pasa por la regla pura**: las prioridades del General "
                        + "serian tres if sueltos que pueden no coincidir con la regla");
    }

    @Test
    @DisplayName("in a duel the attack beats the interaction, and vanilla's use never runs")
    void theAttackBeatsTheInteraction() {
        String mixin = code(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "DuelUseMixin.java"));
        assertTrue(mixin.contains("DuelInput.rightButtonIsTheAttack("),
                "**el uso de vanilla no se cancela en un duelo**: el cofre se abriria en medio del "
                        + "combate, que es la interrupcion que la regla prohibe");
        String guard = code(Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "GuardInputHandler.java"));
        assertTrue(guard.contains("DuelInput.isDuel("),
                "**la guardia sigue subiendo en un duelo**: el combate dual es sin parry ni "
                        + "bloqueo, y una guardia es una postura que prohibe golpear");
    }

    @Test
    @DisplayName("the table of hands lives in one place and nowhere else")
    void theTableIsInOnePlace() {
        // **A second table is a second opinion.** The rule that decides which weapon takes
        // the second hand has to be written once: a copy in the guard and a copy in the
        // animation would drift, and the drift shows up as a shield that blocks in one place
        // and not in the other.
        List<String> offenders = new ArrayList<>();
        for (Path root : new Path[]{MAIN, V120}) {
            for (Path file : javaFiles(root)) {
                String normalized = root.relativize(file).toString().replace('\\', '/');
                if (normalized.endsWith("core/weapon/HandRules.java")
                        || normalized.endsWith("core/weapon/HandPolicy.java")) {
                    continue;
                }
                String source = code(file);
                for (String constant : new String[]{"HandPolicy.TWO_HANDED", "HandPolicy.DUAL",
                        "HandPolicy.SINGLE"}) {
                    if (source.contains(constant)) {
                        offenders.add(normalized + " -> " + constant);
                    }
                }
            }
        }
        assertEquals(List.of(), offenders,
                "these files decide the hands on their own: the table belongs to HandRules");
    }

    @Test
    @DisplayName("the rules file is the one that owns the table")
    void theRulesFileIsComplete() {
        String rules = code(RULES);
        for (String profile : new String[]{"HALBERD", "ARCABUZ", "MACE", "SWORD", "SABRE",
                "WARHAMMER", "AXE", "DAGGER", "UNARMED", "NONE", "PICKAXE", "SHOVEL", "HOE",
                "TRIDENT"}) {
            assertTrue(rules.contains("WeaponProfile." + profile),
                    "the profile " + profile + " is not in the table of hands: it would fall to "
                            + "the default, and the default is a guess");
        }
    }

    @Test
    @DisplayName("no comment was taken for code")
    void theGuardsReadCode() {
        String stripped = code(GUARD_STATS);
        assertFalse(stripped.contains("/**"), "the strip left javadoc inside");
        assertFalse(stripped.contains("// "), "the strip left line comments inside");
    }

    private static List<Path> javaFiles(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(path -> path.toString().endsWith(".java")).toList();
        } catch (IOException e) {
            throw new AssertionError("cannot walk " + root, e);
        }
    }

    /** The file without line or block comments: what the assertions read is code. */
    private static String code(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }
}
