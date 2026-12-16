package com.cortes.combat.special;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La ronda del cosmos: nombres animados, receta de la lente, loot raro, zombie legendario,
 * contacto con el residuo y sus roturas, y las particulas del Colimador. (o_o)
 */
class CosmosRoundWiringTest {

    @Test
    @DisplayName("el residuo y el libro usan AnimatedName, y la lente tiene la receta de esquinas")
    void theNamesAndTheLensRecipeAreWired() throws Exception {
        String book = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "WrittenBookNameMixin.java"));
        assertTrue(book.contains("AnimatedName.of(") && book.contains("ManyfoldBook.TITLE"),
                "el libro del Manyfold no usa el nombre animado");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String blocks = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "registry",
                    "ModBlocks.java"));
            assertTrue(blocks.contains("AnimatedNameBlockItem"),
                    leg + ": el item del Residuo Astral no anima su nombre");
            String recipe = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "data",
                    "ColimadorRecipes.java"));
            assertTrue(recipe.contains("\"GAG\"") && recipe.contains("GOLD_NUGGET")
                            && recipe.contains("AMETHYST_SHARD"),
                    leg + ": la lente no sale de pepitas de oro en las esquinas y amatista");
        }
        String json = Files.readString(Path.of("src", "generated", "resources", "data",
                "cortescombat", "recipe", "lente_amatista.json"));
        assertTrue(json.contains("\"GAG\"") && json.contains("gold_nugget")
                && json.contains("amethyst_shard"), "el JSON generado de la lente quedo viejo");
    }

    @Test
    @DisplayName("la Larvikita vive en Stronghold y Mansion, y el zombie es ridiculamente raro")
    void theLootAndTheLegendaryZombie() {
        String loot = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "special", "LarvikitaChestLoot.java"));
        assertTrue(loot.contains("chests/stronghold_corridor")
                        && loot.contains("chests/stronghold_crossing")
                        && loot.contains("chests/stronghold_library")
                        && loot.contains("chests/woodland_mansion"),
                "la Larvikita no apunta al Stronghold y a la Mansion");
        assertFalse(loot.contains("simple_dungeon") || loot.contains("abandoned_mineshaft"),
                "la Larvikita sigue en las mazmorras de cueva");
        assertTrue(LarvikitaChestLoot.CHANCE <= 0.1F, "el loot no es raro");
        assertTrue(LarvikitaZombie.CHANCE > 0.0F && LarvikitaZombie.CHANCE < 0.01F,
                "el zombie no es ridiculamente raro");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String zombie = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "special",
                    "LarvikitaZombieSpawn.java"));
            assertTrue(zombie.contains("NETHERITE_HELMET") && zombie.contains("NETHERITE_CHESTPLATE")
                            && zombie.contains("NETHERITE_LEGGINGS")
                            && zombie.contains("NETHERITE_BOOTS"),
                    leg + ": el zombie no lleva la armadura completa de netherite");
            assertTrue(zombie.contains("KNOCKBACK") && zombie.contains("LarvikitaZombie.KNOCKBACK_LEVEL"),
                    leg + ": la espada no lleva Empuje IV");
            assertTrue(zombie.contains("ModItems.LARVIKITA"), leg + ": falta la Larvikita en la mano");
        }
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java, WrittenBookContent",
            "src/v120/java, CompoundTag"
    })
    @DisplayName("el residuo toca por cualquier lado, rompe de verdad y el rayo echa vapor")
    void theResidueAndTheBeamAreAlive(String leg, String bookApi) {
        String vision = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "client",
                "AstralVisionEffect.java"));
        assertTrue(vision.contains("BlockPos.betweenClosed"),
                leg + ": la vision solo mira la celda de encima");
        String block = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "block",
                "ResiduoAstralBlock.java"));
        assertTrue(block.contains("candidates.add(target)")
                        && block.contains("random.nextInt(candidates.size())"),
                leg + ": el residuo sigue sorteando celdas de aire");
        String beam = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "special", "Colimador.java"));
        assertTrue(beam.contains("muzzleBurst(") && beam.contains("muzzleSteam(")
                        && beam.contains("CAMPFIRE_COSY_SMOKE"),
                "el Colimador no tiene estallido ni vapor en el lente");
    }
}
