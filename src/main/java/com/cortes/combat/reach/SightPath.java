package com.cortes.combat.reach;

/**
 * El recorrido de un rayo que atraviesa lo que deja pasar: puro, sin un solo tipo del juego.
 *
 * <p><b>El unico trabajo.</b> Dada una funcion que contesta "que hay adelante desde tal
 * distancia", decidir si el rayo llega al final: cortar en el primer impacto solido, saltar los
 * que dejan pasar, y no quedarse dando vueltas. Eso es una regla, y una regla se prueba en JVM
 * pelada; el rayo de verdad vive en {@link LineOfSight}.</p>
 *
 * <p><b>Y el tope contesta que no.</b> Sin tope, un rayo que vuelve a leer el mismo bloque -- lo
 * que pasa si se arranca un milimetro despues del impacto, dentro de la valla -- se cuelga en el
 * hilo del server. {@link #clear(double, Cast)} corta a la octava y dice que no: un golpe no
 * puede cobrarse una duda. (o_o)</p>
 */
public final class SightPath {

    /** Lecturas antes de contestar que no: ocho vallas seguidas ya es una respuesta rara. */
    public static final int MAX_SEGMENTS = 8;

    /** Un milimetro de aire despues de la cara de salida, para no releer el mismo bloque. */
    public static final double EPSILON = 1.0E-3;

    private SightPath() {
    }

    /** Un impacto a lo largo del rayo: a que distancia del ojo, y si deja pasar. (o_o) */
    public record Hit(double distance, boolean penetrable) {
    }

    /**
     * El mundo, como funcion: dado lo ya recorrido, que hay adelante.
     *
     * <p>{@code null} es "no hay nada mas", y no es lo mismo que un impacto que deja pasar: ese
     * todavia tiene una respuesta que dar.</p>
     */
    @FunctionalInterface
    public interface Cast {
        Hit cast(double travelled);
    }

    /**
     * Camina el rayo, saltando lo que deja pasar.
     *
     * @param length cuanto mide el rayo, de punta a punta
     * @param cast   el mundo, que arranca la proxima lectura en la distancia que se le da
     * @return si se llega al final sin que nada solido se cruce
     */
    public static boolean clear(double length, Cast cast) {
        double travelled = 0.0;
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            Hit hit = cast.cast(travelled);
            if (hit == null) {
                return true;
            }
            if (!hit.penetrable()) {
                return false;
            }
            travelled = hit.distance() + EPSILON;
            if (travelled >= length) {
                return true;
            }
        }
        // Ocho cosas seguidas que dejan pasar y el cuerpo todavia no aparece: se contesta que no.
        return false;
    }
}
