package com.cortes.combat.client;

import com.cortes.combat.net.WardenMindPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El control mental del haz sonico, del lado del cliente: el paseo y la camara. (o_o)
 *
 * <p><b>El servidor decide, el cuerpo ejecuta.</b> El veredicto (te alcanzo, cuanto dura) llega por
 * {@link WardenMindPayload}; lo que no puede mandar el servidor es el <em>input</em>, porque la
 * direccion de la camara y las teclas viven en el cliente. Por eso esto engancha
 * {@code MovementInputUpdateEvent}, que corre despues de que vanilla leyo el teclado y antes de que
 * el jugador se mueva: se suma el empuje y la rotacion al estado crudo del tick. (o_o)</p>
 *
 * <p><b>La resistencia es real y no un boton de cancelar.</b> El empuje se SUMA al input: el que no
 * toca nada camina hacia el Warden; el que aprieta atras (S) lo resta y retrocede despacio. Cuanto
 * mas cerca esta el Warden, mas fuerte tira y mas rapido vuelve la camara, pero el mouse siempre
 * puede pelear contra la correccion. Apretar atras no acorta el reloj: el control se va cuando el
 * servidor dice (5 s), cuando te pegan, o cuando parreas. (o_o)</p>
 */
public final class WardenMindClient {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /** El alcance del haz: de ahi para adentro el tiron crece con la cercania. (o_o) */
    private static final double MIND_RANGE = 40.0D;

    /**
     * Cuanto suma el paseo lejos y cerca del Warden, en unidades de input. (o_o)
     *
     * <p><b>El tiron tiene que costar.</b> Con 0,32/0,62 el jugador resistia caminando sin esfuerzo
     * (el playtest lo dijo: "muy facil resistirse con el movimiento"); a 0,55/0,95 apretar atras
     * deja un neto negativo chico y el cuerpo se va hacia el jefe. La camara se quedo suave a
     * proposito: es el paseo lo que tiene que ganar, no el mouse. (o_o)</p>
     */
    private static final float PULL_FAR = 0.55F;
    private static final float PULL_NEAR = 0.95F;

    /**
     * Cuanto corrige la camara por tick lejos y cerca del Warden, en fraccion del giro. (o_o)
     *
     * <p><b>Una caricia y no un golpe.</b> La correccion corre una vez por tick de cliente (20 Hz)
     * mientras la camara se dibuja a los frames del monitor: con 0,10..0,40 se veia a saltos. A
     * 0,045..0,16 el mouse gana siempre, el paseo se siente como una corriente de aire y el jugador
     * puede mirar a donde quiera mientras retrocede. (o_o)</p>
     */
    private static final float TURN_FAR = 0.045F;
    private static final float TURN_NEAR = 0.16F;

    /** El Warden que lo tiene atrapado, o cero si no hay control. (o_o) */
    private static int wardenId;

    /** Los ticks que le quedan, contados en el cliente para dibujar y para soltarse solo. (o_o) */
    private static int ticks;

    private WardenMindClient() {
    }

    /** Lo que llega del servidor: el Warden y la duracion, o la liberacion. (o_o) */
    public static void accept(WardenMindPayload payload) {
        if (payload.ticks() <= 0 || payload.wardenId() <= 0) {
            clear();
            return;
        }
        wardenId = payload.wardenId();
        ticks = payload.ticks();
        LOG.info("[warden] control mental: entidad {} por {} ticks", wardenId, ticks);
    }

    /** Si el jugador local esta bajo el control ahora mismo. (o_o) */
    public static boolean active() {
        return ticks > 0 && wardenId != 0;
    }

    /** Un paso del reloj del cliente: envejece y se suelta si el Warden ya no esta. (o_o) */
    public static void tick(Minecraft minecraft) {
        if (ticks <= 0) {
            return;
        }
        if (minecraft == null || minecraft.level == null || minecraft.player == null) {
            clear();
            return;
        }
        ticks--;
        if (ticks <= 0) {
            wardenId = 0;
            return;
        }
        Entity entity = minecraft.level.getEntity(wardenId);
        if (!(entity instanceof Warden warden) || !warden.isAlive()) {
            clear();
        }
    }

    /**
     * El paseo y la camara, sobre el input crudo del tick. (o_o)
     *
     * <p><b>Se llama desde el evento del cliente y solo para el jugador local.</b> El evento existe
     * en las dos patas con el mismo nombre; lo unico que cambia es el paquete, y el rename del port
     * lo traduce. (o_o)</p>
     */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (ticks <= 0 || !(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player != player) {
            return;
        }
        if (player.isSpectator() || player.isDeadOrDying()) {
            clear();
            return;
        }
        Entity entity = minecraft.level.getEntity(wardenId);
        if (!(entity instanceof Warden warden) || !warden.isAlive()) {
            clear();
            return;
        }
        Vec3 delta = warden.position().subtract(player.position());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal < 0.5D) {
            // Pegado al cuerpo: ya te alcanzo. Tirar mas seria empujarte adentro. (o_o)
            return;
        }
        double closeness = Mth.clamp(1.0D - delta.length() / MIND_RANGE, 0.0D, 1.0D);

        // **La camara.** Se corrige una fraccion por tick y el mouse puede pelear contra esa
        // fraccion: mirar para otro lado cuesta, pero se puede. (o_o)
        float turn = (float) (TURN_FAR + (TURN_NEAR - TURN_FAR) * closeness);
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        player.setYRot(Mth.rotLerp(turn, player.getYRot(), yaw));
        player.setYHeadRot(player.getYRot());
        player.setYBodyRot(player.getYRot());
        float pitch = (float) -Math.toDegrees(Math.atan2(warden.getEyeY() - player.getEyeY(),
                Math.max(0.5D, horizontal)));
        player.setXRot(Mth.rotLerp(turn * 0.5F, player.getXRot(), pitch));

        // **El paseo.** Se suma al input: atras resta y el que pelea retrocede despacio. (o_o)
        float pull = (float) (PULL_FAR + (PULL_NEAR - PULL_FAR) * closeness);
        Input input = event.getInput();
        input.forwardImpulse = Mth.clamp(input.forwardImpulse + pull, -1.0F, 1.0F);
        // El costado se frena poco: correrse de costado es la otra resistencia legitima. (o_o)
        input.leftImpulse *= 0.7F;
        input.jumping = false;
    }

    /** Suelta el control y el reloj. (o_o) */
    public static void clear() {
        wardenId = 0;
        ticks = 0;
    }
}
