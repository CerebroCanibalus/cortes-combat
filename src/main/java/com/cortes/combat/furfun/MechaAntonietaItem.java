package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * La Mecha de Antonieta: click derecho y explota alrededor tuyo sin romper bloques ni lastimarte;
 * sacude a los mobs cercanos y te lanza por el aire hacia donde miras. (o_o)
 */
public class MechaAntonietaItem extends Item {

    public static final double RADIUS = 4.0D;
    public static final float DAMAGE = 6.0F;
    public static final int COOLDOWN_TICKS = 80;

    private static final SoundEvent EXPLOSION_SOUND =
            CombatSounds.event(ModSounds.ANTONIETA_EXPLOSION);

    public MechaAntonietaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel server) {
            double x = player.getX();
            double y = player.getY() + 0.8D;
            double z = player.getZ();
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            server.sendParticles(ParticleTypes.CLOUD, x, y, z, 20, 1.2D, 0.8D, 1.2D, 0.08D);
            server.playSound(null, player.blockPosition(), EXPLOSION_SOUND, SoundSource.PLAYERS,
                    1.3F, 1.0F);
            List<LivingEntity> nearby = server.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(RADIUS),
                    entity -> entity != player && entity.isAlive() && !(entity instanceof Player));
            for (LivingEntity entity : nearby) {
                if (!entity.hurt(server.damageSources().explosion(player, player), DAMAGE)) {
                    continue;
                }
                Vec3 push = entity.position().subtract(player.position());
                double length = Math.max(0.1D, push.length());
                entity.push(push.x / length * 0.9D, 0.45D, push.z / length * 0.9D);
                entity.hurtMarked = true;
            }
            // **Sale volando como Antonieta**, pero hacia donde mira y sin lastimarse. (o_o)
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.x * 1.1D, 0.8D, look.z * 1.1D);
            player.hurtMarked = true;
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.cortescombat.mecha_antonieta")
                .withStyle(ChatFormatting.RED));
    }
}
