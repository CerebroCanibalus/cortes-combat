package com.cortes.combat.warden;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El 30 % extra de escucha del Warden y de los sculk: el factor, los dos radios enteros y el
 * cableado en las dos patas. (o_o)
 */
class SculkHearingTest {

    private static String text(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("archivo ilegible: " + path, e);
        }
    }

    private static String source(Path path) {
        return com.cortes.combat.support.SourceCode.strip(path);
    }

    @ParameterizedTest(name = "{0} bloques -> {1}")
    @CsvSource({"8, 11", "16, 21"})
    @DisplayName("**el radio entero se redondea para arriba para dar el 30 % o mas**")
    void theListenerRadiusRoundsUp(int base, int expected) {
        assertEquals(expected, SculkHearing.listenerRadius(base),
                base + " tiene que crecer un 30 % y no quedarse corto");
        assertTrue(SculkHearing.listenerRadius(base) >= base * 1.30D,
                "el redondeo para abajo seria menos de un 30 %");
    }

    @Test
    @DisplayName("**el Warden sube de 32 a 41,6 en el diseno y en las dos configs**")
    void theWardenHearingIsThirtyPercentFurther() {
        assertEquals(1.30D, SculkHearing.MULTIPLIER, 1.0E-9);
        assertEquals(41.6D, WardenTuning.DESIGN.hearingBlocks(), 1.0E-9,
                "el diseno del Warden no incluye el 30 %");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenHearing\", 41.6D"),
                    leg + ": el TOML del server no sube el radio de escucha del Warden");
        }
    }

    @Test
    @DisplayName("**los cinco listeners de sculk y el Warden estan en el mixin y en las dos listas**")
    void theSculkListenersAreScaledOnBothLegs() {
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "SculkHearingMixin.java"));
        for (String target : new String[] {
                "Warden$VibrationUser",
                "SculkSensorBlockEntity$VibrationUser",
                "CalibratedSculkSensorBlockEntity$VibrationUser",
                "SculkShriekerBlockEntity$VibrationUser" }) {
            assertTrue(mixin.contains(target),
                    "el mixin no escala el listener " + target);
        }
        assertTrue(mixin.contains("method = \"getListenerRadius\"")
                        && mixin.contains("SculkHearing.listenerRadius("),
                "el mixin no escala la respuesta de getListenerRadius");
        String catalyst = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "SculkCatalystHearingMixin.java"));
        assertTrue(catalyst.contains("SculkCatalystBlockEntity$CatalystListener")
                        && catalyst.contains("SculkHearing.listenerRadius("),
                "el catalizador de sculk tiene que escalar su radio en su propio mixin");
        for (String leg : new String[] { "main", "v120" }) {
            String json = text(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(json.contains("\"SculkHearingMixin\""),
                    leg + ": el mixin del oido no esta en cortescombat.mixins.json");
            assertTrue(json.contains("\"SculkCatalystHearingMixin\""),
                    leg + ": el mixin del catalizador no esta en cortescombat.mixins.json");
        }
    }
}
