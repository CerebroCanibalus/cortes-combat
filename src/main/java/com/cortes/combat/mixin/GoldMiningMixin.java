package com.cortes.combat.mixin;

import com.cortes.combat.item.GoldMining;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El pico de oro gana las menas de hierro, cobre, lapislazuli y redstone. (o_o)
 *
 * <p>La puerta es {@code ItemStack#isCorrectToolForDrops(BlockState)}, la misma que consultan el
 * chequeo de cosecha del jugador y la rotura del bloque, en las dos patas; que bloques son lo dice
 * {@code GoldMining.GOLDEN_ORES} ({@code data/cortescombat/tags/.../golden_ores.json}). (o_o)</p>
 */
@Mixin(ItemStack.class)
public abstract class GoldMiningMixin {

    @Inject(require = 1, method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void cortescombat$goldPickaxeDigsOres(BlockState state,
            CallbackInfoReturnable<Boolean> cir) {
        if (GoldMining.digs((ItemStack) (Object) this, state)) {
            cir.setReturnValue(true);
        }
    }
}
