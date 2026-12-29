package com.cortes.combat.furfun;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * El Paquete Sorpresa de Ali BaBa: click derecho y sale una de ocho sorpresas (items, efectos, un
 * furro de regalo o aire oficial). (o_o)
 */
public class PaqueteSorpresaItem extends Item {

    public static final int COOLDOWN_TICKS = 60;

    public PaqueteSorpresaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel server
                && player instanceof ServerPlayer serverPlayer) {
            int roll = server.random.nextInt(8);
            switch (roll) {
                case 0 -> {
                    FurFunServer.giveItem(serverPlayer, "minecraft:diamond", 1 + server.random.nextInt(2));
                }
                case 1 -> {
                    FurFunServer.giveItem(serverPlayer, "cortescombat:ram", 3 + server.random.nextInt(4));
                }
                case 2 -> {
                    FurFunServer.giveItem(serverPlayer, "minecraft:golden_apple", 1);
                }
                case 3 -> {
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 0));
                }
                case 4 -> {
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
                }
                case 5 -> {
                    double dx = Math.cos(Math.toRadians(serverPlayer.getYRot() + 90.0F)) * 2.5D;
                    double dz = Math.sin(Math.toRadians(serverPlayer.getYRot() + 90.0F)) * 2.5D;
                    FurFunServer.spawnFurro(server, serverPlayer.getX() + dx, serverPlayer.getY(),
                            serverPlayer.getZ() + dz, serverPlayer.getYRot());
                }
                case 6 -> {
                    FurFunServer.giveItem(serverPlayer, "minecraft:firework_rocket", 4);
                }
                default -> {
                    server.sendParticles(ParticleTypes.SMOKE, player.getX(),
                            player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.4D, 0.4D, 0.02D);
                }
            }
            serverPlayer.displayClientMessage(
                    Component.translatable("msg.cortescombat.paquete." + roll), false);
            server.playSound(null, player.blockPosition(), VendorNpc.BUY, SoundSource.PLAYERS,
                    0.8F, 0.8F + server.random.nextFloat() * 0.5F);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.cortescombat.paquete_sorpresa")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
