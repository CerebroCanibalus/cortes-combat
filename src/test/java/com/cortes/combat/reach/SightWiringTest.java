package com.cortes.combat.reach;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los guards del chequeo de linea de vista: que este EN LAS SEIS PUERTAS.
 *
 * <p><b>Por que hacen falta seis afirmaciones y no una.</b> La pregunta "lo veo?" tiene que
 * contestarse en los dos lados y en los cuatro caminos que puede tomar un golpe: la mira del
 * cliente, el server del golpe dirigido, la confirmacion diferida y el area (barrido del
 * halberd, el area de la maza). Si falta una, el bug vuelve por ahi -- y volveria a ser
 * invisible, porque el camino que falta no loguea nada.</p>
 *
 * <p><b>Y por que la guarda es al ras y no por nombre.</b> Un {@code if (false && ...)} deja el
 * nombre en el archivo y la puerta abierta; estas guardas piden la forma exacta del predicado,
 * con el candidato o el objetivo en el argumento. Es la regla que este proyecto ya pago tres
 * veces. (o_o)</p>
 */
class SightWiringTest {

/** El archivo sin comentarios y sin un solo espacio, para que la forma sea la forma. */
    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("the client drops a candidate that a wall hides, in the scan and in the still-hittable check")
    void theClientAsksWithTheConeAndWithTheEye() {
        String targeting = code("src/main/java/com/cortes/combat/client/ConeTargeting.java");
        // **La linea de vista sigue en el escaneo, y la excepcion es un parametro explicito.**
        // El preview del arcabuz la apaga porque el DISPARO no la pide (`Arcabuz#targetsInCone`
        // solo mide el cono): con rayo, un cuerpo tapado se golpeaba y no se pintaba. La forma
        // tiene que seguir ahi para el camino de mele, que es el que promete un golpe. (o_o)
        assertTrue(targeting.contains("if(inCone(eye,look,candidate.getBoundingBox(),limits)"
                        + "&&(!requireLineOfSight||com.cortes.combat.reach.LineOfSight.reaches("
                        + "player.level(),player,candidate))){"),
                "**el escaneo del cono no puede elegir un cuerpo escondido**: la mira prometeria un "
                        + "golpe que el server rechaza, o peor, lo cobraria a traves del muro");
        assertTrue(targeting.contains("publicstaticList<Entity>allInCone(LocalPlayerplayer,"
                        + "ReachProfilereach){returnallInCone(player,reach,true);}"),
                "el camino de mele tiene que seguir pidiendo la linea de vista: el default es true");
        assertTrue(targeting.contains("returninCone(player.getEyePosition(),player.getLookAngle(),"
                        + "target.getBoundingBox(),reach)"
                        + "&&com.cortes.combat.reach.LineOfSight.reaches(player.level(),player,target);"),
                "**y el que ya estaba elegido deja de estarlo cuando se mete detras de un bloque**, "
                        + "en el mismo tick y sin esperar el escaneo siguiente");
    }

@Test
    @DisplayName("the server refuses the aimed hit, and does not open the coyote window for a wall")
    void theServerRefuses() {
        String engine = code("src/main/java/com/cortes/combat/attack/CombatEngine.java");
        assertTrue(engine.contains(
                        "if(!com.cortes.combat.reach.LineOfSight.reaches(player.level(),player,target)){"),
                "**el que cobra es el server**: si la linea de vista no se pregunta aca, un cliente "
                        + "modificado (o uno que llego un tick tarde) mata a traves de la piedra");
        for (String leg : List.of("src/main/java/com/cortes/combat/attack/HitCoyote.java",
                "src/v120/java/com/cortes/combat/attack/HitCoyote.java")) {
            String coyote = code(leg);
            assertTrue(coyote.contains("if(Reach.inCone(player,target,MaceAir.reachFor(stats,player))"
                            + "&&com.cortes.combat.reach.LineOfSight.reaches(player.level(),player,target)){"),
                    leg + ": **la ventana perdona el tiempo, nunca la pared**. Un cuerpo que se metio "
                            + "detras de un bloque en esos cinco ticks ya no esta para el tajo");
        }
    }
}
