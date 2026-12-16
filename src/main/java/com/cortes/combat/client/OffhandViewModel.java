package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.pose.PoseSolver;
import com.cortes.combat.pose.PoseState;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelMotion;
import com.cortes.combat.viewmodel.ViewModelProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The viewmodel of the weapon in the left hand: <b>the same animations, inverted</b>.
 *
 * <p><b>La misma animacion y la misma arma, no una copia.</b> El arma de la offhand usa su
 * propio perfil (el del item que esta ahi) y su propia maquina de swing (la de
 * {@link OffhandSwing}), y lo que cambia es el signo: el offset se aplica <b>espejado</b>, con
 * {@link Offset#mirrored()}. Un arma en la izquierda corta al lado contrario de como corta
 * en la derecha, y el jugador lo lee sin que nadie le explique nada.</p>
 *
 * <h2>Por que el espejo y no "otro perfil"</h2>
 *
 * <p>Los perfiles estan escritos contra el marco de la mano principal: los numeros de un
 * perfil (una inclinacion de 40 grados, un avance de 0.2) son los que el ojo ve en la main.
 * Escribir un segundo perfil para la offhand seria escribir dos veces el mismo arte y
 * mantenerlo en paralelo para siempre, y el dia que uno se toque y el otro no, las dos manos
 * cortan distinto sin que nadie sepa por que.</p>
 *
 * <p>El espejo, en cambio, es una regla: <b>la misma desplazamiento, cambiada de signo en el
 * eje horizontal</b>. Y sale sola de la geometria: la mano izquierda es el reflejo de la
 * derecha, y un reflejo cambia de signo la X y los tres angulos.</p>
 *
 * <h2>Por que una maquina de swing propia</h2>
 *
 * <p>Porque el duelo son <b>dos</b> ataques: el de la main y el de la offhand tienen su
 * propia carga, su propio cooldown y su propio golpe. Un solo reloj para los dos seria un
 * reloj que no puede dibujar dos cosas a la vez, y la primera que se perdiese seria la
 * carga -- que es justo el numero que el jugador mira.</p>
 *
 * <p>Lo que <b>no</b> se replica son las estimaciones que son de la main: la guardia (en
 * un duelo la guardia esta fuera), el parry (no hay parry en el duelo) y la especial (el
 * boton derecho es del ataque de la main).</p>
 */
public final class OffhandViewModel {

    /**
     * The off hand's own swing state.
     *
     * <p>Its own instance, for the reason the class says: the two hands swing separately and
     * a single clock cannot draw two swings.</p>
     */
    private static final ViewModelMotion MOTION = new ViewModelMotion();

    /** The off hand's own profile resolver, so the two hands cannot overwrite each other. */
    private static final ViewModelResolver RESOLVER = new ViewModelResolver();

    private OffhandViewModel() {
    }

    /**
     * One client tick. Advances the off hand's swing state.
     *
     * <p><b>La carga del offhand, no la de la main.</b> El duel tiene su propia cuenta de
     * ticks, y el wind-up de la izquierda se dibuja con la carga de la izquierda: una barra
     * que se llena con el numero del otro lado es una barra que dice otra cosa.</p>
     *
     * <p><b>Y sin guardia, sin parry y sin especial.</b> Las tres son de la main: en un duelo
     * la guardia esta fuera (es una postura que prohibe golpear), el parry es del arma de la
     * main y la especial es del boton derecho. El canal de la rotura tampoco se dispara: en la
     * offhand no hay guardia que se rompa, y un arma que se cae al empezar a recargar es un
     * arma rota.</p>
     */
    public static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (!draws(player)) {
            // The weapon left: the swing in the air is forgotten, so it does not play on
            // nothing and the next weapon does not inherit it.
            MOTION.onCancel();
            return;
        }
        // El impacto es del arma que lo causó: si la izquierda no tiene gesto de impacto, uno
        // que venía de la derecha no se queda pegado. (o_o)
        if (!RESOLVER.resolve(player.getOffhandItem()).hasImpact()) {
            MOTION.clearImpact();
        }
        MOTION.tick(OffhandSwing.holding(), OffhandSwing.rawRatio(),
                OffhandSwing.predictedRatio(), false, 0.0F, false, false);
    }

    /**
     * The off hand's strike just resolved.
     *
     * <p><b>La misma clasificacion que la main.</b> El numero es el que el server va a cobrar
     * (el threshold de la carga, no su amplitud), asi que lo que el jugador ve y lo que le
     * pegan son la misma cosa. Un tap se ve como un tap y una carga como una carga.</p>
     */
    public static void onStrike(float charge, int durationTicks) {
        MOTION.onStrike(charge, durationTicks);
    }

    /** El servidor confirmó que el golpe de la IZQUIERDA entró: arranca su reacción de impacto. */
    public static void onImpact() {
        MOTION.onImpact();
    }

    /** The swing was abandoned: released, cancelled, or the item changed under us. */
    public static void onCancel() {
        MOTION.onCancel();
    }

    /**
     * Whether the weapon in the off hand draws its own swing.
     *
     * <p>The same question the main hand asks, asked of the off hand's item: when the profile
     * owns the strike, vanilla's arm must not play underneath it.</p>
     */
    public static boolean ownsSwing(ItemStack stack) {
        return RESOLVER.resolve(stack).ownsSwing();
    }

    /**
     * Applies the off hand's profile to the hand, in the frame the hand is drawn in.
     *
     * <p><b>El offset, espejado.</b> Es la unica diferencia con la main, y es la que hace que
     * las dos manos hablen el mismo idioma: la derecha corta hacia un lado y la izquierda
     * hacia el otro.</p>
     */
    public static void apply(com.mojang.blaze3d.vertex.PoseStack pose) {
        if (!ClientConfig.VIEW_MODEL_MOTION.get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getOffhandItem();
        if (stack.isEmpty()) {
            return;
        }
        // **Una sola resolucion para las dos preguntas.** El perfil del arma dice si esta mano
        // pelea y el del viewmodel dice como se dibuja, y los dos salen de la misma llamada.
        WeaponProfile off = WeaponStats.of(stack).profile();
        if (!HandRules.offhandIsWeapon(off)) {
            return;
        }
        ViewModelProfile profile = RESOLVER.resolve(stack, off);
        if (profile.isEmpty()) {
            return;
        }
        ViewModelInput frame = frame();
        Offset offset = profile.evaluate(frame);
        // El impacto de la izquierda, con los números de su propio perfil y espejado como todo
        // lo de esta mano. (o_o)
        float impact = MOTION.impactAt(ItemViewModel.partialTick());
        if (impact > 0.0F && profile.hasImpact()) {
            offset = offset.plus(profile.impactAt(impact, frame.time(), frame.seed()));
        }
        if (offset.isZero()) {
            return;
        }
        ViewModelPose.apply(pose, offset.mirrored());
    }

    /**
     * Whether the off hand's item is drawn by this viewmodel at all.
     *
     * <p><b>La misma puerta que pregunta el click y la barra.</b> Solo los armas de la
     * offhand pelean desde ahi, y un widget que dibuja una animacion de combate para un
     * escudo esta contandole al jugador una pelea que no existe.</p>
     */
    private static boolean draws(LocalPlayer player) {
        WeaponProfile off = WeaponStats.of(player.getOffhandItem()).profile();
        return HandRules.offhandIsWeapon(off);
    }

    /**
     * One line that answers "is the off hand's viewmodel running at all".
     *
     * <p>The same question the main hand's {@code /cc viewmodel} answers, asked of the left
     * hand: the profile, whether it is empty, whether this hand is even a hand that fights, and
     * the composed offset. The number that proves the seam is live is the offset, because a
     * weapon with an empty profile never moves.</p>
     *
     * <p><b>El offset que se imprime es el ESPEJADO</b>, que es el que se aplica: asi el
     * numero que se lee es el que el jugador ve en la pantalla.</p>
     */
    public static String debug() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return "sin jugador";
        }
        ItemStack stack = player.getOffhandItem();
        ViewModelProfile profile = RESOLVER.resolve(stack);
        Offset applied = profile.evaluate(frame()).mirrored();
        return String.format(
                "item=%s perfil=%s vacio=%s dibuja=%s offset=(%.3f, %.3f, %.3f | %.1f, %.1f, %.1f)"
                        + " cero=%s",
                stack.getItem().getDescription().getString(),
                profile == ViewModelProfile.NONE ? "NONE" : "ok",
                profile.isEmpty(),
                draws(player),
                applied.x(), applied.y(), applied.z(),
                applied.pitch(), applied.yaw(), applied.roll(),
                applied.isZero());
    }

    /**
     * The off hand's body pose, for the third person.
     *
     * <p><b>La misma cuenta que la main, con los numeros de la izquierda.</b> El pose del
     * cuerpo se calcula con {@link PoseSolver}, que es el mismo para las dos manos: lo que
     * cambia es el reloj y el perfil, y por eso esta pregunta vive al lado del viewmodel y no
     * dentro de la solver.</p>
     *
     * <p><b>Y sin guardia.</b> En un duelo la guardia esta fuera (es una postura que prohibe
     * golpear), asi que el estado de la guardia va en null y la solver no tiene que preguntar
     * nada que no pueda preguntar.</p>
     */
    public static BodyPose bodyPose() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return BodyPose.NONE;
        }
        ItemStack stack = player.getOffhandItem();
        if (stack.isEmpty()) {
            return BodyPose.NONE;
        }
        WeaponProfile off = WeaponStats.of(stack).profile();
        if (!HandRules.offhandIsWeapon(off)) {
            return BodyPose.NONE;
        }
        ViewModelProfile profile = RESOLVER.resolve(stack, off);
        if (profile.isEmpty()) {
            return BodyPose.NONE;
        }
        PoseState state = new PoseState(off, WeaponStats.of(stack).charge(), null, false,
                MOTION.snapshot(ItemViewModel.partialTick(),
                        1.0F - ClientCombatState.offhandCooldownRatio()),
                profile).withLook(player.getXRot(),
                net.minecraft.util.Mth.wrapDegrees(player.getYRot() - player.yBodyRot));
        return PoseSolver.body(state);
    }

    /**
     * The frame to evaluate, interpolated between the last tick and the next one.
     *
     * <p>The same partial tick the main hand reads, for the same reason: a viewmodel evaluated
     * once per tick is a twenty hertz animation, which at sixty frames a second reads as a
     * machine stepping rather than as an arm moving.</p>
     */
    private static ViewModelInput frame() {
        return MOTION.snapshot(ItemViewModel.partialTick(),
                1.0F - ClientCombatState.offhandCooldownRatio());
    }
}
