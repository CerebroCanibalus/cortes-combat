package com.cortes.combat.anim;

import net.minecraft.client.animation.AnimationDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * El registro de clips de la libreria: id con namespace -> definicion. (o_o)
 *
 * <p><b>El servidor manda el id y el cliente resuelve la definicion.</b> El registro se llena en
 * el arranque del cliente, una vez, con los clips de cada entidad; no hay estado por instancia y
 * no hay nada que limpiar al cambiar de mundo. (o_o)</p>
 */
public final class EntityAnimationClips {

    private static final Map<String, AnimationDefinition> CLIPS = new HashMap<>();

    private EntityAnimationClips() {
    }

    /** Registra un clip. Un id o una definicion nulos no rompen nada: no se registran. (o_o) */
    public static void register(String id, AnimationDefinition definition) {
        if (id == null || id.isBlank() || definition == null) {
            return;
        }
        CLIPS.put(id, definition);
    }

    /** La definicion del clip, o {@code null} si este cliente no la conoce. (o_o) */
    public static AnimationDefinition get(String id) {
        return id == null ? null : CLIPS.get(id);
    }

    /** Si este cliente conoce el clip. Sirve para los diagnosticos. (o_o) */
    public static boolean has(String id) {
        return id != null && CLIPS.containsKey(id);
    }
}
