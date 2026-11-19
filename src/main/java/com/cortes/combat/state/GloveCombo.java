package com.cortes.combat.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Los guanteletes: la combo de cuatro golpes y el ciclo de las dos manos.
 *
 * <p><b>Son dos relojes en un estado, y no se pueden fusionar.</b> La combo cuenta
 * <em>golpes pegados</em> (un golpe que no llega a nadie no cuenta) y el ciclo de las manos
 * cuenta <em>golpes dados</em> (cada swing alterna la mano, pegue o no). Si se fusionaran, un
 * whiff en el medio romperia la alternancia que el jugador ve: golpearia con la misma mano dos
 * veces seguidas sin haber fallado.</p>
 *
 * <p><b>El ciclo no se resetea al recibir daño</b>, igual que el streak del martillo
 * ({@link StreakState}): lo que lo rompe es la ventana sin golpear. La razon es la misma que
 * alla -- un arma de commitment no es un arma que funciona contra quien se queda quieto.</p>
 *
 * <p><b>La ventana son 60 ticks (3 s).</b> Los guanteletes baten a 5 ticks por golpe, asi que
 * cuatro golpes son 20 ticks: 3 s perdona una esquiva, un bloqueo y un reposition, y castiga al
 * que spamea el boton mirando al vacio.</p>
 *
 * <p><b>Puro a proposito</b>: ni Minecraft ni el juego, para que los tests corran en JVM pelada.
 * El attachment que lo lleva en el mundo es otra cosa (ver {@code ModAttachments}).</p>
 */
public record GloveCombo(int hits, int ticksSinceLastHit, int swings) {

    /** 3 segundos: la ventana de la combo. */
    public static final int WINDOW_TICKS = 60;

    /** Golpes para el remate: el cuarto. */
    public static final int FINISH_HITS = 4;

    public static final GloveCombo EMPTY = new GloveCombo(0, WINDOW_TICKS, 0);

    public static final Codec<GloveCombo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("hits").forGetter(GloveCombo::hits),
            Codec.INT.fieldOf("ticks_since_last_hit").forGetter(GloveCombo::ticksSinceLastHit),
            Codec.INT.fieldOf("swings").forGetter(GloveCombo::swings)
    ).apply(instance, GloveCombo::new));

    /** Un golpe que pegó: la combo avanza y el reloj se reinicia. */
    public GloveCombo onHit() {
        return new GloveCombo(hits + 1, 0, swings);
    }

    /**
     * El remate ya pegó: la combo vuelve a cero y el ciclo de las manos <b>no</b>.
     *
     * <p><b>El quinto golpe es el primero de la siguiente combo, y es con la mano
     * contraria.</b> Si el ciclo se reiniciara con la combo, el remate siempre caería con la
     * misma mano y la alternancia seria decorativa. El ciclo es del jugador, no de la
     * cadena.</p>
     */
    public GloveCombo afterFinisher() {
        return new GloveCombo(0, 0, swings);
    }

    /** Un golpe dado: el ciclo de las manos avanza, la combo no (todavía no pegó). */
    public GloveCombo onSwing() {
        return new GloveCombo(hits, ticksSinceLastHit, swings + 1);
    }

    /** El reloj de la ventana. */
    public GloveCombo tick() {
        if (hits == 0) {
            return this;
        }
        int since = ticksSinceLastHit + 1;
        return since >= WINDOW_TICKS ? new GloveCombo(0, WINDOW_TICKS, swings) : withTicks(since);
    }

    private GloveCombo withTicks(int since) {
        return new GloveCombo(hits, since, swings);
    }

    /**
     * Si el golpe que viene es el remate.
     *
     * <p><b>Se pregunta por el golpe que viene, no por el que ya pegó.</b> El cuarto golpe es el
     * que pega el doble: si la pregunta fuera "la combo ya tiene cuatro" el multiplicador
     * llegaria un golpe tarde, y el jugador veria un remate en el quinto.</p>
     */
    public boolean isFinisher() {
        return hits + 1 >= FINISH_HITS;
    }

    /**
     * La mano del proximo golpe: alterna.
     *
     * <p><b>El primero es con la main.</b> La main es la mano que el jugador esta mirando, y el
     * primer golpe de una cadena tiene que ser el que el jugador controla. A partir de ahi
     * alterna: la offhand, la main, la offhand.</p>
     *
     * <p>El ciclo vive en el estado y no en el item, asi que cambiar de mano en caliente no
     * reinicia la alternancia: el jugador no puede quedarse con la mano buena.</p>
     */
    public boolean isOffhandNext() {
        return swings % 2 == 1;
    }

    /** El estado que arranca una cadena: la main primero. */
    public static GloveCombo fresh() {
        return EMPTY;
    }
}
