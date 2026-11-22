package com.cortes.combat.net;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.CombatDamage;
import com.cortes.combat.core.CombatFeedback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Dice al jugador que recibio un golpe de COMBATE que su HUD debe reaccionar.
 *
 * <p><b>El servidor clasifica, el cliente solo dibuja.</b> `hurtTime` sube igual para una caida
 * que para una espada, asi que el cliente no puede distinguirlos. {@link CombatDamage} si puede,
 * y por eso la decision vive aca y el mensaje lleva un solo valor: HURT. (o_O)</p>
 *
 * <p>Los golpes que damos ya mandan HIT/KILL desde el motor; esto es el otro lado del combate.
 * No se duplican: un jugador que pega recibe HIT, el que recibe recibe HURT. (^o^)</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID)
public final class HurtFeedback {

    private HurtFeedback() {
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getNewDamage() > 0.0F)) {
            return;
        }
        if (!CombatDamage.isCombat(event.getSource())) {
            return;
        }
        ModNetworking.sendFeedback(player, CombatFeedback.HURT);
    }
}
