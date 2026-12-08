package com.cortes.combat.client;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.support.SourceCode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los dos dibujos de un guantelete, y los dos nombres con color.
 *
 * <p><b>Lo que atrapa.</b> El sprite plano de los guanteletes se llama {@code *_guantes} y el
 * modelo de la mano {@code *_guantelete}; si el icono no se registra, la ranura sigue dibujando
 * el guante en tres dimensiones y el archivo existe sin que nadie lo lea. Y un color de nombre que
 * se pierde es una promesa del diseno que nadie ve. (o_o)</p>
 */
class FlatIconWiringTest {

    private static final Path MODELS = Path.of("src", "main", "resources", "assets",
            "cortescombat", "models");

    private static String source(String path) {
        return SourceCode.strip(Path.of(path));
    }

    @Test
    @DisplayName("every gauntlet has a flat icon model that names its solo sprite")
    void everyGauntletHasAnIcon() throws IOException {
        for (WeaponMaterial material : WeaponFamily.GUANTES.materialsInOrder()) {
            String name = WeaponFamily.GUANTES.itemName(material);
            Path model = MODELS.resolve(name + "_icon.json");
            assertTrue(Files.isRegularFile(model),
                    "falta " + model + ": la ranura dibuja el modelo 3D en vez del icono");
            String json = Files.readString(model, StandardCharsets.UTF_8);
            assertTrue(json.contains("cortescombat:item/" + name),
                    name + "_icon no nombra su sprite plano");
            assertTrue(json.contains("item/generated"),
                    name + "_icon no es un modelo plano");
        }
        for (String leg : List.of("main", "v120")) {
            String flat = source("src/" + leg + "/java/com/cortes/combat/client/"
                    + "FlatInventoryIcon.java");
            assertTrue(flat.contains("WeaponFamily.GUANTES.materialsInOrder()"),
                    leg + ": los iconos de los guanteletes no se registran");
            assertTrue(flat.contains("iconFor("),
                    leg + ": el mixin no tiene de donde pedir el icono del guantelete");
        }
        String mixin = source("src/main/java/com/cortes/combat/mixin/ArcabuzGuiIconMixin.java");
        assertTrue(mixin.contains("instanceof GloveItem"),
                "el mixin de las ranuras no conoce a los guanteletes");
        assertTrue(mixin.contains("FlatInventoryIcon.iconFor("),
                "el mixin no pide el icono plano del guantelete");
        // **La luz de la ranura, puesta a mano.** `GuiGraphics` elige entre luz plana y de bloque
        // con `usesBlockLight()` del modelo de la MANO, y `weapon/guantes.json` no declara
        // `gui_light`: sin el setup el sprite entra con luz de tres dimensiones y sale a ~56% de su
        // brillo, que es exactamente "los sprites son mas oscuros de lo que realmente son". (o_o)
        assertTrue(mixin.contains("Lighting.setupForFlatItems()"),
                "el icono plano vuelve a dibujarse con la luz del modelo 3D: sale oscuro");
        assertTrue(mixin.contains("Lighting.setupFor3DItems()"),
                "la luz plana no se devuelve: el resto de la GUI queda con la luz equivocada");
        // **Y el buffer se vacia entre las dos.** La luz viaja como uniforme y se aplica al
        // DIBUJAR: restaurarla con el sprite todavia en el buffer lo dibuja oscuro igual. (o_o)
        assertTrue(mixin.contains("endBatch()"),
                "la luz se restaura antes del flush: el icono se dibuja con la luz equivocada");
    }

    @Test
    @DisplayName("the Warden pair and the kit have a name colour of their own")
    void theSpecialNamesAreColoured() {
        for (String leg : List.of("main", "v120")) {
            String glove = source("src/" + leg + "/java/com/cortes/combat/item/GloveItem.java");
            assertTrue(glove.contains("WeaponMaterial.WARDEN") && glove.contains("withStyle("),
                    leg + ": el guantelete del Warden no tiene color de nombre");
        }
        String kit = source("src/main/java/com/cortes/combat/item/CrossbowModuleItem.java");
        assertTrue(kit.contains("KIT_NAME") && kit.contains("withStyle("),
                "el Kit de Mejora no tiene color de nombre");
        String tooltip = source("src/main/java/com/cortes/combat/item/tooltip/CrossbowTooltip.java");
        assertTrue(tooltip.contains("NO_ENCHANTMENTS"),
                "la linea de 'no acepta encantamientos' no tiene su propio color");
        assertTrue(!tooltip.contains("DARK_RED"),
                "la linea volvio al rojo de maldicion: es una regla del arma, no un castigo");
    }
}
