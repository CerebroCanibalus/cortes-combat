package com.cortes.combat.attack;

import com.cortes.combat.platform.CombatState;

import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.guard.GuardHandler;
import com.cortes.combat.guard.GuardRules;
import com.cortes.combat.guard.GuardStats;
import com.cortes.combat.net.ModNetworking;
import com.cortes.combat.net.PlayerStateSync;
import com.cortes.combat.net.ServerSettingsPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.state.ChargeState;
import com.cortes.combat.state.CooldownState;
import com.cortes.combat.state.GuardState;
import com.cortes.combat.state.ParryState;
import com.cortes.combat.state.StreakState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The 1.20.1 wiring of the per-tick combat state. Same order, older tick.
 *
 * <p>One handler instead of five, and the ordering between the five is the same rule as the
 * shared twin: a cooldown that runs out this tick lets you attack this tick. The ride is
 * {@code TickEvent.PlayerTickEvent} gated to {@code END} -- 1.20.1 has no {@code Post}
 * subclass -- and everything below the gate is identical, including the load-bearing
 * position of {@code PlayerStateSync} after every other tick. (⌒‿⌒)</p>
 */
public final class CombatTicker {

    private CombatTicker() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        tickCooldown(player);
        tickSwingBuffer(player);
        tickCharge(player);
        tickGuard(player);
        tickStreak(player);
        tickGloveCombo(player);
        // El coste de cambiar de postura, por la misma razon que en la pata 1.21.1: la lentitud
        // se retira cuando la ventana cierra o el jugador queda lento para siempre. (o_o)
        com.cortes.combat.stance.StanceSwitch.tick(player);
        // **Y el golpe sonico del par del Guardian.** Carga, haz y castigo en el mismo reloj que
        // todo lo demas: es estado del jugador, y el servidor es el unico que lo cobra. (o_o)
        com.cortes.combat.special.WardenSonicHandler.tick(player);
        // **Y el chorro del Colimador**, que es el mismo tipo de cosa: un boton sostenido que el
        // servidor convierte en dano por tick. (o_o)
        com.cortes.combat.special.Colimador.tick(player);
        tickParry(player);
        com.cortes.combat.special.Lunge.tick(player);
        com.cortes.combat.special.Arcabuz.tick(player);
        com.cortes.combat.special.SpecialCharges.tick(player);
        // **Y las manos: un arma de dos manos se lleva las dos.** La red de seguridad: hay
        // caminos que no pasan por el slot de la offhand ni por el swap (elegir en la hotbar
        // un arma de dos manos con un escudo en la offhand), y el juego no los va a impedir
        // por si solo.
        com.cortes.combat.hands.Hands.enforce(player);
        // **Y las manos: un arma de dos manos se lleva las dos.** La red de seguridad: hay
        // caminos que no pasan por el slot de la offhand ni por el swap (elegir en la hotbar
        // un arma de dos manos con un escudo en la offhand), y el juego no los va a impedir
        // por si solo.
        ModNetworking.syncTo(player);
        PlayerStateSync.sync(player);
    }

    /**
     * <b>Lo que antes vivia aca, y por que no puede volver.</b>
     *
     * <p>Hubo un {@code onStopTracking(PlayerEvent.StopTracking)} que comparaba contra
     * {@code LocalPlayer}, que es una clase de cliente, y esta clase la corre el <b>server</b>.
     * En 1.20.1 la clase no esta en el jar del server, asi que la linea tiraba
     * {@code NoClassDefFoundError}. El evento solo lo dispara {@code ServerEntity.removePairing}
     * (verificado en el parche de Forge 47.4.28), o sea el servidor, y nunca el cliente.</p>
     *
     * <p>La limpieza vive ahora en el cliente, en {@code client/RemotePoseCleanup}, con
     * {@code EntityLeaveLevelEvent}. Ver el gemelo compartido para la historia completa.</p>
     */

    /**
     * A session starts with nothing open: charge, cooldown, guard, lunge and arcabuz all
     * cleared. See the shared twin for why each line is there rather than implied.
     */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AttackCooldown.endCharge(player);
            AttackCooldown.resetCooldown(player);
            // **Y la offhand**, que tiene sus propios dos estados desde el duelo. Una sesion que
            // abre con la izquierda a medio enfriar es la misma confusion que con la derecha. (^_^)
            AttackCooldown.endCharge(player, com.cortes.combat.core.weapon.Hand.OFF);
            AttackCooldown.resetCooldown(player, com.cortes.combat.core.weapon.Hand.OFF);
            GuardHandler.setGuard(player, false);
            CombatState.setSwingBuffer(player, PressBuffer.EMPTY);
            com.cortes.combat.special.Lunge.clear(player);
            com.cortes.combat.special.Arcabuz.clear(player);
            // El golpe sonico por la misma razon que el arcabuz: una carga de una conexion que
            // ya no existe no es un estado que una sesion nueva herede. (o_o)
            com.cortes.combat.special.WardenSonicHandler.clear(player);
            com.cortes.combat.special.Colimador.clear(player);
            // **Y la config del server, que es lo unico que el cliente no puede leer del server.**
            // En 1.20.1 el cliente tiene su propia copia de este archivo, y sin este mensaje los
            // dos lados cuentan cosas distintas: el tooltip promete un dano que el golpe no hace y
            // los gates de input mandan swings a un server que los ignora.
            CombatPackets.sendToPlayer(player, new ServerSettingsPayload(
                    com.cortes.combat.config.ServerConfig.settings(player.level())));
            // **Y la config de comida**, igual que la otra pata. (o_o)
            CombatPackets.sendToPlayer(player,
                    new com.cortes.combat.net.MealSettingsPayload(
                            com.cortes.combat.config.ServerConfig.survivalRework(),
                            com.cortes.combat.config.ServerConfig.tuning()
                                    .satietyTicksPerNutrition()));
        }
    }

    /**
     * El cooldown de las DOS manos.
     *
     * <p><b>El duelo tiene un cooldown por mano, y el de la offhand no se recuperaba nunca.</b>
     * Despues del primer golpe de la izquierda, su cooldown quedaba clavado y el server
     * rechazaba todos los siguientes en silencio: el reporte "la espada de la offhand no pega"
     * era un reloj que nadie tickeaba. Un reloj por mano se tickea por mano. (^_^)</p>
     */
    private static void tickCooldown(ServerPlayer player) {
        tickCooldown(player, com.cortes.combat.core.weapon.Hand.MAIN);
        tickCooldown(player, com.cortes.combat.core.weapon.Hand.OFF);
    }

    private static void tickCooldown(ServerPlayer player,
                                     com.cortes.combat.core.weapon.Hand hand) {
        boolean off = hand == com.cortes.combat.core.weapon.Hand.OFF;
        CooldownState cooldown = off
                ? CombatState.cooldownOffhand(player)
                : CombatState.cooldown(player);
        if (cooldown.isReady()) {
            return;
        }
        if (off) {
            CombatState.setCooldownOffhand(player, cooldown.tick());
        } else {
            CombatState.setCooldown(player, cooldown.tick());
        }
    }

    /**
     * El press estacionado en el server, disparado aqui donde el cooldown expira. Gemelo del
     * mismo metodo en la pata 1.21.1 (ver el comentario alla): el orden despues del cooldown es
     * la parte de la feature, y el gate se vuelve a preguntar entero. (⌒‿⌒)
     */
    private static void tickSwingBuffer(ServerPlayer player) {
        long parked = CombatState.swingBuffer(player);
        if (parked == PressBuffer.EMPTY) {
            return;
        }
        long now = player.level().getGameTime();
        if (PressBuffer.expired(parked, now)) {
            CombatState.setSwingBuffer(player, PressBuffer.EMPTY);
            return;
        }
        boolean gateOpen = AttackCooldown.isReady(player)
                && !GuardHandler.isGuarding(player)
                && !player.isUsingItem()
                && !player.isSpectator();
        if (PressBuffer.shouldFire(parked, now, gateOpen)) {
            CombatState.setSwingBuffer(player, PressBuffer.EMPTY);
            AttackCooldown.beginCharge(player);
        }
    }

    /**
     * Charge only accumulates while the attack button is held. Releasing resets it to zero:
     * the next swing is an uncharged one.
     */
    /**
     * La carga de las DOS manos, por la misma razon que el cooldown.
     *
     * <p>Una carga que no avanza es una carga de cero ticks: el golpe de la offhand pegaba
     * siempre como un tap, aunque el jugador sostuviera. (^_^)</p>
     */
    private static void tickCharge(ServerPlayer player) {
        tickCharge(player, com.cortes.combat.core.weapon.Hand.MAIN);
        tickCharge(player, com.cortes.combat.core.weapon.Hand.OFF);
    }

    private static void tickCharge(ServerPlayer player,
                                   com.cortes.combat.core.weapon.Hand hand) {
        boolean off = hand == com.cortes.combat.core.weapon.Hand.OFF;
        ChargeState charge = off
                ? CombatState.chargeOffhand(player)
                : CombatState.charge(player);
        if (!charge.holding()) {
            return;
        }
        if (off) {
            CombatState.setChargeOffhand(player, charge.advance());
        } else {
            CombatState.setCharge(player, charge.advance());
        }
    }

    /** Guard recovers on its own and never touches food. */
    private static void tickGuard(ServerPlayer player) {
        GuardState guard = CombatState.guard(player);
        GuardStats.Resolved resolved = GuardHandler.bestFor(player);
        GuardProfile profile = resolved.profile();
        boolean staggered = player.getCooldowns().isOnCooldown(resolved.item().getItem());

        GuardState resized = guard.withMax(profile.safePoints());
        GuardState settled = staggered ? resized.lower() : resized;

        boolean regenPaused = GuardRules.regenPaused(settled.held(), staggered);

        int regenTicks = GuardHandler.regenTicks(player, resolved);
        GuardState ticked = settled.tick(regenTicks, regenPaused);
        if (ticked != settled) {
            CombatState.setGuard(player, ticked);
        }
    }

    /** The warhammer streak only breaks when its 4s window runs out, never on taking damage. */
    private static void tickStreak(ServerPlayer player) {
        StreakState streak = CombatState.hammerStreak(player);
        StreakState ticked = streak.tick();
        if (ticked != streak) {
            CombatState.setHammerStreak(player, ticked);
        }
    }

    /**
     * The gloves' combo runs down: three seconds without a hit and the chain is gone.
     *
     * <p>The 1.20.1 body of the shared rule.</p>
     */
    private static void tickGloveCombo(ServerPlayer player) {
        com.cortes.combat.state.GloveCombo combo = CombatState.gloveCombo(player);
        com.cortes.combat.state.GloveCombo ticked = combo.tick();
        if (ticked != combo) {
            CombatState.setGloveCombo(player, ticked);
        }
    }

    /**
     * The parry runs down, and the client is told when the window closes.
     */
    private static void tickParry(ServerPlayer player) {
        ParryState.Step step = CombatState.parry(player).step();
        CombatState.setParry(player, step.state());
        if (step.tellClient()) {
            com.cortes.combat.net.ModNetworking.sendParryState(
                    player, false, step.state().cooldownTicks());
        }
    }
}
