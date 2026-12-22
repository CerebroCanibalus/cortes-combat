package com.cortes.combat.attack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Los guards de cableado de `com/cortes/combat/attack`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class AttackWiringTest {

/**
     * The order the smash's landing keeps, which is the one thing a maza with Wind Burst needs.
     *
     * <h2>The bug this guards</h2>
     *
     * <p>Wind Burst is a POST_ATTACK effect on the attacker, and its explosion calls
     * {@code ServerPlayer#onExplosionHit}, which clears the fall immunity the smash had just armed.
     * So the immunity has to be set again <em>after</em> {@code doPostAttackEffects}; a
     * re-assertion placed before it is silently undone on every empowered swing, and the build is
     * green because nothing in a bare JVM can see the two calls in the same method.</p>
     *
     * <p>And the descent stop has to stay in the <em>other</em> half: done after Wind Burst it would
     * overwrite the upward launch the enchantment just gave, which is a different bug on the same
     * line. Reading the source is brittle on purpose -- the alternative is a fix that cannot be
     * distinguished from its absence.</p>
     *
     * <p>The swing-level landing is one object because the maza hits up to three bodies: the
     * descent stop runs on the first, the immunity re-assert after every body's effects. The order
     * asserted here is the same either way; the class that holds the split is checked separately by
     * {@link #theStatesAreThere()}.</p>
     */
    @Test
    @DisplayName("the smash is begun before the effects and re-asserted after")
    void theSmashSurvivesWindBurst() {
        String engine = read();

        int begin = engine.indexOf("smash.onLanding(");
        int effects = engine.indexOf("EnchantView.postAttackEffects(");
        int reaffirm = engine.indexOf("smash.afterEffects(");

        assertTrue(begin >= 0, "**CombatEngine has to land the maza's smash at all.** Without the "
                + "`onLanding` call the smash never stops the descent nor arms the fall immunity -- "
                + "the exact shape of the dropped `resetFallDistance` the replaced flow already paid for");
        assertTrue(effects >= 0, "and the post-attack effects have to keep running; Wind Burst is one of them");
        assertTrue(reaffirm >= 0, "**and the immunity has to be re-asserted.** Wind Burst's explosion "
                + "clears it (`onExplosionHit`), so a maza with the enchantment falls from the height "
                + "it was thrown to unless this call exists");
        assertTrue(begin < effects,
                "the descent stop goes BEFORE the effects: after them it would cancel Wind Burst's "
                        + "own upward launch");
        assertTrue(effects < reaffirm,
                "**and the re-assert goes AFTER the effects, which is the whole point.** Placed "
                        + "before `doPostAttackEffects` it is cleared again by the very explosion it "
                        + "exists to survive, and every test still passes");
    }

private static String read() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "attack",
                "CombatEngine.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

private static String readMaceSmash() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "attack",
                "MaceSmash.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

private static final Path SWING = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "SwingInputHandler.java");

private static final Path TICKER = Path.of("src", "main", "java", "com", "cortes", "combat",
            "attack", "CombatTicker.java");

private static final Path V120_TICKER = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "attack", "CombatTicker.java");

private static final Path TICKER_1 = Path.of("src", "main", "java", "com", "cortes", "combat",
            "net", "ModNetworking.java");

private static final Path TICKER_120 = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "net", "ModNetworking.java");

private static final Path BRACKETS = Path.of("src", "main", "java", "com", "cortes",
            "combat", "client", "CooldownBracketLayer.java");

private static final Path BRACKETS_120 = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "client", "CooldownBracketLayer.java");

private static final Path CLIENT_TASKS = Path.of("src", "main", "java", "com", "cortes",
            "combat", "client", "ClientTasks.java");

private static final Path CLIENT_TASKS_120 = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "client", "ClientTasks.java");

/**
     * Both refusal branches a parked press can survive -- cooldown and guard -- park the press.
     *
     * <p><b>And only those two.</b> The other refusals ("not a weapon", "ranged", "screen",
     * "entity without life") are answers about what the player is pointing at, and parking one
     * would fire a swing at a thing that never was a swinging target. Counting the parks is how
     * this stays two.</p>
     */
    @Test
    @DisplayName("exactly the two refusals park the press, client side")
    void exactlyTheTwoRefusalsParkIt() {
        String source = read_pressBufferWiring(SWING);
        int parks = source.split("parkedPress = tick;", -1).length - 1;
        assertTrue(parks == 2,
                "**there are " + parks + " parking sites, and the honest count is two.** Each "
                        + "extra one is a refusal about direction being treated as a refusal "
                        + "about timing, which is a swing fired at a thing that refused a swing "
                        + "for being the wrong kind of thing");
        int fired = source.indexOf("PressBuffer.shouldFire(parkedPress");
        int lastPark = source.lastIndexOf("parkedPress = tick;");
        assertTrue(fired > lastPark,
                "the park has to come before the fire in the file, or the fired press reads "
                        + "before it was ever parked");
    }

/** The cooldown tick runs first, and the buffer can fire in the very tick it becomes ready. */
    @Test
    @DisplayName("the buffer tick runs right after the cooldown tick, in both legs")
    void theBufferTickAfterTheCooldownTickBothLegs() {
        for (Path ticker : List.of(TICKER, V120_TICKER)) {
            String source = read_pressBufferWiring(ticker);
            int cooldown = source.indexOf("tickCooldown(player);");
            int buffer = source.indexOf("tickSwingBuffer(player);");
            assertTrue(cooldown >= 0, ticker + " lost its cooldown tick");
            assertTrue(buffer > cooldown,
                    "**the buffer tick moved before the cooldown tick.** A cooldown that dies "
                            + "this tick must free the buffer in the same tick; run first, the "
                            + "buffer would wait a whole extra tick and the fire would not be "
                            + "'as soon as it can' any more");
            String onLog = source.substring(source.indexOf("AttackCooldown.endCharge(player);"));
            assertTrue(onLog.contains("setSwingBuffer(player, PressBuffer.EMPTY)"),
                    ticker + " does not clear the park on login: a session that opens with a "
                            + "buffer is a press from a connection that no longer exists");
        }
    }

/** The server parks a press it refused, and only on refuse. */
    @Test
    @DisplayName("the server parks exactly the refused press, in both legs")
    void theServerParksTheRefusedPress() {
        for (Path hand : List.of(TICKER_1, TICKER_120)) {
            String source = read_pressBufferWiring(hand);
            assertTrue(source.contains("boolean opened = AttackCooldown.beginCharge(player,"),
                    hand + " ignored the answer: without it there is no way to park a refused press");
            int park = source.indexOf("if (!opened) {");
            assertTrue(park >= 0, hand + " parks nothing");
            assertTrue(source.contains("setSwingBuffer(player, player.level().getGameTime())"),
                    hand + " parks without the tick, which is what the window is measured from");
        }
    }

/** El latido del HUD, en las dos patas, y la espera que ya no esconde el HUD. */
    @Test
    @DisplayName("the waiting pulse is drawn, and the wait no longer counts as fighting")
    void theWaitingPulseIsWired() {
        for (Path layer : List.of(BRACKETS, BRACKETS_120)) {
            String source = read_pressBufferWiring(layer);
            assertTrue(source.contains("SwingInputHandler.waiting()"),
                    layer + " no pregunta si el jugador esta esperando");
            assertTrue(source.contains("HudPulse.waiting("),
                    layer + " pregunta la espera y no la dibuja");
        }
        // **Y la espera ya no cuenta como actividad**, que es un cambio pedido por el dueno:
        // el HUD no debe reaparecer por picar un bloque ni por apretar el boton y esperar.
        // El latido sigue dibujandose -- el corchete late mientras el jugador espera -- pero
        // latir no es volver: un HUD que reaparece con cada apretada es un HUD permanent.
        for (Path tasks : List.of(CLIENT_TASKS, CLIENT_TASKS_120)) {
            String source = read_pressBufferWiring(tasks);
            int start = source.indexOf("HudIdle.onTick(");
            assertTrue(start >= 0, tasks + " no tickea el reloj de inactividad");
            int end = source.indexOf(");", start);
            String activity = source.substring(start, end);
            assertFalse(activity.contains("SwingInputHandler.waiting()"),
                    tasks + " cuenta la espera como actividad: las barras vuelven a aparecer por "
                            + "picar un bloque, y el dueno pidio que no");
        }
    }

private static String read_pressBufferWiring(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new AssertionError("unreadable: " + file, e);
        }
    }

private static final Path MAIN = Path.of("src", "main", "java");

private static final Path DATA = Path.of("src", "main", "resources", "data");

private static String read_warhammerWiring(Path path) {
        assertTrue(Files.isRegularFile(path), "missing: " + path);
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read_warhammerWiring " + path, e);
        }
    }

/** El archivo sin sus comentarios: la pregunta se le hace al codigo, no a la prosa. */
    private static String code(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

private static String codeOf(String relative) {
        return code(read_warhammerWiring(MAIN.resolve(Path.of(relative))));
    }
}
