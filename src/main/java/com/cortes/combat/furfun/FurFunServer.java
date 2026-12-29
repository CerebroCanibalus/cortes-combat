package com.cortes.combat.furfun;

import com.cortes.combat.net.LoveStatePayload;
import com.cortes.combat.net.OpenClassPayload;
import com.cortes.combat.net.OpenVendorPayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModDamageTypes;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Todo el lado servidor de la version de broma: amor, clases, vendedor, Bungith y RAM. (o_o)
 *
 * <p>La regla de siempre: el cliente solo predice/dibuja y el servidor resuelve. (^o^)</p>
 */
public final class FurFunServer {

    /** Cuando toca el proximo vendedor, por dimension. Se limpia al cerrar el server. (o_o) */
    private static final Map<ResourceKey<Level>, Long> NEXT_VENDOR = new ConcurrentHashMap<>();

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
        if (hearts <= 0) {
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
        int before = CombatState.love(player).love();
        int after = LoveRules.lower(before, hearts);
        if (after == before) {
            return;
        }
        CombatState.setLove(player, CombatState.love(player).with(after));
        sync(player);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D,
                player.getZ(), 10, 0.5D, 0.5D, 0.5D, 0.05D);
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.6F, 0.8F);
    }

    /** El amor se lleno: explota, suelta corazones y cubetas de leche, y muere. (￣ε￣＠) */
    public static void explode(ServerPlayer player) {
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

    // ------------------------------------------------------------------ vendedor

    public static void openVendor(ServerPlayer player) {
        CombatPackets.sendToPlayer(player, new OpenVendorPayload());
    }

    public static void buy(ServerPlayer player, int index) {
        VendorOffers.Offer offer = VendorOffers.offer(index);
        if (offer == null) {
            return;
        }
        if (countRam(player) < offer.price()) {
            player.displayClientMessage(
                    Component.translatable("msg.cortescombat.vendor.not_enough"), true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO,
                    SoundSource.PLAYERS, 0.8F, 1.0F);
            return;
        }
        consumeRam(player, offer.price());
        giveItem(player, offer.itemId(), offer.count());
        ResourceLocation id = ResourceLocation.tryParse(offer.itemId());
        Component name = id == null ? Component.literal(offer.itemId())
                : new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, offer.count())).getHoverName();
        player.displayClientMessage(
                Component.translatable("msg.cortescombat.vendor.bought", name), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES,
                SoundSource.PLAYERS, 0.8F, 1.0F);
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
        var players = level.players();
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
        target.displayClientMessage(Component.translatable("msg.cortescombat.vendor.arrived"), false);
        NEXT_VENDOR.put(level.dimension(), now + FurFunRules.VENDOR_INTERVAL_TICKS);
    }

    // ------------------------------------------------------------------ furros y Bungith

    /** Un furro muere a manos de un jugador: suelta RAM y quizas despierta a Bungith. (o_o) */
    public static void onFurroKilled(ServerPlayer killer, ServerLevel level, Furro furro) {
        int ram = FurFunRules.RAM_PER_FURRO_MIN
                + level.random.nextInt(FurFunRules.RAM_PER_FURRO_MAX - FurFunRules.RAM_PER_FURRO_MIN + 1);
        dropAt(level, furro.getX(), furro.getY() + 0.4D, furro.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
        HeroState state = CombatState.hero(killer).withFurroKill();
        CombatState.setHero(killer, state);
        if (!state.bungithSummoned() && FurFunRules.bungithUnlocks(state.furroKills())) {
            CombatState.setHero(killer, state.withBungithSummoned());
            spawnBungith(level, killer);
        }
    }

    public static void onBungithKilled(ServerPlayer killer, ServerLevel level, Bungith bungith) {
        int ram = FurFunRules.BUNGITH_RAM_MIN
                + level.random.nextInt(FurFunRules.BUNGITH_RAM_MAX - FurFunRules.BUNGITH_RAM_MIN + 1);
        dropAt(level, bungith.getX(), bungith.getY() + 0.6D, bungith.getZ(),
                new ItemStack(ModItems.RAM.get(), ram));
        dropAt(level, bungith.getX(), bungith.getY() + 0.6D, bungith.getZ(),
                new ItemStack(Items.GOLDEN_CARROT, 16));
        if (level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("msg.cortescombat.bungith.defeated"), false);
        }
    }

    private static void spawnBungith(ServerLevel level, ServerPlayer near) {
        Vec3 spot = findSpawnSpot(level, near, 10, 16);
        if (spot == null) {
            spot = near.position().add(0.0D, 0.0D, 8.0D);
        }
        Bungith bungith = ModEntities.BUNGITH.get().create(level);
        if (bungith == null) {
            return;
        }
        bungith.moveTo(spot.x, spot.y, spot.z, near.getYRot() + 180.0F, 0.0F);
        bungith.setPersistenceRequired();
        level.addFreshEntity(bungith);
        level.playSound(null, bungith.blockPosition(), SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 1.0F, 1.0F);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.translatable("msg.cortescombat.bungith.spawn"), false);
        }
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
    }

    // ------------------------------------------------------------------ login / respawn

    /** Aviso al entrar a un mundo: esto es una broma y reemplaza todos los mobs. (o_o) */
    public static void warnJoke(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("msg.cortescombat.furfun.warning.title")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        player.displayClientMessage(Component.translatable("msg.cortescombat.furfun.warning.replace")
                .withStyle(ChatFormatting.YELLOW), false);
        player.displayClientMessage(Component.translatable("msg.cortescombat.furfun.warning.safe")
                .withStyle(ChatFormatting.YELLOW), false);
    }

    public static void onJoin(ServerPlayer player) {
        warnJoke(player);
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
