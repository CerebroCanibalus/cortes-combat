package com.cortes.combat.registry;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.platform.ResourceIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;

/**
 * The 1.20.1 twin of the two custom damage types. Same keys, same helpers.
 *
 * <p>1.21.1 builds the source with {@code DamageSources#source(key, entity)}; 1.20.1 builds it
 * directly from the type's holder, which is what that helper did internally. Player as both
 * the causing and the direct entity, exactly like {@code playerAttack}, so kill credit,
 * enchantments and death messages read the same two fields. (⌒‿⌒)</p>
 */
public final class ModDamageTypes {

    public static final ResourceKey<DamageType> WARHAMMER_IGNORED_ARMOUR = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warhammer_ignored_armour"));

    public static final ResourceKey<DamageType> AXE_CHARGED = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("axe_charged"));

    /**
     * El golpe cargado del martillo cuando la penetracion de armadura no es entera.
     *
     * <p>El tercer tipo, y el unico que existe por una pregunta de fraccion: el tipo del
     * martillo esta en {@code bypasses_armor}, que es binaria. Ver el gemelo compartido.</p>
     */
    public static final ResourceKey<DamageType> WARHAMMER_PARTIAL = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warhammer_partial"));

    /** El golpe basico del Warden reworkeado: ver el gemelo compartido. (o_o) */
    public static final ResourceKey<DamageType> WARDEN_MAUL = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warden_maul"));

    /** El Manyfold: el Residuo Astral que reclama al cuerpo totalmente hundido. (o_o) */
    public static final ResourceKey<DamageType> MANYFOLD = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("manyfold"));

    private ModDamageTypes() {
    }

    public static DamageSource warhammerIgnoredArmour(Player player) {
        return new DamageSource(holderFor(player, WARHAMMER_IGNORED_ARMOUR), player, player);
    }

    /** El haz sonico del par del Guardian: el tipo del Warden, con el jugador como causante. */
    public static DamageSource sonicBoom(Player player) {
        return new DamageSource(holderFor(player, DamageTypes.SONIC_BOOM), player, player);
    }

    public static DamageSource axeCharged(Player player) {
        return new DamageSource(holderFor(player, AXE_CHARGED), player, player);
    }

    /** La fuente del golpe cargado del martillo cuando la armadura cuenta en parte. */
    public static DamageSource warhammerPartial(Player player) {
        return new DamageSource(holderFor(player, WARHAMMER_PARTIAL), player, player);
    }

    /** El golpe basico del Warden: el bicho como causante y como directo. (o_o) */
    public static DamageSource wardenMaul(net.minecraft.world.entity.LivingEntity from) {
        return new DamageSource(holderFor(from, WARDEN_MAUL), from, from);
    }

    /** La fuente del Manyfold: sin atacante, con el tipo sin armadura. (o_o) */
    public static DamageSource manyfold(net.minecraft.world.entity.LivingEntity victim) {
        return new DamageSource(holderFor(victim, MANYFOLD));
    }

    private static net.minecraft.core.Holder<DamageType> holderFor(
            net.minecraft.world.entity.Entity entity, ResourceKey<DamageType> key) {
        return entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(key);
    }

    public static boolean isAxeCharged(DamageSource source) {
        return source != null && source.is(AXE_CHARGED);
    }
}
