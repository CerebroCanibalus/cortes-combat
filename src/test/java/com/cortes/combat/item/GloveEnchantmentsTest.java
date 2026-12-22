package com.cortes.combat.item;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los encantamientos genericos que le quedan bien a los guanteletes. (o_o)
 *
 * <p>En 1.21.1 los eligen los tags de encantamiento; en 1.20.1 la categoria de vanilla solo
 * mira {@code SwordItem}, asi que la lista vive en {@code GloveItem#canApplyAtEnchantingTable}.
 * Las dos patas tienen que ofrecer el mismo set: Unbreaking, Mending, Vanishing, Sharpness,
 * Smite, Bane of Arthropods y Knockback. (⌒‿⌒)</p>
 */
class GloveEnchantmentsTest {

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("no se pudo leer " + file + ": " + e.getMessage(), e);
        }
    }

    private static String code(Path file) {
        return SourceCode.strip(file).replaceAll("\\s+", "");
    }

    /** La pata 1.20.1 enumera los genericos en GloveItem; la 1.21.1 los deja en los tags. (o_o) */
    @Test
    @DisplayName("la pata 1.20.1 permite los genericos en GloveItem")
    void theOldLegListsTheGenericGloveEnchantments() {
        String glove = code(Path.of("src", "v120", "java", "com", "cortes", "combat", "item",
                "GloveItem.java"));
        assertTrue(glove.contains("canApplyAtEnchantingTable(ItemStackstack,Enchantmentenchantment)"),
                "GloveItem 1.20.1 necesita la puerta de Forge para los encantamientos genericos");
        for (String constant : List.of("UNBREAKING", "MENDING", "VANISHING_CURSE", "SHARPNESS",
                "SMITE", "BANE_OF_ARTHROPODS", "KNOCKBACK")) {
            assertTrue(glove.contains("Enchantments." + constant),
                    "falta Enchantments." + constant + " en la lista de GloveItem 1.20.1");
        }
    }

    /** Los dos proveedores de tags y los JSON generados tienen que coincidir. (o_o) */
    @Test
    @DisplayName("los tags de las dos patas meten a todos los guantes en las clases genericas")
    void theGeneratedTagsCoverEveryGlove() {
        List<String> gloveIds = new ArrayList<>();
        for (WeaponMaterial material : WeaponFamily.GUANTES.materialsInOrder()) {
            gloveIds.add("cortescombat:" + WeaponFamily.GUANTES.itemName(material));
        }
        for (String leg : List.of("main", "v120")) {
            String provider = code(Path.of("src", leg, "java", "com", "cortes", "combat", "data",
                    "CortesItemTagProvider.java"));
            assertTrue(provider.contains("tag(shove).addTag(own(\"profile/guantes\"))"),
                    leg + ": shove tiene que incluir #cortescombat:profile/guantes (Knockback)");

            String data = leg.equals("main") ? "src/generated/resources/data"
                    : "src/generated-1.20.1/resources/data";
            String singular = leg.equals("main") ? "item" : "items";
            String folder = "tags";
            for (String cls : List.of("all", "blade")) {
                String json = read(Path.of(data, "cortescombat", folder, singular, "enchantable",
                        cls + ".json"));
                for (String id : gloveIds) {
                    assertTrue(json.contains("\"" + id + "\""),
                            leg + ": " + cls + " no contiene " + id);
                }
            }
            String durability = read(Path.of(data, "minecraft", folder, singular, "enchantable",
                    "durability.json"));
            for (String id : gloveIds) {
                assertTrue(durability.contains("\"" + id + "\""),
                        leg + ": durability no contiene " + id + " (Unbreaking/Mending/Vanishing)");
            }
            String shove = read(Path.of(data, "cortescombat", folder, singular, "enchantable",
                    "shove.json"));
            assertTrue(shove.contains("\"#cortescombat:profile/guantes\""),
                    leg + ": shove.json no referencia #cortescombat:profile/guantes");
        }
    }

    /** El factor de dano x0.8 de los guantes tiene que estar en las dos patas. (o_o) */
    @Test
    @DisplayName("el factor de dano x0.8 de los guantes aplica en las dos patas")
    void bothLegsApplyTheGloveDamageFactor() {
        assertEquals(0.8F, WeaponFamily.GUANTES.damageFactor(), 1.0E-6F);
        for (String leg : List.of("main", "v120")) {
            String glove = code(Path.of("src", leg, "java", "com", "cortes", "combat", "item",
                    "GloveItem.java"));
            assertTrue(glove.contains("family.damageFactor()"),
                    leg + ": GloveItem tiene que aplicar el factor 0.8 de los guantes");
        }
    }

    /** El stack es dos y la receta entrega el par en una pila. (o_o) */
    @Test
    @DisplayName("los guantes apilan de a dos y la receta entrega el par")
    void thePairStillComesFromTheRecipe() {
        assertEquals(2, WeaponFamily.GUANTES.stackSize());
        for (String leg : List.of("main", "v120")) {
            String provider = code(Path.of("src", leg, "java", "com", "cortes", "combat", "data",
                    "CortesRecipeProvider.java"));
            String gloveRecipe = code(Path.of("src", leg, "java", "com", "cortes", "combat", "data",
                    "GloveRecipes.java"));
            assertTrue(provider.contains("family.stackSize()") && !provider.contains("recipeCount()"),
                    leg + ": el proveedor de recetas tiene que usar stackSize()");
            assertTrue(gloveRecipe.contains("stackSize()") && !gloveRecipe.contains("recipeCount()"),
                    leg + ": GloveRecipes tiene que usar stackSize()");
        }
        assertTrue(read(Path.of("src", "generated", "resources", "data", "cortescombat", "recipe",
                        "iron_guantes.json")).contains("\"count\": 2"),
                "la receta generada de 1.21.1 tiene que seguir entregando el par");
        assertTrue(read(Path.of("src", "generated-1.20.1", "resources", "data", "cortescombat",
                        "recipes", "iron_guantes.json")).contains("\"count\": 2"),
                "la receta generada de 1.20.1 tiene que seguir entregando el par");
    }
}
