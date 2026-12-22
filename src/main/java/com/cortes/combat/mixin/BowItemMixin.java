package com.cortes.combat.mixin;

import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.BowRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * La ventana de tension del arco, en <b>la llamada</b> y no en el metodo.
 *
 * <p><b>Por que un {@code @Redirect} de la llamada de {@code releaseUsing} y no un
 * {@code @Inject} en {@code getPowerForTime}.</b> Porque {@code getPowerForTime} tiene tres
 * llamadores: {@code BowItem#releaseUsing}, {@code CrossbowItem} y
 * {@code RangedBowAttackGoal} (los esqueletos). Cambiar el metodo entero le cambiaria la curva a
 * la ballesta y a los esqueletos, que no es lo que se pidio. La llamada de adentro del arco es la
 * unica que es del arco. (o_o)</p>
 *
 * <p><b>Y por que redirigir en vez de {@code @ModifyArg}.</b> Modificar el argumento (los ticks)
 * obligaria a convertir ticks de una ventana a la otra con una division entera: el numero que
 * sale de aca ya no seria el que dice {@link BowRules#power}, y el test de la regla dejaria de
 * probar lo que el juego cobra. Redirigida la llamada, la funcion pura ES la cuenta.</p>
 *
 * <p>Apagado el rework, {@link BowRules#power} devuelve la curva de vanilla exacta (ventana 20),
 * asi que el mixin no tiene una rama "si no, lo de siempre": tiene una sola cuenta que en el caso
 * apagado da lo mismo que vanilla. (^_^)</p>
 */
@Mixin(BowItem.class)
public abstract class BowItemMixin {

    /**
     * El ultimo parametro es el contenedor: {@code releaseUsing(ItemStack, Level, LivingEntity,
     * int)}. Un {@code @Redirect} si los recibe (a diferencia de {@code @ModifyArg}, que no).
     *
     * <p><b>Y el handler NO es estatico, aunque la llamada redirigida si lo sea.</b> Lo que manda
     * es el metodo que la CONTIENE: {@code releaseUsing} es de instancia, asi que el handler
     * tambien. Con {@code static} el juego no arranca -- {@code InvalidInjectionException: 'static'
     * modifier of handler method does not match target} -- y el build compila igual. Lo cazo el
     * server de 1.20.1 real, que es para lo que esta. (o_o)</p>
     */
    @Redirect(require = 1, method = "releaseUsing",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
    private float cortescombat$bowPower(int charge, ItemStack stack, Level level,
                                        LivingEntity shooter, int timeLeft) {
        return BowRules.power(charge, BowRework.tuning());
    }
}
