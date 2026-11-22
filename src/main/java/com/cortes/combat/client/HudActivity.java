package com.cortes.combat.client;

/**
 * Lo que paso de combate en ESTE tick, como banderas de borde.
 *
 * <p><b>Un solo lugar para los tres disparadores de las barras.</b> Si cada capa preguntara por
 * su cuenta, una cambiaria antes que la otra y las barras y la mira contarian historias
 * distintas del mismo golpe. (^o^)</p>
 *
 * <p><b>Minar no esta aca.</b> La mira se enciende al minar, las barras no: son dos preguntas
 * distintas y por eso la senal de minado se pasa directo a {@link CrosshairPresence}. (o_O)</p>
 *
 * <p>El servidor decide que dano cuenta (ver {@code CombatDamage}): la caida y el ahogamiento
 * llegan aca como HURT solo si son combate, nunca por el nivel de `hurtTime`. (^o^)</p>
 */
public final class HudActivity {

    private static boolean attack;
    private static boolean hit;
    private static boolean hurt;

    private HudActivity() {
    }

    /** El jugador apreto un boton de ataque. */
    public static void attack() {
        attack = true;
    }

    /** El servidor confirmo un golpe dado. */
    public static void hit() {
        hit = true;
    }

    /** El servidor confirmo un golpe recibido de combate. */
    public static void hurt() {
        hurt = true;
    }

    /** La actividad que enciende las barras: todo menos minar. */
    public static boolean combat() {
        return attack || hit || hurt;
    }

    /** Se llama al final del tick de cliente, despues de que todos hayan leido las banderas. */
    public static void endTick() {
        attack = false;
        hit = false;
        hurt = false;
    }

    /** Test hook. */
    public static void reset() {
        endTick();
    }
}
