package com.cortes.combat.stance;

import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.weaponpack.WeaponPackSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Convierte el bloque {@code modes} de un pack en el {@link StanceSet} que el motor usa. (o_o)
 *
 * <p><b>Es el puente entre el YAML y el modelo puro</b>, y por eso vive en su propio sitio: el
 * parser no sabe de stances y el motor no sabe de YAML. El resultado se cachea por la forma del
 * bloque, que es estable mientras el pack no cambie -- y {@code /cc reload} crea una forma nueva,
 * asi que no hace falta invalidar nada a mano.</p>
 */
public final class StanceSets {

    private static final ConcurrentHashMap<WeaponPackSpec.Modes, StanceSet> CACHE =
            new ConcurrentHashMap<>();

    private StanceSets() {
    }

    public static StanceSet from(WeaponPackSpec.Modes modes) {
        if (modes == null || modes.isEmpty()) {
            return StanceSet.none();
        }
        StanceSet cached = CACHE.get(modes);
        if (cached != null) {
            return cached;
        }
        StanceSet built = build(modes);
        StanceSet previous = CACHE.putIfAbsent(modes, built);
        return previous != null ? previous : built;
    }

    private static StanceSet build(WeaponPackSpec.Modes modes) {
        List<StanceMode> built = new ArrayList<>();
        for (WeaponPackSpec.Mode mode : modes.modes()) {
            List<StanceSpec> stances = new ArrayList<>();
            for (WeaponPackSpec.Stance stance : mode.stances()) {
                stances.add(new StanceSpec(stance.id(), stance.reach(),
                        stance.cone() == null ? null : stance.cone().horizontal(),
                        stance.cone() == null ? null : stance.cone().vertical(),
                        stance.chargeTicks(), stance.interval(), stance.damagePoints(),
                        knockback(stance.knockback())));
            }
            built.add(new StanceMode(mode.id(), StanceVerb.byId(mode.verb()), stances,
                    mode.defaultStance()));
        }
        return new StanceSet(built, modes.defaultMode());
    }

    private static KnockbackProfile knockback(WeaponPackSpec.Knockback kb) {
        if (kb == null) {
            return null;
        }
        return new KnockbackProfile(
                kb.horizontal() == null ? 0.0F : kb.horizontal(),
                kb.vertical() == null ? 0.0F : kb.vertical());
    }
}
