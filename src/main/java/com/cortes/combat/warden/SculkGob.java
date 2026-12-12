package com.cortes.combat.warden;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.fx.Shake;
import com.cortes.combat.fx.ShakeKind;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El gob de sculk que el Warden vomita: un cubo de pixeles que vuela, envenena y siembra
 * zarcillos. (o_o)
 *
 * <h2>Por que es una entidad</h2>
 *
 * <p><b>Porque se puede esquivar.</b> El ataque anterior era un pulso radial alrededor del jefe:
 * no habia nada que hacer salvo estar lejos. El vomito es lo contrario -- el Warden se planta,
 * carga y escupe algo que tarda dos tercios de segundo en caer, y un paso al costado lo deja pasar.
 * Eso pide una posicion de verdad, un arco y una colision: una entidad. (o_o)</p>
 *
 * <h2>El arco</h2>
 *
 * <p><b>La velocidad sale del punto de destino.</b> {@link #spit} divide la distancia por el tiempo
 * de vuelo y le suma media gravedad por tick al eje vertical, que es la cuenta que hace que el gob
 * caiga en el punto apuntado en {@link #FLIGHT_TICKS} ticks. No hay tabla de tiros ni ajuste a ojo:
 * el mismo numero de ticks siempre, y el punto viejo del jugador decide la distancia. (o_o)</p>
 *
 * <h2>Lo que deja</h2>
 *
 * <p><b>Veneno II tres segundos en tres bloques, y ZARCILLOS.</b> El veneno es el dano lento que
 * obliga a moverse; los zarcillos son el patron caotico que corta la salida: siete brotes al azar
 * alrededor del impacto, cada uno con su propio tono. Reusa {@link SculkTendril} entero -- es la
 * misma pared que el ataque de zarcillos, solo que puesta donde cayo el vomito. (o_o)</p>
 */
public class SculkGob extends Entity {

    /** Ticks que tarda en caer: dos tercios de segundo de vuelo visible. (o_o) */
    public static final int FLIGHT_TICKS = 14;

    /** Gravedad por tick del proyectil. (o_o) */
    private static final double GRAVITY = 0.04D;

    /**
     * El punto del arco en un tick de vuelo, <b>la MISMA cuenta que usa el disparo</b>. (o_o)
     *
     * <p>La posicion tras {@code t} ticks es {@code from + v*t - G*t*(t-1)/2} (la gravedad se aplica
     * despues del movimiento de cada tick). Sirve para que el aviso dibuje exactamente lo que va a
     * volar: si algun dia cambia la constante, cambia en un solo lugar. (o_o)</p>
     */
    public static Vec3 pathPoint(Vec3 from, Vec3 to, int tick) {
        double t = tick;
        Vec3 velocity = to.subtract(from).scale(1.0D / FLIGHT_TICKS)
                .add(0.0D, 0.5D * GRAVITY * FLIGHT_TICKS, 0.0D);
        return from.add(velocity.scale(t)).add(0.0D, -GRAVITY * t * (t - 1.0D) * 0.5D, 0.0D);
    }

    /** El radio del veneno, para que el aviso dibuje el charco con el numero real. (o_o) */
    public static double poisonRadius() {
        return POISON_RADIUS;
    }

    /** Radio del veneno, lo que dura y con que fuerza. (o_o) */
    private static final double POISON_RADIUS = 3.0D;
    private static final int POISON_TICKS = 60;
    private static final int POISON_AMPLIFIER = 1;

    /** Cuantos zarcillos caoticos siembra el impacto y hasta donde. (o_o) */
    private static final int CHAOS_TENDRILS = 7;
    private static final double CHAOS_RADIUS = 4.5D;

    /** Un gob que no cayo en este tiempo es un gob que se perdio. (o_o) */
    private static final int LIFETIME = 80;

    /**
     * El polvo de sculk del vuelo: <b>el color del bloque, no el gris de una particula</b>. (o_o)
     *
     * <p><b>Por que DUST y no mas SCULK_SOUL.</b> La nube de almas es brillante y difusa: a
     * distancia se lee como un resplandor, no como un cuerpo. El polvo tiene tamano y color propios,
     * deja una estela que se puede seguir con la mirada y es lo que hace que el gob parezca una masa
     * de sculk volando. El color es el del hongo (verde azulado claro) subido para que se vea de
     * noche. (o_o)</p>
     */
    private static final DustParticleOptions DUST = new DustParticleOptions(
            new Vector3f(0.13F, 0.72F, 0.70F), 1.15F);

    /** El Warden que lo escupio, por UUID: puede descargarse. (o_o) */
    @Nullable
    private UUID owner;

    /** El dano del impacto. Solo el impacto: los brotes del charco son el dibujo. (o_o) */
    private float damage = 9.0F;

    /** El tono de base de los zarcillos del impacto. (o_o) */
    private float pitch = 1.0F;

    public SculkGob(EntityType<?> type, Level level) {
        super(type, level);
        // Sin fisica propia: el arco lo resuelve este archivo con un raycast por tick, que es
        // predecible y no depende de si el chunk tickea colisiones. (o_o)
        this.noPhysics = true;
        this.setInvulnerable(true);
        this.setNoGravity(true);
    }

    /** Sin datos sincronizados: el gob no cuenta nada, el cliente lo dibuja con su reloj. (o_o) */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Vacio a proposito.
    }

    /** Quien lo escupio. Se llama antes de agregarlo al mundo. (o_o) */
    public void setOwner(LivingEntity warden) {
        this.owner = warden == null ? null : warden.getUUID();
    }

    /** El dano del impacto y de los zarcillos. (o_o) */
    public void setDamage(float damage) {
        this.damage = Math.max(0.0F, damage);
    }

    /** El tono base de los zarcillos del impacto. (o_o) */
    public void setPitch(float pitch) {
        this.pitch = Math.max(0.1F, pitch);
    }

    /**
     * Lo escupe hacia un punto concreto, con el arco ya resuelto. (o_o)
     *
     * <p>La division por {@link #FLIGHT_TICKS} da la velocidad horizontal y vertical necesaria para
     * que, con {@link #GRAVITY} restada cada tick, el proyectil llegue al punto en ese tiempo. El
     * medio tick de mas ({@code 0.5 * G * t}) compensa que la gravedad se aplica despues del
     * movimiento y no antes. (o_o)</p>
     */
    public void spit(Vec3 from, Vec3 to) {
        this.setPos(from.x, from.y, from.z);
        Vec3 delta = to.subtract(from);
        Vec3 velocity = delta.scale(1.0D / FLIGHT_TICKS)
                .add(0.0D, 0.5D * GRAVITY * FLIGHT_TICKS, 0.0D);
        this.setDeltaMovement(velocity);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        ServerLevel server = (ServerLevel) this.level();
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();

        // **El gob NO corrige.** Va del pecho al punto que se congelo 0,08 s antes del disparo: la
        // esquiva es moverse, y la correccion en vuelo que tenia antes convertia el ataque en algo
        // que siempre llegaba. La rafaga apunta cada gob a un punto distinto, asi que el que camina
        // deja los charcos detras. (o_o)
        Vec3 to = from.add(motion);

        // **La pared lo rompe.** El primer colisionador corta el vuelo y el veneno cae ahi. (o_o)
        BlockHitResult hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.impact(server, hit.getLocation());
            return;
        }
        // **Y un cuerpo tambien.** El gob se rompe contra el primero que baja la guardia. (o_o)
        AABB sweep = this.getBoundingBox().expandTowards(motion).inflate(0.4D);
        for (LivingEntity body : server.getEntitiesOfClass(LivingEntity.class, sweep,
                this::stopsOn)) {
            this.impact(server, body.position().add(0.0D, body.getBbHeight() * 0.5D, 0.0D));
            return;
        }

        this.setPos(to.x, to.y, to.z);
        this.setDeltaMovement(motion.x, motion.y - GRAVITY, motion.z);
        // **El rastro dice QUE es, no solo que algo vuela.** El polvo de sculk va en cada tick y
        // pegado al cuerpo: es la estela que el ojo sigue. Las almas y el pop quedan como el
        // resplandor y el chisporroteo de encima, espaciados. (o_o)
        if (ServerConfig.particles()) {
            server.sendParticles(DUST, to.x, to.y, to.z, 2, 0.07D, 0.07D, 0.07D, 0.01D);
            if (this.tickCount % 2 == 0) {
                server.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z,
                        3, 0.14D, 0.14D, 0.14D, 0.0D);
            }
            if (this.tickCount % 4 == 0) {
                server.sendParticles(ParticleTypes.SCULK_CHARGE_POP, to.x, to.y, to.z,
                        2, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        }
        // **El vuelo se oye, y ahora se oye de verdad.** Una cola de aire propia cada ocho ticks,
        // con el tono variando: el jugador puede seguir el proyectil sin mirar arriba, que es lo que
        // el aviso del arco necesita para no ser la unica pista. El chasquido de vanilla queda
        // intercalado y bajo, como el grano del material. (o_o)
        if (this.tickCount % 8 == 0) {
            SoundEvent fly = CombatSounds.event(ModSounds.SCULK_GOB_FLY);
            if (fly != null) {
                server.playSound(null, this.getX(), this.getY(), this.getZ(), fly,
                        SoundSource.HOSTILE, 0.85F,
                        0.9F + server.getRandom().nextFloat() * 0.2F);
            }
        }
        if (this.tickCount % 8 == 4) {
            server.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SCULK_CLICKING, SoundSource.HOSTILE, 0.35F, 1.5F);
        }
        if (this.tickCount >= LIFETIME) {
            this.impact(server, this.position());
        }
    }

    /** Quien corta el vuelo: nada creativo, nada infestado, nada del propio Warden. (o_o) */
    private boolean stopsOn(LivingEntity body) {
        return body.isAlive() && !body.isSpectator() && !(body instanceof Warden)
                && !WardenStore.infested(body)
                && (this.owner == null || !this.owner.equals(body.getUUID()));
    }

    /** El impacto: veneno II en area, el patron caotico de zarcillos y el ruido. (o_o) */
    private void impact(ServerLevel level, Vec3 at) {
        LivingEntity thrower = this.ownerBody(level);
        DamageSource source = thrower == null
                ? level.damageSources().generic()
                : level.damageSources().mobAttack(thrower);
        BlockPos where = BlockPos.containing(at);
        // **El golpe mojado va primero y fuerte.** El bloom y el break dicen "se rompio sculk";
        // este archivo dice que se rompio un cuerpo. A 2,0 tapa el hueco que el playtest reporto
        // como "casi no tiene sonido al impactar". (o_o)
        SoundEvent slam = CombatSounds.event(ModSounds.SCULK_GOB_IMPACT);
        if (slam != null) {
            level.playSound(null, where, slam, SoundSource.HOSTILE, 2.0F, 0.9F);
        }
        level.playSound(null, where, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE,
                1.8F, 0.7F);
        level.playSound(null, where, SoundEvents.SCULK_BLOCK_BREAK, SoundSource.BLOCKS, 1.6F, 0.6F);

        List<LivingEntity> splash = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(POISON_RADIUS));
        for (LivingEntity victim : splash) {
            if (victim == thrower || victim.isSpectator() || !victim.isAlive()
                    || victim instanceof Warden || WardenStore.infested(victim)) {
                continue;
            }
            // Veneno II: el dano que obliga a moverse, y el que hace que quedarse en el charco
            // cueste. (o_o)
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS,
                    POISON_AMPLIFIER, false, true, true));
            // **Sin resetear la invulnerabilidad: un gob, un impacto.** La rafaga de cuatro gobs
            // llega en seis ticks y antes cada uno volvia a cobrar; con los diez ticks de gracia
            // de vanilla el que se queda quieto come UN golpe por rafaga, que es lo que el
            // playtest pidio. (o_o)
            victim.hurt(source, this.damage);
        }

        // **El patron caotico es el dibujo, no otra fuente de dano.** Siete brotes que cobraban lo
        // mismo que el impacto convertian el charco en una trituradora; ahora nacen con dano cero y
        // el zarcillo los dibuja sin pegar (ver {@code SculkTendril#strike}). (o_o)
        for (int index = 0; index < CHAOS_TENDRILS; index++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = CHAOS_RADIUS * Math.sqrt(level.getRandom().nextDouble());
            double x = at.x + Math.cos(angle) * radius;
            double z = at.z + Math.sin(angle) * radius;
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(x, at.y, z));
            if (Math.abs(ground.getY() - at.y) > 4.0D) {
                continue;
            }
            SculkTendril tendril = ModEntities.SCULK_TENDRIL.get().create(level);
            if (tendril == null) {
                continue;
            }
            tendril.setOwner(thrower);
            // Cero: el brote del charco decora, no cobra. Ver la nota de arriba. (o_o)
            tendril.setDamage(0.0F);
            tendril.setPitch(this.pitch + index * 0.05F);
            tendril.moveTo(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D,
                    level.getRandom().nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(tendril);
        }

        // **El charco y el sacudon.** El impacto tiene que tener peso: un temblor de explosion y un
        // anillo de sculk del radio real del veneno, para que se vea DONDE queda el area. (o_o)
        Shake.around(level, at.x, at.y, at.z, ShakeKind.EXPLOSION);
        if (ServerConfig.particles()) {
            level.sendParticles(DUST, at.x, at.y + 0.35D, at.z, 60, 1.2D, 0.6D, 1.2D, 0.02D);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.3D, at.z, 40, 0.9D, 0.5D,
                    0.9D, 0.03D);
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, at.x, at.y + 0.3D, at.z, 28,
                    0.7D, 0.4D, 0.7D, 0.01D);
            for (int index = 0; index < 32; index++) {
                double angle = Math.PI * 2.0D * index / 32.0D;
                level.sendParticles(ParticleTypes.SCULK_CHARGE_POP,
                        at.x + Math.cos(angle) * POISON_RADIUS, at.y + 0.12D,
                        at.z + Math.sin(angle) * POISON_RADIUS, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        this.discard();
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
        tag.putFloat("Damage", this.damage);
        tag.putFloat("Pitch", this.pitch);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.damage = tag.getFloat("Damage");
        this.pitch = tag.getFloat("Pitch");
        if (tag.hasUUID("Owner")) {
            this.owner = tag.getUUID("Owner");
        }
        // Un gob a medio volar no se guarda: se descarta. Persistir un proyectil es dejar que
        // aparezca dos minutos despues, en un lugar que nadie mira, y envenene a un aldeano. (o_o)
        this.discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
