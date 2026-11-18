package com.cortes.combat.net;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The duel reaches the third person, and it reaches it in the right hand.
 *
 * <p><b>Why these are guards of source and not of behaviour.</b> The pure parts have their own
 * tests: the state's wire format in {@code OffhandCombatStateTest} and the mirror in
 * {@code BodyPoseDuelTest}. What a bare JVM cannot assert is that the game asks for them: that
 * the server says <em>which</em> hand swung, that the receiving client drives the <em>left</em>
 * clock with it, and that the left arm is replaced rather than added to. Every one of those
 * fails <em>silently</em> -- an opponent whose duel moves the wrong arm looks exactly like an
 * opponent whose duel is not drawn at all.</p>
 *
 * <p><b>And the calls are asserted at ras.</b> A call that starts the line is loose; a call
 * behind an {@code if (false)} is not.</p>
 */
class OffhandDuelSyncTest {

    private static final Path MAIN = Path.of("src", "main", "java");
    private static final Path V120 = Path.of("src", "v120", "java");

    private static final Path MAIN_NET = MAIN.resolve(Path.of("com", "cortes", "combat", "net"));
    private static final Path V120_NET = V120.resolve(Path.of("com", "cortes", "combat", "net"));
    private static final Path MAIN_CLIENT = MAIN.resolve(
            Path.of("com", "cortes", "combat", "client"));
    private static final Path MAIN_THIRD = MAIN.resolve(
            Path.of("com", "cortes", "combat", "thirdperson"));

    @Test
    @DisplayName("the server says which hand swung")
    void theServerSaysWhichHandSwung() {
        for (Path file : new Path[]{MAIN_NET.resolve("ModNetworking.java"),
                V120_NET.resolve("ModNetworking.java")}) {
            String networking = code(file);
            // **El kind nuevo, y no el de la main.** Con el de la main, el duelo de un opponent
            // movia el brazo DERECHO de los que lo veian: el brazo equivocado, con el arma
            // equivocada, y el brazo real quieto.
            assertTrue(networking.contains("CombatEventPayload.offhandStrike("),
                    file + " manda el golpe de la offhand como un STRIKE cualquiera: los que lo "
                            + "ven ven moverse el brazo equivocado");
            // **Y el de la main sigue siendo un STRIKE.** El mensaje nuevo no reemplaza al
            // viejo: son dos manos y son dos kinds. Si el de la main pasara a ser del duelo,
            // el brazo derecho del mundo pegaria con el del otro.
            assertTrue(networking.contains("CombatEventPayload.strike(player.getId(), charged,"),
                    file + " manda el golpe de la MAIN como un offhandStrike: el brazo derecho "
                            + "del mundo pegaria con el del otro");
        }
    }

    @Test
    @DisplayName("the receiving client drives the left clock")
    void theReceivingClientDrivesTheLeftClock() {
        for (Path file : new Path[]{MAIN_NET.resolve("ModNetworking.java"),
                V120_NET.resolve("ModNetworking.java")}) {
            String networking = code(file);
            assertTrue(networking.contains("case OFFHAND_STRIKE ->")
                            || networking.contains("case OFFHAND_STRIKE:"),
                    file + " no rutea el kind nuevo: sin ese case el switch ni siquiera compila, "
                            + "que es la mitad del contrato de este enum");
            assertTrue(networking.contains("RemotePoseStates.offhandStrike("),
                    file + " no le dice al reloj de la IZQUIERDA que hubo un golpe");
        }
        String remotes = code(MAIN_CLIENT.resolve("RemotePoseStates.java"));
        assertTrue(remotes.contains("remote.offhandMotion.onStrike(charge, durationTicks);"),
                "el kind nuevo termina en el reloj de la MAIN: el golpe de la izquierda sigue "
                        + "moviendo el brazo derecho");
        assertTrue(remotes.contains(
                        "\n        private final ViewModelMotion offhandMotion = new ViewModelMotion();"),
                "la offhand comparte el reloj de la main: un reloj no puede dibujar dos golpes, "
                        + "y el que se pierde es el de la carga, que es el numero que se mira");
    }

    @Test
    @DisplayName("the off hand's state travels in its own message")
    void theOffHandStateTravelsInItsOwnMessage() {
        String sync = code(MAIN_NET.resolve("PlayerStateSync.java"));
        assertTrue(sync.contains("new OffhandCombatStatePayload(offhand)"),
                "el estado de la offhand no viaja: sin el, a los que miran no les llega el "
                        + "wind-up de la izquierda");
        assertFalse(sync.contains("new PlayerCombatStatePayload(state, offhand)"),
                "el estado de la offhand se metio en el mensaje de la main: cambiar la forma de "
                        + "un payload rompe a un cliente con el jar anterior, y el resultado no "
                        + "es un crash sino numeros plausibles en los campos equivocados");
        // **Y el mensaje nuevo es opcional**, como todos los de su familia: un cliente con el
        // jar anterior no lo conoce, y si el server lo mandara como obligatorio la conexion se
        // caeria.
        String networking = code(MAIN_NET.resolve("ModNetworking.java"));
        assertTrue(networking.contains("offhandCombatState.playToClient("),
                "el mensaje del estado de la offhand no esta registrado");
        assertTrue(networking.contains("PayloadRegistrar offhandCombatState = registrar.optional();"),
                "el mensaje del estado de la offhand no es opcional: un cliente con el jar "
                        + "anterior no lo conoce y la conexion se cae");
    }

    @Test
    @DisplayName("the left arm is replaced, not added to")
    void theLeftArmIsReplacedNotAdded() {
        for (Path file : new Path[]{MAIN_CLIENT.resolve("RemotePoseStates.java"),
                MAIN_THIRD.resolve("BodyPoseDispatcher.java")}) {
            String source = code(file);
            assertTrue(source.contains("main.withLeftArm(offhand.weaponArmOnTheLeftArm())"),
                    file + " no reemplaza el brazo izquierdo: lo suma, y la contribucion de "
                            + "\"el otro brazo\" de la main (-52) mas la del duelo (-104) dan "
                            + "-156, mas alla de la vertical");
        }
    }

    @Test
    @DisplayName("the kind's ordinals are a wire contract and the old ones do not move")
    void theKindOrdinalsDoNotMove() {
        for (Path file : new Path[]{MAIN_NET.resolve("CombatEventPayload.java"),
                V120_NET.resolve("CombatEventPayload.java")}) {
            String payload = code(file);
            int strike = payload.indexOf("STRIKE,");
            int sweep = payload.indexOf("SWEEP,");
            int cancel = payload.indexOf("CANCEL,");
            int offhand = payload.indexOf("OFFHAND_STRIKE");
            assertTrue(strike >= 0 && sweep > strike && cancel > sweep && offhand > cancel,
                    file + " cambio el orden de los kinds: los ordinales viajan, y un kind nuevo "
                            + "en el medio renumera los de atras y un cliente viejo lee un tipo de "
                            + "golpe equivocado. El nuevo va AL FINAL");
        }
    }

    /** The file without its comments: what the assertions read is code. */
    private static String code(Path file) {
        return com.cortes.combat.support.SourceCode.strip(file);
    }
}
