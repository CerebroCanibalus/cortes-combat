package com.cortes.combat.furfun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Lo que sobrevive a la muerte del jugador: su clase, los furros que mató, si el Helluva Bunny
 * ya salió y el contador del Fin (ticks jugados). (o_o)
 */
public record HeroState(String heroId, int furroKills, boolean helluvaSummoned, long bossClock) {

    public static final HeroState EMPTY = new HeroState("", 0, false, 0L);

    public static final Codec<HeroState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("hero", "").forGetter(HeroState::heroId),
            Codec.INT.optionalFieldOf("furro_kills", 0).forGetter(HeroState::furroKills),
            Codec.BOOL.optionalFieldOf("helluva_summoned", false).forGetter(HeroState::helluvaSummoned),
            Codec.LONG.optionalFieldOf("boss_clock", 0L).forGetter(HeroState::bossClock)
    ).apply(instance, HeroState::new));

    /** La clase elegida, o {@code null} si el jugador todavía no eligió. (o_o) */
    public HeroClass heroClass() {
        return HeroClass.byId(heroId);
    }

    public HeroState withHero(HeroClass hero) {
        return new HeroState(hero.id(), furroKills, helluvaSummoned, bossClock);
    }

    public HeroState withFurroKill() {
        return new HeroState(heroId, furroKills + 1, helluvaSummoned, bossClock);
    }

    public HeroState withHelluvaSummoned() {
        return new HeroState(heroId, furroKills, true, bossClock);
    }

    /** El contador del Fin: ticks en el mundo, congelado cuando el jefe ya salio. (o_o) */
    public HeroState withBossClock(long ticks) {
        return new HeroState(heroId, furroKills, helluvaSummoned, ticks);
    }
}
