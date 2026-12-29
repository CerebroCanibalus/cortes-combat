package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * El vendedor IA, ahora un robot mecanico de cuatro patas con una camara de vidrio por cuerpo y
 * el logo de QwenAI flotando adentro. (o_o)
 *
 * <p>Aparece cada tanto cerca del jugador y abre la tienda al click derecho; vende armas de mas
 * tier, armaduras, el balsamo antiamor y el Invocador de Helluva Bunny; cobra en RAM y se va solo
 * despues de {@link FurFunRules#VENDOR_LIFETIME_TICKS} ticks. Habla cada tanto con frases de QwenAI
 * y AliBaBa y suena a servo, bisagra y beep sintetizado con ffmpeg. (^o^)</p>
 */
public class VendorNpc extends PathfinderMob {

    /** Cada cuantos ticks suelta una frase a los jugadores cercanos. (o_o) */
    public static final int TALK_INTERVAL_TICKS = 180;

    /** Los sonidos mecanicos del robot. (o_o) */
    public static final SoundEvent IDLE = CombatSounds.event(ModSounds.VENDOR_IDLE);
    public static final SoundEvent SERVO = CombatSounds.event(ModSounds.VENDOR_SERVO);
    public static final SoundEvent BEEP = CombatSounds.event(ModSounds.VENDOR_BEEP);
    public static final SoundEvent OPEN = CombatSounds.event(ModSounds.VENDOR_OPEN);
    public static final SoundEvent BUY = CombatSounds.event(ModSounds.VENDOR_BUY);
    public static final SoundEvent STEP = CombatSounds.event(ModSounds.VENDOR_STEP);

    public VendorNpc(EntityType<? extends VendorNpc> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer) {
            level().playSound(null, this.blockPosition(), OPEN, SoundSource.NEUTRAL, 1.0F, 1.0F);
            FurFunServer.openVendor(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (this.tickCount > FurFunRules.VENDOR_LIFETIME_TICKS) {
            this.discard();
            return;
        }
        // **Charla de maquina**: una frase al azar a los que estan cerca. (o_o)
        if (this.tickCount > 80 && this.tickCount % TALK_INTERVAL_TICKS == 0) {
            if (this.level() instanceof ServerLevel server) {
                List<ServerPlayer> listeners = server.getEntitiesOfClass(ServerPlayer.class,
                        this.getBoundingBox().inflate(12.0D), Player::isAlive);
                if (!listeners.isEmpty()) {
                    Component line = Component.translatable(
                            VendorLines.key(VendorLines.pick(server.random)));
                    for (ServerPlayer listener : listeners) {
                        listener.displayClientMessage(line, false);
                    }
                    this.playSound(BEEP, 0.5F, this.varied(1.0F));
                }
            }
        }
    }

    // ------------------------------------------------------------------ sonidos mecanicos

    private float varied(float base) {
        return base * (0.9F + this.random.nextFloat() * 0.2F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SERVO;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SERVO;
    }

    @Override
    public void playAmbientSound() {
        this.playSound(IDLE, 0.35F, this.varied(1.0F));
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(STEP, 0.35F, this.varied(1.0F));
    }

    @Override
    public float getVoicePitch() {
        return this.varied(0.7F);
    }
}
