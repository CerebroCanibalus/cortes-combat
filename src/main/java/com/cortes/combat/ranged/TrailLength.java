package com.cortes.combat.ranged;

/**
 * Cuanto dura la estela de un proyectil, en ticks, segun su velocidad.
 *
 * <p><b>La regla es del dueno y es de una linea:</b> un tiro rapido deja una cola larga y uno lento
 * una corta. El reloj se fija al nacer con la velocidad del primer tramo -- {@code BASE * v / v de
 * una flecha a plena carga} -- y se recorta a los dos topes. Una flecha da diez ticks; una bola de
 * nieve, cuatro. (o_o)</p>
 *
 * <p><b>Puro y con test.</b> La cuenta que decide el largo del rastro no puede vivir en una clase
 * que nombra {@code Minecraft}: la JVM pelada no la cargaria. (^_^)</p>
 */
public final class TrailLength {

    /** Ticks de estela de la referencia: una flecha a plena carga. */
    public static final int BASE_TICKS = 10;

    /** La velocidad de esa referencia, en bloques por tick. */
    public static final double REFERENCE_SPEED = 3.75D;

    /** Lo minimo que vive una estela: un lanzamiento muy lento igual deja una marca. */
    public static final int MIN_TICKS = 4;

    /** Lo maximo: mas que esto es una cortina que cruza media pantalla. */
    public static final int MAX_TICKS = 14;

    private TrailLength() {
    }

    /** Los ticks de estela para una velocidad, recortados a los dos topes. */
    public static int ticksFor(double blocksPerTick) {
        int ticks = (int) Math.round(BASE_TICKS * Math.max(0.0D, blocksPerTick) / REFERENCE_SPEED);
        return Math.max(MIN_TICKS, Math.min(MAX_TICKS, ticks));
    }
}
