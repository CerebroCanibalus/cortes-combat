package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.FoodDataSeam;
import com.cortes.combat.survival.SurvivalRules;
import com.cortes.combat.survival.SurvivalState;
import com.cortes.combat.survival.SurvivalTicker;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The 1.20.1 body of the food seam: same rules, older eat funnel. (o_o)
 *
 * <p>1.20.1 has no {@code eat(FoodProperties)}: every food goes through {@code eat(int, float)}
 * ({@code eat(Item, ItemStack, LivingEntity)} ends there too), so one injection covers items and
 * the cake block alike. Same unique field, same NBT keys, same {@link FoodDataSeam}. (o_o)</p>
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin implements FoodDataSeam {

    @Unique
    private SurvivalState cortescombat$survival = SurvivalState.NEW;

    @Override
    public SurvivalState ccsState() {
        return this.cortescombat$survival;
    }

    @Override
    public void ccsSetState(SurvivalState state) {
        this.cortescombat$survival = state == null ? SurvivalState.NEW : state;
    }

    @Override
    public boolean ccsRework() {
        return ServerConfig.survivalRework();
    }

    @Inject(require = 1, method = "tick(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"), cancellable = true)
    private void cortescombat$survivalTick(Player player, CallbackInfo ci) {
        // El unico interruptor es la config (`survivalRework` en cortescombat-server.toml). (o_o)
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ci.cancel();
        SurvivalTicker.tick(player, (FoodData) (Object) this);
    }

    @Inject(require = 1, method = "addExhaustion(F)V", at = @At("HEAD"), cancellable = true)
    private void cortescombat$noExhaustion(float exhaustion, CallbackInfo ci) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ((FoodData) (Object) this).setExhaustion(0.0F);
        ci.cancel();
    }

    /** Comer fija saciedad y saturacion en vez de sumar nutricion. (o_o) */
    @Inject(require = 1, method = "eat(IF)V", at = @At("HEAD"), cancellable = true)
    private void cortescombat$eatRaw(int nutrition, float saturationModifier, CallbackInfo ci) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        float vanillaSaturation = nutrition * saturationModifier * 2.0F;
        this.cortescombat$survival = SurvivalRules.eat(ServerConfig.tuning(),
                this.cortescombat$survival, nutrition, vanillaSaturation);
        ci.cancel();
    }

    /** Con la barra llena se puede comer si no hay digestion corriendo. (o_o) */
    @Inject(require = 1, method = "needsFood", at = @At("HEAD"), cancellable = true)
    private void cortescombat$needsFood(CallbackInfoReturnable<Boolean> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        SurvivalState state = this.cortescombat$survival;
        if (state.satietyTicks() == 0) {
            cir.setReturnValue(true);
        }
    }

    /** La digestion viaja al guardado; los dos relojes cortos no. (o_o) */
    @Inject(require = 1, method = "addAdditionalSaveData", at = @At("TAIL"))
    private void cortescombat$saveMeal(CompoundTag tag, CallbackInfo ci) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        SurvivalState state = this.cortescombat$survival;
        tag.putInt("cortescombat_satiety_ticks", state.satietyTicks());
        tag.putInt("cortescombat_saturation_units", state.saturationUnits());
    }

    /** Al cargar, la digestion vuelve y los relojes arrancan en cero. (o_o) */
    @Inject(require = 1, method = "readAdditionalSaveData", at = @At("TAIL"))
    private void cortescombat$loadMeal(CompoundTag tag, CallbackInfo ci) {
        int satiety = Math.max(0, tag.getInt("cortescombat_satiety_ticks"));
        int saturation = satiety > 0 ? Math.max(0, tag.getInt("cortescombat_saturation_units")) : 0;
        this.cortescombat$survival = new SurvivalState(0, 0, satiety, saturation);
    }
}
