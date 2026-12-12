package com.cortes.combat.warden;

/**
 * Los tiempos, las condiciones y la medicion de la excavacion para alcanzar. (o_o)
 *
 * <p><b>El pathfinding de Minecraft NO sirve como fuente de verdad.</b> Cuando no puede llegar,
 * {@code MoveToTargetSink} no se detiene: agarra un camino PARCIAL o un punto random de
 * {@code DefaultRandomPos} y el Warden sigue caminando alrededor. Y {@code canReach()} es una
 * propiedad del GRAFO, no del cuerpo: el evaluador acepta saltos de {@code max(1.125, maxUpStep)} y
 * asume que el mob recorre la ruta, asi que un techo bajo, una valla o una multitud dejan
 * {@code CANT_REACH_WALK_TARGET_SINCE} sin escribir. Por eso el disparo se apoya en dos verdades que
 * no dependen del pathfinder:</p>
 *
 * <ul>
 *   <li><b>La fisica</b>: un mob de paso 1.125 no sube dos bloques. Si el objetivo esta dos o mas
 *       arriba y a diez o menos en horizontal, no se llega, diga lo que diga el grafo. Es el techo
 *       del playtest.</li>
 *   <li><b>La medicion</b>: si en cinco segundos la distancia 3D no mejoro un bloque, el Warden no
 *       esta progresando. Se mide contra una referencia local que se corre cuando el objetivo se
 *       aleja, no contra un "mejor historico": si no, un jugador que kitea y se para dejaria el
 *       minimo viejo clavado para siempre.</li>
 * </ul>
 *
 * <p>El pathfinder queda como <b>pista</b> (adelanta la decision cuando funciona) y el cuerpo
 * trabado ({@code isStuck}) como red para lo unico que la distancia no ve: un camino valido que la
 * entidad no puede recorrer.</p>
 *
 * <p><b>La contra es moverse.</b> El punto de salida se calcula con la posicion de hace
 * {@link #AIM_LAG_TICKS} ticks, como el resto de las habilidades: un jugador que se mueve deja
 * atras el punto y esquiva; uno que se queda quieto lo tiene encima. Y nunca emerge en el bloque del
 * jugador ni por debajo de sus pies: se exige {@link #EMERGE_MIN_BLOCKS} de separacion horizontal y
 * el nivel de sus pies como piso. (^_^)</p>
 */
public final class WardenDig {

    /** Ticks seguidos de evidencia del pathfinder antes de decidir excavar (80 = 4 s). (o_o) */
    public static final int WARMUP_TICKS = 80;

    /** Ticks de evidencia FISICA (dos bloques de desnivel) antes de excavar (20 = 1 s). (o_o) */
    public static final int HARD_WARMUP_TICKS = 20;

    /** Ticks de gracia al abrir la fase 2: el rugido de apertura manda y no hay excavacion. (o_o) */
    public static final int OPENING_GRACE_TICKS = 100;

    /** Ticks que tarda en hundirse: el aviso visible. (o_o) */
    public static final int SINK_TICKS = 30;

    /** Ticks que tarda en salir del suelo. (o_o) */
    public static final int EMERGE_TICKS = 20;

    /**
     * Ticks que viaja bajo tierra (16 = 0,8 s). (o_o)
     *
     * <p><b>Es el tramo en el que no existe para el jugador y el jugador no existe para el.</b> Sin
     * el, el teletransporte era instantaneo al terminar de hundirse y no habia nada que ver. (o_o)</p>
     */
    public static final int TRAVEL_TICKS = 16;

    /**
     * Ticks plantado despues de emerger, sin poder atacar (20 = 1 s). (o_o)
     *
     * <p><b>Es la mitad de la regla "solo ataca fuera de la tierra".</b> La otra mitad es que la
     * excavacion entera devuelve sin elegir ataque. (o_o)</p>
     */
    public static final int EMERGE_RECOVERY_TICKS = 20;

    /** Ticks de observacion sin progreso real antes de considerar inalcanzable (100 = 5 s). (o_o) */
    public static final int PROGRESS_WINDOW_TICKS = 100;

    /** Mejora minima de la distancia 3D que cuenta como progreso, en bloques. (o_o) */
    public static final double PROGRESS_BLOCKS = 1.0D;

    /**
     * El desnivel que ya no se resuelve caminando, en bloques. (o_o)
     *
     * <p><b>Es fisica, no opinion.</b> Un mob sube un bloque (paso 1.125); dos es una pared, un techo
     * o un pilar. El pathfinder puede creer que hay ruta y el cuerpo no llegar nunca. (o_o)</p>
     */
    public static final double VERTICAL_REACH = 2.0D;

    /**
     * A que distancia horizontal el desnivel todavia importa (10 bloques). (o_o)
     *
     * <p><b>Sin esto, un cerro a treinta bloques dispararia una excavacion.</b> Lejos, primero se
     * camina hasta la base; el desnivel decide cuando ya esta pegado. (o_o)</p>
     */
    public static final double VERTICAL_NEAR_BLOCKS = 10.0D;

    /**
     * Mas cerca que esto (horizontal) el objetivo ya esta a tiro: no hay nada que excavar. (o_o)
     *
     * <p><b>Ocho bloques en horizontal, no en 3D.</b> Medir 3D dejaba afuera al jugador en un techo
     * a cuatro o cinco bloques: horizontalmente esta encima y el golpe no llega. Ese caso lo cubre
     * la excepcion del desnivel. (o_o)</p>
     */
    public static final double MIN_BLOCKS = 8.0D;

    /** Ticks de fuga sostenida antes de perseguir al que se aleja (40 = 2 s). (o_o) */
    public static final int CHASE_WARMUP_TICKS = 40;

    /**
     * Ticks de retraso con los que se calcula el punto de salida (10 = 0,5 s). (o_o)
     *
     * <p><b>Es el mismo principio que las habilidades.</b> Se emerge donde el jugador estaba hace
     * medio segundo, no donde esta: moverse deja atras el punto, quedarse quieto lo pone encima.
     * (o_o)</p>
     */
    public static final int AIM_LAG_TICKS = 10;

    /** Separacion horizontal minima entre el punto de salida y el jugador actual. (o_o) */
    public static final double EMERGE_MIN_BLOCKS = 1.0D;

    /** La altura maxima que se prueba al buscar donde salir, en bloques. (o_o) */
    public static final int MAX_LIFT = 2;

    /** Ticks de enfriamiento cuando el jugador es inalcanzable (5 s). (o_o) */
    public static final int QUICK_COOLDOWN_TICKS = 100;

    /**
     * El presupuesto de una excavacion entera, con margen: <b>el perro guardian</b>. (o_o)
     *
     * <p><b>Se cobra en ticks del MUNDO y viaja en el NBT.</b> Hundirse, viajar y salir suman 66;
     * con cuarenta de margen, cualquier tramo que se pierda (chunk guardado, motor bloqueado, una
     * pose de vanilla que tape el tick) queda cubierto: al vencer, {@code WardenEngine#tick} saca
     * al jefe a la superficie aunque no sepa en que tramo estaba. (o_o)</p>
     */
    public static final int DIG_DEADLINE_TICKS = SINK_TICKS + TRAVEL_TICKS + EMERGE_TICKS + 40;

    /**
     * Si el plazo de la excavacion ya vencio: <b>hay que sacarlo de la tierra</b>. (o_o)
     *
     * <p>Cero es "no esta excavando"; nunca vence. (o_o)</p>
     */
    public static boolean earthExpired(long until, long now) {
        return until != 0L && now >= until;
    }

    private WardenDig() {
    }

    /**
     * La referencia local de distancia y los ticks sin moverla. (o_o)
     *
     * <p><b>No es el mejor historico.</b> {@code refCm} se corre cuando la distancia mejora un
     * bloque o cuando el objetivo se aleja un bloque; {@code flat} cuenta los ticks en los que no
     * paso ninguna de las dos. Asi, kiteo + freno reinicia la ventana y no deja un minimo viejo
     * clavado. (o_o)</p>
     */
    public record Progress(int refCm, int flat) {

        /** Sin muestra todavia. (o_o) */
        public static final Progress NONE = new Progress(-1, 0);
    }

    /**
     * La muestra del proximo tick: <b>la distancia de referencia y los ticks quietos</b>. (o_o)
     *
     * <p>{@code refCm < 0} es "sin muestra": se arranca con la distancia actual. Despues, un cambio
     * de un bloque para arriba o para abajo reinicia; lo de adentro acumula. (o_o)</p>
     */
    public static Progress track(Progress progress, double distance) {
        int cm = (int) Math.round(Math.max(0.0D, distance) * 100.0D);
        if (progress.refCm() < 0) {
            return new Progress(cm, 0);
        }
        if (Math.abs(cm - progress.refCm()) >= (int) (PROGRESS_BLOCKS * 100.0D)) {
            return new Progress(cm, 0);
        }
        return new Progress(progress.refCm(), Math.min(progress.flat() + 1, 20_000));
    }

    /** Si la ventana ya paso sin un solo bloque de progreso. (o_o) */
    public static boolean noProgress(Progress progress) {
        return progress.flat() >= PROGRESS_WINDOW_TICKS;
    }

    /**
     * Si el desnivel es, por si solo, la prueba de que no se llega. (o_o)
     *
     * <p><b>Dos bloques arriba y diez o menos de distancia horizontal.</b> Lejos es un cerro por el
     * que se camina; pegado es un techo. (o_o)</p>
     */
    public static boolean reachesByGap(double verticalGap, double horizontalDistance) {
        return verticalGap >= VERTICAL_REACH && horizontalDistance <= VERTICAL_NEAR_BLOCKS;
    }

    /**
     * Si toca excavar para ALCANZAR: <b>evidencia sostenida y nada mas que lo impida</b>. (o_o)
     *
     * <p><b>La evidencia fisica corre con su propio reloj.</b> El desnivel es certeza y se decide en
     * un segundo; la pista del pathfinder y el bloqueo del cuerpo piden los cuatro segundos del
     * aviso; la ventana sin progreso es su propio reloj de cinco segundos. (o_o)</p>
     */
    public static boolean shouldReach(int stuck, boolean hard, boolean soft, boolean noProgress,
                                      double horizontalDistance, double distance, int cooldown,
                                      double maxBlocks) {
        if (cooldown > 0 || distance > maxBlocks) {
            return false;
        }
        // **El piso es horizontal, con la excepcion del techo.** A tiro no hay nada que excavar. (o_o)
        if (horizontalDistance <= MIN_BLOCKS && !hard) {
            return false;
        }
        return (hard && stuck >= HARD_WARMUP_TICKS) || (soft && stuck >= WARMUP_TICKS) || noProgress;
    }

    /**
     * Si el jugador se esta separando de verdad. (o_o)
     *
     * <p>{@code approach} es la velocidad con la que crece la distancia: el producto punto entre la
     * direccion al jugador y su velocidad horizontal. Un costado da cero; caminar hacia el Warden da
     * negativo. El umbral filtra el temblor. (o_o)</p>
     */
    public static boolean separating(double horizontalSpeedSqr, double approach) {
        return horizontalSpeedSqr > 0.0025D && approach > 0.005D;
    }

    /** Los ticks de fuga del proximo tick: sube separandose, se limpia cuando deja de hacerlo. (o_o) */
    public static int nextFlee(int flee, boolean separating) {
        return separating ? Math.min(flee + 1, 20_000) : 0;
    }

    /**
     * Si toca excavar para PERSEGUIR al que se aleja. (o_o)
     *
     * <p><b>Su enfriamiento es largo a proposito</b>: perseguir no puede ser el estado normal, o el
     * jugador nunca tiene espacio para respirar. La distancia maxima es el techo duro: mas lejos que
     * eso se deja ir, que es como se abandona la zona de pelea. (o_o)</p>
     */
    public static boolean shouldChase(int flee, double distance, int chaseCooldown, double minBlocks,
                                      double maxBlocks) {
        return chaseCooldown <= 0 && flee >= CHASE_WARMUP_TICKS && distance >= minBlocks
                && distance <= maxBlocks;
    }

    /** El enfriamiento que le queda, <b>acortado si el jugador es inalcanzable</b>. (o_o) */
    public static int quickCooldown(int cooldown, boolean unreachable, int quick) {
        return unreachable && cooldown > quick ? quick : cooldown;
    }
}
