package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.FoodDataSeam;
import com.cortes.combat.survival.SurvivalRules;
import com.cortes.combat.survival.SurvivalState;
import com.cortes.combat.survival.SurvivalTicker;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's food tick, replaced; the exhaustion tap, shut; and (design v2) the eat gate, which
 * turns a meal into satiety and saturation instead of food points. (o_o)
 *
 * <h2>Two injections, both at HEAD, both cancellable -- and that is the whole seam</h2>
 *
 * <p>Every number this changes lives in {@link SurvivalTicker} and the rules behind it live in
 * {@code SurvivalRules}. Nothing here is a conditional, a constant or an ordinal, which is the
 * point: {@code refs/combatify} patches this same method with {@code @ModifyExpressionValue}
 * against the literal {@code 18}, {@code 10} and {@code 80} inside it, each addressed by ordinal,
 * and every one of those stops matching the day Mojang moves a number -- silently, on a method
 * that still compiles. One injection that applies or fails loudly at bootstrap, and the behaviour
 * somewhere it can be read, is the portable shape.</p>
 *
 * <h2>Verified with {@code javap}, per the project's own rule</h2>
 *
 * <pre>
 *   public void tick(net.minecraft.world.entity.player.Player);
 *       descriptor: (Lnet/minecraft/world/entity/player/Player;)V
 *   public void addExhaustion(float);
 *       descriptor: (F)V
 *   public void eat(int, float);              // nutrition, saturation modifier
 *   public void eat(FoodProperties);
 *   public boolean needsFood();
 * </pre>
 *
 * <p>In 1.21.1 {@code eat(FoodProperties)} calls the private {@code add} directly (it does not go
 * through {@code eat(int, float)}), so both overloads are cancelled here. The v120 twin does the
 * same job on 1.20.1's {@code eat(int, float)} funnel. (o_o)</p>
 *
 * <h2>Why the state lives in a unique field on FoodData</h2>
 *
 * <p>Because eating reaches {@code FoodData} with no player in hand: the cake block calls
 * {@code getFoodData().eat(2, 0.1F)} straight. The four numbers live here and travel through
 * vanilla's own {@code addAdditionalSaveData}/{@code readAdditionalSaveData}: satiety and
 * saturation persist across a relog, the two short clocks do not (they come back at zero). (o_o)</p>
 *
 * <h2>Why shutting {@code addExhaustion} matters even though the tick never reads it</h2>
 *
 * <p>Cancelling the tick alone would already remove exhaustion's <em>effect</em>, because that is
 * the only place the number is consumed. But the number would go on being written by
 * {@code Player#causeFoodExhaustion}. {@code addExhaustion} is the single funnel every one of those
 * writers goes through, so cancelling it here shuts the system at its source instead of at its
 * consequence. (o_o)</p>
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin implements FoodDataSeam {

    /** The survival state on this food data; see {@link FoodDataSeam}. (o_o) */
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

    /**
     * {@code SurvivalTicker} takes the {@code FoodData} as an argument instead of casting inside
     * it, so the cast that a mixin needs -- {@code this} has no declared relation to the
     * target at compile time -- happens exactly once, here, next to the thing it is for.
     */
    @Inject(require = 1, method = "tick(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"), cancellable = true)
    private void cortescombat$survivalTick(Player player, CallbackInfo ci) {
        // El unico interruptor es la config (`survivalRework` en cortescombat-server.toml): en
        // false el tick es el de vanilla tal cual. (o_o)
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
        // Two jobs on one line each: `ci.cancel()` is what keeps the value from being written at
        // all, `setExhaustion` is what clears a value a save written before this rework already
        // carries. (o_o)
        ((FoodData) (Object) this).setExhaustion(0.0F);
        ci.cancel();
    }

    /**
     * Comer no suma nutricion: fija saciedad y saturacion (maximo, nunca suma). (o_o)
     *
     * <p>{@code FoodProperties} effects are applied elsewhere ({@code LivingEntity#eat}); this only
     * replaces the {@code add(nutrition, saturation)} half. (o_o)</p>
     */
    @Inject(require = 1, method = "eat(Lnet/minecraft/world/food/FoodProperties;)V",
            at = @At("HEAD"), cancellable = true)
    private void cortescombat$eatFood(FoodProperties food, CallbackInfo ci) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        this.cortescombat$survival = SurvivalRules.eat(ServerConfig.tuning(),
                this.cortescombat$survival, food.nutrition(), food.saturation());
        ci.cancel();
    }

    /**
     * El otro camino de comer: {@code eat(int, float)} con la nutricion y el modificador de
     * saturacion. Lo usa el pastel ({@code CakeBlock#eat} llama {@code eat(2, 0.1F)} directo).
     * (o_o)
     */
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

    /**
     * Con la barra llena igual se puede empezar una digestion si no hay ninguna corriendo. (o_o)
     *
     * <p>Es la puerta de vanilla ({@code needsFood()}); el caso fino de "la comida mejoraria lo que
     * ya tengo" lo resuelve {@code ItemFoodUseMixin}, que si conoce el item. (o_o)</p>
     */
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

    /** Satiedad y saturacion viajan al guardado; los dos relojes cortos no. (o_o) */
    @Inject(require = 1, method = "addAdditionalSaveData", at = @At("TAIL"))
    private void cortescombat$saveMeal(CompoundTag tag, CallbackInfo ci) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        SurvivalState state = this.cortescombat$survival;
        tag.putInt("cortescombat_satiety_ticks", state.satietyTicks());
        tag.putInt("cortescombat_saturation_units", state.saturationUnits());
    }

    /** Al cargar, la digestion vuelve y los dos relojes cortos empiezan de cero. (o_o) */
    @Inject(require = 1, method = "readAdditionalSaveData", at = @At("TAIL"))
    private void cortescombat$loadMeal(CompoundTag tag, CallbackInfo ci) {
        int satiety = Math.max(0, tag.getInt("cortescombat_satiety_ticks"));
        int saturation = satiety > 0 ? Math.max(0, tag.getInt("cortescombat_saturation_units")) : 0;
        this.cortescombat$survival = new SurvivalState(0, 0, satiety, saturation);
    }
}
