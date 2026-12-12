package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelProfile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The viewmodel profile of one item, resolved and cached.
 *
 * <p><b>Un resolvedor por mano, y no uno solo.</b> La main y la offhand son dos items
 * distintos que pueden ser armas distintas, y una cache de un solo item no puede
 * contestarle a las dos: con una sola cache, el arma de la izquierda y la de la derecha se
 * pisan y la que se resolvio al final le gana a la otra. Con dos, cada mano contesta por
 * la suya.</p>
 *
 * <p>La resolucion es la misma que hacia {@code ItemViewModel}: nuestro componente, y si no
 * la pose del pack, y si no el perfil del molde. Lo que cambia aqui es que la clase es
 * propia y no un metodo con tres campos estaticos.</p>
 */
final class ViewModelResolver {

    // Resolution is cached on two reference compares rather than read per frame. The item
    // reference catches a swap, and the component reference catches a mod rewriting the profile
    // on the same item, which is rare enough that it should not happen and cheap enough that it
    // does not matter if it does.
    private Item cachedItem;
    private ViewModelProfile cachedComponent;
    private ViewModelProfile cachedProfile;
    /** El modo activo de un arma con stances, en la clave de la cache. (o_o) */
    private String cachedMode;

    /**
     * The profile for an item, in two layers.
     *
     * <p>Our own component, then the default for the weapon profile. Deliberately not the full
     * four-layer resolver that {@code WeaponStats} uses: the outer two layers there are an
     * override file and the derivation from an item's attack attributes, and both of those exist
     * to answer "how hard does this hit". A viewmodel has no such question to answer, and
     * deriving one from damage numbers would be inventing a look nobody asked for.</p>
     */
    ViewModelProfile resolve(ItemStack stack) {
        return resolve(stack, null);
    }

    /**
     * The same, with the weapon profile already resolved.
     *
     * <p><b>Para no resolver dos veces lo mismo.</b> La offhand necesita el perfil del arma
     * para su propia puerta (es un arma de la offhand o no) y el perfil del viewmodel para
     * dibujarla, y los dos salen de la misma llamada. Preguntarlo dos veces es resolver dos
     * veces: {@code WeaponStats.of} arma un resolvedor de packs y un perfil, y eso en cada
     * frame de cada mano.</p>
     *
     * @param known the weapon profile, or {@code null} when the caller does not have it
     */
    ViewModelProfile resolve(ItemStack stack, WeaponProfile known) {
        if (stack == null) {
            return ViewModelDefaults.of(WeaponProfile.UNARMED);
        }
        if (stack.isEmpty()) {
            // NOT ViewModelProfile.NONE. That was here from the start and it made the whole
            // UNARMED profile unreachable: an empty hand short circuits to NONE, and NONE is not
            // a weapon, so `chargingFist()` was dead code that three rounds of playtesting
            // reported as "the fist does not animate". A bare hand is a weapon in this design --
            // WeaponStats.of already answers UNARMED for it, and the fists are the fastest thing
            // in the game.
            return ViewModelDefaults.of(WeaponProfile.UNARMED);
        }
        ViewModelProfile own = com.cortes.combat.platform.WeaponData.viewmodelProfile(stack);
        // **La postura activa entra en la clave de la cache**: el mismo item con otro modo tiene
        // otra silueta, y una cache por item devolveria la del modo anterior. (o_o)
        String stanceMode = com.cortes.combat.platform.ItemStances.modeId(stack);
        if (cachedProfile != null
                && cachedItem == stack.getItem()
                && cachedComponent == own
                && java.util.Objects.equals(cachedMode, stanceMode)
                && (own != null || com.cortes.combat.weaponpack.WeaponPackStore.isEmpty())) {
            return cachedProfile;
        }
        // Sin componente: la pose del pack (capa 2) y si no, el perfil del molde (capa 3).
        // Fresco en cada frame a propósito cuando hay packs: se recargan en vivo y un perfil
        // cacheado congelaría el archivo de ayer. El fast-path del store deja el caso sin
        // packs en dos lecturas volátiles, así que el costo sólo existe para quien usa packs.
        WeaponProfile fallback = known != null ? known : WeaponStats.of(stack).profile();
        ViewModelProfile resolved = own != null
                ? own
                : stanceMode != null
                        ? ViewModelDefaults.halberdFor(stanceMode)
                        : PackPose.profileFor(stack, fallback);
        if (own != null || com.cortes.combat.weaponpack.WeaponPackStore.isEmpty()) {
            cachedItem = stack.getItem();
            cachedComponent = own;
            cachedMode = stanceMode;
            cachedProfile = resolved;
        }
        return resolved;
    }
}
