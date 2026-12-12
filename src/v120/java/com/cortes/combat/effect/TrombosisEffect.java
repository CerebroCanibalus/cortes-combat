package com.cortes.combat.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * The 1.20.1 body of Trombosis. Same coagulo, older tick contract. (o_o)
 *
 * <p><b>{@code void applyEffectTick} + {@code isDurationEffectTick} instead of the 1.21.1 boolean
 * pair.</b> The rule is identical: quieto no cobra, correr o estar en el aire si. See the shared
 * twin for the long version.</p>
 */
public class TrombosisEffect extends MobEffect {

    /** Lo que cobra cada pulso con el cuerpo exigido. Un corazon si se activa solo. (o_o) */
    public static final float DAMAGE = 1.0F;

    /** Cada cuantos ticks se cobra. (o_o) */
    public static final int INTERVAL_TICKS = 10;

    /** La velocidad horizontal de carrera, al cuadrado (0,25 bloques por tick). (o_o) */
    private static final double RUN_SPEED_SQR = 0.0625D;

    public TrombosisEffect() {
        super(MobEffectCategory.HARMFUL, 0x5A1F2E);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide() || !straining(entity)) {
            return;
        }
        entity.hurt(entity.damageSources().magic(), DAMAGE * (amplifier + 1));
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % INTERVAL_TICKS == 0;
    }

    private static boolean straining(LivingEntity entity) {
        boolean running = entity.isSprinting()
                || entity.getDeltaMovement().horizontalDistanceSqr() > RUN_SPEED_SQR;
        boolean airborne = !entity.onGround() && !entity.isInWater() && !entity.onClimbable();
        return running || airborne;
    }
}
