package com.cortes.combat.furfun;

import com.cortes.combat.net.LoveStatePayload;
import com.cortes.combat.net.OpenClassPayload;
import com.cortes.combat.net.OpenCreditsPayload;
import com.cortes.combat.net.OpenVendorPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModDamageTypes;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Todo el lado servidor de la version de broma: amor, clases, vendedor, Helluva Bunny y RAM. (o_o)
 *
 * <p>La regla de siempre: el cliente solo predice/dibuja y el servidor resuelve. (^o^)</p>
 */
public final class FurFunServer {

    /** Cuando toca el proximo vendedor, por dimension. Se limpia al cerrar el server. (o_o) */
    private static final Map<ResourceKey<Level>, Long> NEXT_VENDOR = new ConcurrentHashMap<>();

    /** Jugadores que ya vieron los creditos: no reciben dano ni vuelven a explotar. (o_o) */
    private static final Set<UUID> CREDITS_PLAYERS = ConcurrentHashMap.newKeySet();

    private static final ResourceLocation HERO_ATTACK = ResourceIds.rl("hero_attack");
    private static final ResourceLocation HERO_SPEED = ResourceIds.rl("hero_speed");
    private static final ResourceLocation HERO_ARMOR = ResourceIds.rl("hero_armor");

    private FurFunServer() {
    }

    // ------------------------------------------------------------------ estado

    public static int maxLove(ServerPlayer player) {
        return LoveRules.maxFor(CombatState.hero(player).heroClass());
    }

    /** Manda al cliente el amor, el maximo y la clase para el HUD y la pantalla. (o_o) */
    public static void sync(ServerPlayer player) {
        CombatPackets.sendToPlayer(player,
                new LoveStatePayload(CombatState.love(player).love(), maxLove(player),
                        CombatState.hero(player).heroId()));
    }

    public static void addLove(ServerPlayer player, int hearts) {
        if (hearts <= 0 || inCredits(player)) {
            return;
        }
        int max = maxLove(player);
        int after = LoveRules.add(CombatState.love(player).love(), hearts, max);
        CombatState.setLove(player, CombatState.love(player).with(after));
        sync(player);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.1D, player.getZ(),
                3 + hearts * 2, 0.4D, 0.4D, 0.4D, 0.15D);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT,
                SoundSource.PLAYERS, 0.5F, 1.7F);
        if (LoveRules.explodes(after, max)) {
            explode(player);
        }
    }

    public static void lowerLove(ServerPlayer player, int hearts) {
        if (changeLove(player, hearts)) {
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D,
                    player.getZ(), 10, 0.5D, 0.5D, 0.5D, 0.05D);
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.6F, 0.8F);
        }
    }

    /** Baja el amor sin feedback (matar y el vaciado pasivo de cada 10 s). (o_o) */
    public static void drainLove(ServerPlayer player, int hearts) {
        if (!inCredits(player)) {
            changeLove(player, hearts);
        }
    }

    private static boolean changeLove(ServerPlayer player, int hearts) {
        int before = CombatState.love(player).love();
        int after = LoveRules.lower(before, hearts);
        if (after == before) {
            return false;
        }
        CombatState.setLove(player, CombatState.love(player).with(after));
        sync(player);
        return true;
    }

    /** Una muerte del jugador baja el amor. (o_o) */
    public static void onKill(ServerPlayer killer) {
        drainLove(killer, FurFunRules.KILL_LOVE_LOSS);
    }

    /** El amor se lleno: explota, suelta corazones y cubetas de leche, y muere. (￣ε￣＠) */
    public static void explode(ServerPlayer player) {
        // Con los creditos en pantalla el jugador no puede morir. (o_o)
        if (inCredits(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        double x = player.getX();
        double y = player.getY() + 1.0D;
        double z = player.getZ();
        level.sendParticles(ParticleTypes.HEART, x, y, z, 60, 1.0D, 1.0D, 1.0D, 0.35D);
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, x, y, z, 12, 0.8D, 0.8D, 0.8D, 0.05D);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        int hearts = 3 + level.random.nextInt(3);
        int milks = 3 + level.random.nextInt(3);
        for (int i = 0; i < hearts; i++) {
            dropAt(level, x, y, z, new ItemStack(Items.HEART_OF_THE_SEA));
        }
        for (int i = 0; i < milks; i++) {
            dropAt(level, x, y, z, new ItemStack(Items.MILK_BUCKET));
        }
        CombatState.setLove(player, LoveState.EMPTY);
        sync(player);
        // La muerte va por el tipo propio para que el mensaje diga "exploto de amor". (o_o)
        player.invulnerableTime = 0;
        if (!player.hurt(level.damageSources().source(ModDamageTypes.LOVE_EXPLOSION), Float.MAX_VALUE)) {
            player.die(level.damageSources().source(ModDamageTypes.LOVE_EXPLOSION));
        }
    }

    // ------------------------------------------------------------------ clases

    public static void chooseClass(ServerPlayer player, String heroId) {
        HeroState state = CombatState.hero(player);
        if (state.heroClass() != null) {
            sync(player);
            return;
        }
        HeroClass hero = HeroClass.byId(heroId);
        if (hero == null) {
            com.cortes.combat.CortesCombat.LOGGER.info("[furfun] {} mando una clase desconocida: {}",
                    player.getGameProfile().getName(), heroId);
            CombatPackets.sendToPlayer(player, new OpenClassPayload());
            return;
        }
        com.cortes.combat.CortesCombat.LOGGER.info("[furfun] {} eligio la clase {}",
                player.getGameProfile().getName(), hero.id());
        CombatState.setHero(player, state.withHero(hero));
        applyClassModifiers(player);
        giveItem(player, hero.weaponId(), 1);
        if (hero.extraId() != null) {
            giveItem(player, hero.extraId(), hero.extraCount());
        }
        player.displayClientMessage(Component.translatable("msg.cortescombat.hero.chosen",
                Component.translatable(hero.nameKey())), false);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 0.7F, 1.4F);
        sync(player);
    }

    /** Reaplica (o quita) los modificadores de atributo de la clase. (o_o) */
    public static void applyClassModifiers(ServerPlayer player) {
        HeroClass hero = CombatState.hero(player).heroClass();
        putModifier(player, Attributes.ATTACK_DAMAGE, HERO_ATTACK,
                hero == null ? 0.0D : hero.attackBonus(), AttributeModifier.Operation.ADD_VALUE);
        putModifier(player, Attributes.MOVEMENT_SPEED, HERO_SPEED,
                hero == null ? 0.0D : hero.speedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        putModifier(player, Attributes.ARMOR, HERO_ARMOR,
                hero == null ? 0.0D : hero.armorBonus(), AttributeModifier.Operation.ADD_VALUE);
    }

    private static void putModifier(ServerPlayer player, Holder<Attribute> attribute,
                                    ResourceLocation id, double amount,
                                    AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (Math.abs(amount) > 1.0E-6D) {
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /** Da un item a un jugador por id; si no cabe, lo tira a los pies. (o_o) */
    public static void giveItem(ServerPlayer player, String itemId, int count) {
        if (count <= 0) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            return;
        }
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Una linea de charla del vendedor robot, al azar, en la barra de accion. (o_o) */
    public static void sayVendorLine(ServerLevel level, ServerPlayer player) {
        Component line = Component.translatable(VendorLines.key(VendorLines.pick(level.random)));
        player.displayClientMessage(line, false);
    }

    // ------------------------------------------------------------------ vendedor

    public static void openVendor(ServerPlayer player) {
        CombatPackets.sendToPlayer(player, new OpenVendorPayload());
    }

    public static void buy(ServerPlayer player, int index) {
        VendorOffers.Offer offer = VendorOffers.offer(index);
        if (offer == null) {
            return;
        }
        int price = VendorOffers.priceFor(offer, hasAlibabaHat(player));
        if (countRam(player) < price) {
            player.displayClientMessage(
                    Component.translatable("msg.cortescombat.vendor.not_enough"), true);
            player.serverLevel().playSound(null, player.blockPosition(), VendorNpc.BEEP,
                    SoundSource.PLAYERS, 0.8F, 0.7F);
            return;
        }
        consumeRam(player, price);
        ItemStack stack = VendorStacks.stackFor(offer, player.level().registryAccess());
        if (!stack.isEmpty()) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.displayClientMessage(
                Component.translatable("msg.cortescombat.vendor.bought", stack.getHoverName()), true);
        player.serverLevel().playSound(null, player.blockPosition(), VendorNpc.BUY,
                SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    /** El Sombrero de Ali BaBa en el inventario abarata todo un 25%. (o_o) */
    public static boolean hasAlibabaHat(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SOMBRERO_ALIBABA.get())) {
                return true;
            }
        }
        return false;
    }

    private static int countRam(ServerPlayer player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.RAM.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeRam(ServerPlayer player, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(ModItems.RAM.get())) {
                continue;
            }
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
    }

    /** El reloj del vendedor de una dimension: aparece cerca de un jugador cada tanto. (o_o) */
    public static void tickVendor(ServerLevel level) {
        long now = level.getGameTime();
        Long scheduled = NEXT_VENDOR.get(level.dimension());
        if (scheduled == null) {
            NEXT_VENDOR.put(level.dimension(), now + FurFunRules.VENDOR_FIRST_TICKS);
            return;
        }
        if (!FurFunRules.vendorDue(now, scheduled)) {
            return;
        }
        var players = level.players().stream().filter(player -> !inCredits(player)).toList();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer target = players.get(level.random.nextInt(players.size()));
        if (!level.getEntitiesOfClass(VendorNpc.class,
                target.getBoundingBox().inflate(64.0D)).isEmpty()) {
            NEXT_VENDOR.put(level.dimension(), now + 200L);
            return;
        }
        Vec3 spot = findSpawnSpot(level, target, FurFunRules.VENDOR_MIN_DISTANCE,
                FurFunRules.VENDOR_MAX_DISTANCE);
        if (spot == null) {
            NEXT_VENDOR.put(level.dimension(), now + 100L);
            return;
        }
        VendorNpc vendor = ModEntities.VENDOR_IA.get().create(level);
        if (vendor == null) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - spot.z, target.getX() - spot.x)) - 90.0F;
        vendor.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
        level.addFreshEntity(vendor);
        level.playSound(null, vendor.blockPosition(), VendorNpc.OPEN, SoundSource.NEUTRAL,
                1.0F, 1.0F);
        target.displayClientMessage(Component.translatable("msg.cortescombat.vendor.arrived"), false);
        sayVendorLine(level, target);
        NEXT_VENDOR.put(level.dimension(), now + FurFunRules.VENDOR_INTERVAL_TICKS);
    }

    // ------------------------------------------------------------------ furros y Helluva Bunny

    /** Un furro muere a manos de un jugador: suelta RAM y suma al contador de bajas. (o_o) */
    public static void onFurroKilled(ServerPlayer killer, ServerLevel level, Furro furro) {
        int ram = FurFunRules.RAM_PER_FURRO_MIN
                + level.random.nextInt(FurFunRules.RAM_PER_FURRO_MAX - FurFunRules.RAM_PER_FURRO_MIN + 1);
        dropAt(level, furro.getX(), furro.getY() + 0.55D, furro.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
        CombatState.setHero(killer, CombatState.hero(killer).withFurroKill());
    }

    /**
     * El contador del Fin: un tick por jugador. A los 10 y 20 minutos avisa; a los 30 aparece
     * el Helluva Bunny. Vive en {@link HeroState} (sobrevive a la muerte y al reinicio) y se
     * congela cuando el jefe ya salio. (o_o)
     */
    public static void tickBossClock(ServerPlayer player, ServerLevel level) {
        HeroState state = CombatState.hero(player);
        if (state.helluvaSummoned()) {
            return;
        }
        long clock = state.bossClock() + 1L;
        if (clock >= FurFunRules.BOSS_SPAWN_TICKS) {
            CombatState.setHero(player, state.withBossClock(clock).withHelluvaSummoned());
            spawnHelluvaBunny(level, player);
            return;
        }
        if (clock == FurFunRules.BOSS_WARNING_INTERVAL_TICKS) {
            player.displayClientMessage(
                    Component.translatable("msg.cortescombat.helluva_bunny.warn_20"), false);
        } else if (clock == FurFunRules.BOSS_LAST_WARNING_TICKS) {
            player.displayClientMessage(
                    Component.translatable("msg.cortescombat.helluva_bunny.warn_10"), false);
        }
        CombatState.setHero(player, state.withBossClock(clock));
    }

    /** El item del vendedor llama al jefe al lado del jugador y congela el reloj del Fin. (o_o) */
    public static void summonHelluvaBunny(ServerLevel level, ServerPlayer player) {
        HeroState state = CombatState.hero(player);
        if (!state.helluvaSummoned()) {
            CombatState.setHero(player, state.withHelluvaSummoned());
        }
        spawnHelluvaBunny(level, player);
    }

    /**
     * El jefe cae: suelta RAM y zanahorias y arranca la muerte epica con creditos. El killer
     * puede ser null (explosion, caida, otro mob): la secuencia sale igual. (o_o)
     */
    public static void onHelluvaBunnyKilled(ServerPlayer killer, ServerLevel level, HelluvaBunny bunny) {
        int ram = FurFunRules.HELLUVA_RAM_MIN
                + level.random.nextInt(FurFunRules.HELLUVA_RAM_MAX - FurFunRules.HELLUVA_RAM_MIN + 1);
        dropAt(level, bunny.getX(), bunny.getY() + 0.6D, bunny.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
        dropAt(level, bunny.getX(), bunny.getY() + 0.6D, bunny.getZ(),
                new ItemStack(Items.GOLDEN_CARROT, 16));
        startEpicDeath(level, bunny);
    }

    /** Napoleoco muere a manos de un jugador: suelta RAM como los demas. (o_o) */
    public static void onNapoleocoKilled(ServerPlayer killer, ServerLevel level, Napoleoco napoleoco) {
        int ram = FurFunRules.RAM_PER_FURRO_MIN
                + level.random.nextInt(FurFunRules.RAM_PER_FURRO_MAX - FurFunRules.RAM_PER_FURRO_MIN + 1);
        dropAt(level, napoleoco.getX(), napoleoco.getY() + 0.5D, napoleoco.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
    }

    /** Los mobs de la broma son los que desaparecen cuando salen los creditos. (o_o) */
    public static boolean isModMob(Entity entity) {
        return entity instanceof Furro || entity instanceof HelluvaBunny || entity instanceof Antonieta
                || entity instanceof Napoleoco || entity instanceof VendorNpc;
    }

    public static boolean inCredits(net.minecraft.world.entity.player.Player player) {
        return CREDITS_PLAYERS.contains(player.getUUID());
    }

    public static void markCredits(ServerPlayer player) {
        CREDITS_PLAYERS.add(player.getUUID());
    }

    /** Borra todos los mobs del mod del servidor (todos los niveles). (o_o) */
    public static void clearModMobs(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            List<Mob> doomed = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && isModMob(mob)) {
                    doomed.add(mob);
                }
            }
            for (Mob mob : doomed) {
                mob.discard();
            }
        }
    }

    // ------------------------------------------------------------------ muerte epica

    /** Una muerte epica en curso: el reloj y la posicion donde cayo el jefe. (o_o) */
    private static final class EpicDeath {
        final ServerLevel level;
        final double x;
        final double y;
        final double z;
        int ticks;

        EpicDeath(ServerLevel level, double x, double y, double z) {
            this.level = level;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    /** Las muertes epicas en curso; se vacia al cerrar el server. (o_o) */
    private static final List<EpicDeath> EPIC_DEATHS = new ArrayList<>();

    private static final int EPIC_LAST_LIGHTNING_TICK = 80;
    private static final int EPIC_FINALE_TICK = 90;
    private static final int EPIC_CREDITS_TICK = 160;

    /** Arranca la secuencia: rayos, totems, corazones, dragon, mensaje final y creditos. (o_o) */
    private static void startEpicDeath(ServerLevel level, HelluvaBunny bunny) {
        EPIC_DEATHS.add(new EpicDeath(level, bunny.getX(), bunny.getY() + 0.8D, bunny.getZ()));
        BlockPos pos = bunny.blockPosition();
        level.playSound(null, pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.6F, 0.5F);
        level.playSound(null, pos, SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.0F, 0.8F);
    }

    /** Avanza la muerte epica del nivel: se llama desde el tick del servidor. (o_o) */
    public static void tickEpicDeaths(ServerLevel level) {
        Iterator<EpicDeath> it = EPIC_DEATHS.iterator();
        while (it.hasNext()) {
            EpicDeath death = it.next();
            if (death.level != level) {
                continue;
            }
            death.ticks++;
            int t = death.ticks;
            BlockPos pos = BlockPos.containing(death.x, death.y, death.z);
            if (t <= EPIC_LAST_LIGHTNING_TICK && t % 8 == 0) {
                spawnVisualLightning(death);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, death.x, death.y + 1.0D, death.z,
                        24, 1.6D, 1.6D, 1.6D, 0.4D);
                level.sendParticles(ParticleTypes.HEART, death.x, death.y + 1.0D, death.z,
                        8, 1.2D, 1.0D, 1.2D, 0.1D);
            }
            if (t % 16 == 0 && t <= EPIC_LAST_LIGHTNING_TICK) {
                level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE,
                        0.6F, 0.8F + level.random.nextFloat() * 0.4F);
            }
            if (t == EPIC_FINALE_TICK) {
                for (int i = 0; i < 4; i++) {
                    spawnVisualLightning(death);
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, death.x, death.y, death.z,
                        3, 1.5D, 1.0D, 1.5D, 0.0D);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, death.x, death.y + 1.0D, death.z,
                        120, 2.5D, 2.5D, 2.5D, 0.8D);
                level.sendParticles(ParticleTypes.HEART, death.x, death.y + 1.0D, death.z,
                        80, 3.0D, 2.5D, 3.0D, 0.4D);
                level.playSound(null, pos, SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.0F, 0.7F);
                level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.8F);
                level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
            if (t >= EPIC_CREDITS_TICK) {
                for (ServerPlayer player : level.players()) {
                    // Con los creditos abiertos el jugador queda intocable y el mundo se limpia. (o_o)
                    markCredits(player);
                    CombatPackets.sendToPlayer(player, new OpenCreditsPayload());
                }
                if (level.getServer() != null) {
                    clearModMobs(level.getServer());
                }
                it.remove();
            }
        }
    }

    /** Un rayo solo visual (no rompe ni lastima): puro espectaculo. (o_o) */
    private static void spawnVisualLightning(EpicDeath death) {
        ServerLevel level = death.level;
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double radius = 1.5D + level.random.nextDouble() * 5.0D;
        double x = death.x + Math.cos(angle) * radius;
        double z = death.z + Math.sin(angle) * radius;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(x, death.y, z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void spawnHelluvaBunny(ServerLevel level, ServerPlayer near) {
        // **Piso real cerca del jugador**, no el heightmap (en una cueva o ciudad subterranea
        // el heightmap da la superficie y el jefe aparecia a cien bloques arriba). (o_o)
        Vec3 spot = findFloorNear(level, near.getX(), near.getY(), near.getZ(), 10.0D, 16.0D);
        if (spot == null) {
            spot = findSpawnSpot(level, near, 10, 16);
        }
        if (spot == null) {
            spot = near.position().add(0.0D, 0.0D, 8.0D);
        }
        HelluvaBunny bunny = ModEntities.HELLUVA_BUNNY.get().create(level);
        if (bunny == null) {
            return;
        }
        bunny.moveTo(spot.x, spot.y, spot.z, near.getYRot() + 180.0F, 0.0F);
        bunny.setVariant(net.minecraft.world.entity.animal.Rabbit.Variant.WHITE);
        bunny.setPersistenceRequired();
        level.addFreshEntity(bunny);
        level.playSound(null, bunny.blockPosition(), SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 1.0F, 1.0F);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.translatable("msg.cortescombat.helluva_bunny.spawn"), false);
        }
    }

    /** Suelta una Antonieta en el piso que le toca. (o_o) */
    public static Antonieta spawnAntonieta(ServerLevel level, double x, double y, double z, float yRot) {
        Antonieta antonieta = ModEntities.ANTONIETA.get().create(level);
        if (antonieta == null) {
            return null;
        }
        antonieta.moveTo(x, y, z, yRot, 0.0F);
        antonieta.setYHeadRot(yRot);
        level.addFreshEntity(antonieta);
        return antonieta;
    }

    /** Suelta un Napoleoco en el piso que le toca. (o_o) */
    public static Napoleoco spawnNapoleoco(ServerLevel level, double x, double y, double z, float yRot) {
        Napoleoco napoleoco = ModEntities.NAPOLEOCO.get().create(level);
        if (napoleoco == null) {
            return null;
        }
        napoleoco.moveTo(x, y, z, yRot, 0.0F);
        napoleoco.setYHeadRot(yRot);
        level.addFreshEntity(napoleoco);
        return napoleoco;
    }

    /** Antonieta muere (de verdad, no por su propia explosion): suelta RAM. (o_o) */
    public static void onAntonietaKilled(ServerPlayer killer, ServerLevel level, Antonieta antonieta) {
        int ram = FurFunRules.RAM_PER_FURRO_MIN
                + level.random.nextInt(FurFunRules.RAM_PER_FURRO_MAX - FurFunRules.RAM_PER_FURRO_MIN + 1);
        dropAt(level, antonieta.getX(), antonieta.getY() + 0.5D, antonieta.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
    }

    public static Furro spawnFurro(ServerLevel level, double x, double y, double z, float yRot) {
        Furro furro = ModEntities.FURRO.get().create(level);
        if (furro == null) {
            return null;
        }
        furro.moveTo(x, y, z, yRot, 0.0F);
        furro.setYHeadRot(yRot);
        level.addFreshEntity(furro);
        return furro;
    }

    /**
     * Un punto con piso firme y dos bloques de aire CERCA de {@code (cx, cy, cz)}, a la altura
     * del que llama (busca piso en {@code cy - 2 .. cy + 1}). Sirve para subterraneos y cuevas,
     * donde el heightmap daria la superficie y los mobs quedarian enterrados. (o_o)
     */
    public static Vec3 findFloorNear(ServerLevel level, double cx, double cy, double cz,
                                     double minRadius, double maxRadius) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = minRadius + level.random.nextDouble()
                    * Math.max(0.0D, maxRadius - minRadius);
            double x = cx + Math.cos(angle) * distance;
            double z = cz + Math.sin(angle) * distance;
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos feet = BlockPos.containing(x, cy + dy, z);
                BlockPos below = feet.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    continue;
                }
                if (!level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) {
                    continue;
                }
                return new Vec3(x, feet.getY(), z);
            }
        }
        return null;
    }

    /** Un punto con piso firme y dos bloques de aire a {@code min..max} bloques del jugador. (o_o) */
    public static Vec3 findSpawnSpot(ServerLevel level, ServerPlayer around, int min, int max) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = min + level.random.nextDouble() * Math.max(0, max - min);
            int x = (int) Math.floor(around.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(around.getZ() + Math.sin(angle) * distance);
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(x, 0, z));
            BlockPos below = top.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            if (!level.isEmptyBlock(top) || !level.isEmptyBlock(top.above())) {
                continue;
            }
            return new Vec3(top.getX() + 0.5D, top.getY(), top.getZ() + 0.5D);
        }
        return null;
    }

    /** Tira un item al piso con un empujoncito. (o_o) */
    public static void dropAt(ServerLevel level, double x, double y, double z, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDefaultPickUpDelay();
        entity.setDeltaMovement((level.random.nextDouble() - 0.5D) * 0.4D,
                0.3D + level.random.nextDouble() * 0.25D,
                (level.random.nextDouble() - 0.5D) * 0.4D);
        level.addFreshEntity(entity);
    }

    public static void clearServerState() {
        NEXT_VENDOR.clear();
        EPIC_DEATHS.clear();
        CREDITS_PLAYERS.clear();
    }

    // ------------------------------------------------------------------ login / respawn

    public static void onJoin(ServerPlayer player) {
        CREDITS_PLAYERS.remove(player.getUUID());
        applyClassModifiers(player);
        sync(player);
        if (CombatState.hero(player).heroClass() == null) {
            CombatPackets.sendToPlayer(player, new OpenClassPayload());
        }
    }

    public static void onRespawn(ServerPlayer player) {
        CombatState.setLove(player, LoveState.EMPTY);
        applyClassModifiers(player);
        sync(player);
    }
}
