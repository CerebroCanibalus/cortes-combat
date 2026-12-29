package com.cortes.combat.registry;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.entity.AntimatterOrb;
import com.cortes.combat.entity.MobCloud;
import com.cortes.combat.entity.MungusShell;
import com.cortes.combat.entity.SlashWave;
import com.cortes.combat.warden.SculkGob;
import com.cortes.combat.warden.SculkTendril;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Las entidades del mod, que hasta ahora eran <b>ninguna</b>.
 *
 * <p>El mod tenía cero {@code EntityType} propios y eso era una decisión de forma, no un olvido:
 * todo lo que se movía se resolvía con estado y con partículas. La onda de filo rompe esa regla a
 * propósito, y la razón está escrita en {@link SlashWave}: recorre hasta doce bloques, tiene que
 * poder frenarse contra una pared, y el rival tiene que poder verla venir para cubrirse.</p>
 */
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    CortesCombat.MODID);

    /**
     * La onda de filo.
     *
     * <p>El tamaño (0,6) es el de la caja con la que se la puede golpear y con la que barre; el
     * ancho real del tajo lo aplica la lógica al inflar el segmento barrido, y crece con el nivel.
     * {@code updateInterval(1)} porque una cosa que viaja a un bloque por tick y se dibuja cada dos
     * ticks se vería a saltos, y {@code clientTrackingRange(8)} alcanza para que el que la tiene que
     * esquivar la vea venir.</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<SlashWave>> SLASH_WAVE =
            ENTITY_TYPES.register("slash_wave", () -> EntityType.Builder
                    .<SlashWave>of(SlashWave::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("slash_wave"));

    /**
     * La nube de moscas de Rey de las Moscas.
     *
     * <p><b>Tamaño chico y a proposito.</b> El volumen que lastima lo infla la logica contra
     * {@code MOSCAS_RADIUS}, no la caja de la entidad -- una caja grande haria que la nube chocara
     * contra paredes que no deberia tocar, y es {@code noPhysics} justo para que no choque con
     * nada.</p>
     *
     * <p>{@code clientTrackingRange(10)} y no 8: el alcance del disparo es de ocho bloques, y el
     * jugador que lo ve venir esta mas lejos que el que lo recibe.</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<MobCloud>> MOB_CLOUD =
            ENTITY_TYPES.register("mob_cloud", () -> EntityType.Builder
                    .<MobCloud>of(MobCloud::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("mob_cloud"));

    /**
     * El orbe de antimateria de la pala.
     *
     * <p>Caja chica ({@code 0.4}) porque el orbe tiene que <b>chocar</b> con las paredes -- es un
     * proyectil y su viaje termina contra algo -- pero no tan grande como para engancharse en el
     * borde de un bloque al pasar por un hueco de un bloque de ancho.</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<AntimatterOrb>> ANTIMATTER_ORB =
            ENTITY_TYPES.register("antimatter_orb", () -> EntityType.Builder
                    .<AntimatterOrb>of(AntimatterOrb::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("antimatter_orb"));

    /**
     * El Firestone enorme de Mungus.
     *
     * <p><b>Caja de uno, como la bola de fuego del ghast</b>, y el tipo existe para que el cliente
     * simule la misma clase y no una bola recta: ver {@link MungusShell}, que tiene el porque
     * escrito entero. Un proyectil lo tickean las dos mitades.</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<MungusShell>> MUNGUS_SHELL =
            ENTITY_TYPES.register("mungus_shell", () -> EntityType.Builder
                    .<MungusShell>of(MungusShell::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("mungus_shell"));

    /**
     * El zarcillo de sculk del Warden: la pared que brota del piso y se salta.
     *
     * <p><b>Caja baja y a proposito.</b> El golpe se decide por los pies del que esta encima, no
     * por la caja entera: por eso mide un bloque de alto y no mas -- lo que se esquiva es la
     * altura, y una caja alta convertiria el salto en una mentira. {@code updateInterval(1)}
     * porque sube en diez ticks y dibujarse cada dos se veria a saltos. (o_o)</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<SculkTendril>> SCULK_TENDRIL =
            ENTITY_TYPES.register("sculk_tendril", () -> EntityType.Builder
                    .<SculkTendril>of(SculkTendril::new, MobCategory.MISC)
                    .sized(0.7F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("sculk_tendril"));

    /**
     * El gob de sculk del vomito: el cubo de pixeles que vuela, envenena y siembra zarcillos.
     *
     * <p><b>Caja de medio bloque y {@code updateInterval(1)}.</b> Es un proyectil chico que se ve
     * venir y gira: dibujarlo cada dos ticks lo convertiria en un parpadeo. La caja es la de golpe
     * contra los cuerpos, no la del modelo -- el modelo puede sobresalir y no pasa nada. (o_o)</p>
     */
    public static final DeferredHolder<EntityType<?>, EntityType<SculkGob>> SCULK_GOB =
            ENTITY_TYPES.register("sculk_gob", () -> EntityType.Builder
                    .<SculkGob>of(SculkGob::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("sculk_gob"));

    /** El furro besucon: un PNG con patas que persigue al jugador. (o_o) */
    public static final DeferredHolder<EntityType<?>, EntityType<com.cortes.combat.furfun.Furro>> FURRO =
            ENTITY_TYPES.register("furro", () -> EntityType.Builder
                    .<com.cortes.combat.furfun.Furro>of(com.cortes.combat.furfun.Furro::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.4F)
                    .clientTrackingRange(8)
                    .build("furro"));

    /** Helluva Bunny, el conejo de Minecraft con sombrero de bruja: el jefe final. (o_o) */
    public static final DeferredHolder<EntityType<?>, EntityType<com.cortes.combat.furfun.HelluvaBunny>> HELLUVA_BUNNY =
            ENTITY_TYPES.register("helluva_bunny", () -> EntityType.Builder
                    .<com.cortes.combat.furfun.HelluvaBunny>of(com.cortes.combat.furfun.HelluvaBunny::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("helluva_bunny"));

    /** Antonieta: el perro trajeado que explota, sale volando y vuelve a explotar. (o_o) */
    public static final DeferredHolder<EntityType<?>, EntityType<com.cortes.combat.furfun.Antonieta>> ANTONIETA =
            ENTITY_TYPES.register("antonieta", () -> EntityType.Builder
                    .<com.cortes.combat.furfun.Antonieta>of(com.cortes.combat.furfun.Antonieta::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("antonieta"));

    /** Napoleoco: orbita al jugador como esqueleto y se planta a llover flechas. (o_o) */
    public static final DeferredHolder<EntityType<?>, EntityType<com.cortes.combat.furfun.Napoleoco>> NAPOLEOCO =
            ENTITY_TYPES.register("napoleoco", () -> EntityType.Builder
                    .<com.cortes.combat.furfun.Napoleoco>of(com.cortes.combat.furfun.Napoleoco::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.8F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("napoleoco"));

    /** El vendedor IA: aparece cada tanto y vende armas, armaduras y balsamo. (o_o) */
    public static final DeferredHolder<EntityType<?>, EntityType<com.cortes.combat.furfun.VendorNpc>> VENDOR_IA =
            ENTITY_TYPES.register("vendor_ia", () -> EntityType.Builder
                    .<com.cortes.combat.furfun.VendorNpc>of(com.cortes.combat.furfun.VendorNpc::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.6F)
                    .clientTrackingRange(8)
                    .build("vendor_ia"));

    private ModEntities() {
    }
}
