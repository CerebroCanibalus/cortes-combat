package com.cortes.combat.effect;

import com.cortes.combat.net.DesfaseSyncPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.registry.ModParticleTypes;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.special.AstralRules;
import com.cortes.combat.state.DesfaseCollapse;
import com.cortes.combat.state.DesfaseSync;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
        // **Cada golpe acumulado estalla**: las particulas del rayo, mas violentas por nivel. (o_o)
        if (victim.level() instanceof ServerLevel level_) {
            impactBurst(level_, victim, level);
        }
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
        // **El espejo del cliente primero**: el aura y las replicas del modelo lo leen en
        // cuanto el paquete llega, sin esperar a que el cliente pregunte por el efecto. (o_o)
        syncVisual(living);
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
        // **El colapso es el estallido mas violento**: tres veces el impacto, abierto y rapido. (o_o)
        level.sendParticles(ModParticleTypes.COLIMADOR_SPARK.get(), living.getX(), y, living.getZ(),
                24 + 8 * layer, 0.55D, 0.55D, 0.55D, 0.30D);
        level.sendParticles(ParticleTypes.END_ROD, living.getX(), y, living.getZ(),
                12 + 2 * layer, 0.45D, 0.45D, 0.45D, 0.20D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, living.getX(), y, living.getZ(),
                12 + 2 * layer, 0.55D, 0.55D, 0.55D, 0.16D);
        var event = CombatSounds.event("cortescombat:desfase_mark");
        if (event != null) {
            level.playSound(null, living.getX(), y, living.getZ(), event, SoundSource.PLAYERS, 0.9F,
                    0.9F + 0.12F * (AstralRules.MAX_LEVEL - layer));
        }
    }

    /** El estallido de cada golpe acumulado: las particulas del rayo, mas violentas por nivel. (o_o) */
    private static void impactBurst(ServerLevel level, LivingEntity living, int layers) {
        double x = living.getX();
        double y = living.getY() + living.getBbHeight() * 0.55D;
        double z = living.getZ();
        level.sendParticles(ModParticleTypes.COLIMADOR_SPARK.get(), x, y, z,
                10 + 6 * layers, 0.45D, 0.45D, 0.45D, 0.35D);
        level.sendParticles(ParticleTypes.END_ROD, x, y, z,
                4 + 2 * layers, 0.40D, 0.40D, 0.40D, 0.22D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z,
                4 + 2 * layers, 0.50D, 0.50D, 0.50D, 0.18D);
    }

    /** Cada cuantos ticks se reenvia el espejo para que el reloj del cliente no derive. (o_o) */
    private static final int SYNC_REFRESH_TICKS = 20;

    /**
     * Mantiene al cliente al dia con el Desfase de este cuerpo: manda el nivel al cambiar y una
     * vez por segundo, y el borrado cuando el efecto se apaga. (o_o)
     *
     * <p><b>Existe porque un mob no recibe el efecto en su cliente.</b> Vanilla solo manda el
     * paquete de efecto al propio jugador y a los pasajeros; el aura y las replicas del modelo
     * necesitan un espejo explicito, y este es el lado que lo llena. (^_^)</p>
     */
    private static void syncVisual(LivingEntity living) {
        MobEffectInstance effect = living.getEffect(ModEffects.desfaseAstral());
        DesfaseSync state = CombatState.desfaseSync(living);
        if (effect == null) {
            if (state.active()) {
                CombatState.setDesfaseSync(living, DesfaseSync.NONE);
                broadcastVisual(living, -1, 0);
            }
            return;
        }
        int amplifier = Math.max(0, Math.min(AstralRules.MAX_AMPLIFIER, effect.getAmplifier()));
        if (state.amplifier() == amplifier && state.refreshIn() > 0) {
            CombatState.setDesfaseSync(living, state.counting());
            return;
        }
        CombatState.setDesfaseSync(living, new DesfaseSync(amplifier, SYNC_REFRESH_TICKS));
        broadcastVisual(living, amplifier, effect.getDuration());
    }

    /** El paquete a los que ven el cuerpo, y a el mismo si es un jugador. (o_o) */
    private static void broadcastVisual(LivingEntity living, int amplifier, int durationTicks) {
        DesfaseSyncPayload payload = new DesfaseSyncPayload(living.getId(), amplifier,
                durationTicks);
        CombatPackets.sendToPlayersTrackingEntity(living, payload);
        if (living instanceof ServerPlayer self) {
            CombatPackets.sendToPlayer(self, payload);
        }
    }
}
