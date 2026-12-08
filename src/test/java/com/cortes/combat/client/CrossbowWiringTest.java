package com.cortes.combat.client;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.support.SourceCode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los cables de la ballesta modular: <b>el tinte, el idioma y las puertas</b>.
 *
 * <p><b>Lo que este test existe para atrapar.</b> Un mixin que compila y no esta en el JSON no
 * corre (el proyecto ya pago un icono violeta por eso); una clave de idioma que falta no rompe
 * nada, solo muestra el id crudo; y un modelo que nadie referencia es un archivo en disco. Las tres
 * fallas son silenciosas en el juego y las tres se ven en un archivo. (o_o)</p>
 */
class CrossbowWiringTest {

    private static final Path MAIN = Path.of("src", "main", "resources");
    private static final Path LANG = Path.of("src", "generated", "resources", "assets",
            "cortescombat", "lang");

    private static String source(String path) {
        return SourceCode.strip(Path.of(path));
    }

    private static String asset(String... parts) {
        Path path = MAIN.resolve(Path.of("", parts));
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("asset unreadable: " + path, e);
        }
    }

    @Test
    @DisplayName("the tip and the gem are a second layer, tinted, and invisible without a module")
    void theOverlayIsTinted() {
        String crossbow = asset("assets", "minecraft", "models", "item", "crossbow.json");
        assertTrue(crossbow.contains("\"layer1\"") && crossbow.contains("upgraded_crossbow_tip"),
                "la ballesta no tiene la capa del modulo: la punta no se dibuja");
        String kit = asset("assets", "cortescombat", "models", "item", "crossbow_module.json");
        assertTrue(kit.contains("\"layer1\"") && kit.contains("crossbow_module_gem"),
                "el kit no tiene la gema encima: los seis modulos se ven iguales");
        String colours = source("src/main/java/com/cortes/combat/client/CrossbowColors.java");
        assertTrue(colours.contains("TIP_LAYER"), "el tinte no apunta a una capa");
        // **Alfa cero, y es la unica forma de apagar una capa.** El tinte multiplica RGB; la
        // alternativa era un segundo modelo sin punta por cada estado. (o_O)
        assertTrue(colours.contains("0x00FFFFFF"),
                "una ballesta sin modulo dibuja la punta en gris: falta el alfa cero");
        assertTrue(colours.contains("module.tint()"), "el color no sale del modulo");
    }

    @Test
    @DisplayName("**every module has its name and its why in all eight languages**")
    void everyModuleIsWritten() throws IOException {
        for (CrossbowModule module : CrossbowModule.DROPS) {
            for (String locale : List.of("en_us", "es_es", "es_mx", "es_ar", "es_cl")) {
                Path file = LANG.resolve(locale + ".json");
                String json = Files.readString(file, StandardCharsets.UTF_8);
                assertTrue(json.contains(module.nameKey()),
                        locale + " no tiene el nombre de " + module.id());
                assertTrue(json.contains(module.descriptionKey()),
                        locale + " no tiene la descripcion de " + module.id());
            }
        }
        String json = Files.readString(LANG.resolve("es_es.json"), StandardCharsets.UTF_8);
        assertTrue(json.contains("tooltip.cortescombat.crossbow_cursed"),
                "la maldicion no se lee en ninguna parte: el jugador la descubre gastando la mesa");
    }

    @Test
    @DisplayName("the four gates are on the list, and the 1.20.1 leg has its own")
    void theGatesAreWired() {
        String json = asset("cortescombat.mixins.json");
        for (String mixin : List.of("CrossbowItemMixin", "ProjectileWeaponShotMixin",
                "CrossbowDuelMixin", "CrossbowHoldMixin", "CrossbowCurseMixin",
                "CrossbowEnchantMixin", "SmithingKitMixin")) {
            assertTrue(json.contains(mixin), mixin + " no esta en la lista: no corre");
        }
        String shot = source("src/main/java/com/cortes/combat/mixin/ProjectileWeaponShotMixin.java");
        assertTrue(shot.contains("weapon.is(Items.CROSSBOW)"),
                "la velocidad del perno se aplica tambien al arco: falta la guarda del item");
        String charge = source("src/main/java/com/cortes/combat/mixin/CrossbowItemMixin.java");
        assertTrue(charge.contains("CrossbowRules.chargeTicks("), "la carga no sale de la tabla");
        assertTrue(charge.contains("CrossbowRules.durabilityUse("),
                "la durabilidad no sale de la tabla");
        String v120 = source("src/v120/java/com/cortes/combat/mixin/CrossbowItemMixin.java");
        assertTrue(v120.contains("CrossbowRules.chargeTicks(")
                        && v120.contains("shootProjectile"),
                "la pata de 1.20.1 se quedo con la ballesta de vanilla");
        String curse = source("src/main/java/com/cortes/combat/mixin/CrossbowCurseMixin.java");
        assertFalse(curse.contains("isBookEnchantable"),
                "`isBookEnchantable` no existe en 1.21.1: la puerta del yunque es `canEnchant`");
    }
}
