package com.cortes.combat.registry;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.attack.PressBuffer;
import com.cortes.combat.state.ArcabuzState;
import com.cortes.combat.state.ChargeState;
import com.cortes.combat.state.ColimadorState;
import com.cortes.combat.state.DesfaseCollapse;
import com.cortes.combat.state.DesfaseSync;
import com.cortes.combat.state.CooldownState;
import com.cortes.combat.state.ContragolpeWindow;
import com.cortes.combat.state.GuardFree;
import com.cortes.combat.state.GloveCombo;
import com.cortes.combat.state.SecondWindWindow;
import com.cortes.combat.state.GuardState;
import com.cortes.combat.guard.GuardStamp;
import com.cortes.combat.state.FallDeferral;
import com.cortes.combat.state.ParryState;
import com.cortes.combat.state.LungeState;
import com.cortes.combat.state.PendingHit;
import com.cortes.combat.state.StreakState;
import com.cortes.combat.state.SyncState;
import com.cortes.combat.state.WardenSonic;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;

import com.cortes.combat.state.Adrenalina;
import com.cortes.combat.state.CorteGemelo;

import java.util.LinkedHashSet;
import java.util.Set;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All combat state, as attachments rather than mixin fields.
 *
 * <p>This is the single most load-bearing decision in the project. A mutable field on a mixin
 * does not serialise, does not clear on death, and is not copied on respawn. An attachment
 * has a lifecycle defined by NeoForge, so state survives exactly as long as it should.</p>
 *
 * <p>Which of these sync to the client, and which are client-predicted, is decided per
 * attachment: the server owns anything that affects damage, cooldown or guard. See
 * ARCHITECTURE.md section 1.</p>
 */
public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
                    CortesCombat.MODID);

    /** Charge accumulated while the attack button is held. Predicted on the client, owned by the server. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChargeState>> CHARGE =
            ATTACHMENT_TYPES.register("charge", () -> AttachmentType.builder(() -> ChargeState.EMPTY)
                    .serialize(ChargeState.CODEC)
                    .copyOnDeath()
                    .build());

    /**
     * Remaining guard hits. The maximum comes from the item, not from here.
     *
     * <p><b>No {@code copyOnDeath}, and that is the rule, not an omission.</b> The playtest asked
     * what happens on respawn and the answer was: you came back with a full guard and a raised
     * one, because {@code held} is a <em>button</em> and it rode through death the same way it
     * rode through a respawn. Input state that survives something the player did not do is a bug
     * that only shows up on a fresh session, which is exactly the shape of the report.</p>
     *
     * <p>So dying costs the guard, points and all, and it comes back on the normal regen like a
     * freshly picked up shield. That also happens to be the honest reading of the design: a
     * player who just lost the fight should not walk out of the respawn screen with the resource
     * the fight was about.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GuardState>> GUARD_STAMINA =
            ATTACHMENT_TYPES.register("guard_stamina", () -> AttachmentType.builder(() -> GuardState.EMPTY)
                    .serialize(GuardState.CODEC)
                    .build());
    /** Who was blocked and when, so one swing spends one point. See {@link GuardStamp}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GuardStamp>> GUARD_LAST_BLOCK =
      ATTACHMENT_TYPES.register("guard_last_block", () -> AttachmentType.builder(() -> GuardStamp.NONE)
      .serialize(GuardStamp.CODEC)
      .build());

    /** Server-authoritative attack cooldown. The permission to attack. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CooldownState>> COOLDOWN =
            ATTACHMENT_TYPES.register("cooldown", () -> AttachmentType.builder(() -> CooldownState.READY)
                    .serialize(CooldownState.CODEC)
                    .build());

    /**
     * La carga de la mano OFF: el duelo.
     *
     * <p><b>Un estado por mano, y no uno compartido.</b> Las dos armas tienen su propio tempo y
     * su propia ventana de carga: si compartieran el estado, la carga de una seria la de la otra
     * y un click cerraria un golpe que no se cargo. El estado de la main sigue siendo
     * {@code CHARGE}: todo lo que ya existia sigue siendo de la main.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChargeState>> CHARGE_OFFHAND =
            ATTACHMENT_TYPES.register("charge_offhand", () -> AttachmentType.builder(() -> ChargeState.EMPTY)
                    .serialize(ChargeState.CODEC)
                    .build());

    /**
     * El cooldown de la mano OFF: el duelo.
     *
     * <p><b>Un cooldown por arma, y esa es la diferencia entre un duelo y una traba.</b> Con un
     * solo cooldown, golpear con la offhand frenaria a la main y al reves: el jugador senteria
     * que el juego le come los clicks. Cada arma tiene su tempo, y el duelo ya paga su costo
     * con el factor de velocidad.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CooldownState>> COOLDOWN_OFFHAND =
            ATTACHMENT_TYPES.register("cooldown_offhand", () -> AttachmentType.builder(() -> CooldownState.READY)
                    .serialize(CooldownState.CODEC)
                    .build());

    /** Warhammer consecutive-hit escalation. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StreakState>> HAMMER_STREAK =
            ATTACHMENT_TYPES.register("hammer_streak", () -> AttachmentType.builder(() -> StreakState.EMPTY)
                    .serialize(StreakState.CODEC)
                    .build());

    /**
     * The gloves' combo: the four hits and the turn of the hands.
     *
     * <p><b>Serializable and NOT copied on death.</b> The combo dies with the player, like a
     * pressed button dies with the player: nobody dies on the fourth hit of a chain and expects
     * to come back with the chain still armed. The serialization is there because the state is
     * a record with a codec and the attachment type wants one.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GloveCombo>> GLOVE_COMBO =
            ATTACHMENT_TYPES.register("glove_combo", () -> AttachmentType.builder(() -> GloveCombo.EMPTY)
                    .serialize(GloveCombo.CODEC)
                    .build());

    /**
     * El golpe sonico de los guanteletes del Guardian: carga, haz y castigo.
     *
     * <p><b>Serializable y sin {@code copyOnDeath}.</b> El codec esta porque el estado es un
     * record con codec y el attachment lo pide; morir a mitad de una carga no deja una carga
     * armada, que es la misma regla que la guardia y el combo. Un haz a medio salir tampoco
     * viaja al respawn: lo que mata el jugador es un haz que ya no tiene dueno. (o_o)</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<WardenSonic>> WARDEN_SONIC =
            ATTACHMENT_TYPES.register("warden_sonic", () -> AttachmentType.builder(() -> WardenSonic.IDLE)
                    .serialize(WardenSonic.CODEC)
                    .build());

    /**
     * El Colimador: el boton derecho abajo y cuanto lleva encendido.
     *
     * <p><b>Serializable y sin copia al morir.</b> Un chorro que sobrevive al respawn es un ataque
     * que nadie esta pagando; el codec esta porque el state es un record con codec. (o_o)</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ColimadorState>> COLIMADOR =
            ATTACHMENT_TYPES.register("colimador", () -> AttachmentType.builder(() -> ColimadorState.OFF)
                    .serialize(ColimadorState.CODEC)
                    .build());

    /**
     * La deuda del Desfase Astral: lo amplificado que se cobra en capas al apagarse el efecto. (o_o)
     *
     * <p><b>Sin codec.</b> Un colapso dura decimas de segundo y no sobrevive a guardar el mundo:
     * lo que no tiene que sobrevivir a la sesion no se escribe en el NBT, como el contragolpe.
     * (^_^)</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DesfaseCollapse>> DESFASE_COLLAPSE =
            ATTACHMENT_TYPES.register("desfase_collapse",
                    () -> AttachmentType.builder(() -> DesfaseCollapse.NONE).build());

    /**
     * Lo que el servidor ya le conto al cliente sobre el Desfase de este cuerpo: nivel y refresco.
     * Sin codec: es un espejo que se rehace en el primer tick despues de cargar. (o_o)
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DesfaseSync>> DESFASE_SYNC =
            ATTACHMENT_TYPES.register("desfase_sync",
                    () -> AttachmentType.builder(() -> DesfaseSync.NONE).build());

    /** Sabre parry window and its 5s cooldown. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ParryState>> PARRY =
            ATTACHMENT_TYPES.register("parry", () -> AttachmentType.builder(() -> ParryState.READY)
                    .serialize(ParryState.CODEC)
                    .build());

    /**
     * Contragolpe: la ventana ofensiva que abre un bloqueo de verdad.
     *
     * <p><b>Sin {@code serialize}, y es una decisión.</b> Son dos segundos que mueren solos: un
     * estado que ninguna sesión sobrevive no se escribe en el NBT, y una ventana que reaparece
     * después de reconectar sería un premio que el jugador no ganó. Mismo criterio que las
     * confirmaciones en vuelo del coyote.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ContragolpeWindow>> CONTRAGOLPE =
            ATTACHMENT_TYPES.register("contragolpe",
                    () -> AttachmentType.builder(() -> ContragolpeWindow.NONE).build());

    /**
     * The ropera's lunge in progress: where the player has been measured to, and how far into the
     * window it is.
     *
     * <p>An attachment and not a static, because a static would be one lunge for the whole server:
     * two players in a world would overwrite each other's positions, and it would survive death and
     * world change. Both of those are the bug this class's siblings already had once.</p>
     *
     * <p>Deliberately not {@code copyOnDeath}. A lunge is a movement in progress and dying ends it;
     * inheriting a lunge would be the same category of bug as the guard's held button surviving.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LungeState>> LUNGE =
            ATTACHMENT_TYPES.register("lunge", () -> AttachmentType.builder(() -> LungeState.IDLE)
                    .serialize(LungeState.CODEC)
                    .build());

    /**
     * The entities this player's last lunge has already hit.
     *
     * <p><b>A separate attachment from {@link #LUNGE} and not a field inside it.</b> This list was
     * in the state, and the state is written twenty times per lunge; a list of ids that grows on
     * every write is twenty packets of integers to the client, for something the client never
     * reads. It is also not serializable, because entity references have no codec and inventing one
     * to persist a set that lives for a single dash would be a worse mistake than not persisting
     * it.</p>
     *
     * <p>Never synchronized for the same reason. {@link Lunge} clears it wherever it clears the
     * lunge, so it outlives the dash and not the player.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<LivingEntity>>> LUNGE_HITS =
            ATTACHMENT_TYPES.register("lunge_hits",
                    // The type witness is not decoration. `DeferredRegister<AttachmentType<?>>`
                    // takes a `Supplier<? extends I>` whose `I` is the attachment's own type, and
                    // the diamond of `new LinkedHashSet<>()` is nested two inference levels deep
                    // inside it, so it cannot be solved without being told what it is for.
                    () -> AttachmentType.<Set<LivingEntity>>builder(
                            () -> new LinkedHashSet<>()).build());

    /**
     * What was last pushed to this client's HUD, so an unchanged state is not resent. Bandwidth
     * bookkeeping only, not gameplay. An attachment rather than a static map because a map
     * needs a logout cleanup hook and returns null on the first tick, which crashed the server.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.cortes.combat.enchant.FrenzyState>> FRENZY =
            ATTACHMENT_TYPES.register("frenzy", () -> AttachmentType.builder(
                    () -> com.cortes.combat.enchant.FrenzyState.EMPTY).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SyncState>> LAST_SYNCED =
            ATTACHMENT_TYPES.register("last_synced", () -> AttachmentType.builder(() -> SyncState.NEVER)
                    .serialize(SyncState.CODEC)
                    .build());

    /**
     * <b>El boton derecho del arcabuz, y lo unico del arma que sigue viviendo en el jugador.</b>
     *
     * <p><b>Aca vivia {@code ArcabuzState} entero</b> -- la recamara, la mecha y la recarga -- y ese
     * unico hecho produjo los tres bugs del arma: cambiar de arcabuz <b>heredaba el estado del
     * otro</b>, asi que el segundo salia cargado, terminaba la recarga del primero, y disparaba una
     * mecha que arranco en el primero. Ver {@code ModComponents#ARCABUZ}, que es donde vive ese
     * estado ahora.</p>
     *
     * <p><b>El boton SI es del jugador y tiene que quedarse.</b> Es el estado fisico del mouse, no
     * del arma: un solo boton, y lo que hace es decidir si la recarga del arma que tiene en la mano
     * avanza o se tira. Ponerlo en el stack seria escribir un componente cada vez que el jugador
     * aprieta y suelta, que es la clase de escritura que mueve el arma.</p>
     *
     * <p>Sin codec y sin {@code copyOnDeath}, por la regla que ya siguen {@link #PENDING_HIT} y
     * {@code FALL_DEFERRAL}: un boton apretado no sobrevive una muerte ni un cambio de mundo, y un
     * boton que volviera apretado recargaria un arma que nadie esta sosteniendo.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> ARCABUZ_BUTTON =
            ATTACHMENT_TYPES.register("arcabuz_button", () -> AttachmentType
                    .<Boolean>builder(() -> Boolean.FALSE)
                    .build());

    /**
     * A fall's damage, held for the coyote window. See {@link FallDeferral}.
     *
     * <p><b>No {@code copyOnDeath}.</b> A fall being deferred is a moment and not a state, and
     * dying ends it: inheriting one would hand the respawned player a debt they no longer owe,
     * which is the guard's held-button bug in a different currency.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FallDeferral>> FALL_DEFERRAL =
            ATTACHMENT_TYPES.register("fall_deferral", () -> AttachmentType
                    .<FallDeferral>builder(() -> FallDeferral.NONE)
                    .serialize(FallDeferral.CODEC)
                    .build());

    /**
     * A swing waiting for the cone to agree with the aim it was thrown with. See {@link PendingHit}.
     *
     * <p><b>No codec and no {@code copyOnDeath}, and it is one reason for both:</b> this is a
     * confirmation in flight, not a state. Nothing reads it across a save or a death, and a swing
     * interrupted by either should end rather than resume -- the arm already swung for everyone
     * watching, and resuming a hit after a respawn would be an attack nobody threw.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PendingHit>> PENDING_HIT =
            ATTACHMENT_TYPES.register("pending_hit", () -> AttachmentType
                    .<PendingHit>builder(() -> PendingHit.NONE)
                    .build());

    /**
     * La carga del boton DERECHO: la pala antimaterial hoy, y las armas magicas que vengan.
     *
     * <p><b>Es el mismo {@link ChargeState} que la del izquierdo y no un tipo nuevo.</b> "Un boton
     * sostenido que acumula ticks" es literalmente el mismo estado, y una segunda clase con los
     * mismos dos campos se desincronizaria de la primera en cuanto una de las dos cambie. Lo que
     * separa las dos cargas es <b>cual boton</b>, y eso lo dice el attachment, no el tipo.</p>
     *
     * <p><b>Sin codec y sin {@code copyOnDeath}, por la misma razon que la recamara del arcabuz:</b>
     * {@code holding} es un boton que el jugador aprieta. Un jugador que vuelve de la pantalla de
     * muerte con la carga armada tendria un tiro que nadie cargo.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChargeState>> SPECIAL_CHARGE =
            ATTACHMENT_TYPES.register("special_charge", () -> AttachmentType
                    .<ChargeState>builder(() -> ChargeState.EMPTY)
                    .build());

    /**
     * Segundo Aliento: la ventana que abre que te rompan la guardia. See {@link SecondWindWindow}.
     *
     * <p><b>No codec and no {@code copyOnDeath}.</b> Tres segundos que mueren solos: una ventana que
     * reaparece tras reconectar es un premio que el jugador no gano, y una que sobrevive a la muerte
     * seria un golpe premiado que nadie tiro.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SecondWindWindow>>
            SECOND_WINDOW = ATTACHMENT_TYPES.register("second_window", () -> AttachmentType
                    .<SecondWindWindow>builder(() -> SecondWindWindow.NONE)
                    .build());

    /**
     * Guardia Firme: el reloj del bloqueo que no cuesta aguante. See {@link GuardFree}.
     *
     * <p>Sin codec por la misma razon que la ventana de arriba, y el default es {@code READY} y no
     * cero: ver el javadoc de la clase -- con cero, el primer bloqueo gratis de una partida no
     * llegaria hasta el tick sesenta del mundo.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GuardFree>> GUARD_FREE =
            ATTACHMENT_TYPES.register("guard_free", () -> AttachmentType
                    .<GuardFree>builder(() -> GuardFree.READY)
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Adrenalina>> ADRENALINA =
            ATTACHMENT_TYPES.register("adrenalina", () -> AttachmentType
                    .<Adrenalina>builder(() -> Adrenalina.READY)
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CorteGemelo>> CORTE_GEMELO =
            ATTACHMENT_TYPES.register("corte_gemelo", () -> AttachmentType
                    .<CorteGemelo>builder(() -> CorteGemelo.READY)
                    .build());

    /*
     * **La supervivencia ya no vive en un attachment.** Desde el rework de digestion sus cuatro
     * numeros viven en `FoodData` (campos unicos del mixin): comer llega a `FoodData#eat` sin
     * jugador en la mano y el NBT vanilla de la comida carga la saturacion. Ver `FoodDataSeam`.
     * (o_o)
     */

    /** La serie de la pala. El mismo record que la del martillo, con su propio reloj. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StreakState>> PALIZA_STREAK =
            ATTACHMENT_TYPES.register("paliza_streak", () -> AttachmentType
                    .<StreakState>builder(() -> StreakState.EMPTY)
                    .serialize(StreakState.CODEC)
                    .build());

    /**
     * A press that the readiness gate refused, parked for the window of {@link PressBuffer}.
     *
     * <p>Simplest possible shape: it is the game tick the press arrived on, or {@link
     * PressBuffer#EMPTY} while nothing is parked. A record would carry the same long and a
     * name for it, and little else; the constant that reads better read from the buffer class
     * instead.</p>
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SWING_BUFFER =
            ATTACHMENT_TYPES.register("swing_buffer", () -> AttachmentType
                    .<Long>builder(() -> PressBuffer.EMPTY)
                    .build());

    /** El nivel de amor (Día de los Inocentes): sin copyOnDeath, morir lo deja en cero. (o_o) */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.cortes.combat.furfun.LoveState>>
            LOVE = ATTACHMENT_TYPES.register("love", () -> AttachmentType
                    .<com.cortes.combat.furfun.LoveState>builder(() -> com.cortes.combat.furfun.LoveState.EMPTY)
                    .serialize(com.cortes.combat.furfun.LoveState.CODEC)
                    .build());

    /** Clase, contador de furros y Helluva Bunny: sobrevive a la muerte. (^o^) */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.cortes.combat.furfun.HeroState>>
            HERO = ATTACHMENT_TYPES.register("hero", () -> AttachmentType
                    .<com.cortes.combat.furfun.HeroState>builder(() -> com.cortes.combat.furfun.HeroState.EMPTY)
                    .serialize(com.cortes.combat.furfun.HeroState.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }
}
