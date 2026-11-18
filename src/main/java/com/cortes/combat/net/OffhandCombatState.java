package com.cortes.combat.net;

import com.cortes.combat.core.weapon.WeaponProfile;
import io.netty.buffer.ByteBuf;

/**
 * One other player's <b>off hand</b> combat state, as it crosses the wire. Four fields.
 *
 * <h2>Why this is its own thing and not two more fields on {@link PlayerCombatState}</h2>
 *
 * <p><b>Porque cambiar la forma de un payload rompe a un cliente con el jar anterior.</b> El
 * estado de la main son nueve campos que ya cruzan el cable, y agregar el otro dos mas
 * haria que un cliente viejo leyera los numeros equivocados: no un crash, sino nueve
 * numeros plausibles cada uno en el campo del vecino. Eso es invisible con un jugador en
 * pantalla y desastroso con dos.</p>
 *
 * <p>Y porque la pregunta es distinta: el estado de la main es "que esta haciendo este
 * jugador" y el de la offhand es "que esta haciendo <b>la otra mano</b>", que es la del
 * duelo. Un mensaje nuevo, como el del swing de la offhand y el de su estado.</p>
 *
 * <h2>Los mismos cuatro numeros que la main, y solo cuatro</h2>
 *
 * <p>El arma (el perfil, que es la decision del server), si el boton esta abajo y cuantos
 * ticks lleva abajo. Lo demas se re-deriva en el cliente: el perfil de carga se lee del item
 * que el cliente ya tiene en la offhand, y el reloj corre alla, igual que el de la main.</p>
 *
 * <p><b>Y el perfil viaja, aunque el item sea visible.</b> Por la misma razon que en la main:
 * un arma de otro mod resuelve a un perfil que solo el server puede nombrar, y dos clientes
 * con distinto conjunto de mods tienen que ponerse de acuerdo.</p>
 */
public record OffhandCombatState(int entityId, WeaponProfile weapon,
                                 boolean holding, int holdTicks) {

    /** Nothing happening, for a player this client has heard nothing about. */
    public static final OffhandCombatState STILL = new OffhandCombatState(
            -1, WeaponProfile.NONE, false, 0);

    public OffhandCombatState {
        // **Un perfil que este build no conoce no es un error.** Un cliente sin el mod que
        // agrega el arma tiene que poder dibujar al jugador igual: NONE es el perfil sin
        // tracks, asi que el arma se queda quieta en vez de romper dentro de un handler.
        if (weapon == null) {
            weapon = WeaponProfile.NONE;
        }
        if (holdTicks < 0) {
            holdTicks = 0;
        }
    }

    /**
     * Writes the four fields.
     *
     * <p><b>El arma es un ordinal, y ese es un contrato de cable</b>: insertar un perfil
     * renumera los de despues. El costo se acepta y no se esconde: los perfiles viven en un
     * enum, no se extienden en runtime, y cambiar esa lista es un cambio de protocolo
     * exactamente como mover un campo de este record. {@link WeaponProfile#byOrdinal} devuelve
     * null para uno que este build no tiene, y el constructor lo convierte en NONE.</p>
     */
    public static void encode(ByteBuf buf, OffhandCombatState state) {
        buf.writeInt(state.entityId());
        buf.writeByte(state.weapon().ordinal());
        buf.writeBoolean(state.holding());
        buf.writeInt(state.holdTicks());
    }

    /** The same, in the same order, which is the whole contract. */
    public static OffhandCombatState decode(ByteBuf buf) {
        int entityId = buf.readInt();
        WeaponProfile weapon = WeaponProfile.byOrdinal(buf.readByte());
        boolean holding = buf.readBoolean();
        int holdTicks = buf.readInt();
        return new OffhandCombatState(entityId, weapon, holding, holdTicks);
    }
}
