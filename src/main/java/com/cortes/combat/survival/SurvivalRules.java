package com.cortes.combat.survival;

/**
 * Food and health, as rules over integers. (o_o)
 *
 * <h2>The whole design in one paragraph</h2>
 *
 * <p>The player heals one point on a clock, and every point healed <em>costs food</em>. Food comes
 * back on its own clock. <b>Eating no longer adds food points:</b> a meal sets <em>satiety</em>
 * (how long digestion lasts) and <em>saturation</em> (how many extra points the pulses hand out).
 * While digesting, the food clock is fast and every pulse pays 1 + 1 while saturation remains.
 * Exhaustion is gone: the only thing that spends food is healing. (o_o)</p>
 *
 * <h2>Why nothing in this file imports Minecraft</h2>
 *
 * <p>Because the decision is the part that goes wrong. {@code step} takes integers and booleans and
 * returns what should happen; applying it -- {@code heal}, {@code hurt}, reading the gamerule,
 * asking the difficulty -- lives in {@link SurvivalTicker}, which is the one class that has to know
 * about Minecraft. That split is what lets every rule here be asserted from a bare JVM. (o_o)</p>
 *
 * <h2>Order inside a tick, and why it is heal-then-food</h2>
 *
 * <p>Healing runs first because it is the action that spends, and it has to be paid out of the food
 * the player has <em>at this instant</em>. The food clock runs second and sees the post-spend
 * number. Satiety decays at the top of the tick, in real time even when the bar is full; it only
 * decides whether the clock is fast and whether a pulse pays the extra point. (o_o)</p>
 */
public final class SurvivalRules {

    /** How much a starve costs. Vanilla's own number, kept. (o_o) */
    public static final float STARVE_DAMAGE = 1.0F;

    private SurvivalRules() {
    }

    /**
     * What one tick should do. (o_o)
     *
     * @param state      the four numbers after this tick; the same instance as the input when
     *                   nothing moved, so a caller can skip writing it
     * @param healAmount points of health to give, {@code 0} when nothing heals this tick
     * @param foodDelta  net change in food level: the heal's spend and the clock's gain, already
     *                   combined, so the caller writes the level exactly once
     * @param starve     the food clock fired at zero food with no digestion, so the caller should
     *                   apply vanilla's starvation
     */
    public record Plan(SurvivalState state, int healAmount, int foodDelta, boolean starve) {
    }

    /**
     * Advance one tick. (o_o)
     *
     * <p>Pure: same inputs, same output, no clock and no randomness. (o_o)</p>
     *
     * @param tuning         the six balance numbers
     * @param state          the four numbers as they stand
     * @param foodLevel      the player's food right now, {@code 0..20} in normal play
     * @param hurt           the player is below maximum health
     * @param regenerationOn the {@code naturalRegeneration} gamerule
     * @param hungry         the player has the Hunger effect: it switches digestion off and drains
     *                       satiety at double rate (o_o)
     */
    public static Plan step(SurvivalTuning tuning, SurvivalState state, int foodLevel,
                            boolean hurt, boolean regenerationOn, boolean hungry) {
        int food = foodLevel;
        int healTicks = state.healTicks();

        // --- Healing -------------------------------------------------------------
        //
        // Three gates and the third one is the price. Same shape as the first survival pass, only
        // the numbers moved: faster interval, same floor and same price. (o_o)
        int healAmount = 0;
        boolean mayHeal = regenerationOn && hurt
                && food >= tuning.minFoodToHeal()
                && food >= tuning.healFoodCost();
        if (mayHeal) {
            healTicks++;
            if (healTicks >= tuning.healInterval()) {
                healAmount = 1;
                food -= tuning.healFoodCost();
                healTicks = 0;
            }
        } else {
            // Reset, not hold: an interrupted heal starts over, like vanilla's own tickTimer. (o_o)
            healTicks = 0;
        }

        // --- Digestion -----------------------------------------------------------
        //
        // Satiety is real time: it drains even at a full bar, and the Hunger effect drains it at
        // double rate. When it reaches zero the meal is over and saturation is cleared with it;
        // without satiety there is no saturation, so no cold leftovers survive the meal. (o_o)
        int satiety = state.satietyTicks();
        int saturation = state.saturationUnits();
        if (satiety > 0) {
            satiety = Math.max(0, satiety - (hungry ? 2 : 1));
            if (satiety == 0) {
                saturation = 0;
            }
        }
        boolean digesting = satiety > 0 && !hungry;

        // --- The food clock ------------------------------------------------------
        //
        // One clock, two speeds. Fast while digesting (digestionInterval), slow otherwise
        // (foodCycleInterval). A pulse pays 1 point, plus 1 more while saturation lasts and the
        // bar has room for it; the extra point spends one saturation unit. At zero food with
        // digestion the clock repairs instead of starving; with no digestion it starves, which
        // is vanilla's exit at the bottom. (o_o)
        int foodCycleTicks = state.foodCycleTicks();
        boolean starve = false;
        if (food >= SurvivalTuning.MAX_FOOD) {
            // Full: the clock rests and no saturation is spent. (o_o)
            foodCycleTicks = 0;
        } else {
            foodCycleTicks++;
            int interval = digesting ? tuning.digestionInterval() : tuning.foodCycleInterval();
            if (foodCycleTicks >= interval) {
                foodCycleTicks = 0;
                if (food == 0 && !digesting) {
                    starve = true;
                } else {
                    int room = SurvivalTuning.MAX_FOOD - food;
                    int extra = digesting && saturation > 0 && room >= 2 ? 1 : 0;
                    if (extra > 0) {
                        saturation--;
                    }
                    food = Math.min(SurvivalTuning.MAX_FOOD, food + 1 + extra);
                }
            }
        }

        SurvivalState next = (healTicks == state.healTicks()
                && foodCycleTicks == state.foodCycleTicks()
                && satiety == state.satietyTicks()
                && saturation == state.saturationUnits())
                ? state
                : new SurvivalState(healTicks, foodCycleTicks, satiety, saturation);
        return new Plan(next, healAmount, food - foodLevel, starve);
    }

    /**
     * What a meal does to the state: <b>maximum of satiety and saturation, never a sum</b>. (o_o)
     *
     * <p>Eating does not add food points. A 4-point apple gives 4 s of satiety (at 20 t per point)
     * and as many saturation units as its vanilla saturation value, rounded. A better meal refreshes
     * to its own numbers; eating a worse one while a better digestion runs changes nothing, which
     * is what "no se desperdicia" means. (o_o)</p>
     *
     * @param nutrition         vanilla nutrition of the meal
     * @param vanillaSaturation vanilla saturation value ({@code nutrition * modifier * 2})
     */
    public static SurvivalState eat(SurvivalTuning tuning, SurvivalState state, int nutrition,
                                    float vanillaSaturation) {
        int points = Math.max(0, nutrition);
        int newSatiety = points * tuning.satietyTicksPerNutrition();
        int newSaturation = Math.max(0, Math.round(vanillaSaturation));
        int satiety = Math.max(state.satietyTicks(), newSatiety);
        int saturation = Math.max(state.saturationUnits(), newSaturation);
        if (satiety == state.satietyTicks() && saturation == state.saturationUnits()) {
            return state;
        }
        return new SurvivalState(state.healTicks(), state.foodCycleTicks(), satiety, saturation);
    }

    /** Whether that meal would improve satiety or saturation right now: the full-bar gate. (o_o) */
    public static boolean mealHelps(SurvivalTuning tuning, SurvivalState state, int nutrition,
                                    float vanillaSaturation) {
        int newSatiety = Math.max(0, nutrition) * tuning.satietyTicksPerNutrition();
        int newSaturation = Math.max(0, Math.round(vanillaSaturation));
        return newSatiety > state.satietyTicks() || newSaturation > state.saturationUnits();
    }

    /**
     * Whether a starving tick actually lands, and this is vanilla's condition, copied. (o_o)
     *
     * @param health current health, in points
     * @param hard   difficulty is hard
     * @param normal difficulty is normal
     */
    public static boolean starveFires(float health, boolean hard, boolean normal) {
        return health > 10.0F || hard || (health > 1.0F && normal);
    }
}
