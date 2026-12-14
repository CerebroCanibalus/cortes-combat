package com.cortes.combat.client;

import com.cortes.combat.item.ColimadorItem;
import com.cortes.combat.net.ColimadorTriggerPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.state.ColimadorState;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * El Colimador del lado del cliente: el reloj que predice el cebado y el haz, el gatillo del
 * boton izquierdo, el zumbido y los dos bordes del cristal. (o_o)
 *
 * <p><b>El dueno predice, el servidor resuelve.</b> Igual que el golpe sonico del Guardian: el
 * cebado y el haz se dibujan en el mismo tick del boton porque esperar el viaje de ida y vuelta
 * haria que el arma respondiera un cuarto de segundo tarde. El cliente manda el boton izquierdo
 * por {@code ColimadorTriggerPayload} y el servidor es quien mina, dana y gasta la lente. (^_^)</p>
 *
 * <p><b>Los bordes del cristal se leen del stack y no de un paquete.</b> El saldo de la lente vive
 * en el componente (1.21.1) o en el sub-tag (1.20.1) y viaja solo con el item; ver el saldo bajar
 * a cero de un tick al otro ES la rotura, y verlo subir desde cero ES la lente nueva. (o_o)</p>
 */
public final class ColimadorClient {

    /** El reloj predicho del dueno: boton abajo y ticks desde el press. (o_o) */
    private static ColimadorState local = ColimadorState.OFF;

    /** El estado del stack en el tick anterior, para los dos bordes. (o_o) */
    private static boolean lastColimador;
    private static int lastLens;

    /** Los bordes de este tick; los consume el viewmodel y se limpian en el tick siguiente. (o_o) */
    private static boolean shatterEdge;
    private static boolean installEdge;

    /** Lo ultimo que se le dijo al servidor por el gatillo, para mandar solo el borde. (o_o) */
    private static boolean lastTriggerSent;

    /** El zumbido en loop del haz mientras el cliente lo predice encendido. (o_o) */
    private static ColimadorBeamSound beamSound;

    private ColimadorClient() {
    }

    /** El estado predicho, para la pose y los tests. (o_o) */
    public static ColimadorState local() {
        return local;
    }

    /** El cebado 0..1: crece durante el cebado y se queda en uno mientras el haz sale. (o_o) */
    public static float ignite() {
        if (local.firing()) {
            return 1.0F;
        }
        return local.charging() ? local.igniteRatio() : 0.0F;
    }

    /** La rampa del haz 0..1: cero en el cebado y en el primer tick del haz. (o_o) */
    public static float beam() {
        return local.ramp();
    }

    /** Si el cristal se rompio este tick. Se consume una vez. (o_o) */
    public static boolean consumeShatter() {
        boolean value = shatterEdge;
        shatterEdge = false;
        return value;
    }

    /** Si se monto una lente este tick. Se consume una vez. (o_o) */
    public static boolean consumeInstall() {
        boolean value = installEdge;
        installEdge = false;
        return value;
    }

    /**
     * Un tick del cliente: avanza la prediccion, manda el gatillo y detecta los bordes del stack.
     * (o_o)
     * Se llama desde {@code ItemViewModel#tickColimador} cuando el perfil en mano lee estos
     * canales.
     */
    public static void tick(Minecraft mc) {
        shatterEdge = false;
        installEdge = false;
        LocalPlayer player = mc == null ? null : mc.player;
        if (player == null) {
            clear();
            return;
        }
        ItemStack stack = player.getMainHandItem();
        boolean colimador = stack.getItem() instanceof ColimadorItem;
        int lens = colimador ? WeaponData.colimadorLens(stack) : 0;

        // **Los dos bordes del cristal.** Solo entre dos lecturas del MISMO item en la mano: un
        // intercambio de item no es ni rotura ni instalacion. (o_o)
        if (colimador && lastColimador) {
            if (lastLens == 0 && lens > 0) {
                installEdge = true;
            }
            if (lastLens > 0 && lens == 0) {
                shatterEdge = true;
            }
        }
        lastColimador = colimador;
        lastLens = lens;

        // **El boton IZQUIERDO es el gatillo.** Se manda al servidor en el borde; agachado
        // tambien viaja porque ahi el servidor carga una lente nueva en vez de disparar. (o_o)
        boolean triggerDown = colimador && mc.screen == null
                && !player.isSpectator() && !player.isUsingItem()
                && attackDown(mc);
        sendTrigger(triggerDown);

        // La prediccion local no dispara agachado ni sin lente: las mismas puertas que el server.
        boolean down = triggerDown && !player.isShiftKeyDown() && lens > 0;
        if (down) {
            local = local.withHeld(true).tick();
        } else {
            local = local.withHeld(false);
        }
        syncSound(mc);
    }

    /** El arma salio de la mano, o el mundo se cerro: todo a cero. (o_o) */
    public static void clear() {
        sendTrigger(false);
        cutSound();
        local = ColimadorState.OFF;
        lastColimador = false;
        lastLens = 0;
        shatterEdge = false;
        installEdge = false;
    }

    /** El boton de ataque fisicamente abajo, sea raton o tecla: misma idea que `UseInput`. (o_o) */
    private static boolean attackDown(Minecraft mc) {
        if (mc.options == null || !mc.options.keyAttack.isDown()) {
            return false;
        }
        var window = mc.getWindow();
        if (window == null) {
            return false;
        }
        InputConstants.Key key = mc.options.keyAttack.getKey();
        long handle = window.getWindow();
        return switch (key.getType()) {
            case MOUSE -> GLFW.glfwGetMouseButton(handle, key.getValue()) != GLFW.GLFW_RELEASE;
            case KEYSYM -> GLFW.glfwGetKey(handle, key.getValue()) == GLFW.GLFW_PRESS;
            default -> true;
        };
    }

    /** Manda el gatillo solo cuando cambio; sin conexion no manda y olvida el espejo. (o_o) */
    private static void sendTrigger(boolean held) {
        if (lastTriggerSent == held) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null) {
            lastTriggerSent = false;
            return;
        }
        ColimadorTriggerPayload payload = new ColimadorTriggerPayload(held);
        if (CombatPackets.hasChannel(payload)) {
            CombatPackets.sendToServer(payload);
            lastTriggerSent = held;
        }
    }

    /** Arranca o corta el zumbido en loop segun el haz predicho. (o_o) */
    private static void syncSound(Minecraft mc) {
        boolean firing = local.firing();
        if (firing && beamSound == null && mc.player != null) {
            var event = com.cortes.combat.sound.CombatSounds.event("cortescombat:colimador_beam");
            if (event != null) {
                beamSound = new ColimadorBeamSound(event, 1.0F, mc.player);
                mc.getSoundManager().play(beamSound);
            }
        } else if (!firing && beamSound != null) {
            beamSound.cut();
            beamSound = null;
        }
    }

    private static void cutSound() {
        if (beamSound != null) {
            beamSound.cut();
            beamSound = null;
        }
    }
}
