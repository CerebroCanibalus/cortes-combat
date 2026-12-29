package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorNpc;
import com.cortes.combat.platform.ResourceIds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * Dibuja al vendedor robot: el modelo de cuatro patas y camara de vidrio, y adentro el logo de
 * QwenAI flotando y girando. (o_o)
 *
 * <p><b>El logo va antes que el modelo</b>: el vidrio es traslucido pero escribe profundidad, asi
 * que dibujado despues taparia el logo del otro lado. Primero se pinta el logo con su textura y su
 * brillo, y encima el modelo con el vidrio semitransparente. (^o^)</p>
 */
public class VendorRenderer extends LivingEntityRenderer<VendorNpc, VendorModel> {

    public static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/vendor_robot.png");
    public static final ResourceLocation LOGO_TEXTURE = ResourceIds.rl("textures/entity/vendor_logo.png");

    /** Mitad del lado del quad del logo, en bloques (el logo mide ~0,4 bloques). (o_o) */
    private static final float LOGO_HALF = 0.20F;

    public VendorRenderer(EntityRendererProvider.Context context) {
        super(context, new VendorModel(context.bakeLayer(VendorModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(VendorNpc entity) {
        return TEXTURE;
    }

    @Override
    public void render(VendorNpc entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float bob = this.getBob(entity, partialTick);
        float scale = entity.getScale();
        pose.scale(scale, scale, scale);
        this.setupRotations(entity, pose, bob, bodyYaw, partialTick, scale);
        pose.scale(-1.0F, -1.0F, 1.0F);
        this.scale(entity, pose, partialTick);
        pose.translate(0.0F, -1.501F, 0.0F);

        float walkSpeed = 0.0F;
        float walkPos = 0.0F;
        if (entity.isAlive()) {
            walkSpeed = entity.walkAnimation.speed(partialTick);
            walkPos = entity.walkAnimation.position(partialTick);
            if (walkSpeed > 1.0F) {
                walkSpeed = 1.0F;
            }
        }
        this.model.prepareMobModel(entity, walkPos, walkSpeed, partialTick);
        this.model.setupAnim(entity, walkPos, walkSpeed, bob, netHeadYaw, headPitch);

        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        // 1) El logo flotante, detras del vidrio. (o_o)
        this.renderLogo(pose, buffers, packedLight, bob);
        // 2) El robot entero con su vidrio traslucido. (o_o)
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        this.model.renderToBuffer(pose, vertices, packedLight, overlay, 0xFFFFFFFF);
        pose.popPose();
    }

    private void renderLogo(PoseStack pose, MultiBufferSource buffers, int packedLight, float age) {
        pose.pushPose();
        pose.translate(0.0F, this.model.body.y / 16.0F, 0.0F);
        pose.translate(0.0F, this.model.head.y / 16.0F, 0.0F);
        pose.mulPose(new Quaternionf().rotationZYX(this.model.head.zRot, this.model.head.yRot,
                this.model.head.xRot));
        pose.translate(0.0F, VendorModel.CHAMBER_CENTER_Y / 16.0F, 0.0F);
        // Flota y gira despacio dentro de la camara. (o_o)
        pose.translate(0.0F, Mth.sin(age * 0.09F) * 0.02F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(age * 1.6F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(age * 0.055F) * 10.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.04F) * 6.0F));
        VertexConsumer vertices = buffers.getBuffer(
                RenderType.entityTranslucentEmissive(LOGO_TEXTURE));
        PoseStack.Pose last = pose.last();
        int light = LightTexture.FULL_BRIGHT;
        float h = LOGO_HALF;
        // Cara de adelante. (o_o)
        logoVertex(vertices, last, -h, -h, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, light);
        logoVertex(vertices, last, h, -h, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, light);
        logoVertex(vertices, last, h, h, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, light);
        logoVertex(vertices, last, -h, h, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, light);
        // Cara de atras, espejada. (o_o)
        logoVertex(vertices, last, h, -h, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F, light);
        logoVertex(vertices, last, -h, -h, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F, light);
        logoVertex(vertices, last, -h, h, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F, light);
        logoVertex(vertices, last, h, h, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, light);
        pose.popPose();
    }

    private static void logoVertex(VertexConsumer vertices, PoseStack.Pose pose,
                                   float x, float y, float z, float u, float v,
                                   float nx, float ny, float nz, int light) {
        vertices.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
