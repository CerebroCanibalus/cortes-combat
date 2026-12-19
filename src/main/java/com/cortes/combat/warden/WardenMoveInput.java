package com.cortes.combat.warden;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Si cada jugador esta pulsando una tecla de movimiento, segun los bordes que manda el cliente.
 * (o_o)
 *
 * <p><b>Por que no se lee el input de vanilla en el servidor.</b> En 1.21.1 y 1.20.1 el cliente solo
 * manda {@code ServerboundPlayerInputPacket} cuando va montado; a pie solo manda posicion y rotacion.
 * El paquete propio {@code WardenMovePayload} viaja en los bordes y este mapa guarda el estado: un
 * booleano por jugador que se borra al desconectarse. Girar la camara no cambia las teclas de
 * movimiento y un empujon ajeno tampoco, asi que los dos quedan en falso. (o_o)</p>
 */
public final class WardenMoveInput {

    private static final Map<UUID, Boolean> MOVING = new HashMap<>();

    private WardenMoveInput() {
    }

    /** Guarda si el cliente dice que el jugador pulsa una direccion de movimiento. (o_o) */
    public static void setMoving(ServerPlayer player, boolean moving) {
        if (player == null) {
            return;
        }
        if (moving) {
            MOVING.put(player.getUUID(), Boolean.TRUE);
        } else {
            MOVING.remove(player.getUUID());
        }
    }

    /** Si el jugador se esta moviendo por su cuenta ahora mismo. (o_o) */
    public static boolean selfMoving(Player player) {
        return player != null && Boolean.TRUE.equals(MOVING.get(player.getUUID()));
    }

    /** Un jugador se fue: su estado no sobrevive a la sesion. (o_o) */
    public static void clear(Player player) {
        if (player != null) {
            MOVING.remove(player.getUUID());
        }
    }

    /** Se cerro el servidor o el mundo: no queda ningun estado viejo. (o_o) */
    public static void clearAll() {
        MOVING.clear();
    }
}
