package com.cortes.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Los arreglos de la ronda del arcabuz: <b>la recarga pertenece a un arma, el sprite a un contexto,
 * el culatazo sale al disparar y el creativo no paga municion</b>.
 *
 * <h2>Por que lee archivos</h2>
 *
 * <p>{@code Arcabuz} nombra tipos de Minecraft en su firma, asi que no se puede cargar en una JVM
 * pelada. Misma linea que el resto de los guards de fuente del proyecto -- y la misma regla de
 * siempre al escribirlos: <b>pedir la llamada al ras y no el nombre de un metodo</b>.</p>
 */
class ArcabuzGuardsTest {

private static final String ARCABUZ = "src/main/java/com/cortes/combat/special/Arcabuz.java";

private static final String STATE = "src/main/java/com/cortes/combat/state/ArcabuzState.java";

private static final String ATTACHMENTS = "src/main/java/com/cortes/combat/registry/ModAttachments.java";

private static final String COMPONENTS = "src/main/java/com/cortes/combat/registry/ModComponents.java";

private static final String MUZZLE = "src/main/java/com/cortes/combat/special/ArcabuzMuzzle.java";

private static final String MIXIN =
            "src/main/java/com/cortes/combat/mixin/ArcabuzGuiIconMixin.java";

private static final String SHOT =
            "src/main/java/com/cortes/combat/client/ClientArcabuzShot.java";

@Test
    @DisplayName("el disparo empuja al que dispara, y Mungus el doble")
    void theShotKicks() {
        String code = strip(read(ARCABUZ));
        // **La llamada al ras, y ANTES de las dos ramas que hacen `return`.** Ponerla al final del
        // metodo la dejaria sin correr en los dos casos que mas la necesitan.
        int call = code.indexOf("recoil(player, mungus);");
        int mungusBranch = code.indexOf("if (mungus > 0) {");
        assertTrue(call > 0, "el disparo no empuja a nadie");
        assertTrue(mungusBranch > call,
                "**el culatazo va antes de la rama de Mungus.** Mungus y Rey de las Moscas salen con "
                        + "`return`, asi que al final del metodo el empuje no correria justo en los "
                        + "dos tiros que mas tendrian que sentirse");
        String muzzle = strip(read(MUZZLE));
        assertTrue(muzzle.contains("RECOIL") && muzzle.contains("MUNGUS_RECOIL_FACTOR"),
                "y el doble de Mungus es una constante con nombre, no un `* 2` escrito en el sitio "
                        + "que empuja");
    }

@Test
    @DisplayName("el creativo no paga municion, y solo el creativo")
    void creativeDoesNotPay() {
        String code = strip(read(ARCABUZ));
        assertEquals(2, count(code, "player.isCreative()"),
                "**las dos mitades del pago: no exigirla y no cobrarla.** Con una sola, el creativo "
                        + "recarga y no puede, o puede y le vacia el inventario");
        assertTrue(code.contains("found < 0 && !freeAmmo"),
                "y la puerta sigue siendo la misma para todos los demas modos de juego");
    }

// ------------------------------------------------------------------ lectura

    private static int count(String haystack, String needle) {
        int found = 0;
        int at = haystack.indexOf(needle);
        while (at >= 0) {
            found++;
            at = haystack.indexOf(needle, at + needle.length());
        }
        return found;
    }

private static String strip(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

private static String read(String relative) {
        Path file = Path.of(relative.replace('/', java.io.File.separatorChar));
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("no se pudo leer " + file + ": " + e.getMessage(), e);
        }
    }
}
