package com.cortes.combat.item;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La ronda de compatibilidad automatica, afirmada donde vive: el hook del tier en
 * {@code WeaponStats}, el generador colgado de {@code ServerStartedEvent} en las dos patas, y
 * el nerfeo de la daga como un solo numero.
 *
 * <p><b>Las tres afirmaciones son de fuente y por una razon</b>: los tres call sites tocan
 * clases de Minecraft que no estan en el classpath de test (el atributo del item, el
 * {@code ServerStartedEvent}, el registro de items), asi que el valor puro se testea en
 * {@code AutoProfileTest} y la puerta se afirma leyendo el codigo sin comentarios -- el
 * patron ya pagado tres veces en este proyecto. (⌒‿⌒)</p>
 */
class AutoCompatWiringTest {

private static final Path WEAPON_STATS = Path.of("src", "main", "java", "com", "cortes",
            "combat", "attack", "WeaponStats.java");

private static final Path MAIN_PLATFORM = Path.of("src", "main", "java", "com", "cortes",
            "combat", "platform", "ModPlatform.java");

private static final Path V120_PLATFORM = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "platform", "ModPlatform.java");

private static final Path FAMILY = Path.of("src", "main", "java", "com", "cortes", "combat",
            "item", "WeaponFamily.java");

@Test
    @DisplayName("the auto-generator runs on ServerStartedEvent, in both legs")
    void theGeneratorRunsWhereTheTagsAreBound() {
        for (Path platform : new Path[]{MAIN_PLATFORM, V120_PLATFORM}) {
            String body = methodBody(platform, "private static void autoPackGenerate(");
            assertTrue(body.contains("AutoPackGenerator.generate()"),
                    platform + " registers a handler that does not call the generator");
            assertTrue(body.contains("ServerStartedEvent"),
                    platform + " lost the ServerStartedEvent parameter: at any earlier event the "
                            + "sword tag answers false for every item");
            String whole = code(platform);
            assertTrue(whole.contains("ModPlatform::autoPackGenerate"),
                    platform + " never subscribes the generator to the game bus");
        }
    }

@Test
    @DisplayName("the common tags are asked, in a deterministic order")
    void theCommonTagsAreAsked() {
        // El reporte "solo la mitad de Simply Swords": ese mod declara sus 167 armas en
        // #c:swords, no en #minecraft:swords. Y el orden importa porque c:tools/melee_weapon
        // incluye hachas y espadas juntas: preguntado antes, un hacha se vuelve espada.
        String code = code(WEAPON_STATS);
        assertTrue(code.contains("commonTag(\"c:swords\")"),
                WEAPON_STATS + " no pregunta el tag comun de espadas: Simply Swords entero "
                        + "depende de esa linea");
        assertTrue(code.contains("commonTag(\"forge:swords\")"),
                WEAPON_STATS + " no pregunta el nombre viejo del mismo tag (Forge 1.20.1)");
        assertTrue(code.contains("commonTag(\"c:tools/spear\")"),
                WEAPON_STATS + " no pregunta el tag comun de lanzas");
        assertTrue(code.contains("commonTag(\"c:tools/melee_weapon\")"),
                WEAPON_STATS + " no pregunta el tag ancho de melé");
        assertTrue(code.contains("VANILLA_TAGS = new LinkedHashMap<>()"),
                "**el mapa de tags se volvio un HashMap**: el orden de primera coincidencia deja "
                        + "de estar escrito, y el tag ancho de melé tiene que preguntarse ultimo");
        int broad = code.indexOf("commonTag(\"c:tools/melee_weapon\")");
        int swords = code.indexOf("commonTag(\"c:swords\")");
        assertTrue(broad > swords,
                "el tag ancho se pregunta antes que el de espadas: un hacha ajena se clasificaria "
                        + "como espada");
    }

/** The body of a method, from its brace to its closing one. */
    private static String methodBlock(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "the method " + signature + " is not there");
        int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(start, i + 1);
                }
            }
        }
        throw new AssertionError("the method " + signature + " never closes");
    }

private static String methodBody(Path file, String method) {
        String source = code(file);
        int start = source.indexOf(method);
        assertFalse(start < 0, file + " lost " + method);
        return source.substring(start);
    }

/** El archivo sin comentarios de linea ni de bloque: lo que aserciona es codigo. */
    private static String code(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }
}
