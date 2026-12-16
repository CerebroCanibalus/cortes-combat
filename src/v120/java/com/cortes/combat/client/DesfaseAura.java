package com.cortes.combat.client;

import com.cortes.combat.registry.ModParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Gemelo 1.20.1 de la marca visible del Desfase Astral: mismo enjambre y mismo reloj. (o_o)
 *
 * <p>El nivel sale del espejo que el servidor llena ({@code ClientDesfase}): en el cliente un
 * mob no tiene el efecto en su mapa de efectos activos. Todo lo demas (los pixeles astrales, el
 * End Rod y el tope por pasada) es el mismo cuerpo que la otra pata. (^_^)</p>
 */
public final class DesfaseAura {

    private static final int INTERVAL = 4;
    private static final double RANGE = 32.0D;
    private static final int BUDGET = 24;

    private DesfaseAura() {
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || level.getGameTime() % INTERVAL != 0L) {
            return;
        }
        List<LivingEntity> marked = level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(RANGE),
                entity -> entity.isAlive() && ClientDesfase.has(entity));
        int budget = BUDGET;
        for (LivingEntity entity : marked) {
            if (budget-- <= 0) {
                return;
            }
            // **El nivel sale del espejo que el servidor llena**: en el cliente un mob no
            // tiene el efecto en activeEffects, solo lo tienen los jugadores. (o_o)
            int level_ = ClientDesfase.level(entity);
            if (level_ <= 0) {
                continue;
            }
            double height = entity.getBbHeight();
            // **Un enjambre que se ve desde el nivel uno.** Antes el nivel uno tiraba un solo
            // pixel cada cuatro ticks y en un cuerpo no se distinguia de nada; ahora cada capa
            // suma dos pixeles, y desde el nivel dos asoman las agujas de End Rod. (o_o)
            int sparks = 1 + level_ * 2;
            for (int i = 0; i < sparks; i++) {
                double y = entity.getY() + 0.1D + entity.getRandom().nextDouble() * height;
                double angle = entity.getRandom().nextDouble() * Math.PI * 2.0D;
                double radius = 0.35D + 0.06D * level_;
                double x = entity.getX() + Math.cos(angle) * radius;
                double z = entity.getZ() + Math.sin(angle) * radius;
                level.addParticle(ModParticleTypes.COLIMADOR_SPARK.get(), x, y, z, 0.0D, 0.02D, 0.0D);
            }
            if (level_ >= 2 && entity.getRandom().nextFloat() < 0.5F) {
                double y = entity.getY() + 0.1D + entity.getRandom().nextDouble() * height;
                double angle = entity.getRandom().nextDouble() * Math.PI * 2.0D;
                double radius = 0.4D + 0.06D * level_;
                level.addParticle(ParticleTypes.END_ROD, entity.getX() + Math.cos(angle) * radius,
                        y, entity.getZ() + Math.sin(angle) * radius, 0.0D, 0.012D, 0.0D);
            }
        }
    }
}
