package com.cortes.combat.warden;

/**
 * Las reglas puras del Warden: cuanto sube el aggro, a que distancia cae el punto de interes, cual
 * es el umbral de fatiga y que ataque toca. (o_o)
 *
 * <p><b>Todo aca es aritmetica sin mundo</b>, para poder probarla en JVM pelada y para que el
 * handler solo lea y escriba: la decision de "cuanto" no depende de una entidad, y la de "cuando"
 * (que si depende del tick y del mundo) no vive aca. Es la misma division que {@code ConeMath} y
 * {@code AttackTiming} ya tienen. (^_^)</p>
 *
 * <p><b>Los numeros NO viven aca: viven en {@link WardenTuning}.</b> Antes eran constantes; se
 * pasaron al record configurable para que el {@code cortescombat-server.toml} los mueva sin
 * recompilar. Lo unico fijo en esta clase es la ESCALA (cien de aggro, cien de fatiga) y la forma de
 * las curvas. (o_o)</p>
 */
public final class WardenRules {

    /** El aggro se mide de cero a cien: cien dispara la fase 2. Escala, no numero de balance. (o_o) */
    public static final int AGGRO_MAX = 100;

    /** Radio en bloques en que el Warden siente el propio movimiento del jugador. (o_o) */
    public static final double FEEL_MOVE_RADIUS = 1.5D;

    /** El cuadrado del radio, para comparar distancias sin raiz. (o_o) */
    public static final double FEEL_MOVE_RADIUS_SQR = FEEL_MOVE_RADIUS * FEEL_MOVE_RADIUS;

    /** Amenaza por muestreo del movimiento propio: 34 x 3 = 102, tope 100 en unos 3 s. (o_o) */
    public static final int FEEL_MOVE_THREAT = 34;

    /**
     * A quien esta enojado el Warden, dado los dos medidores.
     *
     * <p><b>El de jugador pesa mas y por eso se lee primero.</b> Es el que dispara la pelea de jefe
     * y la musica, asi que un Warden con mobs encima y un jugador haciendo ruido sigue al jugador:
     * el ruido humano es la amenaza que el diseno quiere. Cero en los dos es {@link WardenAggro#NONE}.
     * (o_o)</p>
     */
    public static WardenAggro aggroKind(int playerAggro, int mobAggro) {
        if (playerAggro > 0) {
            return WardenAggro.PLAYER;
        }
        if (mobAggro > 0) {
            return WardenAggro.MOB;
        }
        return WardenAggro.NONE;
    }

    /** La fatiga se mide de cero a cien: al umbral, el Warden se agota. Escala. (o_o) */
    public static final int FATIGUE_MAX = 100;

    private WardenRules() {
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /** El aggro resultante de sumar ruido, con tope. (o_o) */
    public static int addAggro(int current, int gain) {
        return clamp(current + gain, 0, AGGRO_MAX);
    }

    /** El aggro resultante de un paso de silencio, con piso en cero. (o_o) */
    public static int decayAggro(int current, int decay) {
        return clamp(current - Math.max(0, decay), 0, AGGRO_MAX);
    }

    /** Si el Warden siente al jugador moverse por su cuenta a menos de 1.5 bloques. (o_o) */
    public static boolean feelsMovement(double distanceSqr, boolean selfMoving) {
        return selfMoving && distanceSqr < FEEL_MOVE_RADIUS_SQR;
    }

    /**
     * La distancia a la que cae el punto de interes, segun el aggro.
     *
     * <p><b>A mas aggro, cada vez mas certera:</b> la curva es de salida rapida (ease-out), no una
     * recta. A aggro cero cae a {@code poiFarBlocks}; a aggro maximo, a {@code poiNearBlocks}; a
     * mitad de camino ya esta bastante mas cerca que el punto medio. El Warden no sabe donde estas,
     * pero "intuye" una zona, y esa zona se te pega a medida que el ruido sube. Es la version
     * honesta del olfato de vanilla: no es trampa, es una pista que mejora. (o_o)</p>
     */
    public static double poiDistance(int aggro, WardenTuning tuning) {
        float t = clueProgress(aggro);
        return tuning.poiFarBlocks() + (tuning.poiNearBlocks() - tuning.poiFarBlocks()) * t;
    }

    /**
     * La distancia de la <b>primera pista</b> tras aparecer: siempre muy certera. (o_o)
     *
     * <p>Es el gancho de apertura: el Warden recien llegado "siente" al jugador una vez cerca
     * aunque su medidor este en cero; de ahi para adelante las pistas vuelven a la curva del
     * aggro y con poco aggro caen lejos. (o_o)</p>
     */
    public static double poiDistance(int aggro, WardenTuning tuning, boolean firstHint) {
        return firstHint ? firstHintDistance(tuning) : poiDistance(aggro, tuning);
    }

    /** La distancia de la primera pista: la mitad del radio cercano, con piso de dos bloques. (o_o) */
    public static double firstHintDistance(WardenTuning tuning) {
        return Math.max(2.0D, tuning.poiNearBlocks() * 0.5D);
    }

    /** Ticks entre pistas con aggro cero: pocas y lejanas. (o_o) */
    public static final int POI_SLOW_TICKS = 120;

    /** Ticks entre pistas con aggro al tope: frecuentes. (o_o) */
    public static final int POI_FAST_TICKS = 40;

    /**
     * Cada cuantos ticks llega una pista: <b>mas comunes con mas aggro</b>. (o_o)
     *
     * <p>A aggro cero espera {@link #POI_SLOW_TICKS}; al tope, {@link #POI_FAST_TICKS}. La misma
     * curva ease-out del punto de interes: cada punto de aggro compra mas frecuencia que el
     * anterior. (o_o)</p>
     */
    public static int poiInterval(int aggro) {
        float t = clueProgress(aggro);
        return Math.round(POI_SLOW_TICKS + (POI_FAST_TICKS - POI_SLOW_TICKS) * t);
    }

    /** El progreso de pista 0..1, ease-out: 1 - (1 - t)^2. (o_o) */
    private static float clueProgress(int aggro) {
        float t = clamp01(aggro / (float) AGGRO_MAX);
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    /** Ticks que dura la racha de sonidos: <b>3 s</b>. Pasado esto, el bono se reinicia. (o_o) */
    public static final int SOUND_STREAK_WINDOW_TICKS = 60;

    /** Tope de la racha: el bono aumenta por sonido consecutivo pero no crece sin limite. (o_o) */
    public static final int SOUND_STREAK_CAP = 6;

    /**
     * La racha nueva tras un sonido: <b>sigue si el anterior fue hace menos de 3 s</b>. (o_o)
     *
     * <p>Cada sonido reinicia la ventana; si el anterior fue hace 3 s o mas, la racha vuelve a 1
     * y el siguiente sonido cobra la misma cantidad base de aggro que el primero. (o_o)</p>
     */
    public static int soundStreak(int previous, long lastTick, long now) {
        if (lastTick >= 0L && now >= lastTick
                && now - lastTick < SOUND_STREAK_WINDOW_TICKS) {
            return Math.min(Math.max(previous, 0) + 1, SOUND_STREAK_CAP);
        }
        return 1;
    }

    /**
     * La amenaza de un sonido con racha: <b>base + un medio de la base por cada sonido seguido</b>.
     * (o_o)
     *
     * <p>El primero paga la base; el segundo suma un 50 %, el tercero otro 50 %, y asi hasta
     * {@link #SOUND_STREAK_CAP}. Un sonido aislado vuelve a valer la base. (o_o)</p>
     */
    public static int soundThreat(int base, int streak) {
        int b = Math.max(0, base);
        if (b == 0) {
            return 0;
        }
        int s = Math.max(1, Math.min(streak, SOUND_STREAK_CAP));
        return b + Math.max(1, b / 2) * (s - 1);
    }

    /**
     * El umbral de fatiga para una fraccion de vida dada.
     *
     * <p><b>Baja con la vida, y por eso la pelea se puede ganar.</b> Lleno, cuesta
     * {@code fatigueThresholdFull} de fatiga agotarlo; casi muerto, {@code fatigueThresholdEmpty}.
     * La misma cantidad de dano rinde mas al final, que es exactamente "su cuerpo demacrado se cansa
     * mas cuanto mas roto esta". (^_^)</p>
     */
    public static int fatigueThreshold(float healthRatio, WardenTuning tuning) {
        float t = clamp01(healthRatio);
        return Math.round(tuning.fatigueThresholdEmpty()
                + (tuning.fatigueThresholdFull() - tuning.fatigueThresholdEmpty()) * t);
    }

    /** Si la fatiga ya llego al umbral de esta vida: el Warden se agota. (o_o) */
    public static boolean tires(int fatigue, float healthRatio, WardenTuning tuning) {
        return fatigue >= fatigueThreshold(healthRatio, tuning);
    }

    /**
     * Los ticks de descanso entre un ataque y el siguiente, segun la vida.
     *
     * <p><b>Baja mientras el jefe se muere, y esa es la escalada que se siente.</b> Lleno espera
     * {@code attackCooldownFullTicks}; al 33 % de vida espera {@code attackCooldownLowTicks}. No es
     * "mas dano": es "menos silencio", que es lo que convierte la segunda mitad de la pelea en una
     * presion distinta sin tocar un solo numero de dano. (o_o)</p>
     */
    public static int attackCooldown(float healthRatio, WardenTuning tuning) {
        float t = clamp01(healthRatio);
        int low = tuning.attackCooldownLowTicks();
        int full = tuning.attackCooldownFullTicks();
        return Math.round(low + (full - low) * t);
    }

    /** Cuantos ataques hay disponibles con esa fraccion de vida. (o_o) */
    public static int attackCount(float healthRatio) {
        int count = 0;
        for (WardenAttack attack : WardenAttack.values()) {
            if (attack.unlockedAt(healthRatio)) {
                count++;
            }
        }
        return count;
    }

    /** Si el jugador esta lo bastante lejos como para pesarlos como "de lejos". (o_o) */
    public static boolean isFar(double distanceBlocks, WardenTuning tuning) {
        return distanceBlocks >= tuning.farRangeBlocks();
    }

    /**
     * Si a esta distancia y con esta vida hay al menos un ataque que sirva. (o_o)
     *
     * <p><b>Es la pregunta del "no ataca todavia".</b> Con el jugador a cuarenta bloques no hay
     * ninguno que llegue, y el Warden tiene que acercarse antes de tirar nada: esto es lo que el
     * motor consulta para decidir entre elegir ataque o seguir caminando. (o_o)</p>
     */
    public static boolean canAttack(float healthRatio, double distanceBlocks, WardenTuning tuning,
                                    int availableMask) {
        for (WardenAttack attack : WardenAttack.values()) {
            if (attack.unlockedAt(healthRatio) && attack.fits(distanceBlocks, tuning)
                    && (availableMask & attack.bit()) != 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Elige el proximo ataque, con pesos por distancia y solo entre los desbloqueados y los que
     * llegan.
     *
     * <p><b>{@code roll} es un entero 0..99</b> que el handler saca del azar del mundo; aca no hay
     * {@code RandomSource} para que la eleccion sea pura y testeable. Si ninguno esta disponible
     * devuelve {@link WardenAttack#NONE}: eso ahora tambien significa "a esta distancia no hay
     * nada que hacer", y el motor lo lee como "seguir acercandose" en vez de "esperar". (o_o)</p>
     */
    public static WardenAttack pickAttack(float healthRatio, double distanceBlocks, int roll,
                                          WardenTuning tuning, int availableMask) {
        boolean far = isFar(distanceBlocks, tuning);
        int total = 0;
        for (WardenAttack attack : WardenAttack.values()) {
            if (attack.unlockedAt(healthRatio) && attack.fits(distanceBlocks, tuning)
                    && (availableMask & attack.bit()) != 0) {
                total += attack.weightAt(far, healthRatio);
            }
        }
        if (total <= 0) {
            return WardenAttack.NONE;
        }
        int target = Math.floorMod(roll, total);
        int running = 0;
        for (WardenAttack attack : WardenAttack.values()) {
            if (!attack.unlockedAt(healthRatio) || !attack.fits(distanceBlocks, tuning)
                    || (availableMask & attack.bit()) == 0) {
                continue;
            }
            running += attack.weightAt(far, healthRatio);
            if (target < running) {
                return attack;
            }
        }
        return WardenAttack.NONE;
    }

    // --- Las curvas por salud: velocidad, dano y volumenes --------------------------------

    /**
     * Cuanto de su velocidad conserva el Warden con esta fraccion de vida. (o_o)
     *
     * <p><b>El jefe se va apagando y lo que se apaga primero es el paso.</b> A vida llena camina a
     * la velocidad de la fase; a cero conserva el <b>75 %</b>. Es la mitad "lenta" del trato de la
     * ronda: se le dio mas vida (625) y, a cambio, se le quita velocidad a medida que se muere, asi
     * que la pelea se vuelve una carrera que el jugador puede ganar y el jefe no puede esquivar.</p>
     *
     * <p><b>El piso es 0,75 y no 0,50.</b> Por debajo de tres cuartos el jefe deja de alcanzar a un
     * jugador que camina y el ultimo tramo de la pelea se convierte en perseguir un blanco que se
     * aleja: una pelea que no termina es peor que una dificil.</p>
     */
    public static float speedScale(float healthRatio) {
        return SPEED_FLOOR + (1.0F - SPEED_FLOOR) * clamp01(healthRatio);
    }

    /** El piso de la velocidad: a cero de vida conserva este tanto. (o_o) */
    public static final float SPEED_FLOOR = 0.75F;

    /**
     * Cuanto pega mas con esta fraccion de vida. (o_o)
     *
     * <p><b>La otra mitad del trato.</b> El jefe lento tiene que seguir siendo una amenaza, y la
     * moneda es el dano: a vida llena multiplica por uno, y a cero por <b>1,5</b>. El crecimiento es
     * lineal y vale para <em>todas</em> sus fuentes (garra, zarcillos, gob, pisoton, grito,
     * embestida y el golpe basico), porque el jugador no debe poder elegir "el ataque que no
     * escala" para farmear el ultimo 10 %.</p>
     */
    public static float damageScale(float healthRatio) {
        return 1.0F + DAMAGE_PEAK * (1.0F - clamp01(healthRatio));
    }

    /** El techo del dano: a cero de vida pega este tanto por uno. (o_o) */
    public static final float DAMAGE_PEAK = 0.50F;

    /**
     * Cuantas veces sale un ataque en rafaga con esta vida: <b>de {@code min} a {@code max}</b>. (o_o)
     *
     * <p><b>La escalada es por vida y arranca donde arranca la habilidad.</b> {@code unlock} es la
     * fraccion con la que el ataque entra en la tabla (0,33 el vomito, 0,66 los zarcillos): con la
     * vida justo en ese borde la rafaga es de {@code min}, y a cero de vida es de {@code max}. Antes
     * de ese borde la habilidad no existe, asi que la curva no tiene que inventar nada.</p>
     *
     * <p><b>Redondeo y no truncado.</b> Con cuatro pasos, truncar deja el ultimo escalon a medio
     * camino y la rafaga maxima se ve recien con el jefe practicamente muerto; redondear pone el
     * paso en la mitad del tramo, que es donde el jugador lo nota.</p>
     */
    public static int volleyCount(float healthRatio, int min, int max, double unlock) {
        if (max < min) {
            return min;
        }
        float clamped = clamp01(healthRatio);
        if (unlock <= 0.0D || clamped >= unlock) {
            return min;
        }
        float t = (float) (1.0D - clamped / unlock);
        return Math.min(max, min + Math.round(t * (max - min)));
    }

    /**
     * Cuanto mas larga sale la pared de zarcillos con esta vida: <b>de uno a 1,5</b>. (o_o)
     *
     * <p><b>El rango crece con la misma curva que la cantidad.</b> Una pared de cinco filas que
     * termina en el borde del aviso se lee corta; la misma pared estirandose medio tramo mas alla
     * del jugador es la que lo obliga a correrse. El multiplicador escala la <em>distancia</em> de
     * la fila, no su separacion.</p>
     */
    public static float tendrilRange(float healthRatio, double unlock) {
        float clamped = clamp01(healthRatio);
        if (unlock <= 0.0D || clamped >= unlock) {
            return 1.0F;
        }
        return 1.0F + 0.5F * (float) (1.0D - clamped / unlock);
    }
}
