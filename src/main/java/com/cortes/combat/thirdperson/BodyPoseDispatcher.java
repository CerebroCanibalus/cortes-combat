package com.cortes.combat.thirdperson;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.guard.GuardStats;
import com.cortes.combat.client.CrosshairPresence;
import com.cortes.combat.client.ItemViewModel;
import com.cortes.combat.client.RemotePoseStates;
import com.cortes.combat.client.PackPose;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.pose.PoseSolver;
import com.cortes.combat.pose.PoseState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;

/**
 * Holds the third-person pose for every player on screen and hands the mixin a frame of it.
 *
 * <p><b>Two poses, not one, and that is the whole bug this class was rewritten for.</b> The first
 * version kept a single static pose, filled it on the client tick, and the mixin read that same
 * value on every one of the sixty frames a second. So the torso moved at twenty hertz inside a
 * sixty frames a second renderer, and the playtest said "there is no interpolation, it goes in raw
 * frames" -- which is exactly what a twenty hertz animation looks like when everything around it is
 * smooth.</p>
 *
 * <p>It is the same mistake the viewmodel library was built to avoid: state on the tick, frame by
 * {@code snapshot(partialTick)}. The one difference from over there is that the model is drawn once
 * per frame with no partial tick handed to it, so the partial tick is read here from the same
 * timer the viewmodel reads.</p>
 *
 * <p><b>Still only the local player is asked, and the reason has changed.</b> Other players are
 * animated by vanilla from the server's {@code player.swing()}, so the charge and the guard are
 * not visible on them. The old version of this file called that deliberate and quoted the choice;
 * it was not a choice, it was a consequence of the pose being computed from things that only the
 * local player has.</p>
 *
 * <p><b>That consequence is gone.</b> {@link #poseFor} now asks the world four questions -- the
 * weapon, its charge, whether the main hand is a vanilla shield, and the guard -- and hands them to
 * {@link PoseSolver}, which is a pure function of a value. So the pose can be computed for anybody
 * whose state has been received, and what is still missing is the payload that receives it, not the
 * arithmetic. The {@code Map} was already keyed by {@code UUID} for exactly that.</p>
 */
public final class BodyPoseDispatcher {

    /** Where the pose was on the previous tick. What the current one is interpolated away from. */
    private static final Map<UUID, BodyPose> PREVIOUS = new HashMap<>();

    /** Where the pose is now. Read once a tick. */
    private static final Map<UUID, BodyPose> CURRENT = new HashMap<>();

    /** Ticks del culatazo de la ballesta en tercera persona. (o_o) */
    private static final int CROSSBOW_RECOIL_TICKS = 6;
    private static int crossbowRecoil;
    private static boolean crossbowWasCharged;

    /** Ticks del envion del tridente tras soltar el tiro. (o_o) */
    private static int spearThrowTicks;
    private static boolean spearWasUsing;

    private BodyPoseDispatcher() {
    }

    /**
     * The pose for one player at a point inside the frame.
     *
     * <p><b>Two sources, and which one is decided by asking whether this is us.</b> The local
     * player is posed from {@code ItemViewModel}'s own frame, which is the client's prediction and
     * is right up to the tick. Everybody else is posed from what the server told us about them, run
     * through the same solver by the same clock, so the pose is the pose and only the lag differs.
     *
     * <p>Before this there was one source and the other players had none, which is why the javadoc
     * of this class used to quote the limitation as a decision.</p>
     *
     * @param partialTick 0 at the start of the tick, approaching 1 at the end
     */
    public static BodyPose snapshot(AbstractClientPlayer player, float partialTick) {
        if (player == null) {
            return BodyPose.NONE;
        }
        if (player != Minecraft.getInstance().player) {
            return RemotePoseStates.snapshot(player.getId(), partialTick);
        }
        BodyPose now = CURRENT.get(player.getUUID());
        if (now == null || now.isZero()) {
            return BodyPose.NONE;
        }
        BodyPose before = PREVIOUS.getOrDefault(player.getUUID(), BodyPose.NONE);
        if (before.isZero()) {
            // First frame of a pose that just appeared. Interpolating from nothing would drag the
            // arm out of the model over one frame, which is its own kind of artefact.
            return now;
        }
        return before.lerp(now, partialTick);
    }

    /**
     * Whether this weapon draws its own swing, and vanilla's must be cancelled.
     *
     * <p><b>The gate is the viewmodel profile and not "is this a mod weapon".</b> The local player's
     * swing arrives anyway, because the SERVER calls {@code player.swing()} on every accepted swing
     * and that syncs down to its owner. {@code ItemViewModel#ownsSwing} exists so the client does
     * not send a second one -- but it only stops the client sending, not the server having sent.</p>
     *
     * <p>So a vanilla axe, which has no profile and therefore {@code ownsSwing == false}, still
     * arrives with {@code attackTime} set and must keep swinging. Gating on "is it ours" instead
     * would take the swing away from six vanilla weapons.</p>
     */
    public static boolean ownsSwing(AbstractClientPlayer player) {
        if (player == null) {
            return false;
        }
        return ItemViewModel.ownsSwing(player.getMainHandItem());
    }

    /**
     * Si el arma en la mano esta dibujando AHORA su propio golpe (el reloj del cuerpo o los
     * canales viejos). (o_o)
     *
     * <p><b>Solo entonces se cancela el golpe vanilla del modelo.</b> Antes se cancelaba para
     * toda arma con perfil, y eso se llevaba tambien la animacion vanilla de minar un bloque y
     * de interactuar: el brazo quedaba quieto en tercera persona aunque el servidor mandara el
     * swing. Cuando el golpe vanilla viene de minar o de usar algo, se deja pasar tal cual. (^_^)</p>
     */
    public static boolean drawingOwnSwing(AbstractClientPlayer player) {
        if (player == null || !ownsSwing(player)) {
            return false;
        }
        if (player != Minecraft.getInstance().player) {
            return RemotePoseStates.drawingOwnSwing(player.getId());
        }
        ViewModelInput frame = ItemViewModel.frame();
        return frame.bodySwinging() || frame.strike() > 0.0F || frame.chop() > 0.0F;
    }

    /**
     * How far the guard is up, 0..1, for the mixin to know whether to write the arm or add to it.
     *
     * <p>Zero for a shield: vanilla's raised shield already has an arm and we leave it entirely
     * alone, which is the exclusion the viewmodel makes too.</p>
     */
    public static float guardAmount(AbstractClientPlayer player) {
        if (player == null || player.getMainHandItem().is(net.minecraft.world.item.Items.SHIELD)) {
            return 0.0F;
        }
        return ItemViewModel.frame().guard();
    }

    /**
     * Recompute the local player's pose. Called once per client tick.
     *
     * <p>Reads the viewmodel's own frame rather than tracking anything of its own. The charge
     * ratio, the guard ramp, the lunge and the sweep are already computed and interpolated for the
     * item in the player's hand; a second clock for the same values would be a second thing to keep
     * in step, and the day they disagreed would be a day where the body and the weapon disagreed
     * about what the player was doing.</p>
     */
    public static void tick(AbstractClientPlayer local) {
        if (local == null) {
            PREVIOUS.clear();
            CURRENT.clear();
            crossbowRecoil = 0;
            crossbowWasCharged = false;
            spearThrowTicks = 0;
            spearWasUsing = false;
            return;
        }
        tickCrossbowRecoil(local);
        tickSpearThrow(local);
        UUID id = local.getUUID();
        BodyPose pose = poseFor(local);

        // Whatever the pose was last tick is where this one starts from. Always, including when
        // this tick's pose is zero -- otherwise a pose that is ending would snap on its last tick
        // instead of coming back down over one frame.
        PREVIOUS.put(id, CURRENT.getOrDefault(id, BodyPose.NONE));

        if (pose.isZero()) {
            CURRENT.remove(id);
            PREVIOUS.remove(id);
        } else {
            CURRENT.put(id, pose);
        }
    }

    /**
     * El disparo de la ballesta: cargada -> descargada en un tick de cliente. (o_o)
     *
     * <p>La ballesta no tiene perfil de viewmodel, asi que su pose de apuntar es la de vanilla;
     * lo unico que hay que detectar es el borde del disparo para el culatazo. Se guarda la
     * transition y se apaga si se cambia de item. (^_^)</p>
     */
    private static void tickCrossbowRecoil(AbstractClientPlayer local) {
        ItemStack stack = local.getMainHandItem();
        if (!(stack.getItem() instanceof net.minecraft.world.item.CrossbowItem)) {
            crossbowWasCharged = false;
            crossbowRecoil = 0;
            return;
        }
        if (crossbowRecoil > 0) {
            crossbowRecoil--;
        }
        boolean charged = net.minecraft.world.item.CrossbowItem.isCharged(stack);
        if (crossbowWasCharged && !charged) {
            crossbowRecoil = CROSSBOW_RECOIL_TICKS;
        }
        crossbowWasCharged = charged;
    }

    /** El borde de soltar el tridente: del boton sostenido al envion del tiro. (o_o) */
    private static void tickSpearThrow(AbstractClientPlayer local) {
        if (spearThrowTicks > 0) {
            spearThrowTicks--;
        }
        boolean using = local.isUsingItem()
                && local.getUseItem().getUseAnimation() == UseAnim.SPEAR;
        if (spearWasUsing && !using) {
            spearThrowTicks = BodyPoses.TRIDENT_THROW_TICKS;
        }
        spearWasUsing = using;
    }

    private static BodyPose poseFor(AbstractClientPlayer local) {
        ItemStack stack = local.getMainHandItem();
        WeaponStats stats = WeaponStats.of(stack);
        float lookYaw = net.minecraft.util.Mth.wrapDegrees(local.getYRot() - local.yBodyRot);
        // **Al cargar el tiro del tridente: brazo por encima de la cabeza como vanilla
        // (`THROW_SPEAR`), un poco mas atras; y un envion corto al soltarlo. (o_o)
        if (local.isUsingItem() && local.getUseItem().getUseAnimation() == UseAnim.SPEAR) {
            return BodyPoses.tridentAim(local.getXRot(), lookYaw);
        }
        if (spearThrowTicks > 0) {
            return BodyPoses.tridentThrow(BodyPoses.tridentThrowProgress(spearThrowTicks));
        }
        // **La postura activa decide la silueta tambien en tercera persona.** Sin esto el brazo
        // usaba siempre el perfil del corte y la lanza se dibujaba como un hachazo. (o_o)
        String stanceMode = com.cortes.combat.platform.ItemStances.modeId(stack);
        com.cortes.combat.viewmodel.ViewModelProfile viewmodel = stanceMode != null
                ? com.cortes.combat.viewmodel.ViewModelDefaults.halberdFor(stanceMode)
                : com.cortes.combat.client.PackPose.profileFor(stack, stats.profile());

        // **Four reads out of the world, and then nothing.**
        //
        // The main hand's weapon and its charge profile, whether the main hand is a vanilla
        // shield, and the guard the two hands together are worth. Those are the four facts that
        // cannot be derived, and each one is asked of the game exactly once.
        //
        // Everything after this -- which swing, whether the weapon is shouldered, whether the
        // parry reaches the body, whether the guard is ours to write -- is `PoseSolver's, and it
        // is there because it was testable nowhere: this method used to hold all of it inline,
        // which meant a hundred lines of gating no test could reach and the only verification was
        // a playtest. The parry was already missed once exactly that way, and a gate left out of
        // a rewrite renders a weapon whose arm does not move without failing anything.
        // **La segunda mano sale de la misma tabla que el resto de las manos.** El Colimador
        // no tiene perfil de arma, asi que la pregunta va por la clase de item (Hands.policyOf)
        // y no por el molde. (o_o)
        boolean twoHanded = com.cortes.combat.core.weapon.HandRules.isTwoHanded(
                com.cortes.combat.hands.Hands.policyOf(stack));
        BodyPose main = PoseSolver.body(new PoseState(
                stats.profile(),
                stats.charge(),
                GuardStats.best(local).profile(),
                stack.is(Items.SHIELD),
                ItemViewModel.frame(),
                // La pose del pack si el arma en mano nombra una que exista; si no, el
                // perfil del molde. Misma puerta que la primera persona, para que la mano
                // y el brazo no cuenten dos historias distintas. (⌒‿⌒)
                viewmodel,
                twoHanded,
                local.getXRot(),
                lookYaw,
                stanceMode,
                CrosshairPresence.inCombat()));
        // **La ballesta recien disparada**: mantiene el hombro a la mirada y suma el culatazo
        // durante los ticks del reloj. (^_^)
        if (crossbowRecoil > 0
                && stack.getItem() instanceof net.minecraft.world.item.CrossbowItem) {
            float how = Math.max(0.0F, Math.min(1.0F,
                    crossbowRecoil / (float) CROSSBOW_RECOIL_TICKS));
            return BodyPoses.aiming(how, local.getXRot(), lookYaw)
                    .plus(BodyPoses.recoil(how));
        }
        // **El arco en reposo, en las dos manos.** Mientras se tensa manda la pose vanilla
        // BOW_AND_ARROW (PoseSolver ya no la pisa); quieto, el jugador lo sostiene con las dos
        // manos como antes. (o_o)
        if (stack.getItem() instanceof net.minecraft.world.item.BowItem
                && !local.isUsingItem()) {
            return BodyPoses.bowHold(local.getXRot(), lookYaw);
        }
        // **El golpe sonico REEMPLAZA la pose del cuerpo.** Los dos punos al pecho y los brazos
        // abiertos usan las dos manos y el torso: sumarlos a la pose del arma (que en los guantes
        // es un puno normal) daria un cuerpo con dos intenciones a la vez. Misma regla que el
        // duelo aplica con `withLeftArm`. (o_o)
        BodyPose sonic = com.cortes.combat.client.WardenSonicClient.bodyPose();
        if (!sonic.isZero()) {
            return sonic;
        }
        // **Y el brazo izquierdo, que es del arma de la izquierda.** El duelo: la otra mano
        // tiene su propio reloj y su propia carga, y su pose se escribe en el brazo que la
        // sostiene. Se REEMPLAZA y no se suma, porque la contribucion de "el otro brazo" de
        // la main (unos -52 grados de un brazo que no esta haciendo nada) y la del duelo
        // sumarian mas alla de la vertical.
        BodyPose offhand = com.cortes.combat.client.OffhandViewModel.bodyPose();
        return offhand.isZero()
                ? main
                : main.withLeftArm(offhand.weaponArmOnTheLeftArm());
    }

    /**
     * Cuanto del tajo de la azada hay que dibujar: 0 en reposo, 1 en el tajo. (o_o)
     *
     * <p>Sale del reloj del cuerpo (windup + strike) y no de la pose: la pose tambien se mueve
     * con la mirada y el reposo de dos manos, y leer de ahi confundiria "mirar arriba" con
     * "estar golpeando". (o_o)</p>
     */
    public static float hoeSlashAmount(AbstractClientPlayer player) {
        if (player == null) {
            return 0.0F;
        }
        if (player != Minecraft.getInstance().player) {
            return RemotePoseStates.hoeSlashAmount(player.getId());
        }
        ViewModelInput frame = ItemViewModel.frame();
        return HoeHold.slashAmount(
                Math.max(frame.bodyWindup(), frame.windup()),
                Math.max(frame.bodyStrike(), frame.strike()));
    }

    /** Drops a player, so a disconnect does not leak two entries. */
    public static void forget(UUID id) {
        PREVIOUS.remove(id);
        CURRENT.remove(id);
    }

    public static void clear() {
        PREVIOUS.clear();
        CURRENT.clear();
        spearThrowTicks = 0;
        spearWasUsing = false;
    }

    /** How many players have a pose. For the debug readout. */
    public static int size() {
        return CURRENT.size();
    }
}
