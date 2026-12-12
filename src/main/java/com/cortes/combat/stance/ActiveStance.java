package com.cortes.combat.stance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Qué modo y qué stance lleva un arma ahora mismo. (o_o)
 *
 * <p>Es lo que se guarda en el componente del stack: dos ids cortos, estables y por nombre, para
 * que renombrar o reordenar no cambie las armas guardadas.</p>
 */
public record ActiveStance(String modeId, String stanceId) {

    public static final Codec<ActiveStance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("mode").forGetter(ActiveStance::modeId),
            Codec.STRING.fieldOf("stance").forGetter(ActiveStance::stanceId)
    ).apply(instance, ActiveStance::new));
}
