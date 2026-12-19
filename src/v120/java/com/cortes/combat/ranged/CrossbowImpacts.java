package com.cortes.combat.ranged;

import com.cortes.combat.CortesCombat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Los modulos que <b>hacen algo al impactar o al matar</b>, gemelo 1.20.1.
 *
 * <p>Detonante (empuja al tirador si esta en el alcance de la explosion), Arpon (tira del blanco;
 * en un bloque la cuerda y el tiron viven mientras el tirador este agachado), Carnada (ola
 * de Evoker Fangs que cura al tirador), Cepo (inmoviliza), Senuelo (atrae animales y les pega
 * mas) y Totem (20% de soltar un totem flotante al matar). El Rebote vive en su mixin. El Sigilo
 * aplica su emboscada y acorta lo que los mobs lo ven. (o_o)</p>
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class CrossbowImpacts {

    /** Tag del perno/colmillos que identifica a la Carnada. (o_o) */
    public static final String TAG_CARNADA = "cortescombat_carnada";

    /** Frase del Totem: NO TRADUCIDA a proposito, se lee igual en todos los idiomas. (o_o) */
    public static final String TOTEM_MESSAGE =
            "\u00A1Non fuyades, cobardes y viles criaturas, que un solo caballero es el que os acomete!";

    private CrossbowImpacts() {
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || arrow.level().isClientSide()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (module == CrossbowModule.NONE) {
            return;
        }
        int level = WeaponCrossbow.levelOf(arrow);
        if (module.explosive()) {
            detonate(arrow, module, level);
            return;
        }
        if (module.pull()) {
            harpoon(arrow, event.getRayTraceResult(), module, level);
            return;
        }
        if (module.fangs()) {
            carnada(arrow, event.getRayTraceResult(), module, level);
            return;
        }
        if (module.shackle() && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            shackle(arrow, target, module, level);
            return;
        }
        if (module.lure()) {
            senuelo(arrow, event.getRayTraceResult(), module, level);
        }
    }

    /** El reloj de las tareas diferidas y el tiron del Arpon clavado. (o_o) */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        CrossbowTasks.tick(event.getServer());
        HarpoonPull.tick(event.getServer());
    }

    /** La rafaga de la Repeticion: cada perno cobra aunque vanilla lo tenga en invulnerabilidad. (o_o) */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow
                && WeaponCrossbow.moduleOf(arrow) == CrossbowModule.REPETICION) {
            event.getEntity().invulnerableTime = 0;
        }
    }

    /** Emboscada del Sigilo y el bono del Senuelo contra animales. (o_o) */
    @SubscribeEvent
    public static void onIncomingDamage(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (module == CrossbowModule.NONE) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (module == CrossbowModule.SIGILO) {
            Entity shooter = arrow.getOwner();
            if (!aware(victim, shooter)) {
                event.setAmount(event.getAmount()
                        * CrossbowRules.ambushMultiplier(module, WeaponCrossbow.levelOf(arrow)));
            }
        } else if (module == CrossbowModule.SENUELO && victim instanceof Animal) {
            // **El Senuelo pega mas a los animales que atrae.** (o_o)
            event.setAmount(event.getAmount() * CrossbowRules.lureAnimalDamage());
        }
    }

    /** La Carnada cura al tirador una fraccion del dano que hacen sus colmillos. (o_o) */
    @SubscribeEvent
    public static void onFangDamage(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof EvokerFangs fangs)
                || !fangs.getPersistentData().getBoolean(TAG_CARNADA)) {
            return;
        }
        LivingEntity owner = fangs.getOwner();
        if (owner == null || !owner.isAlive()) {
            return;
        }
        float heal = CrossbowRules.fangHeal(event.getAmount());
        if (heal > 0.0F) {
            owner.heal(heal);
            if (owner.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HEART, owner.getX(), owner.getY() + 1.0D,
                        owner.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
            }
        }
    }

    /** El Sigilo acorta por nivel la distancia a la que los mobs ven al tirador con el arma. (o_o) */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        int level = WeaponCrossbow.heldStealthLevel(player);
        if (level < 0) {
            return;
        }
        event.modifyVisibility(CrossbowRules.stealthDetection(level));
    }

    /** El Totem: matar con la ballesta puede soltar un totem flotante para el tirador. (o_o) */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(arrow);
        if (!module.totem()) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel server)) {
            return;
        }
        if (!(arrow.getOwner() instanceof ServerPlayer killer)) {
            return;
        }
        if (killer.getRandom().nextFloat() >= CrossbowRules.TOTEM_CHANCE) {
            return;
        }
        int level = WeaponCrossbow.levelOf(arrow);
        spawnFloatingTotem(server, killer, event.getEntity().position(), module, level);
    }

    private static void detonate(AbstractArrow arrow, CrossbowModule module, int level) {
        ServerLevel levelServer = (ServerLevel) arrow.level();
        Entity ownerEntity = arrow.getOwner();
        LivingEntity self = ownerEntity instanceof LivingEntity le ? le : null;
        float before = self == null ? 0.0F : self.getHealth();
        float radius = CrossbowRules.explosionRadius(module, level);
        levelServer.explode(ownerEntity, arrow.getX(), arrow.getY(), arrow.getZ(),
                radius, Level.ExplosionInteraction.NONE);
        // **Solo empuja si el tirador esta en el alcance del dano de la explosion.** Disparar
        // lejisimos ya no lo manda volando. (o_o)
        if (self != null && self.isAlive()
                && CrossbowRules.detonatorInRange(self.position().distanceTo(arrow.position()), radius)) {
            LivingEntity living = self;
            float lost = before - living.getHealth();
            if (lost > 0.0F) {
                living.setHealth(Math.max(1.0F, before - CrossbowRules.detonatorSelfDamage(lost)));
            }
            double[] launch = CrossbowRules.detonatorLaunch(living.getX() - arrow.getX(),
                    living.getZ() - arrow.getZ());
            Vec3 current = living.getDeltaMovement();
            living.setDeltaMovement(current.x + launch[0],
                    Math.max(current.y, 0.0D) + CrossbowRules.DETONATOR_LAUNCH_VERTICAL,
                    current.z + launch[1]);
            living.hurtMarked = true;
            living.resetFallDistance();
            living.setOnGround(false);
        }
        arrow.discard();
    }

    private static void harpoon(AbstractArrow arrow, HitResult hit, CrossbowModule module,
                                int level) {
        Entity owner = arrow.getOwner();
        if (hit.getType() == HitResult.Type.ENTITY
                && ((EntityHitResult) hit).getEntity() instanceof LivingEntity target
                && owner != null) {
            pull(target, owner.position().subtract(target.position()),
                    CrossbowRules.pullStrength(module, level));
            arrow.discard();
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            // **En un bloque se clava y espera**: la cuerda y el tiron viven mientras el tirador
            // este agachado (con su keybind configurado). Ver `HarpoonPull`. (o_o)
            if (owner instanceof ServerPlayer shooter) {
                HarpoonPull.attach(shooter, arrow);
            } else {
                WeaponCrossbow.setRope(arrow, false);
            }
        } else {
            arrow.discard();
        }
    }

    private static void pull(LivingEntity body, Vec3 direction, double strength) {
        Vec3 unit = direction.lengthSqr() < 1.0E-6D ? Vec3.ZERO : direction.normalize();
        body.setDeltaMovement(unit.x * strength, Math.max(unit.y * strength, 0.35D),
                unit.z * strength);
        body.hurtMarked = true;
        body.resetFallDistance();
    }

    private static void carnada(AbstractArrow arrow, HitResult hit, CrossbowModule module,
                                int level) {
        ServerLevel server = (ServerLevel) arrow.level();
        LivingEntity owner = arrow.getOwner() instanceof LivingEntity living ? living : null;
        Vec3 point = hit.getLocation();
        int count = CrossbowRules.fangCount(module, level);
        float radius = CrossbowRules.fangRadius(module, level);
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D) * i / count;
            // **Espiral que sale del centro: el primer colmillo pisa el punto del impacto.** (o_o)
            double r = radius * (i + 1) / count;
            double x = point.x + Math.cos(angle) * r;
            double z = point.z + Math.sin(angle) * r;
            double y = groundY(server, x, point.y, z);
            int warmup = 4 + (i * 10) / Math.max(1, count);
            EvokerFangs fang = new EvokerFangs(server, x, y, z, (float) angle, warmup, owner);
            fang.getPersistentData().putBoolean(TAG_CARNADA, true);
            server.addFreshEntity(fang);
        }
        server.playSound(null, point.x, point.y, point.z, SoundEvents.EVOKER_PREPARE_ATTACK,
                SoundSource.PLAYERS, 0.45F, 1.3F);
        arrow.discard();
    }

    private static void shackle(AbstractArrow arrow, LivingEntity target, CrossbowModule module,
                                int level) {
        Entity owner = arrow.getOwner();
        int root = CrossbowRules.rootTicks(module, level);
        int slow = CrossbowRules.slowTicks(module, level);
        boolean boss = target instanceof EnderDragon || target instanceof WitherBoss
                || target instanceof Warden;
        if (boss) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow,
                    CrossbowRules.SHACKLE_SLOW_AMPLIFIER, false, true, true));
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, root,
                CrossbowRules.SHACKLE_ROOT_AMPLIFIER, false, true, true));
        if (target.level() instanceof ServerLevel server) {
            CrossbowTasks.after(server, root, () -> {
                if (target.isAlive() && target.level() == server) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow,
                            CrossbowRules.SHACKLE_SLOW_AMPLIFIER, false, true, true));
                }
            });
            server.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 0.5D,
                    target.getZ(), 6, 0.2D, 0.4D, 0.2D, 0.02D);
            if (owner != null) {
                server.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.4F, 1.4F);
            }
        }
    }

    private static void senuelo(AbstractArrow arrow, HitResult hit, CrossbowModule module,
                                int level) {
        ServerLevel server = (ServerLevel) arrow.level();
        Vec3 point = hit.getLocation();
        double radius = CrossbowRules.lureRadius(module, level);
        int total = CrossbowRules.lureTicks(module, level);
        server.playSound(null, point.x, point.y, point.z, SoundEvents.GOAT_AMBIENT,
                SoundSource.PLAYERS, 0.45F, 1.15F);
        lurePulse(server, point, radius, total, 0);
        arrow.discard();
    }

    private static void lurePulse(ServerLevel server, Vec3 point, double radius, int remaining,
                                  int pulse) {
        if (remaining <= 0) {
            return;
        }
        int delay = CrossbowRules.LURE_PULSE_TICKS;
        CrossbowTasks.after(server, delay, () -> {
            if (remaining - delay <= 0) {
                return;
            }
            AABB box = new AABB(point.x - radius, point.y - radius, point.z - radius,
                    point.x + radius, point.y + radius, point.z + radius);
            for (Animal animal : server.getEntitiesOfClass(Animal.class, box,
                    a -> a.isAlive() && !(a instanceof net.minecraft.world.entity.TamableAnimal t
                            && t.isTame()))) {
                Vec3 to = point.subtract(animal.position());
                double dist = to.length();
                if (dist < 1.8D) {
                    animal.getNavigation().stop();
                } else {
                    animal.getNavigation().moveTo(point.x, point.y, point.z, 1.15D);
                }
                animal.getLookControl().setLookAt(point.x, point.y + 0.2D, point.z);
            }
            if (pulse % 2 == 0) {
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, point.x, point.y + 0.4D,
                        point.z, 2, 0.4D, 0.2D, 0.4D, 0.0D);
            }
            lurePulse(server, point, radius, remaining - delay, pulse + 1);
        });
    }

    private static void spawnFloatingTotem(ServerLevel server, ServerPlayer killer, Vec3 at,
                                           CrossbowModule module, int level) {
        // **A la altura en que murio, pero nunca pegado al suelo: al menos un bloque arriba.** (o_o)
        double ground = groundY(server, at.x, at.y, at.z);
        double spawnY = Math.max(at.y, ground + 1.0D);
        ItemEntity totem = new ItemEntity(server, at.x, spawnY, at.z,
                new ItemStack(Items.TOTEM_OF_UNDYING));
        totem.setNoGravity(true);
        // **El constructor de ItemEntity le da una velocidad aleatoria: se la anulamos.** (o_o)
        totem.setDeltaMovement(Vec3.ZERO);
        // **No se recoge como item: tocarlo consume el totem flotante y da los efectos.** (o_o)
        totem.setNeverPickUp();
        totem.setInvulnerable(true);
        server.addFreshEntity(totem);
        // **Al soltarse: estallido dorado y campanilla.** (o_o)
        server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, spawnY + 0.1D, at.z,
                12, 0.3D, 0.4D, 0.3D, 0.05D);
        server.playSound(null, at.x, spawnY, at.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS,
                0.55F, 1.5F);
        floatTicks(server, totem, killer.getUUID(), module, level, 0,
                CrossbowRules.TOTEM_LIFETIME_TICKS);
    }

    private static void floatTicks(ServerLevel server, ItemEntity totem, java.util.UUID ownerId,
                                   CrossbowModule module, int level, int age, int lifetime) {
        int step = 5;
        CrossbowTasks.after(server, step, () -> {
            if (!totem.isAlive()) {
                return;
            }
            // **Clavado en el aire: ni el agua ni un empujon lo sacan de su altura.** (o_o)
            totem.setDeltaMovement(Vec3.ZERO);
            Entity owner = server.getServer().getPlayerList().getPlayer(ownerId);
            if (owner instanceof ServerPlayer player && player.isAlive()
                    && player.distanceToSqr(totem) < 2.25D) {
                // **Lo toca el tirador: se gasta y da Resistencia y Prisa.** (o_o)
                totem.discard();
                pickupTotem(server, player, module, level);
                return;
            }
            int next = age + step;
            if (next >= lifetime) {
                server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, totem.getX(),
                        totem.getY() + 0.2D, totem.getZ(), 5, 0.15D, 0.15D, 0.15D, 0.02D);
                totem.discard();
                return;
            }
            // **Mientras flota: una particula dorada cada 10 t y un tintineo quedo cada 20.** (o_o)
            if (next % 10 == 0) {
                server.sendParticles(ParticleTypes.ENCHANT, totem.getX(), totem.getY() + 0.4D,
                        totem.getZ(), 1, 0.15D, 0.25D, 0.15D, 0.0D);
            }
            if (next % CrossbowRules.TOTEM_PULSE_TICKS == 0) {
                server.playSound(null, totem.getX(), totem.getY(), totem.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.22F, 1.65F);
            }
            floatTicks(server, totem, ownerId, module, level, next, lifetime);
        });
    }

    private static void pickupTotem(ServerLevel server, ServerPlayer player, CrossbowModule module,
                                    int level) {
        int ticks = CrossbowRules.totemTicks(module, level);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0,
                false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, 0,
                false, true, true));
        // **Al tomarse: campanilla de totem, particulas y aviso.** (o_o)
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 0.7F, 1.2F);
        server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0D,
                player.getZ(), 16, 0.4D, 0.5D, 0.4D, 0.08D);
        player.displayClientMessage(
                Component.literal(TOTEM_MESSAGE).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                true);
    }

    private static boolean aware(LivingEntity victim, Entity shooter) {
        if (shooter == null) {
            return true;
        }
        if (victim.getLastHurtByMob() == shooter) {
            return true;
        }
        return victim instanceof Mob mob && mob.getTarget() == shooter;
    }

    private static double groundY(ServerLevel server, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y + 1.0D, z);
        for (int i = 0; i < 8; i++) {
            BlockPos below = pos.below();
            if (server.getBlockState(below).isFaceSturdy(server, below, Direction.UP)) {
                return pos.getY();
            }
            pos = below;
        }
        return y;
    }
}
