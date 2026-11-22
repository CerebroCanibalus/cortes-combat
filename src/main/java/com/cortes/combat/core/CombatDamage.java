package com.cortes.combat.core;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * Que dano cuenta como combate para el HUD.
 *
 * <p><b>La caida y el ahogamiento no son un golpe.</b> El cliente solo ve `hurtTime`, que sube
 * igual para todo, asi que preguntar ahi enciende la mira cuando el jugador se cae de un acantilado
 * o se queda sin aire. La decision tiene que tomarse en el servidor, donde el `DamageSource` si
 * existe, y viajar como una senal. (o_O)</p>
 *
 * <p><b>Deny-list, no allow-list.</b> Un tipo nuevo de otro mod que sea un ataque tiene que
 * contar por defecto; si olvidamos agregarlo a una allow-list, el HUD se queda mudo. Lo que se
 * excluye son las causas del entorno que nadie pidio como combate. (^o^)</p>
 */
public final class CombatDamage {

    private CombatDamage() {
    }

    /** Whether this damage should light the crosshair and the bars. */
    public static boolean isCombat(DamageSource source) {
        // Sin allow-list: un tipo de dano nuevo de otro mod cuenta como combate por defecto.
        // Solo se excluyen las causas del entorno de abajo. (^o^)
        return !environmental(source);
    }

    private static boolean environmental(DamageSource source) {
        // Caida y golpes contra el mundo.
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL)
                || source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.FALLING_STALACTITE) || source.is(DamageTypes.STALAGMITE)) {
            return true;
        }
        // Ahogo, falta de aire, hambre, frio y el cuerpo apretado.
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.STARVE)
                || source.is(DamageTypes.DRY_OUT) || source.is(DamageTypes.FREEZE)) {
            return true;
        }
        // El entorno que pincha y el clima.
        if (source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.STING) || source.is(DamageTypes.LIGHTNING_BOLT)) {
            return true;
        }
        // Fuera del mundo y otras muertes administrativas no son una pelea.
        return source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)
                || source.is(DamageTypes.OUTSIDE_BORDER) || source.is(DamageTypes.BAD_RESPAWN_POINT);
    }
}
