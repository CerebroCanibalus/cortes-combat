package com.cortes.combat.net;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.CombatDamage;
import com.cortes.combat.core.CombatFeedback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El gemelo de 1.20.1: mismo criterio, distinto evento (LivingHurtEvent, que aca corre antes de
 * la armadura). El servidor clasifica el dano y el cliente solo recibe HURT. (o_O)
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class HurtFeedback {

    private HurtFeedback() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getAmount() > 0.0F)) {
            return;
        }
        if (!CombatDamage.isCombat(event.getSource())) {
            return;
        }
        ModNetworking.sendFeedback(player, CombatFeedback.HURT);
    }
}
