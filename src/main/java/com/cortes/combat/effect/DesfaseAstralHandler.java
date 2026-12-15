package com.cortes.combat.effect;

import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.special.AstralRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * El bono del Desfase Astral sobre el dano que el cuerpo <b>termina recibiendo</b>. (o_o)
 *
 * <p><b>Un evento y no un mixin.</b> El golpe se multiplica por el nivel del efecto: diez puntos
 * porcentuales por nivel, tope cincuenta. El cuerpo que lo tiene recibe mas de todo, del rayo y de
 * cualquier otra fuente. (^_^)</p>
 *
 * <p><b>{@code LivingDamageEvent.Pre} y no {@code LivingIncomingDamageEvent}, y esa eleccion es
 * el efecto.</b> El evento entrante corre <em>antes</em> de la armadura, la resistencia y los
 * encantamientos: multiplicar ahi un golpe de 10 contra una armadura que lo deja en 2 da un
 * &quot;+50%&quot; que en la vida del cuerpo son tres decimas. El evento de dano corre despues de
 * esas reducciones y antes de la absorcion, asi que el nivel se lee en lo que de verdad se
 * descuenta. (^_^)</p>
 */
public final class DesfaseAstralHandler {

    private DesfaseAstralHandler() {
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        MobEffectInstance effect = victim.getEffect(ModEffects.desfaseAstral());
        if (effect == null) {
            return;
        }
        float amount = event.getNewDamage();
        if (amount <= 0.0F) {
            return;
        }
        event.setNewDamage(amount * AstralRules.damageMultiplier(effect.getAmplifier()));
    }
}
