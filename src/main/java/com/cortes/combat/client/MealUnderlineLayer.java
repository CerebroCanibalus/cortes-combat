package com.cortes.combat.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;

/**
 * El subrayado plateado bajo la barra de hambre: <b>cuánta digestión queda</b>. (o_o)
 *
 * <p>Mide lo mismo que la barra de vanilla: 81 px de ancho desde el centro + 91 hacia la
 * izquierda, dos filas debajo de los muslos. El relleno es proporcional a la saciedad restante
 * frente a la ventana máxima vanilla (10 de nutrición). Solo se dibuja mientras hay digestión;
 * si no, el jugador no ve nada que no signifique nada. (o_o)</p>
 */
public class MealUnderlineLayer implements LayeredDraw.Layer {

    /** Ancho de la barra de comida vanilla: 10 iconos de 9 px cada 8. (o_o) */
    private static final int WIDTH = 81;

    /** Grosor del subrayado en pixeles. (o_o) */
    private static final int THICKNESS = 2;

    /** Plata: el color que pidio el diseno (no dorado). (o_o) */
    private static final int SILVER = 0xFFBFC4C9;

    /** La nutricion mas alta de vanilla (guiso de conejo): el denominador de la fraccion. (o_o) */
    private static final int MAX_NUTRITION = 10;

    /** Se dibuja justo debajo de los muslos (que ocupan height - 39 .. height - 30). (o_o) */
    private static final int DROP = 10;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        int satiety = ClientMealState.satietyTicks();
        if (satiety <= 0) {
            return;
        }
        int max = Math.max(1, MAX_NUTRITION * SyncedSettings.satietyTicksPerNutrition());
        float ratio = Math.min(1.0F, satiety / (float) max);
        int filled = Math.max(1, Math.round(WIDTH * ratio));
        int x = graphics.guiWidth() / 2 + 91 - WIDTH;
        int y = graphics.guiHeight() - 39 + DROP;
        graphics.fill(x, y, x + filled, y + THICKNESS, SILVER);
    }
}
