package com.cortes.combat.warden;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Donde vive el estado del Warden y la marca de infestado, <b>sin attachments</b>. (o_o)
 *
 * <p><b>La razon es la pata de 1.20.1.</b> Ahi los attachments de 1.21.1 no existen: el proyecto
 * los esconde detras de la fachada {@code CombatState}, que en la pata vieja son capacidades. El
 * motor del Warden es compartido, asi que no puede tocar {@code ModAttachments}; y meterlo en la
 * fachada pediria tocar sus dos cuerpos para dos estados mas. {@code getPersistentData()} existe en
 * las DOS patas con la misma firma, guarda en el NBT del entity y no necesita registro: es el
 * mecanismo mas barato para un dato que solo lee nuestro propio codigo. (^_^)</p>
 *
 * <p><b>La marca de infestado es un booleano en el mismo compound</b> y no un tag de scoreboard ni
 * una lista estatica: una lista estatica seria un solo mapa para todo el server y sobreviviria al
 * cambio de mundo, que es el bug que este proyecto ya pago con la lunge. (o_o)</p>
 */
public final class WardenStore {

    /** La clave del estado del Warden dentro del compound persistente del entity. (o_o) */
    private static final String PHASE_KEY = "cortescombat_warden_phase";

    /** La clave del booleano que marca una criatura infestada. (o_o) */
    private static final String INFESTED_KEY = "cortescombat_infested";

    /** Hasta que tick el evoker no puede volver a curar a un illager infestado. (o_o) */
    private static final String EVOKER_CURE_KEY = "cortescombat_evoker_cure_until";

    /** La clave del compound con el ultimo uso de cada habilidad, por nombre. (o_o) */
    private static final String ABILITIES_KEY = "cortescombat_warden_abilities";

    /** La clave del punto donde va a emerger la excavacion en curso. (o_o) */
    private static final String DIG_TARGET_KEY = "cortescombat_warden_dig_target";

    /**
     * La clave del tick en que la excavacion tiene que estar terminada, pase lo que pase. (o_o)
     *
     * <p><b>Es el plazo del perro guardian.</b> Se cobra al empezar a hundirse y viaja en el NBT:
     * si el tramo se pierde, el chunk se guarda o el motor queda bloqueado, el tick del mundo sigue
     * corriendo y {@code WardenEngine#tick} saca al jefe de la tierra. (o_o)</p>
     */
    private static final String EARTH_UNTIL_KEY = "cortescombat_warden_earth_until";

    /** La clave del tick en que termina la salida de la tierra de un infestado. (o_o) */
    private static final String RISE_UNTIL_KEY = "cortescombat_rise_until";

    /** La clave del tick en que revienta la crisalida de un creeper infestado. (o_o) */
    private static final String CRADLE_UNTIL_KEY = "cortescombat_cradle_until";

    /** La clave de la direccion del salto con garra en curso. (o_o) */
    private static final String LEAP_KEY = "cortescombat_warden_leap";

    /** La clave del tick del mundo hasta el que dura la quietud de la apertura de la fase 2. (o_o) */
    private static final String HOLD_KEY = "cortescombat_warden_hold";

    /**
     * La clave del tick en que el jefe se rinde si no ve actividad.
     *
     * <p><b>Es una gracia, no un reloj que baja:</b> se guarda "hasta cuando" y se compara, para
     * que sobreviva a guardar y cargar el chunk sin restar nada por tick. Cero es "hay actividad".
     * (o_o)</p>
     */
    private static final String LEAVE_KEY = "cortescombat_warden_leave_until";

    /** La clave del punto al que apunta el ataque en curso, congelado al empezar. (o_o) */
    private static final String AIM_KEY = "cortescombat_warden_aim";

    /**
     * La clave del tick en que termina el requiem de la muerte. (o_o)
     *
     * <p><b>Cero es "no hay show" y por eso el cadaver se comporta como siempre.</b> Mientras el
     * numero este puesto, el {@code deathTime} del Warden se congela (mixin) y el cadaver no se
     * retira a los veinte ticks: el cuerpo aguanta lo que dura la animacion propia. (o_o)</p>
     */
    private static final String DEATH_UNTIL_KEY = "cortescombat_warden_death_until";

    /**
     * La clave del tick en que EMPEZO el requiem. (o_o)
     *
     * <p>Con el arranque y el final se calcula la edad del show <b>sin guardar un contador que
     * baja</b>: si el chunk se descarga en el medio, al volver el reloj sigue diciendo donde estaba
     * y el requiem se cierra solo. La direccion de cada alma sale del UUID del jefe, asi que no hay
     * nada mas que guardar. (o_o)</p>
     */
    private static final String DEATH_START_KEY = "cortescombat_warden_death_start";

    /**
     * La clave del tick en que termina la salida de la tierra al aparecer. (o_o)
     *
     * <p><b>La emergencia se tickea con un reloj, no con el brain.</b> El juego base solo hace
     * emerger a los Wardens nacidos del shrieker ({@code MobSpawnType.TRIGGERED}); uno invocado o
     * puesto por otro mod aparece de pie, de la nada. Con este reloj el motor le pone la pose
     * {@code EMERGING} y la saca al terminar, sin depender de que conducta este activa. (o_o)</p>
     */
    private static final String EMERGE_UNTIL_KEY = "cortescombat_warden_emerge_until";

    /**
     * La clave del tick en que termina el entierro de la retirada. (o_o)
     *
     * <p><b>Es la excavacion de vanilla, no un borrado.</b> {@code Digging} dura cien ticks con la
     * pose puesta y al terminar retira la entidad; el motor copia ese tramo para que la despedida se
     * vea. Cero es "no esta saliendo". (o_o)</p>
     */
    private static final String RETREAT_UNTIL_KEY = "cortescombat_warden_retreat_until";

    /** La clave de "la primera pista ya se dio": la primera es muy certera y las demas no. (o_o) */
    private static final String FIRST_HINT_KEY = "cortescombat_warden_first_hint";

    /**
     * El id del Warden dueno de este infestado: <b>cache para no barrer 64 bloques cada tick</b>.
     * (o_o)
     *
     * <p>Antes cada infestado preguntaba por el jefe cercano en su tick, y eso era un barrido de
     * entidades de 64 bloques por infestado por tick. Ahora se guarda el id al convertirlo y solo
     * se revalida cada {@code INFESTED_CHECK_INTERVAL}; si el jefe desaparece, se vuelve a buscar
     * entonces. (o_o)</p>
     */
    private static final String HOME_WARDEN_KEY = "cortescombat_warden_home";

    private WardenStore() {
    }

    /** El estado del Warden, o {@link WardenPhase#IDLE} si nunca escribio uno. (o_o) */
    public static WardenPhase phase(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(PHASE_KEY, Tag.TAG_COMPOUND)) {
            return WardenPhase.IDLE;
        }
        return WardenPhase.CODEC.parse(NbtOps.INSTANCE, data.getCompound(PHASE_KEY))
                .result().orElse(WardenPhase.IDLE);
    }

    /** Guarda el estado del Warden. Un encode roto deja el compound como estaba. (o_o) */
    public static void setPhase(Entity entity, WardenPhase phase) {
        WardenPhase.CODEC.encodeStart(NbtOps.INSTANCE, phase).result()
                .ifPresent(tag -> entity.getPersistentData().put(PHASE_KEY, tag));
    }

    public static boolean infested(Entity entity) {
        return entity.getPersistentData().getBoolean(INFESTED_KEY);
    }

    public static void markInfested(Entity entity) {
        entity.getPersistentData().putBoolean(INFESTED_KEY, true);
    }

    /** El evoker curo al cuerpo: vuelve a ser de los suyos. (^_^) */
    public static void clearInfested(Entity entity) {
        entity.getPersistentData().remove(INFESTED_KEY);
    }

    /** Hasta que tick el evoker espera antes de curar otra vez; cero es listo. (o_o) */
    public static long evokerCureUntil(Entity entity) {
        return entity.getPersistentData().getLong(EVOKER_CURE_KEY);
    }

    public static void setEvokerCureUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(EVOKER_CURE_KEY);
        } else {
            entity.getPersistentData().putLong(EVOKER_CURE_KEY, tick);
        }
    }

    /**
     * Si esa habilidad ya se enfrio. (o_o)
     *
     * <p><b>El reloj es el tiempo del mundo y no un contador que baja.</b> Un contador habria que
     * restarlo cada tick -- ocho restas por Warden -- y ademas se desincronizaria al descargar el
     * chunk. Guardar "cuando se uso" y comparar contra {@code getGameTime()} cuesta una lectura por
     * habilidad cuando toca elegir, y sobrevive a guardar y cargar. (o_o)</p>
     */
    public static boolean abilityReady(Entity entity, WardenAttack attack, long now) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(ABILITIES_KEY, Tag.TAG_COMPOUND)) {
            return true;
        }
        CompoundTag used = data.getCompound(ABILITIES_KEY);
        if (!used.contains(attack.name(), Tag.TAG_LONG)) {
            return true;
        }
        return now - used.getLong(attack.name()) >= attack.cooldownTicks();
    }

    /** Anota que la habilidad salio en este tick del mundo. (o_o) */
    public static void markAbilityUsed(Entity entity, WardenAttack attack, long now) {
        CompoundTag data = entity.getPersistentData();
        CompoundTag used = data.contains(ABILITIES_KEY, Tag.TAG_COMPOUND)
                ? data.getCompound(ABILITIES_KEY)
                : new CompoundTag();
        used.putLong(attack.name(), now);
        data.put(ABILITIES_KEY, used);
    }

    /**
     * Congela el punto de emergencia de la excavacion. (o_o)
     *
     * <p><b>Se guarda al EMPEZAR a hundirse, no al terminar.</b> Esa es la contra del movimiento: el
     * Warden sale donde estaba el objetivo cuando sono el aviso. Si se guardara despues, telegrafiar
     * el ataque no serviria de nada. (o_o)</p>
     */
    public static void setDigTarget(Entity entity, Vec3 at) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        entity.getPersistentData().put(DIG_TARGET_KEY, tag);
    }

    /** El punto congelado, o {@code null} si no hay excavacion en curso. (o_o) */
    public static Vec3 digTarget(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(DIG_TARGET_KEY, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag tag = data.getCompound(DIG_TARGET_KEY);
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }

    public static void clearDigTarget(Entity entity) {
        entity.getPersistentData().remove(DIG_TARGET_KEY);
    }

    /** El tick en que la excavacion tiene que estar terminada. Cero: no esta excavando. (o_o) */
    public static long earthUntil(Entity entity) {
        return entity.getPersistentData().getLong(EARTH_UNTIL_KEY);
    }

    public static void setEarthUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(EARTH_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(EARTH_UNTIL_KEY, tick);
        }
    }

    /** La direccion horizontal del salto con garra, congelada al despegar. (o_o) */
    public static void setLeap(Entity entity, Vec3 direction) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", direction.x);
        tag.putDouble("y", direction.y);
        tag.putDouble("z", direction.z);
        entity.getPersistentData().put(LEAP_KEY, tag);
    }

    /** La direccion congelada del salto, o {@code null} si no hay salto en curso. (o_o) */
    public static Vec3 leap(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(LEAP_KEY, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag tag = data.getCompound(LEAP_KEY);
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }

    public static void clearLeap(Entity entity) {
        entity.getPersistentData().remove(LEAP_KEY);
    }

    /** El tick hasta el que un infestado esta saliendo de la tierra; 0 = ya salio. (o_o) */
    public static long riseUntil(Entity entity) {
        return entity.getPersistentData().getLong(RISE_UNTIL_KEY);
    }

    public static void setRiseUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(RISE_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(RISE_UNTIL_KEY, tick);
        }
    }

    /**
     * El tick en que revienta la <b>crisalida</b>: el creeper infestado que se enraizo. (o_o)
     *
     * <p><b>Cero es "no esta enraizado".</b> Igual que {@link #riseUntil}, se guarda el tick del
     * mundo y no un contador, asi el estado sobrevive a guardar y cargar el chunk en medio de la
     * carga de tres segundos. (o_o)</p>
     */
    public static long cradleUntil(Entity entity) {
        return entity.getPersistentData().getLong(CRADLE_UNTIL_KEY);
    }

    public static void setCradleUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(CRADLE_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(CRADLE_UNTIL_KEY, tick);
        }
    }

    /**
     * El tick hasta el que el Warden se queda plantado mirando al jugador al abrir la fase 2.
     * (o_o)
     *
     * <p><b>Es un tick del mundo y no un contador que baja</b>, por lo mismo que el enfriamiento de
     * las habilidades: se guarda "hasta cuando" y se compara, asi el dato sobrevive a guardar y
     * cargar el chunk sin restarlo cada tick. Cero es "no hay quietud". (o_o)</p>
     */
    public static long holdUntil(Entity entity) {
        return entity.getPersistentData().getLong(HOLD_KEY);
    }

    public static void setHoldUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(HOLD_KEY);
        } else {
            entity.getPersistentData().putLong(HOLD_KEY, tick);
        }
    }

    /** Hasta que tick el jefe aguanta sin ver actividad. Cero: hay actividad. (o_o) */
    public static long leaveUntil(Entity entity) {
        return entity.getPersistentData().getLong(LEAVE_KEY);
    }

    public static void setLeaveUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(LEAVE_KEY);
        } else {
            entity.getPersistentData().putLong(LEAVE_KEY, tick);
        }
    }

    /** Hasta que tick dura el requiem de la muerte. Cero: no hay show. (o_o) */
    public static long deathUntil(Entity entity) {
        return entity.getPersistentData().getLong(DEATH_UNTIL_KEY);
    }

    public static void setDeathUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(DEATH_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(DEATH_UNTIL_KEY, tick);
        }
    }

    /** El tick en que arranco el requiem. Cero: no hay show. (o_o) */
    public static long deathStart(Entity entity) {
        return entity.getPersistentData().getLong(DEATH_START_KEY);
    }

    public static void setDeathStart(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(DEATH_START_KEY);
        } else {
            entity.getPersistentData().putLong(DEATH_START_KEY, tick);
        }
    }

    /** Hasta que tick dura la salida de la tierra. Cero: no esta emergiendo. (o_o) */
    public static long emergeUntil(Entity entity) {
        return entity.getPersistentData().getLong(EMERGE_UNTIL_KEY);
    }

    public static void setEmergeUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(EMERGE_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(EMERGE_UNTIL_KEY, tick);
        }
    }

    /** Hasta que tick dura el entierro de la retirada. Cero: no esta saliendo. (o_o) */
    public static long retreatUntil(Entity entity) {
        return entity.getPersistentData().getLong(RETREAT_UNTIL_KEY);
    }

    public static void setRetreatUntil(Entity entity, long tick) {
        if (tick <= 0L) {
            entity.getPersistentData().remove(RETREAT_UNTIL_KEY);
        } else {
            entity.getPersistentData().putLong(RETREAT_UNTIL_KEY, tick);
        }
    }

    /**
     * El punto al que apunta el ataque que esta cargando, <b>congelado al empezar el aviso</b>.
     * (o_o)
     *
     * <p><b>Es lo que separa un ataque esquivable de uno imposible.</b> Si la punteria se recalcula
     * en el tick del disparo, el retraso de {@code aimLagTicks} tiene que ser tan chico que el haz
     * nunca se pierde... o tan grande que nunca acierta. Congelada al empezar, la linea se VE
     * durante todo el aviso y el jugador decide: quedarse es el riesgo, moverse es la salida. El
     * punto de la linea de zarcillos y el del haz son el mismo dato. (o_o)</p>
     */
    public static void setAim(Entity entity, Vec3 at) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        entity.getPersistentData().put(AIM_KEY, tag);
    }

    /** El punto de mira congelado, o {@code null} si el ataque no guardo uno. (o_o) */
    public static Vec3 aim(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(AIM_KEY, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag tag = data.getCompound(AIM_KEY);
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }

    public static void clearAim(Entity entity) {
        entity.getPersistentData().remove(AIM_KEY);
    }

    /** Si la primera pista (la muy certera del spawn) ya se entrego. (o_o) */
    public static boolean firstHintDone(Entity entity) {
        return entity.getPersistentData().getBoolean(FIRST_HINT_KEY);
    }

    /** Marca la primera pista: al aparecer se borra para volver a regalarla. (o_o) */
    public static void setFirstHintDone(Entity entity, boolean done) {
        if (done) {
            entity.getPersistentData().putBoolean(FIRST_HINT_KEY, true);
        } else {
            entity.getPersistentData().remove(FIRST_HINT_KEY);
        }
    }

    /** El id del Warden que recluto a este infestado, o 0 si nunca se anoto. (o_o) */
    public static int homeWarden(Entity entity) {
        return entity.getPersistentData().getInt(HOME_WARDEN_KEY);
    }

    /** Anota el Warden dueno del infestado para resolverlo por id sin buscar en el mundo. (o_o) */
    public static void setHomeWarden(Entity entity, int wardenId) {
        entity.getPersistentData().putInt(HOME_WARDEN_KEY, wardenId);
    }
}
