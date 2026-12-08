package com.cortes.combat.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * El Colimador: el chorro de luz que se enciende, engorda y no se apaga hasta que sueltas.
 * (^_^)
 *
 * <p><b>Dos campos y no una fase, porque las fases son una cuenta.</b> {@code ticks} cuenta desde
 * que el boton se apreto: los primeros {@link #IGNITE_TICKS} son el cebado y despues el haz, con
 * una rampa de {@link #RAMP_TICKS} que no es mas que "cuanto hace que paso el cebado". Un enum de
 * fases seria el mismo dato con tres nombres que hay que mantener de acuerdo.</p>
 *
 * <p><b>El coste es el tiempo encendido.</b> Sin cooldown y sin sobrecalentamiento: el que
 * aguanta para pegar mas es el que se queda quieto y visible mas tiempo. La lente (el recurso) es
 * la capa de balance que viene despues; esta primera pasada mide el verbo, no el precio.</p>
 *
 * <p>Puro a proposito, como todo lo que se puede probar en JVM pelada. (o_o)</p>
 */
public record ColimadorState(boolean held, int ticks) {

    /** Ticks de cebado antes de que salga el haz. */
    public static final int IGNITE_TICKS = 20;

    /** Ticks de rampa, despues del cebado, para llegar al 100% de grosor y dano. */
    public static final int RAMP_TICKS = 40;

    /** Cada cuantos ticks de haz se aplica dano. */
    public static final int PULSE_TICKS = 5;

    public static final ColimadorState OFF = new ColimadorState(false, 0);

    public static final Codec<ColimadorState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("held").forGetter(ColimadorState::held),
            Codec.INT.fieldOf("ticks").forGetter(ColimadorState::ticks)
    ).apply(instance, ColimadorState::new));

    /** El boton abajo, todavia cebando. */
    public boolean charging() {
        return held && ticks < IGNITE_TICKS;
    }

    /** El boton abajo y el haz saliendo. */
    public boolean firing() {
        return held && ticks >= IGNITE_TICKS;
    }

    /**
     * La rampa del haz, 0..1.
     *
     * <p>Cero mientras se ceba y cero en el primer tick del haz: el primer segundo es un aviso y
     * el tercero es una sentencia, que es la lectura que el diseno pide. (o_o)</p>
     */
    public float ramp() {
        if (!firing()) {
            return 0.0F;
        }
        return Math.min(1.0F, (ticks - IGNITE_TICKS) / (float) RAMP_TICKS);
    }

    /** El cebado como fraccion, para la barra y el brillo del cristal. */
    public float igniteRatio() {
        return charging() ? Math.min(1.0F, ticks / (float) IGNITE_TICKS) : 0.0F;
    }

    /** El boton cambio de estado: abajo arranca la cuenta, arriba la tira. */
    public ColimadorState withHeld(boolean down) {
        if (!down) {
            return OFF;
        }
        return held ? this : new ColimadorState(true, 0);
    }

    /** Un tick del reloj. Sin boton no hay reloj. */
    public ColimadorState tick() {
        return held ? new ColimadorState(true, ticks + 1) : this;
    }

    /**
     * Si este tick del haz toca pegar.
     *
     * <p>El primer pulso sale en el tick del cebado completo (rampa cero), o sea en el mismo tick
     * en que el haz aparece: un cebado de un segundo que ademas espera un cuarto de segundo para
     * el primer numero se lee como que el arma no disparo. (o_o)</p>
     */
    public boolean pulsesThisTick() {
        return firing() && (ticks - IGNITE_TICKS) % PULSE_TICKS == 0;
    }
}
