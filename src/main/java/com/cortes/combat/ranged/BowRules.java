package com.cortes.combat.ranged;

/**
 * Las reglas del arco, puras: sin un solo tipo de Minecraft.
 *
 * <h2>Que es cada numero</h2>
 *
 * <p><b>La ventana de tension.</b> Vanilla calcula la potencia con {@code (t/20)} metido en una
 * curva: {@code f = t/20; (f*f + 2f)/3}. La unica diferencia del arco rapido es la ventana, asi que
 * la curva es <b>la misma formula</b> con otro denominador -- no una curva nueva. Eso importa: la
 * forma es lo que el jugador aprendio a leer, y lo que cambia es cuanto tarda en llegar al tope.</p>
 *
 * <p><b>El dano, y por que es un factor y no una suma.</b> El dano de la flecha en 1.21.1 es
 * {@code ceil(velocidad * baseDamage)}. La velocidad ya se multiplica por {@code arrowSpeed}, asi
 * que escalar tambien el dano por {@code arrowDamage} directo lo aplicaria <b>dos veces</b>:
 * {@code 1.25 * 0.70 = 0.875} en vez de 0.70. Lo que se pide es el dano <em>final</em>, y por eso
 * el factor del daño base es {@code arrowDamage / arrowSpeed}. La identidad
 * {@code speed * baseDamageScale == arrowDamage} esta en un test, que es lo que impide que alguien
 * "arregle" uno de los dos y rompa el otro.</p>
 *
 * <p><b>El freno.</b> Vanilla frena al jugador que usa un item con {@code * 0.2} sobre el impulso
 * de movimiento, en el cliente. El rework quiere 0.45, que es <em>menos</em> freno: se expresa como
 * correccion sobre el 0.2 ya aplicado, y asi el mixin que la aplica no tiene que reescribir el
 * bloque de vanilla.</p>
 *
 * <p>Puro a proposito: las cinco cuentas del arco se prueban en JVM pelada, sin abrir el juego.
 * (^_^)</p>
 */
public final class BowRules {

    /** El denominador de vanilla: 20 ticks de tension. */
    public static final int VANILLA_DRAW_TICKS = 20;

    /** El freno de vanilla mientras se usa un item. */
    public static final float VANILLA_MOVE_FACTOR = 0.2F;

    private BowRules() {
    }

    /** La ventana que se usa de verdad: la de vanilla si el rework esta apagado. */
    public static int drawTicks(BowTuning tuning) {
        return tuning.enabled() ? tuning.drawTicks() : VANILLA_DRAW_TICKS;
    }

    /**
     * La potencia del tiro, 0..1: <b>la curva de vanilla con la ventana del arco</b>.
     *
     * <p>Es la cuenta que decide la velocidad (y por lo tanto el alcance) de la flecha, y es
     * literalmente {@code BowItem#getPowerForTime} con otro denominador. El mixin redirige la
     * llamada de {@code releaseUsing} a esta funcion, asi que lo que se prueba aca es lo que el
     * server cobra.</p>
     */
    public static float power(int ticks, BowTuning tuning) {
        float t = (float) Math.max(0, ticks) / (float) drawTicks(tuning);
        float power = (t * t + t * 2.0F) / 3.0F;
        return Math.min(1.0F, power);
    }

    /**
     * Cuanto se ve tensada la cuerda, 0..1.
     *
     * <p><b>Lineal y no la curva de potencia</b>, porque es lo que el modelo lee: la textura del
     * arco tiene tres cuadros y vanilla la llena a los 20 ticks. Con la ventana de 12 y el
     * denominador de vanilla, el arco se veria a media tension cuando el server ya cobra la
     * potencia plena -- el jugador sosteniendo de mas porque la cuerda le miente. (o_o)</p>
     */
    public static float pullFraction(int ticks, BowTuning tuning) {
        return Math.min(1.0F, (float) Math.max(0, ticks) / (float) drawTicks(tuning));
    }

    /** El factor de velocidad de la flecha. */
    public static float speedScale(BowTuning tuning) {
        return tuning.enabled() ? positive(tuning.arrowSpeed(), 1.0F) : 1.0F;
    }

    /**
     * El factor del dano BASE de la flecha, que no es el del dano final.
     *
     * <p>Ver el javadoc de la clase: el dano final es {@code velocidad * baseDamage}, y la
     * velocidad ya viene escalada, asi que dividir aca es lo que hace que el numero del diseno
     * ("el 70% de vanilla") sea el que el jugador recibe.</p>
     */
    public static float baseDamageScale(BowTuning tuning) {
        if (!tuning.enabled()) {
            return 1.0F;
        }
        return positive(tuning.arrowDamage(), 1.0F) / speedScale(tuning);
    }

    /** El freno al tensar. */
    public static float moveFactor(BowTuning tuning) {
        return tuning.enabled() ? positive(tuning.moveFactor(), VANILLA_MOVE_FACTOR)
                : VANILLA_MOVE_FACTOR;
    }

    /**
     * Lo que hay que multiplicar sobre el {@code * 0.2} que vanilla ya aplico.
     *
     * <p>1.0 es "queda como vanilla". El arco de diseno da 2.25: el jugador se mueve al 45% en vez
     * de al 20%. (^_^)</p>
     */
    public static float moveCorrection(BowTuning tuning) {
        return moveFactor(tuning) / VANILLA_MOVE_FACTOR;
    }

    /** Si un golpe de combate rompe el tensado. */
    public static boolean interrupts(BowTuning tuning) {
        return tuning.enabled();
    }

    /**
     * La desviacion del tiro, en el {@code inaccuracy} de {@code Projectile#shoot}.
     *
     * <p><b>El pedido: determinista a carga plena, y cada vez mas abierto cuanto menos se tensa.</b>
     * Vanila dispara el arco con {@code inaccuracy = 1.0} siempre, asi que hasta el tiro perfecto
     * tiene un temblor aleatorio y el jugador no puede aprender la relacion entre la mira y el
     * punto de impacto. Aca el numero sale de la potencia: <b>0 a carga plena</b> (el tiro va
     * exactamente donde apunta) y crece con el cuadrado de lo que falta, porque casi sin tensar es
     * cuando el arma no promete nada.</p>
     *
     * <p>Apagado el rework devuelve 1.0, que es el de vanila. (^_^)</p>
     */
    public static float inaccuracy(float power, BowTuning tuning) {
        if (!tuning.enabled()) {
            return 1.0F;
        }
        float clamped = Math.max(0.0F, Math.min(1.0F, power));
        float missing = 1.0F - clamped;
        return MAX_INACCURACY * missing * missing;
    }

    /** El {@code inaccuracy} de un tiro casi sin tensar. Ver {@link #inaccuracy}. */
    public static final float MAX_INACCURACY = 6.0F;

    /** Un factor no positivo es una flecha que no sale: se cae al de vanilla. (o_o) */
    private static float positive(float value, float fallback) {
        return value > 0.0F ? value : fallback;
    }
}
