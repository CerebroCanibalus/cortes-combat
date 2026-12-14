package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModBlocks;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * La pata 1.20.1 de la vision astral: misma capa, interfaz vieja. (o_o)
 */
public class AstralVisionLayer implements IGuiOverlay {

    private static final ResourceLocation VEIL = ResourceIds.rl("textures/gui/astral_veil.png");

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick,
                       int screenWidth, int screenHeight) {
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

    static boolean standingOnResidue(Minecraft mc, LocalPlayer player) {
        return mc.level.getBlockState(player.getOnPos()).is(ModBlocks.RESIDUO_ASTRAL.get());
    }
}
