package com.cortes.combat.furfun;

import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * El Microfono de Napoleoco: click derecho y suelta una rafaga ridicula de 16 flechas hacia donde
 * mira el jugador, con el grito de Napoleoco. (o_o)
 */
public class MicrofonoNapoleocoItem extends Item {

    public static final int ARROWS = 16;
    public static final int COOLDOWN_TICKS = 80;

    private static final SoundEvent NAPOLEOCO_SOUND =
            CombatSounds.event(ModSounds.NAPOLEOCO_SOUND);

    public MicrofonoNapoleocoItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel server) {
            Vec3 look = player.getLookAngle();
            for (int i = 0; i < ARROWS; i++) {
                Arrow arrow = new Arrow(server, player, new ItemStack(Items.ARROW), null);
                arrow.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                arrow.setBaseDamage(1.0D);
                double dx = look.x + (server.random.nextDouble() - 0.5D) * 0.9D;
                double dy = look.y + (server.random.nextDouble() - 0.5D) * 0.7D;
                double dz = look.z + (server.random.nextDouble() - 0.5D) * 0.9D;
                arrow.shoot(dx, dy, dz, 1.9F, 3.0F);
                server.addFreshEntity(arrow);
            }
            server.playSound(null, player.blockPosition(), NAPOLEOCO_SOUND,
                    SoundSource.PLAYERS, 1.0F, 1.35F);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.cortescombat.microfono_napoleoco")
                .withStyle(ChatFormatting.AQUA));
    }
}
