package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.Level;

/**
 * Antonieta: el perro trajeado que explota como un creeper, pero no muere. (o_o)
 *
 * <p>Persigue al jugador; a {@link #FUSE_RANGE} bloques se le prende la mecha: <b>se planta
 * totalmente</b> (navegacion parada y velocidad horizontal cero) y se <b>infla</b> durante
 * {@link #FUSE_TICKS} ticks. Al terminar explota, <b>sale volando</b> lejos del blanco (sin
 * morir) y repite tras {@link #EXPLOSION_COOLDOWN_TICKS} ticks. (^o^)</p>
 *
 * <p>La explosion pasa por el flujo de daño normal: la armadura reduce y lo que sobrevive se
 * vuelve amor en {@code FurFunEvents}. El escudo no cubre explosiones. (o_o)</p>
 */
public class Antonieta extends Monster {

    /** Ticks de mecha (1,5 s como el creeper). (o_o) */
    public static final int FUSE_TICKS = 30;

    /** Distancia a la que se planta y enciende. (o_o) */
    public static final double FUSE_RANGE = 3.0D;

    /** Radio de la explosion. (o_o) */
    public static final float EXPLOSION_RADIUS = 3.0F;

    /** Espera antes de poder encenderse otra vez. (o_o) */
    public static final int EXPLOSION_COOLDOWN_TICKS = 40;

    /** Velocidad de persecucion. (o_o) */
    public static final double CHASE_SPEED = 1.1D;

    /** Cuantos ticks de mecha lleva (sincronizado para que el cliente la infle). (o_o) */
    private static final EntityDataAccessor<Integer> DATA_FUSE =
            SynchedEntityData.defineId(Antonieta.class, EntityDataSerializers.INT);

    /** La voz y la explosion creadas por el usuario. (o_o) */
    private static final SoundEvent IDLE_SOUND = CombatSounds.event(ModSounds.ANTONIETA_IDLE);
    private static final SoundEvent EXPLOSION_SOUND = CombatSounds.event(ModSounds.ANTONIETA_EXPLOSION);

    private static final float IDLE_PITCH = 1.0F;
    private static final float HURT_PITCH = 0.75F;
    private static final float DEATH_PITCH = 0.6F;

    private int cooldown = 0;

    public Antonieta(EntityType<? extends Antonieta> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FUSE, 0);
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

    // ------------------------------------------------------------------ mecha y explosion

    /** 0..1 durante la mecha; el renderer lo usa para inflarla. (o_o) */
    public float getFuseProgress(float partialTick) {
        return Mth.clamp((this.entityData.get(DATA_FUSE) + partialTick) / (float) FUSE_TICKS,
                0.0F, 1.0F);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        int fuse = this.entityData.get(DATA_FUSE);
        if (fuse > 0) {
            // **Se planta totalmente**: nada de caminar mientras se infla. (o_o)
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, Math.min(this.getDeltaMovement().y, 0.0D), 0.0D);
            int next = fuse + 1;
            if (next >= FUSE_TICKS) {
                this.entityData.set(DATA_FUSE, 0);
                this.explodeAndFlyAway();
            } else {
                this.entityData.set(DATA_FUSE, next);
                if (next % 5 == 0 && this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(),
                            this.getY() + 1.0D, this.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.01D);
                }
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        double distSqr = this.distanceToSqr(target);
        if (this.cooldown <= 0 && distSqr <= FUSE_RANGE * FUSE_RANGE
                && this.hasLineOfSight(target)) {
            this.startFuse();
            return;
        }
        if (this.tickCount % 10 == 0) {
            this.getNavigation().moveTo(target, CHASE_SPEED);
        }
    }

    private void startFuse() {
        this.entityData.set(DATA_FUSE, 1);
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 1.2F);
        this.playSound(SoundEvents.WOLF_GROWL, 1.0F, 0.8F);
    }

    private void explodeAndFlyAway() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();
        LivingEntity target = this.getTarget();
        double dx = 0.0D;
        double dz = 0.0D;
        if (target != null) {
            dx = x - target.getX();
            dz = z - target.getZ();
        }
        if (dx * dx + dz * dz < 1.0E-4D) {
            double angle = server.random.nextDouble() * Math.PI * 2.0D;
            dx = Math.cos(angle);
            dz = Math.sin(angle);
        }
        double length = Math.sqrt(dx * dx + dz * dz);
        this.playSound(EXPLOSION_SOUND, 1.2F, 0.9F);
        // **Su propia explosion no la mata**: un tick invulnerable mientras revienta. (o_o)
        this.setInvulnerable(true);
        server.explode(this, x, y, z, EXPLOSION_RADIUS, Level.ExplosionInteraction.MOB);
        this.setInvulnerable(false);
        // Y sale volando lejos del jugador para volver a intentarlo. (o_o)
        this.setDeltaMovement(dx / length * 1.1D, 1.05D, dz / length * 1.1D);
        this.hurtMarked = true;
        this.cooldown = EXPLOSION_COOLDOWN_TICKS;
    }

    /** El viaje por los aires no la lastima (si no, moriria por su propia mecha). (o_o) */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ------------------------------------------------------------------ sonido y muerte

    /** El pitch base del momento con +-15% de variacion aleatoria, como el furro. (o_o) */
    private float varied(float base) {
        return base * (0.85F + this.random.nextFloat() * 0.30F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return IDLE_SOUND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return IDLE_SOUND;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return IDLE_SOUND;
    }

    @Override
    public void playAmbientSound() {
        this.playSound(IDLE_SOUND, this.getSoundVolume(), this.varied(IDLE_PITCH));
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        this.playSound(IDLE_SOUND, this.getSoundVolume(), this.varied(HURT_PITCH));
    }

    @Override
    public float getVoicePitch() {
        return this.varied(DEATH_PITCH);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && level() instanceof ServerLevel server
                && source.getEntity() instanceof ServerPlayer killer) {
            FurFunServer.onAntonietaKilled(killer, server, this);
        }
        super.die(source);
    }
}
