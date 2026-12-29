package com.cortes.combat.client;

import com.cortes.combat.furfun.HelluvaBunny;
import com.cortes.combat.platform.ResourceIds;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * La capa que le pone el sombrero de bruja al Helluva Bunny. (o_o)
 *
 * <p><b>El encuadre es el del conejo adulto, a mano</b>: {@code RabbitModel#renderToBuffer}
 * hace {@code scale(0.6)} y {@code translate(0, 1, 0)} antes de dibujar las piezas, y la capa
 * recibe el mismo {@code PoseStack}; copiar ese par de lineas deja el sombrero exactamente
 * sobre la cabeza. Las rotaciones salen de {@code xRot}/{@code yRot} que recibe la capa (los
 * mismos que usa {@code RabbitModel#setupAnim} para la cabeza). (o_o)</p>
 */
public class WitchHatLayer extends RenderLayer<HelluvaBunny, RabbitModel<HelluvaBunny>> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/witch_hat.png");

    private static final int CONE_COLOR = 0xFF7A3FB8;
    private static final int BAND_COLOR = 0xFFF2C14E;
    private static final int BUCKLE_COLOR = 0xFFFFE9A8;

    /** Escala de conejo del modelo vanilla (la misma de {@code RabbitModel}). (o_o) */
    private static final float RABBIT_SCALE = 0.6F;

    private final WitchHatModel model;

    public WitchHatLayer(RenderLayerParent<HelluvaBunny, RabbitModel<HelluvaBunny>> renderer,
                         WitchHatModel model) {
        super(renderer);
        this.model = model;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, HelluvaBunny entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        VertexConsumer vertex = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        float xRot = headPitch * Mth.DEG_TO_RAD;
        float yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.model.cone.xRot = xRot;
        this.model.cone.yRot = yRot;
        this.model.band.xRot = xRot;
        this.model.band.yRot = yRot;
        this.model.buckle.xRot = xRot;
        this.model.buckle.yRot = yRot;
        pose.pushPose();
        // El mismo marco que `RabbitModel#renderToBuffer` para el cuerpo adulto. (o_o)
        pose.scale(RABBIT_SCALE, RABBIT_SCALE, RABBIT_SCALE);
        pose.translate(0.0F, 1.0F, 0.0F);
        this.model.cone.render(pose, vertex, packedLight, overlay, CONE_COLOR);
        this.model.band.render(pose, vertex, packedLight, overlay, BAND_COLOR);
        this.model.buckle.render(pose, vertex, packedLight, overlay, BUCKLE_COLOR);
        pose.popPose();
    }
}
