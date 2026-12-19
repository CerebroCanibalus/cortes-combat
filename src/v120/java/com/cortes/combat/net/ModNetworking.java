package com.cortes.combat.net;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.anim.EntityAnimationPayload;
import com.cortes.combat.attack.AttackCooldown;
import com.cortes.combat.attack.CombatEngine;
import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.CombatFeedback;
import com.cortes.combat.guard.GuardHandler;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.state.SyncState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The 1.20.1 twin of the network registry: one {@code SimpleChannel} instead of payload
 * registrations, same 14 messages, same handlers, same send helpers.
 *
 * <p><b>Registration rides the mod bus through the shared constructor call.</b> The shared
 * {@code CortesCombat} constructor calls {@code modEventBus.addListener(ModNetworking::register)}
 * on both legs; here that method takes the 1.20.1 setup event instead of the 1.21.1 payload
 * event, and each leg resolves the same call site to its own loader. No shared line knows
 * which version it compiled against, and there is exactly one registration path (no
 * self-registration here) so a message can never be registered twice. (⌒‿⌒)</p>
 *
 * <p>Every handler ends with {@code setPacketHandled(true)} and runs game logic inside
 * {@code enqueueWork}: a 1.20.1 channel handler runs on the network thread, and the camera-shake
 * lesson (touching client state from the wrong thread makes the effect silently vanish) applies
 * to the server thread the same way.</p>
 */
public final class ModNetworking {

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceIds.rl("main"), () -> "1", s -> true, s -> true);

    /** Only send when a value actually moved enough to be visible. */
    private static final float SYNC_EPSILON = 0.01F;

    private ModNetworking() {
    }

    @SubscribeEvent
    public static void register(FMLCommonSetupEvent event) {
        registerMessages();
    }

    static void registerMessages() {
        int id = 0;
        CHANNEL.messageBuilder(SwingPayload.class, id++).encoder(SwingPayload::encode)
                .decoder(SwingPayload::decode).consumerMainThread(ModNetworking::handleSwing).add();
        CHANNEL.messageBuilder(GuardInputPayload.class, id++).encoder(GuardInputPayload::encode)
                .decoder(GuardInputPayload::decode).consumerMainThread(ModNetworking::handleGuardInput).add();
        CHANNEL.messageBuilder(SpecialPayload.class, id++).encoder(SpecialPayload::encode)
                .decoder(SpecialPayload::decode).consumerMainThread(ModNetworking::handleSpecial).add();
        CHANNEL.messageBuilder(SpecialHeldPayload.class, id++).encoder(SpecialHeldPayload::encode)
                .decoder(SpecialHeldPayload::decode).consumerMainThread(ModNetworking::handleSpecialHeld).add();
        CHANNEL.messageBuilder(CombatStatePayload.class, id++).encoder(CombatStatePayload::encode)
                .decoder(CombatStatePayload::decode).consumerMainThread(ModNetworking::handleCombatState).add();
        CHANNEL.messageBuilder(DebugTogglePayload.class, id++).encoder(DebugTogglePayload::encode)
                .decoder(DebugTogglePayload::decode).consumerMainThread(ModNetworking::handleDebugToggle).add();
        CHANNEL.messageBuilder(CombatFeedbackPayload.class, id++).encoder(CombatFeedbackPayload::encode)
                .decoder(CombatFeedbackPayload::decode).consumerMainThread(ModNetworking::handleCombatFeedback).add();
        CHANNEL.messageBuilder(ParryStatePayload.class, id++).encoder(ParryStatePayload::encode)
                .decoder(ParryStatePayload::decode).consumerMainThread(ModNetworking::handleParryState).add();
        CHANNEL.messageBuilder(ArcabuzFusePayload.class, id++).encoder(ArcabuzFusePayload::encode)
                .decoder(ArcabuzFusePayload::decode).consumerMainThread(ModNetworking::handleArcabuzFuse).add();
        CHANNEL.messageBuilder(CameraShakePayload.class, id++).encoder(CameraShakePayload::encode)
                .decoder(CameraShakePayload::decode).consumerMainThread(ModNetworking::handleCameraShake).add();
        CHANNEL.messageBuilder(PlayerCombatStatePayload.class, id++).encoder(PlayerCombatStatePayload::encode)
                .decoder(PlayerCombatStatePayload::decode).consumerMainThread(ModNetworking::handlePlayerCombatState).add();
        CHANNEL.messageBuilder(CombatEventPayload.class, id++).encoder(CombatEventPayload::encode)
                .decoder(CombatEventPayload::decode).consumerMainThread(ModNetworking::handleCombatEvent).add();
        CHANNEL.messageBuilder(ArcabuzShotPayload.class, id++).encoder(ArcabuzShotPayload::encode)
                .decoder(ArcabuzShotPayload::decode).consumerMainThread(ModNetworking::handleArcabuzShot).add();
        CHANNEL.messageBuilder(DelayedSoundPayload.class, id++).encoder(DelayedSoundPayload::encode)
                .decoder(DelayedSoundPayload::decode).consumerMainThread(ModNetworking::handleDelayedSound).add();
        // **La config del server, para que el cliente no lea la suya.** Al final de la lista: un
        // id desconocido en un canal de Forge se loguea y se tira (verificado en el fuente de
        // 47.4.28, IndexedMessageCodec#consume), asi que un cliente con un jar anterior no se
        // desconecta -- simplemente no recibe el mensaje y sigue con su copia local.
        CHANNEL.messageBuilder(ServerSettingsPayload.class, id++)
                .encoder(ServerSettingsPayload::encode).decoder(ServerSettingsPayload::decode)
                .consumerMainThread(ModNetworking::handleServerSettings).add();
        // **El balance de un item, el que el server resolvio.**
        //
        // <p>El pedido va del cliente al server y la respuesta del server al cliente. Los dos
        // al FINAL de la lista: en un canal de Forge un id desconocido se loguea y se tira
        // (verificado en el fuente de 47.4.28), asi que un cliente con un jar anterior no se
        // desconecta -- simplemente no recibe el mensaje y sigue con su copia local.
        CHANNEL.messageBuilder(BalanceRequestPayload.class, id++)
                .encoder(BalanceRequestPayload::encode).decoder(BalanceRequestPayload::decode)
                .consumerMainThread(ModNetworking::handleBalanceRequest).add();
        CHANNEL.messageBuilder(BalancePayload.class, id++)
                .encoder(BalancePayload::encode).decoder(BalancePayload::decode)
                .consumerMainThread(ModNetworking::handleBalance).add();
        // **El swing de la OFFHAND: el duelo.** Al FINAL de la lista: los ids se asignan por
        // posicion, asi que uno nuevo al final no mueve los de atras, y un id desconocido en un
        // canal de Forge se loguea y se tira (verificado en el fuente de 47.4.28).
        CHANNEL.messageBuilder(OffhandSwingPayload.class, id++)
                .encoder(OffhandSwingPayload::encode).decoder(OffhandSwingPayload::decode)
                .consumerMainThread(ModNetworking::handleOffhandSwing).add();
        // **El estado de la offhand para la barrita chica del HUD.** Al final de la lista, como
        // todos los mensajes nuevos: los ids se asignan por posicion.
        CHANNEL.messageBuilder(OffhandStatePayload.class, id++)
                .encoder(OffhandStatePayload::encode).decoder(OffhandStatePayload::decode)
                .consumerMainThread(ModNetworking::handleOffhandState).add();
        // **El estado de la offhand de OTRO jugador: el duelo en tercera persona.** Al final
        // de la lista, como todos los mensajes nuevos: los ids se asignan por posicion, asi que
        // uno nuevo al final no mueve los de atras, y un id desconocido en un canal de Forge se
        // loguea y se tira (verificado en el fuente de 47.4.28), asi que un cliente con un jar
        // anterior no se desconecta.
        CHANNEL.messageBuilder(OffhandCombatStatePayload.class, id++)
                .encoder(OffhandCombatStatePayload::encode)
                .decoder(OffhandCombatStatePayload::decode)
                .consumerMainThread(ModNetworking::handleOffhandCombatState).add();
        // **El golpe sonico del par del Guardian: los dos mensajes, al final.** Los ids se asignan
        // por posicion, asi que uno nuevo al final no mueve los de atras, y un id desconocido en un
        // canal de Forge se loguea y se tira (verificado en el fuente de 47.4.28). (o_o)
        CHANNEL.messageBuilder(WardenSonicPayload.class, id++)
                .encoder(WardenSonicPayload::encode).decoder(WardenSonicPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenSonic).add();
        CHANNEL.messageBuilder(WardenSonicStatePayload.class, id++)
                .encoder(WardenSonicStatePayload::encode)
                .decoder(WardenSonicStatePayload::decode)
                .consumerMainThread(ModNetworking::handleWardenSonicState).add();
        // El aviso de ataque del Warden, tambien al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(WardenTellPayload.class, id++)
                .encoder(WardenTellPayload::encode)
                .decoder(WardenTellPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenTell).add();
        // El tinte de los infestados, ultimo: un id por criatura. (o_o)
        CHANNEL.messageBuilder(WardenInfestPayload.class, id++)
                .encoder(WardenInfestPayload::encode)
                .decoder(WardenInfestPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenInfest).add();
        // La musica del Warden, al final por la regla de los ids por posicion. (o_o)
        CHANNEL.messageBuilder(WardenMusicPayload.class, id++)
                .encoder(WardenMusicPayload::encode)
                .decoder(WardenMusicPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenMusic).add();
        // El control mental, el ultimo de todos: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(WardenMindPayload.class, id++)
                .encoder(WardenMindPayload::encode)
                .decoder(WardenMindPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenMind).add();
        // La salida de la tierra de un infestado, despues del control mental. (o_o)
        CHANNEL.messageBuilder(WardenEmergePayload.class, id++)
                .encoder(WardenEmergePayload::encode)
                .decoder(WardenEmergePayload::decode)
                .consumerMainThread(ModNetworking::handleWardenEmerge).add();
        // Las animaciones por entidad, al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(EntityAnimationPayload.class, id++)
                .encoder(EntityAnimationPayload::encode)
                .decoder(EntityAnimationPayload::decode)
                .consumerMainThread(ModNetworking::handleEntityAnimation).add();
        // El aggro de la fase 1, despues de las animaciones: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(WardenAggroPayload.class, id++)
                .encoder(WardenAggroPayload::encode)
                .decoder(WardenAggroPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenAggro).add();
        // El cambio de stance, al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(StanceTogglePayload.class, id++)
                .encoder(StanceTogglePayload::encode).decoder(StanceTogglePayload::decode)
                .consumerMainThread(ModNetworking::handleStanceToggle).add();
        // El trazo del haz del Colimador, al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(ColimadorBeamPayload.class, id++)
                .encoder(ColimadorBeamPayload::encode).decoder(ColimadorBeamPayload::decode)
                .consumerMainThread(ModNetworking::handleColimadorBeam).add();
        // Y el gatillo del boton izquierdo, el ultimo de todos. (o_o)
        CHANNEL.messageBuilder(ColimadorTriggerPayload.class, id++)
                .encoder(ColimadorTriggerPayload::encode).decoder(ColimadorTriggerPayload::decode)
                .consumerMainThread(ModNetworking::handleColimadorTrigger).add();
        // El espejo del Desfase Astral, el ultimo de todos: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(DesfaseSyncPayload.class, id++)
                .encoder(DesfaseSyncPayload::encode).decoder(DesfaseSyncPayload::decode)
                .consumerMainThread(ModNetworking::handleDesfaseSync).add();
        // El debug visual del Warden, al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(WardenDebugPayload.class, id++)
                .encoder(WardenDebugPayload::encode).decoder(WardenDebugPayload::decode)
                .consumerMainThread(ModNetworking::handleWardenDebug).add();
        // La config de comida para tooltip y HUD, al final: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(MealSettingsPayload.class, id++)
                .encoder(MealSettingsPayload::encode).decoder(MealSettingsPayload::decode)
                .consumerMainThread(ModNetworking::handleMealSettings).add();
        // La digestion del jugador para el HUD, despues de la config de comida. (o_o)
        CHANNEL.messageBuilder(MealStatePayload.class, id++)
                .encoder(MealStatePayload::encode).decoder(MealStatePayload::decode)
                .consumerMainThread(ModNetworking::handleMealState).add();
        // El movimiento propio del jugador para el Warden, la ultima: los ids van por posicion. (o_o)
        CHANNEL.messageBuilder(WardenMovePayload.class, id++)
                .encoder(WardenMovePayload::encode).decoder(WardenMovePayload::decode)
                .consumerMainThread(ModNetworking::handleWardenMove).add();
    }

    /** El movimiento propio del jugador: un booleano de borde. (o_o) */
    private static void handleWardenMove(WardenMovePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                com.cortes.combat.warden.WardenMoveInput.setMoving(player, payload.moving());
            }
        });
        context.setPacketHandled(true);
    }

    /** La config de comida: la puerta del cliente la guarda para tooltip y HUD. (o_o) */
    private static void handleMealSettings(MealSettingsPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.SyncedSettings.acceptMeal(
                payload.survivalRework(), payload.satietyTicksPerNutrition()));
        context.setPacketHandled(true);
    }

    /** La digestion: el cliente guarda los dos numeros y el HUD dibuja. (o_o) */
    private static void handleMealState(MealStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.ClientMealState.accept(payload));
        context.setPacketHandled(true);
    }

    /** El debug visual del Warden: el cliente guarda la foto y el renderer dibuja lineas. (o_o) */
    private static void handleWardenDebug(WardenDebugPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenDebugClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** El espejo del Desfase: el cliente lo guarda por id para el aura y las replicas. (o_o) */
    private static void handleDesfaseSync(DesfaseSyncPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.ClientDesfase.accept(
                payload.entityId(), payload.amplifier(), payload.durationTicks()));
        context.setPacketHandled(true);
    }

    /** El trazo del Colimador: el cliente lo guarda por id y el renderer lo dibuja. (o_o) */
    private static void handleColimadorBeam(ColimadorBeamPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.ColimadorBeamClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** El gatillo del Colimador: el servidor reconcilia el borde del boton izquierdo. (o_o) */
    private static void handleColimadorTrigger(ColimadorTriggerPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                com.cortes.combat.special.Colimador.setHeld(player, payload.held());
            }
        });
        context.setPacketHandled(true);
    }

    /** El aggro de la fase 1: el cliente lo guarda por id y el latido lo lee. (o_o) */
    private static void handleWardenAggro(WardenAggroPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenHeartbeatClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** El cambio de stance de un arma con modos: el server escribe el componente. (o_o) */
    private static void handleStanceToggle(StanceTogglePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                com.cortes.combat.stance.StanceHandler.toggle(player, payload.stack());
            }
        });
        context.setPacketHandled(true);
    }

    /** La animacion por entidad: el cliente guarda el clip y el reloj. (o_o) */
    private static void handleEntityAnimation(EntityAnimationPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.anim.EntityAnimationClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** La salida de la tierra: el cliente guarda el id y el reloj. (o_o) */
    private static void handleWardenEmerge(WardenEmergePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.ClientEmerging.accept(payload));
        context.setPacketHandled(true);
    }

    /** El control mental: el cliente guarda el Warden y el reloj. (o_o) */
    private static void handleWardenMind(WardenMindPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenMindClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** La musica del Warden: el cliente guarda el estado por id y elige la pista. (o_o) */
    private static void handleWardenMusic(WardenMusicPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenMusicClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** El aviso de ataque: el cliente lo temporiza y dibuja el pulso del pecho. (o_o) */
    private static void handleWardenTell(WardenTellPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenTellClient.accept(payload));
        context.setPacketHandled(true);
    }

    /** El tinte de los infestados: el cliente guarda el id y el renderer lo consulta. (o_o) */
    private static void handleWardenInfest(WardenInfestPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            // **Id negativo = curo**: misma forma del payload que el gemelo de 1.21.1. (o_o)
            if (payload.entityId() < 0) {
                com.cortes.combat.client.ClientInfested.unmark(-payload.entityId());
            } else {
                com.cortes.combat.client.ClientInfested.mark(payload.entityId());
            }
            if (com.cortes.combat.config.ClientConfig.DEBUG.get()) {
                com.cortes.combat.CortesCombat.LOGGER.info(
                        "[warden] tinte en el cliente: id {}", payload.entityId());
            }
        });
        context.setPacketHandled(true);
    }

    /** Los dos botones del par del Guardian: el server reconcilia el borde. */
    private static void handleWardenSonic(WardenSonicPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                com.cortes.combat.special.WardenSonicHandler.setBothHeld(
                        context.getSender(), payload.bothHeld());
            }
        });
        context.setPacketHandled(true);
    }

    /** El estado del golpe sonico de un jugador: la pose y el haz. */
    private static void handleWardenSonicState(WardenSonicStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.WardenSonicClient.accept(
                payload.entityId(), payload.phase(), payload.ticks()));
        context.setPacketHandled(true);
    }

    /** El estado de la offhand de otro jugador: el duelo, en tercera persona. */
    private static void handleOffhandCombatState(OffhandCombatStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return;
            }
            OffhandCombatState state = payload.state();
            net.minecraft.world.entity.Entity found = mc.level.getEntity(state.entityId());
            if (found instanceof net.minecraft.client.player.AbstractClientPlayer player) {
                com.cortes.combat.client.RemotePoseStates.acceptOffhand(state, player);
            } else {
                com.cortes.combat.client.RemotePoseStates.forget(state.entityId());
            }
        });
        context.setPacketHandled(true);
    }

    /** El estado de la offhand: la barrita chica del HUD. */
    private static void handleOffhandState(OffhandStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() ->
                com.cortes.combat.client.ClientCombatState.setOffhandCooldown(
                        payload.cooldownRatio()));
        context.setPacketHandled(true);
    }

    /**
     * El swing de la offhand: lo resuelve la mano que golpeo.
     *
     * <p><b>El server decide si la offhand puede atacar.</b> Un bloque, una antorcha o un escudo
     * ahi no atacan nunca, y la regla es del server porque es el server el que cobra el dano.
     * El cuerpo es el mismo del swing de la main, con la mano cambiada.</p>
     */
    private static void handleOffhandSwing(OffhandSwingPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            com.cortes.combat.core.weapon.WeaponProfile offProfile =
                    WeaponStats.of(player.getOffhandItem()).profile();
            if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {
                return;
            }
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
                CombatPackets.sendToPlayersTrackingEntity(player,
                        CombatEventPayload.offhandStrike(player.getId(), charged,
                                AttackCooldown.intervalFor(player,
                                        com.cortes.combat.core.weapon.Hand.OFF)));
            }
        });
        context.setPacketHandled(true);
    }

    /**
     * El cliente pregunta que hace un item, y el server responde con lo que resolvio.
     *
     * <p><b>La respuesta solo se da para lo que el jugador puede ver</b> (en las manos o en el
     * inventario): sin esa comprobacion, el mensaje seria una forma de preguntar por todo el
     * registro, de a un item por vez.</p>
     */
    private static void handleBalanceRequest(BalanceRequestPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        try {
            // `getSender()` ya es un ServerPlayer en 1.20.1: el patron con instanceof del mismo
            // tipo no compila en javac 17 (el mismo tipo no se puede volver a narrower).
            net.minecraft.server.level.ServerPlayer sp = context.getSender();
            if (sp != null) {
                BalanceSync sync = BalanceAnswers.of(sp, payload.itemId());
                if (sync != null) {
                    com.cortes.combat.platform.CombatPackets.sendToPlayer(sp,
                            new BalancePayload(sync));
                }
            }
        } finally {
            context.setPacketHandled(true);
        }
    }

    /** La respuesta del server: el cliente ya sabe como pelea ese item. */
    private static void handleBalance(BalancePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.net.SyncedBalance.accept(payload.balance()));
        context.setPacketHandled(true);
    }

    /**
     * El server mando su config: la puerta del cliente pasa a responder con esto.
     *
     * <p>Dentro de {@code enqueueWork}, como el resto de los handlers: este corre en el hilo de
     * la red y lo que escribe es estado que leen el render y el input.</p>
     */
    private static void handleServerSettings(ServerSettingsPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.SyncedSettings.accept(
                payload.settings()));
        context.setPacketHandled(true);
    }

    private static void handleSwing(SwingPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            com.cortes.combat.core.weapon.Hand hand = payload.hand();
            com.cortes.combat.core.weapon.Hand chargeHand =
                    com.cortes.combat.hands.Gloves.chargeHand(player, hand);
            if (payload.pressed()) {
                boolean opened = AttackCooldown.beginCharge(player, chargeHand);
                if (!opened) {
                    // Press estacionado: mismo arreglo que la pata 1.21.1 (ver el comentario
                    // alla). El cooldown de aca esta un par de ticks por detras del del cliente;
                    // si el gate pasa dentro de la ventana, el tick de abajo abre la carga.
                    CombatState.setSwingBuffer(player, player.level().getGameTime());
                }
                return;
            }
            com.cortes.combat.core.weapon.Hand strike =
                    com.cortes.combat.hands.Gloves.nextHand(player, hand);
            float charged = CombatEngine.resolveSwing(player, payload.entityId(), hand);
            if (charged != CombatEngine.NO_SWING) {
                CombatPackets.sendToPlayersTrackingEntity(player,
                        strike == com.cortes.combat.core.weapon.Hand.OFF
                                ? CombatEventPayload.offhandStrike(player.getId(), charged,
                                        AttackCooldown.intervalFor(player,
                                                com.cortes.combat.core.weapon.Hand.OFF))
                                : CombatEventPayload.strike(player.getId(), charged,
                                        AttackCooldown.intervalFor(player, hand)));
            } else {
                CombatPackets.sendToPlayersTrackingEntity(player,
                        CombatEventPayload.cancel(player.getId()));
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleGuardInput(GuardInputPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                GuardHandler.setGuard(player, payload.holding());
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleSpecial(SpecialPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                com.cortes.combat.special.SpecialHandler.resolve(player, payload.stack());
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleSpecialHeld(SpecialHeldPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                com.cortes.combat.special.Arcabuz.setHeld(player, payload.held());
                com.cortes.combat.special.SpecialCharges.setHeld(player, payload.held());
                // El Colimador dispara con el boton izquierdo: su paquete es `ColimadorTriggerPayload`. (o_o)
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleCombatState(CombatStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        // Client-bound and main-thread already; the LocalPlayer gate keeps dedicated servers out.
        net.minecraft.client.player.LocalPlayer player =
                net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        com.cortes.combat.client.ClientCombatState.set(payload.chargeRatio(), payload.cooldownRatio());
        com.cortes.combat.client.ClientCombatState.setSpecialCharge(payload.specialCharge());
        com.cortes.combat.client.ClientCombatState.setGuard(
                payload.guardStamina(), payload.guardMax(), payload.guardHeld());
        com.cortes.combat.client.GuardInputHandler.acceptServerState(payload.guardHeld());
        com.cortes.combat.client.SwingInputHandler.acceptServerState(
                payload.chargeRatio(), player.getMainHandItem().isEmpty()
                        ? 0
                        : WeaponStats.of(player.getMainHandItem()).charge().fullChargeTicks());
    }

    private static void handleParryState(ParryStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        com.cortes.combat.client.ClientCombatState.setParry(payload.active(), payload.cooldown());
    }

    private static void handlePlayerCombatState(PlayerCombatStatePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraft.client.player.LocalPlayer local =
                net.minecraft.client.Minecraft.getInstance().player;
        if (local == null) {
            return;
        }
        PlayerCombatState state = payload.state();
        net.minecraft.world.entity.Entity found = local.level().getEntity(state.entityId());
        if (!(found instanceof net.minecraft.client.player.AbstractClientPlayer player)) {
            com.cortes.combat.client.RemotePoseStates.forget(state.entityId());
            return;
        }
        com.cortes.combat.client.RemotePoseStates.accept(state, player);
    }

    private static void handleCombatEvent(CombatEventPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        if (net.minecraft.client.Minecraft.getInstance().player == null) {
            return;
        }
        int id = payload.entityId();
        switch (payload.kind()) {
            case STRIKE:
                com.cortes.combat.client.RemotePoseStates.strike(
                        id, payload.charge(), payload.durationTicks());
                break;
            case SWEEP:
                com.cortes.combat.client.RemotePoseStates.sweep(id);
                break;
            case CANCEL:
                com.cortes.combat.client.RemotePoseStates.cancel(id);
                break;
            // **El golpe de la offhand: el reloj de la IZQUIERDA, no el de la main.**
            case OFFHAND_STRIKE:
                com.cortes.combat.client.RemotePoseStates.offhandStrike(
                        id, payload.charge(), payload.durationTicks());
                break;
        }
    }

    private static void handleArcabuzFuse(ArcabuzFusePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> com.cortes.combat.client.ArcabuzFuseState.accept(
                payload.lit(), payload.fuseTicks(), payload.loaded(), payload.reloadTicks()));
        context.setPacketHandled(true);
    }

    private static void handleCameraShake(CameraShakePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        // enqueueWork, same as the 1.21.1 twin: this handler runs on the network thread and
        // CameraShake touches client state the render thread owns.
        ctx.get().enqueueWork(() -> com.cortes.combat.client.CameraShake.accept(payload));
        ctx.get().setPacketHandled(true);
    }

    private static void handleArcabuzShot(ArcabuzShotPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraftforge.network.NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            if (net.minecraft.client.Minecraft.getInstance().player != null) {
                com.cortes.combat.client.ClientArcabuzShot.arm(payload.targets());
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleDelayedSound(DelayedSoundPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        net.minecraft.client.player.LocalPlayer local =
                net.minecraft.client.Minecraft.getInstance().player;
        if (local != null) {
            com.cortes.combat.client.DelayedSounds.queue(
                    payload.sound(),
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1.0F, payload.pitch(), payload.delayTicks());
        }
    }

    private static void handleCombatFeedback(CombatFeedbackPayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        com.cortes.combat.client.CrosshairFeedback.onEvent(payload.kind());
    }

    private static void handleDebugToggle(DebugTogglePayload payload,
            java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        if (net.minecraft.client.Minecraft.getInstance().player == null) {
            return;
        }
        com.cortes.combat.client.ClientDebugFlags.setConeVisible(payload.cone());
        com.cortes.combat.client.ClientDebugFlags.setHudVisible(payload.hud());
        com.cortes.combat.CombatTrace.set(payload.trace());
        if (payload.dump()) {
            com.cortes.combat.client.HudGeometryDump.print();
        }
        if (payload.input()) {
            String report = com.cortes.combat.client.InputDiagnostic.report();
            com.cortes.combat.CombatTrace.client(report);
            net.minecraft.client.player.LocalPlayer local =
                    net.minecraft.client.Minecraft.getInstance().player;
            if (local != null) {
                local.displayClientMessage(
                        net.minecraft.network.chat.Component.literal(report), false);
            }
        }
    }

    public static void sendArcabuzFuse(ServerPlayer player, boolean lit, int fuseTicks,
            boolean loaded, int reloadTicks) {
        CombatPackets.sendToPlayer(player,
                new ArcabuzFusePayload(lit, fuseTicks, loaded, reloadTicks));
    }

    public static void sendDelayedSound(ServerPlayer to, String sound, float pitch,
            int delayTicks) {
        CombatPackets.sendToPlayer(to, new DelayedSoundPayload(sound, pitch, delayTicks));
    }

    public static void sendFeedback(ServerPlayer player, CombatFeedback kind) {
        CombatPackets.sendToPlayer(player, new CombatFeedbackPayload(kind));
    }

    public static void sendParryState(ServerPlayer player, boolean active, int cooldown) {
        CombatPackets.sendToPlayer(player, new ParryStatePayload(active, cooldown));
    }

    public static void sendDebugToggle(ServerPlayer player, boolean cone, boolean hud,
            boolean trace, boolean dump, boolean input) {
        CombatPackets.sendToPlayer(player, new DebugTogglePayload(cone, hud, trace, dump, input));
    }

    public static void syncTo(ServerPlayer player) {
        WeaponStats stats = WeaponStats.of(player.getMainHandItem());
        // **El ratio de QUIEN este cargando**, y no el de la main: con una sola carga a la vez
        // la barra de siempre dibuja la que esta pasando, sea de la main o de la offhand.
        com.cortes.combat.core.weapon.Hand charging =
                AttackCooldown.chargingHand(player);
        float charge = 0.0F;
        if (charging != null) {
            WeaponStats chargingStats = charging == com.cortes.combat.core.weapon.Hand.OFF
                    ? WeaponStats.of(player.getOffhandItem())
                    : stats;
            charge = AttackCooldown.chargeRatio(player, chargingStats.charge(), charging);
        }
        float cooldown = CombatState.cooldown(player)
                .ratio(AttackCooldown.intervalFor(player));
        com.cortes.combat.state.GuardState guard = CombatState.guard(player);
        int stamina = guard.stamina();
        int max = guard.max();
        boolean held = guard.isActive();

        SyncState last = CombatState.lastSynced(player);
        float specialCharge =
                com.cortes.combat.net.PlayerStateSync.specialChargeRatio(player);
        // **La condicion invertida del port, y por eso el cooldown "no se mueve".** En 1.21.1 el
        // patron es: si NO dirty -> no mandar nada; si dirty -> setLastSynced + mandar. Aqui quedo
        // al reves: si dirty -> return (nunca manda cuando el estado cambia) y si NO dirty -> manda
        // SIEMPRE el mismo valor congelado. El cliente recibe la barra igual al estado del ultimo
        // world save: cooldown a 100%, carga que nunca aparece y special_charge en cero (sin
        // cooldown) -- los tres sintomas del playtest, un signo de diferencia. (^o^)
        if (!last.isDirty(charge, cooldown, stamina, max, held, specialCharge, SYNC_EPSILON)) {
            // **El estado de la offhand va en su propio mensaje y con su propia pregunta.**
            float offhandCooldown = offhandCooldownRatio(player);
            if (last.isOffhandDirty(offhandCooldown, SYNC_EPSILON)) {
                CombatState.setLastSynced(player, last.withOffhandCooldown(offhandCooldown));
                CombatPackets.sendToPlayer(player, new OffhandStatePayload(offhandCooldown));
            }
            return;
        }
        CombatState.setLastSynced(player,
                new SyncState(charge, cooldown, stamina, max, held, specialCharge,
                        last.lastOffhandCooldown()));
        CombatPackets.sendToPlayer(player,
                new CombatStatePayload(charge, cooldown, stamina, max, held, specialCharge));
    }

    /**
     * How ready the off hand's weapon is, for the small bar under the crosshair.
     *
     * <p><b>Uno si no hay nada que medir.</b> Sin un arma en la offhand no hay nada que
     * recargar, y la barra no se dibuja.</p>
     */
    private static float offhandCooldownRatio(ServerPlayer player) {
        com.cortes.combat.core.weapon.WeaponProfile offProfile =
                WeaponStats.of(player.getOffhandItem()).profile();
        if (!com.cortes.combat.core.weapon.HandRules.offhandIsWeapon(offProfile)) {
            return 1.0F;
        }
        int interval = AttackCooldown.intervalFor(player,
                com.cortes.combat.core.weapon.Hand.OFF);
        return CombatState.cooldownOffhand(player).ratio(interval);
    }
}
