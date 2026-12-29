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
 * <p>Es la pieza compartida por los furros y el vendedor IA: los tres son "simplemente PNGs". (^o^)</p>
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

    /** El color multiplicado del quad; blanco por defecto. (o_o) */
    protected int tintOf(T entity) {
        return 0xFFFFFF;
    }

    /** Escala de hinchazon: 1 = normal. Antonieta la agranda mientras se enciende. (o_o) */
    protected float inflate(T entity, float partialTick) {
        return 1.0F;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float t = entity.tickCount + partialTick;
        // Un saltito de besucon para que el PNG no se sienta muerto. (o_o)
        float hop = Math.abs((float) Math.sin(t * 0.2F)) * bob;
        float swell = this.inflate(entity, partialTick);
        pose.translate(0.0F, 0.05F + hop, 0.0F);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        // Y negativa: el quad se dibuja de y = -1 a 0 y queda parado sobre el piso. (o_o)
        pose.scale(width * swell, -height * swell, 1.0F);
        int tint = this.tintOf(entity);
        int red = (tint >> 16) & 0xFF;
        int green = (tint >> 8) & 0xFF;
        int blue = tint & 0xFF;
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose last = pose.last();
        vertex(vertices, last, -0.5F, -1.0F, 0.0F, 0.0F, red, green, blue, packedLight);
        vertex(vertices, last, 0.5F, -1.0F, 1.0F, 0.0F, red, green, blue, packedLight);
        vertex(vertices, last, 0.5F, 0.0F, 1.0F, 1.0F, red, green, blue, packedLight);
        vertex(vertices, last, -0.5F, 0.0F, 0.0F, 1.0F, red, green, blue, packedLight);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose,
                               float x, float y, float u, float v,
                               int red, int green, int blue, int light) {
        vertices.addVertex(pose, x, y, 0.0F)
                .setColor(red, green, blue, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
