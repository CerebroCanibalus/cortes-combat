package com.cortes.combat.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * El orbe de la pala: <b>contra que se clava, hasta donde llega, y que se ve</b>.
 *
 * <h2>Por que esto lee archivos y no objetos</h2>
 *
 * <p>{@code AntimatterOrb} extiende {@code Entity}, asi que no se puede cargar en una JVM pelada:
 * muere con {@code NoClassDefFoundError} antes de la primera asercion. Es la linea que este
 * proyecto cruzo varias veces -- <b>"lo que implementa algo de Minecraft no se testea"</b> -- y la
 * respuesta aca es la misma que usan {@code ParticleWiringTest} y {@code EnchantmentHooksTest}:
 * leer el codigo, que es fragil a proposito porque la alternativa es invisible.</p>
 *
 * <h2>Los guards leen el archivo SIN comentarios, y eso es obligatorio aca</h2>
 *
 * <p>Porque los comentarios de {@code AntimatterOrb} <b>nombran el bug a proposito</b> -- citan el
 * gatillo viejo para explicar por que se fue. Un guard que leyera prosa encontraria
 * {@code hitSomething || stopped || !touched.isEmpty()} adentro de la explicacion de que eso ya no
 * esta, quedaria verde con el bug de vuelta, y seria la quinta vez que este proyecto paga lo
 * mismo. La forma barata de escribirlo bien es la de siempre: <b>pedir la llamada al ras</b>, con
 * su indentacion, y no el nombre de una condicion.</p>
 */
class AntimatterOrbTest {

private static final String ORB = "src/main/java/com/cortes/combat/entity/AntimatterOrb.java";

private static final String RULES =
            "src/main/java/com/cortes/combat/enchant/CombatEnchantRules.java";

private static final String NET = "src/main/java/com/cortes/combat/net/ModNetworking.java";

private static final String CLIENT =
            "src/main/java/com/cortes/combat/client/CortesCombatClient.java";

private static final String SHAKE = "src/main/java/com/cortes/combat/client/CameraShake.java";

private static final String REACTOR_SHAKE = "src/main/java/com/cortes/combat/client/ReactorShake.java";

private static final String CONFIG = "src/main/java/com/cortes/combat/config/ClientConfig.java";

private static final String SHAKE_HELPER = "src/main/java/com/cortes/combat/fx/Shake.java";

@Test
    @DisplayName("al agotar el rango IMPLOSIONA, y no se apaga sin cobrar")
    void theEndOfTheRangeDetonates() {
        // La rama, anclada en la llamada al ras y acotada a su propio cuerpo. Anclarse en el nombre
        // de la constante no sirve: aparece en la prosa de dos archivos mas.
        String code = code();
        String anchor = "if (age >= CombatEnchantRules.PALA_ANTIMATERIAL_LIFETIME_TICKS) {";
        int at = code.indexOf(anchor);
        assertTrue(at > 0,
                "**la rama del fin de rango no existe con esta forma.** Sin ella, el orbe se apaga "
                        + "sin cobrar al agotar el alcance, y eso le enseña al que se corrio que "
                        + "correr es gratis -- que es lo contrario de lo que el orbe cobra");
        int end = code.indexOf("\n        }", at);
        String branch = code.substring(at, end);
        assertTrue(branch.contains("imploding = true"),
                "**el fin de rango tiene que ENTRAR A LA IMPLOSION**, con el mismo camino que la "
                        + "colision contra un bloque: un cuerpo que se va a reventar en seis ticks y "
                        + "otro que se deshace sin cobrar no pueden ser la misma rama a medias");
        assertFalse(branch.contains("discard()"),
                "**y NO se descarta.** Un `discard()` aca apaga el orbe en el aire, que es "
                        + "exactamente el comportamiento que el playtest mando cambiar");
    }

@Test
    @DisplayName("el temblor de camara esta cableado de punta a punta, y las dos explosiones lo comparten")
    void theShakeIsWiredEndToEnd() {
        // **Las dos mitades del cable, y por eso dos archivos.** El orbe dejo de construir el payload
        // a mano cuando todos los temblores se mudaron a `fx.Shake`: ahora lo que hay que afirmar es
        // que el reventon lo **pide** y que el que lo manda lo **construye**. Pedirlo a alguien que
        // no lo construye es la forma nueva del listener huerfano -- el build verde y la camara
        // quieta.
        assertTrue(code().contains("Shake.around("),
                "el reventon no pide ningun temblor: la camara no se entera");
        assertTrue(stripComments(read(SHAKE_HELPER)).contains("CameraShakePayload("),
                "**el que manda los temblores no construye el payload**, asi que pedirlo no hace nada");
        assertTrue(read(NET).contains("CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC"),
                "**el payload existe y nadie lo registra**: el cliente lo recibiria sin saber que "
                        + "hacer con el, que es el silencio exacto de un listener huerfano");
        assertTrue(read(CLIENT).contains("register(CameraShake.class)"),
                "**la clase escucha el evento y nadie la registra.** Es la forma del listener "
                        + "huerfano que ya costo un icono violeta en el arcabuz: el build queda "
                        + "verde y no pasa nada");
        assertTrue(read(SHAKE).contains("ClientConfig.CAMERA_SHAKE.get()"),
                "la camara del orbe tiene que poder apagarse: es un efecto de pantalla y este "
                        + "proyecto trata todos como opt-out");
        assertTrue(read(REACTOR_SHAKE).contains("ClientConfig.CAMERA_SHAKE.get()"),
                "**una sola llave para todo el temblor de camara.** El reactor quedo leyendo la "
                        + "suya, asi que apagar el temblor apagaba uno y dejaba el otro -- y la "
                        + "queja que responde esa llave es \"la camara se mueve sola\", que no sabe "
                        + "cual explosion la movio");
        assertFalse(read(CONFIG).contains("REACTOR_SHAKE"),
                "la llave vieja sigue existiendo con el nombre que mentia: solo el reactor la leia, "
                        + "y su reventon no es el unico que mueve la camara");
    }

// ------------------------------------------------------------------ lectura

    /** El archivo del orbe, sin comentarios. Ver la nota de la clase: es obligatorio aca. */
    private static String code() {
        return stripComments(read(ORB));
    }

private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

private static double number(String source, String name) {
        Matcher matcher = Pattern.compile(Pattern.quote(name) + "\\s*=\\s*([0-9.]+)[dDfF]?;")
                .matcher(source);
        if (!matcher.find()) {
            throw new AssertionError("no encontre la constante " + name);
        }
        return Double.parseDouble(matcher.group(1));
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
