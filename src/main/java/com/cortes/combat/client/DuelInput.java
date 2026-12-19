package com.cortes.combat.client;

import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Who owns each button when there are two weapons.
 *
 * <p><b>Una sola puerta de reparto, y las reglas son puras.</b> La tabla de manos y el
 * arbitration viven en {@link HandRules}, que es Java pelado y se puede probar sin el juego.
 * Esta clase es la parte que sabe que hay un jugador, un cursor y dos slots.</p>
 *
 * <h2>El reparto</h2>
 *
 * <ul>
 *   <li><b>El boton izquierdo</b>: si la offhand tiene un arma, ataca con la offhand. Si no,
 *       ataca con la main, como siempre.</li>
 *   <li><b>El boton derecho</b>: en un duelo (las dos manos con arma) ataca con la main. Fuera
 *       del duelo, es la especial y la guardia, como siempre.</li>
 * </ul>
 *
 * <h2>Y las prioridades que el General pidio</h2>
 *
 * <ol>
 *   <li><b>Poner bloques SIEMPRE es prioridad.</b> Un bloque en la main bajo la mira se
 *       coloca, aunque la offhand tenga un arma: el jugador que quiere colocar esta
 *       colocando.</li>
 *   <li><b>Atacar tiene prioridad sobre interactuar.</b> En plena pelea el boton es un
 *       ataque, y que el item en la mano tambien se pueda usar es un detalle.</li>
 * </ol>
 */
public final class DuelInput {

    private DuelInput() {
    }

    /**
     * Whether the weapon in the off hand may attack.
     *
     * <p><b>Solo para ARMAS.</b> Un bloque, una antorcha o un escudo en la offhand no atacan
     * nunca: la pregunta es si el item de ahi pelea, y esa pregunta la contesta el perfil
     * resuelto, no el nombre del item.</p>
     *
     * <p>Y la main no puede ocupar la offhand: un arma de dos manos ya la esta usando.</p>
     */
    public static boolean offhandCanAttack(LocalPlayer player) {
        if (player == null) {
            return false;
        }
        WeaponProfile main = com.cortes.combat.attack.WeaponStats
                .of(player.getMainHandItem()).profile();
        WeaponProfile off = com.cortes.combat.attack.WeaponStats
                .of(player.getOffhandItem()).profile();
        if (HandRules.offhandOccupied(HandRules.policyOf(main))) {
            return false;
        }
        // **El par de guanteletes NO es el camino de la offhand.**
        //
        // <p>Los guanteletes se llevan en las dos manos y las dos manos se turnan, pero el turno
        // lo decide el SERVER: el click izquierdo es un click normal y el server elige la mano.
        // Si el click izquierdo fuera por el camino de la offhand, el servidor recibiria un
        // "golpe de offhand" y el turno no existiria.</p>
        if (HandRules.glovePair(main, off)) {
            return false;
        }
        return HandRules.offhandIsWeapon(off);
    }

    /**
     * Whether both hands are armed and the duel is on.
     *
     * <p><b>Las dos tienen que ser armas duales.</b> Una espada y un escudo es el kit de
     * siempre, no un duelo.</p>
     */
    public static boolean isDuel(LocalPlayer player) {
        if (player == null) {
            return false;
        }
        return HandRules.isDuel(
                com.cortes.combat.attack.WeaponStats.of(player.getMainHandItem()).profile(),
                com.cortes.combat.attack.WeaponStats.of(player.getOffhandItem()).profile());
    }

    /**
     * La comida de la offhand manda sobre el arma o el escudo de la main al presionar usar. (o_o)
     *
     * <p>Comer es la intencion mas inmediata: un tridente en la main no se tira ni un escudo se
     * levanta si la otra mano trae comida. Si la main ya es comida no entra: ahi decide vanilla.
     * (o_o)</p>
     */
    public static boolean offhandFoodHasPriority(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack off = player.getOffhandItem();
        if (off.isEmpty() || off.getFoodProperties(player) == null) {
            return false;
        }
        ItemStack main = player.getMainHandItem();
        return main.isEmpty() || main.getFoodProperties(player) == null;
    }

    /**
     * Whether the right click would place a block.
     *
     * <p><b>La main tiene un bloque y el cursor esta sobre una cara de un bloque.</b> Esa es
     * la unica forma de colocar, y es la que gana siempre.</p>
     *
     * <p>La pregunta es <b>la clase del item</b> y no un tag: {@code ItemTags.BLOCKS} no existe
     * en 1.21.1 (verificado en las fuentes de 21.1.250), y un tag seria ademas una lista que
     * alguien tiene que mantener al dia. Lo que coloca bloques es un {@code BlockItem}, y eso
     * es lo unico que importa.</p>
     */
    public static boolean placingBlock(Minecraft mc, LocalPlayer player) {
        if (mc == null || player == null || !(mc.hitResult instanceof BlockHitResult)) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return held != null && !held.isEmpty()
                && held.getItem() instanceof net.minecraft.world.item.BlockItem;
    }

    /**
     * What the right button does.
     *
     * <p><b>La respuesta sale de la regla pura</b>, con los tres hechos del mundo: si se esta
     * colocando un bloque, si hay una interaccion y si el ataque es posible.</p>
     */
    public static HandRules.PressOutcome rightButtonOutcome(Minecraft mc, LocalPlayer player) {
        boolean placing = placingBlock(mc, player);
        boolean interaction = mc != null && mc.hitResult != null
                && mc.hitResult.getType() != HitResult.Type.MISS;
        // **En un duelo el boton derecho es el ataque de la main.** Fuera del duelo no lo es:
        // ahi el boton derecho es la especial y la guardia, que son el corazon del diseno.
        //
        // **Y con un par de guanteletes tambien.** Los guanteletes no tienen especial (no tienen
        // nada en el boton derecho), asi que el boton derecho es el golpe, igual que el izquierdo.
        // Los dos botones hacen autogolpe y las manos se turnan: eso es lo que el General pidio.
        boolean canAttack = isDuel(player) || com.cortes.combat.hands.Gloves.isPair(player);
        return HandRules.decide(placing, interaction, canAttack);
    }

    /** Whether the right button is the main hand's attack right now. */
    public static boolean rightButtonIsTheAttack(Minecraft mc, LocalPlayer player) {
        return rightButtonOutcome(mc, player) == HandRules.PressOutcome.ATTACK;
    }
}
