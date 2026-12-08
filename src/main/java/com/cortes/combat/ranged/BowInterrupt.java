package com.cortes.combat.ranged;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.CombatDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Un golpe de combate <b>rompe el tensado</b>: la flecha no sale.
 *
 * <p><b>La desventaja que paga la cadencia.</b> El arco del diseno tira rapido, vuela rapido y
 * pega menos; lo que lo hace fragil es que <b>te lo cortan pegandote</b>. Sin esto, el arco rapido
 * seria estrictamente mejor que el de vanilla contra un cuerpo a cuerpo: mas tiros, mismos
 * frames, y nunca pierde el tiro que ya tenia armado. (o_o)</p>
 *
 * <p><b>Solo dano de COMBATE.</b> Se usa la misma clasificacion que el HUD reactivo
 * ({@link CombatDamage}): caerse de un barranco o ahogarse no corta el tiro, una flecha enemiga
 * si. Es la misma pregunta que ya se contesto una vez y no se vuelve a escribir.</p>
 *
 * <p><b>{@code stopUsingItem} y no {@code releaseUsingItem}.</b> El primero suelta el item sin
 * llamar a {@code releaseUsing}, que es exactamente "el tensado se rompe": no hay flecha, no hay
 * sonido de disparo, y el cliente deja de dibujar la cuerda en el mismo tick en que llega el flag
 * sincronizado. El segundo <em>dispararia</em> la flecha, que es lo contrario.</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID)
public final class BowInterrupt {

    private BowInterrupt() {
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!BowRules.interrupts(BowRework.tuning())) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getNewDamage() > 0.0F)) {
            return;
        }
        if (!player.isUsingItem() || !player.getUseItem().is(Items.BOW)) {
            return;
        }
        if (!CombatDamage.isCombat(event.getSource())) {
            return;
        }
        // **El tensado se cae, no se dispara.** Ver el javadoc de la clase. (o_o)
        player.stopUsingItem();
    }
}
