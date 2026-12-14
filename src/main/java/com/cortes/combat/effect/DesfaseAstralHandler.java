package com.cortes.combat.effect;

import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.special.AstralRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * El bono del Desfase Astral sobre el dano entrante. (o_o)
 *
 * <p><b>Un evento y no un mixin.</b> El golpe que llega se multiplica por el nivel del efecto:
 * diez puntos porcentuales por nivel, tope cincuenta. El cuerpo que lo tiene recibe mas de todo,
 * del rayo y de cualquier otra fuente. (^_^)</p>
 */
public final class DesfaseAstralHandler {

    private DesfaseAstralHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        MobEffectInstance effect = victim.getEffect(ModEffects.desfaseAstral());
        if (effect == null) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        event.setAmount(amount * AstralRules.damageMultiplier(effect.getAmplifier()));
    }
}
