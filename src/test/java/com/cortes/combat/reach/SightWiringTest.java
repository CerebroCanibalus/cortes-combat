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
        assertTrue(targeting.contains("publicstaticList<LivingEntity>allInCone(LocalPlayerplayer,"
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

    @Test
    @DisplayName("the sweep and the area ask the same question as the aimed hit")
    void theAreaAsksToo() {
        assertTrue(code("src/main/java/com/cortes/combat/reach/ConeTargets.java")
                        .contains("if(Reach.inCone(eye,look,candidate.getBoundingBox(),limits)"
                                + "&&com.cortes.combat.reach.LineOfSight.reaches(level,source,(LivingEntity)candidate)){"),
                "**el area no puede pegar a traves del muro que el golpe dirigido respeta**: es el "
                        + "mismo tajo ensanchado, no otra arma");
        assertTrue(code("src/main/java/com/cortes/combat/special/SpecialHandler.java")
                        .contains("if(Reach.inCone(eye,look,candidate.getBoundingBox(),limits)"
                                + "&&com.cortes.combat.reach.LineOfSight.reaches(player.level(),player,(LivingEntity)candidate)){"),
                "y el barrido del halberd es una tercera copia del mismo escaneo: tres copias, tres "
                        + "puertas que se tienen que acordar");
    }

    @Test
    @DisplayName("what a swing passes through is the short list, and a wall is not on it")
    void theWhitelistIsShort() {
        String sight = code("src/main/java/com/cortes/combat/reach/LineOfSight.java");
        assertTrue(sight.contains("returnblockinstanceofCrossCollisionBlock"
                        + "||blockinstanceofFenceGateBlock"
                        + "||blockinstanceofTrapDoorBlock"
                        + "||blockinstanceofBushBlock;"),
                "**vallas, rejas, puertas de valla, trampillas y vegetacion**: lo que el General pidio, "
                        + "y nada mas. Se agrega un bloque el dia que un playtest lo pida");
        assertFalse(sight.contains("WallBlock"),
                "una pared de 1,5 bloques tapa un cuerpo: si entra en la lista, un muro de piedra "
                        + "deja de ser un muro");
    }

    @Test
    @DisplayName("the off hand's right button is an attack, never mining")
    void theOffhandNeverMines() {
        String offhand = code("src/main/java/com/cortes/combat/client/OffhandSwing.java");
        assertFalse(offhand.contains("isOnBlock"),
                "**el boton derecho de un duelo no mina.** El escape de minado copiado de la main "
                        + "dejaba el golpe de la izquierda sin abrir cada vez que la mira tocaba un "
                        + "bloque, y el reporte fue: 'solo pega si tengo un objetivo golpeable'");
        assertTrue(offhand.contains("holding=true;"),
                "y el swing se abre sin preguntar por el bloque de adelante");
    }

    @Test
    @DisplayName("el cliente elige el cuerpo mas alineado con la mira, no el mas cercano")
    void theClientPicksByAim() {
        String targeting = code("src/main/java/com/cortes/combat/client/ConeTargeting.java");
        assertTrue(targeting.contains("ConeTargets.bestAim("),
                "**con un arma larga, elegir por cercania roba el golpe apuntado al del costado**");
        assertFalse(targeting.contains("ConeTargets.nearest("),
                "y el criterio viejo no puede quedar en la misma seleccion");
    }
}
