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
    @DisplayName("the path moves, drags and falls in vanilla's order")
    void thePathIsVanillas() {
        // Mover con la velocidad del tick, DESPUES escalarla por 0.99 y restarle 0.05 de
        // gravedad: es el orden de `AbstractArrow#tick`. Con el orden invertido la flecha cae
        // un poco antes y el disco se adelanta, y eso es lo que este test impide.
        double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 1.0D, 0.0D, 0.0D, 2);
        assertEquals(3, path.length, "origen mas un punto por tick");
        assertEquals(1.0D, path[1][0], EPS, "el primer tick usa la velocidad intacta");
        assertEquals(0.0D, path[1][1], EPS, "y todavia no cayo: la gravedad se aplica despues");
        assertEquals(1.99D, path[2][0], EPS, "el segundo ya viene escalado por 0.99");
        assertEquals(-0.05D, path[2][1], EPS, "y con un tick de gravedad");
    }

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
    @DisplayName("the line is written into a reusable array, from the origin to the end")
    void theLineIsWrittenInPlace() {
        // **Sin listas por frame.** `resample` llena un array que el renderer reutiliza; el
        // primer vertice es el origen, el ultimo es el final pedido aunque el remuestreo no caiga
        // justo ahi, y el tope se respeta. (^_^)
        double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 1.5D, 0.0D, 0.0D, 20);
        double[] out = new double[TrajectoryRules.MAX_POINTS * 3];
        int last = 20;
        int count = TrajectoryRules.resample(path, last, 0.5D,
                path[last][0], path[last][1], path[last][2], out, TrajectoryRules.MAX_POINTS);
        assertTrue(count >= 3);
        assertEquals(0.0D, out[0], EPS, "el primer vertice es el origen");
        assertEquals(path[last][0], out[(count - 1) * 3], EPS,
                "el ultimo vertice es el final, no el ultimo remuestreo");
        assertEquals(path[last][2], out[(count - 1) * 3 + 2], EPS);

        // El tope es duro y no desborda.
        int capped = TrajectoryRules.resample(path, last, 0.01D,
                path[last][0], path[last][1], path[last][2], out, 8);
        assertEquals(8, capped, "el tope de vertices no se pasa");
        assertEquals(path[last][0], out[7 * 3], EPS, "y el final sigue siendo el final");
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
    @DisplayName("the cloud is capped, whatever the spacing asks for")
    void theCloudIsCapped() {
        double[][] path = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 2.0D, 0.0D, 0.0D, 200);
        List<double[]> dots = TrajectoryRules.dots(path, path.length - 1, 0.05D, 40);
        assertEquals(40, dots.size(), "el tope es duro: mas puntos que el maximo no se dibujan");
    }

    @Test
    @DisplayName("a degenerate path gives no dots instead of throwing")
    void brokenPathsAreQuiet() {
        assertTrue(TrajectoryRules.dots(null, 0, 0.6D, 96).isEmpty());
        assertTrue(TrajectoryRules.dots(new double[][]{{0, 0, 0}}, 0, 0.6D, 96).isEmpty());
        assertTrue(TrajectoryRules.dots(
                TrajectoryRules.path(0, 0, 0, 1, 0, 0, 4), 4, 0.0D, 96).isEmpty(),
                "una separacion de cero seria un bucle infinito");
    }

    @Test
    @DisplayName("the ring is the real spread of Projectile#shoot, at the impact distance")
    void theRingIsTheUncertainty() {
        // La cuenta sale del numero de vanila: `0.0075 * inaccuracy` radianes de desviacion
        // tipica, dos sigmas, y nunca menos de un anillo visible.
        assertEquals(TrajectoryRules.MIN_RING_RADIUS, TrajectoryRules.spreadRadius(20.0D, 0.0F),
                EPS, "a carga plena el inaccuracy es cero: un punto, no un globo");
        assertEquals(0.15D, TrajectoryRules.spreadRadius(10.0D, 1.0F), EPS,
                "10 bloques con inaccuracy 1: 10 * 0.0075 * 2");
        assertEquals(TrajectoryRules.MIN_RING_RADIUS, TrajectoryRules.spreadRadius(0.0D, 6.0F),
                EPS, "a quemarropa no hay distancia donde abrirse");
        assertTrue(TrajectoryRules.spreadRadius(20.0D, 6.0F)
                        > TrajectoryRules.spreadRadius(20.0D, 3.0F),
                "y crece con el inaccuracy: casi sin tensar el anillo es mas grande");
        assertEquals(TrajectoryRules.spreadRadius(20.0D, 0.0F),
                TrajectoryRules.spreadRadius(20.0D, -5.0F), EPS,
                "un inaccuracy negativo no encoge el anillo por debajo del minimo");
    }

    @Test
    @DisplayName("the bow's minimum power is the one vanilla refuses below")
    void theMinimumPowerIsVanillas() {
        // `BowItem#releaseUsing` es `if (!((double)f < 0.1))`: debajo de 0.1 no hay flecha.
        assertFalse(TrajectoryRules.canFire(0.0F));
        assertFalse(TrajectoryRules.canFire(0.099F));
        assertTrue(TrajectoryRules.canFire(0.1F));
        assertTrue(TrajectoryRules.canFire(1.0F));
    }

    @Test
    @DisplayName("the speed is the bow's 3.0 times the rework's factor")
    void theSpeedIsTheBowsOwn() {
        assertEquals(3.0D, TrajectoryRules.arrowSpeed(1.0F, 1.0F), EPS);
        assertEquals(3.75D, TrajectoryRules.arrowSpeed(1.0F, 1.25F), EPS,
                "a carga plena y el rework encendido: 3.0 x 1.25");
        assertEquals(1.875D, TrajectoryRules.arrowSpeed(0.5F, 1.25F), EPS);
        assertEquals(0.0D, TrajectoryRules.arrowSpeed(-1.0F, 1.25F), EPS,
                "una potencia negativa no produce una flecha hacia atras");
    }

    @Test
    @DisplayName("the simulation has a ceiling")
    void theSimulationHasACeiling() {
        assertTrue(TrajectoryRules.ticksFor(3.75D, 48) >= 12);
        assertTrue(TrajectoryRules.ticksFor(0.0D, 128) <= TrajectoryRules.MAX_TICKS,
                "sin velocidad la cuenta no puede explotar");
        assertTrue(TrajectoryRules.ticksFor(3.75D, 128) <= TrajectoryRules.MAX_TICKS,
                "un alcance grande tampoco pasa del techo");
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

    @Test
    @DisplayName("the Mungus shell falls with its own gravity, not the arrow's")
    void theShellFallsWithItsOwnGravity() {
        // **Los numeros de `MungusShell`, no los de la flecha.** La bola de Mungus usa el arrastre
        // de la flecha pero una gravedad de 0,004: un preview con 0,05 dibujaria una caida que el
        // disparo no hace. (o_o)
        double[][] buffer = new double[41][3];
        double[][] arrow = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.85D, 40);
        double[][] shell = TrajectoryRules.path(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.85D, 40,
                0.99D, 0.004D, buffer);
        assertEquals(arrow[40][2], shell[40][2], EPS, "el arrastre es el mismo: el avance no cambia");
        assertTrue(shell[40][1] > arrow[40][1],
                "la bola tiene que caer MENOS que una flecha lanzada igual");
        assertTrue(TrajectoryRules.ticksFor(0.85D, 96, 0.4D) >= TrajectoryRules.ticksFor(0.85D, 96),
                "una caida mas lenta necesita mas ticks para el mismo alcance");
    }

    @Test
    @DisplayName("the line is refreshed on a clock, not per frame")
    void theLineIsRefreshedOnAClock() {
        // El plan lo pide y el reactor ya pago lo contrario: la simulacion corre cada N ticks y
        // se cachea, y el renderer solo dibuja lo cacheado. Un refresco de cero seria simular por
        // frame; uno muy grande se veria como un slideshow. (o_O)
        assertTrue(TrajectoryRules.UPDATE_TICKS >= 1);
        assertTrue(TrajectoryRules.UPDATE_TICKS <= 5);
    }
}
