package com.cortes.combat.stance;

import com.cortes.combat.platform.CombatState;
import com.cortes.combat.state.CooldownState;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * El coste de cambiar de postura: <b>no es gratis</b>. Cuerpo 1.20.1. (o_o)
 *
 * <p><b>Mismo contrato que el gemelo de 1.21.1; cambia solo la API del modificador.</b> En
 * 1.20.1 el {@link AttributeModifier} se identifica por {@link UUID} y nombre, y la operacion
 * para un porcentaje del total se llama {@code MULTIPLY_TOTAL}; en 1.21.1 es un
 * {@code ResourceLocation} y {@code ADD_MULTIPLIED_TOTAL}. El resto -- la ventana de
 * {@link #TICKS}, el 32 %, el cooldown de la mano como bloqueo -- es identico, y por eso el
 * resto del juego (que es compartido) no nota la diferencia.</p>
 */
public final class StanceSwitch {

    /** Cuanto dura el cambio, en ticks. Coincide con la mezcla de pose del viewmodel (8). */
    public static final int TICKS = 8;

    /** Cuanto frena, como fraccion de la velocidad total. El 32 % que se pidio. */
    public static final float SLOW = 0.32F;

    /** Identidad estable del modificador, para poder retirarlo sin tocar a nadie mas. */
    private static final UUID MODIFIER_ID = UUID.fromString("6f3b9c2e-1d4a-4c3b-9a55-2f0b7c8e1a10");

    private static final Map<UUID, Long> UNTIL = new ConcurrentHashMap<>();

    private StanceSwitch() {
    }

    public static void begin(ServerPlayer player) {
        CombatState.setCooldown(player, new CooldownState(TICKS));
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_ID);
            speed.addTransientModifier(new AttributeModifier(MODIFIER_ID,
                    "cortescombat.stance_switch", -SLOW,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        UNTIL.put(player.getUUID(), player.level().getGameTime() + TICKS);
    }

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

    public static void clear(ServerPlayer player) {
        UNTIL.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_ID);
        }
    }
}
