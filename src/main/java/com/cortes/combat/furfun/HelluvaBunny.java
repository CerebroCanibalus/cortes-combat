package com.cortes.combat.furfun;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Helluva Bunny: el conejo de Minecraft con sombrero de bruja, jefe final de la broma. (o_o)
 *
 * <p>Es un {@link Rabbit} de verdad, asi que salta como conejo y se le dibuja el
 * {@code RabbitModel} de vanilla con una capa de sombrero ({@code WitchHatLayer}). (^o^)</p>
 *
 * <p><b>Dos habilidades</b>, ademas del beso de cuerpo a cuerpo:</p>
 * <ul>
 *   <li><b>Sermon de amor</b>: se clava, avisa un segundo con corazones en anillo y revienta
 *   en un pulso de corazones de {@link #SERMON_RADIUS} bloques. El daño entra como
 *   {@code mobAttack}, asi que escudo, guardia y armadura siguen valiendo y lo que sobrevive
 *   se vuelve amor en {@code FurFunEvents}. (o_o)</li>
 *   <li><b>Camada de furros</b>: al bajar de 2/3 y de 1/3 de vida llama a
 *   {@link #SUMMON_COUNT} furros. (o_o)</li>
 * </ul>
 */
public class HelluvaBunny extends Rabbit {

    /** Radio del pulso del sermon, en bloques. (o_o) */
    public static final float SERMON_RADIUS = 8.0F;

    /** Ticks de aviso (1,2 s) antes del pulso: se puede salir corriendo. (o_o) */
    public static final int SERMON_WARN_TICKS = 24;

    /** Enfriamiento tras el pulso (5 s). (o_o) */
    public static final int SERMON_COOLDOWN_TICKS = 100;

    /** Daño del pulso antes de armadura/escudo: 3 corazones de amor. (o_o) */
    public static final float SERMON_DAMAGE = 6.0F;

    /** Furros que llama en cada camada. (o_o) */
    public static final int SUMMON_COUNT = 2;

    /** Cuantas camadas llama en toda la pelea (a 2/3 y 1/3 de vida). (o_o) */
    public static final int SUMMON_PACKS = 2;

    /** El doble de vida que el sprite viejo: aguanta la pelea. (o_o) */
    public static final double MAX_HEALTH = 200.0D;

    private int sermonCooldown = 40;
    private int sermonWarn = 0;
    private int summonPacks = 0;

    public HelluvaBunny(EntityType<? extends HelluvaBunny> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Rabbit.createAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.ARMOR, 6.0D);
    }

    /**
     * Sin los goals de conejo de vanilla (huir, criar, comer zanahorias): el jefe solo caza. (o_o)
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /**
     * La caja de colision es chica (0.8 x 1.6, para pasar por huecos) pero el nombre va ARRIBA
     * de todo el sombrero: el texto se anclaba a media altura del cono y quedaba tapado. (o_o)
     */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions base = super.getDefaultDimensions(pose);
        return base.withAttachments(EntityAttachments.builder()
                .attach(EntityAttachment.NAME_TAG, 0.0F, 3.1F, 0.0F));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /** Siempre adulto: el sombrero se alinea al cuerpo adulto de {@code RabbitModel}. (o_o) */
    @Override
    public boolean isBaby() {
        return false;
    }

    // ------------------------------------------------------------------ voz

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    /** Voz grave de jefe: los sonidos de conejo a medio tono. (o_o) */
    @Override
    public float getVoicePitch() {
        return 0.55F + this.random.nextFloat() * 0.10F;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    @Override
    public void playAttackSound() {
        this.playSound(SoundEvents.RABBIT_ATTACK, 1.0F, 0.5F);
    }

    // ------------------------------------------------------------------ habilidades

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.sermonCooldown > 0) {
            this.sermonCooldown--;
        }
        this.trySummonPack();
        if (this.sermonWarn > 0) {
            this.sermonWarn--;
            if (this.sermonWarn <= 0) {
                this.fireSermon();
            } else {
                // Plantado mientras canta el sermon. (o_o)
                this.getNavigation().stop();
                this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
                this.sermonParticles();
            }
            return;
        }
        if (this.sermonCooldown <= 0 && this.tryStartSermon()) {
            this.sermonCooldown = SERMON_COOLDOWN_TICKS + SERMON_WARN_TICKS;
        }
    }

    private boolean tryStartSermon() {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (this.distanceToSqr(target) > (double) (SERMON_RADIUS * SERMON_RADIUS)
                || !this.hasLineOfSight(target)) {
            return false;
        }
        this.sermonWarn = SERMON_WARN_TICKS;
        this.getNavigation().stop();
        this.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.4F, 0.6F);
        return true;
    }

    /** El aviso: un anillo de corazones que crece hasta el radio real del pulso. (o_o) */
    private void sermonParticles() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        float progress = 1.0F - (float) this.sermonWarn / (float) SERMON_WARN_TICKS;
        double radius = 1.0D + (SERMON_RADIUS - 1.0D) * progress;
        int count = 12;
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0 / count) * i + progress * Math.PI * 2.0;
            double x = this.getX() + Math.cos(angle) * radius;
            double z = this.getZ() + Math.sin(angle) * radius;
            server.sendParticles(ParticleTypes.HEART, x, this.getY() + 0.5D, z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void fireSermon() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.6F, 0.5F);
        server.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.6D, this.getZ(),
                40, SERMON_RADIUS * 0.45D, 0.35D, SERMON_RADIUS * 0.45D, 0.02D);
        List<Player> players = server.getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(SERMON_RADIUS, 3.0D, SERMON_RADIUS),
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative());
        for (Player player : players) {
            double dx = player.getX() - this.getX();
            double dz = player.getZ() - this.getZ();
            if (dx * dx + dz * dz > (double) (SERMON_RADIUS * SERMON_RADIUS)) {
                continue;
            }
            // **El flujo normal**: escudo/guardia bloquea, armadura reduce, y lo que pasa se
            // vuelve amor en `FurFunEvents`. El pulso no se salta ninguna de las dos. (o_o)
            if (player.hurt(this.damageSources().mobAttack(this), SERMON_DAMAGE)) {
                double length = Math.max(0.001D, Math.sqrt(dx * dx + dz * dz));
                player.push(dx / length * 0.5D, 0.35D, dz / length * 0.5D);
                player.hurtMarked = true;
            }
        }
    }

    private void trySummonPack() {
        if (this.summonPacks >= SUMMON_PACKS) {
            return;
        }
        float fraction = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
        float threshold = 1.0F - (this.summonPacks + 1) * (1.0F / (SUMMON_PACKS + 1));
        if (fraction > threshold) {
            return;
        }
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        this.summonPacks++;
        this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.6F);
        for (int i = 0; i < SUMMON_COUNT; i++) {
            // **Piso firme cerca del jefe, no a ciegas a 2,2 bloques**: en una cueva o entre
            // escalones el furro nacía dentro de la piedra y no podía caminar. (o_o)
            Vec3 spot = FurFunServer.findFloorNear(server, this.getX(), this.getY(), this.getZ(),
                    1.2D, 3.0D);
            if (spot == null) {
                spot = new Vec3(this.getX(), this.getY(), this.getZ());
            }
            Furro furro = FurFunServer.spawnFurro(server, spot.x, spot.y, spot.z, this.getYRot());
            if (furro != null) {
                server.sendParticles(ParticleTypes.CRIT, spot.x, spot.y + 0.6D, spot.z,
                        12, 0.3D, 0.5D, 0.3D, 0.05D);
            }
        }
    }

    // ------------------------------------------------------------------ guardado

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CcSermonCooldown", this.sermonCooldown);
        tag.putInt("CcSermonWarn", this.sermonWarn);
        tag.putInt("CcSummonPacks", this.summonPacks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.sermonCooldown = tag.getInt("CcSermonCooldown");
        this.sermonWarn = tag.getInt("CcSermonWarn");
        this.summonPacks = tag.getInt("CcSummonPacks");
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && level() instanceof ServerLevel server) {
            // **Siempre** arranca la muerte epica y los creditos, aunque lo mate el entorno. (o_o)
            ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player : null;
            FurFunServer.onHelluvaBunnyKilled(killer, server, this);
        }
        super.die(source);
    }
}
