package com.cortes.combat.reach;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.entity.PartEntity;

public final class SubHitboxTargets {

    private SubHitboxTargets() {
    }

    public static boolean isCombatTarget(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof LivingEntity) {
            return true;
        }
        if (entity instanceof PartEntity<?>) {
            return true;
        }
        return entity.getClass().getSimpleName().equals("EnderCrystal");
    }
}