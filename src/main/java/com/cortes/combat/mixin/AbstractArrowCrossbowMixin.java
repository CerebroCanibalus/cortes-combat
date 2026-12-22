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
 * Sincroniza al cliente el modulo, el nivel y el tirador de un perno de ballesta.
 *
 * <p>Hace falta para que la cuerda del Arpon sepa que el perno en vuelo es suyo; el impacto y el
 * dano corren en el servidor y leen {@code persistentData}. Tres datos en el {@code SynchedEntityData}
 * y nada mas. (o_o)</p>
 *
 * <h2>Los accesores se definen ACA, no en una clase ayudante</h2>
 *
 * <p><b>La version vieja estaba en {@code CrossbowArrowData} y la primera flecha reventaba con
 * {@code ArrayIndexOutOfBoundsException}.</b> {@code SynchedEntityData.defineId} saca el id de una
 * tabla por arbol de clases, y el {@code Builder} de cada entidad toma el tamaÃ±o de esa tabla en su
 * constructor (que corre en {@code Entity.<init>}, o sea, antes de {@code defineSynchedData}). Al
 * llamar {@code defineId} desde otra clase, la primera vez que se creaba una flecha el id quedaba
 * por afuera del arreglo ya dimensionado, y todas las veces siguientes el arbol cacheado seguia
 * congelado en el mismo tamaÃ±o. Como campo estatico de este mixin, Mixin mueve el inicializador al
 * {@code <clinit>} de {@code AbstractArrow}: el id se reserva cuando la clase se inicializa, antes
 * de que exista ningun {@code Builder}, y la llamada queda a nombre de la clase correcta. (o_o)</p>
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
    private void cc$define(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CC_MODULE, (byte) 0);
        builder.define(CC_LEVEL, (byte) 0);
        builder.define(CC_OWNER, -1);
        builder.define(CC_ROPE, (byte) 0);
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
