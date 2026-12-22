package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La maldicion Illager, <b>segunda puerta</b>: ningun encantamiento entra en una ballesta.
 *
 * <h2>Por que no alcanza con {@code isEnchantable}</h2>
 *
 * <p>Porque el yunque no pregunta eso. Pregunta, por cada encantamiento del libro,
 * {@code Enchantment#canEnchant(stack)} -- y un libro contestaria que si aunque la mesa conteste que
 * no. La version anterior de este archivo intentaba cubrir el yunque con
 * {@code ItemStack#isBookEnchantable}, que en 1.21.1 no existe (es una extension de NeoForge) y en
 * 1.20.1 es otro metodo: dos mixins para decir una cosa. {@code canEnchant} esta en las dos patas,
 * con la misma firma, y es <b>la</b> pregunta que hace el yunque. (o_o)</p>
 *
 * <p><b>Y no rompe lo que ya esta encantado.</b> {@code canEnchant} se pregunta al aplicar, no al
 * usar: una ballesta guardada de antes conserva sus encantamientos y los sigue cobrando. Lo que se
 * cierra es la puerta a poner mas. (^_^)</p>
 */
@Mixin(Enchantment.class)
public abstract class CrossbowEnchantMixin {

    @Inject(require = 1, method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void cortescombat$noEnchants(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack != null && stack.is(Items.CROSSBOW)
                && CrossbowRules.cursed(CrossbowRework.tuning())) {
            cir.setReturnValue(false);
        }
    }
}
