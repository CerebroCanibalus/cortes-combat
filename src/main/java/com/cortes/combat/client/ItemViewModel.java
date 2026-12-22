package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.viewmodel.Channel;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelMotion;
import com.cortes.combat.viewmodel.ViewModelProfile;
import com.cortes.combat.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The one place the viewmodel library touches the game.
 *
 * <p>Everything else in {@code com.cortes.combat.viewmodel} is plain Java that a test can load
 * on its own, and keeping the seam exactly here is what makes that possible: a profile is data,
 * the maths is a function of data, and the only thing left for Minecraft is "read four floats,
 * add them to a pose". The class that does the maths could be lifted into a jar on its own.</p>
 *
 * <h2>Where in the pipeline this lands, and why it is not an event</h2>
 *
 * <p>This used to be a {@code RenderHandEvent} listener, on the strength of a claim that the
 * event "composes around everything vanilla does". The claim survived being written down, being
 * reviewed, and being cited in this file, and it was wrong. Verified against the 1.21.1
 * bytecode:</p>
 *
 * <pre>
 *   renderHandsWithItems:
 *     offset 185  ClientHooks.renderSpecificFirstPersonHand  <- the event fired here
 *     offset 212  renderArmWithItem
 *                    applyItemArmTransform                   <- the hand gets its position
 *                    applyItemArmAttackTransform             <- vanilla's own swing arc
 *                    renderItem
 * </pre>
 *
 * <p>The event fires <b>before the hand has a position</b>. Every offset was therefore applied in
 * a frame where the item was still at the origin, which makes a rotation a rotation about the
 * camera rather than about the player's grip. Composing "around vanilla" turned out to mean
 * composing around the part of vanilla that places the hand, which is the one part that matters.</p>
 *
 * <p>It is now applied at the tail of {@code applyItemArmTransform}, one call before vanilla puts
 * its own swing arc, which is the item's own frame. That needs a mixin, so this feature is no
 * longer mixin free, and the profile's numbers are finally written against the frame they are
 * rendered in. The full account is in {@code ItemInHandRendererMixin}.</p>
 */
public final class ItemViewModel {

    /** The main hand's own profile resolver, so the two hands cannot overwrite each other. */
    private static final ViewModelResolver RESOLVER = new ViewModelResolver();

    /**
     * The swing state of the item in the player's hand.
     *
     * <p>Static for the same reason {@code ClientCombatState} is: it is display state with the
     * lifetime of a client session, it is read once per frame from one place, and it never feeds
     * back into anything the server resolves.</p>
     */
    private static final ViewModelMotion MOTION = new ViewModelMotion();

    /**
     * How many times the mixin seam has actually run.
     *
     * <p>Exists because "nothing happens" has two completely different causes that look identical
     * from the outside: the seam never being reached, or the profile being empty. Three rounds of
     * tuning numbers cannot tell those apart, and neither can staring at a screenshot. A counter
     * turns the first one into a log line, and {@link #debug()} turns the second into a command.</p>
     */
    public static final java.util.concurrent.atomic.AtomicLong FRAMES = new java.util.concurrent.atomic.AtomicLong();

    /**
     * The same counter for the bare-hand seam.
     *
     * <p>Separate because it is a different method in a different branch, and one counter for
     * both would have hidden exactly the bug it exists to catch: the item seam fires, the arm seam
     * never does, and a single total looks healthy.</p>
     */
    public static final java.util.concurrent.atomic.AtomicLong ARM_FRAMES =
            new java.util.concurrent.atomic.AtomicLong();

    // Resolution is cached on two reference compares rather than read per frame. The item
    // reference catches a swap, and the component reference catches a mod rewriting the profile
    // on the same item, which is rare enough that it should not happen and cheap enough that it
    // does not matter if it does. The cache itself lives in {@link ViewModelResolver}, and there
    // is one per hand.

    /** The held item's cooldown last tick, for the edge that means "the guard just broke". */
    private static float lastStagger = 0.0F;

    /** The guard flag last tick, so a change prints one line instead of twenty per second. */
    private static boolean lastGuarding;

    private ItemViewModel() {
    }

    /**
     * One client tick. Advances the swing state.
     *
     * <p>Both resolutions of the same hold, and the reason there are two is the whole reason the
     * camera used to fire on every click. The wind-up wants the raw one so the weapon starts
     * moving on frame one; anything asking whether the swing is a charge wants the thresholded
     * one. One tick count, two readings, computed by the caller from the same number.</p>
     */
    public static void tick(boolean holding, float rawCharge, float chargedRatio, boolean guarding) {
        // **La mezcla de postura avanza por tick, no por frame.** El render la lee, pero el reloj
        // que la apaga es este, el mismo que el resto de la maquina. (o_o)
        if (switchTicks > 0) {
            switchTicks--;
            if (switchTicks == 0) {
                switchFrom = null;
            }
        }
        // The stagger is a vanilla item cooldown and it is already synced, so the client reads it
        // directly instead of waiting for the server to say the guard dropped. Two reasons that
        // matters: the collapse animation has to start on the same tick the guard breaks or it
        // lags the sound by a round trip, and the cooldown's own progress is the length of the
        // animation, which means the two cannot be re-tuned apart.
        float stagger = staggerPercent();
        // The collapse fires on a transition, and the transition rule lives in the motion.
        //
        // It was here before, and it was `stagger < lastStagger`, which is a descending counter:
        // a hundred ticks of cooldown produced a hundred collapses, each one restarting a seven
        // tick bump, which is a constant partial offset held for five seconds. The motion's own
        // timing was correct and bounded the whole time, and the tests were green, because the
        // bug was in the wiring and a component test cannot see wiring.
        MOTION.observeStagger(stagger);
        // The parry's two channels, gated on the weapon actually reading them.
        //
        // Gated HERE and not at the call site, because the call site is where the bug was: the
        // channels are global and the state that drives them is the player's, not the item's, so
        // a sabre that had been parried kept animating whatever came next. The lockout rides
        // BREAK, and the sword reads BREAK for its guard -- so the sword played the sabre's five
        // seconds of "not right now" and the player read it as a guard stuck down.
        //
        // `reads(PARRY)` rather than `isTheSabre`: the question is what the profile can do with
        // the signal, and it stays true if the sabre ever gets a second item.
        LocalPlayer held = Minecraft.getInstance().player;
        ViewModelProfile profile = held == null
                ? ViewModelDefaults.of(WeaponProfile.UNARMED)
                : resolve(held.getMainHandItem());
        boolean parryWeapon = profile.reads(Channel.PARRY);
        if (parryWeapon) {
            // The server's answer, the edge derived from it, and the number it sent is the
            // length the bump lasts. Called from the render-side tick rather than from the packet
            // handler because the packet arrives once and the bump has to keep running for a
            // hundred ticks after it.
            MOTION.observeParry(ClientCombatState.parryActive(), ClientCombatState.parryCooldown());
        } else {
            MOTION.clearParry();
        }
        // Same gate, same reason: the channels are global and the state driving them is the
        // player's, so a sabre's parry used to keep drawing whatever came next. `reads` is the
        // question "can this profile do anything with the signal", not "is this the right item".
        boolean lungeWeapon = profile.reads(Channel.LUNGE);
        if (!lungeWeapon) {
            MOTION.clearLunge();
        }
        // Third gate, third copy of the same rule. The sweep is the first channel a *special*
        // owns, and a special the player cannot throw with the weapon in hand is exactly the case
        // where a leftover channel would be worst: swap from the halberd mid-arc to a sword and
        // the sword would carry the halberd's arc.
        boolean sweepWeapon = profile.reads(Channel.SWEEP);
        if (!sweepWeapon) {
            MOTION.clearSweep();
        }
        // Quinto gate, misma regla: el impacto es del arma que lo causÃ³. Cambiar a un escudo en
        // medio de la sacudida no puede dejar al escudo temblando. (o_o)
        if (!profile.reads(Channel.IMPACT)) {
            MOTION.clearImpact();
        }
        // **El Colimador lee HELD ahora (por la lente), asi que su gate va primero.** Si no, el
        // tick del arcabuz le pisa el canal y el pack del archabuz manda sobre el taladro. (o_o)
        boolean laser = profile.reads(Channel.IGNITE) || profile.reads(Channel.BEAM)
                || profile.reads(Channel.SHATTER) || profile.reads(Channel.INSTALL);
        // Fourth gate. These three are the only channels whose state belongs to an ITEM rather than
        // to the player, so they are the ones where a leftover is most visible: switch from a loaded
        // gun to a sword and the sword is drawn with its flintlock down.
        boolean gun = !laser && (profile.reads(Channel.HELD)
                || profile.reads(Channel.RELOAD) || profile.reads(Channel.SHOOT));
        if (gun) {
            tickArcabuz();
        } else if (!laser) {
            clearArcabuz();
        }
        // **Y el Colimador, con el mismo gate por perfil.** Sus cuatro canales son del arma que
        // los nombra: cambiar a una espada a mitad del haz no puede dejar a la espada vibrando ni
        // con el golpe de rotura pendiente. (o_o)
        if (laser) {
            tickColimador();
        } else {
            clearColimador();
        }
        if (guarding != lastGuarding) {
            trace("guardia " + (guarding ? "ARRIBA" : "abajo")
                    + " stamina=" + ClientCombatState.guardStamina()
                    + "/" + ClientCombatState.guardMax()
                    + " cooldown=" + stagger
                    + " item=" + (Minecraft.getInstance().player == null
                    ? "?" : Minecraft.getInstance().player.getMainHandItem().getItem())
                    + " offset=" + describeOffset());
        }
        lastGuarding = guarding;
        lastStagger = stagger;
        // **The maza's fall, which is its wind-up.** See `ViewModelMotion.targetWindup`: the maza
        // cannot be charged, so its WINDUP track -- the hoist and the tremble -- had nothing that
        // could ever move it, and the fall is what it was written for. It doubles as the meter the
        // design asks for: the cock grows with the bonus, so the player can read how much the swing
        // is worth on the way down. Zero for every weapon but the maza, asked of the profile.
        float fall = held == null ? 0.0F
                : com.cortes.combat.weapon.MaceFall.progressFor(
                        WeaponStats.of(held.getMainHandItem()).profile(), held.fallDistance,
                        com.cortes.combat.attack.MaceAir.airborne(held));
        MOTION.tick(holding, rawCharge, chargedRatio, guarding, stagger,
                parryWeapon && ClientCombatState.parryActive(),
                lungeWeapon && ClientCombatState.lungeActive(),
                fall);
    }

    /**
     * The composed offset for this frame, in one line.
     *
     * <p>Put next to the guard trace because "the pose is not what the reference shows" is two
     * problems wearing one sentence: the numbers are half what they should be, or the seam is
     * applying them twice. One line with the composed pitch and roll tells them apart, and
     * guessing between them from a screenshot cannot.</p>
     */
    private static String describeOffset() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return "sin jugador";
        }
        Offset offset = resolve(player.getMainHandItem())
                .evaluate(input(PARTIAL_TICK.get()));
        return String.format("pitch=%.1f yaw=%.1f roll=%.1f pos=(%.2f,%.2f,%.2f) cero=%s",
                offset.pitch(), offset.yaw(), offset.roll(),
                offset.x(), offset.y(), offset.z(), offset.isZero());
    }

    private static void trace(String message) {
        com.cortes.combat.CombatTrace.client("viewmodel] " + message);
    }

    /**
     * How much of the held item's cooldown is left, 0 when it is ready.
     *
     * <p><b>Zero means ready.</b> {@code getCooldownPercent} returns the fraction remaining and
     * returns zero outright when the item has no cooldown at all. Reading it as "one when ready"
     * is the single mistake that made a guard pose that never appeared: every idle tick counted
     * as fully staggered, so the guard channel was forced to zero sixty times a second and the
     * weapon never left the vanilla pose.</p>
     *
     * <p>Also {@code getCooldownPercent} and not {@code getCooldownPercentage}; verified against
     * the 1.21.1 jar, and the longer name does not exist.</p>
     */
    private static float staggerPercent() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0.0F;
        }
        return player.getCooldowns().getCooldownPercent(player.getMainHandItem().getItem(),
                0.0F);
    }

    /**
     * The strike just resolved on the client.
     *
     * @param charge        how charged the swing was, 0 for a tap. Passed in rather than read
     *                      from the motion so the caller can hand over the same classified
     *                      value the server will use, and the motion the player watches agrees
     *                      with the damage they get
     * @param durationTicks how long this swing lasts, which is the weapon's own attack interval
     *                      clamped. Most of the weight is here and not in the angles
     */
    public static void onStrike(float charge, int durationTicks) {
        MOTION.onStrike(charge, durationTicks);
    }

    /**
     * El servidor confirmÃ³ que el golpe de esta mano ENTRÃ“: arranca la reacciÃ³n de impacto.
     * (o_o)
     *
     * <p><b>Confirmado y no predicho.</b> Es la misma regla que la mira: un arma que sacude en
     * cada click tambiÃ©n sacude contra una pared, y un impacto que miente se aprende a ignorar.
     * SÃ³lo se llama desde el paquete de feedback, con HIT o KILL.</p>
     */
    public static void onImpact() {
        MOTION.onImpact();
        // **Y la linea del cliente, que es la que dice si el golpe entro de verdad.** El servidor
        // imprime `[hit]` cuando manda el paquete; esto imprime que el paquete llego y si el
        // perfil que se esta dibujando tiene un gesto para el. Si no lo tuviera, el gate de
        // `tick` lo borra en el tick siguiente y el arma no se mueve -- indistinguible, desde el
        // log del servidor, de un paquete que nunca llego. (o_o)
        LocalPlayer player = Minecraft.getInstance().player;
        ViewModelProfile profile = player == null ? null : resolve(player.getMainHandItem());
        if (com.cortes.combat.CombatTrace.on()) com.cortes.combat.CortesCombat.LOGGER.info(
                "[impacto] mano=main item={} leeIMPACT={} vacio={}",
                player == null ? "?" : player.getMainHandItem().getItem(),
                profile != null && profile.reads(Channel.IMPACT),
                profile == null || profile.isEmpty());
    }

    /**
     * The halberd's sweep went out, from the right button.
     *
     * <p><b>Called on the press and not from the server's answer</b>, and the reason is the one the
     * whole library is built on: the client predicts in order to draw and the server decides what
     * actually happened. A special's effect is not drawn at a target, so waiting for the round trip
     * would only add latency to a motion the player is going to see either way -- and if the server
     * then refuses the sweep, the arc having happened is <em>true</em>, the player threw it.</p>
     *
     * <p>Named for what happened rather than for which button, because the other two specials have
     * their own entrances: the lunge is driven by the server's own state because it is a body
     * movement, and the parry likewise. A sweep is a weapon moving.</p>
     */
    public static void onSweep() {
        MOTION.onSweep();
    }

    /**
     * The arcabuz's three channels, filled from the fuse state the server sent.
     *
     * <p><b>Read once per tick, beside the other channels, and not from the packet handler.</b> The
     * payload arrives once and says "lit, twenty ticks, loaded"; what the viewmodel needs is a
     * number that stays twenty for twenty ticks and then stops, which is the same reason
     * {@code observeParry} is called from the render-side tick rather than from the packet.</p>
     *
     * <p><b>The gate is the profile, so a gun in the off hand or a sword in the main hand clears
     * all three.</b> These are the only channels whose state belongs to an item rather than to the
     * player, so they are the ones that most need the "can this profile do anything with this
     * signal" question.</p>
     */
    public static void tickArcabuz() {
        // **The client's own countdown, advanced HERE, before anything reads it.** This call is the
        // fix for "the reload animation never appears", and the method it calls
        // (`ArcabuzFuseState#tick`) had **no callers at all** -- the third dead method in this
        // project after the sabre's BREAK and `ViewModelMotion#onReload`.
        //
        // The chain was entirely silent. The server sent `reloadTicks = 50` on the press, the
        // client stored it, and with nothing decrementing it `reloadProgress()` evaluated
        // `1 - 50/50` on every frame until the player let go. The RELOAD channel was therefore
        // pinned at zero for the entire reload, and a channel at zero is indistinguishable from a
        // channel that was never wired up -- which is exactly how it read: "the animation does not
        // happen", rather than "the animation is being told to do nothing".
        //
        // Before the reads, not after: the countdown belongs to the tick that is happening, and
        // every reader below wants the value this tick rather than the one the last one left.
        com.cortes.combat.client.ArcabuzFuseState.tick();
        MOTION.observeLoaded(com.cortes.combat.client.ArcabuzFuseState.isLoaded());
        // **And the reload, which was the arcabuz's only channel with nothing driving it.** The
        // server sends the count and the motion runs off it, so the movement lasts fifty ticks
        // exactly when the player is holding the button for fifty ticks.
        MOTION.observeReloading(com.cortes.combat.client.ArcabuzFuseState.reloadProgress());
        // **The sparks, on the edge and only on the edge.** The fuse going from unlit to lit is
        // already one packet the server sends on the press, and the client was holding the answer
        // in a field it was not reading. Called from here because this is the place that already
        // looks at the fuse every tick, so the effect and the channel it belongs to cannot drift
        // apart by a frame.
        ClientArcabuzShot.sparkIfTheFuseWasJustLit(net.minecraft.client.Minecraft.getInstance());
        MOTION.observeFuse(com.cortes.combat.client.ArcabuzFuseState.isBurning(),
                com.cortes.combat.client.ArcabuzFuseState.fuseTicks());
    }

    /**
     * A weapon that is not the arcabuz forgets all three of its channels.
     *
     * <p><b>The client's own numbers go with them, not just the motion.</b> It used to clear only
     * {@code MOTION}, which left the countdown and the loaded flag sitting in
     * {@link ArcabuzFuseState}: draw the arcabuz, start a reload, swap to a sword and back, and
     * the client would find a reload forty ticks old that the server had long since cancelled.
     * The motion was being reset from a source that still held the answer.</p>
     */
    public static void clearArcabuz() {
        MOTION.clearHeld();
        ArcabuzFuseState.clear();
        ClientArcabuzShot.clear();
    }

    /**
     * El reloj del Colimador, una vez por tick: la prediccion del cebado y el haz, y los dos
     * bordes del cristal. (o_o)
     *
     * <p>Se llama desde {@link #tick} con el mismo gate por perfil que el arcabuz; el avance vive
     * en {@link ColimadorClient}, y aca solo se copia al frame y se disparan los one-shots.</p>
     */
    public static void tickColimador() {
        ColimadorClient.tick(Minecraft.getInstance());
        // **La lente decide si el arma se ve baja o apunta al frente.** Mismo canal HELD que el
        // arcabuz cargado; el cliente lee el saldo del stack que tiene en la mano. (o_o)
        Minecraft mc = Minecraft.getInstance();
        boolean lens = mc != null && mc.player != null
                && com.cortes.combat.platform.WeaponData.colimadorLens(
                        mc.player.getMainHandItem()) > 0;
        MOTION.observeLoaded(lens);
        MOTION.observeColimador(ColimadorClient.ignite(), ColimadorClient.beam());
        if (ColimadorClient.consumeShatter()) {
            MOTION.onColimadorShatter();
        }
        if (ColimadorClient.consumeInstall()) {
            MOTION.onColimadorInstall();
        }
    }

    /** El arma en la mano no es el Colimador: el reloj y los canales vuelven a cero. (o_o) */
    public static void clearColimador() {
        MOTION.clearColimador();
        ColimadorClient.clear();
    }

    /** The swing was abandoned: released, cancelled, or the item changed under us. */
    public static void onCancel() {
        MOTION.onCancel();
    }

    /** The charge the last strike was released with, for the debug readout. */
    public static float releasedCharge() {
        return MOTION.released();
    }

    /** One client tick of the swing clock. */
    public static void tickClock() {
        MOTION.advanceClock();
    }

    /**
     * The frame's interpolation value, read the only way 1.21.1 allows.
     *
     * <p>{@code Minecraft} has no {@code getDeltaTracker()} and no {@code getFrameTime()}. It is
     * {@code getTimer().getGameTimeDeltaPartialTick(false)}, verified against the 1.21.1 jar. The
     * first version of the FOV effect guessed the modern accessor and the compiler said no.</p>
     */
    private static final java.util.function.Supplier<Float> PARTIAL_TICK = () -> {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? 0.0F : mc.getTimer().getGameTimeDeltaPartialTick(false);
    };

    /**
     * Apply the profile to a hand, in the frame the hand is actually drawn in.
     *
     * <p>Called from the tail of {@code ItemInHandRenderer.applyItemArmTransform}, which is where
     * vanilla puts its own swing arc one call later. That is the item's frame: the hand has been
     * moved to {@code ITEM_POS} and a rotation here turns the blade in the player's grip rather
     * than swinging the whole arm around the camera.</p>
     *
     * <p>This replaces a {@code RenderHandEvent} handler, and the replacement is not a
     * preference. That event fires from {@code renderHandsWithItems} at bytecode offset 185;
     * {@code renderArmWithItem}, which is what places the hand, is called at offset 212. So the
     * old seam applied every offset <b>before the hand had a position</b>, where a pitch is a
     * rotation about the camera. Three rounds of playtesting could not make a charged swing feel
     * like a cut and the reason was the frame, not the numbers. Keeping both seams would apply
     * the offset twice, once in each frame, so the old handler is gone rather than disabled.</p>
     *
     * <p><b>La mano, y no un {@code HumanoidArm} adivinado.</b> La version anterior traducÃ­a
     * {@code MAIN_HAND} a {@code RIGHT} y {@code OFF_HAND} a {@code LEFT}, y esa traduccion
     * miente cuando el jugador tiene la mano principal <b>izquierda</b> en las opciones: vanilla
     * dibuja la main con {@code player.getMainArm()} (que seria {@code LEFT}), asi que el
     * viewmodel se aplicaba a la mano equivocada y --peor-- el guardia de
     * {@code arm != player.getMainArm()} lo rechazaba entero: <b>con la mano principal
     * izquierda, el viewmodel no se dibujaba nunca.</b> Preguntar por la mano es la pregunta
     * correcta y no depende de la configuracion del jugador.</p>
     */
    public static void applyInHand(com.mojang.blaze3d.vertex.PoseStack pose,
                                   net.minecraft.world.InteractionHand hand) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        // **El golpe sonico manda sobre el perfil del arma.** Los punos contra el pecho no son la
        // pose del guante mas un desplazamiento, asi que la pose de la habilidad se aplica sola y
        // el perfil no se compone encima. La mano que se dibuja manda el signo: la principal puede
        // ser la izquierda si el jugador lo configuro asi. (o_o)
        net.minecraft.world.entity.HumanoidArm drawnArm =
                hand == net.minecraft.world.InteractionHand.MAIN_HAND
                        ? player.getMainArm()
                        : player.getMainArm().getOpposite();
        if (WardenSonicClient.poseTheHands(pose, drawnArm)) {
            return;
        }
        if (hand == net.minecraft.world.InteractionHand.OFF_HAND) {
            // **La offhand tiene su propio perfil, su propia maquina y el offset ESPEJADO.**
            // Ver `OffhandViewModel`: las mismas animaciones, invertidas.
            OffhandViewModel.apply(pose);
            return;
        }
        applyProfile(pose, player.getMainArm(), false);
    }

    /**
     * The same thing for a bare hand, from the arm's own seam.
     *
     * <p>The design makes the fists chargeable, and a bare hand is the one case where vanilla
     * draws an <b>arm</b> instead of an item and never touches
     * {@code applyItemArmTransform} at all. So the fist is not a variant of the item path, it is
     * a different path, and it needs its own call.</p>
     */
    public static void applyToArm(com.mojang.blaze3d.vertex.PoseStack pose,
                                  net.minecraft.world.entity.HumanoidArm arm) {
        // **Y el brazo desnudo, que es otro camino y tiene el mismo derecho.** Un guantelete es un
        // item, pero la mano sin item tambien puede estar cargando la habilidad si el par se fue a
        // medio camino: la pose no puede depender de como se dibuja la mano. (o_o)
        if (WardenSonicClient.poseTheHands(pose, arm)) {
            return;
        }
        applyProfile(pose, arm, true);
    }

    private static void applyProfile(com.mojang.blaze3d.vertex.PoseStack pose,
                                     net.minecraft.world.entity.HumanoidArm arm,
                                     boolean bareHand) {
        if (!ClientConfig.VIEW_MODEL_MOTION.get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || arm != player.getMainArm()) {
            return;
        }
        // A bare hand must actually BE a bare hand. Reading the off hand here instead would
        // animate the shield when the player is punching with an empty main hand, which is the
        // same mistake as moving the shield during a sword charge.
        boolean mainHandEmpty = player.getMainHandItem().isEmpty();
        if (bareHand != mainHandEmpty) {
            return;
        }
        // **Fuera de combate la mano vacia es vanilla.** El estado "en Combate" es el mismo reloj
        // de la mira reactiva (mirar un objetivo, atacar, minar, un golpe): recien ahi los punos
        // toman la postura y las animaciones de pelea, como el guantelete. (o_o)
        if (mainHandEmpty && !CrosshairPresence.inCombat()) {
            return;
        }
        // **Minar e interactuar son animaciones de vanilla.** Si el swing de vanilla del jugador
        // esta vivo y no es nuestro golpe, el perfil no se aplica: el arco y el vaiven del brazo
        // quedan exactamente como los originales. (^_^)
        float partial = PARTIAL_TICK.get();
        ViewModelInput frame = input(partial);
        boolean ownSwing = frame.bodySwinging()
                || frame.strike() > 0.0F || frame.chop() > 0.0F;
        if (!ownSwing && player.getAttackAnim(partial) > 0.0F) {
            return;
        }
        ViewModelProfile profile = resolve(player.getMainHandItem());
        if (profile.isEmpty()) {
            return;
        }
        // **La postura cambia con una mezcla, no con un salto.** Cuando el modo de un arma con
        // stances cambia, se guarda el perfil anterior y el nuevo se dibuja encima durante unos
        // ticks: el arma se acomoda en vez de teletransportarse entre siluetas. (o_o)
        String mode = com.cortes.combat.platform.ItemStances.modeId(player.getMainHandItem());
        if (mode != null && lastProfile != null && profile != lastProfile) {
            switchFrom = lastProfile;
            switchTicks = SWITCH_BLEND_TICKS;
        }
        lastProfile = profile;
        Offset offset = profile.evaluate(frame);
        if (switchFrom != null && switchTicks > 0) {
            Offset before = switchFrom.evaluate(frame);
            offset = before.lerp(offset, 1.0F - (float) switchTicks / SWITCH_BLEND_TICKS);
        }
        logStanceOnChange(player, mode, profile, offset);
        // **El impacto, sumado aparte del swing.** Only the current weapon's own impact tracks
        // apply, and only while the jolt is alive: a whiff never starts it, so the same swing
        // looks different depending on whether it found something. (o_o)
        float impact = MOTION.impactAt(PARTIAL_TICK.get());
        if (impact > 0.0F && profile.hasImpact()) {
            offset = offset.plus(profile.impactAt(impact, frame.time(), frame.seed()));
        }
        if (!offset.isZero()) {
            ViewModelPose.apply(pose, offset);
        }
        // **Captured after the profile transform, and that ordering is the whole point.**
        //
        // The pose stack at this seam is the weapon's own frame -- the hand has been placed and
        // every rotation that will be drawn has been applied -- so a point in it is a point on the
        // gun that is on screen this frame. Before `apply`, it is the gun vanilla was going to draw,
        // which is not the gun the player is looking at.
        //
        // Captured on both branches, including the all-zero one: a weapon whose offset happens to
        // be zero this frame is still drawn, and where it is drawn is still a fact.
        DRAWN_FRAME.set(pose.last().pose());
        drawnFrameValid = true;
    }

    /**
     * The frame the held weapon was last drawn in, in view space, or {@code false} if it has not
     * been drawn yet.
     *
     * <p><b>This exists because {@code ArcabuzMuzzle}'s own javadoc said it could not be done,
     * and that claim was half right.</b> It said a viewmodel vertex "cannot be read into world
     * space from inside the item renderer at all", which is true of <em>spawning</em> there: a
     * particle wants a level and a frame, and the renderer has neither. What the claim missed is
     * that the two halves can be separated in time. The matrix can be <em>read</em> during the
     * draw and <em>used</em> later on the client's own tick, which is the same
     * arm-then-draw split {@code ClientArcabuzShot} already uses for the shot itself.</p>
     *
     * <p>So the fuse smoke no longer needs a hand-written offset from the camera, which is what put
     * it in the middle of the screen. It needs this matrix.</p>
     *
     * <p><b>A frame old, and that is free.</b> The capture happens during rendering and the spawn
     * happens on a tick, so the worst case is the previous frame's pose -- the same one-frame lag
     * the interpolated channels already have, and invisible on a point that moves with a held
     * weapon.</p>
     *
     * <p>One shared matrix rather than a new one per call, and safe because of who calls it: the
     * render thread reads it on the same frame it wrote it, and {@code #set} copies.</p>
     */
    public static boolean drawnFrameIsValid() {
        return drawnFrameValid;
    }

    /** The matrix {@link #drawnFrameIsValid()} vouches for. Never mutate it from outside. */
    public static org.joml.Matrix4f drawnFrame() {
        return DRAWN_FRAME;
    }

    /** Cleared on a world change, so a fuse cannot be drawn from the last world's last frame. */
    public static void forgetDrawnFrame() {
        drawnFrameValid = false;
    }

    private static final org.joml.Matrix4f DRAWN_FRAME = new org.joml.Matrix4f();

    private static boolean drawnFrameValid;

    /** La mezcla de postura al cambiar de stance: de donde venia, y ticks que le quedan. (o_o) */
    private static final int SWITCH_BLEND_TICKS = 8;
    private static ViewModelProfile switchFrom;
    private static ViewModelProfile lastProfile;
    private static int switchTicks;

    /** El ultimo modo que el CLIENTE leyo del arma, para la linea de {@link #logStanceOnChange}. (o_o) */
    private static String loggedMode;

    /**
     * Una linea por cambio de postura, del lado del CLIENTE. (o_o)
     *
     * <p><b>El par del {@code [stance]} del servidor, y la mitad que faltaba.</b> El servidor ya
     * imprime a que modo fue y que numeros resolvio; lo que no puede imprimir es lo que el
     * cliente <em>ve</em>, y "en el servidor cambia y en el cliente no" es exactamente la
     * pregunta que ninguna de las dos lineas contesta sola. Esta imprime el modo que el cliente
     * LEE del stack, el alcance y el cono que resuelve con el, y la pose de reposo que compone.</p>
     *
     * <p>Los tres casos se distinguen leyendo: si el modo y los numeros coinciden con los del
     * servidor y la pose cambia, el dibujo esta bien y falta verlo; si el modo coincide pero los
     * numeros no, el problema es la capa de balance; y si el modo del cliente es otro, el
     * componente no viajo. Sin esta linea los tres se ven igual desde afuera.</p>
     */
    private static void logStanceOnChange(LocalPlayer player, String mode,
                                          ViewModelProfile profile, Offset offset) {
        if (java.util.Objects.equals(mode, loggedMode)) {
            return;
        }
        loggedMode = mode;
        if (mode == null) {
            // Un arma sin modos: no hay postura que contar.
            return;
        }
        com.cortes.combat.attack.WeaponStats stats =
                com.cortes.combat.attack.WeaponStats.of(player.getMainHandItem());
        String which = profile == ViewModelDefaults.halberdFor("lanza") ? "lanza"
                : profile == ViewModelDefaults.halberdFor("corte") ? "corte" : "otro";
        com.cortes.combat.CortesCombat.LOGGER.info(
                "[stance/cliente] modo={} alcance={}/{}x{} perfil={} reposo=(pitch {} yaw {} roll {})",
                mode,
                stats.reach().distance(), stats.reach().horizontalAngle(),
                stats.reach().verticalAngle(),
                which,
                String.format(java.util.Locale.ROOT, "%.1f", offset.pitch()),
                String.format(java.util.Locale.ROOT, "%.1f", offset.yaw()),
                String.format(java.util.Locale.ROOT, "%.1f", offset.roll()));
    }

    /**
     * The frame's interpolation value, for anything else that renders on the same thread.
     *
     * <p><b>Public porque la offhand lo necesita.</b> La version de este numero es distinta en
     * cada pata ({@code getTimer()} en 1.21.1, {@code getFrameTime()} en 1.20.1) y esta clase ya
     * era la que la tenÃ­a: el viewmodel de la offhand es compartido entre las dos patas, asi
     * que no puede preguntar el numero por su cuenta.</p>
     */
    public static float partialTick() {
        return PARTIAL_TICK.get();
    }

    /**
     * The frame to evaluate, interpolated between the last tick and the next one.
     *
     * <p>This is the difference between a viewmodel and a twenty hertz animation played at sixty
     * frames a second. Without the partial tick the item holds each position for three frames,
     * which the eye reads as a stutter rather than as motion, and the tremble turns into a buzz
     * because its clock only moves twenty times a second. Vanilla interpolates its own swing for
     * the same reason.</p>
     */
    private static ViewModelInput input(float partialTick) {
        return MOTION.snapshot(partialTick, cooldownRunning());
    }

    /**
     * The frame the item is being drawn with, for anything else that has to agree with it.
     *
     * <p><b>Public because the third-person poses read the same three numbers.</b> The charge
     * ratio, the guard ramp and the lunge are already computed and interpolated once per frame for
     * the weapon in the player's hand. A body pose that tracked its own copy of the charge would be
     * a second clock for the same fact, and the day the two disagreed would be a day where the
     * player's arms and their weapon were doing different things.</p>
     *
     * <p>Public and not package private because the reader is in another package, and the
     * alternative -- a setter that pushes the values down -- is the same coupling with more
     * ceremony.</p>
     */
    public static ViewModelInput frame() {
        return input(PARTIAL_TICK.get());
    }

    /**
     * The charge a swing is currently at, whether it is being wound up or following through.
     *
     * <p>One value for the FOV and one for the viewmodel, because they have to agree: a FOV that
     * closes for a charge the item did not show, or an item that winds up for a charge the FOV
     * ignored, is worse than having neither. They are not two values kept in step by hand, though.
     * Both read this one, in the same frame, with the partial tick in it, so they cannot drift.
     *
     * <p>Classified, never the swing's amplitude and never the raw hold. Those were what this read
     * at one point or another, and each time the camera moved on every ordinary tap in the game:
     * the amplitude has a floor so a tap still swings, and the raw hold exists so the wind-up
     * starts on frame one. Neither of those is a statement about whether a swing is a charge.</p>
     */
    public static float currentCharge() {
        return MOTION.currentCharge();
    }

    /**
     * {@link #currentCharge()} part way through a frame, for anything that runs per frame.
     *
     * <p>The charge only moves on the tick, so a reader that wants a curve has to interpolate
     * between the last two ticks itself, and a reader that forgets is the reason the FOV used to
     * step twenty times a second.</p>
     */
    public static float chargeAt(float partialTick) {
        return MOTION.chargeAt(partialTick);
    }

    /**
     * The arcabuz's recoil, interpolated exactly the way the charge is.
     *
     * <p><b>Exposed as a channel and not read from the fuse state.</b> The recoil is four ticks
     * that started when the fuse went out; the fuse state knows whether a fuse is burning and
     * knows nothing about whether the recoil is still running. The motion knows, and it is also
     * what is drawing the weapon on the same frame -- so the field of view and the barrel read one
     * number on one frame and cannot come apart by a tick.</p>
     */
    public static float recoilAt(float partialTick) {
        return MOTION.shootAt(partialTick);
    }

    /** The charge the last strike was classified as: 0 for a tap. Not the amplitude. */
    public static float classifiedCharge() {
        return MOTION.classifiedCharge();
    }

    /**
     * How much of the hard cooldown is still running.
     *
     * <p>Counting the cooldown rather than the readiness, because a channel whose resting value
     * is one is a channel whose tracks need a special case, and a profile that shifts the item
     * while the player stands still is a weapon slowly drifting off the vanilla pose.</p>
     */
    private static float cooldownRunning() {
        return 1.0F - ClientCombatState.cooldownRatio();
    }

    /**
     * True when the weapon in hand owns its swing, so the caller knows to skip the local
     * {@code player.swing} that would otherwise play a second, smaller swing underneath.
     *
     * <p>The server still swings, so other players see the vanilla arm animation: first person
     * gets the real viewmodel and third person gets vanilla until the framework grows a
     * third-person story.</p>
     */
    public static boolean ownsSwing(ItemStack stack) {
        return resolve(stack).ownsSwing();
    }

    /**
     * DELETED ON PURPOSE. It was the un-interpolated version of {@link #input(float)}, built from
     * the motion's per-tick accessors, and nothing called it -- but it had the right name and the
     * wrong arithmetic, which is exactly how a twenty-hertz staircase gets reintroduced by
     * somebody who does not remember there was a reason for the other one.
     *
     * <p>Every frame reads {@code snapshot(partialTick, ...)}. There is no second way in.</p>
     */

    /**
     * The profile for an item, in two layers.
     *
     * <p>Our own component, then the default for the weapon profile. Deliberately not the full
     * four-layer resolver that {@code WeaponStats} uses: the outer two layers there are an
     * override file and the derivation from an item's attack attributes, and both of those exist
     * to answer "how hard does this hit". A viewmodel has no such question to answer, and
     * deriving one from damage numbers would be inventing a look nobody asked for.</p>
     *
     * <p><b>La cache es de esta mano.</b> La offhand tiene la suya ({@link OffhandViewModel}),
     * y el motivo es el mismo que el de no compartir el reloj del swing: una cache de un solo
     * item hace que el arma de la izquierda y la de la derecha se pisen, y la que se resolvio
     * al final le gana a la otra.</p>
     */
    private static ViewModelProfile resolve(ItemStack stack) {
        return RESOLVER.resolve(stack);
    }

    /**
     * One line that answers "is the viewmodel running at all", for {@code /cc viewmodel}.
     *
     * <p>Three rounds of playtesting were spent changing numbers while the real question was
     * whether the pipeline ran at all, and neither of us could see it. Everything here is
     * knowable from a single command, printed while the player is mid charge, so the next bug
     * report about "nothing happens" comes with the answer attached instead of with a guess.</p>
     *
     * <p>The order matters: the profile first, because an empty profile explains every other
     * symptom at once. The composed offset last, because that is the thing that actually moves
     * the item and the only number that proves the seam is live.</p>
     */
    public static String debug() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return "sin jugador";
        }
        ItemStack stack = player.getMainHandItem();
        ViewModelProfile profile = resolve(stack);
        ViewModelInput frame = input(PARTIAL_TICK.get());
        Offset offset = profile.evaluate(frame);

        return String.format(
                "item=%s perfil=%s vacio=%s ownsSwing=%s ESTADO=%s | windup=%.2f strike=%.2f "
                        + "recover=%.2f rotura=%.2f guard=%.2f holding=%s carga=%.2f | "
                        + "caida=%.2f aire=%s | "
                        + "offset=(%.3f, %.3f, %.3f | %.1f, %.1f, %.1f) cero=%s",
                stack.getItem().getDescription().getString(),
                profile == ViewModelProfile.NONE ? "NONE" : "ok",
                profile.isEmpty(),
                profile.ownsSwing(),
                com.cortes.combat.viewmodel.ViewModelState.of(frame).label(),
                frame.windup(), frame.strike(), frame.recover(),
                frame.guardBreak(), frame.guard(),
                frame.holding(), currentCharge(),
                // **The fall, printed because "the animation does not appear" is two bugs wearing
                // one sentence**: the client's `fallDistance` never moving, or the channel being
                // driven and the profile not drawing it. One number tells them apart.
                player.fallDistance, com.cortes.combat.attack.MaceAir.airborne(player),
                offset.x(), offset.y(), offset.z(),
                offset.pitch(), offset.yaw(), offset.roll(),
                offset.isZero());
    }

    /**
     * The pose math itself lives in {@link ViewModelPose}, because the off hand applies it too
     * and two copies of the same quaternion arithmetic are two copies that can drift apart.
     */
}
