package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La fisica de la flecha y la forma de la nube, en JVM pelada.
 *
 * <p><b>Por que puras.</b> El preview es una promesa sobre donde va a caer el tiro. Si los
 * numeros de la simulacion no son los de vanila, la promesa se rompe en el unico momento que
 * importa y sin una linea en el log. Estos tests fijan la integracion (mover, escalar, restar
 * gravedad), la separacion de los puntos y el radio del disco, que son las tres cuentas que
 * dibujan el widget. (o_o)</p>
 */
class TrajectoryRulesTest {

private static final double EPS = 1.0E-6D;

@Test
    @DisplayName("the dots are spaced by distance walked, not by tick")
    void dotsAreSpacedByDistance() {
        double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 1.5D, 0.0D, 0.0D, 40);
        List<double[]> dots = TrajectoryRules.dots(path, path.length - 1, 0.6D, 96);
        assertFalse(dots.isEmpty(), "un tiro de 40 ticks tiene que dejar puntos");
        // La separacion se mide sobre el RECORRIDO, asi que la distancia entre puntos
        // consecutivos es la pedida aunque la velocidad cambie.
        for (int i = 1; i < dots.size(); i++) {
            double[] a = dots.get(i - 1);
            double[] b = dots.get(i);
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double dz = b[2] - a[2];
            assertEquals(0.6D, Math.sqrt(dx * dx + dy * dy + dz * dz), 0.02D,
                    "los puntos " + (i - 1) + " y " + i + " no estan a un paso");
        }
    }

@Test
    @DisplayName("a long shot is not truncated by the vertex cap")
    void theCapDoesNotCutTheLine() {
        // **El otro corte de la linea larga.** Con el alcance nuevo, un tiro de 256 bloques y
        // separacion de 0,5 pide mas vertices que el tope. La version anterior llenaba el tope y
        // saltaba recta hasta el impacto; ahora el paso crece lo justo y el ultimo tramo mide lo
        // mismo que los demas. (o_o)
        double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 3.2D, 1.0D, 0.0D, 160);
        double[] out = new double[TrajectoryRules.MAX_POINTS * 3];
        int cap = 64;
        int count = TrajectoryRules.resample(path, 160, 0.15D,
                path[160][0], path[160][1], path[160][2], out, cap);
        assertEquals(cap, count, "el tope de vertices no se respeta");
        double walked = 0.0D;
        for (int i = 1; i <= 160; i++) {
            double dx = path[i][0] - path[i - 1][0];
            double dy = path[i][1] - path[i - 1][1];
            double dz = path[i][2] - path[i - 1][2];
            walked += Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        double maxStep = walked / (double) (cap - 1) + 0.05D;
        for (int i = 1; i < count; i++) {
            double dx = out[i * 3] - out[(i - 1) * 3];
            double dy = out[i * 3 + 1] - out[(i - 1) * 3 + 1];
            double dz = out[i * 3 + 2] - out[(i - 1) * 3 + 2];
            double step = Math.sqrt(dx * dx + dy * dy + dz * dz);
            assertTrue(step <= maxStep,
                    "el tramo " + i + " mide " + step + ": el tope corto la parabola");
        }
    }

@Test
    @DisplayName("the simulation lasts long enough to reach the maximum, at any angle")
    void theSimulationReachesTheMaximum() {
        // **El bug que este test cierra.** `ticksFor` contaba `maxBlocks / velocidad + 8` como si
        // la flecha no frenara; el tiro vertical es el que mas tarda en alejarse, asi que a 45
        // grados la linea moria 4 bloques antes del maximo y a 75 grados, 12. El dueno lo ve como
        // "se corta". (o_o)
        int maxBlocks = 96;
        int ticks = TrajectoryRules.ticksFor(3.75D, maxBlocks);
        for (int angle = 0; angle <= 90; angle += 15) {
            double rad = Math.toRadians(angle);
            double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D,
                    3.75D * Math.cos(rad), 3.75D * Math.sin(rad), 0.0D, ticks);
            double furthest = 0.0D;
            for (int t = 0; t <= ticks; t++) {
                furthest = Math.max(furthest, Math.hypot(path[t][0], path[t][1]));
            }
            assertTrue(furthest >= maxBlocks - 0.5D,
                    "a " + angle + " grados la linea se queda en " + furthest
                            + " bloques: el maximo configurado no se alcanza");
        }
    }

@Test
    @DisplayName("the path can be written into a reusable buffer, and it is the same path")
    void thePathFillsAReusableBuffer() {
        // **Por frame, sin basura.** El preview simula en cada frame; devolver un `double[][]`
        // nuevo cada vez es un array de arrays a 60 Hz. El buffer tiene que dar la MISMA parabola,
        // o la linea dibujada deja de ser la flecha. (⌒‿⌒)
        double[][] buffer = new double[64][3];
        double[][] reused = TrajectoryRules.path(1.0D, 2.0D, 3.0D, 1.5D, 0.5D, -0.5D, 40, buffer);
        double[][] fresh = TrajectoryRules.path(1.0D, 2.0D, 3.0D, 1.5D, 0.5D, -0.5D, 40);
        assertSame(buffer, reused, "el buffer no se reutiliza: vuelve la basura por frame");
        for (int t = 0; t <= 40; t++) {
            assertEquals(fresh[t][0], reused[t][0], EPS, "fila " + t + " X");
            assertEquals(fresh[t][1], reused[t][1], EPS, "fila " + t + " Y");
            assertEquals(fresh[t][2], reused[t][2], EPS, "fila " + t + " Z");
        }
        // Un buffer chico no revienta: cae a la version que reserva.
        double[][] tiny = new double[2][3];
        assertEquals(41, TrajectoryRules.path(0, 0, 0, 1, 0, 0, 40, tiny).length,
                "un buffer chico no puede truncar la simulacion en silencio");
    }
}
