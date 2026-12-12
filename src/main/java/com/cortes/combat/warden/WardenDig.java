package com.cortes.combat.warden;

/**
 * Los tiempos y las condiciones de la excavacion para alcanzar, puros y a la vista. (o_o)
 *
 * <p><b>Los tiempos no son balance: son LECTURA.</b> Si el aviso dura menos de lo que tarda una
 * persona en reaccionar, el movimiento deja de ser esquivable y no hay numero de config que lo
 * arregle. Por eso viven aca, como la tabla de {@link WardenAttack}, y el TOML solo mueve el
 * enfriamiento y el radio de aparicion. (o_o)</p>
 *
 * <p><b>La contra es moverse.</b> El punto de salida se congela al empezar a hundirse: si el
 * jugador cambia de lugar durante el aviso, el Warden emerge donde estaba, no donde esta. El
 * enfriamiento convierte cada intento en una decision y no en un spam. (^_^)</p>
 *
 * <h2>Cuando NO se excava (el bug del playtest del 2026-12-10)</h2>
 *
 * <p>La version anterior medía "dos segundos quieto con el objetivo a mas de tres bloques" y eso lo
 * cumplia un jefe que acababa de abrir la pelea y todavia estaba decidiendo. Resultado: al empezar
 * la fase 2 se metia en la tierra y salia pegado al jugador, que se leyo como "me ataco desde el
 * piso". Ahora hacen falta <b>cuatro</b> condiciones mas, y cada una tapa un caso distinto:</p>
 *
 * <ul>
 *   <li><b>Sin linea de vista</b>: si lo ve, camina o salta. Excavar es para lo que no se alcanza
 *       caminando, no un atajo para acortar doce bloques al aire libre.</li>
 *   <li><b>Fuera de la ventana de enganche</b> (o sin vista): a distancia de ataque el problema es
 *       de punteria, no de travesia.</li>
 *   <li><b>Gracia de apertura</b>: los primeros cinco segundos de la fase 2 son del rugido.</li>
 *   <li><b>Recuperacion al salir</b>: un segundo plantado despues de emerger. El jefe sale, se
 *       levanta y RECIEN despues pelea; nunca pega con medio cuerpo todavia en el piso.</li>
 * </ul>
 */
public final class WardenDig {

    /** Ticks seguidos con el objetivo inalcanzable antes de decidir excavar (80 = 4 s). (o_o) */
    public static final int WARMUP_TICKS = 80;

    /**
     * Ticks de gracia al abrir la fase 2: el rugido de apertura manda y no hay excavacion. (o_o)
     *
     * <p>Se cobra en el enfriamiento que planta la transicion, asi que no necesita un campo nuevo
     * en el estado: es un reloj mas de los cuatro que ya viajan en {@code WardenPhase.Dig}.</p>
     */
    public static final int OPENING_GRACE_TICKS = 100;

    /** Ticks que tarda en hundirse: el aviso visible. (o_o) */
    public static final int SINK_TICKS = 30;

    /** Ticks que tarda en salir del suelo. (o_o) */
    public static final int EMERGE_TICKS = 20;

    /**
     * Ticks que viaja bajo tierra (16 = 0,8 s). (o_o)
     *
     * <p><b>Es el tramo en el que no existe para el jugador y el jugador no existe para el.</b> Sin
     * el, el teletransporte era instantaneo al terminar de hundirse y no habia nada que ver: solo
     * un jefe que desaparecia y aparecia pegado. Con el viaje, el jugador ve el suelo abrirse, tiene
     * un segundo para correr o prepararse, y el jefe reaparece donde estaba el objetivo CONGELADO.
     * (o_o)</p>
     */
    public static final int TRAVEL_TICKS = 16;

    /**
     * Ticks plantado despues de emerger, sin poder atacar (20 = 1 s). (o_o)
     *
     * <p><b>Es la mitad de la regla "solo ataca fuera de la tierra".</b> La otra mitad es que la
     * excavacion entera devuelve sin elegir ataque; esta evita que el primer golpe caiga en el
     * mismo suspiro en que el cuerpo termina de salir.</p>
     */
    public static final int EMERGE_RECOVERY_TICKS = 20;

    /**
     * Mas cerca que esto el objetivo ya esta a tiro: no hay nada que excavar. (o_o)
     *
     * <p>Ocho bloques y no tres: a tres el Warden esta a un paso y el teletransporte no resuelve
     * nada, solo roba el golpe basico.</p>
     */
    public static final double MIN_BLOCKS = 8.0D;

    /** La altura maxima que se prueba al buscar donde salir, en bloques. (o_o) */
    public static final int MAX_LIFT = 2;

    /**
     * El desnivel que ya no se resuelve caminando. (o_o)
     *
     * <p><b>Es lo que faltaba para el jugador en un techo.</b> Un mob sube un bloque de un salto;
     * mas que eso es una pared, una escalera o un techo, y el Warden se quedaba dando vueltas abajo
     * sin contar como atascado porque <em>se movia</em>. Con esto, estar arriba cuenta como no
     * llegar. (o_o)</p>
     */
    public static final double VERTICAL_REACH = 1.5D;

    /**
     * La velocidad horizontal por debajo de la cual el Warden se considera quieto, al cuadrado.
     * (0,02 bloques por tick: un Warden que camina, incluso con lentitud IV, esta por encima; uno
     * clavado contra un pilar esta en cero). (o_o)
     */
    public static final double STILL_SPEED_SQR = 0.0004D;

    private WardenDig() {
    }

    /**
     * Si el Warden no esta progresando: o la navegacion ya termino, o esta quieto con un objetivo
     * lejos, o el objetivo <b>esta en otro nivel</b>. (o_o)
     *
     * <p><b>La navegacion sola no alcanza y ese fue el bug del playtest.</b> Mientras persigue, el
     * brain vuelve a trazar el camino cada pocos ticks y {@code isDone()} casi nunca es cierto,
     * asi que el contador de atascado nunca subia y el Warden jamas excavaba: se quedaba pegando
     * contra la pared o el pilar. "Quieto" es la senal que si vale: un Warden que camina se mueve,
     * y uno que no puede llegar se queda clavado. (o_o)</p>
     *
     * <p><b>Y "quieto" no es la unica forma de no llegar.</b> Con el jugador en un techo el jefe
     * camina en circulos abajo: se mueve, la navegacion no esta terminada y el contador se
     * reiniciaba para siempre. El desnivel lo delata sin mirar la navegacion. (o_o)</p>
     */
    public static boolean blocked(boolean navigationDone, double horizontalSpeedSqr,
                                  double verticalGap) {
        return navigationDone || horizontalSpeedSqr < STILL_SPEED_SQR
                || verticalGap >= VERTICAL_REACH;
    }

    /**
     * Si toca empezar: atascado el tiempo justo, sin enfriamiento, lejos, <b>sin verlo</b> o
     * <b>fuera de la ventana de ataque</b>. (o_o)
     *
     * <p>Las dos ultimas son la diferencia entre "no puedo llegar" y "no quiero caminar": con el
     * jugador a la vista y a doce bloques el Warden camina o salta, no se hunde. Ver la cabecera de
     * la clase para el caso completo.</p>
     *
     * <p>{@code verticalGap} entra en las dos puertas: un jugador en un techo esta cerca en linea
     * recta (cuatro bloques) pero no se alcanza, y sin el desnivel la condicion de distancia lo
     * dejaba sin excavar. (o_o)</p>
     */
    public static boolean shouldStart(int stuck, boolean blocked, double distance, int cooldown,
                                      boolean lineOfSight, double engageMaxBlocks,
                                      double verticalGap) {
        boolean upThere = verticalGap >= VERTICAL_REACH;
        return cooldown <= 0 && (blocked || upThere) && stuck >= WARMUP_TICKS
                && (distance > MIN_BLOCKS || upThere)
                && (!lineOfSight || distance > engageMaxBlocks || upThere);
    }

    /**
     * El contador de atascado del proximo tick.
     *
     * <p><b>Solo cuenta lo que la navegacion no puede resolver.</b> Si el Warden esta progresando
     * o el objetivo esta al alcance, el contador se limpia: un Warden que camina no esta atascado,
     * y uno que llego tampoco. El desnivel cuenta como no llegar aunque se mueva. (o_o)</p>
     */
    public static int nextStuck(int stuck, boolean blocked, double distance, double verticalGap) {
        boolean upThere = verticalGap >= VERTICAL_REACH;
        boolean reachable = distance <= MIN_BLOCKS && !upThere;
        return (blocked || upThere) && !reachable ? stuck + 1 : 0;
    }

    /**
     * El enfriamiento que le queda, <b>acortado si el jugador es inalcanzable</b>. (o_o)
     *
     * <p><b>La excavacion es la respuesta a "el jugador corre y no lo alcanzo".</b> Si el jefe ya
     * esta atascado el tiempo del aviso, esperar dieciocho segundos de enfriamiento es dieciocho
     * segundos de un jefe que no puede hacer nada: se acorta a {@link #QUICK_COOLDOWN_TICKS}. El
     * tope sigue existiendo para que no sea un spam: cada intento cuesta un viaje a ciegas, que es
     * la ventana del jugador. (o_o)</p>
     */
    public static int cooldownWhenUnreachable(int cooldown, int stuck, int quick) {
        return stuck >= WARMUP_TICKS && cooldown > quick ? quick : cooldown;
    }

    /** Ticks de enfriamiento cuando el jugador es inalcanzable (5 s). (o_o) */
    public static final int QUICK_COOLDOWN_TICKS = 100;
}
