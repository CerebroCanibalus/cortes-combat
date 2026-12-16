package com.cortes.combat.client;

import com.cortes.combat.special.AstralRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * El espejo del Desfase Astral en el cliente: que entidad tiene el efecto, de que nivel y cuanto le
 * queda, llenado por {@code DesfaseSyncPayload}. (o_o)
 *
 * <p><b>Existe porque {@code LivingEntity#getEffect} no sirve para mobs en el cliente.</b> Vanilla
 * solo envia el paquete de efecto al dueno del cuerpo y a los pasajeros; el aura y las replicas del
 * modelo tienen que leer de un espejo que el servidor llena a mano. El reloj corre en el cliente y
 * se refresca con cada paquete (el servidor manda uno al segundo), asi que una perdida de paquete
 * no deja la marca colgada y un cambio de nivel se ve en el siguiente tick. (^_^)</p>
 *
 * <p>Se llena en el hilo principal (el handler usa {@code enqueueWork}) y lo leen el renderer y el
 * cliente de tick en el mismo hilo; no hace falta sincronizar. (o_o)</p>
 */
public final class ClientDesfase {

    private record State(int amplifier, int ticks) {
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    private ClientDesfase() {
    }

    /** El servidor dijo que esta entidad tiene (o ya no tiene) Desfase. (o_o) */
    public static void accept(int entityId, int amplifier, int durationTicks) {
        if (amplifier < 0 || durationTicks <= 0) {
            STATES.remove(entityId);
            return;
        }
        int clamped = Math.max(0, Math.min(AstralRules.MAX_AMPLIFIER, amplifier));
        STATES.put(entityId, new State(clamped, durationTicks));
    }

    /** El nivel visible 1..5, o cero si esta entidad no esta marcada. (o_o) */
    public static int level(Entity entity) {
        if (entity == null || STATES.isEmpty()) {
            return 0;
        }
        State state = STATES.get(entity.getId());
        if (state == null) {
            return 0;
        }
        return Math.min(AstralRules.MAX_LEVEL, state.amplifier() + 1);
    }

    /** Si el cuerpo esta marcado. (o_o) */
    public static boolean has(Entity entity) {
        return level(entity) > 0;
    }

    /**
     * Un tick del cliente: el reloj de cada marca baja y la marca se borra al llegar a cero o si la
     * entidad ya no existe en el nivel. (o_o)
     */
    public static void tick(Minecraft mc) {
        if (STATES.isEmpty()) {
            return;
        }
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null) {
            STATES.clear();
            return;
        }
        Iterator<Map.Entry<Integer, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, State> entry = it.next();
            if (level.getEntity(entry.getKey()) == null) {
                it.remove();
                continue;
            }
            State state = entry.getValue();
            int left = state.ticks() - 1;
            if (left <= 0) {
                it.remove();
            } else {
                entry.setValue(new State(state.amplifier(), left));
            }
        }
    }

    /** Otro mundo: las ids de antes no son las de ahora. (o_o) */
    public static void clear() {
        STATES.clear();
    }
}
