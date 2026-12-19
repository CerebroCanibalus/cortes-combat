package com.cortes.combat.survival;

/**
 * The four numbers survival runs on, and nothing else. (o_o)
 *
 * <p>Two short clocks ({@code healTicks}, {@code foodCycleTicks}) and two meal meters
 * ({@code satietyTicks}, {@code saturationUnits}). The clocks are countdowns of at most a few
 * seconds and are <b>not</b> saved: surviving a save would be progress the player did not earn, the
 * same argument {@code ContragolpeWindow} and {@code SecondWindWindow} already make. Dying or
 * relogging restarts both clocks from zero. (o_o)</p>
 *
 * <p><b>The meal meters are different: they persist across a relog</b> (they are progress paid for
 * with the food item) and are <b>lost on death</b> (a fresh respawn has no digestion). Their home is
 * {@code FoodData}'s own NBT via the mixin seam, not this record's codec. (o_o)</p>
 *
 * <p>It is pure: no Minecraft type, so the rules that advance it are testable on a bare JVM. (o_o)</p>
 *
 * @param healTicks        how far into {@link SurvivalTuning#healInterval()} the healing clock is
 * @param foodCycleTicks   how far into the active food clock interval it is
 * @param satietyTicks     remaining ticks of digestion; while > 0 the food clock is fast
 * @param saturationUnits  extra food points left to hand out, 1 per fast pulse
 */
public record SurvivalState(int healTicks, int foodCycleTicks, int satietyTicks,
                            int saturationUnits) {

    /** Every player starts with nothing running. (o_o) */
    public static final SurvivalState NEW = new SurvivalState(0, 0, 0, 0);
}
