package com.cortes.combat.survival;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.net.MealStatePayload;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameRules;

/**
 * The one class where survival touches Minecraft. (o_o)
 *
 * <h2>The porting contract, which is the whole reason this file exists separately</h2>
 *
 * <p>The version-specific surface stays small and named: rules in {@code SurvivalRules},
 * {@code SurvivalTuning}, {@code SurvivalState} (no Minecraft types), this adapter, and the seams
 * ({@code FoodDataMixin}, {@code ItemStackDrinkDurationMixin}, {@code ItemFoodUseMixin}). (o_o)</p>
 *
 * <h2>What vanilla's tick did, and what happened to each part</h2>
 *
 * <ul>
 *   <li><b>Exhaustion</b> &mdash; <em>removed entirely</em>, zeroed every tick and shut at
 *       {@code addExhaustion}.</li>
 *   <li><b>Fast healing</b> (saturation) &mdash; <em>removed</em>; saturation now means a meal's
 *       extra digesting points, not vanilla's quick-heal meter.</li>
 *   <li><b>Slow healing</b> &mdash; <em>replaced</em> by {@link SurvivalRules#step}: faster
 *       interval, floor and price are config, and healing spends food.</li>
 *   <li><b>Starvation</b> &mdash; kept verbatim, asked at zero food with no digestion.</li>
 * </ul>
 */
public final class SurvivalTicker {

    /** How often the HUD sync goes out while digesting; the bar does not need 20 Hz. (o_o) */
    private static final int SYNC_EVERY = 5;

    private SurvivalTicker() {
    }

    /**
     * Replaces {@code FoodData#tick}. Server side only, which is where vanilla called it. (o_o)
     *
     * @param player the player whose food and health are being advanced
     * @param data   that player's {@code FoodData}, handed over by the mixin
     */
    public static void tick(Player player, FoodData data) {
        if (player.level().isClientSide || !ServerConfig.survivalRework()) {
            return;
        }
        // El sistema de exhaustion esta apagado: cero y no una reliquia de un guardado viejo. (o_o)
        data.setExhaustion(0.0F);

        FoodDataSeam seam = (FoodDataSeam) (Object) data;
        SurvivalState before = seam.ccsState();
        int foodLevel = data.getFoodLevel();
        boolean regenerationOn = player.level().getGameRules()
                .getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        boolean hungry = player.hasEffect(MobEffects.HUNGER);

        SurvivalRules.Plan plan = SurvivalRules.step(ServerConfig.tuning(), before, foodLevel,
                player.isHurt(), regenerationOn, hungry);
        SurvivalState after = plan.state();

        if (after != before) {
            seam.ccsSetState(after);
        }

        if (plan.healAmount() > 0) {
            // Through `heal()` and not around it: LivingHealEvent still sees it (Cicatrizador). (o_o)
            player.heal(plan.healAmount());
        }

        if (plan.foodDelta() != 0) {
            data.setFoodLevel(foodLevel + plan.foodDelta());
        }

        if (plan.starve()) {
            starve(player);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            syncMeal(serverPlayer, before, after);
        }
    }

    /**
     * Manda la digestion al cliente para el subrayado plateado del HUD: <b>cada 5 ticks mientras
     * dura</b>, y un cero al terminar. (o_o)
     *
     * <p>El paquete lleva tambien la saturacion para que el cliente pueda preguntar
     * {@code mealHelps} con la misma foto que el servidor. (o_o)</p>
     */
    private static void syncMeal(ServerPlayer player, SurvivalState before, SurvivalState after) {
        boolean digesting = after.satietyTicks() > 0;
        boolean due = digesting
                ? before.satietyTicks() % SYNC_EVERY == 0
                : before.satietyTicks() > 0;
        if (!due) {
            return;
        }
        // El cliente siempre lee el estado post-tick; el paquete manda los dos numeros. (o_o)
        CombatPackets.sendToPlayer(player,
                new MealStatePayload(after.satietyTicks(), after.saturationUnits()));
    }

    /**
     * Vanilla's starvation, branch for branch. (o_o)
     *
     * <p>On a zero food level with digestion the rules regenerate instead, so this and the food
     * clock never fire together.</p>
     */
    private static void starve(Player player) {
        Difficulty difficulty = player.level().getDifficulty();
        if (SurvivalRules.starveFires(player.getHealth(), difficulty == Difficulty.HARD,
                difficulty == Difficulty.NORMAL)) {
            player.hurt(player.damageSources().starve(), SurvivalRules.STARVE_DAMAGE);
        }
    }
}
