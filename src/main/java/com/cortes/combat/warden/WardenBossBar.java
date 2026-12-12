package com.cortes.combat.warden;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.monster.warden.Warden;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * La barra de vida de jefe del Warden, mientras dura la pelea. (o_o)
 *
 * <p><b>Se crea al abrirse la fase 2 y se destruye al volver a escondite o al morir.</b> Es una
 * barra de {@code ServerBossEvent}, la misma clase que usa el dragon: se agrega a los jugadores del
 * nivel, muestra la vida como progreso y cada {@code setProgress} manda su paquete. El nombre es el
 * del Warden y el color violeta, que es el que el juego ya asocia con el. (o_o)</p>
 *
 * <p><b>El mapa es una cache de recurso y no estado de gameplay.</b> La regla del proyecto veta el
 * {@code static mutable} para numeros que deciden la partida; esto es el registro de una barra por
 * entidad, como el mapa de infestados del cliente, y se limpia en los cuatro caminos que importan:
 * escondite, muerte, desconexion y parada del servidor. El servidor es de un solo hilo, asi que el
 * acceso no necesita sincronizacion. (o_o)</p>
 */
public final class WardenBossBar {

    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private WardenBossBar() {
    }

    /**
     * Abre la barra (o la reusa) y la reparte <b>por rango</b>: alta a {@code showRange}, baja a
     * {@code hideRange}. (o_o)
     *
     * <p><b>No es para todos los del nivel.</b> Con ocho jugadores, el que esta a quinientos bloques
     * no tiene por que ver la vida del jefe; la histeresis entre las dos distancias evita el
     * parpadeo del que camina por el borde. (o_o)</p>
     */
    public static void show(ServerLevel level, Warden warden, double showRange, double hideRange) {
        ServerBossEvent bar = bar(warden);
        bar.setProgress(ratio(warden));
        double show = Math.max(0.0D, showRange) * Math.max(0.0D, showRange);
        double hide = Math.max(showRange, hideRange) * Math.max(showRange, hideRange);
        for (ServerPlayer player : level.players()) {
            double distance = player.distanceToSqr(warden);
            if (distance <= show) {
                bar.addPlayer(player);
            } else if (distance > hide) {
                bar.removePlayer(player);
            }
        }
    }

    /** Un jugador empieza a verlo con la pelea abierta: se le agrega la barra que ya existe. (o_o) */
    public static void addPlayer(Warden warden, ServerPlayer player) {
        ServerBossEvent bar = bar(warden);
        bar.setProgress(ratio(warden));
        bar.addPlayer(player);
    }

    /** Se cerro la pelea: se saca la barra de todos y del mapa. (o_o) */
    public static void hide(Warden warden) {
        ServerBossEvent bar = BARS.remove(warden.getUUID());
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    /** Un jugador se fue: ninguna barra puede quedarse con su referencia. (o_o) */
    public static void removePlayer(ServerPlayer player) {
        for (ServerBossEvent bar : BARS.values()) {
            bar.removePlayer(player);
        }
    }

    /** El servidor se detiene: no queda ninguna barra viva. (o_o) */
    public static void clearAll() {
        for (ServerBossEvent bar : BARS.values()) {
            bar.removeAllPlayers();
        }
        BARS.clear();
    }

    private static ServerBossEvent bar(Warden warden) {
        return BARS.computeIfAbsent(warden.getUUID(), id -> new ServerBossEvent(
                warden.getDisplayName(), BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.PROGRESS));
    }

    private static float ratio(Warden warden) {
        if (warden.getMaxHealth() <= 0.0F) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, warden.getHealth() / warden.getMaxHealth()));
    }
}
