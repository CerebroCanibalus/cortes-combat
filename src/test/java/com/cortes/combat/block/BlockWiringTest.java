package com.cortes.combat.block;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Los guards de cableado de `com/cortes/combat/block`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class BlockWiringTest {

private static final Path BE = src("block", "NetherReactorBlockEntity.java");

private static final Path BLAST = src("block", "ReactorBlast.java");

private static final Path BLOCK = src("block", "NetherReactorBlock.java");

private static final Path COMMAND = src("command", "CortesCommand.java");

private static final Path CLIENT_SHAKE = src("client", "ReactorShake.java");

private static final Path CLIENT_ENTRY = src("client", "CortesCombatClient.java");

private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "CortesCombat.java");

private static Path src(String pkg, String file) {
        return Path.of("src", "main", "java", "com", "cortes", "combat", pkg, file);
    }

private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path + ": " + e.getMessage(), e);
        }
    }

private static int count(String haystack, String needle) {
        int hits = 0;
        int at = haystack.indexOf(needle);
        while (at >= 0) {
            hits++;
            at = haystack.indexOf(needle, at + needle.length());
        }
        return hits;
    }

/**
     * El archivo <b>sin comentarios</b>, y acá es obligatorio.
     *
     * <p>Porque los comentarios de este proyecto <b>nombran las cosas para explicarlas</b>: el de
     * {@code detonateStar} dice <em>"va acá y no en {@code ReactorShake}"</em>, y un guard que busque
     * el nombre a ras encuentra esa frase y se cae con el código intacto. Es la lección que este
     * proyecto ya pagó dos veces -- un guard que lee prosa encuentra su propia explicación --, y la
     * forma barata de escribirla bien es ésta: <b>preguntarle al código</b>.</p>
     */
    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

@Test
    @DisplayName("the star crater is a staged sphere, budgeted, and never a single explode")
    void theStarCraterIsStaged() {
        String be = read(BE);
        String blast = read(BLAST);

        assertTrue(be.contains("ReactorBlast.request(server, pos, ReactorOverload.STAR_DESTRUCTION_RADIUS)"),
                "**the nether star has to hand its crater to the staged scheduler.** A raw "
                        + "level.explode of the nominal power is hundreds of thousands of ray steps in "
                        + "one tick and the watchdog kills it; the design and the measurement both live "
                        + "in ReactorOverload");
        assertFalse(blast.contains("explode("),
                "**the scheduler must not explode anything.** It removes blocks, and the reactor is "
                        + "already gone before it starts, so there is no blast to re-catch it and no "
                        + "chain: a second explosion here is the recursion the firestone block paid for");
        assertTrue(blast.contains("ChunkStatus.FULL"),
                "an unloaded chunk has to be skipped, or a crater at the simulation edge generates "
                        + "chunks in order to destroy them");
        assertTrue(blast.contains("hasOnlyAir"),
                "an all-air section has to be skipped whole, or an air-filled crater is still walked "
                        + "cell by cell");
        assertTrue(blast.contains("defaultDestroyTime() < 0.0F"),
                "unbreakable blocks -- bedrock, barriers, portal frames -- have to be left standing, "
                        + "which is what the game itself does for an explosion");
        assertTrue(blast.contains("ReactorOverload.BLAST_POSITIONS_PER_TICK")
                        && blast.contains("ReactorOverload.BLAST_REMOVALS_PER_TICK"),
                "the two budgets have to be the ones the pure class can be tested against, not "
                        + "numbers typed into the scheduler");
    }

@Test
    @DisplayName("the blast scheduler is registered on the server tick")
    void theBlastIsRegistered() {
        String main = read(MAIN);
        assertTrue(main.contains("ReactorBlast::onServerTick"),
                "**a scheduler that is never ticked carves nothing.** The registration is the wire: "
                        + "the class compiles, the build is green, and a nether star explosion simply "
                        + "never happens");
    }

@Test
    @DisplayName("the shake is the camera event, and the event is subscribed")
    void theShakeIsTheCameraEvent() {
        String shake = read(CLIENT_SHAKE);
        String entry = read(CLIENT_ENTRY);

        assertTrue(shake.contains("ViewportEvent.ComputeCameraAngles"),
                "**the shake has to use the supported camera event.** Firing from Camera.setup, it "
                        + "needs no mixin and no access transformer; a mixin here would be surface for "
                        + "nothing");
        assertTrue(shake.contains("event.setRoll(") && shake.contains("event.setPitch("),
                "and it has to write the angles back, or the handler runs every frame and moves nothing");
        assertTrue(entry.contains("ReactorShake.class"),
                "**a listener that is not registered is a class with a method nobody calls.** The "
                        + "camera event is on the game bus, and this is the line that subscribes it");
    }

@Test
    @DisplayName("no client class is referenced from a method a server invokes")
    void theClientReferenceIsBehindAClientOnlyMethod() {
        String be = stripComments(read(BE));
        int publish = be.indexOf("private void publishShake()");
        int firstUse = be.indexOf("ReactorShake");
        assertTrue(publish >= 0 && firstUse > publish,
                "**the client reference has to live inside a method a dedicated server never calls.** "
                        + "A method that runs is verified, and verifying a reference to a client class "
                        + "without Minecraft on the classpath is a NoClassDefFoundError at startup");
        assertTrue(be.contains("private void forgotOnTheClient()"),
                "the removal side needs the same treatment, or unloading a chunk takes the server down");
        assertTrue(count(be, "com.cortes.combat.client.ReactorShake") == 2,
                "and the reference belongs in exactly those two methods, and nowhere else");
    }

@Test
    @DisplayName("the debug command can reach every part of the overload")
    void theDebugCommandExists() {
        String command = read(COMMAND);
        assertTrue(command.contains("Commands.literal(\"reactor\")"),
                "the reactor subcommand is what makes a one-hour clock testable at all");
        for (String hook : new String[]{"forceOverload", "setCharge", "setDebugActive", "addClock"}) {
            assertTrue(command.contains(hook),
                    "**/cc reactor has to reach " + hook + ".** A debug command that cannot force the "
                            + "state it exists to test is a debug command that lies");
        }
    }

private static final Path MIXINS =
            Path.of("src", "main", "resources", "cortescombat.mixins.json");

private static final Path MIXIN_SRC = Path.of("src", "main", "java", "com", "cortes", "combat",
            "mixin", "SignalGetterMixin.java");

private static final Path BLOCK_reactorWiring = Path.of("src", "main", "java", "com", "cortes", "combat",
            "block", "NetherReactorBlock.java");

private static final Path BLOCK_ENTITY = Path.of("src", "main", "java", "com", "cortes", "combat",
            "block", "NetherReactorBlockEntity.java");

private static final Path SCAN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "block", "ReactorScan.java");

private static final Path POWERABLE_TAG = Path.of("src", "generated", "resources", "data",
            "cortescombat", "tags", "block", "reactor_powerable.json");

private static final Path MODEL_PROVIDER = Path.of("src", "main", "java", "com", "cortes",
            "combat", "data", "CortesModelProvider.java");

@Test
    @DisplayName("the wire mixin is registered as a common mixin, not a client one")
    void theSignalMixinIsCommon() {
        String json = read(MIXINS);
        int common = json.indexOf("\"mixins\"");
        int client = json.indexOf("\"client\"");
        int name = json.indexOf("RedStoneWireBlockMixin");

        assertTrue(common >= 0 && client >= 0, "cortescombat.mixins.json lost a list: " + json);
        assertTrue(name >= 0, "**RedStoneWireBlockMixin is not in cortescombat.mixins.json at "
                + "all.** A mixin that is not listed is never applied: the class compiles, the build "
                + "is green, and every line in the world keeps its decay with nothing in the log");
        assertTrue(common < name && name < client,
                "RedStoneWireBlockMixin sits outside the common list. The wire is computed on the "
                        + "server and read by the renderer on the client, so the mixin belongs in "
                        + "`mixins`, before `client`");
    }

@Test
    @DisplayName("the wired region is built, read, registered and annotated with a verified ordinal")
    void theWiredRegionIsWired() {
        String main = read(Path.of("src", "main", "java", "com", "cortes", "combat",
                "CortesCombat.java"));
        assertTrue(main.contains("ReactorScan::onBlockBreak"),
                "**breaking a wire has to rebuild the region**, or a line that was severed keeps "
                        + "drawing free strength until the next state change");
        assertTrue(main.contains("ReactorNetwork.clear()"),
                "**and the region has to die with the world.** It is static and keyed by dimension, "
                        + "so a world that closed would hand its wires' immunity to decay to the next "
                        + "one loaded in this process");

        String be = read(BLOCK_ENTITY);
        assertTrue(be.contains("ReactorNetwork.rebuild(server)"),
                "**refreshState is the moment the network changes**: it is where the reactor learns "
                        + "it is lit, and membership is a pure function of which reactors are lit");

        String scan = read(SCAN);
        assertTrue(scan.contains("ReactorNetwork.rebuild(server)"),
                "a wire placed inside the region has to join it at once, and only a rebuild can know "
                        + "that -- connectivity is a question about the whole line");

        String mixins = read(MIXINS);
        assertTrue(mixins.contains("\"RedStoneWireBlockMixin\""),
                "**the wire mixin is not listed, so it never applies**: the class compiles, the build "
                        + "is green, and every line in the world keeps its decay with nothing in the "
                        + "log");

        String wire = read(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "RedStoneWireBlockMixin.java"));
        assertTrue(wire.contains("ordinal = 3"),
                "**the ordinal is the guard against a guess.** javap -c counts four Math.max in "
                        + "calculateTargetStrength: three in the neighbour loop and the return one "
                        + "last. Redirecting a loop call would add a phantom unit of strength per "
                        + "neighbour and quietly break signal maths");
        assertTrue(wire.contains("Ljava/lang/Math;max(II)I"),
                "and the redirect has to name the exact descriptor -- OWNER;name(desc), one "
                        + "semicolon after the owner and none after the name. A stray one parses the "
                        + "method name as `max;` and the game refuses to start with "
                        + "`InvalidMemberDescriptorException: Invalid name`, which is a crash no test "
                        + "would have caught: the string below has to be the one that actually "
                        + "works, not the one that is merely present");
        assertTrue(wire.contains("ReactorNetwork.begin(") && wire.contains("ReactorNetwork.end()"),
                "**head and return have to bracket the call**: the position lives in a static only "
                        + "between them, because the compiled wire class has no LocalVariableTable "
                        + "and locals capture would have thrown at startup");
    }

@Test
    @DisplayName("the radio field is gone: the reactor feeds wire, it does not answer for the air")
    void theRadioFieldIsGone() {
        assertFalse(Files.exists(MIXIN_SRC),
                "**SignalGetterMixin has to be deleted, not merely unlisted.** The redesign powers "
                        + "through the wire -- the reactor is a source, and `RedStoneWireBlockMixin` "
                        + "removes the per-hop decay on the wires it reaches. A leftover file that "
                        + "is not in the json is dead code the next reader will happily re-list, "
                        + "and a radius hook re-listed puts the whole bug back: a field-fed wire "
                        + "beside the reactor reads as a lever, and the reactor toggles itself "
                        + "every tick");
        String json = read(MIXINS);
        assertFalse(json.contains("SignalGetterMixin"),
                "the radius hook is registered again: " + json);
        assertTrue(json.contains("RedStoneWireBlockMixin"),
                "and its replacement has to be there instead: " + json);
    }

@Test
    @DisplayName("a component placed inside a live field is re-evaluated at once")
    void placementInsideTheFieldIsReEvaluated() {
        String main = read(Path.of("src", "main", "java", "com", "cortes", "combat",
                "CortesCombat.java"));
        assertTrue(main.contains("ReactorScan::onBlockPlace"),
                "**the placement listener has to be registered on the game bus.** The sweep runs on "
                        + "activate, deactivate and radius change and never on placement, so any "
                        + "component whose own code only listens for a neighbour change stays dark "
                        + "forever: \"placed after activation and it never lit\"");
        String src = read(SCAN);
        assertTrue(src.contains("event.getPlacedBlock().is(ReactorTags.POWERABLE)"),
                "the listener has to filter on the powerable tag, or every block placed anywhere in "
                        + "the world pays a neighbour update for nothing");
        assertTrue(src.contains("ActiveReactors.covering("),
                "and it has to name the covering reactor as the source, the way the sweep does, "
                        + "so the update looks like one the field fired rather than a bare "
                        + "re-check");
    }

@Test
    @DisplayName("the wired region stops at the reactor's radius, and a break rebuilds after the removal")
    void theWiredRegionIsBoundedAndBreaksAfterwards() {
        String net = read(Path.of("src", "main", "java", "com", "cortes", "combat", "block",
                "ReactorNetwork.java"));
        assertTrue(net.contains("ActiveReactors.entries("),
                "**the walk has to read the radius, not only the position.** Connectivity alone is "
                        + "charge-blind: one firestone would claim every wire it can reach, so a "
                        + "fresh one-charge reactor inherited the old ten-charge one's reach -- the "
                        + "report this bound exists to fix");
        assertTrue(net.contains("radiusSquared"),
                "and the bound has to be squared distance, the same integer test the sweep uses, so "
                        + "membership never pokes outside the radius the sweep will actually notify "
                        + "on an off-switch");

        String be = read(BLOCK_ENTITY);
        int removed = be.indexOf("void onBlockRemoved");
        assertTrue(removed >= 0, "the reactor lost its removal hook: " + BLOCK_ENTITY);
        assertTrue(be.indexOf("ReactorNetwork.rebuild(server)", removed) > 0,
                "**breaking the reactor has to rebuild from onBlockRemoved, not from BreakEvent.** "
                        + "NeoForge fires the break event (fireBlockBreak) before removeBlock, so a "
                        + "rebuild there sees the reactor still standing, keeps every wire a member, "
                        + "and the severed line holds strength forever: the reported redstone that "
                        + "stays on until the world reloads");

        String wire = read(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "RedStoneWireBlockMixin.java"));
        assertTrue(wire.contains("method = \"onRemove\""),
                "**a severed wire needs a rebuild of its own, on onRemove.** It runs inside "
                        + "setBlock, after the wire is gone and before the neighbour cascade "
                        + "starts, so the downstream half recomputes with correct membership and "
                        + "goes dark -- a BreakEvent rebuild alone fires too early for that");
    }
}
