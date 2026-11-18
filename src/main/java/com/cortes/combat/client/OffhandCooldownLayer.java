package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;

/**
 * The small bar under the crosshair: the off hand's weapon getting ready.
 *
 * <p><b>La segunda barra del duelo.</b> La de la main esta alrededor de la mira (los corchetes)
 * y la de la offhand va **debajo**, chica: el jugador necesita saber si su segundo arma esta
 * lista sin que el widget le tape la mira.</p>
 *
 * <p><b>El numero es del SERVER.</b> El cooldown de la offhand lo manda el server en su propio
 * mensaje ({@code OffhandStatePayload}) y esta capa lo dibuja: una barra que el cliente
 * predice sola puede mentir por un par de ticks con lag, y el jugador ve que el arma esta
 * lista y el click no sale.</p>
 *
 * <p><b>Y solo aparece si hay un arma ahi.</b> La misma puerta que pregunta el click y el
 * tooltip: un widget que dice "que va a hacer tu boton" para un item que no tiene boton esta
 * inventando un numero.</p>
 */
public class OffhandCooldownLayer implements LayeredDraw.Layer {

    /**
     * How wide the small bar is, in pixels.
     *
     * <p><b>Chica a proposito.</b> La barra de la main mide lo que el boton principal va a
     * alcanzar; esta mide lo que el segundo arma tiene para recargar. Son dos preguntas
     * distintas y no pueden ocupar el mismo lugar.</p>
     */
    private static final int BAR_WIDTH = 24;

    /** Two pixels, the same as the main's bar: one breaks up at GUI scale one. */
    private static final int BAR_THICKNESS = 2;

    /** How far below the crosshair it sits. */
    private static final int GAP = 7;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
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
        // **La misma puerta que pregunta el click.** Sin un arma en la offhand no hay nada que
        // recargar, y el widget no aparece.
        WeaponProfile off = WeaponStats.of(player.getOffhandItem()).profile();
        if (!HandRules.offhandIsWeapon(off)) {
            return;
        }

        float ratio = Math.max(0.0F, Math.min(1.0F, ClientCombatState.offhandCooldownRatio()));
        int rgb = HudPalette.bracket();
        // **El mismo emphasis que la barra de la main:** mientras se recarga, el widget sube de
        // presencia. Es la unica respuesta a "puedo tirar con la otra mano o no".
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
