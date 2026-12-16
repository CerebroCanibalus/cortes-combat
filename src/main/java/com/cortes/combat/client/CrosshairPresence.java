package com.cortes.combat.client;

/**
 * Cuanto rato se queda la mira en pantalla despues de que el jugador haya hecho algo.
 *
 * <p><b>Dos relojes, no uno.</b> Mirar, atacar o minar enciende el reloj corto; un golpe de
 * combate, dado o recibido, enciende el largo. El golpe no suma encima del reloj corto: lo
 * REEMPLAZA, porque si sumara, una pelea larga dejaria la mira pegada para siempre. (^o^)</p>
 *
 * <p><b>La mira es mas relevante que las barras y por eso vive mas.</b> Las barras tienen su
 * propio timeout corto en {@link HudIdle}; aca los numeros son largos y configurables. (o_O)</p>
 *
 * <p><b>El dano no combativo NO entra aca.</b> No se mira `hurtTime`: el servidor clasifica el
 * dano y manda HURT solo cuando es de combate. La caida y el ahogamiento no encienden nada. (^o^)</p>
 *
 * <p>Puro, sin un solo tipo de Minecraft: ticks y milisegundos del sistema, que es lo que el
 * reloj del juego usa por debajo. El borde del fade se testea en una JVM pelada. (^o^)</p>
 */
public final class CrosshairPresence {

    /** Valores de partida; la config del cliente los cambia con `configure`. */
    static final int DEFAULT_LOOK_TICKS = 160;
    static final int DEFAULT_IMPACT_TICKS = 600;

    private static int lookTicks = DEFAULT_LOOK_TICKS;
    private static int impactTicks = DEFAULT_IMPACT_TICKS;

    private static int remaining;
    private static boolean shown;

    private static float fadeFrom;
    private static float fadeTo;
    private static long fadeStart;
    private static int fadeMillis;

    private CrosshairPresence() {
    }

    /** Los numeros vienen de la config del cliente, una vez por tick. */
    public static void configure(int look, int impact) {
        lookTicks = Math.max(1, look);
        impactTicks = Math.max(lookTicks, impact);
    }

    /** Hay un objetivo al alcance: enciende el reloj corto. */
    public static void onLook() {
        hold(lookTicks);
    }

    /** El jugador apreto el boton de atacar, aunque el golpe no aterrice. */
    public static void onSwing() {
        hold(lookTicks);
    }

    /** El jugador esta minando un bloque: la mira tambien tiene que estar ahi. */
    public static void onMine() {
        hold(lookTicks);
    }

    /** Golpe de combate dado o recibido: enciende el reloj largo. */
    public static void onImpact() {
        hold(impactTicks);
    }

    private static void hold(int ticks) {
        remaining = Math.max(remaining, ticks);
    }

    /**
     * Un tick de cliente.
     *
     * @param aiming whether the held weapon has something it can hit
     * @param mining whether the crosshair rests on a block and the attack button is held
     */
    public static void onTick(boolean aiming, boolean mining) {
        onTick(aiming, mining, System.currentTimeMillis());
    }

    /** El mismo tick con el reloj afuera, para que el fade se testee sin dormir. */
    static void onTick(boolean aiming, boolean mining, long nowMillis) {
        if (mining) {
            onMine();
        }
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

    /**
     * El estado <b>"en Combate"</b>: un solo reloj para todos los sistemas reactivos. (o_o)
     *
     * <p>Se enciende con los mismos criterios que la mira reactiva (mirar un objetivo, atacar,
     * minar, dar o recibir un golpe de combate) y dura lo mismo: el reloj corto o el largo. La
     * postura de los punos y cualquier otra animacion que dependa de "estar peleando" pregunta
     * aca y no lleva su propio contador. Devuelve true en el mismo instante en que se enciende,
     * sin esperar al siguiente tick de la mira. (^_^)</p>
     */
    public static boolean inCombat() {
        return shown || remaining > 0;
    }

    static int remaining() {
        return remaining;
    }

    /** Test hook: el estado de una partida recien abierta, con la mira apagada. */
    public static void reset() {
        lookTicks = DEFAULT_LOOK_TICKS;
        impactTicks = DEFAULT_IMPACT_TICKS;
        remaining = 0;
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
