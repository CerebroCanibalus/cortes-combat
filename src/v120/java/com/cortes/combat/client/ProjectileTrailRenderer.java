package com.cortes.combat.client;

import com.cortes.combat.config.ClientConfig;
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
import java.util.Collection;

/**
 * Gemelo de 1.20.1 de {@code ProjectileTrailRenderer}: misma cinta, mismo shader, misma textura.
 *
 * <p>Solo cambian la API del vertice ({@code vertex/color/uv/endVertex}), el partial tick del
 * evento (un float aca) y la forma de cerrar el mesh ({@code getBuilder/begin/end} en vez de
 * {@code begin/build}). El resto -- el dithering, el temblor y el ancho -- es identico a proposito:
 * dos rastros que se ven distintos en dos patas son dos bugs con el mismo nombre. (o_o)</p>
 */
public final class ProjectileTrailRenderer {

    private static final ResourceLocation SHADER = ResourceIds.rl("trail");

    /** La ruta COMPLETA: `TextureManager` no arma el prefijo ni la extension. */
    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/effect/trail.png");

    private static final float WIDTH = 0.36F;
    private static final float TAPER = 0.55F;

    private static final double[] PX = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] PY = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] PZ = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] AGE = new double[ProjectileTrail.MAX_SAMPLES + 1];

    private static final double[] SIDE0 = new double[3];
    private static final double[] SIDE1 = new double[3];

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    private static ShaderInstance shader;

    private ProjectileTrailRenderer() {
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        } catch (IOException broken) {
            LOG.error("[rastro] no se pudo cargar el shader cortescombat:trail", broken);
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!ClientConfig.arrowTrail() || shader == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        Collection<ProjectileTrail.Trail> trails = ProjectileTrail.trails();
        if (trails.isEmpty()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        if (pose == null || camera == null) {
            return;
        }
        double now = (double) level.getGameTime() + event.getPartialTick();
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector().x, camera.getLeftVector().y,
                camera.getLeftVector().z);

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (ProjectileTrail.Trail trail : trails) {
            ribbon(buffer, pose, cam, left, trail, now);
        }
        pose.popPose();
        BufferBuilder.RenderedBuffer mesh = buffer.end();
        if (mesh == null) {
            return;
        }

        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("TrailTime").set((float) now);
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

    private static void ribbon(BufferBuilder out, PoseStack pose, Vec3 cam, Vec3 left,
                               ProjectileTrail.Trail trail, double now) {
        int samples = trail.size();
        if (samples < 2) {
            return;
        }
        double lifetime = Math.max(1, trail.lifetime());
        int visible = 0;
        while (visible < samples) {
            double age = (now - (double) trail.tick(visible)) / lifetime;
            if (age > 1.0D) {
                break;
            }
            visible++;
        }
        if (visible < 2) {
            return;
        }

        double frac = Math.min(1.0D, Math.max(0.0D, now - (double) trail.tick(0)));
        PX[0] = trail.x(1) + (trail.x(0) - trail.x(1)) * frac;
        PY[0] = trail.y(1) + (trail.y(0) - trail.y(1)) * frac;
        PZ[0] = trail.z(1) + (trail.z(0) - trail.z(1)) * frac;
        AGE[0] = 0.0D;
        for (int i = 0; i < visible; i++) {
            PX[i + 1] = trail.x(i);
            PY[i + 1] = trail.y(i);
            PZ[i + 1] = trail.z(i);
            AGE[i + 1] = Math.min(1.0D, (now - (double) trail.tick(i)) / lifetime);
        }
        int points = visible + 1;

        int rgb = trail.rgb();
        float red = ((rgb >> 16) & 0xFF) / 255.0F;
        float green = ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        float alphaBase = ClientConfig.arrowTrailAlpha();

        for (int k = 0; k + 1 < points; k++) {
            double dx = PX[k + 1] - PX[k];
            double dy = PY[k + 1] - PY[k];
            double dz = PZ[k + 1] - PZ[k];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-6D) {
                continue;
            }
            double nx = dx / length;
            double ny = dy / length;
            double nz = dz / length;
            side(nx, ny, nz, PX[k] - cam.x, PY[k] - cam.y, PZ[k] - cam.z, left, SIDE0);
            side(nx, ny, nz, PX[k + 1] - cam.x, PY[k + 1] - cam.y, PZ[k + 1] - cam.z, left, SIDE1);
            double half0 = halfWidth(AGE[k]);
            double half1 = halfWidth(AGE[k + 1]);
            float a0 = alphaAt(AGE[k], alphaBase);
            float a1 = alphaAt(AGE[k + 1], alphaBase);
            vertex(out, pose, PX[k] - SIDE0[0] * half0, PY[k] - SIDE0[1] * half0,
                    PZ[k] - SIDE0[2] * half0, 0.0F, (float) AGE[k], red, green, blue, a0);
            vertex(out, pose, PX[k] + SIDE0[0] * half0, PY[k] + SIDE0[1] * half0,
                    PZ[k] + SIDE0[2] * half0, 1.0F, (float) AGE[k], red, green, blue, a0);
            vertex(out, pose, PX[k + 1] + SIDE1[0] * half1, PY[k + 1] + SIDE1[1] * half1,
                    PZ[k + 1] + SIDE1[2] * half1, 1.0F, (float) AGE[k + 1],
                    red, green, blue, a1);
            vertex(out, pose, PX[k + 1] - SIDE1[0] * half1, PY[k + 1] - SIDE1[1] * half1,
                    PZ[k + 1] - SIDE1[2] * half1, 0.0F, (float) AGE[k + 1],
                    red, green, blue, a1);
        }
    }

    private static void side(double nx, double ny, double nz,
                             double vx, double vy, double vz, Vec3 fallback, double[] out) {
        double vLength = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (vLength < 1.0E-6D) {
            fallback(out, fallback);
            return;
        }
        double sx = ny * (vz / vLength) - nz * (vy / vLength);
        double sy = nz * (vx / vLength) - nx * (vz / vLength);
        double sz = nx * (vy / vLength) - ny * (vx / vLength);
        double sLength = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sLength < 1.0E-4D) {
            fallback(out, fallback);
            return;
        }
        out[0] = sx / sLength;
        out[1] = sy / sLength;
        out[2] = sz / sLength;
    }

    private static void fallback(double[] out, Vec3 vector) {
        out[0] = vector.x;
        out[1] = vector.y;
        out[2] = vector.z;
    }

    private static double halfWidth(double age) {
        return 0.5D * WIDTH * (1.0D - TAPER * age);
    }

    private static float alphaAt(double age, float base) {
        double fade = Math.max(0.0D, 1.0D - Math.min(1.0D, age));
        return base * (float) Math.pow(fade, 1.35D);
    }

    private static void vertex(BufferBuilder out, PoseStack pose,
                               double x, double y, double z, float u, float v,
                               float r, float g, float b, float a) {
        // **En 1.20.1 se llena en el orden de POSITION_TEX_COLOR: posicion, uv y color.**
        // Al reves, el color se descarta y `endVertex` lanza "Not filled all elements of the
        // vertex" cuando la cinta se dibuja. (o_o)
        out.vertex(pose.last().pose(), (float) x, (float) y, (float) z)
                .uv(u, v)
                .color(r, g, b, a)
                .endVertex();
    }
}
