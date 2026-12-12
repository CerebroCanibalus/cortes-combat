package com.cortes.combat.anim;

import com.cortes.combat.platform.CombatPackets;

import net.minecraft.world.entity.Entity;

/**
 * La cara del servidor de la libreria: <b>reproducir una animacion en una entidad</b>. (o_o)
 *
 * <p><b>La animacion es del cliente; el servidor solo manda el nombre.</b> Esto empaqueta el id
 * del clip y la duracion y lo manda a quien esta viendo la entidad. La definicion, los huesos y el
 * modelo viven en el cliente, donde tienen que vivir. (o_o)</p>
 *
 * <p><b>Dependencia de red, una sola.</b> {@link CombatPackets} es la fachada de paquetes del
 * proyecto; una libreria copiada a otro mod cambia esta llamada por su propio emisor y el resto de
 * la clase sigue igual. (o_o)</p>
 */
public final class EntityAnimations {

    private EntityAnimations() {
    }

    /** Reproduce el clip en la entidad, para los que la estan viendo. (o_o) */
    public static void play(Entity entity, String clip, int ticks) {
        if (entity == null || clip == null || clip.isBlank() || ticks <= 0) {
            return;
        }
        CombatPackets.sendToPlayersTrackingEntity(entity,
                new EntityAnimationPayload(entity.getId(), clip, ticks));
    }

    /** Corta lo que la entidad tenga corriendo. (o_o) */
    public static void stop(Entity entity) {
        if (entity == null) {
            return;
        }
        CombatPackets.sendToPlayersTrackingEntity(entity,
                new EntityAnimationPayload(entity.getId(), "", 0));
    }
}
