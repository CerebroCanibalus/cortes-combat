package com.cortes.combat.stance;

import com.cortes.combat.platform.CombatState;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.state.CooldownState;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * El coste de cambiar de postura: <b>no es gratis</b>. (o_o)
 *
 * <p><b>Dos cosas a la vez, y las dos son la misma.</b> Cambiar de identidad en medio de una
 * pelea es una decision: al hacerlo el jugador queda <em>lento</em> (32 %) y <em>sin poder
 * atacar</em> hasta que el cambio termina. No son dos castigos: son la misma ventana de
 * {@link #TICKS} ticks en la que el arma se esta acomodando, y por eso comparten reloj. Un
 * cambio que solo frenara, o que solo bloqueara, seria medio pago por la misma maniobra.</p>
 *
 * <p><b>El bloqueo de ataque es el cooldown de la mano</b>, no un estado nuevo: es exactamente
 * la puerta que ya decide "este click no pega" ({@code AttackCooldown#isReady}), asi que el
 * server y el cliente ya la preguntan y no hay una segunda verdad que mantener. La lentitud es
 * un modificador transitorio de {@code MOVEMENT_SPEED} (32 % exacto, que ningun nivel de
 * Lentitud de vanilla da) que se retira en {@link #tick} cuando la ventana cierra.</p>
 *
 * <p>Server-side: el cliente predice su propio bloqueo en {@code SwingInputHandler#blockAttacks}
 * para no dibujar un golpe que el server va a rechazar, pero la autoridad es esta.</p>
 */
public final class StanceSwitch {

    /** Cuanto dura el cambio, en ticks. Coincide con la mezcla de pose del viewmodel (8). */
    public static final int TICKS = 8;

    /** Cuanto frena, como fraccion de la velocidad total. El 32 % que se pidio. */
    public static final float SLOW = 0.32F;

    /** El id del modificador de velocidad, para poder retirarlo sin tocar a nadie mas. */
    private static final ResourceLocation MODIFIER_ID = ResourceIds.rl("stance_switch");

    /** Hasta cuando dura el cambio de cada jugador, por UUID. Solo lo lee {@link #tick}. */
    private static final Map<UUID, Long> UNTIL = new ConcurrentHashMap<>();

    private StanceSwitch() {
    }

    /**
     * El jugador cambio de stance: arranca la ventana. (o_o)
     *
     * <p>Se llama <b>despues</b> de escribir el componente, para que el cooldown y la lentitud
     * describan un cambio que ya ocurrio y no uno que quiza no.</p>
     */
    public static void begin(ServerPlayer player) {
        // El ataque: el mismo cooldown de la mano que cobra cualquier swing.
        CombatState.setCooldown(player, new CooldownState(TICKS));
        // La velocidad: un modificador transitorio propio, removible por id.
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_ID);
            speed.addTransientModifier(new AttributeModifier(MODIFIER_ID, -SLOW,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        UNTIL.put(player.getUUID(), player.level().getGameTime() + TICKS);
    }

    /** Cuando la ventana cierra, la lentitud se va. Se llama desde el tick del server. (o_o) */
    public static void tick(ServerPlayer player) {
        Long until = UNTIL.get(player.getUUID());
        if (until == null) {
            return;
        }
        if (player.level().getGameTime() < until) {
            return;
        }
        UNTIL.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_ID);
        }
    }

    /** Una sesion nueva no hereda la lentitud de una conexion que ya no existe. */
    public static void clear(ServerPlayer player) {
        UNTIL.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_ID);
        }
    }
}
