package com.cortes.combat.boss;

/**
 * De que clase es una amenaza: <b>jugador, mascota o mob</b>. (o_o)
 *
 * <p><b>La clase no es decorativa: pesa en el puntaje.</b> Un jugador gana el target sobre una
 * mascota con la misma amenaza, y una mascota con un dueno puede robarle el target si pega lo
 * suficiente. Un mob sin dueno solo entra si ataca o si el jefe ya esta cazando mobs. (o_o)</p>
 */
public enum ThreatKind {

    /** Un jugador: la amenaza que abre la pelea de jefe. (o_o) */
    PLAYER,

    /** Una mascota de un jugador (`OwnableEntity`): su dano tambien cuenta para el dueno. (o_o) */
    PET,

    /** Un mob sin dueno: solo es candidato si ataca o si hay aggro de mob. (o_o) */
    MOB
}
