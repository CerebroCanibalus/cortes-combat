package com.cortes.combat.client;

import com.cortes.combat.item.tooltip.ColimadorLensTooltip;
import com.cortes.combat.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import org.joml.Matrix4f;

/**
 * Dibuja la linea de la lente: el sprite de la lente de amatista (16x16, como en el inventario)
 * junto al texto de uso, alineado a la misma altura. (o_o)
 *
 * <p><b>El sprite es el item de verdad</b>, no una textura duplicada: si manana cambia el arte
 * de la lente, el tooltip cambia con el. El componente se registra en el bus del mod por la
 * fabrica de {@code TooltipComponent} del cliente. (^_^)</p>
 */
public final class ColimadorLensTooltipClient implements ClientTooltipComponent {

    private static final int ICON = 16;
    private static final int GAP = 3;
    private static final int TEXT_OFFSET = 4;

    private final Component text;

    public ColimadorLensTooltipClient(ColimadorLensTooltip tooltip) {
        this.text = Component.translatable("tooltip.cortescombat.colimador.lens",
                tooltip.lens(), tooltip.max()).withStyle(ChatFormatting.AQUA);
    }

    /** Registra la fabrica en el evento del bus del mod. (o_o) */
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(ColimadorLensTooltip.class, ColimadorLensTooltipClient::new);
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
        graphics.renderItem(new ItemStack(ModItems.LENTE_AMATISTA.get()), x, y);
    }

    @Override
    public void renderText(Font font, int x, int y, Matrix4f matrix,
                           MultiBufferSource.BufferSource bufferSource) {
        font.drawInBatch(text.getVisualOrderText(), (float) (x + ICON + GAP),
                (float) (y + TEXT_OFFSET), -1, true, matrix, bufferSource,
                Font.DisplayMode.NORMAL, 0, 15728880);
    }
}
