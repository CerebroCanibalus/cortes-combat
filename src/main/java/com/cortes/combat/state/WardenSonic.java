package com.cortes.combat.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * El golpe sonico de los guanteletes del Guardian: cinco segundos de carga, cinco de haz y
 * treinta de castigo. (o_o)
 *
 * <p><b>Cuatro fases y un solo contador, porque la fase ES el estado.</b> La carga cuenta hacia
 * arriba hasta {@link #CHARGE_TICKS}, el haz cuenta hacia arriba hasta {@link #BEAM_TICKS} y el
 * castigo cuenta hacia abajo desde {@link #COOLDOWN_TICKS}. Un campo por fase seria el mismo dato
 * escrito tres veces, y el dia que uno se mueva el otro miente.</p>
 *
 * <p><b>El reloj corre en el SERVIDOR y nada mas.</b> El cliente predice la carga para dibujar la
 * pose, pero el haz que pega, el enfriamiento y los pulsos de dano salen de este contador y del
 * tick del server. Un cliente que se equivoque dibuja de mas; nunca pega de mas.</p>
 *
 * <p><b>Cinco segundos de carga es un compromiso, no un tiempo de espera.</b> El jugador se mueve
 * lento mientras el pecho se llena y el haz dura lo mismo que tardo en cargarse: el intercambio es
 * "me quedo quieto cinco segundos para borrar lo que tenga adelante cinco segundos".</p>
 *
 * <p>Puro a proposito: ni Minecraft ni el juego, para que los tests corran en JVM pelada.
 * (^_^)</p>
 */
public record WardenSonic(Phase phase, int ticks) {

    /** Las cuatro fases, en orden de reloj. */
    public enum Phase {
        IDLE,
        CHARGING,
        FIRING,
        COOLDOWN
    }

    /** Ticks de carga: cinco segundos. */
    public static final int CHARGE_TICKS = 100;

    /** Ticks de haz: cinco segundos. */
    public static final int BEAM_TICKS = 100;

    /** Ticks de castigo despues del haz: treinta segundos. */
    public static final int COOLDOWN_TICKS = 600;

    /**
     * Cada cuantos ticks pega el haz.
     *
     * <p><b>El diseno del Colimador ya eligio esta forma y por la misma razon:</b> el juego da
     * diez ticks de invulnerabilidad despues de cada golpe, asi que un dano por tick aplicaria
     * uno de cada diez. Un pulso cada cinco ticks es continuo de verdad sin pelear con esa
     * regla.</p>
     */
    public static final int PULSE_TICKS = 5;

    public static final WardenSonic IDLE = new WardenSonic(Phase.IDLE, 0);

    public static final Codec<WardenSonic> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(Phase::valueOf, Phase::name).fieldOf("phase")
                    .forGetter(WardenSonic::phase),
            Codec.INT.fieldOf("ticks").forGetter(WardenSonic::ticks)
    ).apply(instance, WardenSonic::new));

    public boolean isIdle() {
        return phase == Phase.IDLE;
    }

    public boolean charging() {
        return phase == Phase.CHARGING;
    }

    public boolean firing() {
        return phase == Phase.FIRING;
    }

    public boolean cooling() {
        return phase == Phase.COOLDOWN;
    }

    /** Si el boton puede abrir una carga ahora mismo. */
    public boolean ready() {
        return phase == Phase.IDLE;
    }

    /**
     * La carga como fraccion 0..1, para la pose y los tests.
     *
     * <p>Cero en cualquier otra fase: el cuerpo no se aprieta contra el pecho mientras el haz
     * sale ni mientras el arma se enfria. (o_o)</p>
     */
    public float chargeRatio() {
        return phase == Phase.CHARGING
                ? Math.min(1.0F, ticks / (float) CHARGE_TICKS)
                : 0.0F;
    }

    /** Cuanto lleva encendido el haz, 0..1, para escalar la pose de brazos abiertos. */
    public float beamRatio() {
        return phase == Phase.FIRING
                ? Math.min(1.0F, ticks / (float) BEAM_TICKS)
                : 0.0F;
    }

    /** El boton derecho y el izquierdo abajo: se abre la carga si se puede. */
    public WardenSonic started() {
        return ready() ? new WardenSonic(Phase.CHARGING, 0) : this;
    }

    /**
     * Se solto un boton: la carga se corta y el haz NO.
     *
     * <p><b>La distincion es la mitad del diseno.</b> Soltar durante la carga cancela la habilidad
     * (el jugador no pago los cinco segundos) y no cuesta cooldown; soltar durante el haz no hace
     * nada, porque el haz ya salio del pecho y el precio esta pagado. (^_^)</p>
     */
    public WardenSonic cancelled() {
        return phase == Phase.CHARGING ? IDLE : this;
    }

    /**
     * Un tick del reloj.
     *
     * <p>El orden de los saltos es el de las fases: cargar entra a disparar al llegar al tope,
     * disparar entra al castigo cuando se apaga, y el castigo vuelve a estar listo al llegar a
     * cero.</p>
     */
    public WardenSonic tick() {
        return switch (phase) {
            case IDLE -> this;
            case CHARGING -> ticks + 1 >= CHARGE_TICKS
                    ? new WardenSonic(Phase.FIRING, 0)
                    : new WardenSonic(Phase.CHARGING, ticks + 1);
            case FIRING -> ticks + 1 >= BEAM_TICKS
                    ? new WardenSonic(Phase.COOLDOWN, COOLDOWN_TICKS)
                    : new WardenSonic(Phase.FIRING, ticks + 1);
            case COOLDOWN -> ticks <= 1
                    ? IDLE
                    : new WardenSonic(Phase.COOLDOWN, ticks - 1);
        };
    }

    /**
     * Si este tick del haz toca aplicar dano.
     *
     * <p>El primer pulso sale en el tick cero del haz, o sea en el mismo tick en que se abre: el
     * jugador que cargo cinco segundos no espera otro cuarto de segundo para ver el primer
     * numero. (o_o)</p>
     */
    public boolean pulsesThisTick() {
        return phase == Phase.FIRING && ticks % PULSE_TICKS == 0;
    }

    /** Una fraccion para el HUD del enfriamiento, 1 al empezar y 0 al estar listo. */
    public float cooldownRatio() {
        return phase == Phase.COOLDOWN
                ? Math.min(1.0F, ticks / (float) COOLDOWN_TICKS)
                : 0.0F;
    }
}
