package com.cortes.combat.furfun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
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

/**
 * El furro besucon: un PNG con patas que persigue al jugador y le da besos. (o_o)
 *
 * <p>No tiene modelo: lo dibuja un billboard con su textura. Su ataque es el melee vanilla de
 * {@link MeleeAttackGoal}; el daño lo intercepta {@link FurFunEvents} y lo convierte en amor,
 * asi que cada beso sube un corazon en vez de bajar vida. (^o^)</p>
 */
public class Furro extends Monster {

    /** El daño del beso: 2 puntos = 1 corazon de amor. (o_o) */
    public static final float KISS_DAMAGE = 2.0F;

    public Furro(EntityType<? extends Furro> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, KISS_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05D, true));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** En pacifico no desaparece: la broma no se apaga por dificultad. (o_o) */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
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
