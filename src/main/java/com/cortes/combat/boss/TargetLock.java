package com.cortes.combat.boss;

import java.util.UUID;

/**
 * El compromiso del target: <b>un lock de duracion variable</b>. (o_o)
 *
 * <p><b>Es la mitad de la impredictibilidad y toda la anti-indecision.</b> Al elegir target el jefe
 * se queda con el un rato, y ese rato no es fijo: sale de un sorteo entre un minimo y un maximo, asi
 * que el jugador no puede cronometrar cuando va a mirar a la mascota. Dentro del lock no cambia por
 * nada (salvo que el objetivo muera o desaparezca); al vencer, reevalua con margen. (o_o)</p>
 *
 * <p>El lock es un hecho del puente (un {@code until} en ticks del mundo); esta clase solo pone la
 * cuenta y la lectura, puras y testeables. (o_o)</p>
 */
public final class TargetLock {

    /** A quien mira y hasta cuando. (o_o) */
    public record Lock(UUID target, long until) {
    }

    private TargetLock() {
    }

    /** Si el lock sigue vigente en ese tick. (o_o) */
    public static boolean locked(Lock lock, long now) {
        return lock != null && lock.target() != null && now < lock.until();
    }

    /** Cuantos ticks dura un lock nuevo, segun el sorteo {@code 0..1}. (o_o) */
    public static int ticks(int min, int max, double roll01) {
        int low = Math.max(1, Math.min(min, max));
        int high = Math.max(low, max);
        double roll = Math.max(0.0D, Math.min(1.0D, roll01));
        return low + (int) Math.round((high - low) * roll);
    }
}
