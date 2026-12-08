package com.cortes.combat.ranged;

import com.cortes.combat.CortesCombat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * Los dos modulos que <b>hacen algo al impactar</b>: el Detonante y el Arpon.
 *
 * <h2>Por que un evento y no un mixin</h2>
 *
 * <p>Porque NeoForge tiene el evento y el mixin no aportaria nada: lo que hay que hacer es
 * <em>reaccionar</em> a un impacto, no cambiar como se resuelve. Es el primer escalon despues del
 * access transformer en la jerarquia del proyecto, y el que corresponde. (o_o)</p>
 *
 * <h2>El Detonante no rompe bloques</h2>
 *
 * <p>{@code ExplosionInteraction.NONE}: el perno pega en area y sacude, pero no abre un crater. La
 * razon es la del diseno -- el arcabuz ya es el arma que rompe paredes, y un perno de ballesta que
 * tambien lo hiciera le comeria el verbo. Radio dos: es un perno, no una granada. (o_o)</p>
 *
 * <h2>El Arpon tira del otro extremo de la cuerda</h2>
 *
 * <p>Si da en un cuerpo, <b>trae al cuerpo</b>; si da en un bloque, <b>te lleva a vos</b>. Es el
 * unico modulo que <em>mueve</em> a alguien, y por eso su precio es el dano mas bajo de los seis.
 * La direccion se normaliza y se multiplica por la misma fuerza en los dos casos: lo que cambia es
 * a quien se le aplica. (^_^)</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID)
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

    /**
     * Aplica el tiron, con un piso vertical para que el cuerpo <b>llegue</b> y no se arrastre.
     *
     * <p>Un tiron puramente horizontal contra un cuerpo en el piso lo deja frenando contra el
     * suelo; el minimo de 0.35 de subida es lo que hace que se lea como un arpon y no como un
     * empujon. (o_o)</p>
     */
    private static void pull(LivingEntity body, Vec3 direction) {
        Vec3 unit = direction.lengthSqr() < 1.0E-6D ? Vec3.ZERO : direction.normalize();
        body.setDeltaMovement(unit.x * CrossbowRules.PULL_STRENGTH,
                Math.max(unit.y * CrossbowRules.PULL_STRENGTH, 0.35D),
                unit.z * CrossbowRules.PULL_STRENGTH);
        body.hurtMarked = true;
        body.resetFallDistance();
    }
}
