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

    /**
     * How far below the centre of the crosshair it sits.
     *
     * <p><b>Cinco, y no "lo que ocupa la mira".</b> La barra de carga vive en
     * {@code centreY + crosshairReach() + 9} y llega hasta las 31 filas: una barrita a 14
     * queda pegada a su zocalo y las dos se leen como un widget.</p>
     */
    private static final int OFFSET = 5;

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
        int y = HudAnchor.centreY(graphics) + OFFSET;
        int filled = Math.round(BAR_WIDTH * ratio);
        if (filled <= 0) {
            return;
        }
        // **Un alpha constante, y no el degradado de ConeGauge#barAlpha.** Ese degradado
        // arranca en cero del lado de la mira: la barra de la main es larga y termina en
        // corchetes, asi que lo tenue es lo que ya esta lleno. Una barrita de 24 pixeles con
        // ese degradado es invisible a media carga.
        int alpha = Math.round(ConeGauge.peakBarAlpha() * presence);
        if (alpha <= 0) {
            return;
        }
        int x0 = centreX - BAR_WIDTH / 2;
        graphics.fill(x0, y, x0 + filled, y + BAR_THICKNESS, (alpha << 24) | rgb);
    }
}
