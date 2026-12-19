package com.cortes.combat.client;

import com.cortes.combat.item.tooltip.MealTooltip;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import org.joml.Matrix4f;

/**
 * Dibuja la linea de digestión de una comida: su sprite 16x16 junto al texto. (o_o)
 *
 * <p>Dos texturas propias en {@code textures/gui/}: una hora de arena plateada para la saciedad y
 * una gota dorada para la saturación. El texto sale de las claves de idioma, así que en inglés y
 * español dice lo mismo. (o_o)</p>
 */
public final class MealTooltipClient implements ClientTooltipComponent {

    private static final int ICON = 16;
    private static final int GAP = 3;
    private static final int TEXT_OFFSET = 4;

    private static final ResourceLocation SATIETY =
            ResourceIds.rl("textures/gui/meal_satiety.png");
    private static final ResourceLocation SATURATION =
            ResourceIds.rl("textures/gui/meal_saturation.png");

    private final ResourceLocation sprite;
    private final Component text;

    public MealTooltipClient(MealTooltip tooltip) {
        boolean saturation = tooltip.kind() == MealTooltip.SATURATION;
        this.sprite = saturation ? SATURATION : SATIETY;
        this.text = Component.translatable(saturation
                        ? "tooltip.cortescombat.meal.saturation"
                        : "tooltip.cortescombat.meal.satiety",
                tooltip.value()).withStyle(ChatFormatting.GRAY);
    }

    /** Registra la fabrica en el evento del bus del mod. (o_o) */
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(MealTooltip.class, MealTooltipClient::new);
    }

    @Override
    public int getWidth(Font font) {
        return ICON + GAP + font.width(text);
    }

    @Override
    public int getHeight() {
        return ICON;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        graphics.blit(sprite, x, y, ICON, ICON, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
    }

    @Override
    public void renderText(Font font, int x, int y, Matrix4f matrix,
                           MultiBufferSource.BufferSource bufferSource) {
        font.drawInBatch(text.getVisualOrderText(), (float) (x + ICON + GAP),
                (float) (y + TEXT_OFFSET), -1, true, matrix, bufferSource,
                Font.DisplayMode.NORMAL, 0, 15728880);
    }
}
