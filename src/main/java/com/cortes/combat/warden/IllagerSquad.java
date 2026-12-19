package com.cortes.combat.warden;

/**
 * Las reglas puras de los illagers frente al Warden: <b>grupo sano pelea, grupo debil huye</b>.
 * (o_o)
 *
 * <p><b>Tres o nada.</b> Un illager solo o en pareja no se planta ante un jefe; tres o mas con
 * vida decente si lo hacen. Y si cualquiera del grupo esta bajo de vida, el grupo entero se raja:
 * la huida es inmediata y no espera a que el ultimo caiga. (^_^)</p>
 *
 * <p>No toca Minecraft: solo enteros y fracciones, para que la regla se pruebe en una JVM pelada
 * como el resto del cerebro del Warden. (o_o)</p>
 */
public final class IllagerSquad {

    /** Cuantos illagers no infestados hacen un grupo que planta cara. (o_o) */
    public static final int MIN_MEMBERS = 3;

    /**
     * Debajo de esta fraccion de vida el grupo huye. (o_o)
     *
     * <p><b>25 % y no 50 %.</b> Un solo golpe del Warden le baja mas de la mitad a un pillager
     * (13,44 de 24), y con el umbral viejo el grupo entero se rajaba de un golpe. "Poca vida" es
     * estar a punto de caer, no haber recibido el primer hachazo. (o_o)</p>
     */
    public static final float LOW_HEALTH_FRACTION = 0.25F;

    /** Ticks entre curaciones de un mismo evoker. (^_^) */
    public static final int EVOKER_CURE_COOLDOWN_TICKS = 100;

    /** Radio en que el evoker busca a un illager infestado al que curar. (o_o) */
    public static final double EVOKER_CURE_RANGE = 12.0D;

    /** Vida que devuelve la magia del evoker al curar. (o_o) */
    public static final float EVOKER_CURE_HEAL = 8.0F;

    private IllagerSquad() {
    }

    /**
     * Si el grupo se planta o huye: <b>hace falta gente y vida</b>. (o_o)
     *
     * <p>La vida se mide como <b>promedio del grupo</b>, no como el mas herido: con muchos
     * illagers alrededor, que uno haya recibido un golpe no puede rajar a todo el grupo. (o_o)</p>
     *
     * @param members             illagers vivos y no infestados en el grupo
     * @param averageHealthFraction promedio de vida del grupo, 0..1
     */
    public static boolean fights(int members, float averageHealthFraction) {
        return members >= MIN_MEMBERS && averageHealthFraction >= LOW_HEALTH_FRACTION;
    }
}
