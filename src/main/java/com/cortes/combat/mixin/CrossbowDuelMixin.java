package com.cortes.combat.mixin;

import com.cortes.combat.client.CrossbowDuel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * El boton derecho de las dos ballestas: <b>redirige la mano, no el click</b>.
 *
 * <p>Ver {@link CrossbowDuel} para la tabla. El unico detalle de mixin: el handler recibe el
 * {@code gameMode} porque la llamada redirigida es de instancia y su receptor no es {@code this}
 * -- el {@code this} del mixin es el {@code Minecraft}, que es otro objeto. (o_o)</p>
 *
 * <p>La redireccion cae <b>despues</b> de que el mundo haya tenido su oportunidad: abrir un cofre
 * o colocar un bloque se resuelve antes y sigue funcionando igual. Y cae antes de la llamada, asi
 * que el juego ve un solo uso de item por vuelta. (^_^)</p>
 */
@Mixin(Minecraft.class)
public abstract class CrossbowDuelMixin {

    @Redirect(require = 1, method = "startUseItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem"
                            + "(Lnet/minecraft/world/entity/player/Player;"
                            + "Lnet/minecraft/world/InteractionHand;)"
                            + "Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult cortescombat$routeTheHand(MultiPlayerGameMode mode, Player player,
                                                        InteractionHand hand) {
        return CrossbowDuel.press(mode, player, hand);
    }
}
