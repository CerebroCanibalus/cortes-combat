package com.cortes.combat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import com.mojang.realmsclient.RealmsMainScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Los creditos de la broma: el mensaje final ridiculo en el medio (centrado y partido) y todos
 * los puestos a nombre de "Mateo O Algo". Al cerrarlos, el jugador sale del mundo. (o_o)
 */
public class CreditsScreen extends Screen {

    private static final int LINE_HEIGHT = 10;

    public CreditsScreen() {
        super(Component.translatable("screen.cortescombat.furfun.credits.title"));
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.cortescombat.furfun.credits.close"),
                        button -> this.onClose())
                .bounds(this.width / 2 - 70, this.height - 30, 140, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xD14EE6);
        int y = 26;
        // **El mensaje final va en el medio y centrado**, igual que los creditos. (o_o)
        List<FormattedCharSequence> messageLines = this.font.split(
                Component.translatable("msg.cortescombat.helluva_bunny.final"), this.width - 40);
        for (FormattedCharSequence line : messageLines) {
            graphics.drawString(this.font, line, (this.width - this.font.width(line)) / 2,
                    y, 0xFFE9A8, false);
            y += LINE_HEIGHT;
        }
        y += 6;
        String[] lines = Component.translatable("screen.cortescombat.furfun.credits.lines")
                .getString().split("\n");
        for (String line : lines) {
            graphics.drawCenteredString(this.font, line, this.width / 2, y, 0xFFFFFF);
            y += LINE_HEIGHT;
        }
    }

    @Override
    public void onClose() {
        // Terminaste los creditos: afuera del mundo. Copia el "Salir al titulo" de PauseScreen. (o_o)
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        boolean local = minecraft.isLocalServer();
        ServerData serverData = minecraft.getCurrentServer();
        minecraft.level.disconnect();
        if (local) {
            minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        } else {
            minecraft.disconnect();
        }
        TitleScreen title = new TitleScreen();
        if (local) {
            minecraft.setScreen(title);
        } else if (serverData != null && serverData.isRealm()) {
            minecraft.setScreen(new RealmsMainScreen(title));
        } else {
            minecraft.setScreen(new JoinMultiplayerScreen(title));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
