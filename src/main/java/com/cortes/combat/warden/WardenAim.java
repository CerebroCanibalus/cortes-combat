package com.cortes.combat.warden;

/**
 * La punteria con retraso del Warden: donde estaba el jugador hace N ticks. (o_o)
 *
 * <p><b>Es toda la contra del kit y es una cuenta, no un estado.</b> El ataque se apunta a una
 * posicion vieja, asi que un jugador que se mueve deja atras el punto y esquiva; uno que se queda
 * quieto lo tiene encima. No hace falta guardar historia por jugador: la posicion de hace N ticks,
 * a velocidad constante, es la actual menos la velocidad por N. Un cambio de direccion hace que la
 * cuenta quede del lado del jugador, que es justo el margen que se le quiere dar. (o_o)</p>
 *
 * <p><b>Puro a proposito.</b> Sin {@code Vec3} ni el juego: la parte que decide donde se apunta se
 * prueba en JVM pelada, y el {@code Vec3} se arma del otro lado. (o_o)</p>
 */
public final class WardenAim {

    /** Un punto del mundo, sin arrastrar tipos de Minecraft. (o_o) */
    public record Point(double x, double y, double z) {
    }

    private WardenAim() {
    }

    /**
     * La posicion de hace {@code ticks} ticks, a velocidad constante. (o_o)
     *
     * @param velocityX velocidad por tick, no por segundo
     */
    public static Point lagged(double x, double y, double z, double velocityX, double velocityY,
                               double velocityZ, int ticks) {
        int lag = Math.max(0, ticks);
        return new Point(x - velocityX * lag, y - velocityY * lag, z - velocityZ * lag);
    }

    /**
     * Gira una direccion horizontal hacia un objetivo, <b>como mucho {@code maxDegrees}</b>. (o_o)
     *
     * <p><b>Es el homing leve de la embestida.</b> Si el Warden se apuntara al jugador cada tick
     * seria imposible de esquivar por movimiento; si no se corrigiera nunca, seria una linea recta
     * a la posicion vieja. Girar un tope por tick deja las dos cosas: sigue un poco y se puede
     * ganar el costado. La cuenta es de angulos y no de vectores para que el tope sea el mismo a
     * cualquier distancia. (o_o)</p>
     *
     * @param maxDegrees tope de giro por tick; 0 deja la direccion quieta
     * @return la direccion nueva, horizontal y normalizada ({@code y} siempre 0)
     */
    public static Point steer(double directionX, double directionZ, double towardX,
                              double towardZ, double maxDegrees) {
        double current = Math.atan2(directionX, directionZ);
        double target = Math.atan2(towardX, towardZ);
        // La diferencia mas corta: sin esto girar de 350 grados a 10 elegiria el camino largo. (o_o)
        double delta = Math.IEEEremainder(target - current, Math.PI * 2.0D);
        double limit = Math.toRadians(Math.max(0.0D, maxDegrees));
        double angle = current + Math.max(-limit, Math.min(limit, delta));
        return new Point(Math.sin(angle), 0.0D, Math.cos(angle));
    }
}
