package com.cortes.combat.warden;

import com.cortes.combat.platform.ResourceIds;

/**
 * Los ids de los clips del Warden en la libreria de animaciones. (o_o)
 *
 * <p>Viven del lado compartido y no en {@code WardenAnimations} porque los manda el servidor: el
 * cliente dibuja, pero el nombre del clip es el mismo dato en las dos puntas. (o_o)</p>
 */
public final class WardenAnimationIds {

    /** El salto con garra: carga, vuelo y garrazo de una mano. (o_o) */
    public static final String CLAW_LEAP = ResourceIds.rl("warden/claw_leap").toString();

    /** El grito de la horda: se yergue, abre los brazos y grita. (o_o) */
    public static final String HORDE_CALL = ResourceIds.rl("warden/horde_call").toString();

    /** El jefe agotado: se dobla hacia adelante y se queda sin aire. (o_o) */
    public static final String EXHAUSTED = ResourceIds.rl("warden/exhausted").toString();

    /** La embestida: cabeza baja y los brazos tapandola. (o_o) */
    public static final String CHARGE = ResourceIds.rl("warden/charge").toString();

    /** El vomito: se hecha atras y escupe. (o_o) */
    public static final String VOMIT = ResourceIds.rl("warden/vomit").toString();

    /** La apertura de la fase 2: el rugido grave que termina en un envion. (o_o) */
    public static final String AWAKEN = ResourceIds.rl("warden/awaken").toString();

    /** La lanza sonica: carga al pecho y lo suelta. Cubre el aviso y el haz. (o_o) */
    public static final String SONIC_LANCE = ResourceIds.rl("warden/sonic_lance").toString();

    /** Los zarcillos: clava las manos en el piso y los brota en fila. (o_o) */
    public static final String TENDRILS = ResourceIds.rl("warden/tendrils").toString();

    /**
     * El hundimiento de la excavacion propia: <b>un segundo y medio, y lo dibuja el mod</b>. (o_o)
     *
     * <p><b>No se usa la animacion de excavar de vanilla a proposito.</b> {@code WARDEN_DIG} dura
     * cinco segundos y termina con el cuerpo a −40; como el {@code AnimationState} se congela en el
     * ultimo keyframe, el modelo se quedaba enterrado para siempre mientras la entidad seguia
     * pegando. Un clip propio de segundo y medio termina donde tiene que terminar. (o_o)</p>
     */
    public static final String SINK = ResourceIds.rl("warden/sink").toString();

    /** La salida de la tierra: un segundo, del cuerpo hundido al de pie. (o_o) */
    public static final String RISE = ResourceIds.rl("warden/rise").toString();

    /**
     * El requiem: <b>4,8 s de muerte lenta que el CADAVER sigue dibujando</b>. (o_o)
     *
     * <p>Es el unico clip que se reproduce con la entidad ya muerta: el {@code deathTime} se congela
     * mientras dura (ver el mixin), asi que el modelo no se cae de costado a los veinte ticks y el
     * cuerpo entero es nuestro. (o_o)</p>
     */
    public static final String DEATH = ResourceIds.rl("warden/death").toString();

    private WardenAnimationIds() {
    }
}
