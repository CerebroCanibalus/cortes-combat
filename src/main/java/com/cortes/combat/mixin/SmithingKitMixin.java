package com.cortes.combat.mixin;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * <b>Reemplazar un modulo devuelve el anterior.</b>
 *
 * <h2>Por que hace falta un mixin</h2>
 *
 * <p>Porque la receta produce <em>un</em> stack y el jugador merece dos cosas: su ballesta mejorada
 * y el kit que tenia. La version que se descarto avisaba que el viejo se perdia, y "perder un item
 * por probar" se siente castigo: el diseno pide que probar modulos sea barato, y el que paga la
 * prueba es el hierro de la mesa, no el kit. (o_o)</p>
 *
 * <p><b>Se mira el slot de la base antes de que la mesa lo gaste.</b> {@code onTake} corre antes de
 * {@code shrinkStackInSlot}, asi que el slot 1 todavia tiene la ballesta con el modulo viejo y el
 * resultado ya tiene el nuevo: la comparacion es exacta, no una reconstruccion. (^_^)</p>
 *
 * <p>Solo en el servidor: el cliente tiene su propia copia del menu, y un kit inventado ahi lo
 * pisaria el siguiente paquete de inventario. (o_o)</p>
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingKitMixin {

    /** El slot de la base en la mesa de herreria, en las dos patas. (o_o) */
    private static final int BASE_SLOT = 1;

    @Inject(require = 1, method = "onTake", at = @At("HEAD"))
    private void cortescombat$returnTheOldKit(Player player, ItemStack result, CallbackInfo ci) {
        if (player == null || player.level().isClientSide() || !result.is(Items.CROSSBOW)) {
            return;
        }
        CrossbowModule installed = WeaponData.crossbowModule(result);
        if (installed == null || installed == CrossbowModule.NONE) {
            return;
        }
        SmithingMenu menu = (SmithingMenu) (Object) this;
        CrossbowModule previous = WeaponData.crossbowModule(menu.getSlot(BASE_SLOT).getItem());
        if (previous == null || previous == CrossbowModule.NONE || previous == installed) {
            return;
        }
        ItemStack kit = CrossbowModuleItem.of(previous);
        if (!player.getInventory().add(kit)) {
            player.drop(kit, false);
        }
    }
}
