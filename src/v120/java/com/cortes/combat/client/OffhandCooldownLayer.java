package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.hands.Hands;
import com.cortes.combat.hands.Hands;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * The 1.20.1 twin of the small off hand bar.
 *
 * <p><b>El mismo widget y la misma cuenta que la pata de 1.21.1</b>, con la diferencia que
 * impone la version: aqui las capas del HUD son {@code IGuiOverlay} y el render recibe el
 * {@code partialTick} en vez de un {@code DeltaTracker}. El cuerpo es el mismo para que las dos
 * patas no puedan discrepar sobre lo que el jugador ve.</p>
 */
public class OffhandCooldownLayer implements IGuiOverlay {

    /** How long the small bar is, in pixels: a fourth of the main's, and the same shape. */
    private static final int LENGTH = 24;

    /** Two pixels, the same as the main's bar. */
    private static final int BAR_THICKNESS = 2;

    /** How many rows below the main's bar it sits. */
    private static final int DROP = 4;

    /**
     * The mark that says the off hand is not free.
     *
     * <p><b>La misma geometria que el widget, con un hueco en el medio.</b> El widget de la
     * offhand es una barra lateral; la marca de ocupada es la misma barra con el tercio central
     * faltando, que es la forma de "esta partida" y la de "esto no cuenta". El jugador ya sabe
     * leer esa barra, asi que la marca se lee sin instrucciones.</p>
     */
    private void drawOccupied(GuiGraphics graphics, float visibility) {
        int rgb = HudPalette.bracket();
        int centreX = HudAnchor.centreX(graphics);
        int y = HudAnchor.centreY(graphics) + DROP;
        int origin = HudAnchor.crosshairReach() + 1;
        int alpha = Math.round(visibility * 0.45F);
        if (alpha <= 0) {
            return;
        }
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < LENGTH; i++) {
                // **El hueco del medio**, que es lo que distingue la marca de la barra.
                if (i >= LENGTH / 3 && i < LENGTH / 3 + LENGTH / 3) {
                    continue;
                }
                int x = centreX + side * (origin + i);
                graphics.fill(x, y, x + 1, y + BAR_THICKNESS, (alpha << 24) | rgb);
            }
        }
    }
    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick,
                       int screenWidth, int screenHeight) {
        if (!ClientConfig.HUD_OFFHAND_BAR.get()) {
            return;
        }
        float visibility = HudIdle.visibility();
        if (visibility <= 0.0F) {
            return;
        }
        if (!ClientDebugFlags.hudVisible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        // **La misma puerta que pregunta el click:** sin un arma en la offhand no hay nada que
        // recargar, y el widget no aparece.
        WeaponProfile off = WeaponStats.of(player.getOffhandItem()).profile();
        if (!HandRules.offhandIsWeapon(off)) {
            // **Y el caso de las dos manos: la izquierda esta ocupada por el astil.** El widget
            // de la offhand no aparece (no hay segundo arma que recargar) y en su lugar se dibuja
            // la marca de ocupada, para que el jugador sepa que su izquierda no esta libre.
            if (Hands.offhandOccupied(player)) {
                drawOccupied(graphics, visibility);
            }
            return;
        }

        float ratio = Math.max(0.0F, Math.min(1.0F, ClientCombatState.offhandCooldownRatio()));
        int rgb = HudPalette.bracket();
        float emphasis = ConeGauge.reloadEmphasis(ratio);
        rgb = ConeGauge.highlight(rgb, emphasis);
        float presence = visibility * emphasis;

        int centreX = HudAnchor.centreX(graphics);
        int y = HudAnchor.centreY(graphics) + DROP;
        int filled = Math.round(LENGTH * ratio);
        if (filled <= 0) {
            return;
        }
        // **El mismo degradado que la barra de la main**, porque el relleno crece hacia afuera
        // en las dos: lo tenue es lo que ya esta lleno y lo brillante es el frente que avanza.
        int origin = HudAnchor.crosshairReach() + 1;
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < LENGTH; i++) {
                int shape = ConeGauge.barAlpha(i, LENGTH, filled);
                if (shape <= 0) {
                    continue;
                }
                int alpha = Math.round(shape * presence);
                if (alpha <= 0) {
                    continue;
                }
                int x = centreX + side * (origin + i);
                graphics.fill(x, y, x + 1, y + BAR_THICKNESS, (alpha << 24) | rgb);
            }
        }
    }
}
