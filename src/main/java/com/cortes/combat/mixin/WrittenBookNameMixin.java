package com.cortes.combat.mixin;

import com.cortes.combat.special.AnimatedName;
import com.cortes.combat.special.ManyfoldBook;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WrittenBookItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El libro del Manyfold tiene el mismo nombre animado que la Larvikita. (o_o)
 *
 * <p><b>El libro sigue siendo el written_book de vanilla</b> para que se abra con el GUI de
 * siempre y comparta los datos; solo se anima su titulo cuando es el del Manyfold. Se inyecta
 * en el retorno de {@code WrittenBookItem#getName}, que existe con el mismo nombre en las dos
 * patas, y se recalcula en cada pedido. (^_^)</p>
 */
@Mixin(WrittenBookItem.class)
public abstract class WrittenBookNameMixin {

    @Inject(require = 1, method = "getName", at = @At("RETURN"), cancellable = true)
    private void cortescombat$animateManyfold(ItemStack stack,
                                              CallbackInfoReturnable<Component> callback) {
        Component current = callback.getReturnValue();
        if (current != null && ManyfoldBook.TITLE.equals(current.getString())) {
            callback.setReturnValue(AnimatedName.of(current.getString()));
        }
    }
}
