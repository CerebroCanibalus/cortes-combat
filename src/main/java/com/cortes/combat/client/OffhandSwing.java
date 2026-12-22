package com.cortes.combat.client;

import com.cortes.combat.attack.AttackTiming;
import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.net.OffhandSwingPayload;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * The swing of the off hand: the second weapon of a duel.
 *
 * <p><b>Su propia maquina, y no la del swing principal.</b> La maquina de la main tiene sus
 * estados (holding, ticks, readyAtTick, el objetivo recordado) y todas las reglas que se
 * ganaron en diez rondas de playtest. Meterle una segunda mano dentro seria meter una segunda
 * opinion en un archivo que ya funciona: esta clase tiene sus estados, y comparte con la otra
 * las <em>puertas</em>, que son las que importan.</p>
 *
 * <p><b>Lo que hace y lo que no hace.</b> Hace lo que el swing de la main hace menos el
 * viewmodel (que es de la main), el press buffer y el auto-repeticion (que son del boton
 * principal). El server resuelve el golpe entero: el dano, el cono y la carga son los del
 * server, como siempre.</p>
 *
 * <p><b>La puerta que decide si esto existe: el item de la offhand tiene que ser un ARMA.</b>
 * Un bloque, una antorcha o un escudo ahi no atacan nunca, ni en el cliente ni en el server --
 * y el server lo vuelve a preguntar, porque el server es el que cobra el dano.</p>
 */
public final class OffhandSwing {

    /** The press was ours and the click must not reach vanilla. */
    private static boolean claimed;

    /** A swing is open. */
    private static boolean holding;

    /** How many ticks the button has been down. */
    private static int predictedTicks;

    /** The target the press found, remembered for the release's fallback. */
    private static int swingTargetId = OffhandSwingPayload.NO_TARGET;

    /** The tick the off hand may swing again. */
    private static int readyAtTick;

    /** The client's clock. */
    private static int tick;

    private OffhandSwing() {
    }

    /**
     * Whether the last press was claimed by this system.
     *
     * <p><b>La misma palabra que la maquina de la main</b> ({@code SwingInputHandler.claim}):
     * el mixin que cancela el ataque de vanilla pregunta una sola cosa, y esta clase responde
     * la suya.</p>
     */
    public static boolean claim() {
        return claimed;
    }

    /** Whether a swing of the off hand is open right now. */
    public static boolean holding() {
        return holding;
    }

    /**
     * The charge of the off hand, as the player sees it.
     *
     * <p><b>El threshold, no la amplitud.</b> Es el mismo numero que el server va a cobrar
     * (la cuenta es una sola para las dos manos, {@code AttackTiming#chargeRatioFor}), asi que
     * lo que el jugador ve y lo que le pegan son la misma cosa.</p>
     */
    public static float predictedRatio() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 0.0F : predictedRatio(player);
    }

    /** The charge of the off hand, for a player who is already in hand. */
    public static float predictedRatio(LocalPlayer player) {
        if (player == null || !holding) {
            return 0.0F;
        }
        // **En un duelo no hay carga**, igual que en la main: la misma puerta del server. (^_^)
        ChargeProfile charge = WeaponStats.chargeFor(player, player.getOffhandItem());
        return AttackTiming.chargeRatioFor(predictedTicks,
                AttackTiming.effectiveFullChargeTicks(charge.fullChargeTicks(),
                        WeaponStats.hasteLevelOf(player)),
                charge.canCharge());
    }

    /**
     * The raw hold progress, 0..1: what the wind-up reads.
     *
     * <p><b>La otra resolucion del mismo boton.</b> El wind-up quiere el crudo (el arma tiene
     * que empezar a moverse en el frame uno, que es lo que le dice al jugador que el server
     * escucho el click) y el canal de la carga quiere el thresholded. Son dos lecturas de una
     * sola cuenta, y el wind-up de la offhand no puede usar el numero de la main.</p>
     */
    public static float rawRatio() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !holding) {
            return 0.0F;
        }
        ChargeProfile charge = WeaponStats.chargeFor(player, player.getOffhandItem());
        int full = AttackTiming.effectiveFullChargeTicks(charge.fullChargeTicks(),
                WeaponStats.hasteLevelOf(player));
        if (full <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, (float) predictedTicks / (float) full);
    }

    /**
     * Open a swing of the off hand.
     *
     * <p><b>Las mismas puertas que el swing de la main, en el mismo orden.</b> Sin jugador, sin
     * pantalla, sin espectador, sin item en uso: un click en un menu no es un ataque. Y la
     * primera de todas: <b>que lo que hay en la offhand sea un arma.</b></p>
     */
    public static void press(Minecraft mc) {
        claimed = false;
        holding = false;
        swingTargetId = OffhandSwingPayload.NO_TARGET;
        // **La carga de la MAIN se abandona: solo un arma carga a la vez.** El General lo pidio
        // asi, y es lo que hace falta para que la barra de siempre (una sola) pueda mostrar la
        // carga que esta pasando, sea de la main o de la offhand.
        SwingInputHandler.abandon("carga de la offhand");
        if (!com.cortes.combat.client.SyncedSettings.combatRework()) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isSpectator() || player.isUsingItem()) {
            return;
        }
        if (mc.screen != null) {
            return;
        }
        // **La segunda mano tambien es un ataque.** En un duelo el boton secundario mueve la
        // izquierda, y esa mira tiene que encenderse igual que con la principal. (^o^)
        CrosshairPresence.onSwing();
        if (!DuelInput.offhandCanAttack(player)) {
            return;
        }
        // A ranged weapon in the off hand is vanilla's business, like in the main hand.
        if (CombatAim.isRanged(player.getOffhandItem())) {
            return;
        }
        // A thing under the crosshair that is not alive is vanilla's click, whole. The same rule
        // the main hand's swing applies, and for the same reason: a frame is not a body.
        if (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult pointed
                && !(pointed.getEntity() instanceof LivingEntity)) {
            return;
        }
        if (!ready()) {
            return;
        }
        // **Aqui NO hay escape de minado.** El boton derecho de un duelo no mina: es el ataque de
        // la offhand, y la regla del reparto es "atacar antes que interactuar". Copiar el
        // `isOnBlock` de la maquina de la main dejaba el golpe de la izquierda sin abrir cada vez
        // que la mira tocaba un bloque -- o sea, casi siempre -- y el reporte fue exacto: "la
        // espada de la offhand solo pega si tengo un objetivo golpeable". (o_o)
        Optional<Entity> target = findTarget(player);
        holding = true;
        predictedTicks = 0;
        swingTargetId = target.map(net.minecraft.world.entity.Entity::getId)
                .orElse(OffhandSwingPayload.NO_TARGET);
        claimed = true;
        // **Solo cuando el swing de la izquierda es de verdad.** Antes del escape de minado
        // no se puede saber, y minar no enciende las barras. (o_O)
        HudActivity.attack();
        CombatPackets.sendToServer(new OffhandSwingPayload(OffhandSwingPayload.NO_TARGET, true));
    }

    /**
     * Close the swing of the off hand and send the hit.
     *
     * <p><b>El release es donde el golpe cae</b>, igual que en la main: el objetivo es donde
     * el jugador estaba mirando cuando se decidio, y la carga es la que el server conto.</p>
     */
    public static void release(Minecraft mc) {
        // **El veredicto del press muere con el boton.** Es de un solo tick, como el de la main:
        // dejarlo prendido hacia que `SwingInputHandler.claim()` devolviera OURS en cada click
        // izquierdo siguiente y `MinecraftAttackMixin` cancelara `startAttack`, o sea que picar
        // con un solo click dejaba de empezar (solo andaba sosteniendo el boton). (o_o)
        claimed = false;
        if (!holding) {
            return;
        }
        // **La carga se lee ANTES de cerrar el swing.**
        //
        // <p>`predictedRatio` devuelve cero cuando no hay un swing abierto, asi que leerla
        // despues de `holding = false` daba cero <b>siempre</b>: cada golpe de la offhand era
        // un tap para el cliente, aunque el server cobrara la carga completa y el jugador
        // recibiera el dano de una carga. Es el mismo bug que la main ya pago ("la
        // clasificacion se lee con `holding` todavia true"), y aqui nadie lo habiaTodavia
        // notado porque la offhand todavia no dibujaba nada: el numero estaba mal y no se
        // veia.</p>
        float charge = predictedRatio();
        holding = false;
        LocalPlayer player = mc.player;
        if (player == null) {
            predictedTicks = 0;
            return;
        }
        predictedTicks = 0;
        readyAtTick = tick + interval(player);
        int targetId = resolveTargetId(player);
        CombatPackets.sendToServer(new OffhandSwingPayload(targetId, false));
        // **El viewmodel de la offhand, con el MISMO numero que la main.** La misma
        // clasificacion (el threshold que cobra el server), la misma maquina y el offset
        // espejado: la izquierda corta al lado contrario que la derecha.
        OffhandViewModel.onStrike(charge, interval(player));
        // El brazo de vanilla, y solo cuando el perfil no dibuja su propio golpe: las dos
        // animaciones una encima de la otra son el bug que este proyecto ya pago una vez.
        if (!OffhandViewModel.ownsSwing(player.getOffhandItem())) {
            player.swing(InteractionHand.OFF_HAND);
        }
    }

    /** The tick, for the charge counter and the clock. */
    public static void tick() {
        tick++;
        if (holding) {
            predictedTicks++;
        }
        // **Y el viewmodel de la offhand, con su propio reloj.** La maquina de la main y la
        // de la offhand son dos relojes, y el de la izquierda lleva la carga de la izquierda.
        OffhandViewModel.tick();
        // **El veredicto de un press vive UN tick, igual que el de la main.** Se limpia aca, que
        // corre despues de `Minecraft.tick` (el Post del cliente), y no al empezar: el
        // `startAttack` del mismo tick lo tiene que ver. Asi un click de la offhand no le cancela
        // el picado al siguiente click izquierdo. (⌒‿⌒)
        claimed = false;
    }

    /** Forget everything, for a world change or a logout. */
    public static void reset() {
        claimed = false;
        holding = false;
        predictedTicks = 0;
        swingTargetId = OffhandSwingPayload.NO_TARGET;
        readyAtTick = 0;
        OffhandViewModel.onCancel();
    }

    /**
     * Drops the off hand's open swing.
     *
     * <p><b>La carga de la main se queda con el boton.</b> Con una sola carga a la vez, el
     * boton que se acaba de apretar se queda con la carga y la otra se abandona. Sin esto, el
     * HUD tendria dos barras con vida y la de la main seria la de un golpe que ya no
     * existe.</p>
     */
    public static void abandon(String reason) {
        claimed = false;
        if (!holding) {
            return;
        }
        holding = false;
        predictedTicks = 0;
        swingTargetId = OffhandSwingPayload.NO_TARGET;
        // **El wind-up de la izquierda se cae con el.** El otro boton se queda con la carga, y
        // el arma de la izquierda tiene que dejar de levantarse.
        OffhandViewModel.onCancel();
    }

    /** Whether the off hand may swing again. */
    private static boolean ready() {
        return tick >= readyAtTick;
    }

    /** The off hand's own tempo, with the duel penalty already in it. */
    private static int interval(LocalPlayer player) {
        return WeaponStats.offhandAttackInterval(player);
    }

    /** The target, with the off hand's own cone. */
    private static Optional<Entity> findTarget(LocalPlayer player) {
        return ConeTargeting.findTarget(player, com.cortes.combat.attack.MaceAir.reachFor(
                WeaponStats.of(player.getOffhandItem()), player));
    }

    /**
     * The target at the moment of the release, with the coyote fallback.
     *
     * <p><b>El mismo contrato que el swing de la main</b>: el escaneo fresco es la pregunta
     * estricta y va primero; solo si no encuentra nada se pregunta al recuerdo, y solo contra el
     * cono con holgura. El server vuelve a chequear el cono estricto cuando llega.</p>
     */
    private static int resolveTargetId(LocalPlayer player) {
        Optional<Entity> fresh = findTarget(player);
        if (fresh.isPresent()) {
            swingTargetId = fresh.get().getId();
            return swingTargetId;
        }
        if (swingTargetId != OffhandSwingPayload.NO_TARGET
                && player.level().getEntity(swingTargetId) instanceof LivingEntity remembered
                && ConeTargeting.stillInSlackCone(player, remembered,
                        com.cortes.combat.attack.MaceAir.reachFor(
                                WeaponStats.of(player.getOffhandItem()), player))) {
            return swingTargetId;
        }
        return OffhandSwingPayload.NO_TARGET;
    }
}
