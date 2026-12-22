package com.cortes.combat.mixin;

import com.cortes.combat.client.DuelInput;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La comida de la offhand manda sobre el arma o el escudo de la main al usar el boton derecho. (o_o)
 *
 * <h2>El caso que lo pidio</h2>
 *
 * <p>Vanilla recorre las manos en orden: main y despues offhand, y se queda con el primer uso que
 * consume la accion. Un tridente en la main tiene un {@code use} que arranca el lanzamiento, asi
 * que la comida de la izquierda nunca se consultaba; lo mismo con un escudo en la main. Aca, si la
 * offhand trae comida y la main no, el click se manda a la offhand. La regla es
 * {@link DuelInput#offhandFoodHasPriority}, pura. (o_o)</p>
 *
 * <p>Es solo el cliente: el paquete de usar lleva la mano, y el servidor usa la que le llega.
 * Cliente y solo cliente porque {@code MultiPlayerGameMode} no existe en un servidor dedicado.
 * (o_o)</p>
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class FoodPriorityMixin {

    @Inject(require = 1, method = "useItem", at = @At("HEAD"), cancellable = true)
    private void cortescombat$offhandFoodFirst(Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (hand != InteractionHand.MAIN_HAND || !DuelInput.offhandFoodHasPriority(player)) {
            return;
        }
        MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
        cir.setReturnValue(self.useItem(player, InteractionHand.OFF_HAND));
    }
}
