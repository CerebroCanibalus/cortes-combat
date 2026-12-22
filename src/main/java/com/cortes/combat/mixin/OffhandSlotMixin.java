package com.cortes.combat.mixin;

import com.cortes.combat.hands.Hands;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The off hand slot refuses what does not fit in it.
 *
 * <p><b>Por que un mixin sobre {@code Slot} y no sobre el menu.</b> El slot de la offhand de
 * vanilla es un {@code Slot} pelado dentro de un {@code Slot} anonimo (verificado en las fuentes
 * de 21.1.250, {@code InventoryMenu}: {@code addSlot(new Slot(playerInventory, 40, 77, 62) {})}),
 * y a un anonimo no se le puede agregar un metodo. La clase de la que es, en cambio, si: y
 * {@code mayPlace} es <b>la</b> pregunta que hace el juego antes de dejar algo en un slot.</p>
 *
 * <p><b>Y el mismo mixin responde en los dos lados, que es lo que hace falta.</b> El cliente lo
 * usa para <b>grisar el slot</b> (el jugador ve que no cabe antes de intentarlo) y el server
 * para <b>negar el click</b> (que es el que de verdad decide). Un mixin que solotocara el
 * cliente dejaria la puerta abierta, y uno que solo tocara el server dejaria al jugador
 * descubriÃ©ndolo a base de clicks perdidos.</p>
 *
 * <p><b>Y la pregunta no es "es un arma de dos manos" sino "cabe aqui".</b> La regla vive en
 * {@link com.cortes.combat.core.weapon.HandRules} y este mixin solo la consulta: el arma de la
 * main ocupa la offhand, y un arma de dos manos no va en la offhand porque necesita las dos
 * manos.</p>
 */
@Mixin(Slot.class)
public abstract class OffhandSlotMixin {

    /**
     * The off hand slot refuses what does not fit.
     *
     * <p><b>El slot de la offhand es el 40 del inventario del jugador</b> (las 36 del
     * inventario, las 4 de armadura y la offhand), y el contenedor del slot es el inventario
     * del jugador, que ademas sabe de quien es. Las dos preguntas se Contestan con el
     * contenedor, sin preguntar nada al mundo.</p>
     */
    @Inject(require = 1, method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void cortescombat$twoHandsTakeBoth(ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        Slot self = (Slot) (Object) this;
        if (((SlotAccessor) self).cortescombat$slot() != Inventory.SLOT_OFFHAND) {
            return;
        }
        if (!(self.container instanceof Inventory inventory)) {
            return;
        }
        Player player = inventory.player;
        if (player == null) {
            return;
        }
        if (!Hands.offhandAccepts(player, stack)) {
            ci.setReturnValue(false);
        }
    }
}
