package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.warden.SculkTendril;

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
 * Dibuja el zarcillo de sculk con su modelo propio. (o_o)
 *
 * <p><b>Un renderer de entidad, no un modelo de bloque.</b> A diferencia de la onda de filo, esto
 * es un {@code EntityModel} de verdad: tiene piezas, se anima y se dibuja con
 * {@link SculkTendrilModel#root()}. Por eso el registro son <b>dos</b> pasos y no uno -- la capa del
 * modelo en {@code RegisterLayerDefinitions} y el renderer en {@code RegisterRenderers} -- y
 * olvidarse del primero no es un cubo violeta: es un {@code IllegalStateException} al hornear. (o_o)</p>
 *
 * <p><b>La pose que se le pasa al modelo es el reloj de la entidad</b> ({@code tickCount} mas la
 * fraccion de frame): el brote y el hundimiento se calculan ahi, y el servidor no manda nada. (o_o)</p>
 */
public class SculkTendrilRenderer extends EntityRenderer<SculkTendril> {

    private static final ResourceLocation TEXTURE =
            ResourceIds.rl("textures/entity/sculk_tendril.png");

    /** Lo que se agranda el pico sobre el modelo. (o_o) */
    private static final float SIZE = 1.94F;

    private final SculkTendrilModel model;

    public SculkTendrilRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SculkTendrilModel(context.bakeLayer(SculkTendrilModel.LAYER));
    }

    @Override
    public ResourceLocation getTextureLocation(SculkTendril entity) {
        return TEXTURE;
    }

    @Override
    public void render(SculkTendril entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        // **Un 55 % mas grande, y crece desde los pies.** El origen del modelo esta en el piso, asi
        // que escalar lo hace mas alto y mas ancho sin despegarlo de la tierra. (o_o)
        pose.scale(SIZE, SIZE, SIZE);
        this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        // `root().render(...)` y no `renderToBuffer(...)`: la firma de `renderToBuffer` cambia de
        // pata a pata (color entero en 1.21.1, cuatro flotantes en 1.20.1) y este archivo es
        // compartido. El `ModelPart` tiene la misma firma en las dos. (o_o)
        this.model.root().render(pose, vertices, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }
}
