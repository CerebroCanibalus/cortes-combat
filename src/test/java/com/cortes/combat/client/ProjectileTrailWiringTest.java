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
 * La cadena del rastro de la flecha, ahora que es <b>una cinta con shader</b> y no particulas.
 *
 * <p><b>Por que se reescribio.</b> La version de particulas se veia como una fila de cuadraditos:
 * un quad suelto no puede disolverse en un damero ni temblar como una estela. Lo que este guard
 * pide es la forma nueva: la historia de posiciones en {@code ProjectileTrail}, el dibujo inmediato en
 * {@code ProjectileTrailRenderer}, el shader y la textura en las dos patas, y <b>ninguna particula de
 * rastro</b> sobreviviendo como registro muerto. (o_o)</p>
 *
 * <p>Se mira el CODIGO sin comentarios: los javadocs de estas clases nombran lo que el guard
 * prohibe. (⌒‿⌒)</p>
 */
class ProjectileTrailWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (Exception e) {
            throw new AssertionError("source unreadable: " + path, e);
        }
    }

    @Test
    @DisplayName("the vanilla crit trail is cancelled on both legs, and at the right call")
    void theVanillaTrailIsCancelled() {
        for (String leg : List.of("main", "v120")) {
            String config = read(Path.of("src", leg, "resources",
                    "cortescombat.mixins.json"));
            assertTrue(config.contains("\"ArrowCritTrailMixin\""),
                    leg + ": el mixin del rastro no esta en la config de mixins");
        }
        String mixin = code("src/main/java/com/cortes/combat/mixin/ArrowCritTrailMixin.java");
        assertTrue(mixin.contains("Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
                "el mixin no apunta a la llamada del particulo");
        assertTrue(mixin.contains("ordinal=0") || mixin.contains("ordinal = 0"),
                "sin ordinal cancela la burbuja del agua en vez de las estrellas");
        assertTrue(mixin.contains("voidcortescombat$noVanillaCritTrail"),
                "el handler tiene que devolver void: `addParticle` no devuelve nada");
    }

    @Test
    @DisplayName("both legs tick the history and register the ribbon renderer and its shader")
    void bothLegsWireTheRibbon() {
        for (String leg : List.of("main", "v120")) {
            String tasks = code("src/" + leg + "/java/com/cortes/combat/client/ClientTasks.java");
            assertTrue(tasks.contains("ProjectileTrail.tick("), leg + ": nadie guarda la historia");
            String client = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CortesCombatClient.java");
            assertTrue(client.contains("register(ProjectileTrailRenderer.class)"),
                    leg + ": **nadie registra el renderer**: la cinta no se dibuja nunca");
            assertTrue(client.contains("ProjectileTrailRenderer::onRegisterShaders"),
                    leg + ": el shader no se registra en el bus del mod y no compila");
        }
        String cleanup = code("src/main/java/com/cortes/combat/client/ClientWorldCleanup.java");
        assertTrue(cleanup.contains("ProjectileTrail.reset()"),
                "las posiciones del mundo anterior no son las de este");
    }

    @Test
    @DisplayName("the trail is a ribbon: shader, texture and a history with age")
    void theRibbonExists() {
        Path base = Path.of("src", "main", "resources", "assets", "cortescombat");
        assertTrue(Files.exists(base.resolve("shaders/core/trail.json")), "falta el shader");
        assertTrue(Files.exists(base.resolve("shaders/core/trail.vsh")), "falta el vertex shader");
        assertTrue(Files.exists(base.resolve("shaders/core/trail.fsh")), "falta el fragment shader");
        assertTrue(Files.exists(base.resolve("textures/effect/trail.png")), "falta el humo");

        String json = read(base.resolve("shaders/core/trail.json"));
        assertTrue(json.contains("\"TrailTime\""),
                "el uniform del reloj no esta declarado: el shader no lo recibe");
        String fsh = read(base.resolve("shaders/core/trail.fsh"));
        assertTrue(fsh.contains("BAYER"),
                "el fragment shader no tiene el damero: no hay dithering en la cola");
        assertTrue(fsh.contains("discard"),
                "el dithering tiene que descartar pixeles, no solo bajar el alpha");
        String vsh = read(base.resolve("shaders/core/trail.vsh"));
        assertTrue(vsh.contains("TrailTime") && vsh.contains("sway"),
                "el vertex shader no hace fluctuar la cola con el reloj");

        String trail = code("src/main/java/com/cortes/combat/client/ProjectileTrail.java");
        assertTrue(trail.contains("TRAIL_TICKS"), "la historia no tiene vida");
        assertTrue(trail.contains("append("), "nadie guarda muestras");
        assertTrue(trail.contains("publicstaticCollection<Trail>trails()"),
                "el renderer no tiene de donde leer la historia");

        for (String leg : List.of("main", "v120")) {
            String renderer = code("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectileTrailRenderer.java");
            assertTrue(renderer.contains("BufferUploader.drawWithShader("),
                    leg + ": la cinta no se dibuja con el shader");
            assertTrue(renderer.contains("safeGetUniform(\"TrailTime\")"),
                    leg + ": el reloj no llega al shader");
            assertTrue(renderer.contains("depthMask(false)") && renderer.contains("depthMask(true)"),
                    leg + ": la cinta escribe profundidad o no la restaura");
            // **La ruta completa, y ese fue el bug del morado con negro.** `TextureManager` no
            // arma el prefijo ni la extension: se le pasa la ruta entera o carga la de error. (o_o)
            assertTrue(renderer.contains("textures/effect/trail.png"),
                    leg + ": la textura se pide sin la ruta completa y sale el morado de error");
        }
    }

    @Test
    @DisplayName("the particle trail is gone: no type, no class, no asset")
    void theParticleTrailIsGone() {
        for (String leg : List.of("main", "v120")) {
            String types = code("src/" + leg + "/java/com/cortes/combat/registry/"
                    + "ModParticleTypes.java");
            assertFalse(types.contains("\"trail\""),
                    leg + ": el tipo de particula del rastro sigue registrado");
        }
        assertFalse(Files.exists(Path.of("src", "main", "java", "com", "cortes", "combat",
                "particle", "TrailParticle.java")), "TrailParticle sigue en el arbol");
        assertFalse(Files.exists(Path.of("src", "main", "java", "com", "cortes", "combat",
                "particle", "TrailParticleOptions.java")), "TrailParticleOptions sigue en el arbol");
        assertFalse(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                "particles", "trail.json")), "el JSON de la particula sigue en el arbol");
        assertFalse(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                "textures", "particle", "trail.png")), "la textura de la particula sigue en el arbol");
    }

    @Test
    @DisplayName("a stuck arrow from an earlier session does not paint at the world join")
    void theFirstSightDoesNotRecord() {
        String trail = code("src/main/java/com/cortes/combat/client/ProjectileTrail.java");
        int first = trail.indexOf("if(trail==null){");
        assertTrue(first >= 0, "el primer escaneo ya no se distingue");
        int end = trail.indexOf("continue;", first);
        assertFalse(trail.substring(first, end).contains("append("),
                "el primer escaneo guarda una muestra: una flecha clavada de ayer pinta al entrar");
    }

    @Test
    @DisplayName("the colour is asked to the arrow, from the three facts")
    void theColourComesFromTheArrow() {
        String trail = code("src/main/java/com/cortes/combat/client/ProjectileTrail.java");
        assertTrue(trail.contains("ArrowTrailRules.color("),
                "el cliente no usa la tabla pura: el color quedo duplicado");
        assertTrue(trail.contains("getOwner()instanceofPlayer"), "no distingue flechas ajenas");
        assertTrue(trail.contains("instanceofSpectralArrow"), "no distingue la espectral");
        assertTrue(trail.contains("ArrowTrailView.potionColor("),
                "no lee el color de la pocion por la fachada");
        assertTrue(code("src/main/java/com/cortes/combat/platform/ArrowTrailView.java")
                        .contains("DataComponents.POTION_CONTENTS"),
                "la fachada de 1.21.1 no lee el componente de la pocion");
        // **Casi todos los proyectiles, y el anzuelo afuera.** El playtest amplio la lista dos
        // veces y la ultima fue el fuego: el proyectil de Mungus es un fireball y las cargas de
        // viento tampoco dejaban rastro. (o_o)
        assertTrue(trail.contains("getEntitiesOfClass(Projectile.class"),
                "el barrido sigue atado a las flechas: una bola de nieve no deja estela");
        assertTrue(trail.contains("instanceofFishingHook"),
                "el anzuelo ya tiene la cuerda y no necesita cinta");
        assertFalse(trail.contains("return!(projectileinstanceofAbstractHurtingProjectile)"),
                "las bolas de fuego y las cargas de viento volvieron a quedar afuera del rastro");
        assertTrue(trail.contains("ArrowTrailRules.fire("),
                "un fireball se pinta con el color de flecha y no con el de fuego");
        assertTrue(trail.contains("instanceofThrownPotion"),
                "la pocion lanzada no toma su color");
        assertTrue(trail.contains("ParticleTypes.ENCHANT"), "no suelta las chispas del arma encantada");
        assertTrue(trail.contains("ARROW_TRAIL") || trail.contains("arrowTrail()"),
                "no consulta el toggle maestro");
        assertTrue(trail.contains("arrowTrailEnchanted()"), "no consulta el toggle de las chispas");
    }
}
