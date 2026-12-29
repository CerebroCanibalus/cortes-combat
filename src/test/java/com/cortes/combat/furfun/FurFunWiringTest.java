package com.cortes.combat.furfun;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards de cableado de la version de broma: registro, GUI, red, eventos y assets. (o_o)
 */
class FurFunWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String code(String relative) {
        return SourceCode.strip(MAIN.resolve(relative));
    }

    private static String text(String relative) {
        try {
            return Files.readString(Path.of(relative), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("could not read " + relative, e);
        }
    }

    @Test
    @DisplayName("entidades, atributos, items, red y renderers registrados")
    void everythingIsRegistered() {
        String entities = code("registry/ModEntities.java");
        for (String id : new String[]{"\"furro\"", "\"bungith\"", "\"vendor_ia\""}) {
            assertTrue(entities.contains(id), "falta " + id + " en ModEntities");
        }
        assertTrue(code("platform/ModPlatform.java").contains("FurFunEvents::registerAttributes"),
                "los atributos de las criaturas no se registran en el bus de mods");
        assertTrue(code("registry/ModItems.java").contains("\"ram\""));
        assertTrue(code("registry/ModItems.java").contains("\"balsamo_antiamor\""));
        assertTrue(code("registry/ModAttachments.java").contains("furfun.LoveState"));
        assertTrue(code("registry/ModAttachments.java").contains("furfun.HeroState"));

        String net = code("net/ModNetworking.java");
        for (String payload : new String[]{"LoveStatePayload", "OpenClassPayload", "ChooseClassPayload",
                "OpenVendorPayload", "VendorBuyPayload"}) {
            assertTrue(net.contains(payload + ".TYPE"), "payload sin registrar: " + payload);
        }
        assertTrue(net.contains("registrar.optional()"));

        String client = code("client/CortesCombatClient.java");
        assertTrue(client.contains("replaceLayer(VanillaGuiLayers.PLAYER_HEALTH"),
                "la vida vanilla tiene que reemplazarse por los corazones de amor");
        assertTrue(client.contains("replaceLayer(VanillaGuiLayers.FOOD_LEVEL"),
                "la barra de hambre desaparece");
        for (String renderer : new String[]{"FurroRenderer", "BungithRenderer", "VendorRenderer"}) {
            assertTrue(client.contains(renderer), "renderer sin registrar: " + renderer);
        }
        assertTrue(code("platform/CombatState.java").contains("furfun.LoveState"));
        assertTrue(code("platform/CombatState.java").contains("furfun.HeroState"));

        assertTrue(text("src/main/resources/cortescombat.mixins.json")
                        .contains("\"WorldOpenFlowsFurFunMixin\""),
                "la advertencia de broma no esta en los mixins de cliente");
        String warning = code("mixin/WorldOpenFlowsFurFunMixin.java");
        assertTrue(warning.contains("openWorld") && warning.contains("require = 1")
                        && warning.contains("ConfirmScreen"),
                "falta la confirmacion antes de cargar un mundo existente");
    }

    @Test
    @DisplayName("los eventos de amor, reemplazo de mobs, vendedor y jefe estan cableados")
    void theEventsAreWired() {
        String events = code("furfun/FurFunEvents.java");
        assertTrue(events.contains("EntityJoinLevelEvent"), "falta el reemplazo de mobs por furros");
        assertTrue(events.contains("LivingDamageEvent.Pre"),
                "el daño se convierte en amor DESPUES del bloqueo y la armadura");
        assertTrue(!events.contains("LivingIncomingDamageEvent"),
                "LivingIncomingDamageEvent se dispara antes del escudo: cancelarlo anula la guardia");
        assertTrue(events.contains("ModDamageTypes.LOVE_EXPLOSION"), "la explosion de amor debe pasar");
        assertTrue(events.contains("PlayerLoggedInEvent") && events.contains("PlayerRespawnEvent"));
        assertTrue(events.contains("tickVendor"), "el vendedor no aparece por tick");
        assertTrue(events.contains("FURRO_SPAWN_INTERVAL_TICKS"), "no hay furros ambientales");
        assertTrue(events.contains("setFoodLevel(20)"), "el hambre no se mantiene llena");

        String server = code("furfun/FurFunServer.java");
        assertTrue(server.contains("addLove"));
        assertTrue(server.contains("explode("));
        assertTrue(server.contains("HEART_OF_THE_SEA") && server.contains("MILK_BUCKET"),
                "la explosion tiene que soltar corazones y cubetas de leche");
        assertTrue(server.contains("onFurroKilled") && server.contains("spawnBungith"));
        assertTrue(server.contains("countRam") && server.contains("consumeRam"));
        assertTrue(server.contains("chooseClass") && server.contains("applyClassModifiers"));

        String furro = code("furfun/Furro.java");
        assertTrue(furro.contains("MeleeAttackGoal"), "el furro tiene que perseguir y atacar");
        assertTrue(furro.contains("onFurroKilled"));
        assertTrue(furro.contains("FURRY_SOUND") && furro.contains("playAmbientSound")
                        && furro.contains("playHurtSound") && furro.contains("doHurtTarget"),
                "el furro tiene que sonar en idle, al recibir dano y al atacar");
        assertTrue(furro.contains("getAttackBoundingBox"), "el furro tiene que tener menos alcance");
        assertTrue(furro.contains("hsvToRgb") && code("client/FurroRenderer.java").contains("Furro.tint"),
                "cada furro tiene que tener un tinte de hue aleatorio por UUID");
        assertTrue(!code("client/LoveHeartsLayer.java").contains("(i / 10)"),
                "los corazones de amor van en una sola fila (la segunda quedaba bajo la armadura)");
        assertTrue(code("client/LoveHeartsLayer.java").contains("leftHeight += 10"),
                "la capa tiene que declarar su fila para que la armadura se dibuje encima");
        String bungith = code("furfun/Bungith.java");
        assertTrue(bungith.contains("onBungithKilled"));
        String vendor = code("furfun/VendorNpc.java");
        assertTrue(vendor.contains("mobInteract") && vendor.contains("openVendor"));
        String screen = code("client/HeroClassScreen.java");
        assertTrue(screen.contains("ChooseClassPayload") && screen.contains("HeroClass.values()"));
        String shop = code("client/VendorScreen.java");
        assertTrue(shop.contains("VendorBuyPayload") && shop.contains("VendorOffers.ALL"));
    }

    @Test
    @DisplayName("el tipo de daño, los PNG y el idioma existen")
    void assetsAndLangExist() {
        String damageType = text("src/main/resources/data/cortescombat/damage_type/love_explosion.json");
        assertTrue(damageType.contains("\"message_id\": \"cortescombat.love_explosion\""));
        assertTrue(code("registry/ModDamageTypes.java").contains("love_explosion"));

        for (String png : new String[]{"textures/entity/furro.png", "textures/entity/bungith.png",
                "textures/entity/vendor_ia.png", "textures/item/ram.png",
                "textures/item/balsamo_antiamor.png"}) {
            Path file = Path.of("src/main/resources/assets/cortescombat", png);
            assertTrue(Files.isRegularFile(file) && file.toFile().length() > 0, "falta " + file);
        }
        String sounds = text("src/main/resources/assets/cortescombat/sounds.json");
        assertTrue(sounds.contains("\"furry_sound\"")
                        && sounds.contains("cortescombat:inocentes/furry_sound"),
                "falta el sonido del furro en sounds.json");
        assertTrue(Files.isRegularFile(Path.of(
                        "src/main/resources/assets/cortescombat/sounds/inocentes/furry_sound.ogg")),
                "falta el ogg del furro");
        for (String locale : new String[]{"en_us", "es_es"}) {
            String lang = text("src/generated/resources/assets/cortescombat/lang/" + locale + ".json");
            for (String key : new String[]{"item.cortescombat.ram", "item.cortescombat.balsamo_antiamor",
                    "entity.cortescombat.furro", "entity.cortescombat.bungith",
                    "entity.cortescombat.vendor_ia", "death.attack.cortescombat.love_explosion",
                    "hero.cortescombat.chud", "hero.cortescombat.bogus",
                    "hero.cortescombat.pingus", "hero.cortescombat.tripalopus",
                    "screen.cortescombat.hero.title", "screen.cortescombat.vendor.title",
                    "screen.cortescombat.furfun.warning.title", "screen.cortescombat.furfun.warning.body",
                    "screen.cortescombat.furfun.warning.confirm", "screen.cortescombat.furfun.warning.cancel"}) {
                assertTrue(lang.contains("\"" + key + "\""), locale + " sin la clave " + key);
            }
        }
        for (String item : new String[]{"ram", "balsamo_antiamor"}) {
            Path model = Path.of("src/generated/resources/assets/cortescombat/models/item", item + ".json");
            assertTrue(Files.isRegularFile(model), "falta el modelo generado de " + item);
        }
    }

    @Test
    @DisplayName("la version de broma tiene su nombre y su numero")
    void theNameAndVersionAreTheJokeOnes() {
        String props = text("gradle.properties");
        assertTrue(props.contains("mod_name=Cort\\u00E9s Combat UltraHotMaximusFurFun2026"));
        assertTrue(props.contains("mod_version=2026.12.28-furfun"));
    }
}
