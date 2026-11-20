package com.cortes.combat.client;

/**
 * Cuanto rato se queda la mira en pantalla despues de que el jugador haya hecho algo.
 *
 * <p><b>Dos relojes, no uno.</b> Mirar un objetivo o atacar la enciende dos segundos; un golpe
 * -- dado o recibido -- la enciende diez. El golpe no suma encima del reloj corto: lo REEMPLAZA,
 * porque si sumara, una pelea larga dejaria la mira pegada para siempre. (^o^)</p>
 *
 * <p><b>No es el reloj del HUD.</b> {@link HudIdle} decide si se ocultan las BARRAS y su regla
 * dice que un golpe no cuenta como actividad. Aca cuenta, y esta bien que cuente: son dos
 * preguntas distintas y dos relojes distintos. Meter el golpe en el reloj de las barras las
 * dejaria siempre en pantalla, que es justo lo que ese reloj vino a evitar. (o_O)</p>
 *
 * <p>Puro, sin un solo tipo de Minecraft: ticks y milisegundos del sistema, que es lo que el
 * reloj del juego usa por debajo. El borde del fade se testea en una JVM pelada. (^o^)</p>
 */
public final class CrosshairPresence {

    /** Dos segundos mirando o atacando. El pedido dijo "1-2 s" y dos es el extremo legible. */
    static final int LOOK_TICKS = 40;

    /** Diez segundos despues de un golpe. El pedido dijo "~10 s". */
    static final int IMPACT_TICKS = 200;

    private static int remaining;
    /** El ultimo valor visto de `hurtTime`, para detectar el borde y no el nivel. */
    private static int lastHurtTime;
    private static boolean shown;

    private static float fadeFrom;
    private static float fadeTo;
    private static long fadeStart;
    private static int fadeMillis;

    private CrosshairPresence() {
    }

    /** Hay un objetivo al alcance: dos segundos mas de mira. */
    public static void onLook() {
        hold(LOOK_TICKS);
    }

    /** El jugador apreto el boton de atacar: dos segundos mas de mira. */
    public static void onSwing() {
        hold(LOOK_TICKS);
    }

    /** Golpe dado o recibido: diez segundos, y se lleva por delante el reloj corto. */
    public static void onImpact() {
        hold(IMPACT_TICKS);
    }

    private static void hold(int ticks) {
        remaining = Math.max(remaining, ticks);
    }

    /**
     * Un tick de cliente.
     *
     * @param aiming   whether the held weapon currently has something it can hit
     * @param hurtTime the local player's hurt counter; a RISE means a new hit landed
     */
    public static void onTick(boolean aiming, int hurtTime) {
        onTick(aiming, hurtTime, System.currentTimeMillis());
    }

    /** El mismo tick con el reloj afuera, para que el fade se testee sin dormir. */
    static void onTick(boolean aiming, int hurtTime, long nowMillis) {
        // **El borde, no el nivel.** `hurtTime` cuenta para abajo desde diez: preguntar si es
        // mayor que cero mantendria la mira encendida los diez ticks que dura el parpadeo del
        // cuerpo, y eso no es un evento, es un estado. (o_O)
        if (hurtTime > lastHurtTime) {
            onImpact();
        }
        lastHurtTime = hurtTime;
        if (aiming) {
            onLook();
        }
        if (remaining > 0) {
            remaining--;
        }
        sync(nowMillis);
    }

    private static void sync(long now) {
        boolean nowShown = remaining > 0;
        if (nowShown == shown) {
            return;
        }
        // **El tramo arranca desde donde esta la mira AHORA**, no desde cero: si el estado
        // cambia a mitad de un fade, el otro tramo continua y no da un salto. (^o^)
        float here = visibilityAt(now);
        shown = nowShown;
        fadeFrom = here;
        fadeTo = shown ? 1.0F : 0.0F;
        fadeMillis = shown ? HudFade.IN_MILLIS : HudFade.OUT_MILLIS;
        fadeStart = now;
    }

    /** El alpha con el que se dibuja la mira, entre 0 y 1. */
    public static float visibility() {
        return visibilityAt(System.currentTimeMillis());
    }

    /** El alpha en un instante dado, para poder testear el fade sin dormir el test. */
    static float visibilityAt(long nowMillis) {
        return HudFade.alpha(fadeFrom, fadeTo, nowMillis - fadeStart, fadeMillis);
    }

    /** Si el reloj quiere la mira visible ahora, sin contar el fade. */
    public static boolean shown() {
        return shown;
    }

    /** Test hook: el estado de una partida recien abierta, con la mira apagada. */
    public static void reset() {
        remaining = 0;
        lastHurtTime = 0;
        shown = false;
        fadeFrom = 0.0F;
        fadeTo = 0.0F;
        fadeStart = 0L;
        fadeMillis = HudFade.IN_MILLIS;
    }

    static {
        reset();
    }
}
