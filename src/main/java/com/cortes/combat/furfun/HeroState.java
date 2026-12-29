package com.cortes.combat.furfun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Lo que sobrevive a la muerte del jugador: su clase, los furros que mató y si Bungith ya salió. (o_o)
 */
public record HeroState(String heroId, int furroKills, boolean bungithSummoned) {

    public static final HeroState EMPTY = new HeroState("", 0, false);

    public static final Codec<HeroState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("hero", "").forGetter(HeroState::heroId),
            Codec.INT.optionalFieldOf("furro_kills", 0).forGetter(HeroState::furroKills),
            Codec.BOOL.optionalFieldOf("bungith_summoned", false).forGetter(HeroState::bungithSummoned)
    ).apply(instance, HeroState::new));

    /** La clase elegida, o {@code null} si el jugador todavía no eligió. (o_o) */
    public HeroClass heroClass() {
        return HeroClass.byId(heroId);
    }

    public HeroState withHero(HeroClass hero) {
        return new HeroState(hero.id(), furroKills, bungithSummoned);
    }

    public HeroState withFurroKill() {
        return new HeroState(heroId, furroKills + 1, bungithSummoned);
    }

    public HeroState withBungithSummoned() {
        return new HeroState(heroId, furroKills, true);
    }
}
