package com.cortes.combat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * La ballesta cargada en la main se dibuja <b>en la esquina, como en la offhand</b>, y las dos
 * manos se dibujan aunque una tape a la otra.
 *
 * <h2>El pedido y lo que lo causaba</h2>
 *
 * <p>"En la main hand se pone en medio en vez de en la esquina como cuando se lleva en la offhand,
 * y estorba mucho a la vista." Lo hacia vanilla, y se lee en
 * {@code ItemInHandRenderer#renderArmWithItem}: cuando la ballesta esta cargada y la mano es la
 * principal, mueve el arma {@code -0.641864} hacia el centro y la rota diez grados --
 * {@code flag1 && swingProgress < 0.001F && flag}. La offhand no entra en ese bloque porque el
 * tercer termino es justamente "es la main", asi que las dos manos se dibujaban en dos lugares.
 * (o_o)</p>
 *
 * <p><b>La cura es contestar que no a {@code isCharged} en esta llamada.</b> Es la unica vez que
 * el metodo pregunta, y la respuesta solo enciende ese corrimiento: el arma sigue dibujandose con
 * su modelo cargado (eso lo decide otro predicado, sobre el componente), y la pose de tercera
 * persona no pasa por aca. (^_^)</p>
 *
 * <h2>Y la mano que desaparecia</h2>
 *
 * <p>{@code evaluateWhichHandsToRender} devuelve {@code RENDER_MAIN_HAND_ONLY} cuando la ballesta
 * de la main esta cargada, y {@code onlyForHand(...)} mientras se usa un arco o una ballesta. Con
 * una ballesta en cada mano eso es exactamente el bug reportado: "cuando tengo una ballesta
 * cargada en la mainhand esta oculta la de la offhand". Las dos decisiones se toman con dos
 * preguntas privadas -- {@code isUsingItem} e {@code isChargedCrossbow} -- y **esas** son las que
 * se redirigen: devolver {@code false} con una ballesta en cada mano deja la seleccion en
 * {@code RENDER_BOTH_HANDS} sin nombrar el enum, que es paquete-privado en las dos patas. (o_o)</p>
 */
/**
 * Prioridad BAJA a propósito: ante un conflicto de {@code @Redirect} gana el mixin de otro mod
 * y el nuestro se saltea sin romper el arranque -- los cuatro redirects de acá son
 * {@code require = 0} justamente por eso. Un mod de viewmodel instalado es intencionalidad del
 * jugador: reemplaza el sistema, no lo pelea. (o_o)
 *
 * <p><b>500 se midió, no se dedujo.</b> Con 1500 el nuestro aplicaba primero y Punchy quedaba
 * sin target (su {@code require} default tumbaba el cliente); con 500 Punchy aplica primero y
 * el nuestro se saltea. En esta pila la prioridad MAYOR se aplica primero, al revés de lo que
 * dice el javadoc de {@code Mixin#priority}.</p>
 */
@Mixin(value = ItemInHandRenderer.class, priority = 500)
public abstract class CrossbowHoldMixin {

    @Redirect(method = "renderArmWithItem", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/CrossbowItem;"
                            + "isCharged(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean cortescombat$theCornerIsNotTheMiddle(
            ItemStack held, AbstractClientPlayer player, float partialTicks, float pitch,
            InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress,
            PoseStack pose, MultiBufferSource buffers, int light) {
        // **Solo la main.** En la offhand el bloque no corre (pide `flag`), asi que devolver el
        // valor de verdad ahi no cambia nada y deja el metodo contando lo mismo que antes. (o_o)
        return hand != InteractionHand.MAIN_HAND;
    }

    /**
     * Con una ballesta en cada mano, cargar no elige una sola: se dibujan las dos. (o_o)
     *
     * <p>Es la primera pregunta de {@code evaluateWhichHandsToRender}: si esta usando un item,
     * delega en {@code selectionUsingItemWhileHoldingBowLike}, que devuelve "solo la mano que se
     * usa". Con dos ballestas, la respuesta honesta es "las dos". (^_^)</p>
     */
    @Redirect(method = "evaluateWhichHandsToRender", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private static boolean cortescombat$usingACrossbowKeepsBothHands(LocalPlayer player) {
        return player.isUsingItem()
                && !(cortescombat$bothCrossbows() && player.getUseItem().getItem()
                instanceof CrossbowItem);
    }

    /** La segunda: una ballesta cargada en la main ya no significa "solo la main". (o_o) */
    @Redirect(method = "evaluateWhichHandsToRender", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;"
                            + "isChargedCrossbow(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean cortescombat$bothCrossbowsDrawBoth(ItemStack stack) {
        return cortescombat$chargedCrossbowOrBothHands(stack);
    }

    /** Y la misma pregunta dentro del camino de "estoy usando un arco o una ballesta". (o_o) */
    @Redirect(method = "selectionUsingItemWhileHoldingBowLike", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;"
                            + "isChargedCrossbow(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean cortescombat$bothCrossbowsDrawBothWhileUsing(ItemStack stack) {
        return cortescombat$chargedCrossbowOrBothHands(stack);
    }

    /** La respuesta que vanilla daria, salvo que las dos manos tengan una ballesta. (o_o) */
    private static boolean cortescombat$chargedCrossbowOrBothHands(ItemStack stack) {
        if (cortescombat$bothCrossbows()) {
            return false;
        }
        return stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack);
    }

    /** El caso que esta ronda agrega: una ballesta en cada mano. (o_o) */
    private static boolean cortescombat$bothCrossbows() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null
                && player.getMainHandItem().getItem() instanceof CrossbowItem
                && player.getOffhandItem().getItem() instanceof CrossbowItem;
    }
}
