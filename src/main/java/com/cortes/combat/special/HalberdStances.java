package com.cortes.combat.special;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.stance.StanceMode;
import com.cortes.combat.stance.StanceSet;
import com.cortes.combat.stance.StanceSpec;
import com.cortes.combat.stance.StanceVerb;

import java.util.List;

/**
 * La tabla horneada de la alabarda, que ahora es <b>la red de seguridad</b>. (o_o)
 *
 * <p><b>La fuente en juego es el YAML</b>: {@code builtin.yaml} declara los modos de la alabarda
 * por id y {@code ItemStances} los prefiere. Esto queda para el caso en que el pack no este
 * cargado -- tests que no leen packs, o un fallo de carga -- y por eso los numeros tienen que
 * seguir coincidiendo con el YAML. Si se cambia uno, se cambia el otro.</p>
 */
public final class HalberdStances {

    /** Dos modos, una stance por modo, y nace en corte. Construida una vez. (o_o) */
    private static final StanceSet SET = build();

    private HalberdStances() {
    }

    public static StanceSet set() {
        return SET;
    }

    private static StanceSet build() {
        StanceMode cut = new StanceMode(HalberdMode.CUT.id(), StanceVerb.SWEEP_ON_CHARGE,
                List.of(spec(HalberdMode.CUT)), "estandar");
        StanceMode lance = new StanceMode(HalberdMode.LANCE.id(), StanceVerb.THRUST,
                List.of(spec(HalberdMode.LANCE)), "estandar");
        return new StanceSet(List.of(cut, lance), HalberdMode.DEFAULT.id());
    }

    private static StanceSpec spec(HalberdMode mode) {
        ReachProfile reach = HalberdModes.reach(mode);
        ChargeProfile charge = HalberdModes.charge(mode);
        return new StanceSpec("estandar",
                reach.distance(), reach.horizontalAngle(), reach.verticalAngle(),
                charge.fullChargeTicks(), HalberdModes.interval(mode), null, null);
    }
}
