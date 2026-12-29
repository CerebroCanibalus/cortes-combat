package com.cortes.combat.net;

import com.cortes.combat.platform.CombatState;

import com.cortes.combat.anim.EntityAnimationPayload;
import com.cortes.combat.attack.AttackCooldown;
import com.cortes.combat.attack.CombatEngine;
import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.CombatFeedback;
import com.cortes.combat.guard.GuardHandler;
import com.cortes.combat.state.SyncState;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Central registration of every payload, plus the server side of charge input and the
 * outbound state sync.
 */
public final class ModNetworking {

    /** Only send when a value actually moved enough to be visible. */
    private static final float SYNC_EPSILON = 0.01F;

    private ModNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SwingPayload.TYPE, SwingPayload.STREAM_CODEC,
                ModNetworking::handleSwing);
        registrar.playToServer(GuardInputPayload.TYPE, GuardInputPayload.STREAM_CODEC,
                ModNetworking::handleGuardInput);
        registrar.playToServer(SpecialPayload.TYPE, SpecialPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.special.SpecialHandler.resolve(sp, payload.stack());
                    }
                });        registrar.playToServer(SpecialHeldPayload.TYPE,
                SpecialHeldPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.special.Arcabuz.setHeld(sp, payload.held());
                        // **Y el segundo que escucha el boton derecho.** El flag es del BOTON y no
                        // del arcabuz, asi que cualquiera que tenga algo que hacer mientras este
                        // abajo tiene que enterarse: la pala carga el orbe asi. Que esto viva en el
                        // handler del arcabuz es historia, no diseÃ±o.
                        com.cortes.combat.special.SpecialCharges.setHeld(sp, payload.held());
                        // **El Colimador ya no escucha el boton derecho**: dispara con el izquierdo
                        // por `ColimadorTriggerPayload`, para no abrir cofres por accidente. (o_o)
                    }
                });
        registrar.playToClient(CombatStatePayload.TYPE, CombatStatePayload.STREAM_CODEC,
                ModNetworking::handleCombatState);
        registrar.playToClient(DebugTogglePayload.TYPE, DebugTogglePayload.STREAM_CODEC,
                ModNetworking::handleDebugToggle);
        registrar.playToClient(CombatFeedbackPayload.TYPE, CombatFeedbackPayload.STREAM_CODEC,
                ModNetworking::handleCombatFeedback);
        registrar.playToClient(ParryStatePayload.TYPE, ParryStatePayload.STREAM_CODEC,
                ModNetworking::handleParryState);
        registrar.playToClient(ArcabuzFusePayload.TYPE, ArcabuzFusePayload.STREAM_CODEC,
                ModNetworking::handleArcabuzFuse);
        registrar.playToClient(CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC,
                ModNetworking::handleCameraShake);

        // Another player's combat state, so this client can work out their pose.
        //
        // **It is the same shape of question as `CombatStatePayload` and not the same question.**
        // That one goes to a player about their own HUD; this one goes to everyone who can see a
        // given player, about that player. The destinations differ, so the packets differ.
        registrar.playToClient(PlayerCombatStatePayload.TYPE,
                PlayerCombatStatePayload.STREAM_CODEC,
                ModNetworking::handlePlayerCombatState);

        // The three moments a clock cannot work out from state: the strike, the sweep, the cancel.
        registrar.playToClient(CombatEventPayload.TYPE, CombatEventPayload.STREAM_CODEC,
                ModNetworking::handleCombatEvent);
        // "You fired", and the things it reached. The server cannot place the muzzle flash --
        // the weapon's transform is the client's, and the only point the server can produce is
        // the player's eye, which is on the view axis and reads as the screen flickering. So it
        // says WHAT happened and the client works out WHERE the gun is.
        registrar.playToClient(ArcabuzShotPayload.TYPE, ArcabuzShotPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof net.minecraft.client.player.LocalPlayer) {
                        com.cortes.combat.client.ClientArcabuzShot.arm(payload.targets());
                    }
                });
        registrar.playToClient(DelayedSoundPayload.TYPE, DelayedSoundPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof net.minecraft.client.player.LocalPlayer p) {
                        com.cortes.combat.client.DelayedSounds.queue(
                                payload.sound(),
                                net.minecraft.sounds.SoundSource.PLAYERS,
                                1.0F, payload.pitch(), payload.delayTicks());
                    }
                });

        // **La config del server, para que el cliente no lea la suya.**
        //
        // <p>El mensaje va al FINAL de la lista y es <b>opcional</b>: un cliente con un jar
        // anterior no lo conoce, y si el server lo mandara como obligatorio la conexion se
        // caeria. Opcional significa que el cliente viejo lo ignora y sigue jugando con su
        // copia -- que es lo de siempre.
        //
        // <p><b>Y el registro va por el registrar que DEVUELVE {@code optional()}</b>, que es
        // una <em>copia</em>: el metodo clona el registrar con la bandera puesta y devuelve el
        // clon (verificado en el fuente de NeoForge 21.1.250,
        // {@code PayloadRegistrar#optional}). Un {@code registrar.optional();} solo, sin usar lo
        // que devuelve, deja la copia en el aire y registra el payload como <b>obligatorio</b>:
        // el cliente viejo no lo tiene, y el handshake de NeoForge <b>cae la conexion</b> en vez
        // de dejarla pasar. Era exactamente el bug que este mensaje queria evitar.
        //
        // <p>El clon es una variable aparte a proposito: si el registro se hiciera con
        // {@code registrar = registrar.optional()}, cualquier mensaje que se agregara despues
        // en este metodo seria opcional sin que nadie lo pidiera.</p>
        PayloadRegistrar optional = registrar.optional();
        optional.playToClient(ServerSettingsPayload.TYPE, ServerSettingsPayload.STREAM_CODEC,
                ModNetworking::handleServerSettings);

        // **El balance de un item, el que el server resolvio.**
        //
        // <p>El pedido va del cliente al server y la respuesta va del server al cliente. LOS
        // DOS SON OPCIONALES: un canal obligatorio que falta en el otro lado tumba la
        // conexion (verificado en el fuente de NeoForge 21.1.250), y en las dos direcciones.
        // **EL PEDIDO TAMBIEN VA POR UN CLON OPCIONAL.**
        //
        // Antes iba por el registrar original, y eso CAIA LA CONEXION de cualquier cliente que
        // no tuviera el canal: un `playToServer` obligatorio que el otro lado no conoce no se
        // ignora, se EXIGE (verificado en el fuente de NeoForge 21.1.250,
        // NetworkComponentNegotiator#negotiate: un componente no opcional que falta en el otro
        // lado da success=false, y el cliente ve la pantalla de mismatch de canales).
        //
        // El comentario de abajo de mas abajo razonaba al reves: "un cliente viejo que no lo
        // conoce no lo manda nunca". No lo manda nunca es verdad, pero el handshake razona
        // sobre lo que esta REGISTRADO en cada lado, no sobre lo que se mando. Un canal que el
        // servidor exige y el cliente no tiene tumba la conexion antes de jugar un tick.
        //
        // Opcional NO basta solo: un cliente nuevo contra un server viejo mandaria el pedido
        // por un canal que el server no tiene, y NeoForge lo rechaza con
        // UnsupportedOperationException (verificado en el fuente de 21.1.250, checkPacket).
        // Por eso el cliente PREGUNTA el canal antes de mandar (hasChannel) y, si no esta,
        // no marca el item pendiente: el tooltip se queda con la copia local, que es lo de
        // siempre.
        PayloadRegistrar balanceRequest = registrar.optional();
        balanceRequest.playToServer(BalanceRequestPayload.TYPE, BalanceRequestPayload.STREAM_CODEC,
                ModNetworking::handleBalanceRequest);
        PayloadRegistrar balanceOptional = registrar.optional();
        balanceOptional.playToClient(BalancePayload.TYPE, BalancePayload.STREAM_CODEC,
                ModNetworking::handleBalance);

        // **El swing de la OFFHAND: el duelo.**
        //
        // <p>Va por el registrar que DEVUELVE {@code optional()}, y no por el original: un
        // {@code playToServer} obligatorio que el cliente no conoce hace <b>caer la conexion</b>
        // (verificado en el fuente de NeoForge 21.1.250: si falta un payload no opcional, la
        // conexion falla). Un cliente con un jar anterior no manda este mensaje nunca, y por eso
        // tiene que ser opcional: lo que no se manda no puede romper la conexion.
        //
        // <p>Y es un mensaje NUEVO, no un campo nuevo en el del swing: cambiar la forma del
        // mensaje del swing rompe a un cliente con el jar anterior, que leeria basura donde
        // espera tres campos.</p>
        PayloadRegistrar offhandSwing = registrar.optional();
        offhandSwing.playToServer(OffhandSwingPayload.TYPE, OffhandSwingPayload.STREAM_CODEC,
                ModNetworking::handleOffhandSwing);

        // **El estado de la offhand para la barrita chica del HUD.**
        //
        // <p>Es un mensaje NUEVO porque el del estado de la main esta en su techo de seis campos
        // (el techo de {@code StreamCodec.composite} en 1.21.1) y porque cambiar la forma de un
        // payload rompe a un cliente con el jar anterior. Opcional, como los demas de este
        // bloque: un cliente viejo no lo conoce y sigue con su copia local.</p>
        PayloadRegistrar offhandState = registrar.optional();
        offhandState.playToClient(OffhandStatePayload.TYPE, OffhandStatePayload.STREAM_CODEC,
                ModNetworking::handleOffhandState);

        // **El estado de la offhand de OTRO jugador: el duelo en tercera persona.**
        //
        // <p>Va por el registrar que DEVUELVE {@code optional()}, como todos los mensajes
        // nuevos de este bloque: un cliente con el jar anterior no lo conoce y la conexion no
        // se cae (verificado en el fuente de NeoForge 21.1.250: si falta un payload no
        // opcional, la conexion falla).</p>
        //
        // <p><b>Y es un mensaje NUEVO y no dos campos mas del estado de la main.</b> El estado
        // de la main son nueve campos que ya cruzan el cable, y agregar dos mas haria que un
        // cliente viejo leyera numeros plausibles en los campos equivocados: no un crash, que
        // es lo de menos, sino datos que no significan nada.</p>
        PayloadRegistrar offhandCombatState = registrar.optional();
        offhandCombatState.playToClient(OffhandCombatStatePayload.TYPE,
                OffhandCombatStatePayload.STREAM_CODEC,
                ModNetworking::handleOffhandCombatState);

        // **El cambio de stance de un arma con modos.** Un clon de optional() como todos los
        // mensajes nuevos: un cliente con un jar anterior no lo conoce, y un playToServer
        // obligatorio que falta en el otro lado hace caer la conexion en el handshake. (o_o)
        PayloadRegistrar stanceToggle = registrar.optional();
        stanceToggle.playToServer(StanceTogglePayload.TYPE, StanceTogglePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.stance.StanceHandler.toggle(sp, payload.stack());
                    }
                });

        // **El golpe sonico del par del Guardian: dos mensajes, como el resto.**
        //
        // La intencion va del cliente al server (los dos botones abajo) y el estado vuelve a los
        // que miran y al dueno. Opcionales los dos, por la misma razon que todos los mensajes
        // nuevos: un jar viejo de un lado no puede tumbar la conexion. (o_o)
        PayloadRegistrar wardenSonic = registrar.optional();
        wardenSonic.playToServer(WardenSonicPayload.TYPE, WardenSonicPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        com.cortes.combat.special.WardenSonicHandler.setBothHeld(
                                player, payload.bothHeld());
                    }
                });
        PayloadRegistrar wardenSonicState = registrar.optional();
        wardenSonicState.playToClient(WardenSonicStatePayload.TYPE,
                WardenSonicStatePayload.STREAM_CODEC,
                ModNetworking::handleWardenSonicState);
        // El aviso de ataque del Warden: el pecho que late durante la telegrafia. Opcional por la
        // regla de siempre, y al final del canal para no mover ningun id. (o_o)
        PayloadRegistrar wardenTell = registrar.optional();
        wardenTell.playToClient(WardenTellPayload.TYPE, WardenTellPayload.STREAM_CODEC,
                ModNetworking::handleWardenTell);
        // El tinte de los infestados: un id de entidad por criatura. Opcional y al final, por las
        // mismas dos reglas que el aviso de ataque. (o_o)
        PayloadRegistrar wardenInfest = registrar.optional();
        wardenInfest.playToClient(WardenInfestPayload.TYPE, WardenInfestPayload.STREAM_CODEC,
                ModNetworking::handleWardenInfest);
        // La musica del Warden: el estado por entidad. Opcional y al final, como sus hermanos. (o_o)
        PayloadRegistrar wardenMusic = registrar.optional();
        wardenMusic.playToClient(WardenMusicPayload.TYPE, WardenMusicPayload.STREAM_CODEC,
                ModNetworking::handleWardenMusic);
        // El control mental del Warden: el cliente mueve el cuerpo porque las teclas y la camara
        // viven alla. Opcional y al final de la lista. (o_o)
        PayloadRegistrar wardenMind = registrar.optional();
        wardenMind.playToClient(WardenMindPayload.TYPE, WardenMindPayload.STREAM_CODEC,
                ModNetworking::handleWardenMind);
        // La salida de la tierra de un infestado: id y duracion para que el cliente lo dibuje.
        // Opcional y al final de la lista. (o_o)
        PayloadRegistrar wardenEmerge = registrar.optional();
        wardenEmerge.playToClient(WardenEmergePayload.TYPE, WardenEmergePayload.STREAM_CODEC,
                ModNetworking::handleWardenEmerge);
        // Las animaciones por entidad: el clip y los ticks para que el cliente lo evalue.
        // Opcional y al final de la lista. (o_o)
        PayloadRegistrar entityAnimation = registrar.optional();
        entityAnimation.playToClient(EntityAnimationPayload.TYPE, EntityAnimationPayload.STREAM_CODEC,
                ModNetworking::handleEntityAnimation);
        // El aggro de la fase 1: lo que hace latir el corazon del Warden a nuestro ritmo.
        // Opcional y al final de la lista, como todos sus hermanos. (o_o)
        PayloadRegistrar wardenAggro = registrar.optional();
        wardenAggro.playToClient(WardenAggroPayload.TYPE, WardenAggroPayload.STREAM_CODEC,
                ModNetworking::handleWardenAggro);
        // El trazo del haz del Colimador: opcional y al final de la lista. (o_o)
        PayloadRegistrar colimadorBeam = registrar.optional();
        colimadorBeam.playToClient(ColimadorBeamPayload.TYPE, ColimadorBeamPayload.STREAM_CODEC,
                ModNetworking::handleColimadorBeam);
        // **Y el gatillo**: el boton izquierdo con el Colimador en la mano, opcional y al final
        // de la lista para no mover ningun id. (o_o)
        PayloadRegistrar colimadorTrigger = registrar.optional();
        colimadorTrigger.playToServer(ColimadorTriggerPayload.TYPE,
                ColimadorTriggerPayload.STREAM_CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.special.Colimador.setHeld(sp, payload.held());
                    }
                });
        // El espejo del Desfase Astral: id, amplifier y duracion. Opcional y al final de la
        // lista para no mover ningun id. (o_o)
        PayloadRegistrar desfaseSync = registrar.optional();
        desfaseSync.playToClient(DesfaseSyncPayload.TYPE, DesfaseSyncPayload.STREAM_CODEC,
                ModNetworking::handleDesfaseSync);
        // El debug visual del Warden: la foto que el cliente dibuja con lineas. Opcional y al
        // final de la lista para no mover ningun id. (o_o)
        PayloadRegistrar wardenDebug = registrar.optional();
        wardenDebug.playToClient(WardenDebugPayload.TYPE, WardenDebugPayload.STREAM_CODEC,
                ModNetworking::handleWardenDebug);
        // La config de comida para tooltip y HUD, opcional y al final de la lista para no mover
        // ningun id. (o_o)
        PayloadRegistrar mealSettings = registrar.optional();
        mealSettings.playToClient(MealSettingsPayload.TYPE, MealSettingsPayload.STREAM_CODEC,
                ModNetworking::handleMealSettings);
        // La digestion del jugador para el subrayado plateado del HUD: opcional y despues de la
        // config de comida. (o_o)
        PayloadRegistrar mealState = registrar.optional();
        mealState.playToClient(MealStatePayload.TYPE, MealStatePayload.STREAM_CODEC,
                ModNetworking::handleMealState);
        // **El movimiento propio del jugador para el Warden**: un booleano en los bordes, opcional
        // y al final de la lista para no mover ningun id. (o_o)
        PayloadRegistrar wardenMove = registrar.optional();
        wardenMove.playToServer(WardenMovePayload.TYPE, WardenMovePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.warden.WardenMoveInput.setMoving(sp, payload.moving());
                    }
                });

        // **Dia de los Inocentes**: amor, clases y vendedor. Opcionales y al final, como todos
        // los mensajes nuevos. (o_o)
        PayloadRegistrar furfunLove = registrar.optional();
        furfunLove.playToClient(LoveStatePayload.TYPE, LoveStatePayload.STREAM_CODEC,
                ModNetworking::handleLoveState);
        PayloadRegistrar furfunOpenClass = registrar.optional();
        furfunOpenClass.playToClient(OpenClassPayload.TYPE, OpenClassPayload.STREAM_CODEC,
                ModNetworking::handleOpenClass);
        PayloadRegistrar furfunChooseClass = registrar.optional();
        furfunChooseClass.playToServer(ChooseClassPayload.TYPE, ChooseClassPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.furfun.FurFunServer.chooseClass(sp, payload.heroId());
                    }
                });
        PayloadRegistrar furfunOpenVendor = registrar.optional();
        furfunOpenVendor.playToClient(OpenVendorPayload.TYPE, OpenVendorPayload.STREAM_CODEC,
                ModNetworking::handleOpenVendor);
        PayloadRegistrar furfunBuy = registrar.optional();
        furfunBuy.playToServer(VendorBuyPayload.TYPE, VendorBuyPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.cortes.combat.furfun.FurFunServer.buy(sp, payload.index());
                    }
                });
        // Los creditos finales de la broma: opcional y al final del canal. (o_o)
        PayloadRegistrar furfunOpenCredits = registrar.optional();
        furfunOpenCredits.playToClient(OpenCreditsPayload.TYPE, OpenCreditsPayload.STREAM_CODEC,
                ModNetworking::handleOpenCredits);
    }

    /** El estado de amor del jugador para el HUD de corazones y la clase. (o_o) */
    private static void handleLoveState(LoveStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.ClientFurFunState.accept(
                payload.love(), payload.max(), payload.heroId()));
    }

    /** El servidor pide elegir clase: el cliente abre la pantalla. (o_o) */
    private static void handleOpenClass(OpenClassPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.FurFunScreens.openClassSelect());
    }

    /** El vendedor abre la tienda en el cliente. (o_o) */
    private static void handleOpenVendor(OpenVendorPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.FurFunScreens.openVendor());
    }

    /** El jefe cayo: el cliente abre la pantalla de creditos. (o_o) */
    private static void handleOpenCredits(OpenCreditsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.FurFunScreens.openCredits());
    }

    /** La config de comida: la puerta del cliente la guarda para tooltip y HUD. (o_o) */
    private static void handleMealSettings(MealSettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.SyncedSettings.acceptMeal(
                payload.survivalRework(), payload.satietyTicksPerNutrition()));
    }

    /** La digestion: el cliente guarda los dos numeros y el HUD dibuja. (o_o) */
    private static void handleMealState(MealStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.ClientMealState.accept(payload));
    }

    /** El debug visual del Warden: el cliente guarda la foto y el renderer dibuja lineas. (o_o) */
    private static void handleWardenDebug(WardenDebugPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenDebugClient.accept(payload));
    }

    /** El trazo del Colimador: el cliente lo guarda por id y el renderer lo dibuja. (o_o) */
    private static void handleColimadorBeam(ColimadorBeamPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.ColimadorBeamClient.accept(payload));
    }

    /** El espejo del Desfase: el cliente lo guarda por id para el aura y las replicas. (o_o) */
    private static void handleDesfaseSync(DesfaseSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.ClientDesfase.accept(
                payload.entityId(), payload.amplifier(), payload.durationTicks()));
    }

    /** El aggro de la fase 1: el cliente lo guarda por id y el latido lo lee. (o_o) */
    private static void handleWardenAggro(WardenAggroPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenHeartbeatClient.accept(payload));
    }

    /** La animacion por entidad: el cliente guarda el clip y el reloj. (o_o) */
    private static void handleEntityAnimation(EntityAnimationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.anim.EntityAnimationClient.accept(payload));
    }

    /** La salida de la tierra: el cliente guarda el id y el reloj. (o_o) */
    private static void handleWardenEmerge(WardenEmergePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.ClientEmerging.accept(payload));
    }

    /** El control mental: el cliente guarda el Warden y el reloj. (o_o) */
    private static void handleWardenMind(WardenMindPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenMindClient.accept(payload));
    }

    /** La musica del Warden: el cliente guarda el estado por id y elige la pista. (o_o) */
    private static void handleWardenMusic(WardenMusicPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenMusicClient.accept(payload));
    }

    /** El aviso de ataque: el cliente lo temporiza y dibuja el pulso del pecho. (o_o) */
    private static void handleWardenTell(WardenTellPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenTellClient.accept(payload));
    }

    /** El tinte de los infestados: el cliente guarda el id y el renderer lo consulta. (o_o) */
    private static void handleWardenInfest(WardenInfestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // **Id negativo = curo**: la curacion del evoker reusa la misma forma del payload. (o_o)
            if (payload.entityId() < 0) {
                com.cortes.combat.client.ClientInfested.unmark(-payload.entityId());
            } else {
                com.cortes.combat.client.ClientInfested.mark(payload.entityId());
            }
            if (com.cortes.combat.CombatTrace.on()) {
                com.cortes.combat.CortesCombat.LOGGER.info(
                        "[warden] tinte en el cliente: id {}", payload.entityId());
            }
        });
    }

    /**
     * El estado del golpe sonico de un jugador: la pose y el haz.
     *
     * <p>En {@code enqueueWork} por la leccion de siempre: un handler {@code playToClient} corre en
     * el hilo de red, y tocar el estado del cliente ahi escribe desde el hilo equivocado. (o_o)</p>
     */
    private static void handleWardenSonicState(WardenSonicStatePayload payload,
            IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.WardenSonicClient.accept(payload));
    }

    /** El estado de la offhand: la barrita chica del HUD. */
    private static void handleOffhandState(OffhandStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
                com.cortes.combat.client.ClientCombatState.setOffhandCooldown(
                        payload.cooldownRatio()));
    }

    /**
     * El swing de la offhand: lo resuelve la mano que golpeo.
     *
     * <p><b>El server decide si la offhand puede atacar.</b> El cliente dice "ataco con la
     * offhand" y el server mira que el item de la offhand sea de verdad un arma que pelea: un
     * bloque, una antorcha o un escudo ahi no atacan nunca, y la regla es del server porque es
     * el server el que cobra el dano.</p>
     */
    private static void handleOffhandSwing(OffhandSwingPayload payload,
            IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        com.cortes.combat.core.weapon.WeaponProfile offProfile =
                com.cortes.combat.attack.WeaponStats.of(player.getOffhandItem()).profile();
        if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {
            debug("swing de offhand ignorado: " + offProfile.id() + " no es un arma de la offhand");
            return;
        }
        // **La offhand tambien reporta.** Sin esta linea, un "la espada de la izquierda no pega"
        // no se puede distinguir de "el paquete no llego", "el press se rechazo" o "el release
        // llego sin press abierto": tres causas y ninguna huella. (o_o)
        if (com.cortes.combat.CombatTrace.on()) org.slf4j.LoggerFactory.getLogger("cortescombat").info(
                "[server] offhand de " + player.getName().getString()
                        + " press=" + payload.pressed()
                        + " objetivo=" + payload.entityId()
                        + " abierto=" + CombatState.chargeOffhand(player).holding()
                        + " ticks=" + CombatState.chargeOffhand(player).ticks()
                        + " cd=" + CombatState.cooldownOffhand(player).ticksRemaining());
        if (payload.pressed()) {
            if (!AttackCooldown.beginCharge(player,
                    com.cortes.combat.core.weapon.Hand.OFF)) {
                CombatState.setSwingBuffer(player, player.level().getGameTime());
            }
            return;
        }
        float charged = CombatEngine.resolveSwing(player, payload.entityId(),
                com.cortes.combat.core.weapon.Hand.OFF);
        if (charged != CombatEngine.NO_SWING) {
            // **El kind nuevo, y no el de la main.** Antes este mensaje no decia que mano
            // golpeo, asi que el duelo de un opponent movia el brazo DERECHO de los que lo
            // veian: el brazo equivocado, con el arma equivocada, y el brazo real quieto.
            PacketDistributor.sendToPlayersTrackingEntity(player,
                    CombatEventPayload.offhandStrike(player.getId(), charged,
                            com.cortes.combat.attack.AttackCooldown.intervalFor(player,
                                    com.cortes.combat.core.weapon.Hand.OFF)));
        }
    }

    /** One line, only when the debug switch is on. */
    private static void debug(String message) {
        if (com.cortes.combat.config.ServerConfig.debug()) {
            org.slf4j.LoggerFactory.getLogger("cortescombat").info("[server] " + message);
        }
    }

    /**
     * El cliente pregunta que hace un item, y el server responde con lo que resolvio.
     *
     * <p><b>La respuesta solo se da para lo que el jugador puede ver</b> (en las manos o en el
     * inventario): sin esa comprobacion, el mensaje seria una forma de preguntar por todo el
     * registro, de a un item por vez.</p>
     */
    private static void handleBalanceRequest(BalanceRequestPayload payload,
            IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.server.level.ServerPlayer sp)) {
            return;
        }
        BalanceSync sync = BalanceAnswers.of(sp, payload.itemId());
        if (sync == null) {
            return;
        }
        com.cortes.combat.platform.CombatPackets.sendToPlayer(sp, new BalancePayload(sync));
    }

    /** La respuesta del server: el cliente ya sabe como pelea ese item. */
    private static void handleBalance(BalancePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.net.SyncedBalance.accept(payload.balance()));
    }

    /**
     * El server mando su config: la puerta del cliente pasa a responder con esto.
     *
     * <p><b>Dentro de {@code enqueueWork}</b>, como todos los handlers: este corre en el hilo de
     * la red y lo que escribe es estado que lee el render y el input.</p>
     */
    private static void handleServerSettings(ServerSettingsPayload payload,
            IPayloadContext context) {
        context.enqueueWork(() -> com.cortes.combat.client.SyncedSettings.accept(
                payload.settings()));
    }

    private static void handleParryState(ParryStatePayload payload, IPayloadContext context) {
        com.cortes.combat.client.ClientCombatState.setParry(payload.active(), payload.cooldown());
    }

    /**
     * One other player's state arrived, and this client now has a clock for them.
     *
     * <p><b>The id in the payload is resolved against the level rather than trusted.</b> The state
     * carries a network entity id so the receiving side does not have to match names or UUIDs, but
     * an id can name something that is not a player: an entity that has just despawned, one that
     * left tracking, or an armor stand whose id this client has not heard about yet. So the lookup
     * is a question with an answer that can be "no", and a "no" is a state that is simply not
     * recorded.</p>
     *
     * <p><b>And the state's own id is what is kept, not the entity's.</b> They are the same number
     * today, but the key is the one the next packet will name: if the entity is replaced by one
     * with a different id, the old clock goes with the old id rather than the new player inheriting
     * somebody's half-finished swing.</p>
     *
     * <p>Gated on {@code LocalPlayer} like every other client-side handler here, because this class
     * is loaded on a dedicated server too and {@code context.player()} is a {@code ServerPlayer}
     * there. The pattern is not defensive: the branch that would fail is never taken.</p>
     */
    private static void handlePlayerCombatState(PlayerCombatStatePayload payload,
                                               IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.client.player.LocalPlayer local)) {
            return;
        }
        PlayerCombatState state = payload.state();
        net.minecraft.world.entity.Entity found = local.level().getEntity(state.entityId());
        if (!(found instanceof net.minecraft.client.player.AbstractClientPlayer player)) {
            // **Forget rather than record a partial state.**
            //
            // A clock with no profiles on it still produces a pose -- just one with no charge and
            // no guard, silently. That is the shape of bug this project has already paid for twice,
            // and a player rendered half-animated is worse than one rendered standing still,
            // because the first looks intentional.
            //
            // Forgetting is also what stops a leak: without this, an id that keeps resolving to
            // nothing keeps an entry alive forever.
            com.cortes.combat.client.RemotePoseStates.forget(state.entityId());
            return;
        }
        com.cortes.combat.client.RemotePoseStates.accept(state, player);
    }

    /**
     * A moment arrived, and one clock has to hear it.
     *
     * <p><b>Resolved by id, and a clock that does not exist is not created here.</b> An event for a
     * player nobody has a clock for cannot be played: the clock is what turns the charge into a
     * strike length and a swing age, and a clock made from this event alone would be a strike with
     * no state behind it. The state packet is what creates clocks; this one only moves them.</p>
     *
     * <p>That is also what makes a lost event harmless rather than wrong. The clock keeps running
     * from the last state it had, and the next event arrives on the next action &mdash; a weapon
     * that misses one strike is a weapon one beat out of date, not a weapon animating a strike
     * that never happened.</p>
     */
    private static void handleCombatEvent(CombatEventPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.client.player.LocalPlayer)) {
            return;
        }
        CombatEventPayload.Kind kind = payload.kind();
        int id = payload.entityId();
        switch (kind) {
            case STRIKE -> com.cortes.combat.client.RemotePoseStates.strike(
                    id, payload.charge(), payload.durationTicks());
            case SWEEP -> com.cortes.combat.client.RemotePoseStates.sweep(id);
            case CANCEL -> com.cortes.combat.client.RemotePoseStates.cancel(id);
            // **El golpe de la offhand: el reloj de la IZQUIERDA, no el de la main.** Antes
            // este mensaje no distinguia la mano, asi que el duelo de un opponent movia el
            // brazo derecho de los que lo veian: el brazo equivocado, con el arma equivocada.
            case OFFHAND_STRIKE -> com.cortes.combat.client.RemotePoseStates.offhandStrike(
                    id, payload.charge(), payload.durationTicks());
        }
    }

    /**
     * The off hand of another player: the duel, in third person.
     *
     * <p><b>El estado, no el momento.</b> El wind-up de la offhand necesita los ticks que el
     * boton lleva abajo, y eso es un estado: el server lo cuenta y lo manda, y el cliente
     * corre el mismo reloj que corre para la main.</p>
     */
    private static void handleOffhandCombatState(OffhandCombatStatePayload payload,
            IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.client.player.LocalPlayer local)) {
            return;
        }
        OffhandCombatState state = payload.state();
        net.minecraft.world.entity.Entity found = local.level().getEntity(state.entityId());
        if (!(found instanceof net.minecraft.client.player.AbstractClientPlayer player)) {
            // **Olvidar y no guardar un estado a medias.** Un reloj sin perfiles encima todavia
            // produce una pose: una sin carga y sin guardia, en silencio. Es la forma de bug que
            // este proyecto ya pago dos veces, y un jugador dibujado a medio animar es peor que
            // uno dibujado quieto, porque el primero parece intencional.
            com.cortes.combat.client.RemotePoseStates.forget(state.entityId());
            return;
        }
        com.cortes.combat.client.RemotePoseStates.acceptOffhand(state, player);
    }

    /**
     * The fuse started or stopped, and the client keeps the countdown from there.
     *
     * <p>On the transitions only, for the reason {@link ArcabuzFusePayload} gives. The client's
     * own clock runs against the server's and the jitter between them is normal, so a value that
     * arrives higher than the local one wins -- the same correction
     * {@code ClientCombatState#tickParry} makes, and for the same reason: without it a late
     * correction reads as "the number went up" and a client that mistakes that for a new press
     * restarts something it should have let finish.</p>
     */
    private static void handleArcabuzFuse(ArcabuzFusePayload payload, IPayloadContext context) {
        com.cortes.combat.client.ArcabuzFuseState.accept(
                payload.lit(), payload.fuseTicks(), payload.loaded(), payload.reloadTicks());
    }

    /**
     * El reventon le avisa a la camara del que lo ve.
     *
     * <p><b>Un temblor es un momento y no un estado</b>, asi que no entra en `CombatStatePayload`:
     * ese va por jugador y describe lo que el jugador ESTA haciendo, y el orbe revienta una vez
     * cada ciento veinte ticks. Lo que viaja es el aviso -- donde, cuanto y por cuanto -- y el
     * cliente lo gasta. Ver {@code CameraShake}.</p>
     */
    private static void handleCameraShake(CameraShakePayload payload, IPayloadContext context) {
        // **enqueueWork, y sin esto el temblor NO SE VE.** Verificado en el playtest: el shake no
        // aparecia "en absoluto" y la causa no era la amplitud (que ya se habia triplicado). Es que
        // este handler corria en el HILO DE RED y `CameraShake.accept` toca dos cosas que solo
        // existen en el hilo del cliente: `Minecraft.getInstance().level`, que ahi puede estar a
        // medio actualizar, y `ACTIVE`, una ArrayList que el render recorre cada frame. Un impulso
        // que se agrega desde otro hilo es un impulso que o no se agrega o desaparece.
        //
        // El proyecto ya tenia el patron correcto en otro lado (CortesCombatClient usa enqueueWork
        // para el registro del modelo del arcabuz). Faltaba aca.
        context.enqueueWork(() -> com.cortes.combat.client.CameraShake.accept(payload));
    }

    /**
     * Tell one player what the arcabuz is doing, so the model can burn through the fuse.
     *
     * <p><b>Four numbers and they are four states, not one state with decoration.</b> Every call
     * site below says which of them it is sending, because the two that were wrong before were
     * wrong in exactly this way: the lit packet used to say {@code loaded = false} and the press
     * used to say nothing at all, so the client spent a second showing an unloaded gun and a
     * reload with no motion on it.</p>
     *
     * @param fuseTicks   the whole fuse length on the light, or zero otherwise
     * @param loaded      whether the chamber holds its charge; <b>true while the fuse burns</b>
     * @param reloadTicks ticks of loading left, zero when no reload is running
     */
    public static void sendArcabuzFuse(ServerPlayer player, boolean lit, int fuseTicks,
                                       boolean loaded, int reloadTicks) {
        PacketDistributor.sendToPlayer(player,
                new ArcabuzFusePayload(lit, fuseTicks, loaded, reloadTicks));
    }

    /**
     * Asks one client's game to play a sound a number of ticks from now.
     *
     * <p>To the attacker only. It is their own swing being reported back to them, and a sound every
     * player in the radius heard would be the same hit heard twice from two directions.</p>
     *
     * @param pitch the final pitch, already scaled by whatever the weapon's own pitch is
     */
    public static void sendDelayedSound(
            net.minecraft.server.level.ServerPlayer to, String sound, float pitch, int delayTicks) {
        PacketDistributor.sendToPlayer(to,
                new DelayedSoundPayload(sound, pitch, delayTicks));
    }

    private static void handleCombatFeedback(CombatFeedbackPayload payload,
                                             IPayloadContext context) {
        // **El handler corre en el hilo de RED, no en el del cliente.** Escribir el estado del
        // HUD ahi es una carrera con el tick que lo lee: las banderas de actividad se pueden
        // perder. enqueueWork lo mueve al hilo del juego, que es donde CrosshairFeedback ya
        // deberia haber estado. (o_O)
        context.enqueueWork(() -> {
            com.cortes.combat.client.CrosshairFeedback.onEvent(payload.kind());
            // **El arma reacciona al golpe que ENTRÃ“, en la mano que lo tirÃ³.** Es la misma
            // confirmaciÃ³n del servidor que pinta la mira: si sÃ³lo se animara el swing, un
            // hachazo al aire y uno que parte a un zombie se verÃ­an idÃ©nticos. En el hilo del
            // juego, y ruteado por la mano del Ãºltimo tajo para no sacudir las dos en un duelo.
            // (o_o)
            if (payload.kind() == com.cortes.combat.core.CombatFeedback.HIT
                    || payload.kind() == com.cortes.combat.core.CombatFeedback.KILL) {
                if (com.cortes.combat.client.SwingInputHandler.lastAnnouncedHand()
                        == com.cortes.combat.core.weapon.Hand.OFF) {
                    com.cortes.combat.client.OffhandViewModel.onImpact();
                } else {
                    com.cortes.combat.client.ItemViewModel.onImpact();
                }
            }
        });
    }

    /**
     * Tell one player that a hit landed, so their crosshair can react.
     *
     * <p>Sent from the server rather than predicted on the client. A client that flashed on its
     * own swing would also flash on a swing into a wall or into a shield, and a crosshair that
     * cries wolf is worse than one that stays quiet: the player learns to wait for the colour
     * instead of watching for the hit.</p>
     */
    public static void sendFeedback(ServerPlayer player, CombatFeedback kind) {
        PacketDistributor.sendToPlayer(player, new CombatFeedbackPayload(kind));
    }

    /**
     * Tell one player that the parry window opened or closed.
     *
     * <p>Only on the transitions. The client reads this for the sign, not for a progress bar, and
     * a stream of a number nobody plots is a packet per player per tick for the length of a
     * press.</p>
     */
    public static void sendParryState(ServerPlayer player, boolean active, int cooldown) {
        PacketDistributor.sendToPlayer(player, new ParryStatePayload(active, cooldown));
    }

    private static void handleGuardInput(GuardInputPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        GuardHandler.setGuard(player, payload.holding());
    }

    /**
     * One press, one release, one decision point.
     *
     * <p>The press only opens a swing. Nothing is paid and nothing is hit yet, and the charge
     * starts counting on the server's own ticker. The release closes it, pays the cooldown hit or
     * miss, and applies the damage if the id names a target the cone agrees with.</p>
     *
     * <p>Both edges are gated on the same condition the client used, and that gate is the point
     * rather than an afterthought: a client that spams presses against a cooldown it knows is not
     * ready gets nothing, and a release with no press open behind it is dropped rather than
     * turned into a free attack.</p>
     */
    private static void handleSwing(SwingPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        // **La mano del BOTON viene en el paquete**: el turno de los guanteletes arranca de ella.
        // La carga que se abre y el swing que se resuelve tienen que ser los de esa mano, o el
        // release de la izquierda de un par encontraria la carga de la derecha. (^_^)
        com.cortes.combat.core.weapon.Hand hand = payload.hand();
        // El par de guanteletes carga en la main: el boton solo elige el brazo que golpea. (^_^)
        com.cortes.combat.core.weapon.Hand chargeHand =
                com.cortes.combat.hands.Gloves.chargeHand(player, hand);
        if (payload.pressed()) {
            boolean opened = AttackCooldown.beginCharge(player, chargeHand);
            if (!opened) {
                // **Press estacionado en el server.** El press del cliente no fue escuchado: el
                // cooldown del server esta un par de ticks por detras del del cliente (su copia
                // es mas estricta a proposito), asÃ­ que un press legal aca puede llegar "antes
                // de tiempo". Dos ticks: si el gate pasa en ese rango, el buffer abre la carga;
                // si no, muere y el click fue un click temprano de verdad.
                CombatState.setSwingBuffer(player, player.level().getGameTime());
            }
            return;
        }
        if (com.cortes.combat.CombatTrace.on()) org.slf4j.LoggerFactory.getLogger("cortescombat").info(
                "[server] release de " + player.getName().getString()
                        + " objetivo=" + payload.entityId()
                        + " boton=" + hand
                        + " abierto=" + (chargeHand == com.cortes.combat.core.weapon.Hand.OFF
                                ? CombatState.chargeOffhand(player).holding()
                                : CombatState.charge(player).holding())
                        + " ticks=" + (chargeHand == com.cortes.combat.core.weapon.Hand.OFF
                                ? CombatState.chargeOffhand(player).ticks()
                                : CombatState.charge(player).ticks())
                        // **Las dos manos, en la misma linea.** Los reportes de "no pega" y de
                        // "pega con la mano equivocada" no se pueden distinguir sin saber que
                        // perfil resolvio cada mano y si el par/dulo estaba activo: es la mitad
                        // de la evidencia y hasta ahora habia que adivinarla. (o_o)
                        + " main=" + com.cortes.combat.attack.WeaponStats
                                .of(player.getMainHandItem()).profile()
                        + " off=" + com.cortes.combat.attack.WeaponStats
                                .of(player.getOffhandItem()).profile()
                        + " duelo=" + com.cortes.combat.attack.WeaponStats.inDuel(player)
                        + " par=" + com.cortes.combat.hands.Gloves.isPair(player)
                        // **La stance resuelta por el SERVER, con su alcance y su cono.** Sin
                        // esto, "la lanza no llega" y "el cono no pega" se diagnostican a ciegas:
                        // el cliente puede estar en un modo y el server en el otro si el
                        // componente no viajo. (o_o)
                        + " modo=" + com.cortes.combat.platform.ItemStances
                                .modeId(player.getMainHandItem())
                        + " alcance=" + com.cortes.combat.attack.WeaponStats
                                .of(player.getMainHandItem()).reach().distance()
                        + "/" + com.cortes.combat.attack.WeaponStats
                                .of(player.getMainHandItem()).reach().horizontalAngle()
                        + "x" + com.cortes.combat.attack.WeaponStats
                                .of(player.getMainHandItem()).reach().verticalAngle()
                        + " carga=" + com.cortes.combat.attack.WeaponStats
                                .chargeFor(player, com.cortes.combat.attack.AttackCooldown
                                        .heldItem(player)).canCharge());

        // **El brazo que se movio, preguntado antes de gastar el turno.** Con el par de
        // guanteletes el golpe puede ser de la offhand aunque el boton sea el izquierdo: anunciar
        // siempre el kind de la main mueve el brazo equivocado en tercera persona, que es el bug
        // que el duelo ya pago. (^_^)
        com.cortes.combat.core.weapon.Hand strike =
                com.cortes.combat.hands.Gloves.nextHand(player, hand);
        float charged = CombatEngine.resolveSwing(player, payload.entityId(), hand);

        // **And then the strike is told to everybody watching.**
        //
        // This is the moment the wire state cannot carry. The chop is born on the release with the
        // charge it was released at, and a state packet saying "the button came up" does not say
        // what it was worth on the way -- so a remote client given only state plays a swing that
        // is a tap, always.
        //
        // **`NO_SWING` is a distinct answer from zero**, and this is the line that reads it: a
        // release with nothing open is not a strike and must not announce one, while a release
        // that hit nothing is a strike at no charge and does.
        if (charged != CombatEngine.NO_SWING) {
            // **El brazo que golpeo, no el de la main.** Con el par de guanteletes el golpe de la
            // izquierda es `OFFHAND_STRIKE` aunque el boton sea el izquierdo; anunciar siempre el
            // kind de la main mueve el brazo equivocado en tercera persona. (^_^)
            PacketDistributor.sendToPlayersTrackingEntity(player,
                    strike == com.cortes.combat.core.weapon.Hand.OFF
                            ? CombatEventPayload.offhandStrike(player.getId(), charged,
                                    AttackCooldown.intervalFor(player,
                                            com.cortes.combat.core.weapon.Hand.OFF))
                            : CombatEventPayload.strike(player.getId(), charged,
                                    WeaponStats.attackInterval(player)));
        } else {
            PacketDistributor.sendToPlayersTrackingEntity(player,
                    CombatEventPayload.cancel(player.getId()));
        }
    }

    private static void handleCombatState(CombatStatePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.client.player.LocalPlayer player)) {
            return;
        }
        com.cortes.combat.client.ClientCombatState.set(payload.chargeRatio(), payload.cooldownRatio());
        com.cortes.combat.client.ClientCombatState.setSpecialCharge(payload.specialCharge());
        com.cortes.combat.client.ClientCombatState.setGuard(
                payload.guardStamina(),
                payload.guardMax(),
                payload.guardHeld());
        com.cortes.combat.client.GuardInputHandler.acceptServerState(payload.guardHeld());
        com.cortes.combat.client.SwingInputHandler.acceptServerState(
                payload.chargeRatio(), player.getMainHandItem().isEmpty()
                        ? 0
                        : WeaponStats.of(player.getMainHandItem()).charge().fullChargeTicks());
    }

    private static void handleDebugToggle(DebugTogglePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.client.player.LocalPlayer)) {
            return;
        }
        com.cortes.combat.client.ClientDebugFlags.setConeVisible(payload.cone());
        com.cortes.combat.client.ClientDebugFlags.setHudVisible(payload.hud());
        com.cortes.combat.CombatTrace.set(payload.trace());

        if (payload.dump()) {
            com.cortes.combat.client.HudGeometryDump.print();
        }

        if (payload.input()) {
            // Both the chat line and the log, on purpose: the log is what gets pasted into a bug
            // report and the chat line is what gets read first. The report this answers had
            // neither.
            String report = com.cortes.combat.client.InputDiagnostic.report();
            com.cortes.combat.CombatTrace.client(report);
            if (context.player() instanceof net.minecraft.client.player.LocalPlayer local) {
                local.displayClientMessage(
                        net.minecraft.network.chat.Component.literal(report), false);
            }
        }
    }

    /**
     * Send the debug flags to one player. Development helper.
     *
     * <p>All three go in one packet on purpose. The trace is here for the same reason the cone
     * is: a command cannot reach a client-side static, and the flag that is missing is the one
     * nobody reads.</p>
     */
    public static void sendDebugToggle(ServerPlayer player, boolean cone, boolean hud,
                                        boolean trace, boolean dump, boolean input) {
        PacketDistributor.sendToPlayer(player,
                new DebugTogglePayload(cone, hud, trace, dump, input));
    }

    /**
     * Push the HUD values to one player, but only when they moved enough to see. Sending
     * every tick for every player is 20 packets a second for a bar that rarely changes.
     */
    public static void syncTo(ServerPlayer player) {
        WeaponStats stats = WeaponStats.of(player.getMainHandItem());
        // **El ratio de QUIEN este cargando, y no el de la main.** Con una sola carga a la vez
        // (el General: solo un arma carga el golpe a la vez) la barra de siempre dibuja la que
        // esta pasando, sea de la main o de la offhand: por eso no hace falta una segunda
        // barra de carga para el arma del lado izquierdo.
        com.cortes.combat.core.weapon.Hand charging =
                com.cortes.combat.attack.AttackCooldown.chargingHand(player);
        float charge = 0.0F;
        if (charging != null) {
            net.minecraft.world.item.ItemStack chargingStack = charging == com.cortes.combat.core.weapon.Hand.OFF
                    ? player.getOffhandItem()
                    : player.getMainHandItem();
            // **La carga de quien golpea, y en un duelo no hay carga.** La misma puerta que el
            // dano (`WeaponStats#chargeFor`): la barra no puede decir que carga un golpe que va a
            // pegar plano. (^_^)
            charge = com.cortes.combat.attack.AttackCooldown.chargeRatio(player,
                    com.cortes.combat.attack.WeaponStats.chargeFor(player, chargingStack),
                    charging);
        }
        float cooldown = CombatState.cooldown(player)
                .ratio(AttackCooldown.intervalFor(player));
        com.cortes.combat.state.GuardState guard =
                CombatState.guard(player);
        int stamina = guard.stamina();
        int max = guard.max();
        boolean held = guard.isActive();

        SyncState last = CombatState.lastSynced(player);
        // **La carga del boton derecho sale de la MISMA funcion que la de la pose**, y no de una
        // cuenta escrita aca: dos copias de "ticks sobre el tope" es lo que este proyecto ya pago
        // con una barra que iba por una funcion distinta que el dano.
        float specialCharge =
                com.cortes.combat.net.PlayerStateSync.specialChargeRatio(player);
        if (!last.isDirty(charge, cooldown, stamina, max, held, specialCharge, SYNC_EPSILON)) {
            // **El estado de la offhand va en su propio mensaje y con su propia pregunta.**
            // El de la main ya se mando (o no tenia que mandarse); el de la offhand se manda
            // solo si se movio, y en un mensaje aparte: mezclarlo en la pregunta del de la main
            // mandaria el paquete de la main cada vez que la segunda arma recarga.
            float offhandCooldown = offhandCooldownRatio(player);
            if (last.isOffhandDirty(offhandCooldown, SYNC_EPSILON)) {
                CombatState.setLastSynced(player, last.withOffhandCooldown(offhandCooldown));
                PacketDistributor.sendToPlayer(player, new OffhandStatePayload(offhandCooldown));
            }
            return;
        }
        CombatState.setLastSynced(player,
                new SyncState(charge, cooldown, stamina, max, held, specialCharge,
                        last.lastOffhandCooldown()));
        PacketDistributor.sendToPlayer(player,
                new CombatStatePayload(charge, cooldown, stamina, max, held, specialCharge));
    }

    /**
     * How ready the off hand's weapon is, for the small bar under the crosshair.
     *
     * <p><b>Uno si no hay nada que medir.</b> Sin un arma en la offhand no hay nada que
     * recargar, y la barra no se dibuja: el numero es el de "listo" y el widget no aparece.</p>
     */
    private static float offhandCooldownRatio(ServerPlayer player) {
        com.cortes.combat.core.weapon.WeaponProfile offProfile =
                com.cortes.combat.attack.WeaponStats.of(player.getOffhandItem()).profile();
        if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {
            return 1.0F;
        }
        int interval = com.cortes.combat.attack.AttackCooldown.intervalFor(player,
                com.cortes.combat.core.weapon.Hand.OFF);
        return CombatState.cooldownOffhand(player).ratio(interval);
    }

}
