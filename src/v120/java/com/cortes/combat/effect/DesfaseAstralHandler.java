package com.cortes.combat.effect;

import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.special.AstralRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La pata 1.20.1 del bono del Desfase Astral. (o_o)
 *
 * <p>Mismo numero y mismo <b>momento</b>: {@code LivingDamageEvent} corre despues de armadura,
 * resistencia y encantamientos, igual que {@code LivingDamageEvent.Pre} en 1.21.1. El
 * {@code LivingHurtEvent} que estaba antes corria sobre el golpe crudo y la armadura se comia el
 * bono. (^_^)</p>
 */
public final class DesfaseAstralHandler {

    private DesfaseAstralHandler() {
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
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
