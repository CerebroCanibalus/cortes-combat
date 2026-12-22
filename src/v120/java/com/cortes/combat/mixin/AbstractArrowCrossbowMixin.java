package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowArrowSync;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.projectile.AbstractArrow;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gemelo 1.20.1 de la sincronizacion del perno: {@code defineSynchedData()} sin argumentos y los
 * tres accesores definidos en el {@code <clinit>} de {@code AbstractArrow}. Ver el gemelo de
 * 1.21.1 para el porque del {@code ArrayIndexOutOfBoundsException}. (o_o)
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowCrossbowMixin implements CrossbowArrowSync {

    @Unique
    private static final EntityDataAccessor<Byte> CC_MODULE =
            SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BYTE);

    @Unique
    private static final EntityDataAccessor<Byte> CC_LEVEL =
            SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BYTE);

    @Unique
    private static final EntityDataAccessor<Integer> CC_OWNER =
            SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.INT);

    @Unique
    private static final EntityDataAccessor<Byte> CC_ROPE =
            SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BYTE);

    @Inject(require = 1, method = "defineSynchedData", at = @At("TAIL"))
    private void cc$define(CallbackInfo ci) {
        SynchedEntityData data = ((AbstractArrow) (Object) this).getEntityData();
        data.define(CC_MODULE, (byte) 0);
        data.define(CC_LEVEL, (byte) 0);
        data.define(CC_OWNER, -1);
        data.define(CC_ROPE, (byte) 0);
    }

    @Override
    public int ccModule() {
        return ((AbstractArrow) (Object) this).getEntityData().get(CC_MODULE);
    }

    @Override
    public void ccSetModule(int module) {
        ((AbstractArrow) (Object) this).getEntityData().set(CC_MODULE, (byte) module);
    }

    @Override
    public int ccLevel() {
        return ((AbstractArrow) (Object) this).getEntityData().get(CC_LEVEL);
    }

    @Override
    public void ccSetLevel(int level) {
        ((AbstractArrow) (Object) this).getEntityData().set(CC_LEVEL, (byte) level);
    }

    @Override
    public int ccOwner() {
        return ((AbstractArrow) (Object) this).getEntityData().get(CC_OWNER);
    }

    @Override
    public void ccSetOwner(int ownerId) {
        ((AbstractArrow) (Object) this).getEntityData().set(CC_OWNER, ownerId);
    }

    @Override
    public boolean ccRope() {
        return ((AbstractArrow) (Object) this).getEntityData().get(CC_ROPE) != 0;
    }

    @Override
    public void ccSetRope(boolean rope) {
        ((AbstractArrow) (Object) this).getEntityData().set(CC_ROPE, (byte) (rope ? 1 : 0));
    }
}
