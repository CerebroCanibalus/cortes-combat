package com.cortes.combat.warden;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;

/**
 * Un zarcillo de sculk: la pared que brota del piso en zigzag y se salta. (o_o)
 *
 * <h2>Por que es una entidad y no una particula mas</h2>
 *
 * <p>Porque <b>lastima y se puede esquivar</b>. Los colmillos del evoker que hacian este trabajo
 * pegaban en una linea recta y con su propio arte; este ataque pide un arte propio, un camino que
 * serpentea y un golpe <em>bajo</em>. Una particula no tiene caja con la que decidir si el cuerpo
 * esta adentro ni un tick en el que cobrar. Un {@code Entity} ya trae las tres cosas y se limpia
 * solo. (o_o)</p>
 *
 * <h2>Se salta, y esa es la contra</h2>
 *
 * <p>El zarcillo vive en el piso: el veredicto es <b>los pies</b>, no la caja entera. Si el cuerpo
 * esta mas alto que {@link #JUMP_CLEAR} sobre la base del zarcillo, el golpe no existe aunque este
 * encima. Un salto lo libra; quedarse quieto, no. La linea es larga (hasta veinte bloques) pero se
 * esquiva de un brinco, que es la lectura opuesta a la de la garra y la embestida. (o_o)</p>
 *
 * <h2>El dueño es el Warden, y eso se nota</h2>
 *
 * <p>El dano sale como {@code mobAttack} del Warden: la guardia y el escudo lo comen por el arco
 * frontal y el parry lo devuelve, igual que el pisoton. Si el Warden ya no existe (se descargo el
 * chunk, murio entre medio) el golpe sale generico: el zarcillo no se vuelve inofensivo por eso.
 * (o_o)</p>
 *
 * <h2>Los infestados son de la casa</h2>
 *
 * <p>La marca de {@link WardenStore} los deja afuera, como en cualquier otra area del jefe: las
 * criaturas del sculk no se comen su propia trampa. (o_o)</p>
 */
public class SculkTendril extends Entity {

    /** Ticks de aviso en el piso: el brote se ve antes de salir. (o_o) */
    public static final int WARMUP = 8;

    /** Ticks que tarda en salir una vez que arranca: un golpe, no un crecimiento. (o_o) */
    public static final int GROW_TICKS = 3;

    /** El tick en que golpea, contado desde su nacimiento. (o_o) */
    public static final int STRIKE = WARMUP + GROW_TICKS;

    /** Ticks que vive: sube, pega y se hunde. (o_o) */
    public static final int LIFETIME = 26;

    /** Ticks de hundimiento, al final de la vida. (o_o) */
    public static final float SINK_TICKS = 6.0F;

    /** Lo que hay que subir para librarse del golpe: un salto lo pasa. (o_o) */
    public static final double JUMP_CLEAR = 0.85D;

    /**
     * Lo que dura la Trombosis del golpe: cinco segundos. (o_o)
     *
     * <p><b>Es mas larga que la lentitud que reemplazo (2 s).</b> El efecto no se siente mientras
     * dura: se siente cuando el jugador corre para salir de la linea y cada zancada le cuesta
     * vida. Dos segundos no alcanzaban para que la decision existiera.</p>
     */
    public static final int TROMBOSIS_TICKS = 100;

    /** La amplitud de la caja de golpe, en horizontal y en vertical. (o_o) */
    private static final double HIT_REACH = 0.45D;
    private static final double HIT_HEIGHT = 0.15D;

    /** El Warden que lo tiro, por UUID: la entidad puede descargarse. (o_o) */
    @Nullable
    private UUID owner;

    /** El dano del golpe, que llega desde el balance. (o_o) */
    private float damage = 6.0F;

    /** El tono con que suena este zarcillo: la linea entera arma un arpegio. (o_o) */
    private float pitch = 1.0F;

    /** Si ya cobro su golpe. Un zarcillo no pega dos veces. (o_o) */
    private boolean struck;

    public SculkTendril(EntityType<?> type, Level level) {
        super(type, level);
        // Sin fisica ni choque: brota del piso y se queda donde nace. Tambien lo saca del empuje
        // entre entidades, que en una linea de catorce seria un temblor. (o_o)
        this.noPhysics = true;
        this.setInvulnerable(true);
    }

    /**
     * Sin datos sincronizados: <b>el brote se deriva de {@code tickCount} en las dos puntas</b>, asi
     * que no hay nada que mandar. Las dos versiones de la entidad existen justamente por esta firma
     * (builder en 1.21.1, sin argumentos en 1.20.1). (o_o)
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Vacio a proposito.
    }

    /** Quien lo tiro. Se llama antes de agregarlo al mundo. (o_o) */
    public void setOwner(LivingEntity warden) {
        this.owner = warden == null ? null : warden.getUUID();
    }

    /** El dano que cobra su golpe. (o_o) */
    public void setDamage(float damage) {
        this.damage = Math.max(0.0F, damage);
    }

    /** El tono de su sonido: bajo en el primer zarcillo, alto en el ultimo. (o_o) */
    public void setPitch(float pitch) {
        this.pitch = Math.max(0.1F, pitch);
    }

    /**
     * Cuanto esta afuera, de 0 a 1: sube en {@link #WARMUP} ticks y se hunde al final. (o_o)
     *
     * <p><b>Se deriva de {@code tickCount} y no de un dato sincronizado.</b> Las dos puntas cuentan
     * los ticks de la entidad desde que nace, asi que el cliente llega al mismo numero sin un
     * paquete ni un campo extra. La fraccion de frame la suma el renderer. (o_o)</p>
     */
    public float growth(float ageTicks) {
        // **Oculto durante el aviso.** Antes subia desde el tick cero: el brote se veia crecer
        // durante medio segundo y el golpe llegaba con la punta apenas afuera. Ahora el piso avisa
        // (particulas y clics) y el zarcillo SALE de golpe en cuatro ticks: es un colmillo, no una
        // planta. (o_o)
        float rise = Mth.clamp((ageTicks - WARMUP) / (float) GROW_TICKS, 0.0F, 1.0F);
        float sink = Mth.clamp((LIFETIME - ageTicks) / SINK_TICKS, 0.0F, 1.0F);
        return Math.min(rise, sink);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        ServerLevel server = (ServerLevel) this.level();
        if (this.tickCount <= WARMUP) {
            this.warn(server);
        }
        if (this.tickCount == STRIKE - 1) {
            this.rise(server);
        }
        if (!this.struck && this.tickCount >= STRIKE) {
            this.struck = true;
            this.strike(server);
        }
        if (this.tickCount >= LIFETIME) {
            this.discard();
        }
    }

    /**
     * El aviso en el piso: <b>tierra que se mueve y un clic que sube</b>. (o_o)
     *
     * <p><b>Es la mitad que hacia que el ataque se sintiera injusto.</b> El brote salia sin aviso y
     * sin sonido; en fila, el jugador oye el clic correr hacia el desde el jefe y ve donde va a
     * salir. El clic va cada dos ticks, con el tono del zarcillo. (o_o)</p>
     */
    private void warn(ServerLevel level) {
        if (!ServerConfig.particles()) {
            return;
        }
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                        ParticleTypes.BLOCK, this.ground()),
                this.getX(), this.getY() + 0.1D, this.getZ(), 4, 0.25D, 0.1D, 0.25D, 0.02D);
        if (this.tickCount % 4 == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CLICKING,
                    SoundSource.HOSTILE, 0.5F, this.pitch + 0.3F);
        }
    }

    /** El bloque de abajo, para que la tierra sea del lugar y no marron generico. (o_o) */
    private net.minecraft.world.level.block.state.BlockState ground() {
        net.minecraft.world.level.block.state.BlockState below =
                this.level().getBlockState(this.blockPosition().below());
        return below.isAir() ? net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState() : below;
    }

    /**
     * El sonido de brotar: sculk de verdad, el bloom de siempre y <b>el golpe de salida propio</b>.
     * (o_o)
     *
     * <p><b>Tres capas y una es nueva.</b> El bloom dice "algo broto"; el archivo
     * {@code sculk_tendril_emerge.ogg} dice <em>con que peso</em>: es grave, granoso y organico, y
     * suena pasado por el tono del zarcillo para que la fila suba de tono como el arpegio del aviso.
     * Antes de esto el brote sonaba a lo mismo que cualquier bloque de sculk. (o_o)</p>
     */
    private void rise(ServerLevel level) {
        level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM,
                SoundSource.HOSTILE, 0.7F, this.pitch);
        SoundEvent emerge = CombatSounds.event(ModSounds.SCULK_TENDRIL_EMERGE);
        if (emerge != null) {
            level.playSound(null, this.blockPosition(), emerge, SoundSource.HOSTILE, 1.1F,
                    this.pitch * 0.85F);
        }
    }

    /**
     * El golpe: dano del Warden, <b>Trombosis</b> y nada para quien esta en el aire. (o_o)
     *
     * <p><b>La lentitud se fue: ahora es Trombosis.</b> Frenar al jugador era quitarle el
     * control, que es lo que hace el control mental; el zarcillo tiene que cobrarle el movimiento.
     * La Trombosis no toca la velocidad: cobra vida por cada zancada o salto mientras dura, asi
     * que la contra sigue siendo el pie -- pero correr ya no es gratis. (o_o)</p>
     *
     * <p><b>Y un brote sin dano no pega.</b> El charco del vomito siembra siete brotes decorativos
     * con dano cero; si igual aplicaran el efecto, el dibujo seria una trampa. (o_o)</p>
     */
    private void strike(ServerLevel level) {
        LivingEntity thrower = this.ownerBody(level);
        DamageSource source = thrower == null
                ? level.damageSources().generic()
                : level.damageSources().mobAttack(thrower);
        level.playSound(null, this.blockPosition(), SoundEvents.SCULK_VEIN_BREAK,
                SoundSource.HOSTILE, 0.8F, this.pitch * 1.1F);
        if (this.damage <= 0.0F) {
            return;
        }

        List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(HIT_REACH, HIT_HEIGHT, HIT_REACH));
        for (LivingEntity victim : inside) {
            if (victim == thrower || victim.isSpectator() || !victim.isAlive()
                    || victim instanceof Warden || WardenStore.infested(victim)) {
                continue;
            }
            // **El salto es la contra.** La base del zarcillo esta en el piso; los pies mas arriba
            // que JUMP_CLEAR ya estan por encima de la punta y el golpe no existe. (o_o)
            if (victim.getY() > this.getY() + JUMP_CLEAR) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (!victim.hurt(source, this.damage)) {
                continue;
            }
            // Trombosis: cinco segundos en los que correr y saltar duelen. El trabajo vive en
            // `TrombosisHandler`; el efecto es la marca. (o_o)
            victim.addEffect(new MobEffectInstance(
                    com.cortes.combat.registry.ModEffects.trombosis(), TROMBOSIS_TICKS, 0,
                    false, true, true));
            if (ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(),
                        victim.getY() + 0.4D, victim.getZ(), 6, 0.25D, 0.2D, 0.25D, 0.01D);
            }
        }
    }

    /** El cuerpo del Warden, si sigue vivo; {@code null} si el chunk se descargo. (o_o) */
    @Nullable
    private LivingEntity ownerBody(ServerLevel level) {
        if (this.owner == null) {
            return null;
        }
        Entity found = level.getEntity(this.owner);
        return found instanceof LivingEntity body && body.isAlive() ? body : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", this.tickCount);
        tag.putBoolean("Struck", this.struck);
        tag.putFloat("Damage", this.damage);
        tag.putFloat("Pitch", this.pitch);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.tickCount = tag.getInt("Age");
        this.struck = tag.getBoolean("Struck");
        this.damage = tag.getFloat("Damage");
        this.pitch = tag.getFloat("Pitch");
        if (tag.hasUUID("Owner")) {
            this.owner = tag.getUUID("Owner");
        }
        // **Un zarcillo cargado ya cobro.** Volver a brotarlo al cargar el chunk seria un segundo
        // golpe gratis y sin aviso, en un lugar donde el jugador ya no mira. (o_o)
        if (this.struck || this.tickCount >= LIFETIME) {
            this.discard();
        }
    }

    /** No se clickea ni se empuja: es escenografia que muerde. (o_o) */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
