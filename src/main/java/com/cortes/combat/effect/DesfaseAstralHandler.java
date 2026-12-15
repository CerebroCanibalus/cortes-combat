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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * El Desfase Astral: guarda la parte amplificada de cada golpe y la cobra al apagarse el efecto
 * como capas dimensionales que colapsan sobre el cuerpo, una por nivel y en sucesion. (o_o)
 *
 * <p><b>Un evento y no un mixin.</b> El bono es diez puntos porcentuales por nivel sobre el dano
 * que el cuerpo <b>ya paso por armadura y resistencia</b>, por eso se lee en
 * {@code LivingDamageEvent.Pre} (1.21.1) / {@code LivingDamageEvent} (1.20.1). Pero no se aplica
 * en el momento: se acumula en el attachment de colapso y, cuando el efecto desaparece, se reparte
 * en una capa por nivel y se entrega en golpes sucesivos, uno cada
 * {@link AstralRules#COLLAPSE_INTERVAL_TICKS} ticks. (^_^)</p>
 *
 * <p><b>El ultimo golpe ignora armadura porque es un bono ya calculado sobre el dano neto</b>: se
 * entrega como {@code magic}, que no pasa por la reduccion, y se limpia {@code invulnerableTime}
 * antes de cada capa para que la inmunidad del juego no se coma ninguna. (o_o)</p>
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
        int level = AstralRules.collapseLayers(effect.getAmplifier());
        DesfaseCollapse state = CombatState.desfaseCollapse(victim);
        CombatState.setDesfaseCollapse(victim, state.gain(amount, level));
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity living
                && living.level() instanceof ServerLevel level) {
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
