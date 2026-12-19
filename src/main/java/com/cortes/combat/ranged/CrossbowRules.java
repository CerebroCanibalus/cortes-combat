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
 * La identidad {@code speed * baseDamage == boltDamage * module.damage + level} esta en un test, y
 * es lo que impide que alguien "arregle" uno de los dos. (o_o)</p>
 *
 * <h2>El nivel de la plantilla</h2>
 *
 * <p>Un nivel {@code 0..4}: ausencia de plantilla, o plantilla de nivel 1 a 4. Cada nivel suma
 * <b>+1 de dano</b> por perno (despues del factor del modulo) y <b>+5% de velocidad</b>
 * (multiplicativo). Los demas numeros que crecen -- pernos, perforacion, radio, tirada, colmillos,
 * radio del senuelo, duracion del totem -- son escalables propios de cada modulo. (^_^)</p>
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

    /** Nivel maximo de una plantilla de refuerzo. (o_o) */
    public static final int MAX_LEVEL = 4;

    /** +1 de dano final por nivel de refuerzo. (o_o) */
    public static final float LEVEL_DAMAGE = 1.0F;

    /** +5% de velocidad por nivel de refuerzo. (o_o) */
    public static final float LEVEL_SPEED = 0.05F;

    /** Radio base del estallido del Detonante, en bloques. (mu) */
    public static final float EXPLOSION_RADIUS = 2.0F;

    /** Radio extra de la explosion por nivel de refuerzo. (o_o) */
    public static final float EXPLOSION_RADIUS_PER_LEVEL = 0.25F;

    /** Fraccion del dano de explosion que le queda al tirador (el resto se le devuelve). (o_o) */
    public static final float DETONATOR_SELF_FRACTION = 0.15F;

    /** Piso y techo del dano que el Detonante le deja al tirador. (o_o) */
    public static final float DETONATOR_SELF_MIN = 0.5F;
    public static final float DETONATOR_SELF_MAX = 2.0F;

    /** El empuje del Detonante sobre el tirador: horizontal y vertical. (o_o) */
    public static final double DETONATOR_LAUNCH_HORIZONTAL = 1.10D;
    public static final double DETONATOR_LAUNCH_VERTICAL = 0.95D;

    /** El dano de la explosion llega a {@code radio * 2}: mismo factor que vanilla. (o_o) */
    public static final double DETONATOR_RANGE_FACTOR = 2.0D;

    /** Tirada base del Arpon. (o_o) */
    public static final double PULL_STRENGTH = 1.15D;

    /** Fuerza extra del Arpon por nivel. (o_o) */
    public static final double PULL_STRENGTH_PER_LEVEL = 0.15D;

    /** Tope del tiron del Arpon al tirador: 4 s y la cuerda se rompe. (o_o) */
    public static final int HARPOON_PULL_MAX_TICKS = 80;

    /** Velocidad del tiron al tirador: continua y +50% sobre el primer valor suave. (o_o) */
    public static final float HARPOON_SELF_PULL_BASE = 0.39F;
    public static final float HARPOON_SELF_PULL_PER_LEVEL = 0.045F;

    /** Fraccion del tiron que se conserva como momentum al soltarse la cuerda. (o_o) */
    public static final double HARPOON_RELEASE_CARRY = 0.65D;

    /** Cada cuantos ticks suena el roce sutil de cuerda vanilla mientras tira. (o_o) */
    public static final int HARPOON_ROPE_SOUND_TICKS = 10;

    /** Ticks entre pernos de la rafaga secuencial de la Repeticion. (o_o) */
    public static final int REPETITION_INTERVAL_TICKS = 4;

    /** Rebotes base del Rebote (por bloques y por entidades), a nivel 0. (o_o) */
    public static final int BOUNCE_BASE = 1;

    /** Retencion de dano por cada rebote del Rebote. (o_o) */
    public static final float BOUNCE_DECAY = 0.85F;

    /** Asistencia sutil del Rebote: cono y mezcla maxima hacia una entidad cercana. (o_o) */
    public static final double BOUNCE_AIM_CONE_DEGREES = 30.0D;
    public static final double BOUNCE_AIM_BLEND = 0.18D;
    public static final double BOUNCE_SEEK_RADIUS = 16.0D;

    /** Colmillos de la Carnada de Invocador, base y por nivel, y su radio. (o_o) */
    public static final int FANGS_BASE = 4;
    public static final int FANGS_PER_LEVEL = 2;
    public static final float FANGS_BASE_RADIUS = 2.5F;
    public static final float FANGS_RADIUS_PER_LEVEL = 0.5F;

    /** Fraccion del dano de los colmillos que vuelve como cura al tirador. (o_o) */
    public static final float FANGS_HEAL_FRACTION = 0.25F;

    /** Ticks de inmovilizacion y de lentitud del Cepo, base y por nivel. (o_o) */
    public static final int SHACKLE_ROOT_BASE_TICKS = 20;
    public static final int SHACKLE_ROOT_PER_LEVEL = 10;
    public static final int SHACKLE_SLOW_BASE_TICKS = 60;
    public static final int SHACKLE_SLOW_PER_LEVEL = 10;

    /** Amplificadores del Cepo: Lentitud VI inmoviliza, Lentitud II deja renguear. (o_o) */
    public static final int SHACKLE_ROOT_AMPLIFIER = 6;
    public static final int SHACKLE_SLOW_AMPLIFIER = 1;

    /** Radio y duracion del Senuelo, base y por nivel. (o_o) */
    public static final double LURE_RADIUS_BASE = 16.0D;
    public static final double LURE_RADIUS_PER_LEVEL = 4.0D;
    public static final int LURE_BASE_TICKS = 100;
    public static final int LURE_TICKS_PER_LEVEL = 30;
    public static final int LURE_PULSE_TICKS = 20;

    /** El Senuelo pega mas a los animales que atrae. (o_o) */
    public static final float LURE_ANIMAL_DAMAGE = 1.5F;

    /** Probabilidad del Totem al matar y duracion del efecto, base y por nivel. (o_o) */
    public static final float TOTEM_CHANCE = 0.20F;
    public static final int TOTEM_BASE_TICKS = 80;
    public static final int TOTEM_TICKS_PER_LEVEL = 30;
    public static final int TOTEM_LIFETIME_TICKS = 600;
    public static final int TOTEM_PULSE_TICKS = 20;

    /** Emboscada del Sigilo: multiplicador base y por nivel, y agachado. (o_o) */
    public static final float AMBUSH_BASE = 1.4F;
    public static final float AMBUSH_PER_LEVEL = 0.1F;
    public static final float CROUCH_DAMAGE_BASE = 0.10F;
    public static final float CROUCH_DAMAGE_PER_LEVEL = 0.05F;
    public static final float CROUCH_INACCURACY_BASE = 0.6F;
    public static final float CROUCH_INACCURACY_PER_LEVEL = 0.15F;

    /** Cuanto acorta el Sigilo la distancia a la que los mobs ven al jugador, por nivel. (o_o) */
    public static final float STEALTH_DETECTION_PER_LEVEL = 0.05F;

    private CrossbowRules() {
    }

    /** El nivel se acota a 0..4: un dato roto nunca rompe una cuenta. (o_o) */
    public static int clampLevel(int level) {
        return Math.max(0, Math.min(MAX_LEVEL, level));
    }

    /** La carga que se usa de verdad: la de vanilla si el rework esta apagado. */
    public static int chargeTicks(CrossbowTuning tuning, CrossbowModule module) {
        if (!tuning.enabled()) {
            return VANILLA_CHARGE_TICKS;
        }
        float ticks = tuning.chargeTicks() * safe(module).charge();
        return Math.max(1, Math.round(ticks));
    }

    /** La velocidad del perno a nivel 0: el alcance. (o_o) */
    public static float boltSpeed(CrossbowTuning tuning, CrossbowModule module) {
        return boltSpeed(tuning, module, 0);
    }

    /** La velocidad del perno con el nivel de la plantilla. (o_o) */
    public static float boltSpeed(CrossbowTuning tuning, CrossbowModule module, int level) {
        if (!tuning.enabled()) {
            return VANILLA_BOLT_SPEED;
        }
        float speed = tuning.boltSpeed() * safe(module).speed();
        return speed * (1.0F + LEVEL_SPEED * clampLevel(level));
    }

    /**
     * El dano base del perno, que multiplicado por la velocidad da el dano final.
     *
     * <p>Apagado el rework devuelve el de vanilla, {@code 2.0}. (o_o)</p>
     */
    public static float baseDamage(CrossbowTuning tuning, CrossbowModule module) {
        return baseDamage(tuning, module, 0);
    }

    /** El dano base con el nivel de la plantilla ya incluido. (o_o) */
    public static float baseDamage(CrossbowTuning tuning, CrossbowModule module, int level) {
        if (!tuning.enabled()) {
            return (float) ARROW_BASE_DAMAGE;
        }
        float speed = Math.max(0.01F, boltSpeed(tuning, module, level));
        float finalDamage = tuning.boltDamage() * safe(module).damage()
                + LEVEL_DAMAGE * clampLevel(level);
        return finalDamage / speed;
    }

    /** El dano final a quemarropa del perno (lo que pega de verdad). (o_o) */
    public static float finalDamage(CrossbowTuning tuning, CrossbowModule module, int level) {
        if (!tuning.enabled()) {
            return (float) (ARROW_BASE_DAMAGE * VANILLA_BOLT_SPEED);
        }
        return tuning.boltDamage() * safe(module).damage() + LEVEL_DAMAGE * clampLevel(level);
    }

    /** El {@code inaccuracy} del disparo a nivel 0. (o_o) */
    public static float inaccuracy(CrossbowTuning tuning, CrossbowModule module) {
        return inaccuracy(tuning, module, 0, false);
    }

    /** El {@code inaccuracy} del disparo: agachado el Sigilo lo baja con el nivel. (o_o) */
    public static float inaccuracy(CrossbowTuning tuning, CrossbowModule module, int level,
                                   boolean sneaking) {
        if (!tuning.enabled()) {
            return 1.0F;
        }
        if (safe(module) == CrossbowModule.SIGILO && sneaking) {
            return crouchInaccuracy(level);
        }
        return safe(module).inaccuracy();
    }

    /** Precisión del Sigilo agachado: 0.6 a nivel 0, 0.0 a nivel 4. (o_o) */
    public static float crouchInaccuracy(int level) {
        return Math.max(0.0F, CROUCH_INACCURACY_BASE
                - CROUCH_INACCURACY_PER_LEVEL * clampLevel(level));
    }

    /** Cuantos pernos dispara la carga a nivel 0. (^_^) */
    public static int bolts(CrossbowModule module) {
        return Math.max(1, safe(module).bolts());
    }

    /** Cuantos pernos dispara la carga con la plantilla: 2 + nivel solo en la Repeticion. (^_^) */
    public static int bolts(CrossbowModule module, int level) {
        CrossbowModule safe = safe(module);
        if (safe == CrossbowModule.REPETICION) {
            return safe.bolts() + clampLevel(level);
        }
        return Math.max(1, safe.bolts());
    }

    /** Ticks que la Repeticion traba la recarga mientras sale la rafaga: el ultimo perno + 1. (o_o) */
    public static int repetitionLockTicks(int level) {
        return Math.max(0, bolts(CrossbowModule.REPETICION, level) - 1)
                * REPETITION_INTERVAL_TICKS + 1;
    }

    /** Perforacion con la plantilla: solo el Perno Pesado sube. (o_o) */
    public static int pierce(CrossbowModule module, int level) {
        CrossbowModule safe = safe(module);
        return safe == CrossbowModule.PERNO_PESADO ? safe.pierce() + clampLevel(level) : safe.pierce();
    }

    /** Cuanto multiplica el Perno Pesado por cada cuerpo ya atravesado. (o_o) */
    public static float pierceRamp(CrossbowModule module, int level) {
        if (safe(module) != CrossbowModule.PERNO_PESADO) {
            return 1.0F;
        }
        return 1.25F + 0.05F * clampLevel(level);
    }

    /** La apertura de la rafaga, en radianes. */
    public static float spreadRadians(CrossbowModule module) {
        return (float) Math.toRadians(safe(module).spread());
    }

    /** Fuerza del tiron del Arpon segun el nivel. (o_o) */
    public static double pullStrength(CrossbowModule module, int level) {
        if (safe(module) != CrossbowModule.ARPON) {
            return 0.0D;
        }
        return PULL_STRENGTH + PULL_STRENGTH_PER_LEVEL * clampLevel(level);
    }

    /** Velocidad continua del tiron del Arpon al tirador, +50% sobre la primera vuelta. (o_o) */
    public static double selfPullSpeed(int level) {
        return HARPOON_SELF_PULL_BASE + HARPOON_SELF_PULL_PER_LEVEL * clampLevel(level);
    }

    /** Radio del Detonante segun el nivel. (o_o) */
    public static float explosionRadius(CrossbowModule module, int level) {
        if (safe(module) != CrossbowModule.DETONANTE) {
            return EXPLOSION_RADIUS;
        }
        return EXPLOSION_RADIUS + EXPLOSION_RADIUS_PER_LEVEL * clampLevel(level);
    }

    /** Si el tirador esta en el alcance de dano de la explosion (el mismo que el de vanilla). (o_o) */
    public static boolean detonatorInRange(double distance, float radius) {
        return distance <= radius * DETONATOR_RANGE_FACTOR;
    }

    /** Lo que le queda de dano al tirador de una explosion que le hizo {@code raw}. (o_o) */
    public static float detonatorSelfDamage(float raw) {
        if (raw <= 0.0F) {
            return 0.0F;
        }
        return Math.max(DETONATOR_SELF_MIN, Math.min(DETONATOR_SELF_MAX,
                raw * DETONATOR_SELF_FRACTION));
    }

    /** Direccion horizontal del lanzamiento del Detonante, normalizada y con su fuerza. (o_o) */
    public static double[] detonatorLaunch(double dx, double dz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-6D) {
            return new double[]{0.0D, 0.0D};
        }
        return new double[]{dx / len * DETONATOR_LAUNCH_HORIZONTAL,
                dz / len * DETONATOR_LAUNCH_HORIZONTAL};
    }

    /** Multiplicador de emboscada del Sigilo: 1.4 a nivel 0, 1.8 a nivel 4. (o_o) */
    public static float ambushMultiplier(CrossbowModule module, int level) {
        if (safe(module) != CrossbowModule.SIGILO) {
            return 1.0F;
        }
        return AMBUSH_BASE + AMBUSH_PER_LEVEL * clampLevel(level);
    }

    /** Multiplicador de dano del Sigilo agachado: +10% a nivel 0, +30% a nivel 4. (o_o) */
    public static float crouchDamageMultiplier(CrossbowModule module, int level) {
        if (safe(module) != CrossbowModule.SIGILO) {
            return 1.0F;
        }
        return 1.0F + CROUCH_DAMAGE_BASE + CROUCH_DAMAGE_PER_LEVEL * clampLevel(level);
    }

    /** Cuanto lo ven los mobs al tirador del Sigilo: 1.0 a nivel 0, 0.8 a nivel 4. (o_o) */
    public static double stealthDetection(int level) {
        return 1.0D - STEALTH_DETECTION_PER_LEVEL * clampLevel(level);
    }

    /** Rebotes en bloque del Rebote segun el nivel. (o_o) */
    public static int blockBounces(CrossbowModule module, int level) {
        return safe(module) == CrossbowModule.REBOTE ? BOUNCE_BASE + clampLevel(level) : 0;
    }

    /** Rebotes entre entidades del Rebote segun el nivel. (o_o) */
    public static int entityBounces(CrossbowModule module, int level) {
        return safe(module) == CrossbowModule.REBOTE ? BOUNCE_BASE + clampLevel(level) : 0;
    }

    /** Cuantos colmillos salen de la Carnada con el nivel. (o_o) */
    public static int fangCount(CrossbowModule module, int level) {
        return safe(module) == CrossbowModule.CARNADA
                ? FANGS_BASE + FANGS_PER_LEVEL * clampLevel(level) : 0;
    }

    /** Radio de la onda de colmillos de la Carnada. (o_o) */
    public static float fangRadius(CrossbowModule module, int level) {
        return FANGS_BASE_RADIUS + FANGS_RADIUS_PER_LEVEL * clampLevel(level);
    }

    /** Lo que cura al tirador el dano hecho por los colmillos. (o_o) */
    public static float fangHeal(float damage) {
        return Math.max(0.0F, damage) * FANGS_HEAL_FRACTION;
    }

    /** Ticks de inmovilizacion del Cepo segun el nivel. (o_o) */
    public static int rootTicks(CrossbowModule module, int level) {
        return SHACKLE_ROOT_BASE_TICKS + SHACKLE_ROOT_PER_LEVEL * clampLevel(level);
    }

    /** Ticks de lentitud posterior del Cepo segun el nivel. (o_o) */
    public static int slowTicks(CrossbowModule module, int level) {
        return SHACKLE_SLOW_BASE_TICKS + SHACKLE_SLOW_PER_LEVEL * clampLevel(level);
    }

    /** Radio de atraccion del Senuelo segun el nivel. (o_o) */
    public static double lureRadius(CrossbowModule module, int level) {
        return LURE_RADIUS_BASE + LURE_RADIUS_PER_LEVEL * clampLevel(level);
    }

    /** Ticks que dura el Senuelo segun el nivel. (o_o) */
    public static int lureTicks(CrossbowModule module, int level) {
        return LURE_BASE_TICKS + LURE_TICKS_PER_LEVEL * clampLevel(level);
    }

    /** Cuanto pega el Senuelo a un animal: multiplicador fijo sobre el dano del perno. (o_o) */
    public static float lureAnimalDamage() {
        return LURE_ANIMAL_DAMAGE;
    }

    /** Ticks de Resistencia y Prisa que da el Totem segun el nivel. (o_o) */
    public static int totemTicks(CrossbowModule module, int level) {
        return TOTEM_BASE_TICKS + TOTEM_TICKS_PER_LEVEL * clampLevel(level);
    }

    /**
     * Asistencia sutil del Rebote: si la entidad cae dentro del cono, gira la direccion un poco
     * hacia ella. Devuelve la direccion (normalizada) en un array de tres doubles. (o_o)
     */
    public static double[] assist(double dx, double dy, double dz,
                                  double tx, double ty, double tz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-7D) {
            return new double[]{dx, dy, dz};
        }
        double ux = dx / len;
        double uy = dy / len;
        double uz = dz / len;
        double tlen = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tlen < 1.0E-7D) {
            return new double[]{ux, uy, uz};
        }
        double vx = tx / tlen;
        double vy = ty / tlen;
        double vz = tz / tlen;
        double dot = ux * vx + uy * vy + uz * vz;
        if (dot < Math.cos(Math.toRadians(BOUNCE_AIM_CONE_DEGREES))) {
            return new double[]{ux, uy, uz};
        }
        double k = BOUNCE_AIM_BLEND;
        double nx = ux * (1.0D - k) + vx * k;
        double ny = uy * (1.0D - k) + vy * k;
        double nz = uz * (1.0D - k) + vz * k;
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1.0E-7D) {
            return new double[]{ux, uy, uz};
        }
        return new double[]{nx / nlen, ny / nlen, nz / nlen};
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
