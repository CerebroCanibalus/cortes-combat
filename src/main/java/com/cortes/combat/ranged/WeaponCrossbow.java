package com.cortes.combat.ranged;

import com.cortes.combat.platform.WeaponData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

/**
 * El puente entre un stack de ballesta y su modulo, y entre un perno y el modulo que lo tiro.
 *
 * <p><b>Dos preguntas y un dato.</b> El modulo de una ballesta se lee del componente; el de un
 * perno ya en vuelo se lee de su {@code persistentData}, porque el perno no lleva el arma (en
 * 1.21.1 {@code firedFromWeapon} no se sincroniza, y el impacto y el sonido corren en el
 * servidor). Es el mismo id en los dos lados y por eso hay una sola clave. (o_o)</p>
 */
public final class WeaponCrossbow {

    /** La clave del id del modulo en el {@code persistentData} de un perno. */
    public static final String TAG = "cortescombat_module";

    private WeaponCrossbow() {
    }

    /** El modulo de una ballesta, o {@link CrossbowModule#NONE}. (o_o) */
    public static CrossbowModule moduleOf(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) {
            return CrossbowModule.NONE;
        }
        CrossbowModule module = WeaponData.crossbowModule(weapon);
        return module == null ? CrossbowModule.NONE : module;
    }

    /** Escribe el modulo en el perno, para que el impacto sepa que hacer. (o_o) */
    public static void mark(Projectile projectile, CrossbowModule module) {
        if (projectile != null && module != null && module != CrossbowModule.NONE) {
            projectile.getPersistentData().putString(TAG, module.id());
        }
    }

    /** El modulo de un perno en vuelo. (o_o) */
    public static CrossbowModule moduleOf(Entity projectile) {
        if (projectile == null) {
            return CrossbowModule.NONE;
        }
        return CrossbowModule.byId(projectile.getPersistentData().getString(TAG));
    }

    /** Si el perno lo tiro el modulo de Sigilo y por lo tanto no hace ruido. (o_o) */
    public static boolean isSilent(Projectile projectile) {
        return moduleOf(projectile).silent();
    }
}
