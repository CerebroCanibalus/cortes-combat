package com.cortes.combat.client;

/**
 * El tamano del cuadrado que el arcabuz dibuja sobre cada blanco, en JVM pelada.
 *
 * <h2>Por que el marco no puede ser un numero fijo</h2>
 *
 * <p><b>El playtest lo dijo con un slime verde: "lo tapan completamente".</b> El cuadrado nacia con
 * media diagonal de medio bloque, que en un zombi enmarca el torso y en un slime grande queda
 * <em>adentro</em> del cuerpo: el marco se lee como una mancha sobre la cara y no como una marca
 * sobre el blanco. La regla que se pidio es una sola: <b>siempre un poco mas grande que el
 * objetivo</b>, y el objetivo puede medir medio bloque o cuatro.</p>
 *
 * <p><b>El ancho y no el alto.</b> El cuadrado se dibuja en el plano de la camara, asi que lo que
 * tiene que contener es la silueta de frente. Un enderman mide dos nueve de alto y sesenta de
 * ancho: un marco que lo contuviera entero seria una pared, y lo que se pide es enmarcar el cuerpo,
 * no tapar la escena. Con el ancho, un humanoide queda igual que antes y un slime crece con su
 * tamano. (o_o)</p>
 *
 * <p><b>Puro y con test.</b> La cuenta que decide el tamano no puede vivir en una clase que nombra
 * {@code Minecraft}: la JVM pelada no la cargaria y nadie la podria fijar. (^_^)</p>
 */
public final class TargetSquare {

    /** Cuanto sobresale el marco del cuerpo, en bloques, por lado. */
    public static final double MARGIN = 0.18D;

    /** Lo minimo: un cuerpo chico igual necesita un marco que se lea de reojo. */
    public static final double MIN_HALF = 0.5D;

    /**
     * Lo maximo, y es una red y no un numero de diseno.
     *
     * <p>El slime mas grande del juego mide cuatro bloques y pide dos y medio de media diagonal.
     * Ocho es el doble, y existe para que un mod que registre un cuerpo gigante no dibuje un
     * cuadrado que cruce la pantalla entera. (⌒‿⌒)</p>
     */
    public static final double MAX_HALF = 8.0D;

    private TargetSquare() {
    }

    /**
     * Media diagonal del cuadrado para un cuerpo de este ancho.
     *
     * <p>El lado del cuadrado es el doble de lo que devuelve esto, asi que el resultado es
     * <b>ancho mas dos margenes</b>. (o_o)</p>
     */
    public static double halfFor(double width) {
        double half = 0.5D * Math.max(0.0D, width) + MARGIN;
        return Math.max(MIN_HALF, Math.min(MAX_HALF, half));
    }
}
