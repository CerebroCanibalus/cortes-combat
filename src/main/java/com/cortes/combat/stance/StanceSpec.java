package com.cortes.combat.stance;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;

/**
 * Los números de una stance, <b>todos opcionales</b>: lo que se omite cae a la capa de abajo. (o_o)
 *
 * <p>Es la capa más específica del sistema. Un campo nulo significa "no me pronuncio", igual que
 * en el YAML de packs, y por eso una stance puede cambiar solo el alcance y dejar el resto del
 * arma intacto. Los métodos {@code resolve*} aplican esa regla campo por campo, así el motor no
 * repite la pregunta en cada lugar.</p>
 */
public record StanceSpec(
        String id,
        Float reachDistance,
        Float coneHorizontal,
        Float coneVertical,
        Integer chargeTicks,
        Integer interval,
        Float damagePoints,
        KnockbackProfile knockback) {

    public StanceSpec {
        if (id == null || id.isBlank()) {
            id = "default";
        }
    }

    /** Una stance que no toca nada: cae entera a la capa de abajo. (o_o) */
    public static StanceSpec empty(String id) {
        return new StanceSpec(id, null, null, null, null, null, null, null);
    }

    /** El cono efectivo: cada eje cae al base si la stance no lo declara. (o_o) */
    public ReachProfile resolveReach(ReachProfile base) {
        if (base == null) {
            return null;
        }
        return new ReachProfile(
                reachDistance != null ? reachDistance : base.distance(),
                coneHorizontal != null ? coneHorizontal : base.horizontalAngle(),
                coneVertical != null ? coneVertical : base.verticalAngle());
    }

    /**
     * La carga efectiva: la stance solo mueve los <b>ticks</b>; el bono y la puerta son del arma. (o_o)
     *
     * <p>Así una stance puede hacer la carga más lenta o más rápida sin redefinir cuánto vale un
     * golpe cargado, que es una decisión del perfil y no de la postura.</p>
     */
    public ChargeProfile resolveCharge(ChargeProfile base) {
        if (base == null) {
            return null;
        }
        int ticks = chargeTicks != null ? Math.max(1, chargeTicks) : base.fullChargeTicks();
        return new ChargeProfile(base.canCharge(), base.bonus(), ticks);
    }

    /** El tempo: la stance puede pisar el intervalo; nunca queda en cero. (o_o) */
    public int resolveInterval(int base) {
        return interval != null ? Math.max(1, interval) : base;
    }

    /** El daño en puntos, si la stance lo declara; si no, el del arma. (o_o) */
    public float resolveDamage(float base) {
        return damagePoints != null ? Math.max(0.0F, damagePoints) : base;
    }

    /** El empuje, si la stance lo declara; si no, el del arma. (o_o) */
    public KnockbackProfile resolveKnockback(KnockbackProfile base) {
        return knockback != null ? knockback : base;
    }
}
