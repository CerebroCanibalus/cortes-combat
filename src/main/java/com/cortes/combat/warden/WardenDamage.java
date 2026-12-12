package com.cortes.combat.warden;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.registry.ModDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * Cuanto de la armadura y de la resistencia ignora un golpe del Warden. (o_o)
 *
 * <p><b>Dos fracciones, y una fuente que las distingue.</b> El golpe basico (el reemplazo del melee
 * de vanilla) atraviesa el 80 %; las habilidades atraviesan el 30 %. El basico tiene su propio tipo
 * de dano ({@code cortescombat:warden_maul}) porque es el unico que necesita una fraccion distinta;
 * las habilidades siguen siendo {@code mobAttack(warden)}, asi que la guardia y el escudo de vanilla
 * las siguen viendo como un golpe de criatura, y la penetracion se pregunta por el causante. (o_o)</p>
 *
 * <p><b>La cuenta NO vive aca: la aplica {@code WardenDamagePenetrationMixin}</b> sobre las dos
 * absorciones de {@code LivingEntity} (armadura y magia). Aca solo se decide la fraccion, que es
 * pura salvo por la config. (o_o)</p>
 */
public final class WardenDamage {

    private WardenDamage() {
    }

    /** La fraccion de lo absorbido que el golpe ignora: 0.0 = nada, 1.0 = todo. (o_o) */
    public static float penetration(DamageSource source) {
        if (source == null) {
            return 0.0F;
        }
        // **La puerta barata primero.** El mixin corre en CADA absorcion de dano de la partida; una
        // bala de esqueleto no puede pagar la construccion del tuning del Warden. (o_o)
        boolean maul = source.is(ModDamageTypes.WARDEN_MAUL);
        if (!maul && !(source.getEntity() instanceof Warden)) {
            return 0.0F;
        }
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return 0.0F;
        }
        // El tipo del basico primero: su causante tambien es el Warden y no puede ganar el 30 %. (o_o)
        return maul ? tuning.meleePenetration() : tuning.abilityPenetration();
    }

    /**
     * El dano que queda despues de ignorar una fraccion de lo absorbido. (o_o)
     *
     * <p>{@code remaining} es lo que vanilla dejo pasar; la diferencia con el dano original es lo
     * que absorbio la armadura (o la resistencia). Ignorar el 30 % es dejar que absorba el 70 %:
     * {@code damage - absorbed * (1 - penetration)}. Puro y con test, para que la cuenta del mixin
     * no sea una linea que nadie puede leer. (o_o)</p>
     */
    public static float afterPenetration(float damage, float remaining, float penetration) {
        if (penetration <= 0.0F) {
            return remaining;
        }
        float absorbed = damage - remaining;
        if (absorbed <= 0.0F) {
            return remaining;
        }
        return damage - absorbed * (1.0F - Math.min(1.0F, penetration));
    }
}
