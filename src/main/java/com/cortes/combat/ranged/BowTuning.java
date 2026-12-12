package com.cortes.combat.ranged;

/**
 * Los cuatro numeros del arco, tal como los declara la config.
 *
 * <p><b>Un record y no cinco constantes sueltas.</b> Los cuatro se leen juntos, viajan juntos al
 * tooltip y al HUD, y cambian juntos: un arco con la ventana de 12 ticks y la velocidad de vanilla
 * es otro arco. {@code WarhammerTuning} es el mismo caso y se resolvio igual.</p>
 *
 * <p><b>{@code enabled} y no un {@code boolean} en cada lector.</b> El rework se apaga desde la
 * config, y "apagado" tiene que devolver <em>exactamente</em> los numeros de vanilla en todas las
 * puertas. Poner esa pregunta en cada llamador es cinco lugares donde olvidarla; aca hay uno.</p>
 *
 * @param drawTicks  ticks de tension hasta la potencia plena (vanilla 20)
 * @param arrowSpeed velocidad de la flecha, como factor sobre la de vanilla
 * @param arrowDamage dano de la flecha a tension plena, como factor sobre el de vanilla
 * @param moveFactor  freno al tensar, como factor de la velocidad (vanilla 0.2)
 */
public record BowTuning(boolean enabled, int drawTicks, float arrowSpeed, float arrowDamage,
                        float moveFactor) {

    /** Los numeros de vanilla, para cuando el rework esta apagado. (o_o) */
    public static final BowTuning VANILLA = new BowTuning(false, 20, 1.0F, 1.0F, 0.2F);

    /**
     * Los numeros de partida del diseno ({@code docs/ranged-design.md} §12).
     *
     * <p>Es tambien el valor que se usa cuando la config todavia no se cargo -- el mismo criterio
     * que {@code ServerConfig.combatRework()}, que contesta "si" antes de que exista la spec.</p>
     *
     * <p><b>La flecha vuela un 30 % mas rapido (1.25 -> 1.625) y el dano NO se movio.</b> Son dos
     * numeros separados a proposito: el dano final es {@code velocidad * dano base}, y
     * {@code BowRules#baseDamageScale} divide por la velocidad, asi que subir el vuelo deja el
     * golpe donde estaba. Lo que compra la velocidad es una parabola mas plana y menos tiempo en
     * el aire, que es la mitad de "el arco responde". (o_o)</p>
     */
    public static final BowTuning DESIGN = new BowTuning(true, 16, 1.625F, 1.248F, 0.45F);

    public BowTuning {
        // **Una ventana de cero divide por cero en la curva.** El TOML ya limita, pero el record
        // es lo que usan las dos patas y el fallback, y un NaN en la potencia es una flecha que
        // no sale sin una sola linea de error. (o_o)
        drawTicks = Math.max(1, drawTicks);
    }
}
