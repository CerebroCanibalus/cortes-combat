package com.cortes.combat.client;

/**
 * El aro de recarga del golpe sonico: ocho por ocho pixeles que se van llenando en sentido horario
 * desde arriba. (o_o)
 *
 * <h2>Por que un aro y no la barra de siempre</h2>
 *
 * <p>La barra dice "cuanto llevas cargado" y vive debajo de la mira. La recarga es otra pregunta --
 * "cuanto falta para poder volver a hacerlo" -- y encima de la mira es donde el jugador ya esta
 * mirando. Un aro chico no tapa nada porque el centro queda vacio: lo que se pinta es el borde.
 *
 * <h2>Por que la cuenta vive aca y no en la capa del HUD</h2>
 *
 * <p>Porque esta clase es pura y se puede probar en una JVM pelada, y porque el mapeo
 * pixel -> aro tiene tres decisiones que se rompen en silencio: que pixeles son el aro, de donde
 * arranca la vuelta y hacia donde gira. Una imagen de ocho por ocho en disco haria que la unica
 * forma de responder fuera mirarla. (⌒‿⌒)
 */
public final class CooldownRing {

    /** Lado del aro, en pixeles. Ocho es el pedido: chico y sobre la mira. */
    public static final int SIZE = 8;

    /** Radio interior y exterior del aro, en pixeles de centro a centro. */
    private static final double INNER = 2.45D;

    private static final double OUTER = 3.75D;

    /** La vuelta entera, en radianes. */
    private static final double TURN = Math.PI * 2.0;

    private CooldownRing() {
    }

    /**
     * Si el pixel de la esquina indicada esta encendido con este avance.
     *
     * @param dx columna, de {@code -4} a {@code 3}
     * @param dy fila, de {@code -4} (arriba) a {@code 3} (abajo)
     * @param progress 0 a 1: cuanto del aro se lleno. Uno enciende todo.
     */
    public static boolean lit(int dx, int dy, float progress) {
        if (progress >= 1.0F) {
            return inTheRing(dx, dy);
        }
        if (progress <= 0.0F || !inTheRing(dx, dy)) {
            return false;
        }
        return angleOf(dx, dy) <= progress * TURN;
    }

    /** Si el pixel pertenece al aro, sin importar el avance. */
    public static boolean inTheRing(int dx, int dy) {
        double cx = dx + 0.5D;
        double cy = dy + 0.5D;
        double radius = Math.sqrt(cx * cx + cy * cy);
        return radius >= INNER && radius <= OUTER;
    }

    /**
     * El angulo del pixel medido desde arriba y en sentido horario, en radianes de 0 a 2π.
     *
     * <p>Los cartesianos de pantalla tienen la Y al reves, asi que el "arriba" es la Y negativa:
     * {@code atan2(cx, -cy)} da cero arriba, un cuarto de vuelta a la derecha y media abajo, que
     * es exactamente el reloj que el jugador lee. (o_o)</p>
     */
    public static float angleOf(int dx, int dy) {
        double cx = dx + 0.5D;
        double cy = dy + 0.5D;
        double angle = Math.atan2(cx, -cy);
        if (angle < 0.0D) {
            angle += TURN;
        }
        return (float) angle;
    }
}
