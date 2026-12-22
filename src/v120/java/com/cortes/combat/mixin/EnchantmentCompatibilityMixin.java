package com.cortes.combat.mixin;

import com.cortes.combat.enchant.CombatEnchantRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Los dos disparos del arcabuz, excluyentes en 1.20.1.
 *
 * <h2>Por que un mixin y no una sobreescritura</h2>
 *
 * <p><b>En 1.20.1 {@code Enchantment#isCompatibleWith} es {@code final}</b> -- verificado con
 * {@code javap} sobre el jar mapeado -- asi que la clase anonima de
 * {@code CombatEnchantRegistry} no puede contestarla. La pata 1.21.1 no necesita nada de esto: ahi
 * el campo {@code exclusive_set} del JSON es la respuesta, y el juego lo lee en el yunque y en la
 * mesa.</p>
 *
 * <p><b>El sintoma de que esto falte es silencio.</b> Los dos encantamientos se pueden poner en un
 * mismo arcabuz, el disparo elige uno, y el jugador ve un arma que promete dos cosas. La regla es
 * la misma en las dos patas y vive en {@link CombatEnchantRules#shareTheArcabuz}. (o_o)</p>
 */
@Mixin(Enchantment.class)
public abstract class EnchantmentCompatibilityMixin {

    @Inject(require = 1, method = "isCompatibleWith", at = @At("HEAD"), cancellable = true)
    private void cortescombat$twoShotsOneGun(Enchantment other,
                                             CallbackInfoReturnable<Boolean> ci) {
        Enchantment self = (Enchantment) (Object) this;
        ResourceLocation mine = ForgeRegistries.ENCHANTMENTS.getKey(self);
        ResourceLocation theirs = ForgeRegistries.ENCHANTMENTS.getKey(other);
        if (mine == null || theirs == null) {
            return;
        }
        if (CombatEnchantRules.shareTheArcabuz(mine.getPath(), theirs.getPath())) {
            ci.setReturnValue(false);
        }
    }
}
