package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La maldicion Illager: <b>la ballesta no se encanta</b>. Primera de dos puertas.
 *
 * <h2>La moneda del diseno</h2>
 *
 * <p>La ballesta pierde Quick Charge, Multishot, Piercing, Unbreaking y Mending, y a cambio lleva un
 * modulo. Sin Mending la durabilidad es un costo real, y los modulos son la inversion
 * ({@code docs/ranged-design.md} 6.1). La maldicion no es un castigo: es el precio de ser la unica
 * arma a distancia configurable. (o_o)</p>
 *
 * <h2>Esta puerta es la mesa</h2>
 *
 * <p>{@code EnchantmentMenu} pregunta {@code isEnchantable} antes de ofrecer nada, asi que contestar
 * que no deja la mesa sin opciones y sin mensaje de error. La otra puerta -- el yunque y los libros
 * -- es {@link CrossbowEnchantMixin}, porque el yunque no pregunta esta: pregunta si el
 * encantamiento entra en el item. (^_^)</p>
 */
@Mixin(Item.class)
public abstract class CrossbowCurseMixin {

    @Inject(require = 1, method = "isEnchantable", at = @At("HEAD"), cancellable = true)
    private void cortescombat$noEnchantingTable(ItemStack stack,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (stack != null && stack.is(Items.CROSSBOW)
                && CrossbowRules.cursed(CrossbowRework.tuning())) {
            cir.setReturnValue(false);
        }
    }
}
