package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.client.ArcabuzModelProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point.
 *
 * <p>Separate from the common class because {@code InputEvent} and the GUI events do not
 * exist on a dedicated server: referencing them from common code fails to load there.
 * NeoForge allows several {@code @Mod} classes with the same id as long as their
 * {@code dist} differs.</p>
 */
@Mod(value = CortesCombat.MODID, dist = Dist.CLIENT)
public class CortesCombatClient {

    public CortesCombatClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // **Los clips de animacion del Warden en la libreria generica.** Se registran una vez, en
        // el arranque del cliente; el servidor solo manda el id. (o_o)
        WardenAnimations.register();
        NeoForge.EVENT_BUS.register(SwingInputHandler.class);
        // ItemViewModel is deliberately absent. It used to be registered here, because the
        // viewmodel was drawn from a RenderHandEvent listener. It is drawn from
        // ItemInHandRendererMixin now, in the item's own frame, so the class has no event methods
        // at all and registering it aborts mod construction with "has no @SubscribeEvent
        // methods, but register was called anyway". The bus is not a place to park a class that
        // nothing subscribes to.
        NeoForge.EVENT_BUS.register(ChargeFovEffect.class);
        NeoForge.EVENT_BUS.register(GuardInputHandler.class);
        NeoForge.EVENT_BUS.register(SpecialInputHandler.class);
        NeoForge.EVENT_BUS.register(ClientTasks.class);
        // **El control mental del Warden.** El evento del input se engancha en la clase; aca solo se
        // registra en el bus del cliente. (o_o)
        NeoForge.EVENT_BUS.register(WardenMindClient.class);
        // The nether star's camera shake. Registered here like every other client listener, on the
        // game bus, because it is a per-frame viewport event fired from Camera.setup.
        NeoForge.EVENT_BUS.register(ReactorShake.class);
        // **Y los temblores puntuales, que son otra lista.** El del reactor vive mientras el bloque
        // este; el de un reventon tiene que sobrevivir catorce ticks a la cosa que lo causo. Los
        // dos suman al mismo pitch y al mismo roll, asi que se componen solos.
        NeoForge.EVENT_BUS.register(CameraShake.class);
        NeoForge.EVENT_BUS.register(ConeDebugRenderer.class);
        // **Y el debug visual del Warden**, dibujado con lineas: ruta, objetivo, tabla, illagers y
        // barra de aggro. Mismo buffer de lineas que el cono y el preview, sin particulas. (^_^)
        NeoForge.EVENT_BUS.register(WardenDebugRenderer.class);
        // **Y la linea del preview a distancia.** Lineas de un pixel, sin textura y sin luz: el
        // trabajo de simulacion lo hace `ProjectilePreview` cada dos ticks y esto solo lo dibuja.
        // Un solo buffer y un solo draw call, como el cono de debug. (^_^)
        NeoForge.EVENT_BUS.register(ProjectilePreviewRenderer.class);
        NeoForge.EVENT_BUS.register(CrossbowRopeRenderer.class);
        // **Y el rastro de las flechas, que ahora es una cinta con shader propio.**
        // Ver `ProjectileTrailRenderer`: la estela, el dithering del final y el temblor del
        // aire viven en el shader, una vez por frame. (o_o)
        NeoForge.EVENT_BUS.register(ProjectileTrailRenderer.class);
        // **Y el haz del Colimador**, con su propio shader de cosmos. (o_o)
        NeoForge.EVENT_BUS.register(ColimadorBeamRenderer.class);
        // **Y la vision astral al pisar el Residuo**: post-proceso de toda la camara. (o_o)
        NeoForge.EVENT_BUS.register(AstralVisionEffect.class);
        // **Y el estado de pantalla se tira al cerrar el mundo.** Las tres `clear()` existian y
        // nadie las llamaba: ver `ClientWorldCleanup`. (⌒‿⌒)
        NeoForge.EVENT_BUS.addListener(ClientWorldCleanup::onLevelUnload);
        // The weapon tooltips. Registered here rather than through @EventBusSubscriber because
        // this class already is the client's subscription list, and a second list is a second
        // place to forget one.
        NeoForge.EVENT_BUS.register(CombatTooltipHandler.class);
        // **El reloj de un jugador remoto que dejo de estar a la vista.** Esta limpieza estaba en
        // el `CombatTicker` -- que corre en el SERVER -- escuchando `PlayerEvent.StopTracking`, un
        // evento que el server postea y el cliente nunca recibe. El `instanceof LocalPlayer` de
        // ahi cargaba una clase de cliente en un server dedicado y lo tumbaba. El mismo hecho,
        // del lado donde ocurre: `EntityLeaveLevelEvent`, que el `ClientLevel` postea cuando deja
        // de trackear una entidad. Ver `RemotePoseCleanup`.
        NeoForge.EVENT_BUS.register(RemotePoseCleanup.class);
        // **The mod bus and not the game bus, and the difference is not a style choice.**
        // `ModelEvent.ModifyBakingResult` implements `IModBusEvent`: registering this on
        // `NeoForge.EVENT_BUS` means the listener never fires, so the arcabuz would keep drawing as
        // a rotating 3D model in every slot and nothing would say so -- the same shape of silent
        // failure as the missing `@SubscribeEvent` that cost the arcabuz its fuse frames.
        // **Both listeners, and the second one was the half nobody wired.** `onRegisterAdditional`
        // is what makes the game BAKE the flat icon (a model nobody references is a file on disk,
        // not a model), and without it `onBakingResult` ran every launch, found nothing, and said
        // `icono=false` -- a correct handler asking a map that nothing had filled.
        modEventBus.addListener(FlatInventoryIcon::onRegisterAdditional);
        modEventBus.addListener(FlatInventoryIcon::onBakingResult);
        // **El modelo de la onda de filo, y por la misma razón que el icono del arcabuz.** Un
        // modelo que nada referencia es un archivo en disco: el juego no lo hornea y el renderer
        // recibe el modelo "missing" -- el cubo violeta, sin una línea de error en el log.
        modEventBus.addListener(SlashWaveRenderer::onRegisterAdditional);
        // **Y la linea que dice si llego a hornearse.** Sin ella, "no se ve" y "falta el sprite" son
        // el mismo magenta en pantalla.
        modEventBus.addListener(SlashWaveRenderer::onBakingCompleted);
        modEventBus.addListener(ProjectileTrailRenderer::onRegisterShaders);
        modEventBus.addListener(ColimadorBeamRenderer::onRegisterShaders);
        // **El shader del bloque de Residuo Astral**, el mismo cosmos proyectado que el haz. (o_o)
        modEventBus.addListener(ResiduoAstralRenderer::onRegisterShaders);
        // **El tipo de RenderType nombrado para los modelos de item** (hotbar del Residuo y
        // cristal del Colimador) y el cargador `cortescombat:composite` del arma. (o_o)
        modEventBus.addListener(CortesCombatClient::registerNamedRenderTypes);
        modEventBus.addListener(CortesCombatClient::registerGeometryLoaders);
        modEventBus.addListener(CortesCombatClient::registerParticles);
        modEventBus.addListener(CortesCombatClient::registerLayers);
        // **El tinte de la punta y de la gema.** Sin esto el modulo no
        // tiene color: el modelo pregunta por la capa uno y nadie contesta. (o_o)
        modEventBus.addListener(CrossbowColors::register);
        // La linea de la lente del Colimador con su sprite. (o_o)
        modEventBus.addListener(ColimadorLensTooltipClient::register);
        // Las lineas de digestion de las comidas con sus sprites (saciedad y saturacion). (o_o)
        modEventBus.addListener(MealTooltipClient::register);
        modEventBus.addListener(CortesCombatClient::onClientSetup);
        modEventBus.addListener(CortesCombatClient::registerEntityRenderers);
        // **La capa del modelo del zarcillo.** Sin esto el renderer pide una capa que nadie
        // horneo y el cliente revienta al hornear modelos, no al dibujar. (o_o)
        modEventBus.addListener(CortesCombatClient::registerLayerDefinitions);
        // **Las poses de los weapon packs, que son assets y no config.** Se releen con cada
        // resource reload (F3+T las trae sin reiniciar), igual que los modelos y los sonidos.
        // El evento existe con el mismo nombre y método en las dos patas; el rename del Sync
        // lo traduce solo.
        modEventBus.addListener(CortesCombatClient::registerPackPoses);
    }

    /**
     * Layer order is taken from the real {@link VanillaGuiLayers} order, verified against the
     * 1.21.1 sources:
     * {@code CAMERA_OVERLAYS -> CROSSHAIR -> HOTBAR -> ... -> PLAYER_HEALTH}.
     *
     * <p>So: the vignette goes <b>below</b> the health bar (it is a screen effect, and
     * covering the health would hide the thing it is warning about), and everything that lives
     * around the crosshair sits <b>above</b> it. Using {@code registerAboveAll} for any of them
     * would be wrong.</p>
     *
     * <p>The crosshair is <b>replaced</b>, not joined. The slot already exists, and the vanilla
     * layer draws the attack cooldown into it, which would put a second cooldown readout on
     * screen next to the brackets.</p>
     *
     * <p>Relative order above the crosshair: brackets, then orbs. The brackets are the widest
     * thing on screen and the orbs are the smallest; drawing the orbs last keeps them readable
     * in the rare case a 9 orb row and a bracket column overlap, and costs nothing otherwise.</p>
     */
    /**
     * Binds the slash particle to its sprite.
     *
     * <p>{@code registerSpriteSet} and not {@code registerSpecial}: the sprite set is where the
     * particle's textures come from, and the slice out of the vertical strip is done by the
     * particle itself. One type covers every weapon because the sprite travels in the payload.</p>
     */
    /** Registra el tipo nombrado {@code cortescombat:astral} para los modelos de item. (o_o) */
    private static void registerNamedRenderTypes(
            net.neoforged.neoforge.client.event.RegisterNamedRenderTypesEvent event) {
        event.register(ResourceIds.rl("astral"), net.minecraft.client.renderer.RenderType.cutout(),
                AstralRenderTypes.item(), AstralRenderTypes.item());
    }

    /** Alias `cortescombat:composite` para el `neoforge:composite` de la otra pata. (o_o) */
    private static void registerGeometryLoaders(
            net.neoforged.neoforge.client.event.ModelEvent.RegisterGeometryLoaders event) {
        event.register(ResourceIds.rl("composite"),
                net.neoforged.neoforge.client.model.CompositeModel.Loader.INSTANCE);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        // The particle binds its own sprite, and the two lines after it are why.
        //
        // ParticleEngine calls pickSprite from exactly one place: the deprecated
        // register(ParticleType, ParticleProvider.Sprite) overload, which binds on the provider's
        // behalf. registerSpriteSet just stores the provider, so a particle registered that way
        // arrives with sprite == null and its four UV accessors read a null sprite. The null
        // guards in SlashParticle keep that from being a crash, which is exactly why it went
        // unnoticed: the particle rendered nothing and said nothing.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.SLASH.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) -> {
                    if (!level.isClientSide) {
                        return null;
                    }
                    com.cortes.combat.particle.SlashParticle particle =
                            new com.cortes.combat.particle.SlashParticle(
                                    level, x, y, z, dx, dy, dz, options);
                    particle.bindSprite(sprites);
                    return particle;
                });

        // The purification plume. Unlike the slash this is a normal animated sprite: the 16x64
        // art is an .mcmeta animation (four frames read off the strip's height), so the particle
        // only binds the sprite set and the atlas walks the frames. No UV cutting, no frame count
        // in Java. SimpleParticleType as the option type, because it carries no data.
        //
        // **Y decia SANGRE, que era el tipo equivocado.** El efecto de purificacion del cobre
        // spawnea PURIFIED desde PurificationEffect:75, y con el proveedor registrado sobre SANGRE
        // ese tipo se quedaba SIN proveedor: ParticleEngine devuelve null para un tipo sin
        // proveedor y el cliente descarta la particula en silencio, sin error y sin log. O sea que
        // la purificacion cobraba el dano y no se dibujaba nunca. El sintoma es el mismo que ya
        // costo el slash: una particula que se registra, se spawnea, y no se ve.
        //
        // Y el segundo registerSpriteSet de abajo -- el de SangreParticle -- pisaba a este, asi que
        // PurifiedParticle era codigo muerto por partida doble.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.PURIFIED.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.PurifiedParticle(
                                level, x, y, z, dx, dy, dz, sprites));

        // La sangre. A diferencia de la pluma, el dx/dy/dz que llega del paquete SIRVE: es el
        // salpic&oacute;n que la gota trae al nacer, y el que despues la gravedad tira al piso.
        // Por eso el proveedor no los ignora -- ver SangreParticles sobre lo que el paquete puede
        // y no puede decirle a una gota.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.SANGRE.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.SangreParticle(
                                level, x, y, z, dx, dy, dz, sprites));

        // Una mosca. Su velocidad de salida se descarta dentro de la propia part&iacute;cula:
        // una mosca se propulsa sola.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.MOSCA.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.MoscaParticle(
                                level, x, y, z, dx, dy, dz, sprites));

        // **El rayo sonico del Guardian.** Sin proveedor, `ParticleEngine` devuelve null y la
        // particula se descarta en silencio: el haz no se ve y no hay ni un error en el log. Es la
        // misma trampa que ya costo el slash y la purificacion. (o_o)
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.SONIC_BEAM.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.SonicBeamParticle(
                                level, x, y, z, dx, dy, dz, sprites));

        // **El pixel astral del Colimador.** Se tira hacia el rayo, oscila entre rojo y negro y
        // al morir sube y se apaga. (o_o)
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.COLIMADOR_SPARK.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.ColimadorSparkParticle(
                                level, x, y, z, dx, dy, dz, sprites));

        // **La lectura de un golpe.** El proveedor recibe las opciones, y de ahi salen las dos
        // cosas que el punto necesita: el color del split y cual de las DOS texturas usar. El
        // sprite se elige por indice dentro de la particula, no por edad -- ver HurtParticle.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.HURT.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.HurtParticle(
                                level, x, y, z, dx, dy, dz, sprites, options));

        // El corazoncito verde. Sin opciones: el color esta en el arte y el ascenso en la clase.
        event.registerSpriteSet(com.cortes.combat.registry.ModParticleTypes.CURAR.get(),
                sprites -> (options, level, x, y, z, dx, dy, dz) ->
                        new com.cortes.combat.particle.CurarParticle(
                                level, x, y, z, dx, dy, dz, sprites));

    }

    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceIds.rl("damage_overlay"),
                new DamageOverlayLayer());
        // La vision astral ya no es una capa de pantalla: es un PostChain en `AstralVisionEffect`. (o_o)
        // **Envuelta y no reemplazada, y ese cambio es una llave de config.**
        // `replaceLayer` tiraba la capa de vanilla para siempre: con `hud.combatCrosshair`
        // apagada quedaba la pantalla sin mira, que es lo contrario de lo que el comentario de la
        // config promete ("con esto apagado se dibuja la vanilla"). `wrapLayer` entrega la capa
        // vieja y devuelve la nueva, asi que la decision se toma por frame y la vanilla sigue
        // viva debajo. (⌒‿⌒)
        CombatCrosshairLayer crosshair = new CombatCrosshairLayer();
        event.wrapLayer(VanillaGuiLayers.CROSSHAIR, vanilla -> (graphics, delta) -> {
            // **Apuntar con un arma a distancia apaga la mira entera**, la nuestra y la de
            // vanilla: el preview ya dice donde va el tiro y dos marcadores en el mismo tiro
            // ensucian el centro de la camara, que es donde el jugador mira. Va aca y no en la
            // capa para que el toggle de `combatCrosshair` no deje la vanilla encendida. (o_o)
            if (RangedAim.hidesCrosshair()) {
                return;
            }
            if (ClientConfig.HUD_CROSSHAIR.get()) {
                crosshair.render(graphics, delta);
            } else {
                vanilla.render(graphics, delta);
            }
        });
        event.registerAbove(VanillaGuiLayers.CROSSHAIR,
                ResourceIds.rl("cooldown_brackets"),
                new CooldownBracketLayer());
        event.registerAbove(VanillaGuiLayers.CROSSHAIR,
                ResourceIds.rl("guard_orbs"),
                new GuardOrbsLayer());
        // **La barrita chica de la offhand**, debajo de la mira: el segundo arma recargando.
        event.registerAbove(VanillaGuiLayers.CROSSHAIR,
                ResourceIds.rl("offhand_cooldown"),
                new OffhandCooldownLayer());
        // **El subrayado plateado de la digestion**, debajo de la barra de hambre: cuanto queda
        // del bocado. (o_o)
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL,
                ResourceIds.rl("meal_underline"),
                new MealUnderlineLayer());
        // **Dia de los Inocentes**: la vida vanilla se reemplaza por corazones de amor y la barra
        // de hambre desaparece del todo. El subrayado de digestion tambien se apaga. (o_o)
        event.replaceLayer(VanillaGuiLayers.PLAYER_HEALTH, new LoveHeartsLayer());
        event.replaceLayer(VanillaGuiLayers.FOOD_LEVEL, (graphics, delta) -> { });
        event.wrapLayer(ResourceIds.rl("meal_underline"), old -> (graphics, delta) -> { });
    }

    /**
     * Raises the starting FOV, once.
     *
     * <p>Only while the option still reads as vanilla's own 70. That single comparison is the
     * whole mechanism: it means a fresh install gets a sane view, and a player who has already
     * picked their own number is never overruled, with no flag to remember and nothing to go
     * stale. The value is left in the options screen either way, so it stays adjustable.</p>
     */
    /**
     * {@code @SubscribeEvent} on the mod bus, which is what makes any of the above run.
     *
     * <p><b>This annotation was missing, and nothing in the file said so.</b> The method had a
     * javadoc explaining in detail why the fuse properties have to be registered on this event and
     * not in the constructor, it took the right event type, and it enqueued the right work -- and it
     * was never called, because a method that handles a lifecycle event is a convention, not a
     * declaration. With no subscriber, {@link ArcabuzModelProperties#register()} never ran, so
     * {@code ItemProperties} had no entry for either predicate, and
     * {@code ItemOverrides#resolve} fills an unregistered property with {@code NEGATIVE_INFINITY}.
     * Every override then failed, on every frame, for the whole session, and the gun drew its base
     * model forever: the flintlock never moved and the flame never appeared.</p>
     *
     * <p>The two symptoms looked like two bugs in two files, and the one real cause was a line
     * that was not there. Nothing warns about an unsubscribed handler, the client log is clean, and
     * the model bakes without complaint -- a predicate nobody registered is indistinguishable from
     * a predicate that is simply never satisfied.</p>
     */
    // (onRegisterAdditionalModels se borró de esta clase: con el id del icono corregido
    // registraría dos veces el mismo MRL que FlatInventoryIcon.onRegisterAdditional, y nadie
    // lo llamaba. Un solo sitio para el registro del icono: FlatInventoryIcon.)
    @net.neoforged.bus.api.SubscribeEvent
    /**
     * El renderer de la onda de filo: el suyo, con el modelo del dueño.
     *
     * <p>Antes era el {@code ThrownItemRenderer} de vanilla sobre una flecha, y era un placeholder
     * declarado. El modelo existe, así que el placeholder se fue con él -- y el {@code ItemSupplier}
     * de la entidad también, porque un componente que ya nadie lee es la forma exacta de un bug que
     * este proyecto ya pagó.</p>
     *
     * <p>Ver {@link SlashWaveRenderer} para el orden de la pose y para el registro del modelo, que
     * es la mitad que se olvida: un modelo que nada pide no se hornea.</p>
     */
    private static void registerEntityRenderers(
            net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        // **El cubo del Residuo Astral**, dibujado con el shader proyectivo del portal del End. (o_o)
        event.registerBlockEntityRenderer(
                com.cortes.combat.registry.ModBlockEntities.RESIDUO_ASTRAL.get(),
                ResiduoAstralRenderer::new);
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.SLASH_WAVE.get(),
                SlashWaveRenderer::new);
        // **Y la nube de moscas, aunque su renderer no dibuje nada.**
        //
        // No es decoracion: `EntityRenderDispatcher` dereferencia el renderer en `shouldRender` y
        // en `render` sin guarda de nulo, asi que un EntityType sin renderer registrado no es una
        // entidad invisible sino un NPE en el render thread la primera vez que alguien mira hacia
        // ahi. Lo que dibuja la nube son las particulas que el servidor le suelta adentro.
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.MOB_CLOUD.get(),
                MobCloudRenderer::new);
        // Y el orbe de antimateria, por lo mismo: su renderer dibuja nada y tiene que existir.
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.ANTIMATTER_ORB.get(),
                AntimatterOrbRenderer::new);
        // **Y el Firestone de Mungus, con el renderer de items tirados.** Una Firestone entera
        // dibujada por el mismo renderer que dibuja una papa volando: el proyectil es lo que la
        // recamara escupe, y un renderer propio seria dibujar a mano un item que el juego ya sabe
        // dibujar. La escala es tres porque la bola es de un bloque y el item solo es chico.
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.MUNGUS_SHELL.get(),
                context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(
                        context, 3.0F, true));
        // **Y el zarcillo de sculk**, el unico con modelo de entidad propio: dos planos cruzados
        // que brotan del piso. Ver `SculkTendrilRenderer` para el orden de la pose. (o_o)
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.SCULK_TENDRIL.get(),
                SculkTendrilRenderer::new);
        // **Y el gob del vomito**, con su amalgama de cubos girando. Tercera entidad con modelo.
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.SCULK_GOB.get(),
                SculkGobRenderer::new);
        // **Los PNG billboard del Dia de los Inocentes** (furro y vendedor) y el jefe conejo
        // con su sombrero de bruja. (o_o)
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.FURRO.get(),
                FurroRenderer::new);
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.HELLUVA_BUNNY.get(),
                HelluvaBunnyRenderer::new);
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.ANTONIETA.get(),
                AntonietaRenderer::new);
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.NAPOLEOCO.get(),
                NapoleocoRenderer::new);
        event.registerEntityRenderer(com.cortes.combat.registry.ModEntities.VENDOR_IA.get(),
                VendorRenderer::new);
    }

    /**
     * La capa del modelo del zarcillo: <b>el segundo paso del registro</b>, el que se olvida.
     *
     * <p>Un {@code EntityRendererProvider.Context#bakeLayer} pide una capa horneada; si nadie la
     * declaro, el error sale al hornear modelos del cliente y no cuando la entidad aparece, asi
     * que un playtest que no llega a mirar el zarcillo igual revienta al entrar al mundo. (o_o)</p>
     */
    public static void registerLayerDefinitions(
            net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SculkTendrilModel.LAYER, SculkTendrilModel::createBodyLayer);
        event.registerLayerDefinition(SculkGobModel.LAYER, SculkGobModel::createBodyLayer);
        event.registerLayerDefinition(WitchHatModel.LAYER, WitchHatModel::createBodyLayer);
        event.registerLayerDefinition(VendorModel.LAYER, VendorModel::createBodyLayer);
    }

    /**
     * Las poses de los weapon packs entran al reload de recursos del cliente.
     *
     * <p>Público y no privado aunque nadie lo llame desde afuera: el EventBus de Forge 1.20.1
     * rechaza un {@code @SubscribeEvent} privado en carga de clase, y esta clase se carga en
     * las dos patas. (¬‿¬)</p>
     */
    public static void registerPackPoses(
            net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(com.cortes.combat.weaponpack.WeaponPackPoses.INSTANCE);
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        // **El arco: la cuerda al ritmo de su ventana.** Despues del bloque estatico de
        // `ItemProperties` (que registra la de vanilla), asi que este reemplaza. Ver `BowPull`.
        BowPull.install();
        // **The arcabuz's fuse frame, first, and on this event rather than in the constructor.**
        //
        // The first version called it from the constructor and the client died before the world
        // loaded: `NullPointerException: Trying to access unbound value: ResourceKey[minecraft:item
        // / cortescombat:arcabuz]`. It reads `ModItems.ARCABUZ.get()` to say which item the
        // property belongs to, and the constructor runs before the item registry is frozen and
        // bound, so the deferred item is not a value yet.
        //
        // `ItemProperties` is a client-side table the models consult when they are baked, and
        // baking happens after client setup -- so this is the window, which is where vanilla's
        // fishing rod puts its own `cast` property too.
        event.enqueueWork(ArcabuzModelProperties::register);
        // **El modelo sin lente del Colimador**: la misma ventana que el arcabuz. (o_o)
        event.enqueueWork(ColimadorModelProperties::register);

        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return;
        }
        if (mc.options.fov().get() != ClientConfig.VANILLA_FOV) {
            return;
        }
        int wanted = ClientConfig.STARTING_FOV.get();
        if (wanted == ClientConfig.VANILLA_FOV) {
            return;
        }
        mc.options.fov().set(wanted);
    }
}
