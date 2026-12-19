package com.cortes.combat.client;

import com.cortes.combat.net.WardenDebugPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.AbstractIllager;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * El espejo en el cliente de la foto del Warden que manda {@code WardenDebugPayload}. (o_o)
 *
 * <p><b>El servidor manda datos, no particulas.</b> Cada 5 ticks llega una foto completa por
 * Warden; aca se decodifica una vez (los {@code BlockPos} empaquetados se abren aca y no en el
 * renderer, que corre cada frame) y el {@code WardenDebugRenderer} dibuja lineas con ella. (^_^)</p>
 *
 * <p><b>Vence sola.</b> Si el jugador apaga el modo o se aleja, el servidor deja de mandar y la
 * foto expira a los 1,5 s: no hace falta un mensaje de "apagado" y un paquete perdido no deja
 * dibujos fantasma para siempre. (o_o)</p>
 *
 * <p><b>Los illagers se buscan en el cliente</b> al recibir la foto, no en cada frame: el
 * renderer solo itera los ids guardados. (o_o)</p>
 */
public final class WardenDebugClient {

    /** Cuanto vale una foto sin refresco, en nanosegundos. (o_o) */
    private static final long TTL_NANOS = 1_500_000_000L;

    /** Radio del grupo de illagers: el mismo 32 de {@code WardenIllagers.SQUAD_RADIUS}. (o_o) */
    private static final double ILLAGER_RADIUS = 32.0D;

    /** Fotos por id de Warden. Solo lo toca el hilo principal del cliente. (o_o) */
    private static final Map<Integer, Snapshot> SNAPSHOTS = new HashMap<>();

    private WardenDebugClient() {
    }

    /** Llego una foto nueva del Warden. (o_o) */
    public static void accept(WardenDebugPayload payload) {
        BlockPos[] nodes = new BlockPos[payload.path().length];
        for (int i = 0; i < nodes.length; i++) {
            nodes[i] = BlockPos.of(payload.path()[i]);
        }
        int[] illagers = new int[0];
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Entity warden = level == null ? null : level.getEntity(payload.wardenId());
        if (warden != null) {
            List<AbstractIllager> found = level.getEntitiesOfClass(AbstractIllager.class,
                    warden.getBoundingBox().inflate(ILLAGER_RADIUS),
                    illager -> illager.isAlive() && !ClientInfested.is(illager));
            illagers = new int[found.size()];
            for (int i = 0; i < found.size(); i++) {
                illagers[i] = found.get(i).getId();
            }
        }
        SNAPSHOTS.put(payload.wardenId(), new Snapshot(payload.wardenId(), payload.targetId(),
                payload.lockId(), payload.aggro(), payload.mobAggro(), payload.stage(),
                payload.attack(), payload.walkTarget(), nodes, payload.threatIds(),
                payload.threatAmount(), illagers, System.nanoTime()));
    }

    /** Si hay alguna foto (aunque este vencida; el renderer la poda al leer). (o_o) */
    public static boolean isEmpty() {
        return SNAPSHOTS.isEmpty();
    }

    /** Las fotos vigentes; las vencidas se tiran de paso. (o_o) */
    public static Collection<Snapshot> live() {
        long now = System.nanoTime();
        Iterator<Map.Entry<Integer, Snapshot>> it = SNAPSHOTS.entrySet().iterator();
        while (it.hasNext()) {
            if (now - it.next().getValue().receivedAt() > TTL_NANOS) {
                it.remove();
            }
        }
        return SNAPSHOTS.values();
    }

    /** Otro mundo: las fotos del anterior no son de este. (o_o) */
    public static void clear() {
        SNAPSHOTS.clear();
    }

    /** Una foto decodificada. (o_o) */
    public record Snapshot(int wardenId, int targetId, int lockId, int aggro, int mobAggro,
                           int stage, int attack, long walkTarget, BlockPos[] path,
                           int[] threatIds, int[] threatAmount, int[] illagers,
                           long receivedAt) {
    }
}
