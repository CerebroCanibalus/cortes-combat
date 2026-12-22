package com.cortes.combat.mixin;

import com.cortes.combat.anim.EntityAnimationClient;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El unico enganche de la libreria de animaciones por entidad: <b>un mixin para todos los seres
 * vivos</b>, no uno por modelo. (o_o)
 *
 * <p><b>Se inyecta despues de {@code EntityModel#setupAnim} en el renderer base.</b> Ahi el modelo
 * ya tiene la pose de vanilla armada y falta dibujarlo; la libreria suma el clip propio si la
 * entidad tiene uno. El renderer base cubre a todos los {@code LivingEntityRenderer}; el mixin no
 * nombra a ningun bicho. (o_o)</p>
 *
 * <p><b>El descriptor esta verificado en las dos patas:</b> {@code render} recibe
 * {@code (LivingEntity, float, float, PoseStack, MultiBufferSource, int)} y llama a
 * {@code EntityModel.setupAnim(Entity, float, float, float, float, float)}. (o_o)</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class EntityAnimationRendererMixin {

    @Inject(require = 1, 
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
                    shift = At.Shift.AFTER))
    private void cortes$applyEntityAnimation(LivingEntity entity, float entityYaw, float partialTicks,
                                             PoseStack poseStack, MultiBufferSource buffer,
                                             int packedLight, CallbackInfo callback) {
        EntityAnimationClient.apply(((LivingEntityRenderer<?, ?>) (Object) this).getModel(),
                entity, entity.tickCount + partialTicks);
    }
}
