package com.cortes.combat.special;

import com.cortes.combat.platform.CombatState;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.state.ColimadorState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El Colimador: un chorro de luz de amatista que se ceba, engorda y no se apaga hasta soltar.
 * (^_^)
 *
 * <h2>El verbo</h2>
 *
 * <p>Mantener el boton derecho ceba durante un segundo y despues deja salir el haz mientras el
 * boton siga abajo. El haz <b>duele mas cuanto mas tiempo lleva encendido</b>: la rampa de cuarenta
 * ticks lleva el dano y el grosor del 100% inicial al 250%. Soltar lo apaga todo; no hay
 * enfriamiento, porque el precio de esta arma es <b>el tiempo expuesto</b>, no un reloj.</p>
 *
 * <h2>Lo que esta primera pasada NO tiene, y por que</h2>
 *
 * <p><b>La lente.</b> El diseno cerrado pone el coste real en una lente de amatista montada en el
 * arma, con ochocientos usos. Esta pasada mide el verbo con munucion infinita; la lente es la capa
 * de balance siguiente, y cuando entre, los dos numeros de abajo se mudan a la config como todo lo
 * demas. Decirlo aca es mas util que descubrirlo jugando.</p>
 *
 * <p><b>El modelo es un placeholder</b> (la amatista prestada), y el haz se dibuja con particulas
 * del servidor en vez de con una cinta propia. El arte entra despues del verbo.</p>
 *
 * <p><b>Los numeros viven aca y no en la config</b> porque el arma todavia no tiene balance
 * publicado: moverlos antes de saber si el verbo funciona seria una llave de configuracion que se
 * cambia una vez. (o_o)</p>
 */
public final class Colimador {

    /** Radio del haz: un cuerpo. */
    private static final double BEAM_RADIUS = 0.55D;

    /** Alcance en bloques. La velocidad no existe: el haz es un rayo. */
    private static final double RANGE = 24.0D;

    /** Dano por pulso a rampa cero. */
    private static final float DAMAGE_LOW = 1.5F;

    /** Dano por pulso a rampa plena: dos veces y media, como pide el diseno. */
    private static final float DAMAGE_HIGH = 3.75F;

    private Colimador() {
    }

    /** El boton derecho, desde {@code SpecialHeldPayload}. El servidor reconcilia el borde. */
    public static void setHeld(ServerPlayer player, boolean held) {
        ColimadorState state = CombatState.colimador(player);
        ColimadorState next = held && isColimador(player.getMainHandItem())
                ? state.withHeld(true)
                : ColimadorState.OFF;
        if (!next.equals(state)) {
            CombatState.setColimador(player, next);
        }
    }

    /**
     * Un tick del chorro. Server side only.
     *
     * <p><b>El arma se fue de la mano y el chorro se apaga</b>: no es una carga que se pueda dejar
     * viva, es un rayo que sale de un cristal que ya no esta. Distinto del haz sonico, que si
     * sobrevive a soltar porque salio del pecho. (o_o)</p>
     */
    public static void tick(ServerPlayer player) {
        ColimadorState state = CombatState.colimador(player);
        if (!state.held()) {
            return;
        }
        if (!isColimador(player.getMainHandItem()) || !(player.level() instanceof ServerLevel level)) {
            CombatState.setColimador(player, ColimadorState.OFF);
            return;
        }
        ColimadorState next = state.tick();
        CombatState.setColimador(player, next);
        if (state.charging() && next.firing()) {
            // El cebado termino: el cristal canta. Es el aviso de "ahora si pega".
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
        }
        if (!next.firing()) {
            return;
        }
        Beam beam = beam(player, level);
        if (next.pulsesThisTick()) {
            burn(player, level, beam, next.ramp());
        }
        light(level, beam);
    }

    /** Si este jugador tiene el chorro encendido. */
    public static boolean isActive(ServerPlayer player) {
        return CombatState.colimador(player).firing();
    }

    /** Una sesion nueva no hereda un chorro encendido. */
    public static void clear(ServerPlayer player) {
        CombatState.setColimador(player, ColimadorState.OFF);
    }

    private static boolean isColimador(ItemStack stack) {
        return stack != null && stack.is(ModItems.COLIMADOR.get());
    }

    /** Del pecho a la mirada, cortado en el primer bloque: la cobertura es la contra. */
    private static Beam beam(ServerPlayer player, ServerLevel level) {
        Vec3 from = player.getEyePosition().subtract(0.0D, 0.18D, 0.0D)
                .add(player.getLookAngle().scale(0.30D));
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            to = hit.getLocation();
        }
        return new Beam(from, to);
    }

    /** Un pulso del chorro sobre lo que este tocando. */
    private static void burn(ServerPlayer player, ServerLevel level, Beam beam, float ramp) {
        float damage = DAMAGE_LOW + (DAMAGE_HIGH - DAMAGE_LOW) * ramp;
        DamageSource source = player.damageSources().playerAttack(player);
        AABB search = new AABB(beam.from(), beam.to()).inflate(BEAM_RADIUS + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search)) {
            if (target == player || !target.isAlive() || target.isSpectator()) {
                continue;
            }
            if (target.getBoundingBox().inflate(BEAM_RADIUS)
                    .clip(beam.from(), beam.to()).isEmpty()) {
                continue;
            }
            // La misma ventana que el haz sonico: el pulso es cada cinco ticks y la inmunidad del
            // juego son diez, asi que se limpia antes de cada golpe o la mitad no existiria.
            target.invulnerableTime = 0;
            target.hurt(source, damage);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                    3, 0.25D, 0.25D, 0.25D, 0.02D);
        }
    }

    /** Las particulas del haz: puntos blancos a lo largo y una chispa donde termina. */
    private static void light(ServerLevel level, Beam beam) {
        Vec3 delta = beam.to().subtract(beam.from());
        double length = delta.length();
        if (length < 0.2D) {
            return;
        }
        Vec3 step = delta.scale(1.0D / length);
        for (double travelled = 0.4D; travelled < length; travelled += 0.8D) {
            Vec3 at = beam.from().add(step.scale(travelled));
            level.sendParticles(ParticleTypes.END_ROD,
                    at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                beam.to().x, beam.to().y, beam.to().z, 2, 0.12D, 0.12D, 0.12D, 0.01D);
    }

    /** El trazo de este tick. */
    private record Beam(Vec3 from, Vec3 to) {
    }
}
