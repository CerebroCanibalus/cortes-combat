package com.cortes.combat.client;

import com.cortes.combat.net.WardenMovePayload;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Manda al servidor solo los bordes de "me estoy moviendo por mi cuenta". (o_o)
 *
 * <p><b>Se miran los impulsos que el cliente ya calculo, no las teclas fisicas ni la camara.</b>
 * {@code LocalPlayer.xxa}/{@code zza} valen cero al girar la camara o al ser empujado; con una
 * tecla de movimiento (agachado o de pie) son distintos de cero. Un booleano al empezar y otro al
 * soltar, igual que {@code SpecialHeldPayload}. (o_o)</p>
 */
public final class WardenMoveClient {

    private static boolean lastSent;

    private WardenMoveClient() {
    }

    /** Un tick del cliente: lee el movimiento propio, manda el borde y olvida sin mundo. (o_o) */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc == null ? null : mc.player;
        if (player == null || mc.level == null) {
            lastSent = false;
            return;
        }
        boolean moving = mc.screen == null && player.isAlive() && !player.isSpectator()
                && (Math.abs(player.xxa) > 1.0E-4F || Math.abs(player.zza) > 1.0E-4F);
        send(moving, mc);
    }

    private static void send(boolean moving, Minecraft mc) {
        if (lastSent == moving) {
            return;
        }
        if (mc.getConnection() == null) {
            lastSent = false;
            return;
        }
        WardenMovePayload payload = new WardenMovePayload(moving);
        if (CombatPackets.hasChannel(payload)) {
            CombatPackets.sendToServer(payload);
            lastSent = moving;
        }
    }
}
