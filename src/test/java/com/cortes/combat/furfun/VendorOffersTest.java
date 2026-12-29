package com.cortes.combat.furfun;

import com.cortes.combat.item.WeaponFamily;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La tabla de ofertas del vendedor IA: unica, con precios positivos y con items que existen. (o_o)
 */
class VendorOffersTest {

    private static final Set<String> MOD_ITEMS = modItems();

    private static Set<String> modItems() {
        Set<String> names = new HashSet<>(WeaponFamily.allItemNames());
        names.addAll(Set.of("arcabuz", "colimador", "firestone", "balsamo_antiamor", "ram",
                "helluva_invocador", "sombrero_alibaba", "microfono_napoleoco", "mecha_antonieta",
                "mando_vendedor", "paquete_sorpresa"));
        return names;
    }

    @Test
    @DisplayName("cada oferta pide un item distinto, con cantidad y precio positivos")
    void offersAreDistinctAndPriced() {
        assertFalse(VendorOffers.ALL.isEmpty());
        Set<String> items = new HashSet<>();
        for (VendorOffers.Offer offer : VendorOffers.ALL) {
            assertTrue(offer.count() > 0, "cantidad no positiva: " + offer);
            assertTrue(offer.price() > 0, "precio no positivo: " + offer);
            String variant = offer.itemId() + "|" + offer.enchantments() + "|" + offer.potionId();
            assertTrue(items.add(variant), "oferta repetida: " + variant);
        }
        assertTrue(VendorOffers.ALL.size() > 16, "la tienda tiene que llenar mas de una pagina");
        assertTrue(VendorOffers.pageCount() > 1
                        && VendorOffers.ALL.size() <= VendorOffers.pageCount() * 16,
                "las paginas cubren toda la tabla");
    }

    @Test
    @DisplayName("los ids del mod existen y el resto es minecraft:")
    void theItemIdsExist() {
        for (VendorOffers.Offer offer : VendorOffers.ALL) {
            if (offer.itemId().startsWith("minecraft:")) {
                assertTrue(offer.itemId().length() > "minecraft:".length());
            } else {
                assertTrue(offer.itemId().startsWith("cortescombat:"), "namespace raro: " + offer);
                String path = offer.itemId().substring("cortescombat:".length());
                assertTrue(MOD_ITEMS.contains(path), "item del mod desconocido: " + offer.itemId());
            }
        }
    }

    @Test
    @DisplayName("el vendedor vende al menos un arma, una armadura y el objeto para bajar el amor")
    void theShopCoversTheThreeCategories() {
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> o.itemId().endsWith("_alabarda")
                || o.itemId().endsWith("_ropera") || o.itemId().endsWith("_daga")));
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> o.itemId().contains("chestplate")));
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> o.itemId().equals("cortescombat:balsamo_antiamor")));
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> !o.enchantments().isEmpty()),
                "falta alguna oferta encantada");
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> o.potionId() != null),
                "falta alguna pocion");
        assertTrue(VendorOffers.ALL.stream().anyMatch(o -> o.itemId().equals("cortescombat:sombrero_alibaba")),
                "falta el Sombrero de Ali Baba");
    }

    @Test
    @DisplayName("la tabla responde por indice y fuera de rango no existe")
    void indexBounds() {
        assertNotNull(VendorOffers.offer(0));
        assertEquals(VendorOffers.ALL.get(0), VendorOffers.offer(0));
        assertNull(VendorOffers.offer(-1));
        assertNull(VendorOffers.offer(VendorOffers.ALL.size()));
    }
}
