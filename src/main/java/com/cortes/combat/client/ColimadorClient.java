package com.cortes.combat.client;

import com.cortes.combat.item.ColimadorItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.state.ColimadorState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * El Colimador del lado del cliente: el reloj que predice el cebado y el haz, y los dos bordes
 * del cristal que disparan las animaciones. (o_o)
 *
 * <p><b>El dueno predice, el servidor resuelve.</b> Igual que el golpe sonico del Guardian: el
 * cebado y el haz se dibujan en el mismo tick del boton porque esperar el viaje de ida y vuelta
 * haria que el arma respondiera un cuarto de segundo tarde. El cliente solo dibuja; quien mina,
 * dana y gasta la lente es el servidor. (^_^)</p>
 *
 * <p><b>Los bordes del cristal se leen del stack y no de un paquete.</b> El saldo de la lente vive
 * en el componente (1.21.1) o en el sub-tag (1.20.1) y viaja solo con el item; ver el saldo bajar
 * a cero de un tick al otro ES la rotura, y verlo subir desde cero ES la lente nueva. Un paquete
 * para decir lo que el stack ya dice seria una segunda verdad que puede llega tarde. (o_o)</p>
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
     * Un tick del cliente: avanza la prediccion y detecta los bordes del stack. (o_o)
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

        // **El boton sostenido, con las mismas puertas que el input de la especial.** Agachado no
        // dispara: carga una lente nueva, y esa la dibuja el borde de instalacion. Sin lente el
        // arma no enciende. (o_o)
        boolean down = colimador && lens > 0
                && mc.screen == null
                && !player.isSpectator()
                && !player.isUsingItem()
                && !player.isShiftKeyDown()
                && UseInput.isDown();
        if (down) {
            local = local.withHeld(true).tick();
        } else {
            local = local.withHeld(false);
        }
    }

    /** El arma salio de la mano, o el mundo se cerro: todo a cero. (o_o) */
    public static void clear() {
        local = ColimadorState.OFF;
        lastColimador = false;
        lastLens = 0;
        shatterEdge = false;
        installEdge = false;
    }
}
