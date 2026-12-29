package com.cortes.combat.furfun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * El nivel de amor de un jugador: los corazones llenos. (o_o)
 *
 * <p>Sin {@code copyOnDeath} a propósito: morir (explotar de amor) lo deja en cero. (^o^)</p>
 */
public record LoveState(int love) {

    public static final LoveState EMPTY = new LoveState(0);

    public static final Codec<LoveState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("love", 0).forGetter(LoveState::love)
    ).apply(instance, LoveState::new));

    public LoveState with(int newLove) {
        return newLove == love ? this : new LoveState(newLove);
    }
}
