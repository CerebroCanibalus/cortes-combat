package com.cortes.combat.warden;

/**
 * A quien esta enojado el Warden: a nadie, a los mobs no-sculk, o a un jugador. (o_o)
 *
 * <p><b>El tipo es un hecho del estado, no un campo mas del record.</b> {@code aggro} y
 * {@code mobAggro} son dos medidores independientes (ver {@link WardenPhase}); este enum es la
 * lectura comoda de los dos: el de jugador pesa mas porque es el que dispara la pelea de jefe y la
 * musica. Se deriva con {@link WardenRules#aggroKind(int, int)}, asi que no hay una tercera copia
 * del hecho que se pueda desincronizar. (o_o)</p>
 */
public enum WardenAggro {

    /** Ni un amenaza cerca: el Warden patrulla y solo escucha. (o_o) */
    NONE,

    /** Hay mobs no-sculk cerca: los caza y los convierte, sin pelea de jefe. (o_o) */
    MOB,

    /** Un jugador hizo ruido o le pego: es la amenaza que arranca la pelea. (o_o) */
    PLAYER
}
