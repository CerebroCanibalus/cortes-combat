package com.cortes.combat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * The 1.20.1 twin of the silver meal underline: same geometry, older overlay interface. (o_o)
 */
public class MealUnderlineLayer implements IGuiOverlay {

    private static final int WIDTH = 81;
    private static final int THICKNESS = 2;
    private static final int SILVER = 0xFFBFC4C9;
    private static final int MAX_NUTRITION = 10;
    private static final int DROP = 10;

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick,
                       int screenWidth, int screenHeight) {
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
        int x = screenWidth / 2 + 91 - WIDTH;
        int y = screenHeight - 39 + DROP;
        graphics.fill(x, y, x + filled, y + THICKNESS, SILVER);
    }
}
