package com.cortes.combat.survival;

/**
 * The six numbers that decide survival, and nothing else. (o_o)
 *
 * <p>No Minecraft type appears in this file, on purpose. Every rule the design makes about food
 * and health is expressed as an argument to {@link SurvivalRules}, so the whole system can be
 * asked a question from a bare JVM test -- which is the only way this project has ever caught a
 * rule that was written backwards.</p>
 *
 * <h2>Where the numbers come from (design v2, 2026-12-17)</h2>
 *
 * <p>Everything is {@code 4x} faster than the first proposal: fights accumulate damage in a few
 * seconds, so healing has to be slower than damage but fast enough not to feel like a sentence.
 * 2 hp/s while food lasts, 1 hp/s at the floor, and digestion brings the food bar back at four
 * times the slow clock and +1 point per pulse while saturation lasts. (o_o)</p>
 *
 * <p>{@code ServerConfig} reads them out of the server config; {@link #DEFAULTS} is what the game
 * runs before a config has been loaded. The config defaults and these must be the same numbers,
 * and {@code SurvivalWiringTest.theConfigDefaultsAreTheOnlyTruth} says so. (o_o)</p>
 *
 * <h2>Why the constructor clamps instead of trusting</h2>
 *
 * <p>Because a clock that can never fire is a silent bug. {@code ModConfigSpec} already restricts
 * each value to a range, but this record is also constructed by tests and may one day be read from
 * somewhere that does not clamp -- and an interval of zero or a negative one would make healing
 * happen every tick, which is not a balance problem anybody would report, it is a player who cannot
 * die. Clamping costs four comparisons at construction and removes a class of failure outright.
 * (o_o)</p>
 *
 * @param healInterval             ticks between one point of natural healing: <b>10</b> (0,5 s,
 *                                 2 hp/s; before 40) (o_o)
 * @param healFoodCost             food points spent per point healed: 1 (2 food/s while healing)
 * @param minFoodToHeal            the food floor: 6 (vanilla's 18 lowered so food is a resource
 *                                 you spend)
 * @param foodCycleInterval        ticks per turn of the <b>slow</b> food clock: <b>40</b> (1 point
 *                                 per 2 s; 20 before the 2026-12-18 playtest, 80 in v1). Also paces
 *                                 starvation. (o_o)
 * @param digestionInterval        ticks per turn of the <b>fast</b> food clock while there is
 *                                 satiety: <b>10</b> (1 point per 0,5 s) (o_o)
 * @param satietyTicksPerNutrition ticks of satiety per nutrition point of a meal: <b>20</b> (1 s
 *                                 per point -> a 4-point apple digests for 4 s) (o_o)
 */
public record SurvivalTuning(int healInterval, int healFoodCost, int minFoodToHeal,
                             int foodCycleInterval, int digestionInterval,
                             int satietyTicksPerNutrition) {

    /** What runs before a config has been read. Kept in step with {@code ServerConfig}. (o_o) */
    public static final SurvivalTuning DEFAULTS = new SurvivalTuning(10, 1, 6, 40, 10, 20);

    /** Vanilla's own food ceiling, and {@code FoodData} clamps every write to it. */
    public static final int MAX_FOOD = 20;

    public SurvivalTuning {
        healInterval = Math.max(1, healInterval);
        // Never zero: a heal that costs nothing is the closed cycle with the price removed, and the
        // design's whole argument for food is that healing spends it. (o_o)
        healFoodCost = Math.max(1, healFoodCost);
        minFoodToHeal = Math.max(0, Math.min(MAX_FOOD, minFoodToHeal));
        foodCycleInterval = Math.max(1, foodCycleInterval);
        digestionInterval = Math.max(1, digestionInterval);
        satietyTicksPerNutrition = Math.max(1, satietyTicksPerNutrition);
    }
}
