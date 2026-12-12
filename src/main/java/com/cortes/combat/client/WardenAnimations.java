package com.cortes.combat.client;

import com.cortes.combat.anim.EntityAnimationClips;
import com.cortes.combat.warden.WardenAnimationIds;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/**
 * Las animaciones nuevas del Warden, armadas por codigo y no por el modelo de vanilla. (o_o)
 *
 * <p><b>El modelo del Warden se queda como esta.</b> Estas definiciones se aplican al final de
 * {@code WardenModel#setupAnim}, encima de la pose de vanilla, y mueven las mismas piezas con sus
 * nombres: {@code body}, {@code head}, {@code right_arm}, {@code left_arm}. Los canales son
 * <b>offsets</b> (la animacion suma, no reemplaza), asi que una animacion nueva no necesita tocar
 * el modelo ni el renderer. (o_o)</p>
 *
 * <p><b>La garra golpea con UNA mano</b>: el brazo derecho se echa atras, sube y baja con el salto;
 * el izquierdo se queda cubriendo el cuerpo. Los tiempos estan pensados para el reloj de la garra
 * (14 t de aviso + 12 t de salto): el remate cae cerca del aterrizaje. Son numeros de primera
 * pasada, para el playtest. (o_o)</p>
 */
public final class WardenAnimations {

    /** El salto con garra, de 2,3 s: carga, salto y garrazo. (o_o) */
    public static final AnimationDefinition CLAW_LEAP = clawLeap();

    /** El grito de la horda, de 1 s: el aviso entero del ataque. (o_o) */
    public static final AnimationDefinition HORDE_CALL = hordeCall();

    /** El agotamiento, de 5 s: lo que el grito le cuesta al jefe. (o_o) */
    public static final AnimationDefinition EXHAUSTED = exhausted();

    /** La embestida, de 2 s: el aviso y la carrera. (o_o) */
    public static final AnimationDefinition CHARGE = charge();

    /** El vomito, de 1 s: el aviso entero del escupitajo. (o_o) */
    public static final AnimationDefinition VOMIT = vomit();

    /**
     * El hundimiento de la excavacion: <b>1,5 s, cae de rodillas y se mete</b>. (o_o)
     *
     * <p><b>Reemplaza a la animacion de excavar de vanilla</b>, que dura cinco segundos y termina
     * con el cuerpo a −40 clavado. Este clip termina hundido y a los 30 ticks se apaga: el modelo
     * no se queda enterrado cuando la entidad sigue viva. (o_o)</p>
     */
    public static final AnimationDefinition SINK = sink();

    /** La salida: <b>1 s, del cuerpo hundido al de pie</b>, con el mismo desfase que el hundimiento. (o_o) */
    public static final AnimationDefinition RISE = rise();

    /**
     * El requiem, de 4,8 s: <b>se tambalea, cae de rodillas, se arquea y se hunde</b>. (o_o)
     *
     * <p><b>Es el clip mas largo del kit y el ultimo que se ve del jefe.</b> La primera mitad es
     * agonia (el cuerpo se dobla, la cabeza busca el techo), el centro es el orgullo herido (se
     * yergue con los brazos abiertos como en {@link #AWAKEN}) y el final es la entrega: se tira
     * hacia adelante y se va bajo tierra, que es donde termina el estallido. (o_o)</p>
     *
     * <p>Las piernas bajan con el cuerpo porque son hermanas y no hijas: sin los dos canales el
     * torso se hunde y los pies quedan flotando (el mismo detalle que {@link #SINK}). (o_o)</p>
     */
    public static final AnimationDefinition DEATH = death();

    /**
     * La apertura de la fase 2, de 2 s: <b>el rugido, pero mas agresivo</b>. (o_o)
     *
     * <p>Misma silueta que {@link #HORDE_CALL} -- se yergue, abre los brazos, la cabeza al techo --
     * con tres cosas encima que la vuelven otra cosa: el cuerpo se arquea mas, los brazos se abren
     * mas y el final <b>no vuelve a neutral</b>: se tira hacia adelante con los brazos bajando, como
     * el que ya decidio. Es la unica animacion del kit que termina con el jefe ya en movimiento.
     * (o_o)</p>
     */
    public static final AnimationDefinition AWAKEN = awaken();

    /**
     * La lanza sonica, de 3 s: <b>carga al pecho y lo suelta</b>. (o_o)
     *
     * <p>El aviso dura 2 s y el haz 1 s (40 y 20 ticks en la tabla). La primera mitad junta los dos
     * brazos contra el pecho y echa la cabeza atras -- el cuerpo se arma; a los 2 s los brazos se
     * tiran adelante y la cabeza se clava en la linea. Es el ataque mas largo del kit y por eso es
     * el que mas necesita que el cuerpo diga lo que va a pasar. (o_o)</p>
     */
    public static final AnimationDefinition SONIC_LANCE = sonicLance();

    /**
     * Los zarcillos, de 2,5 s: <b>clava las manos en el piso</b> y los brota en fila. (o_o)
     *
     * <p>La silueta comunica "esto es del piso": los dos brazos bajan, el cuerpo se dobla y la
     * cabeza mira el suelo. Los brotes salen ordenados delante, asi que el Warden tiene que quedarse
     * quieto mientras dura -- la animacion es la promesa de que no se mueve. (o_o)</p>
     */
    public static final AnimationDefinition TENDRILS = tendrils();

    private WardenAnimations() {
    }

    /** Registra los clips del Warden en la libreria; se llama en el arranque del cliente. (o_o) */
    public static void register() {
        EntityAnimationClips.register(WardenAnimationIds.CLAW_LEAP, CLAW_LEAP);
        EntityAnimationClips.register(WardenAnimationIds.HORDE_CALL, HORDE_CALL);
        EntityAnimationClips.register(WardenAnimationIds.EXHAUSTED, EXHAUSTED);
        EntityAnimationClips.register(WardenAnimationIds.CHARGE, CHARGE);
        EntityAnimationClips.register(WardenAnimationIds.VOMIT, VOMIT);
        EntityAnimationClips.register(WardenAnimationIds.AWAKEN, AWAKEN);
        EntityAnimationClips.register(WardenAnimationIds.SONIC_LANCE, SONIC_LANCE);
        EntityAnimationClips.register(WardenAnimationIds.TENDRILS, TENDRILS);
        EntityAnimationClips.register(WardenAnimationIds.SINK, SINK);
        EntityAnimationClips.register(WardenAnimationIds.RISE, RISE);
        EntityAnimationClips.register(WardenAnimationIds.DEATH, DEATH);
    }

    private static AnimationDefinition clawLeap() {
        return AnimationDefinition.Builder.withLength(2.3F)
                // El brazo que golpea: se echa atras, sube por encima de la cabeza y baja en el
                // garrazo. El signo negativo es el mismo que usa el ataque de vanilla para subir
                // el brazo; el positivo lo baja hacia adelante. (o_o)
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, -70.0F, 0.0F, -12.0F),
                        key(0.65F, -120.0F, 0.0F, -18.0F),
                        key(0.85F, -150.0F, 0.0F, -10.0F),
                        key(1.20F, 35.0F, 0.0F, 8.0F),
                        key(1.35F, 15.0F, 0.0F, 4.0F),
                        key(1.70F, -5.0F, 0.0F, 0.0F),
                        key(2.30F, 0.0F, 0.0F, 0.0F)))
                // El brazo que no golpea: se cierra sobre el pecho, como cubriendose. (o_o)
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, -15.0F, 0.0F, 8.0F),
                        key(0.65F, -25.0F, 0.0F, 12.0F),
                        key(1.20F, -35.0F, 0.0F, 15.0F),
                        key(1.70F, -10.0F, 0.0F, 4.0F),
                        key(2.30F, 0.0F, 0.0F, 0.0F)))
                // El cuerpo se echa atras en la carga y se tira adelante en el salto. (o_o)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 8.0F, 0.0F, 0.0F),
                        key(0.65F, 14.0F, 0.0F, -4.0F),
                        key(1.20F, 18.0F, 0.0F, -8.0F),
                        key(1.35F, 6.0F, 0.0F, -2.0F),
                        key(1.70F, 0.0F, 0.0F, 0.0F),
                        key(2.30F, 0.0F, 0.0F, 0.0F)))
                // La cabeza sigue el golpe: mira el piso antes del garrazo. (o_o)
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, -8.0F, 0.0F, 0.0F),
                        key(0.65F, -14.0F, 0.0F, 0.0F),
                        key(1.20F, 18.0F, 0.0F, 0.0F),
                        key(1.50F, 0.0F, 0.0F, 0.0F),
                        key(2.30F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * El grito de la horda, de un segundo: <b>se yergue, abre los brazos y grita</b>. (o_o)
     *
     * <p>Es el aviso entero del ataque (20 t): el Warden se planta y la silueta cambia de "camina"
     * a "se abre", que es lo que el jugador tiene que poder leer de reojo. Los brazos van arriba y
     * afuera, la espalda se arquea y la cabeza mira al techo. (o_o)</p>
     */
    private static AnimationDefinition hordeCall() {
        return AnimationDefinition.Builder.withLength(1.0F)
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, -150.0F, 0.0F, 22.0F),
                        key(0.60F, -165.0F, 0.0F, 28.0F),
                        key(0.85F, -150.0F, 0.0F, 22.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, -150.0F, 0.0F, -22.0F),
                        key(0.60F, -165.0F, 0.0F, -28.0F),
                        key(0.85F, -150.0F, 0.0F, -22.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, -14.0F, 0.0F, 0.0F),
                        key(0.60F, -18.0F, 0.0F, 0.0F),
                        key(0.85F, -12.0F, 0.0F, 0.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, -26.0F, 0.0F, 0.0F),
                        key(0.60F, -32.0F, 0.0F, 0.0F),
                        key(0.85F, -20.0F, 0.0F, 0.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * El agotamiento, de cinco segundos: <b>se dobla hacia adelante y se queda sin aire</b>. (o_o)
     *
     * <p>Es la contracara del grito y la ventana en la que se le puede pegar: la cabeza baja, los
     * brazos cuelgan y el cuerpo respira con dos micro-oscilaciones. La duracion es cinco segundos
     * y la de verdad la manda `wardenHordeExhaustTicks`; si el numero subiera, el clip termina antes
     * y el jefe vuelve a su pose sin que el estado se haya ido, que se lee como "se recupero". (o_o)</p>
     */
    private static AnimationDefinition exhausted() {
        return AnimationDefinition.Builder.withLength(5.0F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 22.0F, 0.0F, 0.0F),
                        key(1.60F, 24.0F, 0.0F, 0.0F),
                        key(2.20F, 20.0F, 0.0F, 0.0F),
                        key(3.40F, 24.0F, 0.0F, 0.0F),
                        key(4.20F, 20.0F, 0.0F, 0.0F),
                        key(5.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 26.0F, 0.0F, 0.0F),
                        key(1.60F, 28.0F, 0.0F, 0.0F),
                        key(2.20F, 22.0F, 0.0F, 0.0F),
                        key(3.40F, 28.0F, 0.0F, 0.0F),
                        key(5.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 24.0F, 0.0F, 6.0F),
                        key(2.20F, 18.0F, 0.0F, 4.0F),
                        key(3.40F, 24.0F, 0.0F, 6.0F),
                        key(5.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 24.0F, 0.0F, -6.0F),
                        key(2.20F, 18.0F, 0.0F, -4.0F),
                        key(3.40F, 24.0F, 0.0F, -6.0F),
                        key(5.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * La embestida, de dos segundos: <b>cabeza baja y los brazos tapandola</b>. (o_o)
     *
     * <p>Cubre el aviso (18 t) y la carrera (22 t). La silueta es lo que la distingue de la garra
     * a un vistazo: en la garra un brazo sube, aca los dos se cruzan delante de la cara y el cuerpo
     * entero se tira hacia adelante. Un jugador que la ve venir tiene que salir del camino, no
     * cubrirse a tiempo. (o_o)</p>
     */
    private static AnimationDefinition charge() {
        return AnimationDefinition.Builder.withLength(2.0F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.45F, 20.0F, 0.0F, 0.0F),
                        key(0.90F, 26.0F, 0.0F, 0.0F),
                        key(1.70F, 22.0F, 0.0F, 0.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.45F, 32.0F, 0.0F, 0.0F),
                        key(0.90F, 38.0F, 0.0F, 0.0F),
                        key(1.70F, 34.0F, 0.0F, 0.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                // Los brazos suben y se cruzan sobre la cabeza: el escudo de carne de la
                // embestida. El Z opuesto los junta en vez de abrirlos. (o_o)
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.45F, -105.0F, 0.0F, -38.0F),
                        key(0.90F, -112.0F, 0.0F, -44.0F),
                        key(1.70F, -108.0F, 0.0F, -40.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.45F, -105.0F, 0.0F, 38.0F),
                        key(0.90F, -112.0F, 0.0F, 44.0F),
                        key(1.70F, -108.0F, 0.0F, 40.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * El vomito, de un segundo: <b>se hecha atras y escupe</b>. (o_o)
     *
     * <p>Es el aviso entero (20 t). El cuerpo se arquea, la cabeza sube y despues se tira adelante
     * con el escupitajo: un jugador que ve la cabeza irse atras sabe que algo va a volar, y tiene
     * el tiempo justo para apartarse. (o_o)</p>
     */
    private static AnimationDefinition vomit() {
        return AnimationDefinition.Builder.withLength(1.3F)
                // **Primero aspira, despues echa el cuerpo adelante, despues se sacude.** La versión
                // anterior tenia una sola arcada; con dos y un rebote el ataque se lee como un
                // cuerpo que se rompe, no como una cabeza que gira. (o_o)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -9.0F, 0.0F, 0.0F),
                        key(0.38F, -14.0F, 0.0F, 0.0F),
                        key(0.52F, 24.0F, 0.0F, 0.0F),
                        key(0.62F, 14.0F, 0.0F, 0.0F),
                        key(0.72F, 20.0F, 0.0F, 0.0F),
                        key(0.88F, 6.0F, 0.0F, 0.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        move(0.0F, 0.0F, 0.0F, 0.0F),
                        move(0.38F, 0.0F, 5.0F, 0.0F),
                        move(0.52F, 0.0F, -7.0F, 0.0F),
                        move(0.72F, 0.0F, -3.0F, 0.0F),
                        move(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -18.0F, 0.0F, 0.0F),
                        key(0.38F, -40.0F, 0.0F, 0.0F),
                        key(0.52F, 34.0F, 0.0F, 0.0F),
                        key(0.62F, 22.0F, 0.0F, 0.0F),
                        key(0.72F, 30.0F, 0.0F, 0.0F),
                        key(0.88F, 8.0F, 0.0F, 0.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.38F, -26.0F, 0.0F, -16.0F),
                        key(0.52F, -54.0F, 0.0F, 6.0F),
                        key(0.72F, -48.0F, 0.0F, 4.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.38F, -26.0F, 0.0F, 16.0F),
                        key(0.52F, -54.0F, 0.0F, -6.0F),
                        key(0.72F, -48.0F, 0.0F, -4.0F),
                        key(1.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /** Una clave de POSICION, en pixeles de modelo: la Y va negada por la convencion de los vivos. (o_o) */
    private static Keyframe move(float time, float x, float y, float z) {
        return new Keyframe(time, KeyframeAnimations.posVec(x, y, z),
                AnimationChannel.Interpolations.CATMULLROM);
    }

    /**
     * La apertura de la fase 2: <b>el rugido con el envion final</b>. (o_o)
     *
     * <p>Los primeros tres cuartos son un grito que crece -- la inhalacion, el rugido y el pico con
     * la cabeza lo mas atras que llega el modelo -- y el ultimo cuarto es la diferencia con el grito
     * de la horda: <b>no vuelve a neutral</b>. El cuerpo se tira adelante, los brazos bajan y la
     * cabeza se clava en el jugador. El clip se corta a los 2 s porque el servidor le pide 40 ticks,
     * y el envion cae justo cuando la quietud de un segundo ya termino. (o_o)</p>
     */
    private static AnimationDefinition awaken() {
        return AnimationDefinition.Builder.withLength(2.0F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -10.0F, 0.0F, 0.0F),
                        key(0.55F, -24.0F, 0.0F, 0.0F),
                        key(0.80F, -27.0F, 0.0F, 0.0F),
                        key(1.05F, -18.0F, 0.0F, 0.0F),
                        key(1.35F, 26.0F, 0.0F, 0.0F),
                        key(1.70F, 9.0F, 0.0F, 0.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -22.0F, 0.0F, 0.0F),
                        key(0.55F, -40.0F, 0.0F, 0.0F),
                        key(0.80F, -44.0F, 0.0F, 0.0F),
                        key(1.05F, -30.0F, 0.0F, 0.0F),
                        key(1.35F, 30.0F, 0.0F, 0.0F),
                        key(1.70F, 10.0F, 0.0F, 0.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -55.0F, 0.0F, -14.0F),
                        key(0.55F, -158.0F, 0.0F, -32.0F),
                        key(0.80F, -170.0F, 0.0F, -36.0F),
                        key(1.05F, -150.0F, 0.0F, -28.0F),
                        key(1.35F, 42.0F, 0.0F, 10.0F),
                        key(1.70F, 14.0F, 0.0F, 4.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.20F, -55.0F, 0.0F, 14.0F),
                        key(0.55F, -158.0F, 0.0F, 32.0F),
                        key(0.80F, -170.0F, 0.0F, 36.0F),
                        key(1.05F, -150.0F, 0.0F, 28.0F),
                        key(1.35F, 42.0F, 0.0F, -10.0F),
                        key(1.70F, 14.0F, 0.0F, -4.0F),
                        key(2.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * La lanza sonica: <b>se arma contra el pecho y lo suelta</b>. (o_o)
     *
     * <p>Los 2 s del aviso son la carga: los brazos suben y se juntan al pecho, la espalda se echa
     * atras y la cabeza se hunde entre los hombros. A los 2 s (clave 2.00) todo se tira adelante y
     * el cuerpo queda apuntando a la linea congelada. La ultima clave vuelve a neutral para que el
     * clip se pueda solapar con el descanso sin saltar. (o_o)</p>
     */
    private static AnimationDefinition sonicLance() {
        return AnimationDefinition.Builder.withLength(3.0F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.60F, -12.0F, 0.0F, 0.0F),
                        key(1.60F, -16.0F, 0.0F, 0.0F),
                        key(1.90F, -20.0F, 0.0F, 0.0F),
                        key(2.05F, 18.0F, 0.0F, 0.0F),
                        key(2.60F, 12.0F, 0.0F, 0.0F),
                        key(3.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.60F, 14.0F, 0.0F, 0.0F),
                        key(1.60F, 20.0F, 0.0F, 0.0F),
                        key(1.90F, 24.0F, 0.0F, 0.0F),
                        key(2.05F, -14.0F, 0.0F, 0.0F),
                        key(2.60F, -8.0F, 0.0F, 0.0F),
                        key(3.00F, 0.0F, 0.0F, 0.0F)))
                // Los brazos: al pecho, cerrados, y despues el empujon del haz. (o_o)
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.60F, -55.0F, 0.0F, -22.0F),
                        key(1.60F, -70.0F, 0.0F, -30.0F),
                        key(1.90F, -78.0F, 0.0F, -34.0F),
                        key(2.05F, -96.0F, 0.0F, -6.0F),
                        key(2.60F, -88.0F, 0.0F, -4.0F),
                        key(3.00F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.60F, -55.0F, 0.0F, 22.0F),
                        key(1.60F, -70.0F, 0.0F, 30.0F),
                        key(1.90F, -78.0F, 0.0F, 34.0F),
                        key(2.05F, -96.0F, 0.0F, 6.0F),
                        key(2.60F, -88.0F, 0.0F, 4.0F),
                        key(3.00F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * Los zarcillos: <b>las manos al piso y el cuerpo encima de ellas</b>. (o_o)
     *
     * <p>La pose dice de donde sale el ataque. Se dobla hacia adelante, clava los dos brazos y se
     * queda ahi mientras la fila brota: es el ataque en el que el jefe promete no moverse, y el
     * cuerpo lo cumple. (o_o)</p>
     */
    private static AnimationDefinition tendrils() {
        return AnimationDefinition.Builder.withLength(2.5F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, 16.0F, 0.0F, 0.0F),
                        key(0.70F, 26.0F, 0.0F, 0.0F),
                        key(1.80F, 24.0F, 0.0F, 0.0F),
                        key(2.50F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, 18.0F, 0.0F, 0.0F),
                        key(0.70F, 30.0F, 0.0F, 0.0F),
                        key(1.80F, 26.0F, 0.0F, 0.0F),
                        key(2.50F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, 40.0F, 0.0F, -10.0F),
                        key(0.70F, 62.0F, 0.0F, -16.0F),
                        key(1.80F, 58.0F, 0.0F, -14.0F),
                        key(2.50F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.30F, 40.0F, 0.0F, 10.0F),
                        key(0.70F, 62.0F, 0.0F, 16.0F),
                        key(1.80F, 58.0F, 0.0F, 14.0F),
                        key(2.50F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * El hundimiento: <b>el cuerpo baja dos bloques y se dobla hacia adelante</b>. (o_o)
     *
     * <p>Las piernas son hermanas del cuerpo en el modelo del Warden, asi que bajan por su cuenta:
     * sin eso el torso se hunde y los pies quedan flotando en el pasto. El ultimo keyframe deja el
     * cuerpo a −30 (unos dos bloques), que es donde el clip se apaga y el motor lo vuelve
     * invisible. (o_o)</p>
     */
    private static AnimationDefinition sink() {
        return AnimationDefinition.Builder.withLength(1.5F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 12.0F, 0.0F, 0.0F),
                        key(0.95F, 52.0F, 0.0F, 0.0F),
                        key(1.50F, 74.0F, 0.0F, 0.0F)))
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(0.35F, 0.0F, -7.0F, 0.0F),
                        pos(0.95F, 0.0F, -18.0F, 0.0F),
                        pos(1.50F, 0.0F, -30.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 14.0F, 0.0F, 0.0F),
                        key(0.95F, 34.0F, 0.0F, 0.0F),
                        key(1.50F, 44.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 18.0F, 0.0F, -6.0F),
                        key(0.95F, 42.0F, 0.0F, -10.0F),
                        key(1.50F, 56.0F, 0.0F, -8.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.35F, 18.0F, 0.0F, 6.0F),
                        key(0.95F, 42.0F, 0.0F, 10.0F),
                        key(1.50F, 56.0F, 0.0F, 8.0F)))
                .addAnimation("right_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(0.35F, 0.0F, -4.0F, 0.0F),
                        pos(0.95F, 0.0F, -9.0F, 0.0F),
                        pos(1.50F, 0.0F, -14.0F, 0.0F)))
                .addAnimation("left_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(0.35F, 0.0F, -4.0F, 0.0F),
                        pos(0.95F, 0.0F, -9.0F, 0.0F),
                        pos(1.50F, 0.0F, -14.0F, 0.0F)))
                .build();
    }

    /**
     * La salida: <b>el mismo camino al reves, en un segundo</b>. (o_o)
     *
     * <p>El primer keyframe tiene que ser EXACTAMENTE el ultimo del hundimiento (−30 el cuerpo,
     * −14 las piernas): el clip anterior se apaga y este arranca en el mismo tick, y si los dos
     * numeros no coinciden se ve un salto de dos bloques. (o_o)</p>
     */
    private static AnimationDefinition rise() {
        return AnimationDefinition.Builder.withLength(1.0F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 74.0F, 0.0F, 0.0F),
                        key(0.55F, 40.0F, 0.0F, 0.0F),
                        key(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, -30.0F, 0.0F),
                        pos(0.55F, 0.0F, -12.0F, 0.0F),
                        pos(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 44.0F, 0.0F, 0.0F),
                        key(0.55F, 20.0F, 0.0F, 0.0F),
                        key(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 56.0F, 0.0F, -8.0F),
                        key(0.55F, 30.0F, 0.0F, -4.0F),
                        key(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 56.0F, 0.0F, 8.0F),
                        key(0.55F, 30.0F, 0.0F, 4.0F),
                        key(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("right_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, -14.0F, 0.0F),
                        pos(0.55F, 0.0F, -6.0F, 0.0F),
                        pos(1.0F, 0.0F, 0.0F, 0.0F)))
                .addAnimation("left_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, -14.0F, 0.0F),
                        pos(0.55F, 0.0F, -6.0F, 0.0F),
                        pos(1.0F, 0.0F, 0.0F, 0.0F)))
                .build();
    }

    /**
     * El requiem: <b>agonia, orgullo y entrega en 4,8 s</b>. (o_o)
     *
     * <p>Los keyframes siguen el show del servidor: a 1 s ya se dobla, a 2,2 s esta de rodillas, a
     * 3,2 s se yergue con los brazos abiertos y a 4,8 s se hunde -- que es el tick del estallido y
     * el ultimo en que el cadaver existe. (o_o)</p>
     */
    private static AnimationDefinition death() {
        return AnimationDefinition.Builder.withLength(4.8F)
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.5F, -8.0F, 0.0F, 4.0F),
                        key(1.0F, 18.0F, 0.0F, -3.0F),
                        key(2.2F, 30.0F, 0.0F, 0.0F),
                        key(3.2F, -12.0F, 0.0F, 0.0F),
                        key(4.0F, 8.0F, 0.0F, 0.0F),
                        key(4.8F, 66.0F, 0.0F, 0.0F)))
                .addAnimation("body", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(1.0F, 0.0F, -4.0F, 0.0F),
                        pos(2.2F, 0.0F, -12.0F, 0.0F),
                        pos(3.2F, 0.0F, -6.0F, 0.0F),
                        pos(4.0F, 0.0F, -2.0F, 0.0F),
                        pos(4.8F, 0.0F, -26.0F, 0.0F)))
                .addAnimation("head", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.5F, -16.0F, 0.0F, 0.0F),
                        key(1.2F, 22.0F, 0.0F, 0.0F),
                        key(2.2F, 30.0F, 0.0F, 0.0F),
                        key(3.2F, -38.0F, 0.0F, 0.0F),
                        key(4.0F, -20.0F, 0.0F, 0.0F),
                        key(4.8F, 46.0F, 0.0F, 0.0F)))
                .addAnimation("right_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.9F, 20.0F, 0.0F, -10.0F),
                        key(2.2F, 10.0F, 0.0F, -6.0F),
                        key(3.2F, -30.0F, 0.0F, -48.0F),
                        key(4.0F, -18.0F, 0.0F, -52.0F),
                        key(4.8F, 34.0F, 0.0F, -18.0F)))
                .addAnimation("left_arm", new AnimationChannel(
                        AnimationChannel.Targets.ROTATION,
                        key(0.0F, 0.0F, 0.0F, 0.0F),
                        key(0.9F, 20.0F, 0.0F, 10.0F),
                        key(2.2F, 10.0F, 0.0F, 6.0F),
                        key(3.2F, -30.0F, 0.0F, 48.0F),
                        key(4.0F, -18.0F, 0.0F, 52.0F),
                        key(4.8F, 34.0F, 0.0F, 18.0F)))
                .addAnimation("right_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(1.0F, 0.0F, -3.0F, 0.0F),
                        pos(2.2F, 0.0F, -11.0F, 0.0F),
                        pos(3.2F, 0.0F, -6.0F, 0.0F),
                        pos(4.8F, 0.0F, -26.0F, 0.0F)))
                .addAnimation("left_leg", new AnimationChannel(
                        AnimationChannel.Targets.POSITION,
                        pos(0.0F, 0.0F, 0.0F, 0.0F),
                        pos(1.0F, 0.0F, -3.0F, 0.0F),
                        pos(2.2F, 0.0F, -11.0F, 0.0F),
                        pos(3.2F, 0.0F, -6.0F, 0.0F),
                        pos(4.8F, 0.0F, -26.0F, 0.0F)))
                .build();
    }

    /** Una clave de posicion, en pixeles del modelo (16 por bloque). (o_o) */
    private static Keyframe pos(float time, float x, float y, float z) {
        return new Keyframe(time, KeyframeAnimations.posVec(x, y, z),
                AnimationChannel.Interpolations.CATMULLROM);
    }

    /** Una clave de rotacion, para no repetir la interpolacion en cada linea. (o_o) */
    private static Keyframe key(float time, float x, float y, float z) {
        return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z),
                AnimationChannel.Interpolations.CATMULLROM);
    }
}