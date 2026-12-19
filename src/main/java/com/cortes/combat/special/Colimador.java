package com.cortes.combat.special;

import com.cortes.combat.enchant.CombatEnchantments;
import com.cortes.combat.net.ColimadorBeamPayload;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.registry.ModBlocks;
import com.cortes.combat.registry.ModEffects;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.state.ColimadorState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * El Colimador: un taladro laser de Larvikita que dana, mina en cruz y deja Residuo Astral. (o_o)
 *
 * <h2>El verbo</h2>
 *
 * <p><b>Mantener el boton IZQUIERDO</b> ceba un segundo y despues deja salir el haz mientras el
 * boton siga abajo: es un arma de mineria y el boton derecho abriria cofres por accidente. El haz
 * <b>duele mas cuanto mas tiempo lleva encendido</b>, mina una cruz de cinco bloques en el plano
 * de la cara golpeada y aplica el <b>Desfase Astral</b>: un nivel al primer toque y otro cada dos
 * segundos sobre la misma entidad, hasta cinco niveles de dano extra. (^_^)</p>
 *
 * <h2>La lente</h2>
 *
 * <p>Sin lente el arma no dispara. La lente de amatista dura ochocientos usos; el haz los gasta
 * medio a medio segun la rampa, y el encantamiento Pulido ahorra un cuarto por nivel. <b>El
 * componente se escribe al soltar, no cada tick</b>, por la misma razon que el arcabuz guarda el
 * tick de fin: escribir el stack de la mano reemplaza el ItemStack del cliente y mueve el arma. (o_o)</p>
 *
 * <p><b>Se instala agachado y con el boton izquierdo</b>, desde el inventario: el primer item lente
 * que encuentre. (^_^)</p>
 */
public final class Colimador {

    /** Radio del haz: un cuerpo. (o_o) */
    private static final double BEAM_RADIUS = 0.55D;

    /** Dano por pulso a rampa cero. (o_o) */
    private static final float DAMAGE_LOW = 1.05F;

    /** Dano por pulso a rampa plena: dos veces y media. (o_o) */
    private static final float DAMAGE_HIGH = 2.625F;

    private Colimador() {
    }

    /** El boton izquierdo, desde {@code ColimadorTriggerPayload}. El servidor reconcilia el borde. (o_o) */
    public static void setHeld(ServerPlayer player, boolean held) {
        ColimadorState state = CombatState.colimador(player);
        ItemStack stack = player.getMainHandItem();
        if (held && isColimador(stack) && player.isShiftKeyDown()) {
            // Agachado: el boton izquierdo carga una lente nueva en vez de disparar. (o_o)
            stopBeam(player, state);
            CombatState.setColimador(player, ColimadorState.OFF);
            installLens(player, stack);
            return;
        }
        if (!held) {
            flushLens(player, state, stack);
            if (state.firing()) {
                stopBeam(player, state);
            }
            if (!state.equals(ColimadorState.OFF)) {
                CombatState.setColimador(player, ColimadorState.OFF);
            }
            return;
        }
        if (!isColimador(stack)) {
            if (state.firing()) {
                stopBeam(player, state);
            }
            if (!state.equals(ColimadorState.OFF)) {
                CombatState.setColimador(player, ColimadorState.OFF);
            }
            return;
        }
        // **Sin lente ni siquiera se arranca el reloj del cebado**: apretar el gatillo con el
        // cristal roto no debe sonar ni prender la pose de carga. (o_o)
        if (WeaponData.colimadorLens(stack) <= 0) {
            if (state.firing()) {
                stopBeam(player, state);
            }
            if (!state.equals(ColimadorState.OFF)) {
                CombatState.setColimador(player, ColimadorState.OFF);
            }
            return;
        }
        ColimadorState next = state.withHeld(true);
        if (!next.equals(state)) {
            CombatState.setColimador(player, next);
        }
    }

    /**
     * Un tick del haz. Server side only. (o_o)
     * <p><b>El arma se fue de la mano y el haz se apaga</b>: no es una carga que se pueda dejar
     * viva. (^_^)</p>
     */
    public static void tick(ServerPlayer player) {
        ColimadorState state = CombatState.colimador(player);
        if (!state.held()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!isColimador(stack) || !(player.level() instanceof ServerLevel level)) {
            stopBeam(player, state);
            CombatState.setColimador(player, ColimadorState.OFF);
            return;
        }
        // **La lente se mira ANTES de tocar el reloj y del sonido de carga**: con el cristal roto
        // el boton no ceba ni suena. Antes el aviso se disparaba en el mismo tick en que el
        // `return` posterior lo apagaba, asi que el arma sonaba aunque no pudiera disparar. (o_o)
        int lens = WeaponData.colimadorLens(stack);
        if (lens <= 0) {
            stopBeam(player, state);
            if (!state.equals(ColimadorState.OFF)) {
                CombatState.setColimador(player, ColimadorState.OFF);
            }
            return;
        }
        ColimadorState next = state.tick();
        ColimadorState previous = state;
        // **El cebado suena en el borde y ANTES de la puerta del haz.** La comprobacion vivia
        // despues del `return` que sale mientras todavia no hay haz, asi que no se ejecutaba
        // nunca: el arma cargaba en silencio. (o_o)
        if (previous.ticks() == 0 && next.charging()) {
            soundAt(level, player.getX(), player.getY() + 1.0D, player.getZ(),
                    "cortescombat:colimador_charge", 1.0F, 1.0F);
        }
        if (!next.firing()) {
            CombatState.setColimador(player, next);
            return;
        }
        var access = player.level().registryAccess();
        int deriva = CombatEnchantments.level(access, stack, CombatEnchantments.DERIVA);
        int pulido = CombatEnchantments.level(access, stack, CombatEnchantments.PULIDO);
        int horizonte = CombatEnchantments.level(access, stack, CombatEnchantments.HORIZONTE);
        int cascada = CombatEnchantments.level(access, stack, CombatEnchantments.CASCADA);

        int elapsed = Math.max(0, next.ticks() - ColimadorState.IGNITE_TICKS);
        if (AstralRules.lensBurn(0, elapsed, pulido) >= lens) {
            // La lente se acabo: se guarda el cero una vez y el haz se apaga. (o_o)
            WeaponData.setColimadorLens(stack, 0);
            soundAt(level, player.getX(), player.getY() + 1.0D, player.getZ(),
                    "cortescombat:colimador_shatter", 1.0F, 1.0F);
            stopBeam(player, state);
            CombatState.setColimador(player, ColimadorState.OFF);
            return;
        }
        CombatState.setColimador(player, next);
        // **El borde del disparo**: el cebado termino y la constelacion entera sale. (o_o)
        boolean justFired = previous.charging() && next.firing();
        if (justFired) {
            // El cebado termino: la constelacion se dispara y el cristal canta detras. (o_o)
            soundAt(level, player.getX(), player.getY() + 1.0D, player.getZ(),
                    "cortescombat:colimador_fire", 1.0F, 1.0F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
            // **El disparo tambien es vibracion y aggro del Warden.** (o_o)
            level.gameEvent(player,
                    net.minecraft.world.level.gameevent.GameEvent.PROJECTILE_SHOOT,
                    player.blockPosition());
            com.cortes.combat.warden.WardenEngine.onPlayerSound(level, player,
                    com.cortes.combat.warden.WardenEngine.SOUND_COLIMADOR_SHOT_THREAT);
        }
        Beam beam = beam(player, level, AstralRules.beamRange(horizonte));
        if (justFired) {
            muzzleBurst(level, beam.from());
        }
        // **Vapor en el origen mientras el haz sigue vivo.** Sale del lente y no del blanco. (o_o)
        muzzleSteam(level, beam.from(), elapsed);
        List<LivingEntity> touched = touched(level, player, beam);
        for (LivingEntity target : touched) {
            applyDesfase(level, target, deriva);
        }
        if (next.pulsesThisTick()) {
            burn(player, level, beam, next.ramp(), touched);
        }
        if (elapsed % AstralRules.MINE_INTERVAL_TICKS == 0) {
            mine(level, beam, cascada);
        }
        light(level, beam, touched);
        // **El temblor del rayo**: impulsos cortos y repetidos mientras el haz sale, como el del
        // Guardian; el que lo dispara lo siente en la camara. (o_o)
        if (elapsed % AstralRules.SHAKE_EVERY_TICKS == 0) {
            com.cortes.combat.fx.Shake.to(player, player.getX(), player.getY() + 1.0D,
                    player.getZ(), com.cortes.combat.fx.ShakeKind.COLIMADOR_BEAM);
        }
        sendBeam(player, beam.from(), beam.to(), widthFor(next.ramp()));
    }

    /** Si este jugador tiene el haz encendido. (o_o) */
    public static boolean isActive(ServerPlayer player) {
        return CombatState.colimador(player).firing();
    }

    /** Una sesion nueva no hereda un haz encendido; si estaba gastando, el saldo se cobra. (o_o) */
    public static void clear(ServerPlayer player) {
        ColimadorState state = CombatState.colimador(player);
        flushLens(player, state, player.getMainHandItem());
        if (state.firing()) {
            stopBeam(player, state);
        }
        CombatState.setColimador(player, ColimadorState.OFF);
    }

    private static boolean isColimador(ItemStack stack) {
        return stack != null && stack.is(ModItems.COLIMADOR.get());
    }

    /**
     * Cobra el gasto de la lente en el arma al terminar la rafaga. (o_o)
     * Solo se llama en los bordes: soltar, cambiar de arma, cerrar sesion. (^_^)
     */
    private static void flushLens(ServerPlayer player, ColimadorState state, ItemStack stack) {
        if (!state.firing() || !isColimador(stack)) {
            return;
        }
        int elapsed = Math.max(0, state.ticks() - ColimadorState.IGNITE_TICKS);
        int pulido = CombatEnchantments.level(player.level().registryAccess(), stack,
                CombatEnchantments.PULIDO);
        int spent = AstralRules.lensBurn(0, elapsed, pulido);
        int current = WeaponData.colimadorLens(stack);
        if (spent <= 0 || current <= 0) {
            return;
        }
        WeaponData.setColimadorLens(stack, Math.max(0, current - spent));
    }

    /** Monta la primera lente del inventario en el Colimador si le falta. (o_o) */
    private static boolean installLens(ServerPlayer player, ItemStack colimador) {
        if (WeaponData.colimadorLens(colimador) > 0) {
            return false;
        }
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (!candidate.is(ModItems.LENTE_AMATISTA.get())) {
                continue;
            }
            WeaponData.setColimadorLens(colimador, AstralRules.LENS_USES);
            candidate.shrink(1);
            if (player.level() instanceof ServerLevel installLevel) {
                soundAt(installLevel, player.getX(), player.getY() + 1.0D, player.getZ(),
                        "cortescombat:colimador_install", 1.0F, 1.0F);
                // **Colocar la lente emite sonido de verdad**: vibracion para los sensores y
                // aggro para el Warden, ademas del ogg que ya suena. (o_o)
                installLevel.gameEvent(player,
                        net.minecraft.world.level.gameevent.GameEvent.ITEM_INTERACT_FINISH,
                        player.blockPosition());
                com.cortes.combat.warden.WardenEngine.onPlayerSound(installLevel, player,
                        com.cortes.combat.warden.WardenEngine.SOUND_LENS_INSTALL_THREAT);
            }
            return true;
        }
        return false;
    }

    /** Del pecho a la mirada, cortado en el primer bloque: la cobertura es la contra. (o_o) */
    private static Beam beam(ServerPlayer player, ServerLevel level, double range) {
        Vec3 from = player.getEyePosition().subtract(0.0D, 0.18D, 0.0D)
                .add(player.getLookAngle().scale(0.30D));
        Vec3 to = from.add(player.getLookAngle().scale(range));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            to = hit.getLocation();
        }
        return new Beam(from, to, hit);
    }

    /** Las entidades que el trazo toca este tick. (o_o) */
    private static List<LivingEntity> touched(ServerLevel level, ServerPlayer player, Beam beam) {
        List<LivingEntity> out = new ArrayList<>();
        AABB search = new AABB(beam.from(), beam.to()).inflate(BEAM_RADIUS + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search)) {
            if (target == player || !target.isAlive() || target.isSpectator()) {
                continue;
            }
            if (target.getBoundingBox().inflate(BEAM_RADIUS)
                    .clip(beam.from(), beam.to()).isEmpty()) {
                continue;
            }
            out.add(target);
        }
        return out;
    }

    /**
     * Un toque del Desfase Astral: primer nivel al primer contacto, y uno mas cada dos segundos y
     * medio sobre la misma entidad, midiendo la duracion del propio efecto. (o_o)
     *
     * <p><b>La marca se oye.</b> El primer contacto deja un `desfase_mark` corto en el cuerpo y
     * la subida al nivel maximo deja otro mas agudo: el efecto existia desde la ronda anterior y
     * solo se veia en el HUD del que lo tenia, que en un enemigo no lo ve nadie. (^_^)</p>
     */
    private static void applyDesfase(ServerLevel level, LivingEntity target, int deriva) {
        MobEffectInstance current = target.getEffect(ModEffects.desfaseAstral());
        double y = target.getY() + target.getBbHeight() * 0.5D;
        if (current == null) {
            target.addEffect(new MobEffectInstance(ModEffects.desfaseAstral(),
                    AstralRules.EFFECT_TICKS, 0, false, true));
            soundAt(level, target.getX(), y, target.getZ(), "cortescombat:desfase_mark",
                    0.9F, 0.9F + level.random.nextFloat() * 0.2F);
            return;
        }
        if (AstralRules.promotes(current.getDuration(), deriva)) {
            int amplifier = AstralRules.promotedAmplifier(current.getAmplifier());
            target.addEffect(new MobEffectInstance(ModEffects.desfaseAstral(),
                    AstralRules.EFFECT_TICKS, amplifier, false, true));
            if (amplifier == AstralRules.MAX_AMPLIFIER
                    && current.getAmplifier() < AstralRules.MAX_AMPLIFIER) {
                soundAt(level, target.getX(), y, target.getZ(), "cortescombat:desfase_mark",
                        1.0F, 1.15F);
            }
        }
    }

    /**
     * Un pulso del chorro sobre lo que este tocando. (o_o)
     *
     * <p><b>El impacto se ve y se oye.</b> En cada pulso el cuerpo tocado recibe un estallido de
     * pixeles astrales en el punto exacto donde el haz lo atraviesa (no en el centro del cuerpo a
     * ciegas), agujas de End Rod que salen despedidas y chispas electricas; y el pulso que
     * conecta con al menos un cuerpo suena una vez con una toma al azar. Antes eran tres chispas
     * azules y ningun sonido: el rayo daba dano sin decir donde pegaba. (^_^)</p>
     */
    private static void burn(ServerPlayer player, ServerLevel level, Beam beam, float ramp,
                             List<LivingEntity> touched) {
        float damage = DAMAGE_LOW + (DAMAGE_HIGH - DAMAGE_LOW) * ramp;
        DamageSource source = player.damageSources().playerAttack(player);
        LivingEntity lastHit = null;
        Vec3 lastContact = null;
        for (LivingEntity target : touched) {
            if (!target.isAlive()) {
                continue;
            }
            // La misma ventana que el haz sonico: el pulso es cada cinco ticks y la inmunidad del
            // juego son diez, asi que se limpia antes de cada golpe. (o_o)
            target.invulnerableTime = 0;
            target.hurt(source, damage);
            Vec3 contact = contactPoint(target, beam);
            level.sendParticles(com.cortes.combat.registry.ModParticleTypes.COLIMADOR_SPARK.get(),
                    contact.x, contact.y, contact.z, 8, 0.22D, 0.22D, 0.22D, 0.07D);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    contact.x, contact.y, contact.z, 4, 0.16D, 0.16D, 0.16D, 0.05D);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    contact.x, contact.y, contact.z, 4, 0.22D, 0.22D, 0.22D, 0.03D);
            lastHit = target;
            lastContact = contact;
        }
        if (lastHit != null && lastContact != null) {
            float pitch = 0.92F + level.random.nextFloat() * 0.18F;
            soundAt(level, lastContact.x, lastContact.y, lastContact.z,
                    "cortescombat:colimador_hit", 0.85F + 0.15F * ramp, pitch);
        }
    }

    /** El estallido del disparo en el lente: pixeles astrales, agujas y chispas. (o_o) */
    private static void muzzleBurst(ServerLevel level, Vec3 origin) {
        level.sendParticles(com.cortes.combat.registry.ModParticleTypes.COLIMADOR_SPARK.get(),
                origin.x, origin.y, origin.z, 22, 0.14D, 0.14D, 0.14D, 0.16D);
        level.sendParticles(ParticleTypes.END_ROD,
                origin.x, origin.y, origin.z, 10, 0.12D, 0.12D, 0.12D, 0.08D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                origin.x, origin.y, origin.z, 8, 0.16D, 0.16D, 0.16D, 0.10D);
        // **El humo del disparo, minimo**: diez nubes tapaban la vista. (o_o)
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                origin.x, origin.y, origin.z, 1, 0.04D, 0.04D, 0.04D, 0.01D);
        level.sendParticles(ParticleTypes.CLOUD,
                origin.x, origin.y, origin.z, 2, 0.06D, 0.06D, 0.06D, 0.015D);
    }

    /**
     * El vapor que sale del lente mientras el haz esta encendido. (^_^)
     *
     * <p><b>Chico y cada cuatro ticks.</b> Antes salia una nube de campamento por tick en la
     * camara de primera persona y tapaba la vista; ahora es una sola nube tenue. (o_o)</p>
     */
    private static void muzzleSteam(ServerLevel level, Vec3 origin, int elapsed) {
        if (elapsed % 4 != 0) {
            return;
        }
        level.sendParticles(ParticleTypes.CLOUD,
                origin.x, origin.y, origin.z, 1, 0.02D, 0.02D, 0.02D, 0.008D);
    }

    /** El punto del trazo mas cercano al centro del cuerpo: donde el rayo lo atraviesa. (o_o) */
    private static Vec3 contactPoint(LivingEntity target, Beam beam) {
        Vec3 centre = target.getBoundingBox().getCenter();
        Vec3 ab = beam.to().subtract(beam.from());
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return centre;
        }
        double t = Math.max(0.0D, Math.min(1.0D,
                centre.subtract(beam.from()).dot(ab) / lengthSqr));
        return beam.from().add(ab.scale(t));
    }

    /** Un sonido del arma en un punto del mundo, con volumen y pitch. (o_o) */
    private static void soundAt(ServerLevel level, double x, double y, double z,
                                String name, float volume, float pitch) {
        net.minecraft.sounds.SoundEvent event = CombatSounds.event(name);
        if (event != null) {
            level.playSound(null, x, y, z, event, SoundSource.PLAYERS, volume, pitch);
        }
    }

    /**
     * El taladro: corta el primer bloque y la cruz de su plano y rompe los bloques especiales
     * solo si les apunta directo. (o_o)
     *
     * <p><b>El residuo ya no ocupa la celda rota.</b> Cada bloque roto tiene una probabilidad
     * baja de dejar un Residuo Astral, y ese residuo aparece <b>alrededor</b> de la cruz, en una
     * celda vecina del mismo plano. (^_^)</p>
     */
    private static void mine(ServerLevel level, Beam beam, int cascada) {
        BlockHitResult hit = beam.hit();
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos center = hit.getBlockPos();
        Direction face = hit.getDirection();
        int nx = face.getStepX();
        int ny = face.getStepY();
        int nz = face.getStepZ();
        List<int[]> offsets = AstralRules.crossOffsets(nx, ny, nz, cascada);
        List<int[]> ring = null;
        for (int[] offset : offsets) {
            BlockPos pos = center.offset(offset[0], offset[1], offset[2]);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            boolean isCenter = offset[0] == 0 && offset[1] == 0 && offset[2] == 0;
            if (state.is(ModBlocks.RESIDUO_ASTRAL.get())) {
                // El rayo sobre residuo lo quita si le apunta de frente. (o_o)
                if (isCenter) {
                    level.removeBlock(pos, false);
                }
                continue;
            }
            if (AstralBehavior.isSpecial(state)) {
                // Cofres, menas, interactuables y maquinaria no reciben residuo; solo se rompen
                // si el rayo les apunta directo. (o_o)
                if (isCenter) {
                    AstralBehavior.breakWithDrops(level, pos, state);
                }
                continue;
            }
            if (AstralBehavior.breakWithDrops(level, pos, state)
                    && level.random.nextFloat() < AstralRules.residueBlockChance()) {
                if (ring == null) {
                    ring = AstralRules.ringOffsets(nx, ny, nz, cascada);
                }
                scatterResidue(level, center, ring);
            }
        }
    }

    /**
     * Planta un Residuo Astral en una celda de la corona alrededor de la cruz. (o_o)
     * Salta aire, fluidos, residuo ya puesto y bloques especiales; se convierte el primer bloque
     * comun que encuentre a partir de un punto al azar de la corona. (^_^)
     */
    private static void scatterResidue(ServerLevel level, BlockPos center, List<int[]> ring) {
        if (ring.isEmpty()) {
            return;
        }
        int start = level.random.nextInt(ring.size());
        for (int i = 0; i < ring.size(); i++) {
            int[] o = ring.get((start + i) % ring.size());
            BlockPos target = center.offset(o[0], o[1], o[2]);
            BlockState state = level.getBlockState(target);
            if (state.isAir() || !state.getFluidState().isEmpty()
                    || state.is(ModBlocks.RESIDUO_ASTRAL.get())
                    || AstralBehavior.isSpecial(state)
                    || state.getDestroySpeed(level, target) < 0.0F) {
                continue;
            }
            level.setBlock(target, ModBlocks.RESIDUO_ASTRAL.get().defaultBlockState(), 3);
            return;
        }
    }

    /**
     * Las particulas del haz: los pixeles astrales, que se atraen al rayo. (o_o)
     * <p>Ademas de la linea, cada cuerpo tocado tiene su propio enjambre en el punto de
     * contacto, asi que un enemigo bajo el haz se ve encendido desde el primer tick. (^_^)</p>
     */
    private static void light(ServerLevel level, Beam beam, List<LivingEntity> touched) {
        Vec3 delta = beam.to().subtract(beam.from());
        double length = delta.length();
        net.minecraft.core.particles.SimpleParticleType spark =
                com.cortes.combat.registry.ModParticleTypes.COLIMADOR_SPARK.get();
        if (length >= 0.2D) {
            Vec3 step = delta.scale(1.0D / length);
            int stepIndex = 0;
            for (double travelled = 0.5D; travelled < length; travelled += 0.5D) {
                Vec3 at = beam.from().add(step.scale(travelled));
                level.sendParticles(spark, at.x, at.y, at.z, 1, 0.18D, 0.18D, 0.18D, 0.04D);
                if ((stepIndex++ % 4) == 0) {
                    level.sendParticles(ParticleTypes.END_ROD,
                            at.x, at.y, at.z, 1, 0.12D, 0.12D, 0.12D, 0.03D);
                }
            }
            level.sendParticles(spark, beam.to().x, beam.to().y, beam.to().z,
                    2, 0.12D, 0.12D, 0.12D, 0.05D);
        }
        for (LivingEntity target : touched) {
            if (!target.isAlive()) {
                continue;
            }
            Vec3 contact = contactPoint(target, beam);
            level.sendParticles(spark, contact.x, contact.y, contact.z,
                    2, 0.14D, 0.14D, 0.14D, 0.05D);
        }
    }

    /** El grosor del haz crece con la rampa: el grosor ES el medidor. (o_o) */
    private static float widthFor(float ramp) {
        return 0.08F + 0.12F * Math.max(0.0F, Math.min(1.0F, ramp));
    }

    private static void sendBeam(ServerPlayer player, Vec3 from, Vec3 to, float width) {
        ColimadorBeamPayload payload = new ColimadorBeamPayload(player.getId(),
                from.x, from.y, from.z, to.x, to.y, to.z, width);
        CombatPackets.sendToPlayersTrackingEntity(player, payload);
        CombatPackets.sendToPlayer(player, payload);
    }

    private static void stopBeam(ServerPlayer player, ColimadorState state) {
        if (!state.firing()) {
            return;
        }
        ColimadorBeamPayload payload = new ColimadorBeamPayload(player.getId(),
                0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0F);
        CombatPackets.sendToPlayersTrackingEntity(player, payload);
        CombatPackets.sendToPlayer(player, payload);
    }

    /** El trazo de este tick, con el golpe de bloque para saber donde minar. (o_o) */
    private record Beam(Vec3 from, Vec3 to, BlockHitResult hit) {
    }
}
