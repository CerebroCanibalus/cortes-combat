package com.cortes.combat.state;

import com.cortes.combat.core.weapon.Hand;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Los guanteletes: la combo de cuatro golpes y el ciclo de las manos.
 *
 * <p><b>Son tres relojes en un estado, y no se pueden fusionar.</b> La combo cuenta
 * <em>golpes pegados</em> (un golpe que no llega a nadie no cuenta) y hay <b>un ciclo de manos
 * por boton</b>, que cuenta <em>golpes dados</em> (cada swing alterna la mano, pegue o no). Si se
 * fusionaran, un whiff en el medio romperia la alternancia que el jugador ve: golpearia con la
 * misma mano dos veces seguidas sin haber fallado.</p>
 *
 * <p><b>Dos ciclos y no uno, porque los botones no son la misma mano.</b> El General: el boton
 * izquierdo empieza con la main y el derecho con la offhand. Con un solo contador, el derecho
 * caia en la mitad de las veces en la mano equivocada. Con uno por boton, cada uno hace su ciclo
 * completo: izquierdo M O M O, derecho O M O M. Y como el estado es del jugador y no del item,
 * cambiar de mano en caliente no reinicia nada.</p>
 *
 * <p><b>El ciclo no se resetea al recibir dano</b>, igual que el streak del martillo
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
public record GloveCombo(int hits, int ticksSinceLastHit, int swings, int offSwings) {

    /** 3 segundos: la ventana de la combo. */
    public static final int WINDOW_TICKS = 60;

    /** Golpes para el remate: el cuarto. */
    public static final int FINISH_HITS = 4;

    public static final GloveCombo EMPTY = new GloveCombo(0, WINDOW_TICKS, 0, 0);

    public static final Codec<GloveCombo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("hits").forGetter(GloveCombo::hits),
            Codec.INT.fieldOf("ticks_since_last_hit").forGetter(GloveCombo::ticksSinceLastHit),
            Codec.INT.fieldOf("swings").forGetter(GloveCombo::swings),
            // **Opcional y con default**: un guardado de antes del ciclo por boton tiene que
            // abrir con el contador derecho en cero, que es "el derecho empieza con la offhand".
            // Sin esto, el codec tira el attachment entero y el jugador pierde la combo. (^_^)
            Codec.INT.optionalFieldOf("off_swings", 0).forGetter(GloveCombo::offSwings)
    ).apply(instance, GloveCombo::new));

    /** Un golpe que pego: la combo avanza y el reloj se reinicia. */
    public GloveCombo onHit() {
        return new GloveCombo(hits + 1, 0, swings, offSwings);
    }

    /**
     * El remate ya pego: la combo vuelve a cero y los ciclos de las manos <b>no</b>.
     *
     * <p><b>El quinto golpe es el primero de la siguiente combo, y es con la mano
     * contraria.</b> Si el ciclo se reiniciara con la combo, el remate siempre caeria con la
     * misma mano y la alternancia seria decorativa. El ciclo es del jugador, no de la
     * cadena.</p>
     */
    public GloveCombo afterFinisher() {
        return new GloveCombo(0, 0, swings, offSwings);
    }

    /** Un golpe dado: el ciclo del boton avanza, la combo no (todavia no pego). */
    public GloveCombo onSwing(Hand pressed) {
        return pressed == Hand.OFF
                ? new GloveCombo(hits, ticksSinceLastHit, swings, offSwings + 1)
                : new GloveCombo(hits, ticksSinceLastHit, swings + 1, offSwings);
    }

    /** El reloj de la ventana. */
    public GloveCombo tick() {
        if (hits == 0) {
            return this;
        }
        int since = ticksSinceLastHit + 1;
        return since >= WINDOW_TICKS
                ? new GloveCombo(0, WINDOW_TICKS, swings, offSwings)
                : withTicks(since);
    }

    private GloveCombo withTicks(int since) {
        return new GloveCombo(hits, since, swings, offSwings);
    }

    /**
     * Si el golpe que viene es el remate.
     *
     * <p><b>Se pregunta por el golpe que viene, no por el que ya pego.</b> El cuarto golpe es el
     * que pega el doble: si la pregunta fuera "la combo ya tiene cuatro" el multiplicador
     * llegaria un golpe tarde, y el jugador veria un remate en el quinto.</p>
     */
    public boolean isFinisher() {
        return hits + 1 >= FINISH_HITS;
    }

    /**
     * La mano del proximo golpe de ESE boton.
     *
     * <p><b>Cada boton arranca con su mano y despues alterna.</b> El izquierdo: main, offhand,
     * main. El derecho: offhand, main, offhand. Es la misma regla mirada desde el otro lado, y
     * por eso son dos contadores y no un "boton que decide la mano": un ciclo de un solo
     * contador haria que el derecho cayera en la mano equivocada la mitad de las veces.</p>
     *
     * @param pressed the button's hand: what the player pressed, not what it will strike with
     */
    public Hand handFor(Hand pressed) {
        boolean pair = pressed == Hand.OFF
                ? offSwings % 2 == 0
                : swings % 2 == 0;
        if (pressed == Hand.OFF) {
            return pair ? Hand.OFF : Hand.MAIN;
        }
        return pair ? Hand.MAIN : Hand.OFF;
    }

    /** El estado que arranca una cadena: los dos botones con su mano. */
    public static GloveCombo fresh() {
        return EMPTY;
    }
}
