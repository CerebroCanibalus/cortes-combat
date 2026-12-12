package com.cortes.combat.warden;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Todo el estado del Warden reworkeado, en un record con codec. (o_o)
 *
 * <p><b>Un solo estado y no un campo por sistema.</b> La fase, el aggro, la fatiga, la exposicion y
 * los relojes viajan juntos porque se leen juntos y se escriben juntos: el tick del Warden los mira
 * en el mismo lugar, y separarlos en cinco attachments seria cinco escrituras por tick para un dato
 * que comparte dueno. (^_^)</p>
 *
 * <h2>Los dos aggro</h2>
 *
 * <p><b>{@code aggro} es el de JUGADOR y {@code mobAggro} el de MOB.</b> Son medidores de cero a
 * cien, independientes, y no se pisan: un Warden puede estar cazando mobs mientras un jugador le
 * hace ruido, y cada uno sigue su propio reloj. El de jugador es el que dispara la fase de jefe
 * (y por eso la musica de jefe); el de mob solo lo pone a cazar la clase no-sculk, sin pelea de
 * jefe. {@code aggro > 0} tiene prioridad sobre {@code mobAggro}: si hay un jugador molesto, ese es
 * el que manda. (o_o)</p>
 *
 * <h2>Los relojes de calma y la limpieza del jefe</h2>
 *
 * <p><b>{@code playerCalm} y {@code mobCalm} son la gracia de 30 s.</b> Se recargan a
 * {@code aggroCalmTicks} cada vez que el tipo se detecta dentro de {@code aggroRange}; si el tipo se
 * va, bajan y, al llegar a cero, el medidor empieza a sangrar. La gracia es lo que evita el cheese
 * de "entrar y salir del rango": mientras el tipo este cerca, el reloj no baja. (o_o)</p>
 *
 * <p><b>{@code evade} mide lo mismo en las dos fases, y por eso se reusa.</b> En el escondite es el
 * tope duro de 2 minutos sin un jugador cerca mientras el aggro esta arriba; en la fase de jefe es
 * la gracia de 10 s sin un jugador <em>vivo y atacable</em> dentro de {@code aggroRange}. Cuando
 * llega al umbral de jefe, el Warden vuelve a esconderse con todo a cero. Es el mismo hecho ("hace
 * cuanto que el jugador no esta") y un segundo campo se desincronizaria el dia que uno se mueva.
 * (o_o)</p>
 *
 * <p><b>{@code exposedTicks > 0} ES el "esta expuesto".</b> No hay un booleano al lado: dos campos
 * para el mismo hecho se desincronizan el dia que uno se mueva, y el reloj ya dice cuanto le queda
 * para que el jugador lo vea acercarse. (o_o)</p>
 *
 * <p>{@code attackTicks} es DOS relojes con el mismo campo (ataque en curso o descanso). Puro a
 * proposito: la logica de cuando sube el aggro vive en {@link WardenRules}, no aca. (^_^)</p>
 *
 * <h2>La excavacion para alcanzar</h2>
 *
 * <p><b>Los cuatro relojes de la excavacion van juntos en {@link Dig} y no sueltos.</b> La fase del
 * movimiento (quieto, hundiendose, emergiendo), lo que le queda, el enfriamiento y los ticks
 * seguidos con el objetivo inalcanzable son un solo hecho: se leen en la misma rama del tick y se
 * escriben con el mismo {@code withDig}. El punto de emergencia NO vive aca: se congela al empezar
 * y se guarda aparte, porque es una posicion del mundo y no un reloj (ver
 * {@link WardenStore#digTarget}). (o_o)</p>
 */
public record WardenPhase(
        WardenStage stage,
        int aggro,
        int mobAggro,
        int fatigue,
        int exposedTicks,
        WardenAttack attack,
        int attackTicks,
        int summonCooldown,
        int sensorCooldown,
        int poiCooldown,
        int playerCalm,
        int mobCalm,
        int evade,
        int meleeCooldown,
        Dig dig) {

    /** Ni hundiendose ni emergiendo. (o_o) */
    public static final int DIG_NONE = 0;

    /** El aviso: se hunde en el suelo y deja de moverse. (o_o) */
    public static final int DIG_SINKING = 1;

    /** Ya salio cerca del objetivo; la pose se levanta al terminar. (o_o) */
    public static final int DIG_EMERGING = 2;

    /**
     * Bajo tierra: <b>no ataca y no se le puede pegar</b>, y el cuerpo esta escondido. (o_o)
     *
     * <p><b>Es el tramo que hace que la excavacion sea una mecanica y no un teletransporte.</b> Al
     * hundirse desaparece; mientras viaja no existe para el jugador (ni el dano ni los objetivos lo
     * tocan) y el no puede pegar; al salir vuelve a ser atacable y atacante, pero con un segundo de
     * recuperacion. El que lo ve hundirse sabe que puede correr o prepararse: la contra es
     * temporal. (o_o)</p>
     */
    public static final int DIG_UNDERGROUND = 3;

    /**
     * Los relojes y la medida de la excavacion. (o_o)
     *
     * <p><b>Se agrupan porque {@link RecordCodecBuilder} llega a dieciseis componentes y el estado
     * ya tenia trece.</b> Meter todo como campos planos pasaba el limite y el codec no compilaba; el
     * sub-record mantiene la forma del NBT legible y el acceso igual de directo. Todos los campos
     * nuevos son opcionales con default, asi un mundo guardado antes de la ronda carga igual.
     * (o_o)</p>
     *
     * <p><b>{@code chase}/{@code flee} son la persecucion y {@code bestCm}/{@code flat} la medida de
     * progreso.</b> El enfriamiento de la persecucion es otro reloj porque su castigo es otro: uno
     * paga dieciocho segundos y el otro un minuto. {@code bestCm} es una referencia LOCAL de
     * distancia (en centimetros), no un mejor historico: se corre cuando el objetivo se aleja, para
     * que kiteo y freno no dejen el minimo viejo clavado. (o_o)</p>
     */
    public record Dig(int ticks, int stage, int cooldown, int chaseCooldown, int flee, int stuck,
                      int bestCm, int flat) {

        public static final Dig NONE = new Dig(0, DIG_NONE, 0, 0, 0, 0, -1, 0);

        public static final Codec<Dig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("ticks", 0).forGetter(Dig::ticks),
                Codec.INT.optionalFieldOf("stage", DIG_NONE).forGetter(Dig::stage),
                Codec.INT.optionalFieldOf("cooldown", 0).forGetter(Dig::cooldown),
                Codec.INT.optionalFieldOf("chase", 0).forGetter(Dig::chaseCooldown),
                Codec.INT.optionalFieldOf("flee", 0).forGetter(Dig::flee),
                Codec.INT.optionalFieldOf("stuck", 0).forGetter(Dig::stuck),
                Codec.INT.optionalFieldOf("best", -1).forGetter(Dig::bestCm),
                Codec.INT.optionalFieldOf("flat", 0).forGetter(Dig::flat)
        ).apply(instance, Dig::new));

        /** La muestra de progreso, en el formato puro de la decision. (o_o) */
        public WardenDig.Progress progress() {
            return new WardenDig.Progress(bestCm, flat);
        }
    }

    /** Un Warden recien spawneado, escondido y sin nada cargado. (o_o) */
    public static final WardenPhase IDLE =
            new WardenPhase(WardenStage.HIDING, 0, 0, 0, 0, WardenAttack.NONE, 0, 0, 0, 0, 0, 0, 0,
                    0, Dig.NONE);

    public static final Codec<WardenPhase> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(WardenStage::valueOf, WardenStage::name).fieldOf("stage")
                    .forGetter(WardenPhase::stage),
            Codec.INT.fieldOf("aggro").forGetter(WardenPhase::aggro),
            Codec.INT.fieldOf("mob_aggro").forGetter(WardenPhase::mobAggro),
            Codec.INT.fieldOf("fatigue").forGetter(WardenPhase::fatigue),
            Codec.INT.fieldOf("exposed").forGetter(WardenPhase::exposedTicks),
            Codec.STRING.xmap(WardenAttack::valueOf, WardenAttack::name).fieldOf("attack")
                    .forGetter(WardenPhase::attack),
            Codec.INT.fieldOf("attack_ticks").forGetter(WardenPhase::attackTicks),
            Codec.INT.fieldOf("summon").forGetter(WardenPhase::summonCooldown),
            Codec.INT.fieldOf("sensor").forGetter(WardenPhase::sensorCooldown),
            Codec.INT.fieldOf("poi").forGetter(WardenPhase::poiCooldown),
            Codec.INT.fieldOf("player_calm").forGetter(WardenPhase::playerCalm),
            Codec.INT.fieldOf("mob_calm").forGetter(WardenPhase::mobCalm),
            Codec.INT.fieldOf("evade").forGetter(WardenPhase::evade),
            // **Opcional y con default, como la excavacion.** Un guardado anterior no tiene esta
            // clave y no puede degradarse a IDLE. (o_o)
            Codec.INT.optionalFieldOf("melee", 0).forGetter(WardenPhase::meleeCooldown),
            // **Opcional y con default.** Un mundo guardado con la version anterior del estado no
            // tiene la clave; exigirla lo degradaria a IDLE y borraria un jefe en curso. (o_o)
            Dig.CODEC.optionalFieldOf("dig", Dig.NONE).forGetter(WardenPhase::dig)
    ).apply(instance, WardenPhase::new));

    public boolean hiding() {
        return stage == WardenStage.HIDING;
    }

    public boolean boss() {
        return stage == WardenStage.BOSS;
    }

    /** Si el Warden esta agotado y el jugador tiene via libre para pegarle. (o_o) */
    public boolean exposed() {
        return exposedTicks > 0;
    }

    /** Si hay un ataque en curso (y por lo tanto el Warden esta comprometido). (o_o) */
    public boolean attacking() {
        return !attack.isNone();
    }

    /** Si esta en medio de la excavacion: no elige ataques ni camina con la IA. (o_o) */
    public boolean digging() {
        return dig.stage() != DIG_NONE;
    }

    /**
     * Si esta BAJO TIERRA: escondido, invulnerable y sin poder atacar. (o_o)
     *
     * <p><b>Se pregunta por el tramo y no por la fase entera.</b> Hundirse y salir son vulnerables a
     * proposito: son la ventana en la que el jugador puede pegarle. Solo el viaje no existe. (o_o)</p>
     */
    public boolean underground() {
        return dig.stage() == DIG_UNDERGROUND;
    }

    /** Los ticks que le quedan al tramo actual de la excavacion. (o_o) */
    public int digTicks() {
        return dig.ticks();
    }

    /** 0 quieto, 1 hundiendose, 2 emergiendo. (o_o) */
    public int digStage() {
        return dig.stage();
    }

    /** Ticks que faltan para que la excavacion vuelva a estar disponible. (o_o) */
    public int digCooldown() {
        return dig.cooldown();
    }

    /** Ticks seguidos con evidencia de que no se llega. (o_o) */
    public int stuck() {
        return dig.stuck();
    }

    /** Ticks que le quedan al enfriamiento de la persecucion. (o_o) */
    public int digChaseCooldown() {
        return dig.chaseCooldown();
    }

    /** Ticks seguidos de fuga del jugador. (o_o) */
    public int digFlee() {
        return dig.flee();
    }

    /** La muestra de progreso de distancia, en el formato puro. (o_o) */
    public WardenDig.Progress progress() {
        return dig.progress();
    }

    /** A quien esta enojado ahora mismo: jugador primero, mob despues. (o_o) */
    public WardenAggro aggroKind() {
        return WardenRules.aggroKind(aggro, mobAggro);
    }

    public WardenPhase withAggro(int newAggro) {
        return new WardenPhase(stage, newAggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    public WardenPhase withMobAggro(int newMobAggro) {
        return new WardenPhase(stage, aggro, newMobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    /** Los tres relojes de calma juntos: se tocan en el mismo paso del muestreo. (o_o) */
    public WardenPhase withTimers(int newPlayerCalm, int newMobCalm, int newEvade) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, newPlayerCalm, newMobCalm, newEvade,
                meleeCooldown, dig);
    }

    public WardenPhase withFatigue(int newFatigue) {
        return new WardenPhase(stage, aggro, mobAggro, newFatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    public WardenPhase withStage(WardenStage newStage) {
        return new WardenPhase(newStage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    public WardenPhase withExposed(int newExposedTicks) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, newExposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    public WardenPhase withAttack(WardenAttack newAttack, int newAttackTicks) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, newAttack,
                newAttackTicks, summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm,
                evade, meleeCooldown, dig);
    }

    public WardenPhase withCooldowns(int newSummon, int newSensor, int newPoi) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                newSummon, newSensor, newPoi, playerCalm, mobCalm, evade, meleeCooldown, dig);
    }

    /** El reloj del golpe basico, que corre mientras el Warden descansa entre habilidades. (o_o) */
    public WardenPhase withMeleeCooldown(int newMeleeCooldown) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade,
                newMeleeCooldown, dig);
    }

    /** La excavacion entera, de una: fase, reloj, enfriamiento y contador de atascado. (o_o) */
    public WardenPhase withDig(int newStage, int newTicks, int newCooldown, int newStuck) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade,
                meleeCooldown, new Dig(newTicks, newStage, newCooldown, dig.chaseCooldown(),
                dig.flee(), newStuck, dig.bestCm(), dig.flat()));
    }

    /** La excavacion ya armada, para el muestreo por tick. (o_o) */
    public WardenPhase withDig(Dig newDig) {
        return new WardenPhase(stage, aggro, mobAggro, fatigue, exposedTicks, attack, attackTicks,
                summonCooldown, sensorCooldown, poiCooldown, playerCalm, mobCalm, evade,
                meleeCooldown, newDig);
    }

    /**
     * La excavacion a cero con un enfriamiento: <b>una pelea nueva no hereda la medida de la vieja</b>.
     * (o_o)
     *
     * <p>Si no se resetea la referencia de distancia, {@code flat} y {@code flee} quedan clavados de
     * la pelea anterior y el jefe puede excavar apenas abre. El enfriamiento se pasa porque la
     * apertura lo usa como gracia. (o_o)</p>
     */
    public WardenPhase withDigReset(int newCooldown) {
        return withDig(new Dig(0, DIG_NONE, newCooldown, 0, 0, 0, -1, 0));
    }
}
