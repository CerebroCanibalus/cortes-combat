package com.cortes.combat.furfun;

import java.util.List;

/**
 * Las ofertas del vendedor IA: armas, armaduras, cosas encantadas, pociones, el balsamo, el
 * Invocador de Helluva Bunny y cinco juguetes unicos. (o_o)
 *
 * <p>Pura a proposito: el cliente dibuja la lista y el servidor cobra con la misma tabla. Cada
 * oferta puede llevar encantamientos o una pocion, que se hornean sobre el {@code ItemStack} en
 * {@link VendorStacks}. (^o^)</p>
 */
public final class VendorOffers {

    /** Un encantamiento de la oferta: id de registro y nivel. (o_o) */
    public record EnchantSpec(String id, int level) {
    }

    /** Una oferta: id de item, cantidad, precio en RAM y extras (encantamientos / pocion). (o_o) */
    public record Offer(String itemId, int count, int price,
                        List<EnchantSpec> enchantments, String potionId) {

        /** Oferta simple, sin encantamientos ni pocion. (o_o) */
        public Offer(String itemId, int count, int price) {
            this(itemId, count, price, List.of(), null);
        }
    }

    /** El precio de todo se paga en el item RAM. (o_o) */
    public static final String CURRENCY_ID = "cortescombat:ram";

    /** Descuento del Sombrero de Ali BaBa cuando esta en el inventario. (o_o) */
    public static final double HAT_DISCOUNT = 0.75D;

    private static Offer enchanted(String itemId, int price, EnchantSpec... specs) {
        return new Offer(itemId, 1, price, List.of(specs), null);
    }

    private static Offer potion(String itemId, int price, String potionId) {
        return new Offer(itemId, 1, price, List.of(), potionId);
    }

    private static EnchantSpec e(String id, int level) {
        return new EnchantSpec(id, level);
    }

    public static final List<Offer> ALL = List.of(
            // Armas de mas tier del mod. (o_o)
            new Offer("cortescombat:diamond_alabarda", 1, 48),
            new Offer("cortescombat:diamond_martillo", 1, 56),
            new Offer("cortescombat:netherite_daga", 1, 64),
            new Offer("cortescombat:netherite_ropera", 1, 88),
            new Offer("cortescombat:warden_guantes", 1, 160),
            new Offer("cortescombat:colimador", 1, 120),
            new Offer("cortescombat:arcabuz", 1, 48),
            new Offer("cortescombat:firestone", 8, 16),
            // Armaduras. (o_o)
            new Offer("minecraft:diamond_helmet", 1, 24),
            new Offer("minecraft:diamond_chestplate", 1, 32),
            new Offer("minecraft:diamond_leggings", 1, 28),
            new Offer("minecraft:diamond_boots", 1, 20),
            new Offer("minecraft:netherite_chestplate", 1, 96),
            // Para bajar el nivel de amor. (o_o)
            new Offer("cortescombat:balsamo_antiamor", 1, 8),
            // **El Invocador del Helluva Bunny**: una buena pila de RAM y el Fin llega cuando vos
            // quieras. Al final de la tabla para no mover los indices de siempre. (o_o)
            new Offer("cortescombat:helluva_invocador", 1, 300),
            // **Los cinco juguetes unicos del robot** (pagina 2 en el orden de la tienda). (o_o)
            new Offer("cortescombat:sombrero_alibaba", 1, 140),
            new Offer("cortescombat:microfono_napoleoco", 1, 90),
            new Offer("cortescombat:mecha_antonieta", 1, 70),
            new Offer("cortescombat:mando_vendedor", 1, 55),
            new Offer("cortescombat:paquete_sorpresa", 1, 30),
            // **Herramientas y armas encantadas** (o_o)
            enchanted("minecraft:diamond_pickaxe", 72,
                    e("minecraft:efficiency", 4), e("minecraft:unbreaking", 3),
                    e("minecraft:mending", 1)),
            enchanted("minecraft:diamond_axe", 76,
                    e("minecraft:sharpness", 4), e("minecraft:unbreaking", 3)),
            enchanted("minecraft:diamond_shovel", 68,
                    e("minecraft:efficiency", 4), e("minecraft:fortune", 2),
                    e("minecraft:unbreaking", 3)),
            enchanted("minecraft:diamond_sword", 96,
                    e("minecraft:sharpness", 5), e("minecraft:fire_aspect", 2),
                    e("minecraft:looting", 2)),
            enchanted("minecraft:bow", 84,
                    e("minecraft:power", 4), e("minecraft:punch", 2), e("minecraft:infinity", 1)),
            enchanted("cortescombat:diamond_ropera", 92,
                    e("minecraft:sharpness", 4), e("minecraft:unbreaking", 2)),
            enchanted("cortescombat:netherite_ropera", 150,
                    e("minecraft:sharpness", 5), e("minecraft:unbreaking", 2)),
            // **Pociones** (o_o)
            potion("minecraft:potion", 12, "minecraft:strong_healing"),
            potion("minecraft:potion", 12, "minecraft:strong_swiftness"),
            potion("minecraft:potion", 16, "minecraft:strong_strength"),
            potion("minecraft:potion", 18, "minecraft:strong_regeneration"),
            potion("minecraft:potion", 10, "minecraft:long_night_vision"),
            potion("minecraft:potion", 10, "minecraft:long_fire_resistance"),
            potion("minecraft:splash_potion", 20, "minecraft:strong_harming"));

    private VendorOffers() {
    }

    /** La oferta en esa posicion, o {@code null} si el indice no existe. (o_o) */
    public static Offer offer(int index) {
        if (index < 0 || index >= ALL.size()) {
            return null;
        }
        return ALL.get(index);
    }

    /** Precio final con el descuento del Sombrero de Ali BaBa (25 %). (o_o) */
    public static int priceFor(Offer offer, boolean hasAlibabaHat) {
        if (!hasAlibabaHat) {
            return offer.price();
        }
        return Math.max(1, (int) Math.round(offer.price() * HAT_DISCOUNT));
    }

    /** Cuantas paginas de tienda hay (16 ofertas por pagina). (o_o) */
    public static int pageCount() {
        return Math.max(1, (ALL.size() + 15) / 16);
    }
}
