package com.cortes.combat.client;

import com.cortes.combat.furfun.HeroClass;
import com.cortes.combat.net.ChooseClassPayload;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * La pantalla para elegir clase: Chud, Bogus, Pingus o Tripalopus. (o_o)
 *
 * <p>Aparece al entrar a un mundo sin clase (mundo nuevo o mundo viejo tras instalar el mod) y no
 * se puede cerrar con ESC: hay que elegir. Debajo de los botones se lee la descripcion de la clase
 * que tiene el mouse encima. (^o^)</p>
 */
public class HeroClassScreen extends Screen {

    private final List<Button> buttons = new ArrayList<>();
    private final List<HeroClass> buttonHeroes = new ArrayList<>();

    public HeroClassScreen() {
        super(Component.translatable("screen.cortescombat.hero.title"));
    }

    @Override
    protected void init() {
        HeroClass[] heroes = HeroClass.values();
        int buttonWidth = Math.min(220, this.width - 40);
        int buttonHeight = 22;
        int gap = 6;
        int totalHeight = heroes.length * (buttonHeight + gap) - gap;
        int x = this.width / 2 - buttonWidth / 2;
        int y = this.height / 2 - totalHeight / 2;
        for (int i = 0; i < heroes.length; i++) {
            final HeroClass hero = heroes[i];
            Button button = Button.builder(Component.translatable(hero.nameKey()),
                            b -> this.choose(hero))
                    .bounds(x, y + i * (buttonHeight + gap), buttonWidth, buttonHeight)
                    .build();
            this.buttons.add(button);
            this.buttonHeroes.add(hero);
            addRenderableWidget(button);
        }
    }

    private void choose(HeroClass hero) {
        CombatPackets.sendToServer(new ChooseClassPayload(hero.id()));
        this.onClose();
    }

    /** La clase bajo el mouse, para enseñar su descripcion. (o_o) */
    private HeroClass hovered(int mouseX, int mouseY) {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).isMouseOver(mouseX, mouseY)) {
                return buttonHeroes.get(i);
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2,
                this.height / 2 - 90, 0xFFFF55AA);
        HeroClass hovered = hovered(mouseX, mouseY);
        Component line = hovered == null
                ? Component.translatable("screen.cortescombat.hero.hint")
                : Component.translatable(hovered.descKey());
        int lineWidth = Math.min(340, this.width - 40);
        graphics.drawWordWrap(this.font, line, this.width / 2 - lineWidth / 2,
                this.height / 2 + 90, lineWidth, hovered == null ? 0xFFAAAAAA : 0xFFFFE08A);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
