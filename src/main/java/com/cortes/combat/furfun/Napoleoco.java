package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Napoleoco: un PNG que orbita al jugador como un esqueleto, se planta y vacia una tormenta de
 * flechas mientras la mira lo persigue muy despacio. (o_o)
 *
 * <p>Ciclo de dos fases: {@link #MOVE_TICKS} ticks moviendose en circulo alrededor del blanco y
 * {@link #SHOOT_TICKS} ticks (1,5 s) plantado disparando {@link #ARROWS_PER_TICK} flechas por
 * tick. La punteria no salta al jugador: gira unos pocos grados por tick hacia el, asi que
 * esquivando de costado la mayoria pasa de largo. (^o^)</p>
 */
public class Napoleoco extends Monster {

    /** Segundos orbitando antes de plantar (5 s). (o_o) */
    public static final int MOVE_TICKS = 100;

    /** Tiempo plantado disparando (1,5 s). (o_o) */
    public static final int SHOOT_TICKS = 30;

    /** Flechas por tick durante la rafaga: la "cantidad ridicula". (o_o) */
    public static final int ARROWS_PER_TICK = 2;

    /** Radio de la orbita alrededor del jugador, en bloques. (o_o) */
    public static final double ORBIT_RADIUS = 9.0D;

    /** Velocidad de giro de la orbita, en radianes por tick. (o_o) */
    public static final double ORBIT_STEP = 0.06D;

    /** Grados por tick que la mira lenta alcanza al jugador. (o_o) */
    public static final float AIM_YAW_SPEED = 0.8F;
    public static final float AIM_PITCH_SPEED = 0.6F;

    /** Velocidad e imprecision de las flechas. (o_o) */
    public static final float ARROW_VELOCITY = 1.6F;
    public static final float ARROW_INACCURACY = 1.6F;
    public static final double ARROW_DAMAGE = 1.0D;

    /** Velocidad de persecucion. (o_o) */
    public static final double MOVE_SPEED = 1.0D;

    private static final SoundEvent NAPOLEOCO_SOUND = CombatSounds.event(ModSounds.NAPOLEOCO_SOUND);

    private static final float IDLE_PITCH = 1.0F;
    private static final float HURT_PITCH = 0.75F;
    private static final float DEATH_PITCH = 0.6F;
    private static final float ATTACK_PITCH = 1.3F;

    private int phaseTicks = 0;
    private boolean shooting = false;
    private double orbitAngle = 0.0D;
    private float aimYaw = 0.0F;
    private float aimPitch = 0.0F;

    public Napoleoco(EntityType<? extends Napoleoco> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    // ------------------------------------------------------------------ ciclo orbitar / disparar

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (this.level().isClientSide) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.shooting = false;
            this.phaseTicks = 0;
            return;
        }
        this.phaseTicks++;
        if (this.shooting) {
            this.tickShooting(target);
        } else {
            this.tickOrbiting(target);
        }
    }

    private void tickOrbiting(LivingEntity target) {
        if (this.phaseTicks >= MOVE_TICKS) {
            this.phaseTicks = 0;
            this.shooting = true;
            this.getNavigation().stop();
            this.aimYaw = this.getYRot();
            this.aimPitch = this.getXRot();
            return;
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        this.orbitAngle += ORBIT_STEP;
        if (this.tickCount % 10 == 0) {
            double px = target.getX() + Math.cos(this.orbitAngle) * ORBIT_RADIUS;
            double pz = target.getZ() + Math.sin(this.orbitAngle) * ORBIT_RADIUS;
            this.getNavigation().moveTo(px, target.getY(), pz, MOVE_SPEED);
        }
    }

    private void tickShooting(LivingEntity target) {
        // **Plantado**: sin caminar mientras llueven las flechas. (o_o)
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, Math.min(this.getDeltaMovement().y, 0.0D), 0.0D);
        if (this.phaseTicks >= SHOOT_TICKS) {
            this.phaseTicks = 0;
            this.shooting = false;
            return;
        }
        double dx = target.getX() - this.getX();
        double dy = target.getEyeY() - this.getEyeY();
        double dz = target.getZ() - this.getZ();
        float desiredYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float desiredPitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0D / Math.PI));
        this.aimYaw = approachYaw(this.aimYaw, desiredYaw, AIM_YAW_SPEED);
        this.aimPitch = approach(this.aimPitch, desiredPitch, AIM_PITCH_SPEED);
        this.setYRot(this.aimYaw);
        this.setYHeadRot(this.aimYaw);
        this.setXRot(this.aimPitch);
        if (this.phaseTicks % 6 == 1) {
            this.playSound(NAPOLEOCO_SOUND, this.getSoundVolume(), this.varied(ATTACK_PITCH));
        }
        if (this.level() instanceof ServerLevel server) {
            for (int i = 0; i < ARROWS_PER_TICK; i++) {
                this.fireArrow(server);
            }
        }
    }

    private void fireArrow(ServerLevel server) {
        double yaw = Math.toRadians(this.aimYaw + 90.0F);
        double pitch = Math.toRadians(-this.aimPitch);
        double dx = Math.cos(yaw) * Math.cos(pitch);
        double dz = Math.sin(yaw) * Math.cos(pitch);
        double dy = Math.sin(pitch);
        Arrow arrow = new Arrow(server, this, new ItemStack(Items.ARROW), null);
        arrow.setPos(this.getX(), this.getEyeY() - 0.1D, this.getZ());
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(ARROW_DAMAGE);
        arrow.shoot(dx, dy, dz, ARROW_VELOCITY, ARROW_INACCURACY);
        server.addFreshEntity(arrow);
    }

    private static float approachYaw(float current, float target, float maxStep) {
        float delta = Mth.wrapDegrees(target - current);
        if (delta > maxStep) {
            delta = maxStep;
        } else if (delta < -maxStep) {
            delta = -maxStep;
        }
        return current + delta;
    }

    private static float approach(float current, float target, float maxStep) {
        float delta = target - current;
        if (delta > maxStep) {
            delta = maxStep;
        } else if (delta < -maxStep) {
            delta = -maxStep;
        }
        return current + delta;
    }

    // ------------------------------------------------------------------ sonido (como el furro)

    private float varied(float base) {
        return base * (0.85F + this.random.nextFloat() * 0.30F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NAPOLEOCO_SOUND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NAPOLEOCO_SOUND;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NAPOLEOCO_SOUND;
    }

    @Override
    public void playAmbientSound() {
        this.playSound(NAPOLEOCO_SOUND, this.getSoundVolume(), this.varied(IDLE_PITCH));
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        this.playSound(NAPOLEOCO_SOUND, this.getSoundVolume(), this.varied(HURT_PITCH));
    }

    @Override
    public float getVoicePitch() {
        return this.varied(DEATH_PITCH);
    }

    // ------------------------------------------------------------------ guardado y muerte

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CcPhaseTicks", this.phaseTicks);
        tag.putBoolean("CcShooting", this.shooting);
        tag.putDouble("CcOrbitAngle", this.orbitAngle);
        tag.putFloat("CcAimYaw", this.aimYaw);
        tag.putFloat("CcAimPitch", this.aimPitch);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.phaseTicks = tag.getInt("CcPhaseTicks");
        this.shooting = tag.getBoolean("CcShooting");
        this.orbitAngle = tag.getDouble("CcOrbitAngle");
        this.aimYaw = tag.getFloat("CcAimYaw");
        this.aimPitch = tag.getFloat("CcAimPitch");
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && level() instanceof ServerLevel server
                && source.getEntity() instanceof ServerPlayer killer) {
            FurFunServer.onNapoleocoKilled(killer, server, this);
        }
        super.die(source);
    }
}
