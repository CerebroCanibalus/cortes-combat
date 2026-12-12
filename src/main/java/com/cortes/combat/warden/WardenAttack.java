package com.cortes.combat.warden;

/**
 * Los siete ataques de la fase 2, con la vida a la que se desbloquean, su peso por distancia, su
 * reloj, su ventana de distancia, su enfriamiento y el retraso de su punteria. (o_o)
 *
 * <p><b>La escalada es por vida y el peso es por distancia, y son dos ejes distintos.</b> La vida
 * decide QUE ataques existen (arranca con dos, a ~66 % entran dos mas y a ~33 % los ultimos tres:
 * el jefe se vuelve mas rico a medida que se muere). La distancia decide CUAL sale: lejos conviene
 * la lanza, la embestida y el eco; cerca conviene la garra, el pisoton y los zarcillos. Asi la
 * rotacion es impredecible sin ser injusta, que es la regla del genero. (^_^)</p>
 *
 * <p><b>El umbral se lee como "a esta fraccion de vida o menos".</b> Con 1.00 siempre esta
 * disponible; con 0.66 entra cuando el Warden baja del 66 % de su vida. {@link #NONE} existe para
 * que el estado tenga un "no hay ataque en curso" sin {@code null} y sin {@code Optional} en un
 * record, y tiene el umbral imposible para que nunca cuente. (._.)</p>
 *
 * <p><b>El reloj son tres tramos y no uno.</b> {@code telegraph} es el aviso (el jugador lee y
 * esquiva), {@code active} es lo que el ataque dura de verdad (el haz que quema, el tiron que
 * arrastra) y {@code recovery} es la ventana en la que el jefe esta pagando lo que hizo. Un solo
 * tramo obligaria a que el aviso durase lo mismo que el efecto, y entonces o no se puede esquivar o
 * el efecto no se siente. La suma es {@link #totalTicks()}, el largo del ataque en el estado. (o_o)</p>
 *
 * <p><b>Y la punteria tiene retraso, que es la contra de todo el kit.</b> Cada ataque apunta a una
 * posicion vieja del jugador ({@link #aimLagTicks()}): 0,5 s en la lanza sonica, menos en la garra y
 * la embestida. Moverse deja atras el punto de apuntado y esquiva; quedarse quieto lo pone en el
 * centro. Los ataques radiales valen 0 porque no apuntan a nadie. (o_o)</p>
 *
 * <p><b>Y cada ataque tiene su ventana de distancia, que es lo que evita las tonterias.</b> Sin
 * ella el selector tiraba un pisoton a dieciocho bloques y una lanza a cincuenta: el ataque salia,
 * el reloj corria y no pasaba nada, que se lee como un bug. {@code minBlocks} es "mas cerca que
 * esto no tiene sentido" (la lanza a un bloque es un golpe de pecho sin haz) y {@code maxBlocks}
 * "mas lejos que esto no llega" (el pisoton a dieciocho no toca a nadie). La config puede apretar
 * las dos puntas del conjunto; no puede aflojar lo que el diseno dice que no alcanza. (o_o)</p>
 *
 * <p><b>El enfriamiento es POR HABILIDAD y es de quince a veinte segundos.</b> El descanso del
 * motor dice cuando puede volver a atacar; este dice cuando puede repetir ESTE ataque. Sin el, con
 * tres habilidades desbloqueadas el jefe reparte dos lanzadas y una garra en diez segundos y el
 * jugador no tiene tiempo de leer ninguna: la regla del genero es que el ataque se vea venir, y un
 * aviso que se repite cada tres segundos deja de ser un aviso. Todos los valores caen entre 300 y
 * 400 ticks y hay un test que lo exige. (o_o)</p>
 */
public enum WardenAttack {

    /** Sin ataque en curso: el estado de reposo. (o_o) */
    NONE(2.00D, 0, 0, 0, 0, 0, 0.0D, 0.0D, 0, 0),

    /**
     * El haz que te obliga a caminar hacia el Warden: control mental, no dano. (o_o)
     *
     * <p><b>La linea sigue al jugador y se cierra 0,1 s antes del disparo</b>
     * ({@code aimLagTicks = 2}). Lo que se congela es el <em>veredicto</em>, no el aviso: el jugador
     * ve la linea moverse durante dos segundos y puede salirse en el ultimo instante, que es la
     * esquiva; quedarse quieto en el ultimo decimo de segundo lo come. (o_o)</p>
     *
     * <p><b>Y llega lejos.</b> Cuarenta bloques: es el ataque que castiga la distancia y el que
     * convierte la cobertura en la contra, no el cuerpo a cuerpo. (o_o)</p>
     */
    SONIC_LANCE(1.00D, 1, 2, 40, 20, 20, 3.0D, 40.0D, 400, 2),

    /** El salto con garra: el golpe frontal que la guardia come. (o_o) */
    CLAW_SWEEP(1.00D, 4, 1, 18, 12, 20, 0.0D, 5.5D, 300, 6),

    /**
     * La pared de zarcillos propios: serpentea, llega lejos y se salta. (o_o)
     *
     * <p><b>El ataque mas comun del kit y el de mas alcance despues de la lanza.</b> Treinta
     * bloques de linea (peso 5 cerca / 3 lejos, y enfria en 15 s en vez de 16): con veinte brotes a
     * un tick cada uno la pared cruza el campo en un segundo. El techo global de enganche tiene que
     * llegar a los treinta o el selector nunca lo elige a esa distancia. (o_o)</p>
     */
    SCULK_TENDRILS(0.66D, 5, 3, 20, 34, 20, 3.0D, 30.0D, 300, 3),

    /** Onda radial que se expande por el piso; se sale, se salta, se bloquea o se pare. (o_o) */
    /**
     * El pisoton: <b>la ola corre por el piso y se salta</b>. (o_o)
     *
     * <p>El techo de distancia es el RADIO de la ola (13): la habilidad se elige cuando el frente
     * todavia puede alcanzar a alguien, y los dos numeros no se separan porque uno sea el alcance
     * y otro el dibujo.</p>
     */
    SEISMIC_STOMP(0.66D, 3, 1, 30, 20, 18, 0.0D, 13.0D, 300, 0),

    /**
     * El grito de la horda: inmóvil, aturde a los de al lado y deja expuesto al jefe. (o_o)
     *
     * <p><b>Su reloj es corto y su castigo no está en la tabla.</b> El aviso son los veinte ticks
     * del grito (el jefe se planta y grita) y el golpe sale al final, en el mismo tick en que el
     * ataque termina; después el Warden queda <b>agotado</b> por {@code wardenHordeExhaustTicks}
     * (cinco segundos), que es un estado de fase y no un tramo. Por eso el activo y la recuperación
     * son cero: la ventana de castigo la paga el agotamiento, no un reloj escondido acá. (o_o)</p>
     */
    HORDE_CALL(0.33D, 2, 2, 24, 0, 0, 0.0D, 24.0D, 300, 0),

    /**
     * Embestida recta; si choca la pared queda aturdido y expuesto. (o_o)
     *
     * <p><b>Entra a los dos tercios y cae con la vida, al reves que el resto.</b> Es la unica
     * habilidad cuya probabilidad <em>baja</em> cuando el jefe se muere: a vida alta es la que
     * castiga el aire abierto y a vida baja el jefe ya tiene el dano de la rabia
     * ({@link WardenRules#damageScale}) y no necesita cargar. El peso se multiplica por
     * {@link #weightAt}; el resto de la tabla no se mueve. (o_o)</p>
     */
    CHARGE(0.66D, 2, 3, 18, 22, 30, 6.0D, 16.0D, 360, 6),

    /**
     * El vomito de sculk: se detiene, carga y escupe un gob que envenena el area. (o_o)
     *
     * <p><b>Un proyectil y no un pulso radial.</b> El eco era un estallido alrededor del jefe; el
     * vomito es lo contrario: se planta, traga y escupe algo que vuela, se puede ver venir y se
     * puede esquivar saliendo del punto de impacto. Al caer deja <b>veneno II tres segundos en area
     * de tres bloques</b> y un <b>patron caotico de zarcillos</b> alrededor. (o_o)</p>
     *
     * <p><b>Peso 3/4 y no 2/3.</b> El playtest lo vio dos veces en veintisiete ataques: menos de la
     * mitad de lo que la tabla prometia, y la habilidad que mas se disfruta mirando (el arco dibujado,
     * el charco, el temblor) era la que menos salia. Un escalon en cada peso lo deja arriba del 20 %
     * sin pasar a los zarcillos, que siguen siendo el ataque comun. (o_o)</p>
     */
    SCULK_VOMIT(0.33D, 3, 4, 26, 10, 20, 4.0D, 24.0D, 300, 2);

    private final double unlocksAtHealthRatio;
    private final int nearWeight;
    private final int farWeight;
    private final int telegraphTicks;
    private final int activeTicks;
    private final int recoveryTicks;
    private final double minBlocks;
    private final double maxBlocks;
    private final int cooldownTicks;
    private final int aimLagTicks;

    WardenAttack(double unlocksAtHealthRatio, int nearWeight, int farWeight, int telegraphTicks,
                 int activeTicks, int recoveryTicks, double minBlocks, double maxBlocks,
                 int cooldownTicks, int aimLagTicks) {
        this.unlocksAtHealthRatio = unlocksAtHealthRatio;
        this.nearWeight = nearWeight;
        this.farWeight = farWeight;
        this.telegraphTicks = telegraphTicks;
        this.activeTicks = activeTicks;
        this.recoveryTicks = recoveryTicks;
        this.minBlocks = minBlocks;
        this.maxBlocks = maxBlocks;
        this.cooldownTicks = cooldownTicks;
        this.aimLagTicks = Math.max(0, aimLagTicks);
    }

    /** Si este ataque existe con esa fraccion de vida (1.0 = lleno, 0.0 = casi muerto). (o_o) */
    public boolean unlockedAt(float healthRatio) {
        return !isNone() && healthRatio <= this.unlocksAtHealthRatio + 1.0E-4F;
    }

    /** La fraccion de vida con la que este ataque entra en la tabla. (o_o) */
    public double unlockRatio() {
        return this.unlocksAtHealthRatio;
    }

    /**
     * El peso de este ataque <b>con la vida en cuenta</b>. (o_o)
     *
     * <p><b>La embestida es la excepcion y por eso el metodo existe.</b> Su peso se multiplica por
     * {@code 0.35 + 1.15 * vida}: a vida alta pesa mas que su base y a vida baja menos, que es
     * "mas comun, pero al reves" — mientras el resto de la tabla se queda con su peso fijo. El piso
     * de uno evita que la cuenta devuelva cero y la habilidad desaparezca sin decirlo.</p>
     *
     * @param far         si el jugador esta lejos, que elige la otra columna de la tabla
     * @param healthRatio la vida del Warden, de 0 a 1
     */
    public int weightAt(boolean far, float healthRatio) {
        int base = far ? farWeight : nearWeight;
        if (this != CHARGE) {
            return base;
        }
        float health = Math.max(0.0F, Math.min(1.0F, healthRatio));
        return Math.max(1, Math.round(base * (0.35F + 1.15F * health)));
    }

    public boolean isNone() {
        return this == NONE;
    }

    /** El peso cuando el jugador esta lejos. (o_o) */
    public int nearWeight() {
        return nearWeight;
    }

    /** El peso cuando el jugador esta cerca. (o_o) */
    public int farWeight() {
        return farWeight;
    }

    /** Ticks de aviso antes de que el ataque haga algo. (o_o) */
    public int telegraphTicks() {
        return telegraphTicks;
    }

    /** Ticks que el ataque dura despues del aviso. (o_o) */
    public int activeTicks() {
        return activeTicks;
    }

    /** Ticks de recuperacion: el ataque termino y el jefe todavia no puede empezar otro. (o_o) */
    public int recoveryTicks() {
        return recoveryTicks;
    }

    /** El largo entero del ataque, que es lo que se guarda en el estado. (o_o) */
    public int totalTicks() {
        return telegraphTicks + activeTicks + recoveryTicks;
    }

    /** Mas cerca que esto el ataque no tiene sentido. (o_o) */
    public double minBlocks() {
        return minBlocks;
    }

    /** Mas lejos que esto el ataque no llega. (o_o) */
    public double maxBlocks() {
        return maxBlocks;
    }

    /** Cuantos ticks tienen que pasar antes de que ESTE ataque pueda volver a salir. (o_o) */
    public int cooldownTicks() {
        return cooldownTicks;
    }

    /**
     * Cuantos ticks de retraso tiene la punteria: el ataque se apunta a donde el jugador estaba
     * hace estos ticks, no a donde esta. (o_o)
     *
     * <p><b>Es la contra de todo el kit.</b> Un jugador que se mueve deja atras el punto de
     * apuntado y esquiva; uno que se queda quieto o corre en linea recta predecible se lo come. Los
     * ataques radiales (pisoton, horda) valen 0 porque no apuntan a nadie. Los valores son LECTURA,
     * no balance: viven en la tabla como los relojes. (o_o)</p>
     */
    public int aimLagTicks() {
        return aimLagTicks;
    }

    /** El bit de este ataque en la mascara de disponibles que arma el motor. (o_o) */
    public int bit() {
        return 1 << ordinal();
    }

    /**
     * Si a esta distancia el ataque sirve.
     *
     * <p><b>Las dos puntas son del ataque y la config solo puede apretarlas.</b> El techo global
     * ({@code engageMax}) y el piso global ({@code engageMin}) recortan el conjunto, no lo estiran:
     * un pisoton sigue sin alcanzar a veinte bloques aunque el techo global suba, porque su radio
     * es su radio. (o_o)</p>
     */
    public boolean fits(double distanceBlocks, WardenTuning tuning) {
        double min = Math.max(minBlocks, tuning.engageMinBlocks());
        double max = Math.min(maxBlocks, tuning.engageMaxBlocks());
        return distanceBlocks >= min && distanceBlocks <= max;
    }
}
