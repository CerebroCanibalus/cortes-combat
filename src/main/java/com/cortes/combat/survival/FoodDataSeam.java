package com.cortes.combat.survival;

/**
 * Proof, at runtime, that {@code FoodDataMixin} actually landed on {@code FoodData}; and since
 * design v2, the door to the survival state that lives on it. (o_o)
 *
 * <h2>Why a marker is needed at all</h2>
 *
 * <p>Because the two ways this seam can be off do not look alike, and only one of them is
 * loud:</p>
 *
 * <ul>
 *   <li><b>A descriptor that does not match</b> throws during class transformation. With
 *       {@code required: true} and {@code injectors.defaultRequire: 1} in
 *       {@code cortescombat.mixins.json}, an injection that finds no target is fatal &mdash; and
 *       that is a real, verified safety net.</li>
 *   <li><b>A config that never got registered</b> loads the class perfectly well, applies nothing,
 *       and reports success. The whole survival rework would then be off while every log line in
 *       the world stayed green.</li>
 * </ul>
 *
 * <p>The first is caught by loading the class. The second is caught only by asking the class
 * what it became &mdash; which is what this interface is. The mixin declares it, so a
 * {@code FoodData} that has been through the mixin implements it and one that has not does
 * not. Reading {@code isAssignableFrom} is then an honest question with an honest answer. (o_o)</p>
 *
 * <h2>Why the state lives on FoodData and not on an attachment</h2>
 *
 * <p>Because eating reaches {@code FoodData#eat} with no player in hand: the cake block calls
 * {@code player.getFoodData().eat(2, 0.1F)} straight, and the item path goes through
 * {@code Player#eat}, which differs between 1.20.1 and 1.21.1. Putting the four numbers on the
 * {@code FoodData} makes the eat seam version-agnostic and lets vanilla's own NBT methods carry
 * satiety and saturation across a relog. (o_o)</p>
 */
public interface FoodDataSeam {

    /** The survival state on this {@code FoodData}; never null. (o_o) */
    SurvivalState ccsState();

    /** Writes the survival state on this {@code FoodData}. (o_o) */
    void ccsSetState(SurvivalState state);

    /** Whether the survival rework is active for this food data's world, as of its last tick. (o_o) */
    boolean ccsRework();
}
