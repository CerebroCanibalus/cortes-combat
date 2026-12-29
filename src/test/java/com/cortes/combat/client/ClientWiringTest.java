package com.cortes.combat.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.cortes.combat.support.SourceCode;
import com.cortes.combat.ranged.CrossbowModule;
import java.util.List;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.item.WeaponFamily;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Los guards de cableado de `com/cortes/combat/client`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class ClientWiringTest {

private static final Path MAIN_PROPS = Path.of("src", "main", "java", "com", "cortes",
            "combat", "client", "ArcabuzModelProperties.java");

private static final Path V120_PROPS = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "client", "ArcabuzModelProperties.java");

private static final Path V120_ICON = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "client", "FlatInventoryIcon.java");

private static final Path V120_CLIENT = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "client", "CortesCombatClient.java");

private static final Path MIXIN = Path.of("src", "main", "java", "com", "cortes", "combat",
            "mixin", "ArcabuzGuiIconMixin.java");

/** El archivo sin comentarios: los javadocs de estas clases NOMBRAN lo prohibido. */
    private static String code(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }

private static String code_arcabuzPoseWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

private static final Path WHIZZ = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "ArrowWhizz.java");

private static final Path SWING = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "SwingInputHandler.java");

private static final Path OFFHAND = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "OffhandSwing.java");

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

private static final Path MODELS = Path.of("src", "main", "resources", "assets",
            "cortescombat", "models");

private static String code_gloveWornWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("the gauntlet is redrawn in the arm's frame, in both legs")
    void theGauntletRidesTheArm() throws IOException {
        Path mixin = Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "GloveInHandLayerMixin.java");
        assertTrue(Files.isRegularFile(mixin), "falta el mixin del guante en la mano");
        String body = code_gloveWornWiring(mixin.toString());
        // La forma exacta de la anotacion cambia (la prioridad 1500 es parte del arreglo de
        // convivencia con mods de viewmodel), lo que no cambia es el objetivo. (o_o)
        assertTrue(body.contains("@Mixin(ItemInHandLayer.class)")
                        || body.contains("@Mixin(value=ItemInHandLayer.class,priority="),
                "el mixin no apunta a la capa que dibuja el item en la mano");
        assertTrue(body.contains("renderArmWithItem"), "el punto de inyeccion no es el de la mano");
        // **No estatico**: Forge 1.20.1 trae Mixin 0.8.5 y ahi el handler de un @Redirect tiene
        // que coincidir en `static` con el metodo objetivo (renderArmWithItem es de instancia).
        // (o_o)
        assertTrue(body.contains("privatevoidcortescombat$wornInsteadOfHeld(")
                        && !body.contains("privatestaticvoidcortescombat$wornInsteadOfHeld("),
                "**el handler del guante no puede ser static**: en Mixin 0.8.5 (Forge 1.20.1)"
                        + " un @Redirect estatico a renderArmWithItem es InvalidInjectionException"
                        + " al arrancar el cliente");
        assertTrue(body.contains("instanceofGloveItem"),
                "el mixin no distingue al guantelete: reescribiria todas las armas");
        // Los tres numeros que definen el marco del brazo: el hombro, la mano y el giro del puno.
        assertTrue(body.contains("9.0F/16.0F"),
                "la pieza no se apoya en la mano: sigue flotando delante de la palma");
        assertTrue(body.contains("rotationDegrees(180.0F)"),
                "**el puno tiene que girar**: su extremo vive en -Y, sin el giro apunta al hombro");
        // **Y la mano izquierda da media vuelta sobre el eje del brazo.** El espejo de vanilla
        // niega `x`, `Ry` y `Rz`; este marco propio no tiene Y ni Z que negar, asi que sin el giro
        // las dos manos salian con el pulgar del MISMO lado (el bug del playtest). (o_o)
        assertTrue(body.contains("Axis.YP.rotationDegrees(180.0F)") && body.contains("if(leftHand)"),
                "la mano izquierda no se espeja: los dos guanteletes apuntan al mismo lado");
        // Las dos patas registran el mixin en el lado cliente.
        for (String leg : List.of("main", "v120")) {
            Path config = Path.of("src", leg, "resources", "cortescombat.mixins.json");
            String json = Files.readString(config, StandardCharsets.UTF_8);
            assertTrue(json.contains("\"GloveInHandLayerMixin\""),
                    leg + ": el mixin no esta registrado: el guante se sigue agarrando");
        }
    }

@Test
    @DisplayName("third person is identity in the model and in the converter")
    void theThirdPersonFrameIsIdentity() throws IOException {
        // **Dos archivos y el generador.** Si el JSON queda en identidad pero el conversor sigue
        // emitiendo el empujon, la proxima regeneracion deshace el arreglo en silencio. (o_o)
        for (String name : List.of("guantes", "guantes_warden")) {
            Path model = Path.of("src", "main", "resources", "assets", "cortescombat", "models",
                    "weapon", name + ".json");
            String json = Files.readString(model, StandardCharsets.UTF_8);
            for (String hand : List.of("thirdperson_righthand", "thirdperson_lefthand")) {
                int at = json.indexOf("\"" + hand + "\"");
                assertTrue(at > 0, name + ": falta " + hand);
                String block = json.substring(at, Math.min(json.length(), at + 260));
                assertTrue(block.contains("\"translation\""),
                        name + ": " + hand + " no declara traslacion");
                String tail = block.substring(block.indexOf("\"translation\""));
                assertTrue(tail.replaceAll("\\s+", "").startsWith("\"translation\":[0.0,0.0,0.0]"),
                        name + ": " + hand + " empuja el guante fuera de la mano (tiene que ser "
                                + "identidad; el marco lo pone el mixin sobre el brazo)");
            }
        }
        String converter = Files.readString(Path.of("tools", "bbmodel-to-json.py"),
                StandardCharsets.UTF_8);
        assertTrue(converter.contains("\"thirdperson_righthand\": display_entry((0.0, 0.0, 0.0), "
                        + "(0.0, 0.0, 0.0), 1.0)"),
                "el conversor volvio a emitir la traslacion de tercera persona: regenerar rompe "
                        + "el guante puesto");
    }

private static final String[] KEYS = {
            "combatCrosshair", "cooldownBrackets", "guardOrbs", "chargeBar", "crosshairSize",
            "crosshairColor", "crosshairAimColor", "bracketColor", "chargeBarColor",
            "arcaneBarColor", "crosshairShake", "hideWhenIdle", "hideIdleTicks",
            "hideCrosshairWhenIdle", "reactiveCrosshair", "crosshairLookTicks",
            "crosshairImpactTicks", "hideCrosshairWhenAiming",
            // **El preview a distancia**, las ocho llaves del plan: maestro, ajenos, puntos,
            // disco, dos alphas, alcance y separacion. (^_^)
            "projectilePreview", "projectilePreviewOthers", "projectilePreviewDots",
            "projectilePreviewDisc", "projectilePreviewAlpha", "projectilePreviewOthersAlpha",
            "projectilePreviewMaxBlocks", "projectilePreviewDotSpacing",
            "projectilePreviewColor", "projectilePreviewTargetColor",
            "projectilePreviewOthersColor",
            // **El rastro de las flechas y los previews por arma** (17septies). (o_o)
            "arrowTrail", "arrowTrailAlpha", "arrowTrailEnchanted",
            "crossbowPreview", "crossbowNearBlocks", "arcabuzPreview", "arcabuzPreviewAlpha",
    }

    ;

private static final Path MAIN_CONFIG = Path.of("src", "main", "java", "com", "cortes",
            "combat", "config", "ClientConfig.java");

private static final Path V120_CONFIG = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "config", "ClientConfig.java");

/** Los argumentos de la llamada al reloj, y nada mas. */
    private static String activityCall(String body) {
        int start = body.indexOf("HudIdle.onTick(");
        assertTrue(start >= 0, "no hay llamada al reloj de inactividad");
        int end = body.indexOf(");", start);
        assertTrue(end > start, "la llamada al reloj esta sin cerrar");
        return body.substring(start, end);
    }

private static Path layer(String leg, String file) {
        Path path = Path.of("src", leg, "java", "com", "cortes", "combat", "client", file);
        assertTrue(Files.exists(path), "falta " + path);
        return path;
    }

/** El archivo sin comentarios: los javadocs de estas clases nombran las llaves. */
    private static String code_hudConfigWiring(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }

private static final Path V120_ROOT = Path.of("src", "v120", "java", "com", "cortes",
            "combat");

private static final Path MAIN_ROOT = Path.of("src", "main", "java", "com", "cortes",
            "combat");

@Test
    @DisplayName("every leftover playtest trace is behind the debug switch")
    void theLeftoverTracesAreGated() {
        record Site(Path file, String needle, String guard) {
        }
        Site[] sites = {
                new Site(V120_ROOT.resolve("guard/GuardHandler.java"), "[guardia] golpe",
                        "CombatTrace.on()"),
                new Site(V120_ROOT.resolve("guard/GuardHandler.java"), "[guardia] mis-swing",
                        "CombatTrace.on()"),
                new Site(V120_ROOT.resolve("guard/GuardHandler.java"), "[guardia] cobro",
                        "CombatTrace.on()"),
                new Site(MAIN_ROOT.resolve("particle/CurarOnHeal.java"), "[curar]",
                        "CombatTrace.on()"),
                new Site(MAIN_ROOT.resolve("special/SpecialHandler.java"), "[pala]",
                        "CombatTrace.on()"),
                new Site(MAIN_ROOT.resolve("special/SpecialCharges.java"), "[carga]",
                        "CombatTrace.on()"),
                new Site(MAIN_ROOT.resolve("enchant/GoldEnchantmentHandler.java"), "[frenzy]",
                        "CombatTrace.on()"),
        };
        for (Site site : sites) {
            String body = code_perfWiring(site.file());
            int at = body.indexOf(site.needle());
            assertTrue(at >= 0, site.file() + " no tiene la traza " + site.needle());
            String before = body.substring(Math.max(0, at - 260), at);
            assertTrue(before.contains(site.guard()),
                    site.file() + " loguea '" + site.needle() + "' sin preguntar " + site.guard()
                            + ": una linea de log en el camino del combate, en cada golpe");
        }
        // **El flash de dano fue la excepcion: no se apago, se borro.** Sus dos lineas caian una
        // por frame y por cuerpo herido (cientos de KB por pelea) y no diagnosticaban nada que el
        // propio efecto no mostrara. El guard es ahora la AUSENCIA. (o_o)
        for (Path file : new Path[]{MAIN_ROOT.resolve("mixin/LivingEntityOverlayMixin.java"),
                MAIN_ROOT.resolve("mixin/LivingEntityRenderMixin.java")}) {
            String body = code_perfWiring(file);
            assertFalse(body.contains("[flash]") || body.contains("[flash/bar]"),
                    file + " volvio a loguear el flash por frame: se borro a proposito");
        }
        // **Los diagnosticos de arcabuz, lunge y sonico pasan por `diag(...)`.** Un servidor
        // publico reporto la consola llena de `[arcabuz] held=...` en cada press y release: un solo
        // `LOG.info` por archivo (el del helper) y el helper detras de `CombatTrace.on()`. (o_o)
        for (String rel : List.of("special/Arcabuz.java", "special/Lunge.java",
                "special/WardenSonicHandler.java", "client/WardenSonicClient.java")) {
            String body = code_perfWiring(MAIN_ROOT.resolve(rel));
            int infoCalls = body.split("LOG\\.info\\(", -1).length - 1;
            assertTrue(infoCalls == 1 && body.contains("CombatTrace.on()"),
                    rel + ": los diagnosticos tienen que pasar por diag() (CombatTrace.on()) y no"
                            + " loguear INFO directo (" + infoCalls + " LOG.info)");
        }
    }

/** El archivo sin comentarios: estas lineas de traza se nombran en sus propios comentarios. */
    private static String code_perfWiring(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }

private static String code_previewWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("the line renderer exists on both legs, with one draw call")
    void theRendererExistsOnBothLegs() {
        for (String leg : List.of("main", "v120")) {
            Path renderer = Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "ProjectilePreviewRenderer.java");
            assertTrue(Files.exists(renderer), "falta " + renderer);
            String body = code_previewWiring(renderer.toString());
            assertTrue(body.contains("RenderType.lines()"),
                    leg + ": **el preview tiene que ser lineas**, no quads con textura");
            assertTrue(body.contains("endBatch(RenderType.lines())"),
                    leg + ": las lineas se quedan sin cerrar");
            assertTrue(body.contains("Stage.AFTER_TRANSLUCENT_BLOCKS"),
                    leg + ": la etapa del render no es la del cono de debug");

            String client = code_previewWiring("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CortesCombatClient.java");
            assertTrue(client.contains("register(ProjectilePreviewRenderer.class)"),
                    leg + ": **nadie registra el renderer**: la linea no se dibuja nunca");
        }
    }

@Test
    @DisplayName("each ranged weapon gets the preview that matches its shot")
    void eachWeaponGetsItsOwnPreview() {
        String preview = code_previewWiring("src/main/java/com/cortes/combat/client/ProjectilePreview.java");
        assertTrue(preview.contains("CrossbowItem.isCharged("), "la ballesta no tiene su fuente");
        // **Las dos manos son fuente, y agacharse enciende el visualizador.** Los dos pedidos del
        // playtest: la offhand no dibujaba nada, y no habia forma de pedir la linea a voluntad. (o_o)
        assertTrue(preview.contains("getOffhandItem()"),
                "la ballesta de la offhand no tiene fuente: su visualizador no existe");
        assertTrue(preview.contains("isShiftKeyDown()"),
                "agacharse no enciende el visualizador de la ballesta");
        // **La velocidad del perno sale de la tabla y no de una constante.** El alcance ES la
        // velocidad, y el modulo la mueve: una constante en el preview dibujaria un tiro que el
        // server no hace. (o_o)
        assertTrue(preview.contains("CrossbowRules.boltSpeed("),
                "la ballesta no usa la velocidad del perno que el server cobra");
        assertTrue(preview.contains("WeaponData.crossbowModule("),
                "el preview de la ballesta no sabe que modulo lleva");
        assertTrue(preview.contains("CrosshairPresence.shown()"),
                "la ballesta se dibuja fuera de combate: el pedido era lo contrario");
        // **La puerta completa.** El reloj de la mira ya no lo enciende apuntar un arma a
        // distancia (ver `CombatAim#combatAiming`), y las dos excepciones del dueno son la
        // cercania y el perno que pasaria cerca de un cuerpo. (o_o)
        assertTrue(preview.contains("nearEnemy") && preview.contains("nearBody"),
                "la ballesta perdio sus dos excepciones: fuera de combate no se desoculta nunca");
        // **Una linea por mano.** Con una ballesta en cada una, el pedido fue ver las DOS, y eso
        // exige dos geometrias: una sola no se puede dibujar dos veces con dos colores y dos fades.
        // (^_^)
        assertTrue(preview.contains("newLine(false)") && preview.contains("newLine(true)"),
                "las dos manos comparten la misma linea: una pisa a la otra");
        assertTrue(preview.contains("chargedCrossbow(main)") && preview.contains("chargedCrossbow(off)"),
                "solo una mano construye su perno: con dos ballestas falta una linea");
        for (String leg : List.of("main", "v120")) {
            String renderer = code_previewWiring("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectilePreviewRenderer.java");
            assertTrue(renderer.contains("for(ProjectilePreview.Ownown:ProjectilePreview.own())"),
                    leg + ": el renderer dibuja una sola linea, no las de las dos manos");
        }
        assertTrue(preview.contains("enemyWithin(player,ClientConfig.crossbowNearBlocks())"),
                "la cercania que desoculta la ballesta no esta configurada");
        assertTrue(preview.contains("ArcabuzFuseState.chamberVisible()"), "el arcabuz no se detecta");
        assertTrue(preview.contains("ConeTargeting.allInCone("),
                "el arcabuz no sabe sobre que cuerpos dibujar");
        assertTrue(preview.contains("ConeTargeting.allInCone(player,reach,false)"),
                "el preview exige linea de vista y el DISPARO no: pinta menos blancos de los que "
                        + "el tiro golpea");
        assertTrue(preview.contains(".shotReach()"),
                "el preview mide el cono de mele en vez del cono del disparo");
        assertTrue(preview.contains("ArcabuzShot.MAX_TARGETS"),
                "el dibujo no respeta el tope del disparo");
        assertTrue(preview.contains("MUNGUS_SPEED") && preview.contains("MUNGUS_GRAVITY"),
                "Mungus no dibuja el arco de SU proyectil");
        for (String leg : List.of("main", "v120")) {
            String renderer = code_previewWiring("src/" + leg + "/java/com/cortes/combat/client/"
                    + "ProjectilePreviewRenderer.java");
            assertTrue(renderer.contains("ProjectilePreview.targets()"),
                    leg + ": el renderer no dibuja los aros del arcabuz");
            assertTrue(renderer.contains("arcabuzPreviewAlpha()"),
                    leg + ": los cuadrados no tienen su alpha propio");
            assertTrue(renderer.contains("square(lines,pose,left,up"),
                    leg + ": el arcabuz volvio al aro: el pedido era un cuadrado parpadeante");
            assertTrue(renderer.contains("blink"),
                    leg + ": el cuadrado no parpadea");
            // **El parpadeo es de color y no de alpha.** El pedido fue explicito: el marco se
            // mantiene visible y lo que late es el tono. Si el alpha vuelve a multiplicar al
            // `blink`, el cuadrado titila y se apaga, que es el bug que esto arregla. (o_o)
            assertTrue(renderer.contains("arcabuzPreviewAlpha()*ProjectilePreview.ownFade();"),
                    leg + ": el alpha del cuadrado volvio a titilar; el parpadeo tiene que ser de "
                            + "color");
            // **Y el marco sale del cuerpo.** Un `TARGET_SQUARE` de vuelta en el renderer es el
            // cuadrado fijo que tapaba al slime. (o_o)
            assertTrue(renderer.contains("target[3]"),
                    leg + ": el tamano del marco volvio a ser una constante");
        }
    }

private static String code_projectileTrailWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (Exception e) {
            throw new AssertionError("source unreadable: " + path, e);
        }
    }

@Test
    @DisplayName("the vanilla crit trail is cancelled on both legs, and at the right call")
    void theVanillaTrailIsCancelled() {
        for (String leg : List.of("main", "v120")) {
            String config = read(Path.of("src", leg, "resources",
                    "cortescombat.mixins.json"));
            assertTrue(config.contains("\"ArrowCritTrailMixin\""),
                    leg + ": el mixin del rastro no esta en la config de mixins");
        }
        String mixin = code_projectileTrailWiring("src/main/java/com/cortes/combat/mixin/ArrowCritTrailMixin.java");
        assertTrue(mixin.contains("Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
                "el mixin no apunta a la llamada del particulo");
        assertTrue(mixin.contains("ordinal=0") || mixin.contains("ordinal = 0"),
                "sin ordinal cancela la burbuja del agua en vez de las estrellas");
        assertTrue(mixin.contains("voidcortescombat$noVanillaCritTrail"),
                "el handler tiene que devolver void: `addParticle` no devuelve nada");
        assertTrue(mixin.contains("require=0"),
                "require = 0 y no 1: Opposing Force (AbstractArrowMixin) redirige la misma llamada y"
                        + " gana el target; con require = 1 el cliente muere con InjectionError y el"
                        + " log se corta en el WARN del conflicto (medido 2026-12-28)");
    }

@Test
    @DisplayName("both legs tick the history and register the ribbon renderer and its shader")
    void bothLegsWireTheRibbon() {
        for (String leg : List.of("main", "v120")) {
            String tasks = code_projectileTrailWiring("src/" + leg + "/java/com/cortes/combat/client/ClientTasks.java");
            assertTrue(tasks.contains("ProjectileTrail.tick("), leg + ": nadie guarda la historia");
            String client = code_projectileTrailWiring("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CortesCombatClient.java");
            assertTrue(client.contains("register(ProjectileTrailRenderer.class)"),
                    leg + ": **nadie registra el renderer**: la cinta no se dibuja nunca");
            assertTrue(client.contains("ProjectileTrailRenderer::onRegisterShaders"),
                    leg + ": el shader no se registra en el bus del mod y no compila");
        }
        String cleanup = code_projectileTrailWiring("src/main/java/com/cortes/combat/client/ClientWorldCleanup.java");
        assertTrue(cleanup.contains("ProjectileTrail.reset()"),
                "las posiciones del mundo anterior no son las de este");
    }

private static String code_rangedAimWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("both legs hide the crosshair while aiming, ours and vanilla's")
    void bothLegsHideTheCrosshair() {
        for (String leg : List.of("main", "v120")) {
            String layer = code_rangedAimWiring("src/" + leg + "/java/com/cortes/combat/client/"
                    + "CombatCrosshairLayer.java");
            assertTrue(layer.contains("RangedAim.hidesCrosshair()"),
                    leg + ": la capa de la mira no pregunta si hay un arma a distancia apuntando");

            String tasks = code_rangedAimWiring("src/" + leg + "/java/com/cortes/combat/client/ClientTasks.java");
            assertTrue(tasks.contains("RangedAim.tick("),
                    leg + ": nadie actualiza el estado de apuntado, el cache queda en NONE");
        }
        // **La vanilla tambien se apaga.** En 1.21.1 lo decide el wrapper de la capa; en 1.20.1,
        // la cancelacion del evento. Sin esto, con `combatCrosshair` apagado la mira sigue ahi.
        String main = code_rangedAimWiring("src/main/java/com/cortes/combat/client/CortesCombatClient.java");
        assertTrue(main.contains("wrapLayer(VanillaGuiLayers.CROSSHAIR"),
                "la 1.21.1 perdio el wrapper de la mira");
        assertTrue(main.contains("RangedAim.hidesCrosshair()"),
                "la 1.21.1 apaga la nuestra pero deja la vanilla cuando el toggle esta apagado");

        String v120 = code_rangedAimWiring("src/v120/java/com/cortes/combat/client/CortesCombatClient.java");
        int cancel = v120.indexOf("hideVanillaCrosshair");
        assertTrue(cancel >= 0, "la 1.20.1 perdio la cancelacion de la vanilla");
        assertTrue(v120.substring(cancel).contains("RangedAim.hidesCrosshair()"),
                "la 1.20.1 cancela la vanilla solo por el toggle: apuntando queda la mira vanilla");
    }

private static final String HANDLER =
            "src/main/java/com/cortes/combat/client/SwingInputHandler.java";

/**
     * A weapon that cannot charge fires on the press, and the press still claims the click.
     *
     * <h2>The bug this is for</h2>
     *
     * <p>The press/release split only has a question to answer on a weapon that <em>charges</em>:
     * how long did the button go down. On one that does not, resolving on the release is pure
     * latency and it reads as the game not hearing the click -- <b>"I hold it down and nothing
     * happens until I let go"</b>, which is what the ropera and the dagger were reported as.</p>
     *
     * <p><b>And the fix must not hand the click to vanilla.</b> A {@code return} that set
     * {@code NOT_OURS} for a non-charging weapon is the exact bug that once ran the ropera on
     * vanilla's whole attack path, so the assertion here is two-sided: the branch fires <em>and</em>
     * the claim was already {@code OURS} above it.</p>
     *
     * <p>A source read, like every other guard in this class, because {@code press} takes a
     * {@code Minecraft}.</p>
     */
    @Test
    @DisplayName("a weapon that cannot charge is claimed and fires on the press")
    void thePressFiresWhenItCannotCharge() {
        String handler = readSource();

        assertTrue(handler.contains("WeaponTables.firesOnPress("),
                "**press() has to ask firesOnPress and resolve there.** Without it a weapon that "
                        + "cannot charge opens a swing on the press and pays nothing until the "
                        + "release, which is the reported bug");

        // The question and the claim, in the press body.
        int press = handler.indexOf("private static void press(Minecraft mc)");
        assertTrue(press > 0, "press() has to exist for this to be about anything");
        int end = handler.indexOf("\n    /**", press);
        String body = handler.substring(press, end > press ? end : handler.length());

        int claim = body.indexOf("claim = Claim.OURS;");
        int fires = body.indexOf("firesOnPress(");
        assertTrue(claim > 0 && fires > claim,
                "**the claim has to come before the fire.** `claim` is what stops vanilla from "
                        + "also attacking; a return that handed the click back would run the "
                        + "ropera and the dagger on vanilla's whole attack path, which is a bug "
                        + "this project already paid for once");
        assertTrue(body.contains("send(SwingPayload.NO_TARGET, true)"),
                "and the open swing is still sent, so the server has something to resolve the "
                        + "immediate fire against");
    }

private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }

private static String readSource() {
        Path file = Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                "SwingInputHandler.java");
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

private static final List<Path> HANDLERS = List.of(
            Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                    "GuardInputHandler.java"),
            Path.of("src", "main", "java", "com", "cortes", "combat", "client",
                    "SpecialInputHandler.java"),
            Path.of("src", "v120", "java", "com", "cortes", "combat", "client",
                    "GuardInputHandler.java"),
            Path.of("src", "v120", "java", "com", "cortes", "combat", "client",
                    "SpecialInputHandler.java"));

private static final Path USE_INPUT = Path.of("src", "main", "java", "com", "cortes",
            "combat", "client", "UseInput.java");

@Test
    @DisplayName("una tecla sostenida dispara UNA especial, no una cada cuatro ticks")
    void theSpecialIsEdgeTriggered() {
        // Vanilla repite startUseItem cada 4 ticks mientras keyUse esta abajo, y en un arma que
        // no arranca un uso de item eso es un useItemOn nuevo cada 4 ticks. Sin el latch, el
        // arcabuz arranca y corta la recarga en bucle: el "spam de sonidos sin cargar".
        for (Path handler : HANDLERS) {
            if (!handler.toString().contains("SpecialInputHandler")) {
                continue;
            }
            String code_useBindingWiring = code_useBindingWiring(handler);
            assertTrue(code_useBindingWiring.contains("if (firedThisHold)"),
                    handler + " no tiene latch: la repeticion de vanilla vuelve a disparar");
            assertTrue(code_useBindingWiring.contains("firedThisHold = true;"),
                    handler + " nunca gasta el press");
            assertTrue(code_useBindingWiring.contains("firedThisHold = false;"),
                    handler + " nunca lo rearma al soltar la tecla");
        }
    }

/** El archivo sin comentarios de linea ni de bloque: lo que se afirma es codigo. */
    private static String code_useBindingWiring(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (Exception e) {
            throw new AssertionError("unreadable: " + file, e);
        }
    }

private static String code_v120ClientParityWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("**la ballesta salta sus capas sin modulo ni nivel** en 1.20.1 por mixin propio")
    void theV120CrossbowHidesEmptyLayers() {
        String mixin = code_v120ClientParityWiring("src/v120/java/com/cortes/combat/mixin/"
                + "CrossbowLayerVisibilityMixin.java");
        assertTrue(mixin.contains("@Mixin(ItemRenderer.class)"),
                "el mixin tiene que entrar en el renderer del item");
        assertTrue(mixin.contains("quad.getTintIndex()"),
                "sin tintindex no se distingue la punta (1) del nivel (2)");
        assertTrue(mixin.contains("WeaponData.crossbowModule(stack)")
                        && mixin.contains("CrossbowModule.NONE")
                        && mixin.contains("WeaponData.crossbowLevel(stack)"),
                "el mixin no consulta si hay modulo ni si hay nivel");
        assertTrue(mixin.contains("putBulkData"),
                "el mixin no intercepta la emision del quad");
        String config = code_v120ClientParityWiring("src/v120/resources/cortescombat.mixins.json");
        assertTrue(config.contains("\"CrossbowLayerVisibilityMixin\""),
                "el mixin no esta registrado en la config de 1.20.1");
        String mainConfig = code_v120ClientParityWiring("src/main/resources/cortescombat.mixins.json");
        assertFalse(mainConfig.contains("CrossbowLayerVisibilityMixin"),
                "1.21.1 ya apaga las capas con alfa en el tinte; el mixin es solo de 1.20.1");
    }

private static String code_v120FullParityWiring(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("**el boton derecho de la alabarda cambia de stance** tambien en 1.20.1")
    void theHalberdStanceToggleIsWiredInV120() {
        String handler = code_v120FullParityWiring("src/v120/java/com/cortes/combat/client/SpecialInputHandler.java");
        assertTrue(handler.contains("ItemStances.of(")
                        && handler.contains("StanceTogglePayload")
                        && handler.contains("StanceSwitch.TICKS"),
                "al gemelo 1.20.1 le falta la rama que manda el cambio de stance; la alabarda se"
                        + " quedaba sin rework (el packet y el handler existian, nadie los usaba)");
        assertTrue(handler.contains("DuelInput.offhandFoodHasPriority("),
                "y la guarda de comida en la offhand que la rama de la alabarda necesita");
    }

private static final Path CLIENT_120 = Path.of("src", "v120", "java", "com", "cortes", "combat",
            "client");

private static String code_v120VertexOrderWiring(String file) {
        return SourceCode.strip(CLIENT_120.resolve(file)).replaceAll("\\s+", "");
    }

private static String vertexHelper(String source) {
        int start = source.indexOf("privatestaticvoidvertex(");
        assertTrue(start > 0, "no se encontro el helper vertex");
        int end = source.indexOf("}", start);
        return source.substring(start, end);
    }

@Test
    @DisplayName("**POSITION_TEX_COLOR llena uv antes que color**: al reves el color se descarta y revienta")
    void positionTexColorFillsUvBeforeColor() {
        for (String file : new String[] { "ColimadorBeamRenderer.java",
                "ProjectileTrailRenderer.java" }) {
            String source = code_v120VertexOrderWiring(file);
            assertTrue(source.contains("DefaultVertexFormat.POSITION_TEX_COLOR"),
                    file + ": dejo de usar el formato del shader");
            String helper = vertexHelper(source);
            int uv = helper.indexOf(".uv(");
            int color = helper.indexOf(".color(");
            int end = helper.indexOf(".endVertex()");
            assertTrue(uv > 0 && color > uv && end > color,
                    file + ": el vertex tiene que ser vertex -> uv -> color -> endVertex;"
                            + " al reves el color se ignora y endVertex lanza"
                            + " \"Not filled all elements of the vertex\"");
        }
    }

@Test
    @DisplayName("**RenderType.lines cierra cada vertex con endVertex** en los dos debug renderers")
    void lineRenderersCloseEachVertex() {
        for (String file : new String[] { "ConeDebugRenderer.java", "WardenDebugRenderer.java" }) {
            String source = code_v120VertexOrderWiring(file);
            assertEquals(2, count(source, "lines.vertex("),
                    file + ": se esperaban los dos extremos de la linea");
            assertTrue(count(source, ".endVertex()") >= 2,
                    file + ": cada linea tiene que terminar en .endVertex() en 1.20.1");
            assertTrue(source.contains(".normal(pose.last().normal(),(float)dir.x,"
                            + "(float)dir.y,(float)dir.z).endVertex()"),
                    file + ": falta cerrar el vertex de la linea con endVertex");

        }
    }

private static int count(String haystack, String needle) {
        int count = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }
}
