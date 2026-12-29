package com.cortes.combat.furfun;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * El Balsamo Antiamor: se usa con click derecho y baja tres corazones de amor. (o_o)
 *
 * <p>Lo vende el vendedor IA; es la respuesta directa a que los furros te llenen de amor. (^o^)</p>
 */
public class BalsamoAntiamorItem extends Item {

    public BalsamoAntiamorItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            // El servidor baja el amor y cobra el item; el cliente se entera por el payload. (o_o)
            FurFunServer.lowerLove(serverPlayer, LoveRules.BALSAMO_HEARTS);
            stack.shrink(1);
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.consume(stack);
    }
}
