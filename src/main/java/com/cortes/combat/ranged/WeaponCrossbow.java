package com.cortes.combat.ranged;

import com.cortes.combat.platform.WeaponData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

/**
 * El puente entre un stack de ballesta y su modulo/nivel, y entre un perno y los datos que lo
 * tiraron.
 *
 * <p><b>Dos preguntas y un dato.</b> El modulo y el nivel de una ballesta se leen del componente;
 * los de un perno ya en vuelo se leen de su {@code persistentData}, porque el perno no lleva el
 * arma (en 1.21.1 {@code firedFromWeapon} no se sincroniza, y el impacto y el sonido corren en el
 * servidor). Para el cliente (la cuerda del Arpon) ademas se copian al {@code SynchedEntityData}
 * via {@link CrossbowArrowSync}. (o_o)</p>
 */
public final class WeaponCrossbow {

    /** La clave del id del modulo en el {@code persistentData} de un perno. */
    public static final String TAG = "cortescombat_module";

    /** La clave del nivel de la plantilla en el {@code persistentData} de un perno. (o_o) */
    public static final String TAG_LEVEL = "cortescombat_level";

    /** Rebotes restantes en bloque y entre entidades. (o_o) */
    public static final String TAG_BLOCK_BOUNCES = "cortescombat_block_bounces";
    public static final String TAG_ENTITY_BOUNCES = "cortescombat_entity_bounces";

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

    /** El nivel de refuerzo de una ballesta, 0..4. (o_o) */
    public static int levelOf(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) {
            return 0;
        }
        return CrossbowRules.clampLevel(WeaponData.crossbowLevel(weapon));
    }

    /** Escribe el modulo en el perno, para que el impacto sepa que hacer. (o_o) */
    public static void mark(Projectile projectile, CrossbowModule module) {
        mark(projectile, module, 0);
    }

    /** Escribe modulo y nivel en el perno, y los copia al dato sincronizado. (o_o) */
    public static void mark(Projectile projectile, CrossbowModule module, int level) {
        if (projectile == null) {
            return;
        }
        CrossbowModule safe = module == null ? CrossbowModule.NONE : module;
        int clamped = CrossbowRules.clampLevel(level);
        if (safe != CrossbowModule.NONE) {
            projectile.getPersistentData().putString(TAG, safe.id());
        }
        if (clamped > 0) {
            projectile.getPersistentData().putInt(TAG_LEVEL, clamped);
        }
        if (projectile instanceof CrossbowArrowSync sync) {
            sync.ccSetModule(safe.ordinal());
            sync.ccSetLevel(clamped);
            sync.ccSetOwner(projectile.getOwner() == null ? -1 : projectile.getOwner().getId());
            // **La cuerda del Arpon nace prendida**: el cliente la ve volar y el servidor la apaga
            // cuando el perno se clava. (o_o)
            sync.ccSetRope(safe == CrossbowModule.ARPON);
        }
    }

    /** El modulo de un perno: el tag del servidor o, en el cliente, el id sincronizado. (o_o) */
    public static CrossbowModule moduleOf(Entity projectile) {
        if (projectile == null) {
            return CrossbowModule.NONE;
        }
        CrossbowModule byTag = CrossbowModule.byId(projectile.getPersistentData().getString(TAG));
        if (byTag != CrossbowModule.NONE) {
            return byTag;
        }
        if (projectile instanceof CrossbowArrowSync sync) {
            int ordinal = sync.ccModule();
            CrossbowModule[] values = CrossbowModule.values();
            if (ordinal > 0 && ordinal < values.length) {
                return values[ordinal];
            }
        }
        return CrossbowModule.NONE;
    }

    /** El nivel del perno en vuelo, 0..4. En el cliente sale del dato sincronizado. (o_o) */
    public static int levelOf(Entity projectile) {
        if (projectile == null) {
            return 0;
        }
        int byTag = projectile.getPersistentData().getInt(TAG_LEVEL);
        if (byTag > 0) {
            return CrossbowRules.clampLevel(byTag);
        }
        if (projectile instanceof CrossbowArrowSync sync) {
            return CrossbowRules.clampLevel(sync.ccLevel());
        }
        return 0;
    }

    /** Prende o apaga la cuerda del Arpon en el cliente. (o_o) */
    public static void setRope(Projectile projectile, boolean rope) {
        if (projectile instanceof CrossbowArrowSync sync) {
            sync.ccSetRope(rope);
        }
    }

    /** El nivel del Sigilo que el jugador tiene en la mano, o -1 si no lleva ninguno. (o_o) */
    public static int heldStealthLevel(Player player) {
        if (player == null) {
            return -1;
        }
        int best = -1;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (moduleOf(stack) == CrossbowModule.SIGILO) {
                best = Math.max(best, levelOf(stack));
            }
        }
        return best;
    }

    /** Rebotes restantes por bloque; si no hay dato devuelve {@code fallback}. (o_o) */
    public static int blockBounces(Entity projectile, int fallback) {
        if (projectile == null || !projectile.getPersistentData().contains(TAG_BLOCK_BOUNCES)) {
            return fallback;
        }
        return projectile.getPersistentData().getInt(TAG_BLOCK_BOUNCES);
    }

    public static void setBlockBounces(Entity projectile, int left) {
        if (projectile != null) {
            projectile.getPersistentData().putInt(TAG_BLOCK_BOUNCES, left);
        }
    }

    /** Rebotes restantes entre entidades. (o_o) */
    public static int entityBounces(Entity projectile, int fallback) {
        if (projectile == null || !projectile.getPersistentData().contains(TAG_ENTITY_BOUNCES)) {
            return fallback;
        }
        return projectile.getPersistentData().getInt(TAG_ENTITY_BOUNCES);
    }

    public static void setEntityBounces(Entity projectile, int left) {
        if (projectile != null) {
            projectile.getPersistentData().putInt(TAG_ENTITY_BOUNCES, left);
        }
    }

    /** Si el perno lo tiro el modulo de Sigilo y por lo tanto no hace ruido. (o_o) */
    public static boolean isSilent(Projectile projectile) {
        return moduleOf(projectile).silent();
    }
}
