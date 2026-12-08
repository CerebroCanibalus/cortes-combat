package com.cortes.combat.special;

import com.cortes.combat.state.WardenSonic;
import com.cortes.combat.support.SourceCode;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.WardenSonicPose;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El golpe sonico del Guardian: que este cableado en las dos patas y que la pose no sea un
 * adorno.
 *
 * <p><b>Lo que atrapa.</b> Tres cosas se pueden romper en silencio: las puertas de los dos
 * botones (el jugador vuelve a pegarse punetazos mientras carga), el tipo de dano (la armadura y
 * la guardia lo empiezan a parar y la habilidad deja de ser el ataque que no se bloquea) y el
 * espejo de la mano izquierda (los dos punos se van al mismo lado, que es el bug que el guante de
 * tercera persona ya tuvo una vez). (o_o)</p>
 *
 * <p>Se mira el CODIGO sin comentarios: la prosa de estas clases nombra justo lo que el guard
 * prohibe. (^_^)</p>
 */
class WardenSonicWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("los dos botones se rinden ante la habilidad, en las dos patas")
    void theTwoButtonsSurrender() {
        // El izquierdo: la puerta vive en SwingInputHandler (un solo cuerpo, compartido).
        String swing = code("src/main/java/com/cortes/combat/client/SwingInputHandler.java");
        assertTrue(swing.contains("WardenSonicClient.blocksSwings(mc)"),
                "el boton izquierdo no se rinde mientras la habilidad carga");
        // Y el swing que quedaba abierto se abandona en el borde, o al soltar la izquierda
        // resolveria un punetazo media habilidad despues. (o_o)
        String wardenClient = code("src/main/java/com/cortes/combat/client/WardenSonicClient.java");
        assertTrue(wardenClient.contains("SwingInputHandler.abandon("),
                "el borde de la habilidad no abandona el swing abierto");
        // El derecho: la puerta vive en las dos patas.
        for (String leg : List.of("main", "v120")) {
            String special = code("src/" + leg
                    + "/java/com/cortes/combat/client/SpecialInputHandler.java");
            assertTrue(special.contains("WardenSonicClient.claimsTheButtons(mc)"),
                    "el boton derecho ataca con el par del Guardian en " + leg);
            // Y el reloj del servidor corre en el ticker de la pata.
            String ticker = code("src/" + leg
                    + "/java/com/cortes/combat/attack/CombatTicker.java");
            assertTrue(ticker.contains("WardenSonicHandler.tick(player)"),
                    "el reloj del golpe sonico no avanza en el ticker de " + leg);
            assertTrue(ticker.contains("WardenSonicHandler.clear(player)"),
                    "una sesion nueva hereda una habilidad a medio cargar en " + leg);
        }
    }

    @Test
    @DisplayName("el haz pega con el tipo del Warden y a pulsos")
    void theBeamHurtsLikeTheWarden() {
        String handler = code("src/main/java/com/cortes/combat/special/WardenSonicHandler.java");
        assertTrue(handler.contains("ModDamageTypes.sonicBoom(player)"),
                "**el haz no usa el tipo sonico**: la armadura y la guardia lo empiezan a parar");
        assertTrue(handler.contains("next.pulsesThisTick()"),
                "el haz no pregunta por el pulso del reloj: pegaria una vez o cada tick");
        assertTrue(handler.contains("invulnerableTime=0"),
                "**la inmunidad del golpe anterior no se limpia**: dos de cada tres pulsos no"
                        + " existirian");
        assertTrue(handler.contains("ClipContext.Block.COLLIDER"),
                "el haz no se corta en los bloques: la cobertura deja de ser la contra");
        // Y la fuente es del Warden en las dos patas.
        for (String leg : List.of("main", "v120")) {
            String types = code("src/" + leg
                    + "/java/com/cortes/combat/registry/ModDamageTypes.java");
            assertTrue(types.contains("sonicBoom(Playerplayer)"),
                    "falta la fuente del haz sonico en " + leg);
            assertTrue(types.contains("DamageTypes.SONIC_BOOM"),
                    "la fuente de " + leg + " no es el tipo sonico del juego");
        }
    }

    @Test
    @DisplayName("la pose reemplaza la del arma y espeja la mano izquierda")
    void thePoseReplacesAndMirrors() {
        for (String leg : List.of("main", "v120")) {
            String viewmodel = code("src/" + leg
                    + "/java/com/cortes/combat/client/ItemViewModel.java");
            assertTrue(viewmodel.contains("WardenSonicClient.poseTheHands(pose,drawnArm)"),
                    "la primera persona no dibuja la habilidad en " + leg);
            assertTrue(viewmodel.contains("WardenSonicClient.poseTheHands(pose,arm)"),
                    "el brazo desnudo no dibuja la habilidad en " + leg);
        }
        String dispatcher = code(
                "src/main/java/com/cortes/combat/thirdperson/BodyPoseDispatcher.java");
        assertTrue(dispatcher.contains("WardenSonicClient.bodyPose()"),
                "la tercera persona no reemplaza la pose del cuerpo");
        String remote = code("src/main/java/com/cortes/combat/client/RemotePoseStates.java");
        assertTrue(remote.contains("WardenSonicClient.remoteBodyPose(entityId)"),
                "los otros jugadores no muestran la habilidad");

        // **La simetria, medida en la funcion pura.** Los dos punos van al centro, y un puno que
        // no es el espejo del otro es el bug que ya se pago una vez con el guante de tercera
        // persona. (o_o)
        WardenSonic charging = new WardenSonic(WardenSonic.Phase.CHARGING, 50);
        Offset right = WardenSonicPose.firstPerson(charging, false);
        Offset left = WardenSonicPose.firstPerson(charging, true);
        assertEquals(right.mirrored(), left, "la mano izquierda no es el espejo de la derecha");
        assertTrue(right.x() < 0.0D, "los punos van al CENTRO: la derecha se mueve a la izquierda");
        assertTrue(right.z() > 0.0D, "los punos se acercan al cuerpo, no se quedan flotando");

        WardenSonic cooling = new WardenSonic(WardenSonic.Phase.COOLDOWN, 600);
        assertTrue(WardenSonicPose.firstPerson(cooling, false).isZero(),
                "el castigo no puede seguir posando las manos");
        assertTrue(WardenSonicPose.firstPerson(WardenSonic.IDLE, false).isZero(),
                "sin habilidad no hay pose: el viewmodel del arma tiene que seguir mandando");
    }
}
