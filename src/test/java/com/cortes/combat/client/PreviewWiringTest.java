package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La cadena del preview a distancia, ahora que es una <b>linea de un pixel</b>.
 *
 * <p><b>Por que se reescribio.</b> La primera version dibujaba particulas y el playtest la
 * rechazo dos veces: "demasiado tenue y no fluorescente" y despues "muy malo, deberia ser una
 * linea fina pixelart y salir desde el arco". Este guard pide la forma nueva: el renderer de
 * lineas en las dos patas, registrado, con el origen en la mainhand y con la simulacion cacheada.
 * (o_o)</p>
 *
 * <p>Se mira el CODIGO sin comentarios: los javadocs de estas clases nombran las cosas que el
 * guard prohibe, y un guard que lee prosa se muerde su propia explicacion. (⌒‿⌒)</p>
 */
class PreviewWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("the line renderer exists on both legs, with one draw call")
    void theRendererExistsOnBothLegs() {
        for (String leg : List.of("main", "v120")) {
            Path renderer = Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ProjectilePreviewRenderer.java");
            assertTrue(Files.exists(renderer), "falta " + renderer);
            String body = code(renderer.toString());
            assertTrue(body.contains("RenderType.lines()"),
                    leg + ": **el preview tiene que ser lineas**, no quads con textura");
            assertTrue(body.contains("endBatch(RenderType.lines())"),
                    leg + ": las lineas se quedan sin cerrar");
            assertTrue(body.contains("Stage.AFTER_TRANSLUCENT_BLOCKS"),
                    leg + ": la etapa del render no es la del cono de debug");

            String client = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CortesCombatClient.java");
            assertTrue(client.contains("register(ProjectilePreviewRenderer.class)"),
                    leg + ": **nadie registra el renderer**: la linea no se dibuja nunca");
        }
    }

    @Test
    @DisplayName("the line starts at the main hand and ends at the real impact")
    void theLineStartsAtTheBow() {
        String body = code("src/main/java/com/cortes/combat/client/ProjectilePreviewRenderer.java");
        // El ancla del brazo: costado, abajo y adelante, espejada por la main. Sin esto la linea
        // sale del ojo y se proyecta sobre la mira, que es lo que el dueno rechazo.
        assertTrue(body.contains("getMainArm()==HumanoidArm.RIGHT"),
                "el origen no distingue la main: con la izquierda la linea sale del lado equivocado");
        assertTrue(body.contains("BOW_FORWARD") && body.contains("BOW_SIDE") && body.contains("BOW_DOWN"),
                "faltan las tres componentes del ancla del arco");
        // La correccion que hace que la curva termine en el impacto real.
        assertTrue(body.contains("offX*fade"),
                "la curva no se corrige hacia el impacto: la linea termina donde arranca el dibujo");
        // **La ballesta de la offhand se ancla del otro lado.** El ancla se espeja con la mano
        // principal; sin este giro, el visualizador de la izquierda sale del lado derecho. (o_o)
        assertTrue(body.contains("own.offhand()"),
                "el renderer no sabe que la linea sale de la offhand: se ancla del lado equivocado");
        assertTrue(body.contains("own.marker()"),
                "el renderer no lee el final: no hay anillo ni correccion");
        // **La geometria se rehace por frame.** La version cada dos ticks se veia a saltos; el
        // dueno la describio como "va a 20 fps". (o_O)
        assertTrue(body.contains("ProjectilePreview.rebuild("),
                "el renderer no reconstruye la linea: vuelve la linea clavada de hace 100 ms");
        assertTrue(body.contains("getPartialTick"),
                "el renderer no usa la interpolacion del frame: la linea salta");
        String preview = code("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        assertTrue(preview.contains("TrajectoryRules.resample("),
                "la linea no se escribe en el array reutilizado: basura por frame");
        assertTrue(preview.contains("line.marker[0]=end.x"),
                "el final de la linea no se guarda: no hay anillo cuando no hay impacto");
    }

    @Test
    @DisplayName("the per-frame simulation writes into fixed buffers")
    void theSimulationIsAllocationFreePerFrame() {
        // La linea se rehace por frame, asi que la simulacion NO puede reservar: un `double[][]`
        // por frame es basura a 60 Hz, y eso se siente como micro-tirones. (o_o)
        String preview = code("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        assertTrue(preview.contains("TrajectoryRules.path(") && preview.contains("STEPS)"),
                "la simulacion por frame no reutiliza su buffer: un double[][] por frame");
        assertTrue(preview.contains("t<=ticks"),
                "el recorrido no se corta en ticks: lee filas viejas del buffer");
    }

    @Test
    @DisplayName("each ranged weapon gets the preview that matches its shot")
    void eachWeaponGetsItsOwnPreview() {
        String preview = code("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        assertTrue(preview.contains("CrossbowItem.isCharged("), "la ballesta no tiene su fuente");
        // **Las dos manos son fuente, y agacharse enciende el visualizador.** Los dos pedidos del
        // playtest: la offhand no dibujaba nada, y no habia forma de pedir la linea a voluntad. (o_o)
        assertTrue(preview.contains("getOffhandItem()"),
                "la ballesta de la offhand no tiene fuente: su visualizador no existe");
        assertTrue(preview.contains("isShiftKeyDown()"),
                "agacharse no enciende el visualizador de la ballesta");
        // **La velocidad del perno sale de la tabla y no de una constante.** El alcance ES la
        // velocidad, y el modulo la mueve: una constante en el preview dibujaria un tiro que el
        // server no hace. (o_o)
        assertTrue(preview.contains("CrossbowRules.boltSpeed("),
                "la ballesta no usa la velocidad del perno que el server cobra");
        assertTrue(preview.contains("WeaponData.crossbowModule("),
                "el preview de la ballesta no sabe que modulo lleva");
        assertTrue(preview.contains("CrosshairPresence.shown()"),
                "la ballesta se dibuja fuera de combate: el pedido era lo contrario");
        // **La puerta completa.** El reloj de la mira ya no lo enciende apuntar un arma a
        // distancia (ver `CombatAim#combatAiming`), y las dos excepciones del dueno son la
        // cercania y el perno que pasaria cerca de un cuerpo. (o_o)
        assertTrue(preview.contains("nearEnemy") && preview.contains("nearBody"),
                "la ballesta perdio sus dos excepciones: fuera de combate no se desoculta nunca");
        // **Una linea por mano.** Con una ballesta en cada una, el pedido fue ver las DOS, y eso
        // exige dos geometrias: una sola no se puede dibujar dos veces con dos colores y dos fades.
        // (^_^)
        assertTrue(preview.contains("newLine(false)") && preview.contains("newLine(true)"),
                "las dos manos comparten la misma linea: una pisa a la otra");
        assertTrue(preview.contains("chargedCrossbow(main)") && preview.contains("chargedCrossbow(off)"),
                "solo una mano construye su perno: con dos ballestas falta una linea");
        for (String leg : List.of("main", "v120")) {
            String renderer = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectilePreviewRenderer.java");
            assertTrue(renderer.contains("for(ProjectilePreview.Ownown:ProjectilePreview.own())"),
                    leg + ": el renderer dibuja una sola linea, no las de las dos manos");
        }
        assertTrue(preview.contains("enemyWithin(player,ClientConfig.crossbowNearBlocks())"),
                "la cercania que desoculta la ballesta no esta configurada");
        assertTrue(preview.contains("ArcabuzFuseState.chamberVisible()"), "el arcabuz no se detecta");
        assertTrue(preview.contains("ConeTargeting.allInCone("),
                "el arcabuz no sabe sobre que cuerpos dibujar");
        assertTrue(preview.contains("ConeTargeting.allInCone(player,reach,false)"),
                "el preview exige linea de vista y el DISPARO no: pinta menos blancos de los que "
                        + "el tiro golpea");
        assertTrue(preview.contains(".shotReach()"),
                "el preview mide el cono de mele en vez del cono del disparo");
        assertTrue(preview.contains("ArcabuzShot.MAX_TARGETS"),
                "el dibujo no respeta el tope del disparo");
        assertTrue(preview.contains("MUNGUS_SPEED") && preview.contains("MUNGUS_GRAVITY"),
                "Mungus no dibuja el arco de SU proyectil");
        for (String leg : List.of("main", "v120")) {
            String renderer = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectilePreviewRenderer.java");
            assertTrue(renderer.contains("ProjectilePreview.targets()"),
                    leg + ": el renderer no dibuja los aros del arcabuz");
            assertTrue(renderer.contains("arcabuzPreviewAlpha()"),
                    leg + ": los cuadrados no tienen su alpha propio");
            assertTrue(renderer.contains("square(lines,pose,left,up"),
                    leg + ": el arcabuz volvio al aro: el pedido era un cuadrado parpadeante");
            assertTrue(renderer.contains("blink"),
                    leg + ": el cuadrado no parpadea");
            // **El parpadeo es de color y no de alpha.** El pedido fue explicito: el marco se
            // mantiene visible y lo que late es el tono. Si el alpha vuelve a multiplicar al
            // `blink`, el cuadrado titila y se apaga, que es el bug que esto arregla. (o_o)
            assertTrue(renderer.contains("arcabuzPreviewAlpha()*ProjectilePreview.ownFade();"),
                    leg + ": el alpha del cuadrado volvio a titilar; el parpadeo tiene que ser de "
                            + "color");
            // **Y el marco sale del cuerpo.** Un `TARGET_SQUARE` de vuelta en el renderer es el
            // cuadrado fijo que tapaba al slime. (o_o)
            assertTrue(renderer.contains("target[3]"),
                    leg + ": el tamano del marco volvio a ser una constante");
        }
    }

    @Test
    @DisplayName("the line fades in and out, and its start is a transparent gradient")
    void theLineFadesAndGradients() {
        // **Tres pedidos del dueno en un guard.** Fade de entrada y salida (suave y rapido), el
        // origen totalmente transparente, y un tono mas profundo cerca del jugador. (o_o)
        String preview = code("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        assertTrue(preview.contains("FADE_IN_TICKS") && preview.contains("FADE_OUT_TICKS"),
                "no hay reloj de fade: la linea aparece y desaparece de golpe");
        assertTrue(preview.contains("alphaBase*line.fade"),
                "el fade no llega al alpha: hay reloj y no se dibuja");
        assertTrue(preview.contains("buildShot("),
                "el fade de salida no congela la geometria: la linea sigue la camara despues del disparo");

        for (String leg : List.of("main", "v120")) {
            String renderer = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectilePreviewRenderer.java");
            assertTrue(renderer.contains("PreviewGradient.nearColor("),
                    leg + ": la linea no calcula el tono cercano");
            assertTrue(renderer.contains("PreviewGradient.writeColor("),
                    leg + ": el color no cambia a lo largo de la linea");
            assertTrue(renderer.contains("PreviewGradient.alpha("),
                    leg + ": el alpha no cambia a lo largo de la linea");
        }
    }

    @Test
    @DisplayName("both legs tick the preview and clear it when the world unloads")
    void bothLegsTickAndReset() {
        for (String leg : List.of("main", "v120")) {
            String tasks = code("src/" + leg + "/java/com/cortes/combat/client/ClientTasks.java");
            assertTrue(tasks.contains("ProjectilePreview.tick(Minecraft.getInstance())"),
                    leg + ": el preview no se tickea: la linea no existe en esa pata");
        }
        String cleanup = code("src/main/java/com/cortes/combat/client/ClientWorldCleanup.java");
        assertTrue(cleanup.contains("ProjectilePreview.reset()"),
                "el preview no se limpia al cambiar de mundo: los anillos del mundo anterior se "
                        + "arrastran");
    }

    @Test
    @DisplayName("the preview asks every key and shows only the shot that can happen")
    void theWidgetAsksItsKeys() {
        String preview = code("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        String renderer = code("src/main/java/com/cortes/combat/client/"
                + "ProjectilePreviewRenderer.java");
        String both = preview + renderer;
        for (String key : List.of("projectilePreview()", "projectilePreviewOthers()",
                "projectilePreviewDots()", "projectilePreviewDisc()",
                "projectilePreviewAlpha()", "projectilePreviewOthersAlpha()",
                "projectilePreviewMaxBlocks()", "projectilePreviewDotSpacing()",
                "PROJECTILE_PREVIEW_COLOR", "PROJECTILE_PREVIEW_TARGET_COLOR",
                "PROJECTILE_PREVIEW_OTHERS_COLOR", "crossbowPreview()", "crossbowNearBlocks()",
                "arcabuzPreview()", "arcabuzPreviewAlpha()")) {
            assertTrue(both.contains("ClientConfig." + key),
                    "el preview no consulta " + key + ": una llave declarada y sin leer es un "
                            + "ajuste que no hace nada");
        }
        assertTrue(preview.contains("TrajectoryRules.canFire(power)"),
                "el preview dibuja por debajo de la potencia minima del arco");
        assertTrue(preview.contains("player.getProjectile(bow).isEmpty()"),
                "el preview dibuja sin flechas");
        // **El anillo sale de la desviacion real**, no de un radio inventado: la misma cuenta que
        // alimenta el `inaccuracy` del disparo. (^_^)
        assertTrue(preview.contains("WeaponStats.of(player.getMainHandItem()).shotReach()"),
                "el arcabuz mide el cono de DISPARO, no el del golpe: pinta menos blancos que el tiro");
        assertTrue(preview.contains("BowRules.inaccuracy(power,tuning)"),
                "el anillo no usa la desviacion del tiro: no puede ensenar la dispersion real");
        assertTrue(preview.contains("TrajectoryRules.spreadRadius("),
                "el radio del anillo no sale de la cuenta pura");
    }

    @Test
    @DisplayName("the particle preview is gone: no type, no class, no texture")
    void theParticlePreviewIsGone() {
        // Una version anterior registraba un tipo de particula con este nombre. Dejarlo seria un
        // registro y un PNG que nadie dibuja, y una segunda visualizacion que puede mentir.
        for (String leg : List.of("main", "v120")) {
            String types = code("src/" + leg + "/java/com/cortes/combat/registry/"
                    + "ModParticleTypes.java");
            assertFalse(types.contains("projectile_preview"),
                    leg + ": el tipo de particula del preview sigue registrado");
        }
        assertFalse(Files.exists(Path.of("src", "main", "java", "com", "cortes", "combat",
                "particle", "PreviewParticle.java")), "PreviewParticle sigue en el arbol");
        assertFalse(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                "particles", "projectile_preview.json")), "el JSON del preview sigue en el arbol");
    }
}
