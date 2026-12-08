package com.cortes.combat.ranged;

/**
 * Las cuentas de la ballesta, puras: sin un solo tipo de Minecraft.
 *
 * <h2>La identidad que sostiene todo</h2>
 *
 * <p>El dano de un proyectil es {@code velocidad * dano base} (1.21.1,
 * {@code AbstractArrow#onHitEntity}). Por eso {@link #boltSpeed} y {@link #baseDamage} se mueven
 * juntos: multiplicar los dos por el factor del diseno aplicaria el factor dos veces. La cuenta
 * divide el dano por la velocidad y el resultado es que <b>el numero del diseno es el que pega</b>.
 * La identidad {@code speed * baseDamage == boltDamage * module.damage} esta en un test, y es lo que
 * impide que alguien "arregle" uno de los dos. (o_o)</p>
 *
 * <h2>El alcance no es un numero aparte</h2>
 *
 * <p>El perno cae y frena exactamente como una flecha ({@code 0.99} de arrastre, {@code 0.05} de
 * gravedad), asi que <b>lo unico que decide hasta donde llega es la velocidad de salida</b>. Bajar
 * la velocidad y subir el dano base da la pistola: pega mas fuerte y llega menos, con un numero
 * menos que mantener. (^_^)</p>
 */
public final class CrossbowRules {

    /** La carga de vanilla, en ticks: {@code floor(1.25 * 20)}. */
    public static final int VANILLA_CHARGE_TICKS = 25;

    /** La velocidad de vanilla, leida de {@code CrossbowItem#ARROW_POWER}. */
    public static final float VANILLA_BOLT_SPEED = 3.15F;

    /** El dano base de una flecha en las dos patas: {@code ARROW_BASE_DAMAGE}. */
    public static final double ARROW_BASE_DAMAGE = 2.0D;

    /** El freno de vanilla mientras se usa un item. */
    public static final float VANILLA_MOVE_FACTOR = 0.2F;

    /** Radio del estallido del Detonante, en bloques. Chico: es un perno, no una granada. (mu) */
    public static final float EXPLOSION_RADIUS = 2.0F;

    /** Cuanto tira el Arpon, como velocidad aplicada al otro extremo de la cuerda. */
    public static final double PULL_STRENGTH = 1.15D;

    private CrossbowRules() {
    }

    /** La carga que se usa de verdad: la de vanilla si el rework esta apagado. */
    public static int chargeTicks(CrossbowTuning tuning, CrossbowModule module) {
        if (!tuning.enabled()) {
            return VANILLA_CHARGE_TICKS;
        }
        float ticks = tuning.chargeTicks() * safe(module).charge();
        return Math.max(1, Math.round(ticks));
    }

    /** La velocidad del perno: el alcance. (o_o) */
    public static float boltSpeed(CrossbowTuning tuning, CrossbowModule module) {
        return tuning.enabled() ? tuning.boltSpeed() * safe(module).speed() : VANILLA_BOLT_SPEED;
    }

    /**
     * El dano base del perno, que multiplicado por la velocidad da el dano final.
     *
     * <p>Apagado el rework devuelve el de vanilla, {@code 2.0}. (o_o)</p>
     */
    public static float baseDamage(CrossbowTuning tuning, CrossbowModule module) {
        if (!tuning.enabled()) {
            return (float) ARROW_BASE_DAMAGE;
        }
        float speed = Math.max(0.01F, boltSpeed(tuning, module));
        return tuning.boltDamage() * safe(module).damage() / speed;
    }

    /** El {@code inaccuracy} del disparo. (o_o) */
    public static float inaccuracy(CrossbowTuning tuning, CrossbowModule module) {
        return tuning.enabled() ? safe(module).inaccuracy() : 1.0F;
    }

    /** Cuantos pernos salen por carga. (^_^) */
    public static int bolts(CrossbowModule module) {
        return Math.max(1, safe(module).bolts());
    }

    /** La apertura de la rafaga, en radianes. */
    public static float spreadRadians(CrossbowModule module) {
        return (float) Math.toRadians(safe(module).spread());
    }

    /**
     * Lo que hay que multiplicar sobre el {@code * 0.2} que vanilla ya aplico al moverse.
     *
     * <p>La ballesta no frena, asi que el factor es cinco: devuelve la velocidad entera. (o_o)</p>
     */
    public static float moveCorrection(CrossbowTuning tuning) {
        if (!tuning.enabled()) {
            return 1.0F;
        }
        float factor = tuning.moveFactor() > 0.0F ? tuning.moveFactor() : VANILLA_MOVE_FACTOR;
        return factor / VANILLA_MOVE_FACTOR;
    }

    /** Si la ballesta no acepta encantamientos. Es la maldicion Illager del diseno. (o_o) */
    public static boolean cursed(CrossbowTuning tuning) {
        return tuning.enabled();
    }

    /**
     * Cuanto gasta este disparo de durabilidad: 0, 1 o 2 puntos.
     *
     * <p><b>El patron sale del valor de dano del stack, sin estado aparte.</b> El item ya guarda
     * cuantos puntos gasto, asi que ese numero alcanza como contador: un modulo que abarata gasta
     * cero de cada tres disparos y uno que encarece cobra doble de cada cuatro. Es determinista, no
     * necesita un componente y no se desincroniza entre el cliente y el servidor. (o_o)</p>
     */
    public static int durabilityUse(CrossbowTuning tuning, CrossbowModule module, int damageValue) {
        if (!tuning.enabled()) {
            return 1;
        }
        float factor = safe(module).durability();
        if (factor == 1.0F) {
            return 1;
        }
        if (factor < 1.0F) {
            int period = Math.max(2, Math.round(1.0F / (1.0F - factor)));
            return Math.floorMod(damageValue, period) == period - 1 ? 0 : 1;
        }
        int period = Math.max(2, Math.round(1.0F / (factor - 1.0F)));
        return Math.floorMod(damageValue, period) == period - 1 ? 2 : 1;
    }

    /** Un modulo nulo es el de nadie: la tabla nunca tiene un hueco. (o_o) */
    private static CrossbowModule safe(CrossbowModule module) {
        return module == null ? CrossbowModule.NONE : module;
    }
}
