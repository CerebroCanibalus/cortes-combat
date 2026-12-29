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
        // **La capa ocupa una fila**: sin esto la barra de armadura (que dibuja encima segun
        // `leftHeight`) caia justo sobre los corazones de amor. (o_o)
        if (mc.gameMode != null && mc.gameMode.canHurtPlayer()) {
            mc.gui.leftHeight += 10;
        }
        int max = Math.max(1, ClientFurFunState.max());
        int love = Math.min(max, Math.max(0, ClientFurFunState.love()));
        // **Una sola fila**: con mas de 10 corazones (Chud 12, Tripalopus 14) la fila de arriba
        // quedaba debajo de la barra de armadura y no se veia subir. La fila crece hacia la
        // izquierda, simetrica con la comida de la derecha. (o_o)
        int x0 = graphics.guiWidth() / 2 - 91;
        int y0 = graphics.guiHeight() - 39;
        int extra = Math.max(0, max - 10);
        int startX = x0 - extra * HEART_STEP;
        boolean jitter = love >= max - 2;
        int hy = y0 + (jitter ? this.random.nextInt(2) : 0);
        for (int i = 0; i < max; i++) {
            int hx = startX + i * HEART_STEP;
            graphics.blitSprite(HEART_EMPTY, hx, hy, HEART_SIZE, HEART_SIZE);
            if (i < love) {
                graphics.blitSprite(HEART_FULL, hx, hy, HEART_SIZE, HEART_SIZE);
            }
        }
    }
}
