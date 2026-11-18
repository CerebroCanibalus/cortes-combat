package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.hands.Hands;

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
     * How long the small bar is, in pixels.
     *
     * <p><b>Una cuarta parte de la principal, y con la misma forma.</b> La barra de la main
     * mide la mitad de la pantalla (el cono es ancho a proposito); esta es un rayito que dice
     * lo mismo con menos ruido: la segunda arma esta lista.</p>
     */
    private static final int LENGTH = 24;

    /** Two pixels, the same as the main's bar: one breaks up at GUI scale one. */
    private static final int BAR_THICKNESS = 2;

    /**
     * How many rows below the main's bar it sits.
     *
     * <p><b>Cuatro, y no pegada a la principal.</b> La principal esta a la altura de la mira
     * ({@code centreY - 1}) y ocupa las filas de al lado; esta va dos filas mas abajo, con
     * una de aire, para que se lean como dos widgets y no como uno con dos rayas.</p>
     */
    private static final int DROP = 4;

    /**
     * The mark that says the off hand is not free.
     *
     * <p><b>La misma geometria que el widget, con un hueco en el medio.</b> El widget de la
     * offhand es una barra lateral; la marca de ocupada es la misma barra con el tercio central
     * faltando, que es la forma de "esta partida" y la de "esto no cuenta". El jugador ya sabe
     * leer esa barra, asi que la marca se lee sin instrucciones.</p>
     *
     * <p><b>Y es la misma barra de la main, no una nueva.</b> El widget de la izquierda esta
     * en el mismo lugar que el de la derecha, cuatro filas mas abajo de las principales, y en
     * el mismo color: son la misma voz.</p>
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
        // **El mismo emphasis que la barra de la main:** mientras se recarga, el widget sube de
        // presencia. Es la unica respuesta a "puedo tirar con la otra mano o no".
        float emphasis = ConeGauge.reloadEmphasis(ratio);
        rgb = ConeGauge.highlight(rgb, emphasis);
        float presence = visibility * emphasis;

        int centreX = HudAnchor.centreX(graphics);
        int y = HudAnchor.centreY(graphics) + DROP;
        int filled = Math.round(LENGTH * ratio);
        if (filled <= 0) {
            return;
        }
        // **El mismo degradado que la barra de la main, y por eso el relleno crece hacia
        // afuera.** El degradado de {@link ConeGauge#barAlpha} arranca en cero del lado de la
        // mira: en la barra de la main lo tenue es lo que ya esta lleno y lo brillante es el
        // frente que avanza. Una barrita lateral es lo mismo, y por eso puede usar el mismo
        // degradado -- una barra horizontal con el relleno creciendo a la derecha llenaba
        // primero el extremo invisible y era invisible a media carga.
        //
        // <p>Arranca en el mismo lugar que la principal (justo afuera de la mira) y crece
        // hacia el mismo lado: el ojo las lee como la misma cosa, una mas corta.</p>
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
