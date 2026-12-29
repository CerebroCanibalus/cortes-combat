package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorLines;
import com.cortes.combat.furfun.VendorNpc;
import com.cortes.combat.furfun.VendorOffers;
import com.cortes.combat.furfun.VendorStacks;
import com.cortes.combat.net.VendorBuyPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * La tienda del vendedor robot: a la izquierda el close up de su cara (la camara de vidrio con el
 * logo de Qwen flotando, girando y mirando al mouse) con su frase; a la derecha las ofertas por
 * RAM en dos columnas y con paginas. (o_o)
 */
public class VendorScreen extends Screen {

    private static final int PER_PAGE = 16;
    private static final int COLUMNS = 2;
    private static final int ROWS = 8;

    private static final int COLORS_PANEL = 0xF0151B2A;
    private static final int COLORS_FRAME = 0xFF4B6BFF;
    private static final int COLORS_FRAME_SOFT = 0xFF27346A;
    private static final int COLORS_BG = 0xFF0C1020;
    private static final int COLORS_TITLE = 0xFF7DB3FF;
    private static final int COLORS_TEXT = 0xFFE6F1FF;
    private static final int COLORS_PRICE = 0xFFFFD36B;
    private static final int COLORS_PRICE_BAD = 0xFFFF6B6B;

    /** Las ofertas visibles como filas dibujadas a mano. (o_o) */
    private record Slot(int x, int y, int w, int h, int index, VendorOffers.Offer offer,
                        ItemStack stack) {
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
    private int page = 0;
    private int pageCount = 1;
    private int offersX;
    private int offersW;
    private int controlsY;
    private int controlsH;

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
        this.panelW = Math.min(480, this.width - 16);
        this.panelH = Math.min(260, this.height - 16);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        this.portraitW = Math.max(84, Math.min(122, this.panelW / 4));
        this.portraitX = this.panelX + 10;
        this.portraitY = this.panelY + 26;
        this.portraitH = Math.min(118, this.panelH - 106);
        this.offersX = this.portraitX + this.portraitW + 12;
        this.offersW = this.panelX + this.panelW - 10 - this.offersX;
        this.controlsH = 16;
        this.pageCount = VendorOffers.pageCount();
        this.page = Math.min(this.page, this.pageCount - 1);
        this.buildSlots();
    }

    /** Arma las filas de la pagina actual: dos columnas de hasta ocho. (o_o) */
    private void buildSlots() {
        this.slots.clear();
        int gap = 4;
        int colW = (this.offersW - gap) / COLUMNS;
        int startY = this.panelY + 28;
        int bottom = this.panelY + this.panelH - 10;
        this.controlsY = bottom - this.controlsH;
        int availH = Math.max(80, this.controlsY - 4 - startY);
        int rowStep = Math.max(18, availH / ROWS);
        int rowH = rowStep - 2;
        int startIndex = this.page * PER_PAGE;
        var offers = VendorOffers.ALL;
        var registries = this.minecraft == null ? null : this.minecraft.level.registryAccess();
        for (int i = startIndex; i < Math.min(offers.size(), startIndex + PER_PAGE); i++) {
            int local = i - startIndex;
            int col = local % COLUMNS;
            int row = local / COLUMNS;
            VendorOffers.Offer offer = offers.get(i);
            ItemStack stack = registries == null ? ItemStack.EMPTY
                    : VendorStacks.stackFor(offer, registries);
            this.slots.add(new Slot(this.offersX + col * (colW + gap), startY + row * rowStep,
                    colW, rowH, i, offer, stack));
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

    private boolean hasAlibabaHat() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return false;
        }
        var inventory = this.minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(ModItems.SOMBRERO_ALIBABA.get())) {
                return true;
            }
        }
        return false;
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
        int ramOwned = ramCount();
        String ram = Component.translatable("screen.cortescombat.vendor.ram", ramOwned).getString();
        graphics.drawString(this.font, ram, this.panelX + this.panelW - 8 - this.font.width(ram),
                this.panelY + 8, 0xFFB8F0FF, false);
        boolean hasHat = hasAlibabaHat();
        if (hasHat) {
            String discount = Component.translatable("screen.cortescombat.vendor.discount").getString();
            graphics.drawString(this.font, discount,
                    this.panelX + this.panelW - 8 - this.font.width(discount),
                    this.panelY + 18, COLORS_PRICE, false);
        }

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
        for (Slot slot : this.slots) {
            boolean hover = mouseX >= slot.x() && mouseX < slot.x() + slot.w()
                    && mouseY >= slot.y() && mouseY < slot.y() + slot.h();
            int price = VendorOffers.priceFor(slot.offer(), hasHat);
            boolean affordable = ramOwned >= price;
            int bg = hover ? (affordable ? 0xFF25365C : 0xFF2A1A1F) : 0xFF111828;
            graphics.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), bg);
            int border = hover ? COLORS_FRAME : COLORS_FRAME_SOFT;
            graphics.fill(slot.x(), slot.y(), slot.x() + slot.w(), slot.y() + 1, border);
            graphics.fill(slot.x(), slot.y() + slot.h() - 1, slot.x() + slot.w(), slot.y() + slot.h(), border);
            graphics.fill(slot.x(), slot.y(), slot.x() + 1, slot.y() + slot.h(), border);
            graphics.fill(slot.x() + slot.w() - 1, slot.y(), slot.x() + slot.w(), slot.y() + slot.h(), border);
            ItemStack stack = slot.stack();
            graphics.renderItem(stack, slot.x() + 3, slot.y() + 1);
            String name = stack.getHoverName().getString();
            if (!slot.offer().enchantments().isEmpty()) {
                name = name + " *";
            }
            String shortName = this.font.plainSubstrByWidth(name, slot.w() - 26);
            if (shortName.length() < name.length()) {
                shortName = this.font.plainSubstrByWidth(name, slot.w() - 32) + "...";
            }
            int textColor = affordable ? COLORS_TEXT : 0xFF8A8FA3;
            graphics.drawString(this.font, shortName, slot.x() + 22, slot.y() + 2, textColor, false);
            String priceText = (slot.offer().count() > 1 ? "x" + slot.offer().count() + " - " : "")
                    + price + " RAM";
            graphics.drawString(this.font, priceText, slot.x() + 22, slot.y() + 11,
                    affordable ? COLORS_PRICE : COLORS_PRICE_BAD, false);
        }

        // **Paginas**: flechas a los costados y "1 / N" al medio. (o_o)
        if (this.pageCount > 1) {
            int btn = 16;
            int prevX = this.offersX;
            int nextX = this.offersX + this.offersW - btn;
            boolean prevHover = mouseX >= prevX && mouseX < prevX + btn
                    && mouseY >= this.controlsY && mouseY < this.controlsY + this.controlsH;
            boolean nextHover = mouseX >= nextX && mouseX < nextX + btn
                    && mouseY >= this.controlsY && mouseY < this.controlsY + this.controlsH;
            drawPageButton(graphics, prevX, this.controlsY, btn, this.controlsH, "<",
                    prevHover, this.page > 0);
            drawPageButton(graphics, nextX, this.controlsY, btn, this.controlsH, ">",
                    nextHover, this.page < this.pageCount - 1);
            String pageText = (this.page + 1) + " / " + this.pageCount;
            graphics.drawCenteredString(this.font, pageText,
                    this.offersX + this.offersW / 2, this.controlsY + 4, COLORS_TEXT);
        }
    }

    private void drawPageButton(GuiGraphics graphics, int x, int y, int w, int h, String label,
                                boolean hover, boolean enabled) {
        int bg = hover && enabled ? 0xFF25365C : 0xFF111828;
        graphics.fill(x, y, x + w, y + h, bg);
        int border = enabled ? COLORS_FRAME : COLORS_FRAME_SOFT;
        graphics.fill(x, y, x + w, y + 1, border);
        graphics.fill(x, y + h - 1, x + w, y + h, border);
        graphics.fill(x, y, x + 1, y + h, border);
        graphics.fill(x + w - 1, y, x + w, y + h, border);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + 4,
                enabled ? COLORS_TEXT : 0xFF8A8FA3);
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

    private void buy(int index) {
        CombatPackets.sendToServer(new VendorBuyPayload(index));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean hasHat = hasAlibabaHat();
        for (Slot slot : this.slots) {
            if (mouseX >= slot.x() && mouseX < slot.x() + slot.w()
                    && mouseY >= slot.y() && mouseY < slot.y() + slot.h()) {
                if (ramCount() >= VendorOffers.priceFor(slot.offer(), hasHat)) {
                    buy(slot.index());
                }
                return true;
            }
        }
        if (this.pageCount > 1 && mouseY >= this.controlsY
                && mouseY < this.controlsY + this.controlsH) {
            int btn = 16;
            int prevX = this.offersX;
            int nextX = this.offersX + this.offersW - btn;
            if (mouseX >= prevX && mouseX < prevX + btn) {
                if (this.page > 0) {
                    this.page--;
                    this.buildSlots();
                }
                return true;
            }
            if (mouseX >= nextX && mouseX < nextX + btn) {
                if (this.page < this.pageCount - 1) {
                    this.page++;
                    this.buildSlots();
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

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.pageCount > 1 && scrollY != 0.0D) {
            int next = Mth.clamp(this.page + (scrollY < 0.0D ? 1 : -1), 0, this.pageCount - 1);
            if (next != this.page) {
                this.page = next;
                this.buildSlots();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Sin el fondo de vanilla: {@code Screen#renderBackground} aplica el desenfoque del menu sobre
     * todo el buffer, y como el panel se dibuja antes borroneaba la tienda entera. (o_o)
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
