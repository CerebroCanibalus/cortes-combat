package com.cortes.combat.mixin;

import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The slot's own index in its container, which vanilla keeps private.
 *
 * <p><b>Por que hace falta.</b> El slot de la offhand es el 40 del inventario del jugador (las
 * 36 del inventario, las 4 de armadura y la offhand), y esa es la unica forma de reconocerlo:
 * el indice del MENU no sirve, porque el menu de creativo tiene otra distribucion y el del
 * inventario de supervivencia no.</p>
 *
 * <p>Un accessor y no un mixin con logica: el campo es privado y lo que se quiere es leerlo.</p>
 */
@Mixin(Slot.class)
public interface SlotAccessor {

    /** The slot's index in its container. */
    @Accessor("slot")
    int cortescombat$slot();
}
