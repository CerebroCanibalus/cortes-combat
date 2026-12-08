package com.cortes.combat.ranged;

import java.util.ArrayList;
import java.util.List;

/**
 * La fisica de la flecha y la forma de la linea, en JVM pelada.
 *
 * <p><b>Los cuatro numeros no son inventados: son los de vanilla.</b> En 1.21.1 una flecha se
 * mueve con su velocidad, despues la escala por {@code 0.99} y le suma {@code -0.05} de gravedad
 * por tick ({@code AbstractArrow#tick} y {@code getDefaultGravity}, leidos de las fuentes). El
 * arco la lanza a {@code potencia * 3.0} ({@code BowItem#releaseUsing}) y el rework la multiplica
 * por su factor de velocidad. Una vista previa que usara otros numeros seria una promesa que el
 * server no cumple, que es exactamente lo que este widget existe para evitar. (o_o)</p>
 *
 * <p><b>La deriva del jugador tambien cuenta.</b> {@code Projectile#shootFromRotation} le suma al
 * vector del tiro el {@code getKnownMovement()} del tirador (la componente vertical solo si no
 * esta en el piso), asi que corriendo la flecha sale torcida. El cliente hace la misma suma, y
 * por eso el preview de un jugador que corre apunta a donde va a ir de verdad.</p>
 *
 * <p><b>La dispersion es el radio del anillo, no un error del path.</b> El path es el tiro
 * perfecto; lo que la carga incompleta quita es precision, y eso se dibuja como un anillo que
 * crece. Un path dibujado con ruido seria una linea que tiembla y no ensena nada. (^_^)</p>
 */
public final class TrajectoryRules {

    /** {@code AbstractArrow#tick}: la velocidad se escala por esto cada tick. */
    public static final double DRAG = 0.99D;

    /** {@code AbstractArrow#getDefaultGravity}: restado de la Y cada tick. */
    public static final double GRAVITY = 0.05D;

    /** {@code BowItem#releaseUsing}: {@code f * 3.0F} con {@code f} la potencia. */
    public static final double BOW_SPEED = 3.0D;

    /** Debajo de esto el arco no dispara ({@code if (!((double)f < 0.1))}). */
    public static final float MIN_POWER = 0.1F;

    /**
     * La velocidad terminal de la flecha: {@code GRAVITY / (1 - DRAG)} = 5 bloques por tick.
     *
     * <p>Es la consecuencia de frenar la velocidad y restar gravedad cada tick: el cociente
     * converge ahi. Sirve para contar cuantos ticks tarda el tiro mas lento en alejarse. (o_o)</p>
     */
    public static final double TERMINAL_SPEED = GRAVITY / (1.0D - DRAG);

    /**
     * Tope de ticks simulados. <b>Trescientos veinte y no ciento sesenta.</b> El arco reworkeado
     * sale a 3,75 bloques por tick y el alcance configurado llega a 512: a esa distancia la cuenta
     * de {@link #ticksFor} pide mas de 160 ticks, y el techo de antes cortaba la parabola antes de
     * que tocara el piso. El array del buffer son 321 filas, nada. (o_o)
     */
    public static final int MAX_TICKS = 320;

    /**
     * Tope de vertices por linea. <b>Mil veinticuatro y no doscientos cincuenta y seis.</b> Un
     * tiro de 256 bloques con separacion de 0,5 pide mas de quinientos vertices; con el tope viejo
     * la linea se cortaba a los 128 bloques y saltaba recta hasta el final. (o_o)
     */
    public static final int MAX_POINTS = 1024;

    /** Cada cuantos ticks se rehace la linea. Dos: mas lento se ve como un slideshow. */
    public static final int UPDATE_TICKS = 2;

    /**
     * {@code Projectile#shoot}: la desviacion angular por unidad de {@code inaccuracy}.
     *
     * <p>La direccion normalizada recibe {@code nextGaussian() * 0.0075 * inaccuracy} en cada eje
     * y despues se renormaliza, asi que la desviacion tipica es de {@code 0.0075 * inaccuracy}
     * radianes. Es el numero de vanilla, leido de la fuente, y el que convierte un
     * {@code inaccuracy} en un radio en bloques. (o_o)</p>
     */
    public static final double SPREAD_PER_INACCURACY = 0.0075D;

    /** Radio minimo del anillo: un tiro perfecto igual marca un punto visible. */
    public static final double MIN_RING_RADIUS = 0.12D;

    /** Cuantas sigmas cubre el anillo. Dos: casi todo el tiro posible, sin volverse un globo. */
    public static final double RING_SIGMAS = 2.0D;

    private TrajectoryRules() {
    }

    /** Si el arma puede disparar: debajo del 10% el arco de vanilla no lanza nada. */
    public static boolean canFire(float power) {
        return power >= MIN_POWER;
    }

    /** La velocidad inicial de la flecha: potencia del arco por el factor del rework. */
    public static double arrowSpeed(float power, float speedScale) {
        return BOW_SPEED * Math.max(0.0F, power) * Math.max(0.0F, speedScale);
    }

    /**
     * El radio del anillo de impacto, en bloques: <b>la incertidumbre del tiro</b>.
     *
     * <p>Sale de la desviacion real de {@code Projectile#shoot} a la distancia del impacto:
     * {@code distancia * 0.0075 * inaccuracy * 2}. A carga plena el {@code inaccuracy} es cero y
     * queda el minimo visible; casi sin tensar el numero crece con el cuadrado. (^_^)</p>
     *
     * @param distance   distancia recorrida hasta el impacto, en bloques
     * @param inaccuracy el valor que se le pasa a {@code Projectile#shoot}
     */
    public static double spreadRadius(double distance, float inaccuracy) {
        double sigma = Math.max(0.0D, distance) * SPREAD_PER_INACCURACY * Math.max(0.0F, inaccuracy);
        return Math.max(MIN_RING_RADIUS, sigma * RING_SIGMAS);
    }

    /**
     * Las posiciones de la flecha, una por tick.
     *
     * <p>El primer elemento es el origen. Cada paso se mueve con la velocidad actual y DESPUES la
     * escala y le suma la gravedad, que es el orden de {@code AbstractArrow#tick}: mover primero
     * con lo que habia al empezar el tick, y dejarlo listo para el siguiente. (⌒‿⌒)</p>
     *
     * @param ticks cuantos pasos simular
     * @return {@code ticks + 1} filas de {@code {x, y, z}}
     */
    public static double[][] path(double x, double y, double z,
                                  double vx, double vy, double vz, int ticks) {
        return path(x, y, z, vx, vy, vz, ticks,
                new double[Math.max(0, ticks) + 1][3]);
    }

    /**
     * La misma simulacion, escrita en un buffer que el llamador reutiliza.
     *
     * <p><b>Por frame, sin basura.</b> El preview reconstruye la linea en cada frame, y devolver
     * un {@code double[][]} nuevo cada vez es un array de arrays a 60 Hz. El buffer tiene que
     * tener al menos {@code ticks + 1} filas; el llamador recorre solo {@code ticks} pasos, porque
     * las filas de mas conservan el valor de la corrida anterior. (o_o)</p>
     */
    public static double[][] path(double x, double y, double z,
                                  double vx, double vy, double vz, int ticks,
                                  double[][] out) {
        return path(x, y, z, vx, vy, vz, ticks, DRAG, GRAVITY, out);
    }

    /**
     * La misma parabola con <b>otro arrastre y otra gravedad</b>, para el proyectil de Mungus.
     *
     * <p>El Firestone enorme no vuela como una flecha: {@code MungusShell} usa la inercia de la
     * flecha (0,99) pero una gravedad de 0,004, un tercio de la caida que tenia. Una vista previa
     * que usara 0,05 dibujaria un arco que el disparo no hace, y el dueno ya pago una vez un
     * preview que mentia sobre la caida. (o_o)</p>
     */
    public static double[][] path(double x, double y, double z,
                                  double vx, double vy, double vz, int ticks,
                                  double drag, double gravity, double[][] out) {
        int steps = Math.max(0, ticks);
        if (out == null || out.length <= steps || out[0] == null || out[0].length < 3) {
            return path(x, y, z, vx, vy, vz, ticks);
        }
        double dragSafe = Math.max(0.0D, drag);
        out[0][0] = x;
        out[0][1] = y;
        out[0][2] = z;
        for (int t = 1; t <= steps; t++) {
            x += vx;
            y += vy;
            z += vz;
            vx *= dragSafe;
            vy = vy * dragSafe - gravity;
            vz *= dragSafe;
            out[t][0] = x;
            out[t][1] = y;
            out[t][2] = z;
        }
        return out;
    }

    /**
     * Los vertices de la linea, escritos en un array reutilizado: origen, uno cada
     * {@code spacing} bloques y el final.
     *
     * <p><b>Sin listas, porque esto corre por frame.</b> La version anterior devolvia una
     * {@code List<double[]>} cada dos ticks; con la linea por frame eso seria basura a 60 Hz. Aca
     * se llena un array que el llamador reutiliza y se devuelve cuantos vertices se escribieron.
     * El primer vertice es el origen y el ultimo es el final pedido, aunque el remuestreo no caiga
     * justo ahi: la linea tiene que terminar donde termina el tiro. (^_^)</p>
     *
     * @param path      lo que devuelve {@link #path}
     * @param upto      ultimo indice a recorrer (el impacto o el alcance)
     * @param spacing   separacion en bloques
     * @param endX      X del vertice final (el impacto o el ultimo punto)
     * @param endY      Y del vertice final
     * @param endZ      Z del vertice final
     * @param out       array de {@code maxPoints * 3} doubles, reutilizado
     * @param maxPoints tope de vertices
     * @return cuantos vertices se escribieron
     */
    public static int resample(double[][] path, int upto, double spacing,
                               double endX, double endY, double endZ,
                               double[] out, int maxPoints) {
        if (path == null || path.length < 2 || out == null || maxPoints < 2
                || out.length < maxPoints * 3) {
            return 0;
        }
        int count = 0;
        out[0] = path[0][0];
        out[1] = path[0][1];
        out[2] = path[0][2];
        count = 1;

        int last = Math.min(upto, path.length - 1);
        // **Un paso que siempre entra en el tope.** Si la separacion pedida llenara `maxPoints`
        // antes del final, la version anterior cortaba el remuestreo y agregaba el impacto: un
        // tramo recto de decenas de bloques que no era la parabola. Ahora el paso crece lo justo
        // para que el recorrido entero quepa, asi que la linea llega al final sin huecos. (o_o)
        double step = Math.max(1.0E-4D, spacing);
        double total = 0.0D;
        for (int i = 1; i <= last; i++) {
            double sx = path[i][0] - path[i - 1][0];
            double sy = path[i][1] - path[i - 1][1];
            double sz = path[i][2] - path[i - 1][2];
            total += Math.sqrt(sx * sx + sy * sy + sz * sz);
        }
        if (total > 0.0D) {
            step = Math.max(step, total / (double) (maxPoints - 1));
        }
        double next = step;
        double walked = 0.0D;
        for (int i = 1; i <= last && count < maxPoints - 1; i++) {
            double ax = path[i - 1][0];
            double ay = path[i - 1][1];
            double az = path[i - 1][2];
            double dx = path[i][0] - ax;
            double dy = path[i][1] - ay;
            double dz = path[i][2] - az;
            double segment = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (segment <= 1.0E-9D) {
                continue;
            }
            double before = walked;
            walked += segment;
            while (next <= walked && count < maxPoints - 1) {
                double f = (next - before) / segment;
                out[count * 3] = ax + dx * f;
                out[count * 3 + 1] = ay + dy * f;
                out[count * 3 + 2] = az + dz * f;
                count++;
                next += step;
            }
        }
        // El final, siempre: sin esto la linea se queda corta cuando el remuestreo no cae justo.
        out[count * 3] = endX;
        out[count * 3 + 1] = endY;
        out[count * 3 + 2] = endZ;
        count++;
        return count;
    }

    /**
     * Devuelve los vertices como lista. Es la version comoda, para tests y para cualquier llamador
     * que no este en el camino caliente; el preview usa {@link #resample}. (o_o)
     */
    public static List<double[]> dots(double[][] path, int upto, double spacing, int maxPoints) {
        List<double[]> out = new ArrayList<>();
        if (path == null || path.length < 2 || spacing <= 0.0D || maxPoints <= 0) {
            return out;
        }
        int last = Math.min(upto, path.length - 1);
        double next = spacing;
        double walked = 0.0D;
        for (int i = 1; i <= last && out.size() < maxPoints; i++) {
            double[] a = path[i - 1];
            double[] b = path[i];
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double dz = b[2] - a[2];
            double segment = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (segment <= 1.0E-9D) {
                continue;
            }
            double before = walked;
            walked += segment;
            while (next <= walked && out.size() < maxPoints) {
                double f = (next - before) / segment;
                out.add(new double[]{a[0] + dx * f, a[1] + dy * f, a[2] + dz * f});
                next += spacing;
            }
        }
        return out;
    }

    /**
     * Cuantos ticks simular para un alcance dado, con un techo.
     *
     * <p><b>El tiro que mas tarda en alejarse es el vertical</b>, no el horizontal: sube mientras
     * la gravedad le come la velocidad y despues cae a la terminal. La version anterior contaba
     * {@code maxBlocks / velocidad + 8} como si la flecha no frenara, y a 45 grados la linea moria
     * cuatro bloques antes del maximo (doce a 75). La cuenta de aca es el caso vertical, o sea un
     * techo para cualquier angulo: sobra siempre, y lo que sobra lo corta el primer bloque o el
     * propio alcance. (o_o)</p>
     */
    public static int ticksFor(double speed, int maxBlocks) {
        return ticksFor(speed, maxBlocks, TERMINAL_SPEED);
    }

    /** Lo mismo con la velocidad terminal del proyectil: Mungus cae mucho mas despacio. */
    public static int ticksFor(double speed, int maxBlocks, double terminalSpeed) {
        double v = Math.max(0.0D, speed);
        double terminal = Math.max(0.05D, terminalSpeed);
        // Ticks hasta que la velocidad vertical se anula: `v * r^n == terminal * (1 - r^n)`.
        double up = Math.log(terminal / (v + terminal)) / Math.log(DRAG);
        int needed = (int) Math.ceil(Math.max(0.0D, up)
                + Math.max(1, maxBlocks) / terminal) + 8;
        return Math.max(12, Math.min(MAX_TICKS, needed));
    }
}
