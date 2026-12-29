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
        for (String id : new String[]{"\"furro\"", "\"helluva_bunny\"", "\"antonieta\"", "\"napoleoco\"",
                "\"vendor_ia\""}) {
            assertTrue(entities.contains(id), "falta " + id + " en ModEntities");
        }
        assertTrue(!entities.contains("bungith") && !entities.contains("Bungith"),
                "el nombre viejo no puede quedar en el registro");
        assertTrue(code("platform/ModPlatform.java").contains("FurFunEvents::registerAttributes"),
                "los atributos de las criaturas no se registran en el bus de mods");
        assertTrue(code("registry/ModItems.java").contains("\"ram\""));
        assertTrue(code("registry/ModItems.java").contains("\"balsamo_antiamor\""));
        for (String funItem : new String[]{"helluva_invocador", "sombrero_alibaba",
                "microfono_napoleoco", "mecha_antonieta", "mando_vendedor", "paquete_sorpresa"}) {
            assertTrue(code("registry/ModItems.java").contains("\"" + funItem + "\""),
                    "falta el item " + funItem);
        }
        assertTrue(code("client/CortesCombatClient.java").contains("VendorModel.LAYER"),
                "falta hornear el modelo 3D del robot vendedor");
        assertTrue(code("registry/ModAttachments.java").contains("furfun.LoveState"));
        assertTrue(code("registry/ModAttachments.java").contains("furfun.HeroState"));

        String net = code("net/ModNetworking.java");
        for (String payload : new String[]{"LoveStatePayload", "OpenClassPayload", "ChooseClassPayload",
                "OpenVendorPayload", "VendorBuyPayload", "OpenCreditsPayload"}) {
            assertTrue(net.contains(payload + ".TYPE"), "payload sin registrar: " + payload);
        }
        assertTrue(net.contains("registrar.optional()"));

        String client = code("client/CortesCombatClient.java");
        assertTrue(client.contains("replaceLayer(VanillaGuiLayers.PLAYER_HEALTH"),
                "la vida vanilla tiene que reemplazarse por los corazones de amor");
        assertTrue(client.contains("replaceLayer(VanillaGuiLayers.FOOD_LEVEL"),
                "la barra de hambre desaparece");
        for (String renderer : new String[]{"FurroRenderer", "HelluvaBunnyRenderer", "AntonietaRenderer",
                "NapoleocoRenderer", "VendorRenderer"}) {
            assertTrue(client.contains(renderer), "renderer sin registrar: " + renderer);
        }
        assertTrue(client.contains("WitchHatModel.LAYER"),
                "falta hornear la capa del sombrero de bruja");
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
        assertTrue(events.contains("tickBossClock"), "el contador del Fin no corre por tick");
        assertTrue(events.contains("tickEpicDeaths"), "la muerte epica del jefe no corre por tick");
        assertTrue(events.contains("FURRO_SPAWN_INTERVAL_TICKS"), "no hay furros ambientales");
        assertTrue(events.contains("setFoodLevel(20)"), "el hambre no se mantiene llena");

        String server = code("furfun/FurFunServer.java");
        assertTrue(server.contains("addLove"));
        assertTrue(server.contains("explode("));
        assertTrue(server.contains("HEART_OF_THE_SEA") && server.contains("MILK_BUCKET"),
                "la explosion tiene que soltar corazones y cubetas de leche");
        assertTrue(server.contains("onFurroKilled") && server.contains("spawnHelluvaBunny"));
        assertTrue(server.contains("tickBossClock")
                        && server.contains("BOSS_WARNING_INTERVAL_TICKS")
                        && server.contains("BOSS_LAST_WARNING_TICKS")
                        && server.contains("BOSS_SPAWN_TICKS")
                        && server.contains("warn_20") && server.contains("warn_10"),
                "faltan los avisos de 10/20/30 minutos del Fin");
        assertTrue(!server.contains("helluvaUnlocks"),
                "el jefe ya no aparece por matar furros: ahora es por tiempo");
        assertTrue(server.contains("startEpicDeath") && server.contains("tickEpicDeaths")
                        && server.contains("setVisualOnly") && server.contains("OpenCreditsPayload"),
                "falta la muerte epica con rayos y creditos");
        assertTrue(server.contains("spawnAntonieta") && server.contains("onAntonietaKilled"));
        assertTrue(server.contains("spawnNapoleoco") && server.contains("onNapoleocoKilled"));
        assertTrue(server.contains("inCredits") && server.contains("markCredits")
                        && server.contains("clearModMobs") && server.contains("clearModMobs(level.getServer())"),
                "al salir los creditos se limpian los mobs del mod y el jugador queda protegido");
        assertTrue(server.contains("drainLove") && server.contains("onKill")
                        && events.contains("LOVE_DRAIN_INTERVAL_TICKS")
                        && events.contains("LivingDeathEvent"),
                "matar baja un corazon y el amor se vacia cada 10 s");
        assertTrue(events.contains("inCredits(player)"),
                "el jugador con creditos no puede recibir dano");
        String antonietaSounds = code("furfun/Antonieta.java");
        assertTrue(antonietaSounds.contains("ModSounds.ANTONIETA_IDLE")
                        && antonietaSounds.contains("ModSounds.ANTONIETA_EXPLOSION"),
                "Antonieta tiene que usar sus sonidos propios");
        String napoleoco = code("furfun/Napoleoco.java");
        assertTrue(napoleoco.contains("MOVE_TICKS = 100") && napoleoco.contains("SHOOT_TICKS = 30")
                        && napoleoco.contains("ARROWS_PER_TICK = 2")
                        && napoleoco.contains("getNavigation().stop()")
                        && napoleoco.contains(".shoot(")
                        && napoleoco.contains("ModSounds.NAPOLEOCO_SOUND")
                        && napoleoco.contains("AIM_YAW_SPEED") && napoleoco.contains("playHurtSound")
                        && napoleoco.contains("getVoicePitch"),
                "Napoleoco tiene que orbitar, plantar 1,5 s, llover flechas con mira lenta y sonar como el furro");
        String bunnySource = code("furfun/HelluvaBunny.java");
        String bunnyDie = bunnySource.substring(bunnySource.indexOf("public void die("));
        assertTrue(bunnyDie.contains("onHelluvaBunnyKilled")
                        && !bunnyDie.contains("instanceof ServerPlayer killer)"),
                "el jefe tiene que soltar creditos aunque lo mate el entorno");
        String antonieta = code("furfun/Antonieta.java");
        assertTrue(antonieta.contains("FUSE_TICKS") && antonieta.contains("EXPLOSION_COOLDOWN_TICKS")
                        && antonieta.contains("setInvulnerable") && antonieta.contains("setDeltaMovement")
                        && antonieta.contains("getFuseProgress"),
                "Antonieta tiene que inflarse, plantarse, explotar sin morir y salir volando");
        assertTrue(antonieta.contains("getNavigation().stop()")
                        && antonieta.contains("server.explode("),
                "la explosion va por el flujo normal y se planta durante la mecha");
        assertTrue(code("client/BillboardRenderer.java").contains("inflate(")
                        && code("client/AntonietaRenderer.java").contains("getFuseProgress"),
                "el billboard tiene que inflarse con la mecha");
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
        String bunny = code("furfun/HelluvaBunny.java");
        assertTrue(bunny.contains("onHelluvaBunnyKilled"));
        assertTrue(bunny.contains("extends Rabbit"), "el jefe tiene que ser un conejo de verdad");
        assertTrue(bunny.contains("SERMON_RADIUS") && bunny.contains("SERMON_WARN_TICKS")
                        && bunny.contains("EVOKER_PREPARE_ATTACK") && bunny.contains("mobAttack"),
                "falta el sermon de amor con aviso y dano por el flujo normal (escudo/armadura)");
        assertTrue(bunny.contains("SUMMON_COUNT") && bunny.contains("spawnFurro"),
                "falta la camada de furros");
        String bunnyRenderer = code("client/HelluvaBunnyRenderer.java");
        assertTrue(bunnyRenderer.contains("RabbitModel") && bunnyRenderer.contains("WitchHatLayer")
                        && bunnyRenderer.contains("caerbannog"),
                "el jefe se dibuja con el conejo de vanilla y su sombrero");
        assertTrue(bunnyRenderer.contains("SCALE = 3.0F")
                        && code("registry/ModEntities.java").contains("sized(0.8F, 1.6F)"),
                "el conejo tiene que ser grande (escala 3.0, caja chica para pasar por huecos)");
        assertTrue(bunny.contains("findFloorNear"),
                "la camada de furros tiene que nacer en piso firme, no dentro de la tierra");
        assertTrue(bunny.contains("NAME_TAG") && bunny.contains("withAttachments"),
                "el nombre tiene que ir arriba del sombrero, no a media altura del cono");
        assertTrue(bunny.contains("WaterAvoidingRandomStrollGoal"),
                "sin objetivo el jefe tiene que pasear, no quedarse clavado");
        String hat = code("client/WitchHatModel.java");
        assertTrue(hat.contains("PartPose.offset(0.0F, HEAD_Y, HEAD_Z)")
                        && hat.contains("createBodyLayer") && hat.contains("cone"),
                "falta el modelo del sombrero de bruja");
        assertTrue(code("client/WitchHatLayer.java").contains("RabbitModel")
                        && code("client/WitchHatLayer.java").contains("RABBIT_SCALE"),
                "la capa tiene que copiar el encuadre del conejo adulto");
        String vendor = code("furfun/VendorNpc.java");
        assertTrue(vendor.contains("mobInteract") && vendor.contains("openVendor"));
        assertTrue(vendor.contains("TALK_INTERVAL_TICKS") && vendor.contains("VendorLines")
                        && vendor.contains("ModSounds.VENDOR_STEP"),
                "el vendedor robot tiene que hablar y sonar a servo/beep/paso");
        String vendorModel = code("client/VendorModel.java");
        assertTrue(vendorModel.contains("legFL") && vendorModel.contains("legFR")
                        && vendorModel.contains("legBL") && vendorModel.contains("legBR")
                        && vendorModel.contains("glass") && vendorModel.contains("setupAnim"),
                "el vendedor tiene que ser un robot de 4 patas con camara de vidrio animada");
        assertTrue(code("client/VendorRenderer.java").contains("VendorModel")
                        && code("client/VendorRenderer.java").contains("LOGO_TEXTURE")
                        && code("client/VendorRenderer.java").contains("vendor_logo.png")
                        && code("client/VendorRenderer.java").contains("entityTranslucentEmissive"),
                "el logo de Qwen tiene que flotar dentro de la camara");
        assertTrue(code("furfun/VendorOffers.java").contains("\"cortescombat:helluva_invocador\"")
                        && code("furfun/VendorOffers.java").contains("1, 300"),
                "el Invocador de Helluva Bunny se compra con una buena cantidad de RAM");
        String offers = code("furfun/VendorOffers.java");
        assertTrue(offers.contains("EnchantSpec") && offers.contains("potionId")
                        && offers.contains("strong_healing") && offers.contains("efficiency")
                        && offers.contains("pageCount()"),
                "faltan ofertas encantadas, pociones o paginas");
        String vendorStacks = code("furfun/VendorStacks.java");
        assertTrue(vendorStacks.contains("stack.enchant") && vendorStacks.contains("PotionContents"),
                "las ofertas tienen que horneear encantamientos y pociones en el stack");
        String sombrero = code("furfun/SombreroAlibabaItem.java");
        assertTrue(sombrero.contains("appendHoverText") && offers.contains("priceFor")
                        && offers.contains("HAT_DISCOUNT")
                        && code("furfun/FurFunServer.java").contains("hasAlibabaHat"),
                "el Sombrero de Ali Baba tiene que dar el descuento");
        assertTrue(code("furfun/MicrofonoNapoleocoItem.java").contains("ARROWS = 16")
                        && code("furfun/MicrofonoNapoleocoItem.java").contains(".shoot(")
                        && code("furfun/MechaAntonietaItem.java").contains("explosion(player, player)")
                        && code("furfun/MandoVendedorItem.java").contains("openVendor")
                        && code("furfun/PaqueteSorpresaItem.java").contains("nextInt(8)"),
                "los cinco juguetes tienen que hacer algo de verdad");
        assertTrue(code("furfun/FurFunServer.java").contains("summonHelluvaBunny"));
        assertTrue(code("furfun/HelluvaInvocadorItem.java").contains("summonHelluvaBunny")
                        && code("furfun/HelluvaInvocadorItem.java").contains("appendHoverText"),
                "el Invocador tiene que llamar al jefe al usarse");
        assertTrue(code("furfun/VendorLines.java").contains("COUNT = 14")
                        && code("furfun/VendorLines.java").contains("msg.cortescombat.vendor.line."));
        String screen = code("client/HeroClassScreen.java");
        assertTrue(screen.contains("ChooseClassPayload") && screen.contains("HeroClass.values()"));
        String shop = code("client/VendorScreen.java");
        assertTrue(shop.contains("VendorBuyPayload") && shop.contains("VendorOffers.ALL"));
        assertTrue(shop.contains("renderEntityInInventory") && shop.contains("enableScissor")
                        && shop.contains("VendorLines") && shop.contains("ramCount"),
                "la tienda tiene que tener el close up de la cara, la frase y la RAM del jugador");
        assertTrue(shop.contains("PER_PAGE") && shop.contains("buildSlots")
                        && shop.contains("mouseScrolled") && shop.contains("VendorStacks")
                        && shop.contains("priceFor"),
                "la tienda tiene que paginar y usar las variantes encantadas/pociones");
        String credits = code("client/CreditsScreen.java");
        assertTrue(code("client/FurFunScreens.java").contains("openCredits")
                        && credits.contains("credits.lines")
                        && credits.contains("helluva_bunny.final")
                        && credits.contains("font.split("),
                "falta la pantalla de creditos con el mensaje final centrado");
        assertTrue(credits.contains("onClose") && credits.contains("disconnect(")
                        && credits.contains("TitleScreen"),
                "al cerrar los creditos el jugador tiene que salir del mundo");
    }

    @Test
    @DisplayName("el tipo de daño, los PNG y el idioma existen")
    void assetsAndLangExist() {
        String damageType = text("src/main/resources/data/cortescombat/damage_type/love_explosion.json");
        assertTrue(damageType.contains("\"message_id\": \"cortescombat.love_explosion\""));
        assertTrue(code("registry/ModDamageTypes.java").contains("love_explosion"));

        for (String png : new String[]{"textures/entity/furro.png", "textures/entity/witch_hat.png",
                "textures/entity/antonieta.png", "textures/entity/napoleoco.png",
                "textures/entity/vendor_ia.png", "textures/entity/vendor_robot.png",
                "textures/entity/vendor_logo.png",
                "textures/item/ram.png", "textures/item/balsamo_antiamor.png",
                "textures/item/helluva_invocador.png", "textures/item/sombrero_alibaba.png",
                "textures/item/microfono_napoleoco.png", "textures/item/mecha_antonieta.png",
                "textures/item/mando_vendedor.png", "textures/item/paquete_sorpresa.png"}) {
            Path file = Path.of("src/main/resources/assets/cortescombat", png);
            assertTrue(Files.isRegularFile(file) && file.toFile().length() > 0, "falta " + file);
        }
        String provider = code("data/CortesLanguageProvider.java");
        assertTrue(provider.contains("El Fin se acerca"), "los avisos del Fin tienen que existir");
        assertTrue(provider.contains("empat\\u00EDa b\\u00E1sica")
                        && provider.contains("solidaridad") && provider.contains("amor"),
                "los textos tienen que repetir el don de la empatia basica, la solidaridad y el amor");
        assertTrue(provider.contains("Mateo O Algo"),
                "los creditos tienen que ser todos de Mateo O Algo");
        assertTrue(provider.contains("O algo") && provider.contains("Or something"),
                "los mensajes tienen que llevar el 'o algo' / 'or something'");
        assertTrue(!provider.contains("something like that") && !provider.contains("algo as") ,
                "el 'o algo asi' / 'something like that' se reemplazo por 'o algo' / 'or something'");
        assertTrue(code("furfun/HelluvaBunny.java").contains("ATTACK_DAMAGE, 4.0D")
                        && code("furfun/HelluvaBunny.java").contains("SERMON_DAMAGE = 6.0F"),
                "el daño del jefe tiene que estar bajado (golpe 4 y sermon 6)");
        assertTrue(!provider.contains("estr\\u00F3geno") && !provider.contains("estrogen")
                        && !provider.contains("ilegal"),
                "los chistes tienen que ser sutiles, sin la broma politica vieja");
        String sounds = text("src/main/resources/assets/cortescombat/sounds.json");
        assertTrue(sounds.contains("\"furry_sound\"")
                        && sounds.contains("cortescombat:inocentes/furry_sound"),
                "falta el sonido del furro en sounds.json");
        assertTrue(Files.isRegularFile(Path.of(
                        "src/main/resources/assets/cortescombat/sounds/inocentes/furry_sound.ogg")),
                "falta el ogg del furro");
        for (String sound : new String[]{"napoleoco", "antonieta_idle", "antonieta_explosion",
                "vendor_idle", "vendor_servo", "vendor_beep", "vendor_open", "vendor_buy",
                "vendor_step"}) {
            assertTrue(sounds.contains("\"" + sound + "\"")
                            && sounds.contains("cortescombat:inocentes/" + sound),
                    "falta el sonido en sounds.json: " + sound);
            assertTrue(Files.isRegularFile(Path.of(
                            "src/main/resources/assets/cortescombat/sounds/inocentes/" + sound + ".ogg")),
                    "falta el ogg de " + sound);
        }
        for (String locale : new String[]{"en_us", "es_es"}) {
            String lang = text("src/generated/resources/assets/cortescombat/lang/" + locale + ".json");
            for (String key : new String[]{"item.cortescombat.ram", "item.cortescombat.balsamo_antiamor",
                    "item.cortescombat.helluva_invocador",
                    "tooltip.cortescombat.helluva_invocador",
                    "screen.cortescombat.vendor.ram", "screen.cortescombat.vendor.says",
                    "screen.cortescombat.vendor.discount",
                    "item.cortescombat.sombrero_alibaba", "item.cortescombat.microfono_napoleoco",
                    "item.cortescombat.mecha_antonieta", "item.cortescombat.mando_vendedor",
                    "item.cortescombat.paquete_sorpresa",
                    "tooltip.cortescombat.sombrero_alibaba",
                    "tooltip.cortescombat.microfono_napoleoco",
                    "tooltip.cortescombat.mecha_antonieta",
                    "tooltip.cortescombat.mando_vendedor",
                    "tooltip.cortescombat.paquete_sorpresa",
                    "msg.cortescombat.paquete.0", "msg.cortescombat.paquete.7",
                    "msg.cortescombat.vendor.line.1", "msg.cortescombat.vendor.line.14",
                    "entity.cortescombat.furro", "entity.cortescombat.helluva_bunny",
                    "entity.cortescombat.antonieta", "entity.cortescombat.napoleoco",
                    "entity.cortescombat.vendor_ia", "death.attack.cortescombat.love_explosion",
                    "msg.cortescombat.helluva_bunny.warn_20", "msg.cortescombat.helluva_bunny.warn_10",
                    "msg.cortescombat.helluva_bunny.spawn", "msg.cortescombat.helluva_bunny.final",
                    "hero.cortescombat.chud", "hero.cortescombat.bogus",
                    "hero.cortescombat.pingus", "hero.cortescombat.tripalopus",
                    "screen.cortescombat.hero.title", "screen.cortescombat.vendor.title",
                    "screen.cortescombat.furfun.credits.title", "screen.cortescombat.furfun.credits.close",
                    "screen.cortescombat.furfun.credits.lines",
                    "screen.cortescombat.furfun.warning.title", "screen.cortescombat.furfun.warning.body",
                    "screen.cortescombat.furfun.warning.confirm", "screen.cortescombat.furfun.warning.cancel"}) {
                assertTrue(lang.contains("\"" + key + "\""), locale + " sin la clave " + key);
            }
            assertTrue(lang.contains("Mateo O Algo"), locale + " sin los creditos de Mateo O Algo");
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
