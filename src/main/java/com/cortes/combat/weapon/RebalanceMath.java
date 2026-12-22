package com.cortes.combat.weapon;

/**
 * The two one-line deltas the vanilla-tool rebalances apply, with nowhere to drift to.
 *
 * <p>Both legs read them: the 1.21.1 handlers through {@code SwordRebalance.reduced} and
 * {@code HoeRebalance.raised} (which delegate here so their tested names keep working),
 * and the 1.20.1 twins directly. One formula in one file, so a balance change cannot land
 * on one leg and miss the other. (⌒‿⌒)</p>
 */
public final class RebalanceMath {

    private RebalanceMath() {
    }

    /** The sword's point. One, and it is one: the design says one. */
    public static final float SWORD_REMOVED = 1.0F;

    /** The axe's reduction. One and a half: the design's number. */
    public static final float AXE_REMOVED = 1.5F;

    /** La pala pierde medio punto de dano en todos los tiers (retune 1.7.1b). (o_o) */
    public static final float SHOVEL_REMOVED = 0.5F;

    /** La velocidad de ataque de la azada: media-lenta, la misma en todos los tiers. (o_o) */
    public static final float HOE_ATTACK_SPEED = 0.9F;

    /** La velocidad base de ataque de un jugador; los modificadores de los items son offsets. (o_o) */
    public static final float PLAYER_BASE_ATTACK_SPEED = 4.0F;

    /** El dano total de la azada de tier base (el que lee el tooltip): 4. (o_o) */
    public static final float HOE_BASE_DAMAGE = 4.0F;

    /** Cuanto suma cada punto del bonus de dano del tier: 2 por punto (4, 6, 8, 10, 12). (o_o) */
    public static final float HOE_DAMAGE_PER_TIER = 2.0F;

    /** El delta viejo, solo para azadas ajenas que no son TieredItem: +3. (o_o) */
    public static final float HOE_ADDED = 3.0F;

    /**
     * One point off, floored at zero: a negative attack damage would turn a weapon into a
     * healer with a swing animation.
     */
    public static float swordReduced(float offset) {
        return (float) Math.max(0.0, offset - SWORD_REMOVED);
    }

    /**
     * One and a half points off, floored at zero: the axe is the weapon whose damage was
     * called ridiculous, and a negative attack damage would turn it into a healer.
     */
    public static float axeReduced(float offset) {
        return (float) Math.max(0.0, offset - AXE_REMOVED);
    }

    /** Medio punto menos de dano para la pala, con piso en cero. (o_o) */
    public static float shovelReduced(float offset) {
        return (float) Math.max(0.0, offset - SHOVEL_REMOVED);
    }

    /**
     * El dano total de la azada (tooltip) segun el bonus de dano del tier: 4 + 2 * bonus.
     * Wood y gold (bonus 0) dan 4; stone 6; iron 8; diamond 10; netherite 12; cobre 5. (o_o)
     */
    public static float hoeTotalDamage(float tierDamageBonus) {
        return HOE_BASE_DAMAGE + HOE_DAMAGE_PER_TIER * tierDamageBonus;
    }

    /** El modificador de ATTACK_DAMAGE del item: el total menos la base 1 del jugador. (o_o) */
    public static float hoeDamageModifier(float tierDamageBonus) {
        return hoeTotalDamage(tierDamageBonus) - 1.0F;
    }

    /** El modificador de ATTACK_SPEED de la azada: 0,9 - 4,0 = -3,1. (o_o) */
    public static float hoeAttackSpeedOffset() {
        return HOE_ATTACK_SPEED - PLAYER_BASE_ATTACK_SPEED;
    }

    /** Fallback para azadas ajenas sin tier: +3 al modificador que ya traen. (o_o) */
    public static float hoeRaised(float offset) {
        return offset + HOE_ADDED;
    }
}
