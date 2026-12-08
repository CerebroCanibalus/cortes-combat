package com.cortes.combat.reach;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El recorrido de la linea de vista, en JVM pelada.
 *
 * <p><b>Por que esto se puede probar sin un mundo.</b> El unico trabajo de
 * {@link SightPath#clear(double, SightPath.Cast)} es decidir <em>que hacer con una lista de
 * impactos</em>: cortar en el primero solido, saltar los que dejan pasar, y no quedarse dando
 * vueltas. Eso es una regla, y una regla se escribe con un mundo de mentira. Lo que necesita un
 * mundo es el rayo, y el rayo es una linea de Java en {@code LineOfSight#reaches}.</p>
 *
 * <p><b>Y por que el tope importa.</b> Sin tope, un rayo que vuelve a leer el mismo bloque -- que
 * es lo que pasa si se arranca un milimetro despues del impacto, dentro de la valla -- se cuelga
 * para siempre en el hilo del server. El tope no es defensivo: es la respuesta a "no se". (o_o)</p>
 */
class SightPathTest {

    @Test
    @DisplayName("nothing in the way is a clear line")
    void nothingInTheWay() {
        assertTrue(SightPath.clear(10.0, travelled -> null),
                "sin nada adelante, la linea esta libre");
    }

    @Test
    @DisplayName("a solid block ends the line")
    void solidBlocks() {
        Scripted world = new Scripted()
                .hit(3.0, false);
        assertFalse(SightPath.clear(10.0, world),
                "un bloque que no deja pasar es el final del rayo");
        assertEquals(List.of(0.0), world.asked,
                "y se pregunta una sola vez: no hay nada que aprender despues de una pared");
    }

    @Test
    @DisplayName("a fence lets the ray through and the line is clear")
    void aFenceLetsThrough() {
        Scripted world = new Scripted()
                .hit(2.0, true);
        assertTrue(SightPath.clear(10.0, world),
                "una valla no tapa el cuerpo: el rayo la cruza y sigue");
        assertEquals(2, world.asked.size(), "se pregunta de nuevo, ya pasado el bloque");
        assertEquals(2.0 + SightPath.EPSILON, world.asked.get(1), 1.0E-12,
                "y la segunda lectura arranca donde termino la primera");
    }

    @Test
    @DisplayName("a fence and then a wall is a wall")
    void fenceThenWall() {
        Scripted world = new Scripted()
                .hit(1.0, true)
                .hit(4.0, false);
        assertFalse(SightPath.clear(10.0, world),
                "lo que deja pasar no vuelve transparente lo que hay detras");
    }

    @Test
    @DisplayName("a fence that ends past the body does not block")
    void aFencePastTheEnd() {
        Scripted world = new Scripted()
                .hit(9.0, true);
        assertTrue(SightPath.clear(10.0, world),
                "un bloque que deja pasar y esta mas alla del cuerpo no cambia nada");
    }

    @Test
    @DisplayName("nine things that let the ray through with no body in sight is a no")
    void theCapAnswersNo() {
        Scripted world = new Scripted();
        for (int i = 1; i <= SightPath.MAX_SEGMENTS + 1; i++) {
            world.hit(i * 0.5, true);
        }
        assertFalse(SightPath.clear(100.0, world),
                "**un golpe no cobra una duda**: pasadas ocho lecturas sin ver el cuerpo, no hay golpe");
        assertEquals(SightPath.MAX_SEGMENTS, world.asked.size(),
                "y se corta en el tope, no antes ni despues");
    }

    /** Un mundo de mentira: contesta los impactos en orden y anota lo que se le pregunto. (o_o) */
    private static final class Scripted implements SightPath.Cast {

        private final List<Double> distances = new ArrayList<>();
        private final List<Boolean> penetrable = new ArrayList<>();
        private final List<Double> asked = new ArrayList<>();
        private int next;

        Scripted hit(double distance, boolean letsThrough) {
            distances.add(distance);
            penetrable.add(letsThrough);
            return this;
        }

        @Override
        public SightPath.Hit cast(double travelled) {
            asked.add(travelled);
            if (next >= distances.size()) {
                return null;
            }
            SightPath.Hit hit = new SightPath.Hit(distances.get(next), penetrable.get(next));
            next++;
            return hit;
        }
    }
}
