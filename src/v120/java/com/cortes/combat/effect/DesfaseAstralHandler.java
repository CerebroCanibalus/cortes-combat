package com.cortes.combat.effect;

import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.special.AstralRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La pata 1.20.1 del bono del Desfase Astral. (o_o)
 * Mismo numero y mismo momento; el evento de dano tiene otro nombre. (^_^)
 */
public final class DesfaseAstralHandler {

    private DesfaseAstralHandler() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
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
