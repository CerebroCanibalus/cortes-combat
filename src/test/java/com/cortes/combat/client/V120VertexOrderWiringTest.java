package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El orden de vertex de la pata 1.20.1: <b>BufferBuilder descarta en silencio el elemento que no
 * toca el turno</b>, y {@code endVertex} revienta con "Not filled all elements of the vertex".
 * (o_o)
 *
 * <p>Se lee el codigo sin comentarios porque el javadoc del fix nombra justo el orden prohibido.
 * (⌒‿⌒)</p>
 */
class V120VertexOrderWiringTest {

    private static final Path CLIENT_120 = Path.of("src", "v120", "java", "com", "cortes", "combat",
            "client");

    private static String code(String file) {
        return SourceCode.strip(CLIENT_120.resolve(file)).replaceAll("\\s+", "");
    }

    private static String vertexHelper(String source) {
        int start = source.indexOf("privatestaticvoidvertex(");
        assertTrue(start > 0, "no se encontro el helper vertex");
        int end = source.indexOf("}", start);
        return source.substring(start, end);
    }

    @Test
    @DisplayName("**POSITION_TEX_COLOR llena uv antes que color**: al reves el color se descarta y revienta")
    void positionTexColorFillsUvBeforeColor() {
        for (String file : new String[] { "ColimadorBeamRenderer.java",
                "ProjectileTrailRenderer.java" }) {
            String source = code(file);
            assertTrue(source.contains("DefaultVertexFormat.POSITION_TEX_COLOR"),
                    file + ": dejo de usar el formato del shader");
            String helper = vertexHelper(source);
            int uv = helper.indexOf(".uv(");
            int color = helper.indexOf(".color(");
            int end = helper.indexOf(".endVertex()");
            assertTrue(uv > 0 && color > uv && end > color,
                    file + ": el vertex tiene que ser vertex -> uv -> color -> endVertex;"
                            + " al reves el color se ignora y endVertex lanza"
                            + " \"Not filled all elements of the vertex\"");
        }
    }

    @Test
    @DisplayName("**RenderType.lines cierra cada vertex con endVertex** en los dos debug renderers")
    void lineRenderersCloseEachVertex() {
        for (String file : new String[] { "ConeDebugRenderer.java", "WardenDebugRenderer.java" }) {
            String source = code(file);
            assertEquals(2, count(source, "lines.vertex("),
                    file + ": se esperaban los dos extremos de la linea");
            assertTrue(count(source, ".endVertex()") >= 2,
                    file + ": cada linea tiene que terminar en .endVertex() en 1.20.1");
            assertTrue(source.contains(".normal(pose.last().normal(),(float)dir.x,"
                            + "(float)dir.y,(float)dir.z).endVertex()"),
                    file + ": falta cerrar el vertex de la linea con endVertex");

        }
    }

    private static int count(String haystack, String needle) {
        int count = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }
}
