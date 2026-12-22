package com.cortes.combat.mixin;

import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.BowRules;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El freno de usar un arma a distancia: <b>x0.45 para el arco y ninguno para la ballesta</b>, y
 * la recarga de la ballesta no impide empezar a correr.
 *
 * <h2>Donde vive el freno, y por que aca</h2>
 *
 * <p>Vanilla lo aplica <b>en el cliente</b>, en {@code LocalPlayer#aiStep}: si el jugador esta
 * usando un item, multiplica {@code leftImpulse} y {@code forwardImpulse} por 0.2 y listo. No hay
 * un modificador de velocidad, no hay nada del lado del server, y por eso este es un mixin de
 * cliente: el server nunca supo del freno y no tiene nada que corregir. (o_o)</p>
 *
 * <h2>El bug del sprint, y por que la correccion se movio</h2>
 *
 * <p>"Recargar no deja correr cuando presiono el boton de correr, solo si previamente estaba
 * corriendo." No era el freno: era <b>el orden</b>. La correccion se aplicaba al final de
 * {@code aiStep}, y el chequeo de sprint corre antes. Ese chequeo pide
 * {@code forwardImpulse >= 0.8}, y el jugador venia de un 0.2 de vanilla: nunca alcanzaba, y por
 * eso solo el que ya venia corriendo podia seguir. La correccion se aplica ahora antes de
 * {@code canStartSprinting()}, que es el primer lugar donde el impulso se vuelve a mirar.
 * (o_o)</p>
 *
 * <h2>Las dos puertas del sprint</h2>
 *
 * <p>Ademas del impulso, vanilla pregunta {@code !isUsingItem()} <b>dos veces</b>: una dentro de
 * {@code canStartSprinting} y otra en la condicion de la tecla. Las dos se contestan que no
 * mientras se recarga una ballesta -- la recarga es la identidad de la pistola, no una postura que
 * la frene. Con el arco no se toca: tensar un arco si es una postura. (^_^)</p>
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerBowMixin {

    /** El freno vanilla de usar un item es x0.2: el inverso lo devuelve a velocidad normal. (o_o) */
    private static final float VANILLA_USE_SLOWDOWN = 0.2F;

    /**
     * La correccion del freno, antes del primer chequeo de sprint.
     *
     * <p>Se inyecta en la llamada a {@code canStartSprinting()}: para ese punto vanilla ya aplico
     * su 0.2, y falta todo el resto de {@code aiStep} -- incluido {@code super.aiStep()}, que es
     * donde el movimiento usa de verdad estos dos numeros. (o_o)</p>
     */
    @Inject(require = 1, method = "aiStep",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;canStartSprinting()Z",
                    shift = At.Shift.BEFORE))
    private void cortescombat$rangedSlowdown(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (!player.isUsingItem()) {
            return;
        }
        ItemStack used = player.getUseItem();
        float correction;
        if (used.is(Items.BOW)) {
            correction = BowRules.moveCorrection(BowRework.tuning());
        } else if (used.getItem() instanceof CrossbowItem) {
            correction = CrossbowRules.moveCorrection(CrossbowRework.tuning());
        } else if (used.getItem() instanceof TridentItem) {
            // **Cargar el tiro del tridente no frena al jugador** (buff pedido en el playtest):
            // se deshace el x0.2 de vanilla. El arco y la ballesta siguen por su tabla. (o_o)
            correction = 1.0F / VANILLA_USE_SLOWDOWN;
        } else {
            return;
        }
        if (correction == 1.0F) {
            // Apagado (o el freno es el de vanilla): el bloque de vanilla ya dijo lo suyo. (^_^)
            return;
        }
        player.input.leftImpulse *= correction;
        player.input.forwardImpulse *= correction;
    }

    /**
     * La puerta de la tecla de sprint.
     *
     * <p>Es la segunda lectura de {@code isUsingItem} en {@code aiStep}; la primera es la del
     * bloque del freno, que tiene que seguir siendo verdadera para que el 0.2 de vanilla se
     * aplique y la correccion de arriba lo deshaga. (o_o)</p>
     *
     * <p><b>{@code require = 0} porque esa segunda llamada es un parche de NeoForge.</b> El
     * {@code aiStep} de vanilla 1.21.1 solo tiene la lectura del freno; la de la condicion de la
     * tecla de sprint la agrega {@code LocalPlayer.java.patch}. En un entorno con el bytecode de
     * vanilla (Kilt/Fabric) la llamada no existe, Mixin escanea 0 objetivos y con {@code require}
     * por defecto tumba el arranque entero. Aca no se pierde nada: sin esa llamada tampoco hay
     * puerta que abrir, y en NeoForge se aplica igual. (âŒ’â€¿âŒ’)</p>
     */
    @Redirect(method = "aiStep",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z",
                    ordinal = 1),
            require = 0)
    private boolean cortescombat$reloadDoesNotStopTheSprint(LocalPlayer self) {
        return self.isUsingItem() && !cortescombat$reloadingCrossbow(self);
    }

    /** Y la puerta de adentro de {@code canStartSprinting}, que es la otra mitad. (o_o) */
    @Redirect(require = 1, method = "canStartSprinting",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean cortescombat$canStartSprintingWhileReloading(LocalPlayer self) {
        return self.isUsingItem() && !cortescombat$reloadingCrossbow(self);
    }

    /** Si lo que se esta usando es una ballesta con el rework encendido. (o_o) */
    private static boolean cortescombat$reloadingCrossbow(LocalPlayer player) {
        return player.isUsingItem()
                && player.getUseItem().getItem() instanceof CrossbowItem
                && CrossbowRework.tuning().enabled();
    }
}
