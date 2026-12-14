package com.cortes.combat.platform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

/**
 * El cono del disparo se RESUELVE, no se hornea. (o_o)
 *
 * <p><b>El defecto de diseno que costo una ronda.</b> {@code WeaponData#shotReach} estaba
 * bautizado "lo que el item declara" y estaba implementado como "la tabla responde por el
 * arcabuz": en 1.21.1 horneando una copia de la tabla en el componente, y en 1.20.1 devolviendo la
 * tabla desde el facade. En los dos casos el item ganaba sobre el pack y la clave {@code shot:} del
 * YAML nunca se leia, aunque la cascada promete {@code componente > pack > tabla} para todos los
 * numeros.</p>
 *
 * <p>El guard mira la FORMA de los dos cuerpos, no el nombre del archivo: el item no hornea el
 * cono y el facade de 1.20.1 no lo contesta. La tabla sigue siendo el ultimo recurso de
 * {@code WeaponStats.of}, donde tiene que estar.</p>
 */
class ShotConeLayerTest {

    @Test
    @DisplayName("el arcabuz resuelve su cono de disparo por pack y tabla, nunca horneandolo")
    void theShotConeIsResolvedNotBaked() {
        String main = SourceCode.strip(
                Path.of("src/main/java/com/cortes/combat/platform/WeaponData.java"));
        assertFalse(methodBody(main, "tagArcabuz").contains("SHOT_REACH"),
                "**tagArcabuz no hornea el cono del disparo**: una copia de la tabla en el item "
                        + "gana sobre el pack y deja `shot:` del YAML sin leer (el bug de diseno)");

        String v120 = SourceCode.strip(
                Path.of("src/v120/java/com/cortes/combat/platform/WeaponData.java"));
        String facade = methodBody(v120, "shotReach");
        assertTrue(facade.contains("return null"),
                "**el facade de 1.20.1 declara, no resuelve**: devolver la tabla aca la hace ganar "
                        + "sobre el pack igual que el componente horneado");
        assertFalse(facade.contains("WeaponTables.shotReach"),
                "y no contesta la tabla por detras del item");
    }

    /** El cuerpo de un metodo, desde su firma hasta la llave que la cierra. */
    private static String methodBody(String source, String name) {
        int start = source.indexOf(name + "(");
        assertTrue(start >= 0, "no esta el metodo " + name);
        int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open, i + 1);
                }
            }
        }
        throw new AssertionError("metodo sin cerrar: " + name);
    }
}
