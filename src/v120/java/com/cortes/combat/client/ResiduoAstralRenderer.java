package com.cortes.combat.client;

import com.cortes.combat.block.ResiduoAstralBlockEntity;
import com.cortes.combat.platform.ResourceIds;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

import java.io.IOException;

/**
 * Gemelo 1.20.1 del Residuo Astral renderizado como el portal del End: mismo shader y mismas
 * caras, con {@code vertex(pose, ...).endVertex()} en vez de {@code addVertex}. (o_o)
 */
public final class ResiduoAstralRenderer
        implements BlockEntityRenderer<ResiduoAstralBlockEntity> {

    private static final ResourceLocation SHADER = ResourceIds.rl("astral_block");

    static final ResourceLocation TEXTURE =
            ResourceIds.rl("textures/effect/astral_stars.png");

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    private static ShaderInstance shader;
    /** El mismo shader para modelos de item: formato NEW_ENTITY en vez de solo POSITION. (o_o) */
    private static ShaderInstance itemShader;
    private static RenderType renderType;

    public static ShaderInstance itemShader() {
        return itemShader;
    }

    public ResiduoAstralRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.POSITION), loaded -> {
                shader = loaded;
                renderType = RenderType.create("cortescombat_residuo_astral",
                        DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 1536, false, false,
                        RenderType.CompositeState.builder()
                                .setShaderState(
                                        new RenderStateShard.ShaderStateShard(() -> shader))
                                .setTextureState(new RenderStateShard.TextureStateShard(
                                        TEXTURE, false, false))
                                .createCompositeState(false));
            });
            // **La copia para modelos de item** (hotbar del Residuo y cristal del arma): el
            // mismo GLSL, pero con el formato NEW_ENTITY que usan los items. (o_o)
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.NEW_ENTITY), loaded -> itemShader = loaded);
        } catch (IOException broken) {
            LOG.error("[colimador] no se pudo cargar el shader cortescombat:astral_block",
                    broken);
        }
    }

    @Override
    public void render(ResiduoAstralBlockEntity blockEntity, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        if (renderType == null) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        renderCube(blockEntity, pose, bufferSource.getBuffer(renderType));
    }

    private void renderCube(ResiduoAstralBlockEntity blockEntity, Matrix4f pose,
                            VertexConsumer consumer) {
        renderFace(blockEntity, pose, consumer, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F,
                Direction.SOUTH);
        renderFace(blockEntity, pose, consumer, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                Direction.NORTH);
        renderFace(blockEntity, pose, consumer, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F,
                Direction.EAST);
        renderFace(blockEntity, pose, consumer, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F,
                Direction.WEST);
        renderFace(blockEntity, pose, consumer, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F,
                Direction.DOWN);
        renderFace(blockEntity, pose, consumer, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F,
                Direction.UP);
    }

    private void renderFace(ResiduoAstralBlockEntity blockEntity, Matrix4f pose,
                            VertexConsumer consumer, float x0, float x1, float y0, float y1,
                            float z0, float z1, float z2, float z3, Direction direction) {
        if (!blockEntity.shouldRenderFace(direction)) {
            return;
        }
        consumer.vertex(pose, x0, y0, z0).endVertex();
        consumer.vertex(pose, x1, y0, z1).endVertex();
        consumer.vertex(pose, x1, y1, z2).endVertex();
        consumer.vertex(pose, x0, y1, z3).endVertex();
    }
}
