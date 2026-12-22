package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El modulo Rebote: <b>rebota en bloques y salta entre entidades</b>.
 *
 * <p>Un rebote gasta 15% de dano y un contador de rebotes (bloques y entidades tienen el suyo, los
 * dos escalan con el nivel de la plantilla). La direccion reflejada se gira un poco hacia la
 * entidad mas cercana si cae en un cono de 30 grados: asistencia sutil, no un misil. (o_o)</p>
 *
 * <p><b>El rebote corre en los dos lados.</b> El cliente lee el modulo y el nivel del dato
 * sincronizado ({@link WeaponCrossbow#moduleOf(Entity)}), asi que la flecha tambien se refleja en
 * la pantalla; las particulas y el sonido salen solo del servidor. Va al TAIL de
 * {@code onHitBlock}: la vanilla ya corrio (el bloque objetivo recibe el impacto) y aca se deshace
 * el clavado con {@code inGround = false}. La velocidad entrante se guarda en HEAD porque la
 * vanilla la pisa con el resto del recorrido. (o_o)</p>
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowBounceMixin {

    @Shadow
    protected boolean inGround;

    @Shadow
    public int shakeTime;

    /** La velocidad que traia el perno antes de que la vanilla la pisara al clavarlo. (o_o) */
    @Unique
    private Vec3 cc$incoming;

    /** La velocidad del perno al entrar a una entidad: el salto la hereda. (o_o) */
    @Unique
    private Vec3 cc$incomingEntity;

    /** Guarda la velocidad entrante antes de que {@code onHitBlock} la reemplace. (o_o) */
    @Inject(require = 1, method = "onHitBlock", at = @At("HEAD"))
    private void cc$captureIncoming(BlockHitResult hit, CallbackInfo ci) {
        this.cc$incoming = ((AbstractArrow) (Object) this).getDeltaMovement();
    }

    /** Rebote en bloque: deja correr la vanilla, deshace el clavado y refleja la velocidad. (o_o) */
    @Inject(require = 1, method = "onHitBlock", at = @At("TAIL"))
    private void cc$bounceBlock(BlockHitResult hit, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        Vec3 motion = this.cc$incoming;
        this.cc$incoming = null;
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (!module.bounces() || motion == null) {
            return;
        }
        int level = WeaponCrossbow.levelOf(arrow);
        int left = WeaponCrossbow.blockBounces(arrow, CrossbowRules.blockBounces(module, level));
        if (left <= 0) {
            return;
        }
        Direction normal = hit.getDirection();
        Vec3 normalVec = new Vec3(normal.getStepX(), normal.getStepY(), normal.getStepZ());
        double dot = motion.dot(normalVec);
        if (dot >= 0.0D) {
            return;
        }
        Vec3 reflected = motion.subtract(normalVec.scale(2.0D * dot));
        double speed = reflected.length();
        if (speed < 1.0E-4D) {
            return;
        }
        // **Asistencia sutil hacia la entidad mas cercana dentro del cono.** (o_o)
        LivingEntity near = nearestEntity(arrow, hit.getLocation(), null);
        Vec3 dir = reflected;
        if (near != null) {
            Vec3 to = near.getBoundingBox().getCenter().subtract(hit.getLocation());
            double[] assisted = CrossbowRules.assist(reflected.x, reflected.y, reflected.z,
                    to.x, to.y, to.z);
            dir = new Vec3(assisted[0], assisted[1], assisted[2]);
        }
        this.inGround = false;
        this.shakeTime = 0;
        arrow.setPos(hit.getLocation().x + normal.getStepX() * 0.05D,
                hit.getLocation().y + normal.getStepY() * 0.05D,
                hit.getLocation().z + normal.getStepZ() * 0.05D);
        arrow.setDeltaMovement(dir.scale(speed));
        arrow.setBaseDamage(arrow.getBaseDamage() * CrossbowRules.BOUNCE_DECAY);
        WeaponCrossbow.setBlockBounces(arrow, left - 1);
        arrow.setCritArrow(false);
        if (arrow.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIT, hit.getLocation().x, hit.getLocation().y,
                    hit.getLocation().z, 3, 0.05D, 0.05D, 0.05D, 0.01D);
            server.playSound(null, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z,
                    SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 0.22F, 1.65F);
        }
    }

    /** Guarda la velocidad con la que el perno golpeo a la entidad antes de que la vanilla lo frene. (o_o) */
    @Inject(require = 1, method = "onHitEntity", at = @At("HEAD"))
    private void cc$captureEntityIncoming(EntityHitResult result, CallbackInfo ci) {
        this.cc$incomingEntity = ((AbstractArrow) (Object) this).getDeltaMovement();
    }

    /** Perno Pesado: el dano crece por cada cuerpo que ya atraveso. (o_o) */
    @Inject(require = 1, method = "onHitEntity", at = @At("HEAD"))
    private void cc$pierceRamp(EntityHitResult result, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (arrow.level().isClientSide()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (module != CrossbowModule.PERNO_PESADO) {
            return;
        }
        int level = WeaponCrossbow.levelOf(arrow);
        int hits = arrow.getPersistentData().getInt("cortescombat_pierce_hits");
        if (hits > 0) {
            arrow.setBaseDamage(arrow.getBaseDamage() * CrossbowRules.pierceRamp(module, level));
        }
        arrow.getPersistentData().putInt("cortescombat_pierce_hits", hits + 1);
        if (arrow.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIT, result.getLocation().x,
                    result.getLocation().y, result.getLocation().z, 2,
                    0.1D, 0.1D, 0.1D, 0.01D);
            if (hits > 0) {
                server.playSound(null, result.getLocation().x, result.getLocation().y,
                        result.getLocation().z, SoundEvents.ARROW_HIT, SoundSource.PLAYERS,
                        0.22F, 0.9F);
            }
        }
    }

    /** Rebote entre entidades: al terminar el golpe suelta un perno hacia otro cuerpo cercano. (o_o) */
    @Inject(require = 1, method = "onHitEntity", at = @At("RETURN"))
    private void cc$bounceEntity(EntityHitResult result, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        Vec3 incoming = this.cc$incomingEntity;
        this.cc$incomingEntity = null;
        if (!(arrow.level() instanceof ServerLevel server)) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (!module.bounces()) {
            return;
        }
        int level = WeaponCrossbow.levelOf(arrow);
        int left = WeaponCrossbow.entityBounces(arrow, CrossbowRules.entityBounces(module, level));
        if (left <= 0) {
            return;
        }
        Vec3 from = result.getLocation();
        LivingEntity nextTarget = nearestEntity(arrow, from, result.getEntity());
        if (nextTarget == null) {
            return;
        }
        Arrow next = EntityType.ARROW.create(server);
        if (next == null) {
            return;
        }
        Entity owner = arrow.getOwner();
        next.setOwner(owner);
        next.pickup = AbstractArrow.Pickup.DISALLOWED;
        next.setBaseDamage(arrow.getBaseDamage() * CrossbowRules.BOUNCE_DECAY);
        next.setCritArrow(false);
        next.setSoundEvent(SoundEvents.CROSSBOW_HIT);
        Vec3 dir = nextTarget.getBoundingBox().getCenter().subtract(from);
        double distance = dir.length();
        // **Se queda fuera del cuerpo golpeado y del siguiente**: el offset crece con la distancia
        // sin pasarse del objetivo. (o_o)
        Vec3 step = distance < 1.0E-6D ? Vec3.ZERO
                : dir.scale(Math.min(0.8D, Math.max(0.1D, distance * 0.5D)) / distance);
        next.setPos(from.x + step.x, from.y + step.y, from.z + step.z);
        WeaponCrossbow.mark(next, module, level);
        WeaponCrossbow.setBlockBounces(next,
                WeaponCrossbow.blockBounces(arrow, CrossbowRules.blockBounces(module, level)));
        WeaponCrossbow.setEntityBounces(next, left - 1);
        // **El perno saltado hereda la velocidad con la que llegaba el inicial**, no la que la
        // vanilla le dejo despues del golpe (que la frena o la anula). (o_o)
        double speed = incoming != null ? incoming.length() : arrow.getDeltaMovement().length();
        if (speed < 0.5D) {
            speed = 0.5D;
        }
        next.shoot(dir.x, dir.y, dir.z, (float) speed, 0.0F);
        server.addFreshEntity(next);
        server.sendParticles(ParticleTypes.CRIT, from.x, from.y, from.z, 5,
                0.12D, 0.12D, 0.12D, 0.02D);
        server.playSound(null, from.x, from.y, from.z, SoundEvents.ARROW_HIT,
                SoundSource.PLAYERS, 0.28F, 1.75F);
    }

    private static LivingEntity nearestEntity(AbstractArrow arrow, Vec3 from, Entity exclude) {
        Entity owner = arrow.getOwner();
        AABB box = new AABB(from.x - CrossbowRules.BOUNCE_SEEK_RADIUS,
                from.y - CrossbowRules.BOUNCE_SEEK_RADIUS,
                from.z - CrossbowRules.BOUNCE_SEEK_RADIUS,
                from.x + CrossbowRules.BOUNCE_SEEK_RADIUS,
                from.y + CrossbowRules.BOUNCE_SEEK_RADIUS,
                from.z + CrossbowRules.BOUNCE_SEEK_RADIUS);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity candidate : arrow.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && e != exclude && !e.isSpectator()
                        && !(e instanceof Player p && p.isCreative()))) {
            double dist = candidate.distanceToSqr(from.x, from.y, from.z);
            if (dist < bestDist) {
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }
}
