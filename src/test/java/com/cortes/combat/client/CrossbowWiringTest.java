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
 * Los cables de la ballesta modular: <b>el tinte, el idioma, las puertas y la plantilla</b>.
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
    @DisplayName("the tip, the gem and the template are tinted layers, invisible without a module")
    void theOverlayIsTinted() {
        String crossbow = asset("assets", "minecraft", "models", "item", "crossbow.json");
        assertTrue(crossbow.contains("\"layer1\"") && crossbow.contains("upgraded_crossbow_tip"),
                "la ballesta no tiene la capa del modulo: la punta no se dibuja");
        assertTrue(crossbow.contains("\"layer2\"") && crossbow.contains("crossbow_level"),
                "la ballesta no tiene la capa del nivel: el refuerzo no se ve en el arma");
        String kit = asset("assets", "cortescombat", "models", "item", "crossbow_module.json");
        assertTrue(kit.contains("\"layer1\"") && kit.contains("crossbow_module_gem"),
                "el kit no tiene la gema encima: los diez modulos se ven iguales");
        String template = asset("assets", "cortescombat", "models", "item", "crossbow_template.json");
        assertTrue(template.contains("crossbow_template_level"),
                "la plantilla no tiene su propia capa de nivel encima (separada de la del arma)");
        assertFalse(template.contains("item/crossbow_level"),
                "la plantilla usa el sprite de nivel del arma: son dos sprites distintos");
        assertTrue(Files.exists(MAIN.resolve(Path.of("assets", "cortescombat", "textures", "item",
                        "crossbow_template_level.png"))),
                "falta el PNG de la capa de nivel de la plantilla");
        String colours = source("src/main/java/com/cortes/combat/client/CrossbowColors.java");
        assertTrue(colours.contains("TIP_LAYER"), "el tinte no apunta a una capa");
        assertTrue(colours.contains("LEVEL_LAYER"), "el tinte no apunta a la capa del nivel");
        assertTrue(colours.contains("0x00FFFFFF"),
                "una ballesta sin modulo dibuja la punta en gris: falta el alfa cero");
        assertTrue(colours.contains("module.tint()"), "el color no sale del modulo");
        assertTrue(colours.contains("WeaponData.crossbowLevel(")
                        && colours.contains("CrossbowReinforcement.color"),
                "la ballesta no tinta la capa de su nivel (ni la apaga sin plantilla)");
        assertTrue(colours.contains("templateLevel") && colours.contains("CrossbowReinforcement.color"),
                "la plantilla no tinta su capa de nivel con el color de su nivel");
    }

    @Test
    @DisplayName("every module and the template are written in all locales")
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
        String es = Files.readString(LANG.resolve("es_es.json"), StandardCharsets.UTF_8);
        assertTrue(es.contains("tooltip.cortescombat.crossbow_cursed"),
                "la maldicion no se lee en ninguna parte");
        assertTrue(es.contains("item.cortescombat.crossbow_template")
                        && es.contains("tooltip.cortescombat.template.desc")
                        && es.contains("tooltip.cortescombat.crossbow_level"),
                "falta el texto de la plantilla");
        assertFalse(es.contains("message.cortescombat.totem_pickup"),
                "el totem volvio a ser traducible: la frase es NO TRADUCIDA y va literal");
        assertTrue(es.contains("El arma que llevas ocupa ambas manos")
                        && es.contains("\u2298 El arma que llevas ocupa ambas manos"),
                "el aviso de dos manos no dice la frase con su simbolo");
    }

    @Test
    @DisplayName("the gates are on the list, and both legs keep the same rules")
    void theGatesAreWired() {
        String json = asset("cortescombat.mixins.json");
        for (String mixin : List.of("CrossbowItemMixin", "ProjectileWeaponShotMixin",
                "CrossbowDuelMixin", "CrossbowHoldMixin", "CrossbowCurseMixin",
                "CrossbowEnchantMixin", "SmithingKitMixin", "AbstractArrowBounceMixin",
                "AbstractArrowCrossbowMixin")) {
            assertTrue(json.contains(mixin), mixin + " no esta en la lista: no corre");
        }
        String shot = source("src/main/java/com/cortes/combat/mixin/ProjectileWeaponShotMixin.java");
        assertTrue(shot.contains("weapon.is(Items.CROSSBOW)"),
                "la velocidad del perno se aplica tambien al arco: falta la guarda del item");
        assertTrue(shot.contains("scheduleRepeat"), "la rafaga secuencial no se programa");
        assertTrue(shot.contains("addCooldown") && shot.contains("repetitionLockTicks("),
                "la rafaga no traba la recarga mientras dispara en 1.21.1");
        String charge = source("src/main/java/com/cortes/combat/mixin/CrossbowItemMixin.java");
        assertTrue(charge.contains("CrossbowRules.chargeTicks("), "la carga no sale de la tabla");
        assertTrue(charge.contains("CrossbowRules.durabilityUse("),
                "la durabilidad no sale de la tabla");
        assertTrue(charge.contains("WeaponCrossbow.levelOf("), "la plantilla no entra al perno");
        assertTrue(charge.contains("crouchDamageMultiplier("), "el agachado del Sigilo no se aplica");
        String v120 = source("src/v120/java/com/cortes/combat/mixin/CrossbowItemMixin.java");
        assertTrue(v120.contains("CrossbowRules.chargeTicks(")
                        && v120.contains("scheduleRepeat")
                        && v120.contains("addCooldown")
                        && v120.contains("repetitionLockTicks(")
                        && v120.contains("WeaponCrossbow.levelOf("),
                "la pata de 1.20.1 se quedo con la ballesta de vanilla");
        String curse = source("src/main/java/com/cortes/combat/mixin/CrossbowCurseMixin.java");
        assertFalse(curse.contains("isBookEnchantable"),
                "`isBookEnchantable` no existe en 1.21.1: la puerta del yunque es `canEnchant`");
        String recipe = source("src/main/java/com/cortes/combat/core/crafting/CrossbowKitRecipe.java");
        assertTrue(recipe.contains("CrossbowTemplateItem.levelOf(")
                        && recipe.contains("WeaponData.crossbowLevel("),
                "la receta no sube el nivel ni comprueba que no degrade");
        String arrow = source("src/main/java/com/cortes/combat/mixin/AbstractArrowCrossbowMixin.java");
        assertTrue(arrow.contains("SynchedEntityData.defineId(AbstractArrow.class"),
                "los accesores tienen que definirse en el <clinit> de AbstractArrow (campos del mixin)");
        assertFalse(arrow.contains("CrossbowArrowData"),
                "definir los accesores en otra clase rompe la flecha con ArrayIndexOutOfBounds");
        String arrow120 = source("src/v120/java/com/cortes/combat/mixin/AbstractArrowCrossbowMixin.java");
        assertTrue(arrow120.contains("SynchedEntityData.defineId(AbstractArrow.class")
                        && !arrow120.contains("CrossbowArrowData"),
                "la pata 1.20.1 repite la trampa del defineId fuera de la clase de la flecha");
        String rope = source("src/main/java/com/cortes/combat/client/CrossbowRopeRenderer.java");
        assertTrue(rope.contains("RenderType.leash(") && rope.contains("CrossbowArrowSync"),
                "la cuerda del Arpon no dibuja con el material de leash");
        String impacts = source("src/main/java/com/cortes/combat/ranged/CrossbowImpacts.java");
        assertTrue(impacts.contains("TAG_CARNADA") && impacts.contains("spawnFloatingTotem")
                        && impacts.contains("CrossbowRules.detonatorSelfDamage("),
                "faltan los impactos nuevos (carnada, totem, retroceso)");
        assertTrue(impacts.contains("CrossbowTasks.after(") && !impacts.contains("new TickTask"),
                "las tareas diferidas tienen que ir por el reloj de verdad (TickTask corre en el acto)");
        assertTrue(impacts.contains("HarpoonPull.tick(") && impacts.contains("HarpoonPull.attach(")
                        && impacts.contains("CrossbowRules.detonatorInRange(")
                        && impacts.contains("CrossbowRules.lureAnimalDamage(")
                        && impacts.contains("invulnerableTime = 0")
                        && impacts.contains("heldStealthLevel("),
                "faltan los cables nuevos de impactos (arpon, detonante, senuelo, rafaga, sigilo)");
        assertTrue(impacts.contains("TOTEM_MESSAGE")
                        && impacts.contains("Non fuyades, cobardes y viles criaturas")
                        && impacts.contains("Component.literal(")
                        && impacts.contains("ChatFormatting.GOLD")
                        && impacts.contains("ChatFormatting.BOLD"),
                "el mensaje del totem perdio la frase NO TRADUCIDA, el dorado o la negrita");
        String impacts120 = source("src/v120/java/com/cortes/combat/ranged/CrossbowImpacts.java");
        assertTrue(impacts120.contains("Non fuyades, cobardes y viles criaturas")
                        && impacts120.contains("ChatFormatting.GOLD")
                        && impacts120.contains("ChatFormatting.BOLD"),
                "la pata 1.20.1 perdio el mensaje del totem");
        String hands = source("src/main/java/com/cortes/combat/hands/Hands.java");
        assertTrue(hands.contains("displayClientMessage(") && hands.contains("ChatFormatting.RED")
                        && hands.contains(", true);"),
                "el aviso de dos manos no es un subtitulo rojo");
        for (String leg : List.of("src/main/java", "src/v120/java")) {
            String items = source(leg + "/com/cortes/combat/registry/ModItems.java");
            assertTrue(items.contains(".stacksTo(8)"),
                    leg + ": los kits de mejora no apilan hasta 8");
        }
        assertTrue(impacts120.contains("CrossbowTasks.after(")
                        && !impacts120.contains("new TickTask")
                        && impacts120.contains("HarpoonPull.tick(")
                        && impacts120.contains("detonatorInRange(")
                        && impacts120.contains("lureAnimalDamage(")
                        && impacts120.contains("invulnerableTime = 0")
                        && impacts120.contains("LivingAttackEvent"),
                "la pata 1.20.1 se quedo sin los cables nuevos (o con TickTask)");
        String bounce = source("src/main/java/com/cortes/combat/mixin/AbstractArrowBounceMixin.java");
        assertTrue(bounce.contains("inGround = false") && bounce.contains("cc$incoming")
                        && bounce.contains("cc$incomingEntity") && bounce.contains("WeaponCrossbow.moduleOf(arrow)"),
                "el Rebote no espeja en el cliente, no deshace el clavado o no hereda la velocidad");
        String ropeClient = source("src/main/java/com/cortes/combat/client/CrossbowRopeRenderer.java");
        String rope120 = source("src/v120/java/com/cortes/combat/client/CrossbowRopeRenderer.java");
        assertTrue(ropeClient.contains("sync.ccRope()") && rope120.contains("sync.ccRope()"),
                "la cuerda del Arpon no obedece el estado sincronizado");
        String trail = source("src/main/java/com/cortes/combat/client/ProjectileTrail.java");
        assertTrue(trail.contains("isSilent("), "el Sigilo sigue dejando estela");
        String chargeMain = source("src/main/java/com/cortes/combat/mixin/CrossbowItemMixin.java");
        assertTrue(chargeMain.contains("quietShot") && chargeMain.contains("moduleOf(projectile).silent()"),
                "el Sigilo sigue sonando al disparar en 1.21.1");
        String weapon = source("src/main/java/com/cortes/combat/ranged/WeaponCrossbow.java");
        assertTrue(weapon.contains("heldStealthLevel(") && weapon.contains("ccSetRope("),
                "faltan el Sigilo en la mano o la cuerda en WeaponCrossbow");
        String harpoon = source("src/main/java/com/cortes/combat/ranged/HarpoonPull.java");
        assertTrue(harpoon.contains("HARPOON_PULL_MAX_TICKS") && harpoon.contains("selfPullSpeed(")
                        && harpoon.contains("setRope(") && harpoon.contains("isShiftKeyDown(")
                        && harpoon.contains("LEASH_KNOT_BREAK") && harpoon.contains("LEASH_KNOT_PLACE")
                        && harpoon.contains("ParticleTypes.CRIT")
                        && harpoon.contains("HARPOON_RELEASE_CARRY"),
                "el tiron del Arpon no tiene tope, agachado, rotura, sonido o momentum");
    }
}
