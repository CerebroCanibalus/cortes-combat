package com.cortes.combat.boss;

/**
 * Los numeros del target compartido entre jefes. (o_o)
 *
 * <p><b>Es un record y no un puñado de constantes</b> para que la config lo arme una vez y todos
 * los jefes lo reciban igual. Los pesos del puntaje viven en {@link TargetScore.Weights#DEFAULT};
 * aca estan las palancas que se tocan sin recompilar: cuanto pesa el dano, cuanto la mascota, el
 * lock, el margen, la barra y el radio del escaneo. (o_o)</p>
 */
public record BossTuning(
        double radius,
        double maxTargetRange,
        int scanInterval,
        int decayPerScan,
        int expiryTicks,
        int lockMinTicks,
        int lockMaxTicks,
        double switchMargin,
        double switchFloor,
        double jitterPoints,
        int jitterWindowTicks,
        double barShowRange,
        double barHideRange,
        int damageThreat,
        int petHitThreat,
        double petOwnerShare,
        int noiseThreat) {

    /** El reparto aprobado. (o_o) */
    public static final BossTuning DESIGN = new BossTuning(
            48.0D, // radio del escaneo: jugadores, mascotas y mobs hostiles
            64.0D, // un target mas lejos que esto deja de ser valido
            20,    // un escaneo por segundo
            2,     // sangrado por escaneo (dos por segundo, como el medidor viejo)
            300,   // una entrada sin verse cinco segundos se poda
            20,    // lock minimo (1 s = 20 ticks)
            60,    // lock maximo (3 s = 60 ticks)
            0.20D, // el retador tiene que superar al actual un 20 %
            5.0D,  // y ademas cinco puntos
            4.0D,  // temblor del puntaje, en puntos
            20,    // ventana del temblor: un segundo
            48.0D, // la barra aparece a 48
            64.0D, // y se va a 64
            3,     // amenaza por punto de dano
            4,     // plus por golpe de mascota: el que muerde seguido roba
            0.5D,  // la mitad del dano de la mascota va al dueno
            3);    // ruido por jugador ruidoso y por escaneo

    public BossTuning {
        radius = Math.max(1.0D, radius);
        maxTargetRange = Math.max(radius, maxTargetRange);
        scanInterval = Math.max(1, scanInterval);
        decayPerScan = Math.max(0, decayPerScan);
        expiryTicks = Math.max(0, expiryTicks);
        lockMinTicks = Math.max(1, lockMinTicks);
        lockMaxTicks = Math.max(lockMinTicks, lockMaxTicks);
        switchMargin = Math.max(0.0D, switchMargin);
        switchFloor = Math.max(0.0D, switchFloor);
        jitterPoints = Math.max(0.0D, jitterPoints);
        jitterWindowTicks = Math.max(1, jitterWindowTicks);
        barShowRange = Math.max(1.0D, barShowRange);
        barHideRange = Math.max(barShowRange, barHideRange);
        damageThreat = Math.max(0, damageThreat);
        petHitThreat = Math.max(0, petHitThreat);
        petOwnerShare = Math.max(0.0D, Math.min(1.0D, petOwnerShare));
        noiseThreat = Math.max(0, noiseThreat);
    }

    public TargetScore.Weights weights() {
        return TargetScore.Weights.DEFAULT;
    }
}
