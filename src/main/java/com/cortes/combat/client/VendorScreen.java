package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorOffers;
import com.cortes.combat.net.VendorBuyPayload;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * La tienda del vendedor IA: ofrece por RAM las armas de mas tier, armaduras y el balsamo. (o_o)
 */
public class VendorScreen extends Screen {

    private static final int COLUMNS = 2;

    public VendorScreen() {
        super(Component.translatable("screen.cortescombat.vendor.title"));
    }

    @Override
    protected void init() {
        var offers = VendorOffers.ALL;
        int buttonWidth = Math.min(188, (this.width - 40) / COLUMNS - 4);
        int buttonHeight = 20;
        int gap = 4;
        int rows = (offers.size() + COLUMNS - 1) / COLUMNS;
        int totalHeight = rows * (buttonHeight + gap) - gap;
        int startX = this.width / 2 - (COLUMNS * (buttonWidth + gap) - gap) / 2;
        int startY = Math.max(30, this.height / 2 - totalHeight / 2);
        for (int i = 0; i < offers.size(); i++) {
            final int index = i;
            int col = i % COLUMNS;
            int row = i / COLUMNS;
            addRenderableWidget(Button.builder(label(offers.get(i)), b -> this.buy(index))
                    .bounds(startX + col * (buttonWidth + gap),
                            startY + row * (buttonHeight + gap), buttonWidth, buttonHeight)
                    .build());
        }
    }

    private static Component label(VendorOffers.Offer offer) {
        ResourceLocation id = ResourceLocation.tryParse(offer.itemId());
        Component name;
        if (id == null) {
            name = Component.literal(offer.itemId());
        } else {
            Item item = BuiltInRegistries.ITEM.get(id);
            name = new ItemStack(item).getHoverName();
        }
        String suffix = (offer.count() > 1 ? " x" + offer.count() : "") + " - " + offer.price() + " RAM";
        return name.copy().append(suffix);
    }

    private void buy(int index) {
        CombatPackets.sendToServer(new VendorBuyPayload(index));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFF55AA);
    }
}
