package com.cortes.combat.survival;

import com.cortes.combat.config.ServerConfig;

import net.minecraft.world.entity.player.Player;

/**
 * La puerta de "se puede comer con la barra llena": <b>solo si el bocado mejora saciedad o
 * saturacion</b>. (o_o)
 *
 * <p>Vive fuera de las reglas porque necesita el {@code FoodData} del jugador; la aritmetica la
 * hace {@link SurvivalRules#mealHelps}. (o_o)</p>
 */
public final class MealGate {

    private MealGate() {
    }

    /** Si comerse esa comida mejoraria la digestion actual del jugador. (o_o) */
    public static boolean helps(Player player, int nutrition, float vanillaSaturation) {
        if (player == null) {
            return false;
        }
        if (!(player.getFoodData() instanceof FoodDataSeam seam) || !seam.ccsRework()) {
            return false;
        }
        return SurvivalRules.mealHelps(ServerConfig.tuning(), seam.ccsState(), nutrition,
                vanillaSaturation);
    }
}
