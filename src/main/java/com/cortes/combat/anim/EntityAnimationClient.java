package com.cortes.combat.anim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.joml.Vector3f;

/**
 * El estado del cliente de la libreria: que entidad tiene que animacion y desde cuando. (o_o)
 *
 * <p><b>El servidor manda el id y la duracion; el modelo lo dibuja.</b> Cada entrada guarda el
 * tick de arranque del mundo del cliente, y {@link #apply} calcula los ticks pasados con el reloj
 * de render: la pose se interpola con el frame, no con los paquetes. (o_o)</p>
 *
 * <p><b>Solo modelos jerarquicos.</b> {@code KeyframeAnimations} busca los huesos por nombre y
 * suma rotaciones/posiciones; eso es lo que hace un {@link HierarchicalModel}. Cualquier otro
 * modelo se ignora sin romper nada. (o_o)</p>
 */
public final class EntityAnimationClient {

    /** Un colchon de ticks antes de tirar una entrada que nunca se dibujo. (o_o) */
    private static final int STALE = 20;

    private record Active(String clip, long start, int ticks) {
    }

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    private EntityAnimationClient() {
    }

    /** Lo que llega del servidor: quien arranca que clip y por cuanto. (o_o) */
    public static void accept(EntityAnimationPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        if (payload.ticks() <= 0) {
            ACTIVE.remove(payload.entityId());
            return;
        }
        if (payload.entityId() <= 0 || payload.clip() == null || payload.clip().isBlank()) {
            return;
        }
        ACTIVE.put(payload.entityId(), new Active(payload.clip(),
                minecraft.level.getGameTime(), payload.ticks()));
    }

    /**
     * Aplica el clip al modelo, si esta entidad tiene uno corriendo. (o_o)
     *
     * <p>Se llama justo despues de {@code EntityModel#setupAnim}: las piezas ya estan reseteadas y
     * con la pose de vanilla puesta, asi que los canales suman encima. (o_o)</p>
     */
    public static void apply(EntityModel<?> model, LivingEntity entity, float ageInTicks) {
        if (!(model instanceof HierarchicalModel<?> hierarchical)) {
            return;
        }
        Active active = ACTIVE.get(entity.getId());
        if (active == null) {
            return;
        }
        AnimationDefinition definition = EntityAnimationClips.get(active.clip());
        if (definition == null) {
            ACTIVE.remove(entity.getId());
            return;
        }
        float elapsed = elapsedTicks(entity, active, ageInTicks);
        if (elapsed < 0.0F) {
            return;
        }
        if (elapsed > active.ticks()) {
            ACTIVE.remove(entity.getId());
            return;
        }
        KeyframeAnimations.animate(hierarchical, definition, (long) (elapsed * 50.0F), 1.0F,
                new Vector3f());
    }

    /** Ticks desde el arranque, con la fraccion del frame para que la pose no vaya a saltos. (o_o) */
    private static float elapsedTicks(LivingEntity entity, Active active, float ageInTicks) {
        float partial = ageInTicks - (float) Math.floor(ageInTicks);
        return (entity.level().getGameTime() - active.start()) + partial;
    }

    /**
     * Si esa entidad esta corriendo ese clip. (o_o)
     *
     * <p><b>Lo pregunta el mixin de la muerte.</b> El cadaver del Warden tiene que quedarse de pie
     * mientras el requiem lo dibuja, y el unico lado que sabe que el requiem existe es el cliente,
     * que recibio el clip. La puerta se cierra cuando el clip se vence: ahi el modelo vuelve a
     * vanilla y la muerte termina como siempre. (o_o)</p>
     */
    public static boolean isPlaying(net.minecraft.world.entity.Entity entity, String clip) {
        if (entity == null || clip == null) {
            return false;
        }
        Active active = ACTIVE.get(entity.getId());
        return active != null && clip.equals(active.clip());
    }

    /** Un paso del cliente: tira las entradas vencidas y las de un mundo que ya no esta. (o_o) */
    public static void tick(Minecraft minecraft) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        if (minecraft == null || minecraft.level == null) {
            clear();
            return;
        }
        long now = minecraft.level.getGameTime();
        Iterator<Map.Entry<Integer, Active>> entries = ACTIVE.entrySet().iterator();
        while (entries.hasNext()) {
            Active active = entries.next().getValue();
            if (now - active.start() > active.ticks() + STALE) {
                entries.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
