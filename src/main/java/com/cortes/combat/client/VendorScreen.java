package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorLines;
import com.cortes.combat.furfun.VendorNpc;
import com.cortes.combat.furfun.VendorOffers;
import com.cortes.combat.net.VendorBuyPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * La tienda del vendedor robot: a la izquierda el close up de su cara (la camara de vidrio con el
 * logo de Qwen flotando, girando y mirando al mouse) con su frase; a la derecha las ofertas por
 * RAM en dos columnas. (o_o)
 */
public class VendorScreen extends Screen {

    private static final int COLORS_PANEL = 0xF0151B2A;
    private static final int COLORS_FRAME = 0xFF4B6BFF;
    private static final int COLORS_FRAME_SOFT = 0xFF27346A;
    private static final int COLORS_BG = 0xFF0C1020;
    private static final int COLORS_TITLE = 0xFF7DB3FF;
    private static final int COLORS_TEXT = 0xFFE6F1FF;
    private static final int COLORS_PRICE = 0xFFFFD36B;
    private static final int COLORS_PRICE_BAD = 0xFFFF6B6B;

    /** Las ofertas visibles como filas dibujadas a mano. (o_o) */
    private record Slot(int x, int y, int w, int h, int index, VendorOffers.Offer offer) {
    }

    private final List<Slot> slots = new ArrayList<>();
    private VendorNpc portrait;
    private String lineKey = VendorLines.key(0);
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int portraitX;
    private int portraitY;
    private int portraitW;
    private int portraitH;

    public VendorScreen() {
        super(Component.translatable("screen.cortescombat.vendor.title"));
    }

    @Override
    protected void init() {
        this.slots.clear();
        Minecraft minecraft = Minecraft.getInstance();
        if (this.portrait == null && minecraft.level != null) {
            this.portrait = new VendorNpc(ModEntities.VENDOR_IA.get(), minecraft.level);
            this.lineKey = VendorLines.key(VendorLines.pick(RandomSource.create()));
        }
        this.panelW = Math.min(470, this.width - 16);
        this.panelH = Math.min(250, this.height - 16);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        this.portraitW = Math.max(84, Math.min(122, this.panelW / 4));
        this.portraitX = this.panelX + 10;
        this.portraitY = this.panelY + 26;
        this.portraitH = Math.min(118, this.panelH - 106);

        // **Ofertas en dos columnas a la derecha del retrato**, cada fila con icono, nombre y precio. (o_o)
        int offersX = this.portraitX + this.portraitW + 12;
        int offersW = this.panelX + this.panelW - 10 - offersX;
        int columns = 2;
        int gap = 4;
        int rowH = 24;
        int colW = (offersW - gap) / columns;
        var offers = VendorOffers.ALL;
        int startY = this.panelY + 28;
        for (int i = 0; i < offers.size(); i++) {
            int col = i % columns;
            int row = i / columns;
            this.slots.add(new Slot(offersX + col * (colW + gap), startY + row * (rowH + 2),
                    colW, rowH, i, offers.get(i)));
        }
    }

    private int ramCount() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return 0;
        }
        int total = 0;
        var inventory = this.minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.RAM.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Fondo oscuro y panel con doble borde. (o_o)
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.fill(this.panelX, this.panelY, this.panelX + this.panelW,
                this.panelY + this.panelH, COLORS_PANEL);
        graphics.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + 1, COLORS_FRAME);
        graphics.fill(this.panelX, this.panelY + this.panelH - 1, this.panelX + this.panelW,
                this.panelY + this.panelH, COLORS_FRAME);
        graphics.fill(this.panelX, this.panelY, this.panelX + 1, this.panelY + this.panelH, COLORS_FRAME);
        graphics.fill(this.panelX + this.panelW - 1, this.panelY, this.panelX + this.panelW,
                this.panelY + this.panelH, COLORS_FRAME);

        int titleX = this.panelX + (this.portraitW + 12) / 2 + 4;
        graphics.drawCenteredString(this.font, this.title, titleX, this.panelY + 8, COLORS_TITLE);
        String ram = Component.translatable("screen.cortescombat.vendor.ram", ramCount()).getString();
        graphics.drawString(this.font, ram, this.panelX + this.panelW - 8 - this.font.width(ram),
                this.panelY + 8, 0xFFB8F0FF, false);

        // **El close up de la cara**: camara de vidrio y logo, mirando al mouse. (o_o)
        int px1 = this.portraitX;
        int py1 = this.portraitY;
        int px2 = this.portraitX + this.portraitW;
        int py2 = this.portraitY + this.portraitH;
        graphics.fill(px1 - 2, py1 - 2, px2 + 2, py2 + 2, COLORS_FRAME_SOFT);
        graphics.fill(px1, py1, px2, py2, COLORS_BG);
        renderPortrait(graphics, px1 + 1, py1 + 1, px2 - 1, py2 - 1, mouseX, mouseY);

        // Burbuja de dialogo debajo del retrato. (o_o)
        int dx1 = this.portraitX;
        int dy1 = py2 + 6;
        int dx2 = this.portraitX + this.portraitW;
        int dy2 = this.panelY + this.panelH - 10;
        graphics.fill(dx1, dy1, dx2, dy2, 0xFF0A0E1A);
        graphics.fill(dx1, dy1, dx2, dy1 + 1, COLORS_FRAME_SOFT);
        graphics.fill(dx1, dy2 - 1, dx2, dy2, COLORS_FRAME_SOFT);
        graphics.drawString(this.font, Component.translatable("screen.cortescombat.vendor.says"),
                dx1 + 5, dy1 + 4, COLORS_TITLE, false);
        List<FormattedCharSequence> lines = this.font.split(Component.translatable(this.lineKey),
                this.portraitW - 10);
        int lineY = dy1 + 16;
        for (FormattedCharSequence line : lines) {
            if (lineY > dy2 - 10) {
                break;
            }
            graphics.drawString(this.font, line, dx1 + 5, lineY, COLORS_TEXT, false);
            lineY += 10;
        }

        // **Las ofertas**: filas con icono, nombre recortado y precio en RAM. (o_o)
        int ramOwned = ramCount();
        for (Slot slot : this.slots) {
            boolean hover = mouseX >= slot.x() && mouseX < slot.x() + slot.w()
                    && mouseY >= slot.y() && mouseY < slot.y() + slot.h();
            boolean affordable = ramOwned >= slot.offer().price();
            int bg = hover ? (affordable ? 0xFF25365C : 0xFF2A1A1F) : 0xFF111828;
            graphics.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), bg);
            int border = hover ? COLORS_FRAME : COLORS_FRAME_SOFT;
            graphics.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + 1, border);
            graphics.fill(slot.x(), slot.y() + slot.h() - 1, slot.x() + slot.w(), slot.y() + slot.h(), border);
            graphics.fill(slot.x(), slot.y(), slot.x() + 1, slot.y() + slot.h(), border);
            graphics.fill(slot.x() + slot.w() - 1, slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), border);
            ItemStack stack = stackFor(slot.offer());
            graphics.renderItem(stack, slot.x() + 3, slot.y() + 4);
            String name = stack.getHoverName().getString();
            String shortName = this.font.plainSubstrByWidth(name, slot.w() - 26);
            if (shortName.length() < name.length()) {
                shortName = this.font.plainSubstrByWidth(name, slot.w() - 32) + "...";
            }
            int textColor = affordable ? COLORS_TEXT : 0xFF8A8FA3;
            graphics.drawString(this.font, shortName, slot.x() + 22, slot.y() + 3, textColor, false);
            String price = (slot.offer().count() > 1 ? "x" + slot.offer().count() + " - " : "")
                    + slot.offer().price() + " RAM";
            graphics.drawString(this.font, price, slot.x() + 22, slot.y() + 13,
                    affordable ? COLORS_PRICE : COLORS_PRICE_BAD, false);
        }
    }

    /**
     * Sin el fondo de vanilla: {@code Screen#renderBackground} aplica el desenfoque del menu sobre
     * todo el buffer, y como el panel se dibuja antes borroneaba la tienda entera. (o_o)
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    private void renderPortrait(GuiGraphics graphics, int x1, int y1, int x2, int y2,
                                int mouseX, int mouseY) {
        if (this.portrait == null) {
            return;
        }
        float cx = (x1 + x2) / 2.0F;
        float cy = (y1 + y2) / 2.0F;
        float lookX = Mth.clamp((cx - mouseX) / 50.0F, -1.4F, 1.4F);
        float lookY = Mth.clamp((cy - mouseY) / 50.0F, -1.0F, 1.0F);
        // La entidad sintetica no se tickea: el reloj de animacion se lo damos nosotros. (o_o)
        this.portrait.tickCount = (int) (Util.getMillis() / 50L);
        this.portrait.yBodyRotO = 180.0F;
        this.portrait.yBodyRot = 180.0F;
        this.portrait.setYRot(180.0F);
        this.portrait.yHeadRotO = 180.0F + lookX * 26.0F;
        this.portrait.yHeadRot = 180.0F + lookX * 26.0F;
        this.portrait.xRotO = -lookY * 16.0F;
        this.portrait.setXRot(-lookY * 16.0F);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        graphics.enableScissor(x1, y1, x2, y2);
        // **Encuadre en la camara de vidrio**: el centro del vidrio cae a y = 1.0635 bloques
        // (1.501 menos 7/16); con escala 118 px/bloque el vidrio llena el panel. (o_o)
        float scale = Math.max(78.0F, (y2 - y1) * 1.0F);
        InventoryScreen.renderEntityInInventory(graphics, cx, cy, scale,
                new Vector3f(0.0F, 1.0635F, 0.0F),
                new Quaternionf().rotateZ((float) Math.PI), null, this.portrait);
        graphics.disableScissor();
        pose.popPose();
    }

    private static ItemStack stackFor(VendorOffers.Offer offer) {
        ResourceLocation id = ResourceLocation.tryParse(offer.itemId());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return new ItemStack(item, Math.max(1, offer.count()));
    }

    private void buy(int index) {
        CombatPackets.sendToServer(new VendorBuyPayload(index));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Slot slot : this.slots) {
            if (mouseX >= slot.x() && mouseX < slot.x() + slot.w()
                    && mouseY >= slot.y() && mouseY < slot.y() + slot.h()) {
                if (ramCount() >= slot.offer().price()) {
                    buy(slot.index());
                }
                return true;
            }
        }
        if (mouseX >= this.portraitX && mouseX < this.portraitX + this.portraitW
                && mouseY >= this.portraitY && mouseY < this.portraitY + this.portraitH) {
            // Click en la cara: otra frase de QwenAI. (o_o)
            this.lineKey = VendorLines.key(VendorLines.pick(RandomSource.create()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
