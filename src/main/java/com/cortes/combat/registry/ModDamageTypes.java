package com.cortes.combat.registry;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;

/**
 * The one damage type this mod declares, and what it is for.
 *
 * <p>Not a {@code DeferredRegister}, because that is for things code creates. A damage type is a
 * JSON file the datapack loads, so the id here and the file under
 * {@code data/cortescombat/damage_type/} are two halves of one declaration and a test checks both.</p>
 *
 * <p><b>The reason it exists: a damage type is the only way to say "this hit ignores armour".</b>
 * The flag has been computed and tested since the warhammer landed; what it could not do is reach
 * the damage calculation. {@code CombatRules.getDamageAfterAbsorb} reads nothing but the source's
 * tags, so no amount of arithmetic before the hit changes what armour takes.</p>
 */
public final class ModDamageTypes {

    /**
     * The warhammer's fully charged swing.
     *
     * <p>Plain {@code resourceKey} and not a {@code ResourceKey.create} at the use site, because a
     * misspelled id is a {@code MissingRegistryKeyException} thrown while the player is mid-swing.</p>
     */
    public static final ResourceKey<DamageType> WARHAMMER_IGNORED_ARMOUR = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warhammer_ignored_armour"));

    /**
     * The axe's fully charged swing.
     *
     * <p><b>It is not in {@code bypasses_armor}, and that is the difference from the warhammer's
     * one.</b> The warhammer reaches past armour; the axe does not, it just takes the armour apart
     * twice as fast. Tagging this one the same way would have made a charged axe hit for full
     * damage through a diamond plate, which nobody asked for and which would have made the weapon
     * strictly better than the warhammer at the one thing the warhammer is for.</p>
     *
     * <p>So this type exists to be <em>recognised</em>, not to behave differently: the armour wear
     * handler looks for it, and that is all.</p>
     */
    public static final ResourceKey<DamageType> AXE_CHARGED = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("axe_charged"));

    /**
     * El golpe cargado del martillo cuando la penetracion de armadura no es entera.
     *
     * <p><b>El tercer tipo, y el unico que existe por una pregunta de fraccion.</b> El tipo del
     * martillo esta en {@code bypasses_armor}, y esa etiqueta es binaria: o la armadura no
     * participa o participa entera. Una penetracion del 50 % no se puede decir con una
     * etiqueta, asi que hace falta otra fuente: una que <em>no</em> ignora la armadura (y por lo
     * tanto la armadura del objetivo se baja por fraccion durante el golpe) y que <em>si</em>
     * atraviesa el escudo, como el tipo del martillo.</p>
     *
     * <p>Que atraviese el escudo no es un capricho: es lo que hacia el golpe cargado del
     * martillo, y cambiarlo seria cambiar el arma entera por un numero de configuracion. El
     * escudo de vanilla lee {@code bypasses_shield}, y este tipo esta en esa etiqueta.</p>
     */
    public static final ResourceKey<DamageType> WARHAMMER_PARTIAL = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warhammer_partial"));

    /**
     * El golpe basico del Warden reworkeado. (o_o)
     *
     * <p><b>No es una habilidad: es el reemplazo del melee de vanilla.</b> La conducta
     * {@code MeleeAttack} del Warden queda apagada y este tipo marca el golpe de 14 que atraviesa el
     * 80 % de la armadura y la resistencia. El tipo existe para que la penetracion tenga una fuente
     * que la identifique; las habilidades usan {@code mobAttack(warden)} y el 30 % se lee del
     * causante. (o_o)</p>
     */
    public static final ResourceKey<DamageType> WARDEN_MAUL = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("warden_maul"));

    /** La explosion de amor del Dia de los Inocentes: mata y suelta corazones y cubetas de leche. (o_o) */
    public static final ResourceKey<DamageType> LOVE_EXPLOSION = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("love_explosion"));

    /**
     * El Manyfold: el Residuo Astral que reclama al cuerpo totalmente hundido. (o_o)
     *
     * <p><b>Esta en {@code bypasses_armor} y {@code bypasses_shield} a proposito</b>: el jugador
     * que quedo cubierto por dos capas de residuo no se salva con una armadura ni con un escudo.
     * El mensaje de muerte es propio y sale de {@code message_id}. (^_^)</p>
     */
    public static final ResourceKey<DamageType> MANYFOLD = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceIds.rl("manyfold"));

    private ModDamageTypes() {
    }

    /**
     * A source that still counts as the player's own hit, in every way except armour.
     *
     * <p>The player is passed as both the causing and the direct entity, exactly the way
     * {@code DamageSources#playerAttack} does it, because everything vanilla hangs off a player
     * attack -- the kill credit, the enchantments that fire on one, the death message -- is read
     * from those two and not from the type.</p>
     */
    public static DamageSource warhammerIgnoredArmour(Player player) {
        return player.damageSources().source(WARHAMMER_IGNORED_ARMOUR, player);
    }

    /**
     * El haz sonico del par de guanteletes del Guardian.
     *
     * <p><b>El tipo del Warden y no uno propio, y eso ES el diseno.</b>
     * {@code minecraft:sonic_boom} esta en {@code bypasses_armor} y en {@code bypasses_enchantments}
     * y por lo tanto en {@code bypasses_shield}: la armadura no lo ve, las protecciones no lo ven y
     * la guardia del mod tampoco lo puede parar. Es el ataque que no se bloquea, y el credito sigue
     * siendo del jugador porque va como causante y como directo. (o_o)</p>
     */
    public static DamageSource sonicBoom(Player player) {
        return player.damageSources().source(DamageTypes.SONIC_BOOM, player);
    }

    /** The same source for the axe's charged swing, which keeps its armour and loses it twice over. */
    public static DamageSource axeCharged(Player player) {
        return player.damageSources().source(AXE_CHARGED, player);
    }

    /**
     * La fuente del golpe cargado del martillo cuando la armadura cuenta en parte.
     *
     * <p>El jugador es el causante y el directo, igual que en las otras dos: el credito de
     * muerte, los encantamientos que disparan con un ataque de jugador y el mensaje de muerte
     * se leen de ahi, no del tipo.</p>
     */
    public static DamageSource warhammerPartial(Player player) {
        return player.damageSources().source(WARHAMMER_PARTIAL, player);
    }

    /**
     * Whether this hit is the axe's charged one.
     *
     * <p>Read off the source's type rather than carried on the result, because the two consumers
     * live on different threads of the game: the damage already left the attack by the time the
     * armour event fires, and the only thing they still share is the source.</p>
     */
    public static boolean isAxeCharged(DamageSource source) {
        return source != null && source.is(AXE_CHARGED);
    }

    /**
     * La fuente del golpe basico del Warden: el Warden como causante y como directo. (o_o)
     *
     * <p>No lleva al jugador por ningun lado: el credito es del bicho y el mensaje de muerte sale
     * del tipo, no de un atacante humano. (o_o)</p>
     */
    public static DamageSource wardenMaul(net.minecraft.world.entity.LivingEntity from) {
        return from.damageSources().source(WARDEN_MAUL, from);
    }

    /** La fuente del Manyfold: sin atacante, con el tipo sin armadura. (o_o) */
    public static DamageSource manyfold(net.minecraft.world.entity.LivingEntity victim) {
        return victim.damageSources().source(MANYFOLD);
    }
}