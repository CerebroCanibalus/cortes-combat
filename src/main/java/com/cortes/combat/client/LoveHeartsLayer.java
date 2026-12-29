package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * La barra de "vida" de la version de broma: corazones de amor que se van llenando. (o_o)
 *
 * <p>Reemplaza la capa de vida vanilla: mismo lugar, mismos sprites de corazon, pero el relleno
 * es el amor y late cuando esta por llenarse. (^o^)</p>
 */
public class LoveHeartsLayer implements LayeredDraw.Layer {

    private static final ResourceLocation HEART_EMPTY = ResourceIds.mc("hud/heart/container");
    private static final ResourceLocation HEART_FULL = ResourceIds.mc("hud/heart/full");
    private static final int HEART_SIZE = 9;
    private static final int HEART_STEP = 8;

    private final RandomSource random = RandomSource.create();

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        int max = Math.max(1, ClientFurFunState.max());
        int love = Math.min(max, Math.max(0, ClientFurFunState.love()));
        int rows = (max + 9) / 10;
        int spacing = Math.max(10 - (rows - 2), 3);
        int x0 = graphics.guiWidth() / 2 - 91;
        int y0 = graphics.guiHeight() - 39;
        boolean jitter = love >= max - 2;
        for (int i = max - 1; i >= 0; i--) {
            int hx = x0 + (i % 10) * HEART_STEP;
            int hy = y0 - (i / 10) * spacing + (jitter ? this.random.nextInt(2) : 0);
            graphics.blitSprite(HEART_EMPTY, hx, hy, HEART_SIZE, HEART_SIZE);
            if (i < love) {
                graphics.blitSprite(HEART_FULL, hx, hy, HEART_SIZE, HEART_SIZE);
            }
        }
    }
}
