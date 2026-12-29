package com.cortes.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Un renderer de billboard: el sprite PNG mira a la camara siempre, con un vaiven suave. (o_o)
 *
 * <p>Es la pieza compartida por furros, Bungith y el vendedor IA: los tres son "simplemente PNGs". (^o^)</p>
 */
public abstract class BillboardRenderer<T extends Entity> extends EntityRenderer<T> {

    private final ResourceLocation texture;
    private final float width;
    private final float height;
    private final float bob;

    protected BillboardRenderer(EntityRendererProvider.Context context, ResourceLocation texture,
                                float width, float height, float bob) {
        super(context);
        this.texture = texture;
        this.width = width;
        this.height = height;
        this.bob = bob;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float t = entity.tickCount + partialTick;
        // Un saltito de besucon para que el PNG no se sienta muerto. (o_o)
        float hop = Math.abs((float) Math.sin(t * 0.2F)) * bob;
        pose.translate(0.0F, 0.05F + hop, 0.0F);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        // Y negativa: el quad se dibuja de y = -1 a 0 y queda parado sobre el piso. (o_o)
        pose.scale(width, -height, 1.0F);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose last = pose.last();
        vertex(vertices, last, -0.5F, -1.0F, 0.0F, 0.0F, packedLight);
        vertex(vertices, last, 0.5F, -1.0F, 1.0F, 0.0F, packedLight);
        vertex(vertices, last, 0.5F, 0.0F, 1.0F, 1.0F, packedLight);
        vertex(vertices, last, -0.5F, 0.0F, 0.0F, 1.0F, packedLight);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose,
                               float x, float y, float u, float v, int light) {
        vertices.addVertex(pose, x, y, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
