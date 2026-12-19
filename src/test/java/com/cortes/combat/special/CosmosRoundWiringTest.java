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
        assertTrue(beam.contains("muzzleSteam(level, beam.from(), elapsed)")
                        && beam.contains("elapsed % 4"),
                "el vapor del Colimador sigue saliendo en cada tick y tapa la vista");
    }

    @Test
    @DisplayName("tercera persona: arco y ballesta vanilla, cañones al derecho, disparo, icono y eco")
    void theThirdPersonFixesAreWired() throws Exception {
        // **Arco y ballesta de vanilla**: sin perfil de viewmodel el cuerpo no se pisa. (o_o)
        com.cortes.combat.core.weapon.ChargeProfile charges =
                new com.cortes.combat.core.weapon.ChargeProfile(true, 1.0F, 40);
        com.cortes.combat.pose.PoseState bow = new com.cortes.combat.pose.PoseState(
                com.cortes.combat.core.weapon.WeaponProfile.NONE, charges,
                com.cortes.combat.core.weapon.GuardProfile.NONE, false,
                com.cortes.combat.viewmodel.ViewModelInput.of(1.0F, 0.0F),
                com.cortes.combat.viewmodel.ViewModelProfile.NONE);
        assertTrue(com.cortes.combat.pose.PoseSolver.body(bow).isZero(),
                "cargar un arco o una ballesta pisa la pose vanilla con un amague melee");
        // **El culatazo del arcabuz** entra por el canal SHOOT que ya existia. (^_^)
        com.cortes.combat.viewmodel.ViewModelInput shoot =
                com.cortes.combat.viewmodel.ViewModelInput.shooting(1.0F);
        com.cortes.combat.thirdperson.BodyPose rest =
                com.cortes.combat.pose.PoseSolver.body(new com.cortes.combat.pose.PoseState(
                        com.cortes.combat.core.weapon.WeaponProfile.ARCABUZ, charges,
                        com.cortes.combat.core.weapon.GuardProfile.NONE, false,
                        com.cortes.combat.viewmodel.ViewModelInput.RESTING,
                        com.cortes.combat.viewmodel.ViewModelDefaults.of(
                                com.cortes.combat.core.weapon.WeaponProfile.ARCABUZ)));
        com.cortes.combat.thirdperson.BodyPose shot =
                com.cortes.combat.pose.PoseSolver.body(new com.cortes.combat.pose.PoseState(
                        com.cortes.combat.core.weapon.WeaponProfile.ARCABUZ, charges,
                        com.cortes.combat.core.weapon.GuardProfile.NONE, false, shoot,
                        com.cortes.combat.viewmodel.ViewModelDefaults.of(
                                com.cortes.combat.core.weapon.WeaponProfile.ARCABUZ)));
        assertTrue(com.cortes.combat.thirdperson.BodyPoses.recoil(1.0F).rightArmPitch() < 0.0F,
                "el culatazo tiene que subir los brazos");
        assertTrue(shot.rightArmPitch() < rest.rightArmPitch() - 1.0F,
                "el disparo del arcabuz no mueve el hombro en tercera persona");

        // **El cañon al derecho**: el giro final del mixin es sobre Z, no sobre X. (o_o)
        String layer = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "mixin", "GloveInHandLayerMixin.java"));
        assertTrue(layer.contains("Axis.ZP.rotationDegrees(180.0F)")
                        && layer.contains("Axis.XP.rotationDegrees(extraDeg)"),
                "el arma al hombro sigue volteada o no acompania el culatazo");
        String dispatcher = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes",
                "combat", "thirdperson", "BodyPoseDispatcher.java"));
        assertTrue(dispatcher.contains("CrossbowItem.isCharged")
                        && dispatcher.contains("BodyPoses.recoil("),
                "la ballesta no tiene animacion de disparo en tercera persona");
        assertTrue(dispatcher.contains("BowItem") && dispatcher.contains("BodyPoses.bowHold("),
                "el arco en reposo ya no se agarra con ambas manos");

        // **Icono sprite del Colimador nuevo y guanteletes de echo shard.** (^_^)
        String iconMixin = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes",
                "combat", "mixin", "ArcabuzGuiIconMixin.java"));
        assertTrue(iconMixin.contains("FlatInventoryIcon.colimadorIcon()")
                        && iconMixin.contains("ModItems.COLIMADOR"),
                "el Colimador no usa su sprite plano en la ranura");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String icon = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "client",
                    "FlatInventoryIcon.java"));
            assertTrue(icon.contains("colimador_icon") && icon.contains("colimadorIcon()"),
                    leg + ": falta el registro o la puerta del icono del Colimador");
            String gloves = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "data",
                    "GloveRecipes.java"));
            assertTrue(gloves.contains("Items.ECHO_SHARD")
                            && !gloves.contains("Items.NETHERITE_INGOT"),
                    leg + ": los guanteletes del Guardian siguen pidiendo netherite");
        }
        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "models", "colimador_icon.json")),
                "falta el modelo del sprite colimador_icon (junto a arcabuz_icon.json)");
        for (String leg : new String[]{"src/generated/resources/data/cortescombat/recipe",
                "src/generated-1.20.1/resources/data/cortescombat/recipes"}) {
            String json = Files.readString(Path.of(leg, "warden_guantes.json"));
            assertTrue(json.contains("minecraft:echo_shard") && !json.contains("netherite_ingot"),
                    leg + ": el JSON generado de los guanteletes quedo viejo");
        }
    }
}
