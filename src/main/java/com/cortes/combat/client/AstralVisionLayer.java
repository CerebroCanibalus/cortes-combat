package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModBlocks;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * La vision que se derrite cuando el jugador pisa Residuo Astral. (o_o)
 *
 * <p>Una capa de pantalla con la textura del cosmos encima del mundo y debajo del HUD; la
 * confusion que el bloque aplica pone el mareo de camara. Entre las dos, la vision no se puede
 * confundir con un efecto cualquiera. (^_^)</p>
 */
public class AstralVisionLayer implements LayeredDraw.Layer {

    private static final ResourceLocation VEIL = ResourceIds.rl("textures/gui/astral_veil.png");

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        if (!standingOnResidue(mc, player)) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        graphics.pose().pushPose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(0.55F, 0.08F, 0.10F, 0.78F);
        graphics.blit(VEIL, 0, 0, w, h, 0.0F, 0.0F, w, h, w, h);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    /** El bloque bajo los pies es Residuo Astral. (o_o) */
    static boolean standingOnResidue(Minecraft mc, LocalPlayer player) {
        return mc.level.getBlockState(player.getOnPos()).is(ModBlocks.RESIDUO_ASTRAL.get());
    }
}
