package com.cortes.combat.warden;

import com.cortes.combat.net.WardenMindPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * El control mental del haz sonico, del lado del servidor: quien lo sufre y por cuanto. (o_o)
 *
 * <p><b>Sin dano: el ruido te mueve.</b> El golpe del Warden ya no es un rayo que atraviesa bloques
 * e ignora la armadura; es una orden. El servidor decide si el haz te alcanzo (linea de vision y
 * distancia) y manda el estado; el cuerpo lo ejecuta en el cliente, que es donde viven las teclas y
 * la camara. {@link WardenMindPayload} es el unico puente entre las dos mitades. (o_o)</p>
 *
 * <p><b>El estado vive en el NBT del jugador y no en un attachment.</b> Es la misma razon que
 * {@link WardenStore}: el motor es shared y el NBT existe igual en las dos patas. Se libera por
 * cuatro caminos -- el reloj llega a cero, el jugador recibe dano, parrea un ataque, o muere (la
 * entidad se va con su NBT) -- y el cliente se suelta solo si se pierde el aviso. (^_^)</p>
 */
public final class WardenMind {

    /** El id del Warden que lo tiene atrapado. (o_o) */
    private static final String WARDEN_KEY = "cortescombat_mind_warden";

    /** Los ticks que le quedan al control. (o_o) */
    private static final String TICKS_KEY = "cortescombat_mind_ticks";

    private WardenMind() {
    }

    /** Aplica el control: guarda el id y el reloj, y se lo dice al cliente en el acto. (o_o) */
    public static void apply(ServerPlayer player, Warden warden, int ticks) {
        if (ticks <= 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        data.putInt(WARDEN_KEY, warden.getId());
        data.putInt(TICKS_KEY, ticks);
        CombatPackets.sendToPlayer(player, new WardenMindPayload(warden.getId(), ticks));
    }

    /** Si ese cuerpo esta bajo el control mental ahora mismo. (o_o) */
    public static boolean active(Entity entity) {
        return entity.getPersistentData().getInt(TICKS_KEY) > 0;
    }

    /**
     * Un tick del reloj del control. Al llegar a cero se manda la liberacion. (o_o)
     *
     * <p><b>El servidor es el dueno de la duracion.</b> El cliente tambien cuenta para dibujar, pero
     * el que decide cuando termina es este reloj: un cliente rezagado no puede alargar el paseo.
     * (o_o)</p>
     */
    public static void tick(ServerLevel level, ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int ticks = data.getInt(TICKS_KEY);
        if (ticks <= 0) {
            return;
        }
        ticks--;
        if (ticks <= 0) {
            clear(data);
            CombatPackets.sendToPlayer(player, new WardenMindPayload(0, 0));
        } else {
            data.putInt(TICKS_KEY, ticks);
        }
    }

    /** Suelta el control si lo tenia; si no, no manda nada. (o_o) */
    public static void releaseIfControlled(Entity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (data.getInt(TICKS_KEY) <= 0) {
            return;
        }
        clear(data);
        CombatPackets.sendToPlayer(player, new WardenMindPayload(0, 0));
    }

    private static void clear(CompoundTag data) {
        data.remove(WARDEN_KEY);
        data.remove(TICKS_KEY);
    }
}
