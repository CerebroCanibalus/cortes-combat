package com.cortes.combat.client;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.config.ClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;

/**
 * The crosshair and the charge bar, stacked.
 *
 * <p>Replaces the vanilla layer rather than drawing over it. Vanilla's crosshair also draws the
 * attack cooldown as a shrinking cross around itself, and this mod has its own cooldown readout
 * on the brackets; leaving both would put two cooldowns on screen disagreeing with each other.</p>
 *
 * <p><b>The charge lives under the crosshair, not in it.</b> The old version grew four bars out of
 * the cross, which put a second indicator inside the one thing the player aims with: the exact
 * centre of the screen got busier the more important it was. Below it, with real clearance, the
 * cross stays clean and the charge is still in the eye's natural sweep.</p>
 *
 * <p>The gap is not a magic number, it is the crosshair's own half-height plus a margin, so the
 * two never touch no matter how far the crosshair grows. That coupling is the point: a constant
 * gap looks fine at 1x and collides the moment a hit makes the crosshair jump.</p>
 */
public class CombatCrosshairLayer implements LayeredDraw.Layer {

    /** El blanco del aro de recarga: tenue, para que no tape la mira. (o_o) */
    private static final int RING_COLOR = 0x66FFFFFF;

    /** El aire entre el borde del aro y lo que llega la mira, en pixeles. */
    private static final int RING_GAP = 3;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        if (!ClientConfig.HUD_CROSSHAIR.get()) {
            // **Con el toggle apagado no pintamos nada, y la vanilla vuelve sola.** El registro
            // envuelve la capa de vanilla (`wrapLayer`) y decide ahi: encendido -> la nuestra,
            // apagado -> la de vanilla. Este `return` es la mitad del medio, para que el estado
            // "la config se apago a mitad de frame" no pinte las dos. (￣ε￣＠)
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ClientDebugFlags.hudVisible()) {
            return;
        }
        // **Apuntar con un arma a distancia apaga la mira entera.** El preview dice donde va el
        // tiro, y dos marcadores del mismo tiro ensucian el centro de la camara. (o_o)
        if (RangedAim.hidesCrosshair()) {
            return;
        }

        int centreX = HudAnchor.centreX(graphics);
        int centreY = HudAnchor.centreY(graphics);

        // **La visibilidad es un alpha, no un booleano.** El ocultamiento por inactividad se
        // desvanece en vez de desaparecer de golpe (el fade pedido), asi que lo que se dibuja
        // es "cuanto presente esta la mira ahora", y el mismo numero multiplica el alpha.
        float crosshairVisibility = HudIdle.crosshairVisibility();
        // **La mira tiene su propio reloj, y el toggle manda.** Con el reactive apagado se
        // multiplica por uno y queda como siempre; con el encendido, el alpha de los dos
        // relojes se multiplica, así que el mas restrictivo gana y no hay dos miras. (^o^)
        if (ClientConfig.HUD_REACTIVE_CROSSHAIR.get()) {
            crosshairVisibility *= CrosshairPresence.visibility();
        }
        if (crosshairVisibility > 0.0F) {
            float growth = CrosshairFeedback.growth();
            // **El shake es config y se apaga aca.** El reloj del golpe sigue corriendo: apagarlo
            // solo saca los dos pixeles de jitter, y el crecimiento y el color quedan.
            int shakeX = ClientConfig.HUD_CROSSHAIR_SHAKE.get() ? CrosshairFeedback.shakeX() : 0;
            int shakeY = ClientConfig.HUD_CROSSHAIR_SHAKE.get() ? CrosshairFeedback.shakeY() : 0;
            int idle = HudPalette.idle();
            int aim = HudPalette.aim();
            int rgb = HudColors.stateOr(CrosshairFeedback.rgb(), CrosshairFeedback.active(),
                    ClientCombatState.aiming(), idle, aim);

            CrosshairSprites.render(graphics, centreX, centreY, growth, shakeX, shakeY, rgb,
                    crosshairVisibility);
        }

        // **Dos barras, dos botones, dos colores.** La blanca es el golpe cargado y va arriba; la
        // morada es la carga de un arma magica y va debajo. Pueden estar vivas a la vez -- un arma
        // que cargue con los dos botones -- y por eso el `slot` es un parametro y no una constante
        // repetida en cada llamada. Ver {@link ChargeBar}.
        float visibility = HudIdle.visibility();
        if (ClientConfig.HUD_CHARGE_BAR.get() && visibility > 0.0F) {
            ChargeBar.render(graphics, centreX, centreY, ClientCombatState.chargeRatio(),
                    ChargeBar.plainTint(), 0, visibility);
            // **La carga del sonico es la barra de la pala.** El pedido fue reutilizar el
            // indicador de la pala antimaterial, y es el correcto: "un boton sostenido que se
            // llena" ya estaba resuelto -- sprite, hueco con la mira y fade -- y una tercera barra
            // habria sido un segundo sistema que se ve distinto sin que nadie lo decidiera. Lo
            // unico que cambia es de donde sale el numero, y para el dueno es SU reloj predicho:
            // el servidor no le manda la carga para no reiniciarsela cada veinte ticks. (o_o)
            float sonic = WardenSonicClient.local().chargeRatio();
            ChargeBar.render(graphics, centreX, centreY,
                    Math.max(ClientCombatState.specialCharge(), sonic),
                    ChargeBar.arcaneTint(), 1, visibility);
        }
        // **La recarga, ARRIBA de la mira y en su propio aro.** La barra no sirve para esto: la
        // carga se llena y la recarga se vacia, y son dos preguntas distintas. Va arriba y no
        // encima del centro porque el centro es de la mira: un aro rodeandola la ensucia justo
        // donde se apunta. (o_o)
        renderCooldownRing(graphics, centreX, centreY, mc.player);
    }

    /**
     * El aro de ocho por ocho de la recarga del sonico.
     *
     * <p><b>Blanco tenue y sin relleno central:</b> lo que se pinta es el borde. El alpha es bajo a
     * proposito -- es un dato que se consulta de reojo, no un panel. (⌒‿⌒)</p>
     *
     * <p><b>Y solo con el par del Guardian en las manos.</b> La recarga es del par: mostrarla
     * mientras el jugador lleva una espada es un aro hablando de un arma que no tiene. (o_o)</p>
     */
    private static void renderCooldownRing(GuiGraphics graphics, int centreX, int centreY,
                                           net.minecraft.client.player.LocalPlayer player) {
        if (player == null || !com.cortes.combat.hands.Gloves.isWardenPair(player)) {
            return;
        }
        com.cortes.combat.state.WardenSonic sonic = WardenSonicClient.local();
        if (!sonic.cooling()) {
            return;
        }
        float progress = 1.0F - sonic.cooldownRatio();
        int half = CooldownRing.SIZE / 2;
        // El borde de abajo del aro queda un aire por encima de lo que llega la mira AHORA: la
        // mira crece con los golpes, y un aro pegado a la mitad chocaria con ella en pleno combate.
        int top = centreY - HudAnchor.crosshairReach() - RING_GAP - CooldownRing.SIZE;
        for (int dy = 0; dy < CooldownRing.SIZE; dy++) {
            for (int dx = 0; dx < CooldownRing.SIZE; dx++) {
                if (!CooldownRing.lit(dx - half, dy - half, progress)) {
                    continue;
                }
                int x = centreX - half + dx;
                int y = top + dy;
                graphics.fill(x, y, x + 1, y + 1, RING_COLOR);
            }
        }
    }
}
