package com.cortes.combat.state;

/**
 * Lo que el servidor ya le conto al cliente sobre el Desfase de un cuerpo: el nivel mandado y
 * cuantos ticks faltan para el siguiente refresco. (o_o)
 *
 * <p>Es estado de servidor del espejo de cliente ({@code DesfaseSyncPayload}): existe para no
 * mandar un paquete por tick ni por cuerpo. Se manda cuando el nivel cambia y una vez por segundo
 * para que el reloj del cliente no derive. Puro, probado en JVM pelada. (^_^)</p>
 */
public record DesfaseSync(int amplifier, int refreshIn) {

    /** Sin nada mandado todavia. (o_o) */
    public static final DesfaseSync NONE = new DesfaseSync(-1, 0);

    /** Si el cliente recibio alguna vez un estado para este cuerpo. (o_o) */
    public boolean active() {
        return amplifier >= 0;
    }

    /** Un tick menos de espera; en cero se queda. (o_o) */
    public DesfaseSync counting() {
        return refreshIn > 0 ? new DesfaseSync(amplifier, refreshIn - 1) : this;
    }
}
