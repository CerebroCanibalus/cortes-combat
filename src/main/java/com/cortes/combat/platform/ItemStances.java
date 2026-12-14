package com.cortes.combat.platform;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.special.HalberdStances;
import com.cortes.combat.stance.ActiveStance;
import com.cortes.combat.stance.StanceMode;
import com.cortes.combat.stance.StanceSet;
import com.cortes.combat.stance.StanceSpec;
import com.cortes.combat.stance.StanceVerb;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * De qué arma es este stack, y qué stances ofrece. (o_o)
 *
 * <p><b>Hoy solo la alabarda sabe de modos</b>; el resto devuelve {@link StanceSet#none()} y el
 * sistema ni se entera. Cuando el loader de packs exista, esta clase es el unico sitio que
 * cambia: el motor ya pregunta por acá y no por un item concreto.</p>
 */
public final class ItemStances {

    /** Los desajustes ya avisados, para no imprimir una linea por frame. (o_o) */
    private static final Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ItemStances() {
    }

    public static StanceSet of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return StanceSet.none();
        }
        // **El pack manda.** Si el arma declara `modes` en su YAML, esos son sus stances, sea
        // nuestra, vanilla, de otro mod o creada por el pack. **Se pregunta a CUALQUIER entrada
        // que matchee, no solo a la ganadora del balance**, porque el archivo de balance escribe
        // una entrada por id sin modos y es mas especifica que el tag. La alabarda cae a su tabla
        // horneada solo si ningun pack declara modos. (o_o)
        com.cortes.combat.weaponpack.WeaponPackSpec.Modes packModes =
                com.cortes.combat.weaponpack.WeaponPackStore.modesFor(stack);
        if (packModes != null && !packModes.isEmpty()) {
            return com.cortes.combat.stance.StanceSets.from(packModes);
        }
        WeaponProfile profile = WeaponData.weaponProfile(stack);
        if (profile == WeaponProfile.HALBERD) {
            return HalberdStances.set();
        }
        return StanceSet.none();
    }

    /**
     * El verbo de ataque de la postura activa, o {@link StanceVerb#DEFAULT} si el arma no tiene
     * modos. (o_o)
     *
     * <p>Es la pregunta que el motor hace en el release para decidir entre un target y el arco
     * entero; vive acá para que el cliente y el server la contesten con la misma funcion.</p>
     */
    public static StanceVerb verb(ItemStack stack) {
        StanceSet set = of(stack);
        ActiveStance active = resolved(stack);
        if (set.isEmpty() || active == null) {
            return StanceVerb.DEFAULT;
        }
        return set.verb(active.modeId());
    }

    /**
     * La postura <b>resuelta</b> del stack, o {@code null} si el arma no tiene modos. (o_o)
     *
     * <p><b>Una sola puerta, y es la correccion de esta ronda.</b> Antes habia tres lecturas del
     * mismo estado y cada una resolvia a su manera: {@code WeaponStats} pedia el
     * {@link StanceSpec}, {@link #verb} pedia el verbo por el id crudo, y el marcador preguntaba
     * el verbo otra vez. Con el mismo componente las tres podian contestar cosas distintas --
     * exactamente el reporte "la distancia golpeable no cambia entre posturas y no coincide con el
     * cono" -- porque {@code StanceSet#spec} cae a la postura de nacimiento <em>en silencio</em>
     * cuando el id no aparece, mientras {@code StanceSet#verb} cae a {@code THRUST}. Un estado,
     * una resolucion, y los tres numeros salen de aca.</p>
     */
    public static ActiveStance resolved(ItemStack stack) {
        StanceSet set = of(stack);
        if (set.isEmpty()) {
            return null;
        }
        ActiveStance active = WeaponData.activeStance(stack);
        if (active == null) {
            return set.start();
        }
        ActiveStance valid = set.normalize(active.modeId(), active.stanceId());
        if (valid == null || !active.equals(valid)) {
            // **No se arregla en silencio.** El componente trae un id que el set no tiene (un pack
            // reescrito, un id renombrado, una stance borrada): se cae al molde, que es lo unico
            // honesto, pero la linea dice que paso y con que ids. Callarlo es lo que hizo que el
            // cono del corte se dibujara con el arma en lanza sin que nadie supiera por que. (o_o)
            reportMismatch(stack, active, valid);
        }
        return valid;
    }

    /** El spec de la postura resuelta. La usan los numeros y el marcador, la misma. (o_o) */
    public static StanceSpec spec(ItemStack stack) {
        StanceSet set = of(stack);
        ActiveStance active = resolved(stack);
        if (set.isEmpty() || active == null) {
            return null;
        }
        StanceMode mode = set.mode(active.modeId());
        return mode == null ? null : mode.stance(active.stanceId());
    }

    private static void reportMismatch(ItemStack stack, ActiveStance asked, ActiveStance got) {
        String key = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()))
                + "|" + asked + "->" + got;
        if (!WARNED.add(key)) {
            return;
        }
        com.cortes.combat.CortesCombat.LOGGER.warn("[stance] el componente pide {} y el set resuelve {}; se usa el "
                        + "molde. Modos del set: {}", asked, got,
                of(stack).modes().stream().map(m -> m.id() + ":" + m.verb()).toList());
    }

    /** El id del modo activo, o {@code null} si el arma no tiene modos. (o_o) */
    public static String modeId(ItemStack stack) {
        ActiveStance active = resolved(stack);
        return active == null ? null : active.modeId();
    }
}
