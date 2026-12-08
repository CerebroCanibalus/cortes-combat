package com.cortes.combat.ranged;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.CombatDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El gemelo de 1.20.1 del corte del tensado: <b>misma regla, mismo evento de Forge</b>.
 *
 * <p>Forge 1.20.1 no tiene los dos {@code LivingDamageEvent} de NeoForge: tiene
 * {@code LivingHurtEvent}, que corre antes de la armadura y trae {@code getAmount()}. Para
 * "cualquier golpe corta el tiro" es el evento correcto: importa que te pegaron, no cuanto te
 * quedo despues del peto. Es el mismo que {@code HurtFeedback} usa en esta pata, y por la misma
 * razon. (o_o)</p>
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class BowInterrupt {

    private BowInterrupt() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!BowRules.interrupts(BowRework.tuning())) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getAmount() > 0.0F)) {
            return;
        }
        if (!player.isUsingItem() || !player.getUseItem().is(Items.BOW)) {
            return;
        }
        if (!CombatDamage.isCombat(event.getSource())) {
            return;
        }
        player.stopUsingItem();
    }
}
