package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;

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
