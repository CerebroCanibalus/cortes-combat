package com.cortes.combat.client;

import com.cortes.combat.hands.Gloves;
import com.cortes.combat.net.WardenSonicPayload;
import com.cortes.combat.net.WardenSonicStatePayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.state.WardenSonic;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.thirdperson.BodyPoses;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.WardenSonicPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

import java.util.HashMap;
import java.util.Map;

/**
 * El golpe sonico del Guardian, del lado del cliente: la intencion que viaja y la prediccion que
 * dibuja. (^_^)
 *
 * <p><b>Dos cosas y separadas a proposito.</b> La <em>intencion</em> es "los dos botones estan
 * abajo", que el cliente manda y el servidor reconcilia contra la tecla fisica. La
 * <em>prediccion</em> es el reloj del dueno, que existe para que la pose responda en el mismo tick
 * del boton: esperar el viaje de ida y vuelta haria que las manos se apretaran contra el pecho un
 * cuarto de segundo tarde, y la carga es lo unico que el jugador esta mirando.</p>
 *
 * <p><b>El haz y el castigo NO se predicen.</b> Es la misma regla de todo el proyecto: el cliente
 * dibuja, el servidor decide. Cuando los botones se sueltan la carga se corta en los dos lados,
 * pero el haz que ya salio sigue su curso y el cliente se entera por el paquete del servidor. Un
 * cliente que se equivoque dibuja de mas; nunca pega de mas.</p>
 *
 * <p><b>El paquete de intencion se repite cada cuatro ticks mientras los botones estan abajo</b>, y
 * no solo en el borde. El caso que lo pide es el enfriamiento: un jugador que mantiene los dos
 * botones apretados durante los treinta segundos y despues los suelta sin soltarlos nunca disparo
 * un borde, y sin repeticion el servidor no se enteraria de que ahora si puede. (o_o)</p>
 */
public final class WardenSonicClient {

    /** Ticks entre repeticiones de la intencion mientras los dos botones siguen abajo. */
    private static final int REPEAT_TICKS = 4;

    /**
     * Una linea por borde del par de botones, con el mismo espiritu que el {@code [arcabuz] held=}.
     *
     * <p>El reporte "no pasa nada" tiene tres causas posibles y esta linea nombra dos: si los dos
     * botones no estuvieron abajo juntos, o si el par no era del Guardian. La tercera -- el
     * paquete -- la contesta el servidor. (o_o)</p>
     */
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    /**
     * Las lineas de diagnostico de esta clase, detras de {@code CombatTrace.on()} (/cc trace o
     * debug = true). Nacieron incondicionales para el playtest y en un servidor publico el borde
     * de cada press se vuelve consola que nadie pidio. (o_o)
     */
    private static void diag(String message, Object... args) {
        if (com.cortes.combat.CombatTrace.on()) {
            LOG.info(message, args);
        }
    }


    /** El ultimo valor crudo del par de botones, para escribir solo en el borde. */
    private static boolean lastRaw;

    /**
     * La recarga terminada: el aviso de que la habilidad volvio a estar lista.
     *
     * <p><b>Es la grabacion del dueno, y va aca, no al final del haz.</b> El pedido fue explicito:
     * el sonido marca el <em>circulito de recarga</em> terminando, que es cuando la habilidad vuelve
     * a estar disponible; el fin del rayo lo usa el servidor a un pitch mas bajo
     * ({@code WardenSonicHandler}). El reloj del castigo es del cliente, asi que suena local y no
     * viaja: mandarlo por red seria un paquete para reproducir lo que el cliente ya sabe. (o_o)</p>
     */
    private static final net.minecraft.sounds.SoundEvent READY_SOUND =
            com.cortes.combat.sound.CombatSounds.event("cortescombat:warden_guante_charge");

    /** El reloj del dueno, predicho. */
    private static WardenSonic local = WardenSonic.IDLE;

    /** Lo ultimo que se le dijo al servidor, para mandar el borde. */
    private static boolean lastSent;

    /** El estado de cada otro jugador, por id de entidad. */
    private static final Map<Integer, WardenSonic> REMOTE = new HashMap<>();

    private WardenSonicClient() {
    }

    /** El estado local, para la pose y los tests. */
    public static WardenSonic local() {
        return local;
    }

    public static WardenSonic stateFor(int entityId) {
        return REMOTE.getOrDefault(entityId, WardenSonic.IDLE);
    }

    /** El estado de un jugador: el local es el predicho, el resto es lo que mando el server. */
    public static WardenSonic stateFor(net.minecraft.client.player.AbstractClientPlayer player) {
        if (player == null) {
            return WardenSonic.IDLE;
        }
        if (player == Minecraft.getInstance().player) {
            return local;
        }
        return stateFor(player.getId());
    }

    /**
     * Los dos botones abajo, con el par del Guardian en las manos.
     *
     * <p><b>El par se pregunta por material</b> ({@link Gloves#isWardenPair}) y no por el perfil:
     * los seis tiers comparten perfil y clase, y solo el del Guardian tiene la habilidad.</p>
     */
    public static boolean claimsTheButtons(Minecraft mc) {
        if (mc == null || mc.player == null) {
            return false;
        }
        return bothDown(mc) && Gloves.isWardenPair(mc.player);
    }

    /** Si el boton del ataque tiene que quedarse quieto: la carga ya empezo. */
    public static boolean blocksSwings(Minecraft mc) {
        return local.charging() || claimsTheButtons(mc);
    }

    private static boolean bothDown(Minecraft mc) {
        return mc != null && mc.options != null
                && mc.options.keyAttack.isDown() && mc.options.keyUse.isDown();
    }

    /** El id del item en el registro, para la linea del borde. (o_o) */
    private static String idOf(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "vacio";
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /**
     * Un tick del cliente: la intencion, el borde y la prediccion del dueno.
     *
     * <p>Se llama desde {@code ClientTasks} antes de que las poses lean nada, por la misma razon
     * que el resto de los relojes.</p>
     */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc == null ? null : mc.player;
        if (player == null) {
            local = WardenSonic.IDLE;
            lastSent = false;
            lastRaw = false;
            REMOTE.clear();
            return;
        }
        boolean both = mc.screen == null
                && !player.isSpectator()
                && !player.isUsingItem()
                && bothDown(mc)
                && Gloves.isWardenPair(player);
        boolean raw = bothDown(mc);
        if (raw != lastRaw) {
            lastRaw = raw;
            diag("[sonico] botones={} ambos={} pantalla={} usando={} par={} main={} off={}",
                    raw, both, mc.screen != null, player.isUsingItem(),
                    Gloves.isWardenPair(player),
                    idOf(player.getMainHandItem()), idOf(player.getOffhandItem()));
        }
        if (both) {
            if (!lastSent) {
                // **El borde: la habilidad empieza y el golpe abierto se abandona.** El guante
                // dispara en el PRESS, asi que el punetazo del boton izquierdo ya volo si se
                // apreto medio tick antes; lo que este metodo puede evitar es el segundo: un
                // swing abierto que resolveria al soltar la izquierda, media habilidad despues.
                // Sin esto, cargar cinco segundos y soltar paga un punetazo al final. (o_o)
                SwingInputHandler.abandon("golpe sonico");
            }
            if (!lastSent || player.tickCount % REPEAT_TICKS == 0) {
                send(true);
            }
            lastSent = true;
        } else if (lastSent) {
            send(false);
            lastSent = false;
        }
        // **La prediccion del dueno.** Si el boton esta abajo y el reloj esta listo, arranca; si
        // no, una carga viva se corta. Despues avanza, siempre: el haz y el castigo son parte del
        // mismo reloj y el cliente los dibuja mientras el servidor los confirma.
        boolean wasCooling = local.cooling();
        if (both) {
            if (local.ready()) {
                local = local.started();
            }
        } else {
            local = local.cancelled();
        }
        local = local.tick();
        // **El aviso de recarga terminada, con el par en la mano.** Se pregunta por el par por la
        // misma razon que el aro: el aviso de un arma que no estas sosteniendo es ruido. (o_o)
        if (wasCooling && local.isIdle() && Gloves.isWardenPair(player)) {
            player.playSound(READY_SOUND, 0.9F, 1.0F);
        }
    }

    private static void send(boolean bothHeld) {
        WardenSonicPayload payload = new WardenSonicPayload(bothHeld);
        if (CombatPackets.hasChannel(payload)) {
            CombatPackets.sendToServer(payload);
        }
    }

    /**
     * Un estado del servidor para un jugador.
     *
     * <p><b>El dueno solo adopta lo que no esta cargando:</b> la carga la predice el, y adoptar el
     * contador del servidor seria reiniciarla un tick atras cada veinte ticks. El haz, el castigo y
     * el volver a estar listo si se adoptan, porque esos son del servidor y no hay nada que
     * predecir.</p>
     */
    public static void accept(WardenSonicStatePayload payload) {
        LocalPlayer me = Minecraft.getInstance().player;
        WardenSonic state = decode(payload.phase(), payload.ticks());
        if (me != null && payload.entityId() == me.getId()) {
            if (state.isIdle()) {
                local = WardenSonic.IDLE;
            } else if (!state.charging() || !lastSent) {
                local = state;
            }
            return;
        }
        REMOTE.put(payload.entityId(), state);
    }

    /** El gemelo de 1.20.1: el mismo mensaje, sin el envoltorio. */
    public static void accept(int entityId, int phase, int ticks) {
        accept(new WardenSonicStatePayload(entityId, phase, ticks));
    }

    private static WardenSonic decode(int phase, int ticks) {
        WardenSonic.Phase[] phases = WardenSonic.Phase.values();
        WardenSonic.Phase known = phase >= 0 && phase < phases.length
                ? phases[phase]
                : WardenSonic.Phase.IDLE;
        return new WardenSonic(known, Math.max(0, ticks));
    }

    /** Un jugador salio del mundo: su estado no sobrevive a la entidad. */
    public static void forget(int entityId) {
        REMOTE.remove(entityId);
    }

    public static void clear() {
        REMOTE.clear();
        local = WardenSonic.IDLE;
        lastSent = false;
        lastRaw = false;
    }

    // --- las poses ---------------------------------------------------------------------------

    /**
     * La pose de primera persona de UNA mano, si la habilidad esta andando.
     *
     * <p>Devuelve {@code true} cuando aplico la pose, y eso es una orden: el viewmodel del arma no
     * se compone encima, porque los punos al pecho no son la pose del guante mas un desplazamiento.
     * Es la misma decision que toma el cuerpo en tercera persona con un reemplazo. (o_o)</p>
     */
    public static boolean poseTheHands(PoseStack pose, HumanoidArm drawnArm) {
        if (local.isIdle()) {
            return false;
        }
        Offset offset = WardenSonicPose.firstPerson(local, drawnArm == HumanoidArm.LEFT);
        if (offset.isZero()) {
            return false;
        }
        ViewModelPose.apply(pose, offset);
        return true;
    }

    /** La pose de tercera persona del jugador local. */
    public static BodyPose bodyPose() {
        return BodyPoses.wardenSonic(local);
    }

    /** La pose de tercera persona de otro jugador, o la de nadie. */
    public static BodyPose remoteBodyPose(int entityId) {
        return BodyPoses.wardenSonic(stateFor(entityId));
    }
}
