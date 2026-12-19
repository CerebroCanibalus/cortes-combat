package com.cortes.combat.client;

import net.minecraft.world.entity.Entity;

import java.util.HashSet;
import java.util.Set;

/**
 * Los infestados que este cliente conoce, por id de entidad. (o_o)
 *
 * <p><b>Es un espejo, no una fuente:</b> la verdad la tiene el servidor en el persistent data, y
 * esto solo guarda los ids que llegaron por {@code WardenInfestPayload}. Vive en el cliente porque
 * el renderer pregunta por cada cuerpo en cada frame y una pregunta de red por frame no existe.
 * (o_o)</p>
 *
 * <p><b>Se llena en el hilo principal</b> (el handler del payload usa {@code enqueueWork}) y lo lee
 * el renderer, que en un cliente corre en el mismo hilo; no hace falta sincronizar. Y se vacia con
 * el mundo: las ids se reusan entre mundos y un mob nuevo heredaria el tinte de uno viejo. (o_o)</p>
 */
public final class ClientInfested {

    private static final Set<Integer> IDS = new HashSet<>();

    private ClientInfested() {
    }

    /** El servidor dijo que esta criatura es un infestado. (o_o) */
    public static void mark(int entityId) {
        IDS.add(entityId);
    }

    /** El evoker la curo: deja de pintarse. (^_^) */
    public static void unmark(int entityId) {
        IDS.remove(entityId);
    }

    /** Si el renderer tiene que pintar a esta criatura. (o_o) */
    public static boolean is(Entity entity) {
        return !IDS.isEmpty() && IDS.contains(entity.getId());
    }

    /** Otro mundo: las ids de antes no son las de ahora. (o_o) */
    public static void clear() {
        IDS.clear();
    }
}
