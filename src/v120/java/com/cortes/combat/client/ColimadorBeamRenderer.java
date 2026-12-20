package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.IOException;
import java.util.List;

/**
 * Gemelo 1.20.1 del haz del Colimador: <b>mismo tubo rectangular que el beacon</b>, misma
 * rotacion sobre el eje y otra API de vertice. (o_o)
 */
public final class ColimadorBeamRenderer {

    private static final ResourceLocation SHADER = ResourceIds.rl("astral");

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/effect/astral_stars.png");

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    private static ShaderInstance shader;

    /** Diagnostico temporal del haz en 1.20.1: una linea al primer trazo dibujado. (o_o) */
    private static final java.util.concurrent.atomic.AtomicBoolean TRACED =
            new java.util.concurrent.atomic.AtomicBoolean();

    /** Giro del tubo sobre su propio eje, en radianes por tick. (o_o) */
    private static final double SPIN_PER_TICK = 0.07D;

    private ColimadorBeamRenderer() {
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> {
                shader = loaded;
                LOG.info("[colimador] shader astral cargado");
            });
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
        boolean traceNow = TRACED.compareAndSet(false, true);
        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        if (pose == null || camera == null) {
            return;
        }
        double now = (double) level.getGameTime() + event.getPartialTick();
        Vec3 cam = camera.getPosition();

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (ColimadorBeamClient.Beam beam : beams) {
            Vec3 from = new Vec3(beam.fx(), beam.fy(), beam.fz());
            Vec3 to = new Vec3(beam.tx(), beam.ty(), beam.tz());
            // **El haz del dueno sale del lente del arma**, no del ojo: el destino sigue siendo
            // el que mando el servidor (la mira). Solo en primera persona. (o_o)
            if (minecraft.player != null && beam.owner() == minecraft.player.getId()
                    && minecraft.options.getCameraType().isFirstPerson()) {
                org.joml.Vector3f viewLens = ColimadorLens.viewPoint();
                if (viewLens != null) {
                    org.joml.Vector3f worldLens =
                            new org.joml.Vector3f(viewLens).rotate(camera.rotation());
                    from = new Vec3(cam.x + worldLens.x, cam.y + worldLens.y,
                            cam.z + worldLens.z);
                }
            }
            if (traceNow) {
                traceNow = false;
                LOG.info("[colimador] haz: beams={} lens={} from=({},{},{}) to=({},{},{}) w={} cam=({},{},{})",
                        beams.size(), ColimadorLens.viewPoint(), from.x, from.y, from.z,
                        to.x, to.y, to.z, beam.width(), cam.x, cam.y, cam.z);
            }
            prism(buffer, pose, from, to, beam.width(), now);
        }
        pose.popPose();
        BufferBuilder.RenderedBuffer mesh = buffer.end();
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

    private static void prism(BufferBuilder out, PoseStack pose,
                              Vec3 from, Vec3 to, float width, double now) {
        Vec3 dir = to.subtract(from);
        double length = dir.length();
        if (length < 1.0E-4D) {
            return;
        }
        Vec3 d = dir.scale(1.0D / length);
        Vec3 helper = Math.abs(d.x) < 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 u = normalized(d.cross(helper));
        Vec3 v = normalized(d.cross(u));
        if (u == null || v == null) {
            return;
        }
        double angle = now * SPIN_PER_TICK;
        double ca = Math.cos(angle);
        double sa = Math.sin(angle);
        Vec3 ru = u.scale(ca).add(v.scale(sa));
        Vec3 rv = v.scale(ca).subtract(u.scale(sa));
        float half = Math.max(0.02F, width);
        Vec3[] corners = new Vec3[]{
                ru.add(rv).scale(half),
                ru.subtract(rv).scale(half),
                ru.add(rv).scale(-half),
                rv.subtract(ru).scale(half)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = corners[i];
            Vec3 b = corners[(i + 1) % 4];
            Vec3 a0 = from.add(a);
            Vec3 b0 = from.add(b);
            Vec3 b1 = to.add(b);
            Vec3 a1 = to.add(a);
            vertex(out, pose, a0, 0.0F, 0.0F);
            vertex(out, pose, b0, 1.0F, 0.0F);
            vertex(out, pose, b1, 1.0F, 1.0F);
            vertex(out, pose, a1, 0.0F, 1.0F);
        }
    }

    private static Vec3 normalized(Vec3 v) {
        double len = v.length();
        if (len < 1.0E-5D) {
            return null;
        }
        return new Vec3(v.x / len, v.y / len, v.z / len);
    }

    private static void vertex(BufferBuilder out, PoseStack pose,
                               Vec3 at, float u, float v) {
        // **El orden es el del formato, no el de la llamada.** En 1.20.1 BufferBuilder
        // descarta en silencio un elemento que no toca (`color` antes de `uv` en
        // POSITION_TEX_COLOR) y `endVertex` revienta con "Not filled all elements of the vertex".
        // Ese fue el crash al disparar el Colimador. (o_o)
        out.vertex(pose.last().pose(), (float) at.x, (float) at.y, (float) at.z)
                .uv(u, v)
                .color(1.0F, 1.0F, 1.0F, 0.92F)
                .endVertex();
    }
}
