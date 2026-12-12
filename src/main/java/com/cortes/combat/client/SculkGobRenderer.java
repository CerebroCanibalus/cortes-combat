package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.warden.SculkGob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Dibuja el gob de sculk: lo centra, lo hace girar y lo deja en manos del modelo. (o_o)
 *
 * <p><b>La textura es la del zarcillo.</b> Es el mismo material -- pixeles de sculk -- asi que no
 * hay un PNG nuevo que mantener; lo que cambia es como se arman los cubos, y eso vive en
 * {@link SculkGobModel}. (o_o)</p>
 *
 * <p><b>El giro va en la pose y no en el modelo</b>: girar en {@code setupAnim} obligaria a mover
 * todos los pegotes uno por uno, y el {@code PoseStack} ya sabe rotar. La traslacion de media caja
 * es porque la entidad esta en los pies y la masa tiene que quedar centrada en su caja. (o_o)</p>
 */
public class SculkGobRenderer extends EntityRenderer<SculkGob> {

    private static final ResourceLocation TEXTURE =
            ResourceIds.rl("textures/entity/sculk_tendril.png");

    private final SculkGobModel model;

    public SculkGobRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SculkGobModel(context.bakeLayer(SculkGobModel.LAYER));
    }

    @Override
    public ResourceLocation getTextureLocation(SculkGob entity) {
        return TEXTURE;
    }

    @Override
    public void render(SculkGob entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(age * 24.0F));
        pose.mulPose(Axis.XP.rotationDegrees(age * 17.0F));
        this.model.setupAnim(entity, 0.0F, 0.0F, age, 0.0F, 0.0F);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.model.root().render(pose, vertices, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }
}
