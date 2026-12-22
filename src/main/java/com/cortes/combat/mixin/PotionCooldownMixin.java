package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealCooldown;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Las pociones tienen un cooldown de 3 s tras beberlas (el mismo overlay de ranura que la comida
 * y que el escudo deshabilitado de vanilla). (o_o)
 *
 * <p>Al terminar de beber, {@code finishUsingItem} suma el cooldown al jugador; la puerta de
 * {@code use} lo respeta tambien en cliente para no predecir una bebida que el servidor ignora
 * (1.20.1 no lo mira en {@code MultiPlayerGameMode}; 1.21.1 si). La misma inyeccion sirve a las
 * dos patas: {@code PotionItem#finishUsingItem(ItemStack, Level, LivingEntity)} y
 * {@code PotionItem#use(Level, Player, InteractionHand)} tienen la misma forma en 1.20.1 y
 * 1.21.1. (o_o)</p>
 */
@Mixin(PotionItem.class)
public abstract class PotionCooldownMixin {

    /** Al acabar de beber: 3 s de cooldown de item. (o_o) */
    @Inject(require = 1, method = "finishUsingItem", at = @At("TAIL"))
    private void cortescombat$potionCooldown(ItemStack stack, Level level, LivingEntity entity,
            CallbackInfoReturnable<ItemStack> cir) {
        if (entity instanceof Player player && ServerConfig.survivalRework()) {
            MealCooldown.afterDrinkPotion(player, (Item) (Object) this);
        }
    }

    /** En cooldown no se empieza a beber: devuelve fail, como un item bloqueado. (o_o) */
    @Inject(require = 1, method = "use", at = @At("HEAD"), cancellable = true)
    private void cortescombat$potionUseGate(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
        }
    }
}
