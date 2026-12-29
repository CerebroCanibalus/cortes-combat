package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * El furro besucon: un PNG con patas que persigue al jugador y le da besos. (o_o)
 *
 * <p>No tiene modelo: lo dibuja un billboard con su textura. Su ataque es el melee vanilla de
 * {@link MeleeAttackGoal}; el daño lo intercepta {@link FurFunEvents} y lo convierte en amor,
 * asi que cada beso sube un corazon en vez de bajar vida. (^o^)</p>
 *
 * <p>El sonido es {@code inocentes/furry_sound.ogg} en los tres momentos (idle, dañado y al
 * atacar) con un pitch distinto por momento y variacion aleatoria. (o_o)</p>
 */
public class Furro extends Monster {

    /** El daño del beso: 2 puntos = 1 corazon de amor. (o_o) */
    public static final float KISS_DAMAGE = 2.0F;

    /** El alcance del beso: vanilla infla la caja de ataque 3.0; aca 2.1 (mas corto). (o_o) */
    private static final double ATTACK_REACH = 2.1D;

    /** El sonido del furro, resuelto una vez. (o_o) */
    private static final SoundEvent FURRY_SOUND = CombatSounds.event(ModSounds.FURRY_SOUND);

    /** Pitch por momento, con variacion aleatoria encima. (o_o) */
    private static final float IDLE_PITCH = 1.0F;
    private static final float HURT_PITCH = 0.75F;
    private static final float DEATH_PITCH = 0.6F;
    private static final float ATTACK_PITCH = 1.3F;

    public Furro(EntityType<? extends Furro> type, Level level) {
        super(type, level);
    }

    /**
     * El tinte de un furro: un hue uniforme derivado del UUID, asi cada uno sale de un tono
     * distinto sin red y sin guardar nada. (o_o)
     */
    public static int tint(java.util.UUID uuid) {
        float hue = Math.floorMod(uuid.hashCode(), 360) / 360.0F;
        return net.minecraft.util.Mth.hsvToRgb(hue, 0.55F, 1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, KISS_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** En pacifico no desaparece: la broma no se apaga por dificultad. (o_o) */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    // ------------------------------------------------------------------ sonido

    /** El pitch base del momento con +-15% de variacion aleatoria. (o_o) */
    private float varied(float base) {
        return base * (0.85F + this.random.nextFloat() * 0.30F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return FURRY_SOUND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return FURRY_SOUND;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return FURRY_SOUND;
    }

    @Override
    public void playAmbientSound() {
        this.playSound(FURRY_SOUND, this.getSoundVolume(), this.varied(IDLE_PITCH));
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        this.playSound(FURRY_SOUND, this.getSoundVolume(), this.varied(HURT_PITCH));
    }

    /** {@code makeSound} (la muerte) toma el pitch de aca, no de {@code playHurtSound}. (o_o) */
    @Override
    public float getVoicePitch() {
        return this.varied(DEATH_PITCH);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        boolean hit = super.doHurtTarget(entity);
        if (hit) {
            this.playSound(FURRY_SOUND, this.getSoundVolume(), this.varied(ATTACK_PITCH));
        }
        return hit;
    }

    // ------------------------------------------------------------------ alcance

    /** Mas corto que el melee vanilla: el beso llega a menos distancia. (o_o) */
    @Override
    protected AABB getAttackBoundingBox() {
        return this.getBoundingBox().inflate(ATTACK_REACH, 0.0D, ATTACK_REACH);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && level() instanceof ServerLevel server
                && source.getEntity() instanceof ServerPlayer killer) {
            FurFunServer.onFurroKilled(killer, server, this);
        }
        super.die(source);
    }
}
