package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;
import java.util.List;

/**
 * El haz del Colimador: un prisma de dos quads cruzados con el shader del cosmos. (o_o)
 *
 * <p><b>El shader hace el dibujo.</b> El vertex arma un tubo de dos caras y el fragment pinta el
 * cosmos negro y rojizo que se derrite; el grosor sale del paquete y crece con la rampa. Mismo
 * patron que la cinta del rastro: estado GL alrededor, un draw call, sin RenderType propio. (^_^)</p>
 */
public final class ColimadorBeamRenderer {

    /** El id del shader: {@code assets/cortescombat/shaders/core/astral.json}. (o_o) */
    private static final ResourceLocation SHADER = ResourceIds.rl("astral");

    /** La textura que el shader muestrea para el grano. (o_o) */
    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/effect/astral_core.png");

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    private static ShaderInstance shader;

    private ColimadorBeamRenderer() {
    }

    /** Carga el shader en el bus del mod; guarda el que llega por el callback. (o_o) */
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        } catch (IOException broken) {
            LOG.error("[colimador] no se pudo cargar el shader cortescombat:astral", broken);
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || shader == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        List<ColimadorBeamClient.Beam> beams = ColimadorBeamClient.active();
        if (beams.isEmpty()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        if (pose == null || camera == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = (double) level.getGameTime() + partial;
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector().x, camera.getLeftVector().y,
                camera.getLeftVector().z);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX_COLOR);
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (ColimadorBeamClient.Beam beam : beams) {
            prism(buffer, pose, cam, left, beam);
        }
        pose.popPose();
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }

        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("AstralTime").set((float) now);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** Dos quads cruzados a lo largo del trazo: un tubo barato que se lee de cualquier lado. (o_o) */
    private static void prism(BufferBuilder out, PoseStack pose, Vec3 cam, Vec3 fallbackLeft,
                              ColimadorBeamClient.Beam beam) {
        Vec3 from = new Vec3(beam.fx(), beam.fy(), beam.fz());
        Vec3 to = new Vec3(beam.tx(), beam.ty(), beam.tz());
        Vec3 dir = to.subtract(from);
        double length = dir.length();
        if (length < 1.0E-4D) {
            return;
        }
        Vec3 d = dir.scale(1.0D / length);
        Vec3 mid = from.add(to).scale(0.5D);
        Vec3 view = cam.subtract(mid);
        double[] side = new double[3];
        cross(d, view, side);
        if (!normalize(side)) {
            side[0] = fallbackLeft.x;
            side[1] = fallbackLeft.y;
            side[2] = fallbackLeft.z;
            normalize(side);
        }
        Vec3 s1 = new Vec3(side[0], side[1], side[2]);
        Vec3 s2 = normalized(crossOf(d, s1));
        if (s2 == null) {
            return;
        }
        float half = Math.max(0.02F, beam.width());
        for (Vec3 sideVec : new Vec3[]{s1, s2}) {
            Vec3 a0 = from.subtract(sideVec.scale(half));
            Vec3 a1 = from.add(sideVec.scale(half));
            Vec3 b0 = to.subtract(sideVec.scale(half));
            Vec3 b1 = to.add(sideVec.scale(half));
            vertex(out, pose, a0.x, a0.y, a0.z, 0.0F, 0.0F);
            vertex(out, pose, a1.x, a1.y, a1.z, 1.0F, 0.0F);
            vertex(out, pose, b1.x, b1.y, b1.z, 1.0F, 1.0F);
            vertex(out, pose, b0.x, b0.y, b0.z, 0.0F, 1.0F);
        }
    }

    private static void cross(Vec3 a, Vec3 b, double[] out) {
        out[0] = a.y * b.z - a.z * b.y;
        out[1] = a.z * b.x - a.x * b.z;
        out[2] = a.x * b.y - a.y * b.x;
    }

    private static Vec3 crossOf(Vec3 a, Vec3 b) {
        return new Vec3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x);
    }

    private static boolean normalize(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len < 1.0E-5D) {
            return false;
        }
        v[0] /= len;
        v[1] /= len;
        v[2] /= len;
        return true;
    }

    private static Vec3 normalized(Vec3 v) {
        double len = v.length();
        if (len < 1.0E-5D) {
            return null;
        }
        return new Vec3(v.x / len, v.y / len, v.z / len);
    }

    private static void vertex(BufferBuilder out, PoseStack pose,
                               double x, double y, double z, float u, float v) {
        out.addVertex(pose.last().pose(), (float) x, (float) y, (float) z)
                .setColor(1.0F, 1.0F, 1.0F, 0.92F)
                .setUv(u, v);
    }
}
