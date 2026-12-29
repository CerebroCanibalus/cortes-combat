package com.cortes.combat.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Los creditos de la broma: todos los puestos son de "Mateo O Algo". (o_o)
 *
 * <p>La lista vive en una sola clave de idioma separada por {@code \n}: asi los dos idiomas
 * (y los ocho locales es_*) salen del mismo generador sin una clave por renglon. (^o^)</p>
 */
public class CreditsScreen extends Screen {

    private static final int LINE_HEIGHT = 12;

    public CreditsScreen() {
        super(Component.translatable("screen.cortescombat.furfun.credits.title"));
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.cortescombat.furfun.credits.close"),
                        button -> this.onClose())
                .bounds(this.width / 2 - 60, this.height - 34, 120, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xD14EE6);
        String[] lines = Component.translatable("screen.cortescombat.furfun.credits.lines")
                .getString().split("\n");
        int y = 38;
        for (String line : lines) {
            graphics.drawCenteredString(this.font, line, this.width / 2, y, 0xFFFFFF);
            y += LINE_HEIGHT;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
