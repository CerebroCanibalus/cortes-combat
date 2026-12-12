package com.cortes.combat.client;

import com.cortes.combat.net.WardenEmergePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * La salida de la tierra de los infestados: cuanto les falta para estar arriba. (o_o)
 *
 * <p><b>Solo dibuja; el dato es minimo.</b> El servidor manda id y duracion al convertir o invocar
 * ({@link WardenEmergePayload}) y congela al mob mientras dura. El cliente guarda el tick de
 * arranque y el renderer traduce el modelo hacia abajo la fraccion que falta, con una curva suave
 * para que no sea un salto. El hitbox se queda arriba: es una animacion, no una segunda fisica.
 * (o_o)</p>
 */
public final class ClientEmerging {

    /** Cuanto se hunde el modelo al empezar, en bloques. (o_o) */
    private static final float DEPTH = 1.2F;

    /** Un colchon de ticks antes de tirar la entrada, por si el render va un frame atras. (o_o) */
    private static final int STALE = 10;

    private record Rise(long start, int duration) {
    }

    private static final Map<Integer, Rise> RISING = new HashMap<>();

    private ClientEmerging() {
    }

    /** Lo que llega del servidor: quien sale y cuanto tarda. (o_o) */
    public static void accept(WardenEmergePayload payload) {
        if (payload.entityId() <= 0) {
            return;
        }
        RISING.put(payload.entityId(), new Rise(now(), Math.max(1, payload.ticks())));
    }

    /**
     * Cuanto hay que bajar el modelo este frame, en bloques (negativo = debajo del suelo). (o_o)
     *
     * <p>Curva suave ({@code smoothstep}) y sin salto al final: en el ultimo tick vale cero y la
     * entrada se puede tirar. (o_o)</p>
     */
    public static float offset(Entity entity, float partialTick) {
        Rise rise = RISING.get(entity.getId());
        if (rise == null) {
            return 0.0F;
        }
        float progress = (now() - rise.start() + partialTick) / (float) rise.duration();
        if (progress >= 1.0F) {
            return 0.0F;
        }
        if (progress <= 0.0F) {
            return -DEPTH;
        }
        float eased = progress * progress * (3.0F - 2.0F * progress);
        return -DEPTH * (1.0F - eased);
    }

    /** Un paso del cliente: tira las entradas vencidas y las de entidades que ya no estan. (o_o) */
    public static void tick(Minecraft minecraft) {
        if (RISING.isEmpty()) {
            return;
        }
        if (minecraft == null || minecraft.level == null) {
            clear();
            return;
        }
        long now = now();
        Iterator<Map.Entry<Integer, Rise>> entries = RISING.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, Rise> entry = entries.next();
            Rise rise = entry.getValue();
            // **Solo por tiempo.** El aviso puede llegar un tick antes que el paquete de spawn y
            // borrar la entrada por "la entidad no existe" se comeria la salida entera; la entidad
            // aparece un tick despues y el mapa se limpia solo al vencer. (o_o)
            if (now - rise.start() > rise.duration() + STALE) {
                entries.remove();
            }
        }
    }

    public static void clear() {
        RISING.clear();
    }

    private static long now() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }
}
