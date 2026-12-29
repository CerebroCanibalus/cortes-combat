package com.cortes.combat.client;

import com.cortes.combat.furfun.LoveRules;

/**
 * El estado del Dia de los Inocentes que el cliente sabe: amor, maximo y clase. (o_o)
 */
public final class ClientFurFunState {

    private static volatile int love;
    private static volatile int max = LoveRules.BASE_MAX;
    private static volatile String heroId = "";

    private ClientFurFunState() {
    }

    public static void accept(int newLove, int newMax, String newHeroId) {
        love = Math.max(0, newLove);
        max = Math.max(1, newMax);
        heroId = newHeroId == null ? "" : newHeroId;
    }

    public static int love() {
        return love;
    }

    public static int max() {
        return max;
    }

    public static String heroId() {
        return heroId;
    }

    public static void clear() {
        love = 0;
        max = LoveRules.BASE_MAX;
        heroId = "";
    }
}
