package com.cortes.combat.ranged;

import com.cortes.combat.CortesCombat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El gemelo de 1.20.1 de los dos modulos de impacto: <b>misma regla, otro nombre de enum</b>.
 *
 * <p>La unica diferencia real es la clase del modo de explosion: 1.20.1 la llama
 * {@code Explosion.BlockInteraction} y 1.21.1 {@code Level.ExplosionInteraction}. {@code NONE}
 * significa lo mismo en las dos -- no toca bloques. (o_o)</p>
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class CrossbowImpacts {

    private CrossbowImpacts() {
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || arrow.level().isClientSide()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (module == CrossbowModule.NONE) {
            return;
        }
        if (module.explosive()) {
            detonate(arrow);
            return;
        }
        if (module.pull()) {
            harpoon(arrow, event.getRayTraceResult());
        }
    }

    private static void detonate(AbstractArrow arrow) {
        Level level = arrow.level();
        Entity owner = arrow.getOwner();
        level.explode(owner, arrow.getX(), arrow.getY(), arrow.getZ(),
                CrossbowRules.EXPLOSION_RADIUS, Level.ExplosionInteraction.NONE);
        arrow.discard();
    }

    private static void harpoon(AbstractArrow arrow, HitResult hit) {
        Entity owner = arrow.getOwner();
        if (hit.getType() == HitResult.Type.ENTITY
                && ((EntityHitResult) hit).getEntity() instanceof LivingEntity target
                && owner != null) {
            pull(target, owner.position().subtract(target.position()));
        } else if (owner instanceof LivingEntity shooter) {
            pull(shooter, hit.getLocation().subtract(shooter.position()));
        }
        arrow.discard();
    }

    private static void pull(LivingEntity body, Vec3 direction) {
        Vec3 unit = direction.lengthSqr() < 1.0E-6D ? Vec3.ZERO : direction.normalize();
        body.setDeltaMovement(unit.x * CrossbowRules.PULL_STRENGTH,
                Math.max(unit.y * CrossbowRules.PULL_STRENGTH, 0.35D),
                unit.z * CrossbowRules.PULL_STRENGTH);
        body.hurtMarked = true;
        body.resetFallDistance();
    }
}
