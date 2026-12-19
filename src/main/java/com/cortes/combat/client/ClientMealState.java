package com.cortes.combat.client;

import com.cortes.combat.net.MealStatePayload;
import com.cortes.combat.survival.FoodDataSeam;
import com.cortes.combat.survival.SurvivalState;

import net.minecraft.client.Minecraft;

/**
 * Lo que el cliente sabe de la digestión del jugador local: <b>el espejo del HUD</b>. (o_o)
 *
 * <p>Lo manda el servidor en {@code MealStatePayload} cada 5 ticks mientras dura la digestión, y el
 * reloj local baja un tick por tick para que un paquete perdido no congele el subrayado. Además se
 * copia al {@code FoodData} del cliente para que {@code MealGate} pregunte lo mismo que el
 * servidor al decidir si se puede comer con la barra llena. (o_o)</p>
 */
public final class ClientMealState {

    /** Saciiedad restante en ticks; 0 = sin digestión. (o_o) */
    private static int satietyTicks;

    /** Saturacion restante en unidades; se limpia al terminar la saciedad. (o_o) */
    private static int saturationUnits;

    private ClientMealState() {
    }

    /** Llegó la foto del servidor. (o_o) */
    public static void accept(MealStatePayload payload) {
        satietyTicks = Math.max(0, payload.satietyTicks());
        saturationUnits = Math.max(0, payload.saturationUnits());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.player.getFoodData() instanceof FoodDataSeam seam) {
            seam.ccsSetState(new SurvivalState(0, 0, satietyTicks, saturationUnits));
        }
    }

    public static int satietyTicks() {
        return satietyTicks;
    }

    public static int saturationUnits() {
        return saturationUnits;
    }

    /** Un tick del cliente: el reloj local baja solo. (o_o) */
    public static void tick() {
        if (satietyTicks > 0) {
            satietyTicks--;
        }
        if (satietyTicks == 0) {
            saturationUnits = 0;
        }
    }

    /** Otro mundo: no hay digestión del mundo anterior. (o_o) */
    public static void clear() {
        satietyTicks = 0;
        saturationUnits = 0;
    }
}
