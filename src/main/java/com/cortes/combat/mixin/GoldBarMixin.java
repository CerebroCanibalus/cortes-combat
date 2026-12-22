package com.cortes.combat.mixin;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.item.GoldTools;

import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La barra de durabilidad de las herramientas de oro mide contra la vida real de 190 usos. (o_o)
 *
 * <h2>El bug, y por que la barra se salia de la ranura</h2>
 *
 * <p>{@code GoldDurabilityMixin} le da a las herramientas de oro los 190 usos de
 * {@link WeaponMaterial#GOLDEN}, pero lo hace en <b>{@code ItemStack#getMaxDamage()}</b>. El ancho
 * y el color de la barra, en cambio, no leen ese metodo: leen <b>{@code Item#getMaxDamage(ItemStack)}</b>
 * (la 1.21.1) o el default de Forge que devuelve la vida vieja de 32 (la 1.20.1). Con 33 de dano o
 * mas el ancho calculado es negativo y la barra se dibuja fuera de la ranura y estirada. (o_o)</p>
 *
 * <p>Se fija aca, en los dos metodos de la barra, con el mismo numero que ya usa la durabilidad:
 * un solo dueÃ±o del 190 y dos lectores corregidos. (o_o)</p>
 */
@Mixin(Item.class)
public abstract class GoldBarMixin {

    /** Ancho de la barra con la vida real (13 px llenos a 0 de dano). (o_o) */
    @Inject(require = 1, method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void cortescombat$goldBarWidth(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!GoldTools.isGoldTiered(stack)) {
            return;
        }
        float max = (float) WeaponMaterial.GOLDEN.uses();
        int width = Math.round(13.0F - (float) stack.getDamageValue() * 13.0F / max);
        cir.setReturnValue(Mth.clamp(width, 0, 13));
    }

    /** Color de la barra con la vida real (verde -> rojo). (o_o) */
    @Inject(require = 1, method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void cortescombat$goldBarColor(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!GoldTools.isGoldTiered(stack)) {
            return;
        }
        float max = (float) WeaponMaterial.GOLDEN.uses();
        float f = Math.max(0.0F, (max - (float) stack.getDamageValue()) / max);
        cir.setReturnValue(Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F));
    }
}
