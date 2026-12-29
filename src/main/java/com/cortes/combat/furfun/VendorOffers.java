package com.cortes.combat.furfun;

import java.util.List;

/**
 * Las ofertas del vendedor IA: armas de más tier, armaduras y el bálsamo que baja el amor. (o_o)
 *
 * <p>Pura a propósito: el cliente dibuja la lista y el servidor cobra con la misma tabla. (^o^)</p>
 */
public final class VendorOffers {

    /** Una oferta: id de item, cantidad y precio en RAM. (o_o) */
    public record Offer(String itemId, int count, int price) {
    }

    /** El precio de todo se paga en el item RAM. (o_o) */
    public static final String CURRENCY_ID = "cortescombat:ram";

    public static final List<Offer> ALL = List.of(
            // Armas de más tier del mod. (o_o)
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
            new Offer("cortescombat:helluva_invocador", 1, 300));

    private VendorOffers() {
    }

    /** La oferta en esa posición, o {@code null} si el índice no existe. (o_o) */
    public static Offer offer(int index) {
        if (index < 0 || index >= ALL.size()) {
            return null;
        }
        return ALL.get(index);
    }
}
