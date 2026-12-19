package com.cortes.combat.client;

import com.cortes.combat.attack.AttackTiming;
import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.guard.GuardStats;
import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.net.OffhandCombatState;
import com.cortes.combat.net.PlayerCombatState;
import com.cortes.combat.pose.PoseSolver;
import com.cortes.combat.pose.PoseState;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.viewmodel.Channel;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelMotion;
import com.cortes.combat.viewmodel.ViewModelProfile;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * What every <em>other</em> player on screen is doing: one clock each, driven by what the server said.
 *
 * <h2>The clock is the client's, and it has to be</h2>
 *
 * <p>{@code ItemViewModel.MOTION} is a static clock belonging to <em>this</em> client. There is no
 * server-side copy of it, and adding one would be a second clock for one animation &mdash; the thing
 * this project vetoes outright, and the reason the wire carries state rather than the thirteen
 * channels the clock produces.</p>
 *
 * <p>So this holds <b>one {@link ViewModelMotion} per visible player</b>, each driven by the state
 * that player sent. Every client runs the same function on the same numbers, so every client draws
 * the same pose &mdash; and a client with eighty milliseconds of lag draws the same pose
 * <em>late</em>, which the interpolation below turns into smooth rather than into an arm
 * teleporting to a finished position.</p>
 *
 * <h2>The four events, and why they are not fields</h2>
 *
 * <p>{@code onStrike}, {@code onSweep}, {@code onCancel} and {@code onGuardBreak} are called on
 * this clock the same way {@code ItemViewModel} calls them for the local player, from the payloads
 * that already exist. A chop is born on the <em>release</em> with the charge it was released at,
 * and no amount of state recovers that: the clock is told, because "the release frame has to show
 * the item still back" is the reason {@code pendingStrike} exists.</p>
 *
 * <p>Each remote clock therefore also needs its own seed, and it gets one. <b>A tremble is noise
 * and noise that is identical on every client stops being noise</b> &mdash; two clients drawing the
 * same player see the same motion and a different shake.</p>
 */
public final class RemotePoseStates {

    /** One clock per player, by network entity id. */
    private static final Map<Integer, RemoteMotion> CLOCKS = new HashMap<>();

    private RemotePoseStates() {
    }

    /**
     * One clock, the last two poses, and the three profiles that do not travel.
     *
     * <p><b>Read off the entity once per packet, not once per tick.</b> The charge profile and the
     * guard profile are data components on the item the player is holding, and the game has already
     * synced that hotbar &mdash; so they live here rather than on the wire. Holding the entity
     * instead would mean a world lookup per player per tick, twenty times a second, to read a
     * component that only changed when they changed item.</p>
     *
     * <p>Which means they can go stale, and that is stated rather than solved: <b>a change of
     * weapon is itself a state change</b>, because the weapon's profile is one of the nine fields.
     * A player who swaps weapons and then stands still still sends, since the state is sent on a
     * rate and not only on changes.</p>
     */
    private static final class RemoteMotion {
        private final ViewModelMotion motion = new ViewModelMotion();

        /**
         * The off hand's own clock: the duel.
         *
         * <p><b>Dos relojes y no uno.</b> El duelo son dos ataques con dos cargas: el de la
         * main y el de la offhand tienen su propio wind-up, su propio golpe y su propio
         * cooldown. Un solo reloj no puede dibujar dos cosas a la vez, y la primera que se
         * perdiese seria la carga, que es el numero que el jugador mira.</p>
         */
        private final ViewModelMotion offhandMotion = new ViewModelMotion();

        private BodyPose previous = BodyPose.NONE;
        private BodyPose current = BodyPose.NONE;
        private boolean hadAny;

        /** El id de entidad con el que se busca al jugador para leerle la mirada. (o_o) */
        private int entityId = -1;

        /** La postura activa del arma en la main, o null si no tiene modos. (o_o) */
        private String stanceMode;

        /** Si el item de la main ocupa las dos manos. (o_o) */
        private boolean twoHanded;

        /** The state this player last described themselves with. */
        private PlayerCombatState state = PlayerCombatState.STILL;

        /** The off hand's state, as the server last described it. */
        private OffhandCombatState offhandState = OffhandCombatState.STILL;

        private ChargeProfile charge;
        private GuardProfile guard;
        private boolean vanillaShield;
        private float cooldownRatio = 1.0F;

        /** The off hand's charge profile, read off the entity once per packet. */
        private ChargeProfile offhandCharge;

        /**
         * The viewmodel profile for the item they were holding when the last packet arrived:
         * the pack's pose when it names one that exists, else the profile default. Same door
         * as the local hand ({@link PackPose}), read off the entity once per packet for the
         * same reason as the charge and the guard above.
         */
        private ViewModelProfile viewmodel;

        /** The same, for the item in the other hand. */
        private ViewModelProfile offhandViewmodel;

        /** A state has arrived that this tick has not consumed yet. */
        private boolean pending;

        /** El envion del tridente al soltar el tiro (cliente, por jugador remoto). (o_o) */
        private int spearThrowTicks;
        private boolean spearWasUsing;
    }

    /**
     * One client tick for every remote clock.
     *
     * <p><b>Once a tick, and once per player.</b> The motion's {@code tick} is a game tick: it
     * advances the strike's age, the break's age and the guard's ramp by one. Calling it per frame
     * would run the whole animation at sixty times the rate, and calling it for the local player
     * twice would double its own.</p>
     */
    public static void tick() {
        for (RemoteMotion remote : CLOCKS.values()) {
            advance(remote);
        }
    }

    /**
     * The pose for one player part way through the frame, or {@link BodyPose#NONE} for a player this
     * client has heard nothing about.
     *
     * @param partialTick 0 at the start of the tick, approaching 1 at the end
     */
    public static BodyPose snapshot(int entityId, float partialTick) {
        // **El golpe sonico va primero, y su estado es aparte.** Un jugador que carga la habilidad
        // puede no haber mandado nunca un estado de combate (el paquete del sonico es propio), asi
        // que preguntar despues del `hadAny` de abajo lo dejaria con los brazos quietos. (o_o)
        BodyPose sonic = com.cortes.combat.client.WardenSonicClient.remoteBodyPose(entityId);
        if (!sonic.isZero()) {
            return sonic;
        }
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote == null || !remote.hadAny) {
            return BodyPose.NONE;
        }
        if (remote.previous.isZero()) {
            // First frame of a player. Interpolating from nothing drags the arm out of the model
            // over one frame, which is its own artefact -- `BodyPoseDispatcher#snapshot` makes the
            // same choice for the same reason.
            return remote.current;
        }
        // **A clock that is a tick behind its last packet interpolates from itself.**
        //
        // `previous` and `current` are the same pose on a tick where no new state arrived, and
        // lerping one against the other is the identity -- so this is not a special case to
        // detect, it is the arithmetic already being right. It is written down because the
        // alternative sounds plausible and is not: "skip the interpolation when a packet was
        // missed" would be true of the frames between packets and false of the frame a packet
        // landed on, and that is a step.
        return remote.previous.lerp(remote.current, partialTick);
    }

    /** Whether this client has any state for that player. */
    public static boolean knows(int entityId) {
        return CLOCKS.containsKey(entityId);
    }

    /**
     * Si este jugador remoto esta dibujando su propio golpe (reloj del cuerpo o canales). (o_o)
     *
     * <p>El modelo usa esta respuesta para no cancelar el swing vanilla de un jugador que esta
     * minando o interactuando, y si para tapar el eco del servidor cuando el golpe es nuestro. (^_^)</p>
     */
    public static boolean drawingOwnSwing(int entityId) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote == null) {
            return false;
        }
        ViewModelInput frame = remote.motion.snapshot(0.0F, 1.0F - remote.cooldownRatio);
        return frame.bodySwinging() || frame.strike() > 0.0F || frame.chop() > 0.0F;
    }

    /** El tajo de la azada del jugador remoto: 0 en reposo, 1 en el tajo. (o_o) */
    public static float hoeSlashAmount(int entityId) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote == null) {
            return 0.0F;
        }
        ViewModelInput frame = remote.motion.snapshot(0.0F, 1.0F - remote.cooldownRatio);
        return com.cortes.combat.thirdperson.HoeHold.slashAmount(
                Math.max(frame.bodyWindup(), frame.windup()),
                Math.max(frame.bodyStrike(), frame.strike()));
    }

    /**
     * A state arrived. The pose becomes the far end of an interpolation and the clock is armed.
     *
     * <p><b>The clock does not step here.</b> {@link #tick} steps it, once per game tick, the same
     * as the local player's -- advancing in both places would run the whole animation at double
     * speed for everybody else, which is the sort of thing that looks fine until somebody counts.
     * It is also the ordering rule {@code ClientTasks} already documents for the local player: the
     * body's poses read the viewmodel's frame, so the frame has to have been advanced first.</p>
     *
     * @param player the entity that id names. <b>Never null</b>: the caller resolves it and calls
     *               {@link #forget} for an id that does not name a player. A clock with no profiles
     *               on it still produces a pose, and that one would silently have no charge and no
     *               guard -- a player rendered half-animated reads as intentional.
     */
    public static void accept(PlayerCombatState state, AbstractClientPlayer player) {
        RemoteMotion remote = CLOCKS.computeIfAbsent(state.entityId(), id -> new RemoteMotion());
        remote.state = state;
        remote.pending = true;

        // **The three reads out of the world, once per packet rather than once per tick.**
        //
        // The charge profile and the guard profile are components on the item the player is holding
        // and the hotbar is synced by the game, so sending them would be sending something the
        // receiver can look up. The shield flag is the one that is a question rather than a lookup,
        // and `BodyPoseDispatcher` asks it the same way for the local player.
        ItemStack hand = player.getMainHandItem();
        remote.entityId = state.entityId();
        remote.charge = WeaponStats.of(hand).charge();
        remote.guard = GuardStats.best(player).profile();
        remote.vanillaShield = hand.is(Items.SHIELD);
        // **La postura activa manda tambien para los demas.** El componente de viewmodel del item
        // devolveria siempre la silueta de corte; la postura se lee del stack, igual que el
        // dispatcher local. (o_o)
        remote.stanceMode = com.cortes.combat.platform.ItemStances.modeId(hand);
        remote.twoHanded = com.cortes.combat.core.weapon.HandRules.isTwoHanded(
                com.cortes.combat.hands.Hands.policyOf(hand));
        remote.viewmodel = remote.stanceMode != null
                ? ViewModelDefaults.halberdFor(remote.stanceMode)
                : PackPose.profileFor(hand, state.weapon());
        remote.cooldownRatio = state.cooldownRatio();
        remote.hadAny = true;
    }

    /** The swing resolved for that player: the one event the clock cannot recover from state. */
    public static void strike(int entityId, float charge, int durationTicks) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote != null) {
            // **El reloj de la main y no el de la offhand.** Un error de copia hacia que el golpe
            // de la mano principal moviera el brazo izquierdo y el seed de la main no avanzara. (o_o)
            remote.motion.onStrike(charge, durationTicks);
        }
    }

    /**
     * The <b>off hand</b> swung: the duel.
     *
     * <p><b>El reloj de la izquierda, no el de la derecha.</b> Antes este mensaje no decia
     * que mano golpeo, y el duelo de un opponent movia el brazo derecho de los que lo
     * veian: el brazo equivocado, con el arma equivocada, y el brazo real quieto.</p>
     */
    public static void offhandStrike(int entityId, float charge, int durationTicks) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote != null) {
            remote.offhandMotion.onStrike(charge, durationTicks);
        }
    }

    /**
     * The off hand's state arrived: the duel, with its wind-up.
     *
     * <p><b>Un mensaje aparte y no dos campos mas del estado de la main.</b> Cambiar la
     * forma de un payload rompe a un cliente con el jar anterior, y el estado de la main son
     * nueve campos que ya cruzan el cable.</p>
     */
    public static void acceptOffhand(OffhandCombatState state, AbstractClientPlayer player) {
        RemoteMotion remote = CLOCKS.computeIfAbsent(state.entityId(), id -> new RemoteMotion());
        remote.entityId = state.entityId();
        remote.offhandState = state;
        // **El perfil de carga se lee del item que el cliente ya tiene en la offhand**, por la
        // misma razon que el de la main: es un componente de datos, no un numero que viaje.
        ItemStack off = player.getOffhandItem();
        remote.offhandCharge = WeaponStats.of(off).charge();
        remote.offhandViewmodel = PackPose.profileFor(off, state.weapon());
        remote.hadAny = true;
    }

    /** The right click swept. An event with twenty ticks of life and no field to remember to clear. */
    public static void sweep(int entityId) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote != null) {
            remote.motion.onSweep();
        }
    }

    /** Whatever was held was released without a swing. */
    public static void cancel(int entityId) {
        RemoteMotion remote = CLOCKS.get(entityId);
        if (remote != null) {
            remote.motion.onCancel();
        }
    }

    /** A player left the world, or stopped being visible. */
    public static void forget(int entityId) {
        CLOCKS.remove(entityId);
    }

    public static void clear() {
        CLOCKS.clear();
    }

    /** How many players have a clock. For the debug readout. */
    public static int size() {
        return CLOCKS.size();
    }

    /** Whether that player's weapon can do the thing that channel is for. */
    public static boolean reads(int entityId, Channel channel) {
        RemoteMotion remote = CLOCKS.get(entityId);
        return remote != null && viewmodelOf(remote).reads(channel);
    }

    /** The viewmodel to evaluate for this clock, defaulting while no packet arrived yet. */
    private static ViewModelProfile viewmodelOf(RemoteMotion remote) {
        return remote.viewmodel != null ? remote.viewmodel
                : ViewModelDefaults.of(remote.state.weapon());
    }

    /** The same, for the off hand's clock. */
    private static ViewModelProfile offhandViewmodelOf(RemoteMotion remote) {
        return remote.offhandViewmodel != null ? remote.offhandViewmodel
                : ViewModelDefaults.of(remote.offhandState.weapon());
    }

    /**
     * One tick of one remote clock, and the pose that comes out of it.
     *
     * <p><b>The seven arguments are the same seven the local player uses</b>, in the same order,
     * and two of them are computed here rather than sent. That is the whole design: the server says
     * "the button has been down for thirty-one ticks" and the reading of that against the weapon's
     * own charge profile happens on the client, through
     * {@link com.cortes.combat.attack.AttackTiming} &mdash; the same function, the same numbers.</p>
     */
    private static void advance(RemoteMotion remote) {
        PlayerCombatState state = remote.state;

        // **The two poses are always consecutive ticks, and this line is what makes that true.**
        //
        // The first version pushed the old pose aside only when a packet arrived, so a lost packet
        // left `previous` frozen while `current` kept advancing with the clock: the interpolation
        // stretched between two poses further and further apart, which is extrapolation wearing an
        // interpolator's clothes. A dropped packet should cost one tick of staleness, not a
        // growing gap between where the arm was and where it is.
        remote.previous = remote.current;

        // **La mirada del jugador remoto se lee de la entidad**, que es lo unico que el cliente ya
        // tiene sincronizado sin cambiar el protocolo. (o_o)
        float lookPitch = 0.0F;
        float lookYaw = 0.0F;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.world.entity.Entity seen = mc != null && mc.level != null
                ? mc.level.getEntity(remote.entityId) : null;
        if (seen != null) {
            lookPitch = seen.getXRot();
            if (seen instanceof net.minecraft.world.entity.LivingEntity living) {
                lookYaw = net.minecraft.util.Mth.wrapDegrees(living.getYHeadRot() - living.yBodyRot);
            }
        }
        // **Al cargar el tiro del tridente: brazo arriba como vanilla, un poco mas atras; y un
        // envion corto al soltarlo. (o_o)
        boolean usingSpear = seen instanceof net.minecraft.world.entity.LivingEntity using
                && using.isUsingItem()
                && using.getUseItem().getUseAnimation() == net.minecraft.world.item.UseAnim.SPEAR;
        if (remote.spearThrowTicks > 0) {
            remote.spearThrowTicks--;
        }
        if (remote.spearWasUsing && !usingSpear) {
            remote.spearThrowTicks = com.cortes.combat.thirdperson.BodyPoses.TRIDENT_THROW_TICKS;
        }
        remote.spearWasUsing = usingSpear;
        if (usingSpear) {
            remote.current = com.cortes.combat.thirdperson.BodyPoses.tridentAim(lookPitch, lookYaw);
            remote.pending = false;
            return;
        }
        if (remote.spearThrowTicks > 0) {
            remote.current = com.cortes.combat.thirdperson.BodyPoses.tridentThrow(
                    com.cortes.combat.thirdperson.BodyPoses.tridentThrowProgress(
                            remote.spearThrowTicks));
            remote.pending = false;
            return;
        }

        remote.motion.observeStagger(state.stagger());
        remote.motion.observeParry(state.parryActive(), state.parryCooldown());

        // The pack's pose when the last packet's item named one that exists, else the
        // profile default -- read off the entity in `accept`, never looked up per tick.
        ViewModelProfile profile = viewmodelOf(remote);

        remote.motion.tick(state.holding(),
                rawCharge(state.holding(), state.holdTicks(), remote.charge),
                classifiedCharge(state.holding(), state.holdTicks(), remote.charge),
                state.guarding(),
                state.stagger(),
                // **The parry and the lunge are gated on the profile here too**, and not at the
                // call site, for the reason `ItemViewModel.tick` documents: the channels are global
                // and the state that drives them is the player's, so a player who was parried and
                // then picked up a sword had that sword animate the sabre's lockout for the five
                // seconds it had left.
                profile.reads(Channel.PARRY) && state.parryActive(),
                profile.reads(Channel.LUNGE) && state.lunging());

        // **Y el reloj de la offhand, que es otro reloj.** El duelo son dos ataques: el de la
        // main y el de la offhand tienen su propia carga y su propio golpe. Sin guardia, sin
        // parry y sin especial: las tres son de la main.
        OffhandCombatState offState = remote.offhandState;
        ViewModelProfile offProfile = offhandViewmodelOf(remote);
        remote.offhandMotion.tick(offState.holding(),
                rawCharge(offState.holding(), offState.holdTicks(), remote.offhandCharge),
                classifiedCharge(offState.holding(), offState.holdTicks(), remote.offhandCharge),
                false, 0.0F, false, false);

        BodyPose main = PoseSolver.body(stateFor(remote, state, profile, lookPitch, lookYaw));
        BodyPose offhand = PoseSolver.body(
                offhandStateFor(remote, offState, offProfile, lookPitch, lookYaw));
        // **El brazo izquierdo es del arma de la izquierda.** Y se REEMPLAZA, no se suma: la
        // pose de la main escribe en ese brazo su contribucion de "el otro brazo" (unos -52
        // grados de un brazo que no esta haciendo nada), y en un duelo ese brazo tiene un arma
        // y esta haciendo lo suyo. Las dos sumarian -156: mas alla de la vertical.
        remote.current = offhand.isZero()
                ? main
                : main.withLeftArm(offhand.weaponArmOnTheLeftArm());
        remote.pending = false;
    }

    /**
     * The charge as the player sees it: the raw ratio, for the wind-up.
     *
     * <p><b>Ticks over the weapon's own full-charge length.</b> The numerator travels; the
     * denominator is a data component on the item the client already has, and sending the ratio
     * instead would send a number the receiver can compute exactly.</p>
     *
     * <p>A weapon with no charge profile answers zero whatever the button is doing, and that is the
     * same answer the local player gives &mdash; {@code predictedRatio} divides by
     * {@code fullChargeTicks} and returns zero when it is not positive. A guard profile and a
     * charge profile are different objects, so asking the wrong one here would be a silent
     * division by the wrong number rather than an error.</p>
     */
    private static float rawCharge(boolean holding, int holdTicks, ChargeProfile charge) {
        if (!holding || charge == null || charge.fullChargeTicks() <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, (float) holdTicks / (float) charge.fullChargeTicks());
    }

    /**
     * The same reading, thresholded: whether this swing <em>is</em> a charge rather than a tap.
     *
     * <p><b>{@link AttackTiming#chargeRatioFor}, called with the weapon's own answer.</b> The three
     * argument form takes the {@code canCharge} flag, so a weapon that cannot charge at all returns
     * zero here even with the button down for a second &mdash; which is the case the project already
     * paid for, when a gate was forgotten in the call sites and a dagger reported a full charge on
     * a one second hold.</p>
     */
    private static float classifiedCharge(boolean holding, int holdTicks, ChargeProfile charge) {
        if (!holding || charge == null) {
            return 0.0F;
        }
        return AttackTiming.chargeRatioFor(holdTicks, charge.fullChargeTicks(),
                charge.canCharge());
    }

    /** The pose state, with the three fields the payload does not carry. */
    private static PoseState stateFor(RemoteMotion remote, PlayerCombatState state,
                                      ViewModelProfile profile, float lookPitch, float lookYaw) {
        // **The snapshot is taken at zero partial tick.** `BodyPoseDispatcher` interpolates between
        // two of these per frame, and interpolating the clock *and* the pose would smooth the same
        // motion twice -- which is what a twenty-hertz animation inside a sixty-hertz renderer
        // looks like when nobody notices and everybody can feel it.
        ViewModelInput frame = remote.motion.snapshot(0.0F, 1.0F - remote.cooldownRatio);
        // **El estado "en Combate" del remoto sale de lo que este enviando**: sostener el boton
        // o tener el reloj del golpe vivo. Fuera de eso su mano vacia tambien es vanilla. (o_o)
        boolean inCombat = state.holding() || frame.bodySwinging()
                || frame.windup() > 0.0F || frame.strike() > 0.0F || frame.chop() > 0.0F;
        return new PoseState(state.weapon(), remote.charge, remote.guard, remote.vanillaShield,
                frame, profile, remote.twoHanded, lookPitch, lookYaw, remote.stanceMode, inCombat);
    }

    /**
     * The off hand's pose state: the same shape, with the other hand's numbers.
     *
     * <p><b>Sin guardia y sin escudo de vanilla.</b> En un duelo la guardia esta fuera (es una
     * postura que prohibe golpear) y la offhand no puede tener un escudo de vanilla en el
     * duelo, asi que los dos campos van en null/false: la solver no tiene que preguntar
     * nada que no pueda preguntar.</p>
     */
    private static PoseState offhandStateFor(RemoteMotion remote, OffhandCombatState state,
                                              ViewModelProfile profile, float lookPitch,
                                              float lookYaw) {
        return new PoseState(state.weapon(), remote.offhandCharge, null, false,
                remote.offhandMotion.snapshot(0.0F, 1.0F), profile, false,
                lookPitch, lookYaw, null);
    }
}