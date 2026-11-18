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

    /** How wide the small bar is, in pixels. */
    private static final int BAR_WIDTH = 24;

    /** Two pixels, the same as the main's bar. */
    private static final int BAR_THICKNESS = 2;

    /** How far below the crosshair it sits. */
    private static final int GAP = 7;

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
        int y = HudAnchor.centreY(graphics) + HudAnchor.crosshairHalf() + GAP;
        int filled = Math.round(BAR_WIDTH * ratio);
        int x0 = centreX - BAR_WIDTH / 2;
        for (int i = 0; i < BAR_WIDTH; i++) {
            int shape = ConeGauge.barAlpha(i, BAR_WIDTH, filled);
            if (shape <= 0) {
                continue;
            }
            int alpha = Math.round(shape * presence);
            if (alpha <= 0) {
                continue;
            }
            graphics.fill(x0 + i, y, x0 + i + 1, y + BAR_THICKNESS, (alpha << 24) | rgb);
        }
    }
}
