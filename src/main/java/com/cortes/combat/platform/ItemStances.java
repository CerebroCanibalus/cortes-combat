package com.cortes.combat.platform;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.special.HalberdStances;
import com.cortes.combat.stance.ActiveStance;
import com.cortes.combat.stance.StanceSet;
import com.cortes.combat.stance.StanceVerb;

import net.minecraft.world.item.ItemStack;

/**
 * De qué arma es este stack, y qué stances ofrece. (o_o)
 *
 * <p><b>Hoy solo la alabarda sabe de modos</b>; el resto devuelve {@link StanceSet#none()} y el
 * sistema ni se entera. Cuando el loader de packs exista, esta clase es el unico sitio que
 * cambia: el motor ya pregunta por acá y no por un item concreto.</p>
 */
public final class ItemStances {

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
        if (set.isEmpty()) {
            return StanceVerb.DEFAULT;
        }
        ActiveStance active = WeaponData.activeStance(stack);
        if (active == null) {
            active = set.start();
        }
        return active == null ? StanceVerb.DEFAULT : set.verb(active.modeId());
    }

    /** El id del modo activo, o {@code null} si el arma no tiene modos. (o_o) */
    public static String modeId(ItemStack stack) {
        StanceSet set = of(stack);
        if (set.isEmpty()) {
            return null;
        }
        ActiveStance active = WeaponData.activeStance(stack);
        if (active == null) {
            active = set.start();
        }
        return active == null ? null : active.modeId();
    }
}
