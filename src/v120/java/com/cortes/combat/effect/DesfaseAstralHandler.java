package com.cortes.combat.effect;

import com.cortes.combat.platform.CombatState;
import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.registry.ModParticleTypes;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.special.AstralRules;
import com.cortes.combat.state.DesfaseCollapse;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La pata 1.20.1 del Desfase Astral: misma deuda, mismo colapso en capas y misma forma. (o_o)
 *
 * <p><b>Mismos numeros y mismo momento.</b> {@code LivingDamageEvent} corre despues de armadura,
 * resistencia y encantamientos, igual que {@code LivingDamageEvent.Pre} en 1.21.1; la diferencia
 * de la pata es el nombre del evento, el nombre del lector ({@code getAmount}) y el evento de tick
 * ({@code LivingTickEvent}). Lo unico que se toca del dano es acumular, nunca reescribirlo. (^_^)</p>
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
        int level = AstralRules.collapseLayers(effect.getAmplifier());
        DesfaseCollapse state = CombatState.desfaseCollapse(victim);
        CombatState.setDesfaseCollapse(victim, state.gain(amount, level));
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living != null && living.level() instanceof ServerLevel level) {
            tick(level, living);
        }
    }

    /** Un tick de la deuda: espera al efecto, y cuando se apaga entrega las capas en sucesion. (o_o) */
    static void tick(ServerLevel level, LivingEntity living) {
        DesfaseCollapse state = CombatState.desfaseCollapse(living);
        if (state.equals(DesfaseCollapse.NONE)) {
            return;
        }
        if (!living.isAlive() || living.isRemoved()) {
            CombatState.setDesfaseCollapse(living, DesfaseCollapse.NONE);
            return;
        }
        if (state.empty()) {
            CombatState.setDesfaseCollapse(living, DesfaseCollapse.NONE);
            return;
        }
        if (state.hitsLeft() > 0) {
            if (state.timer() > 0) {
                CombatState.setDesfaseCollapse(living, state.tick());
                return;
            }
            // Una capa colapsa: golpe como magia (ya paso armadura) y sin inmunidad que lo frene. (o_o)
            living.invulnerableTime = 0;
            living.hurt(level.damageSources().magic(), state.perHit());
            burst(level, living, state.hitsLeft());
            CombatState.setDesfaseCollapse(living, state.hit());
            return;
        }
        // Deuda esperando: si el efecto sigue, se sigue acumulando; si se apago, se reparte. (o_o)
        if (living.getEffect(ModEffects.desfaseAstral()) != null) {
            return;
        }
        DesfaseCollapse released = state.release();
        CombatState.setDesfaseCollapse(living, released.hitsLeft() > 0 ? released : DesfaseCollapse.NONE);
    }

    /** El estallido de una capa: pixeles astrales, agujas y la marca. (o_o) */
    private static void burst(ServerLevel level, LivingEntity living, int layer) {
        double y = living.getY() + living.getBbHeight() * 0.5D;
        level.sendParticles(ModParticleTypes.COLIMADOR_SPARK.get(), living.getX(), y, living.getZ(),
                14, 0.3D, 0.3D, 0.3D, 0.08D);
        level.sendParticles(ParticleTypes.END_ROD, living.getX(), y, living.getZ(),
                6, 0.25D, 0.25D, 0.25D, 0.05D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, living.getX(), y, living.getZ(),
                6, 0.3D, 0.3D, 0.3D, 0.04D);
        var event = CombatSounds.event("cortescombat:desfase_mark");
        if (event != null) {
            level.playSound(null, living.getX(), y, living.getZ(), event, SoundSource.PLAYERS, 0.9F,
                    0.9F + 0.12F * (AstralRules.MAX_LEVEL - layer));
        }
    }
}
