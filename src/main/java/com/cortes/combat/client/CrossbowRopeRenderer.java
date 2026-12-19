package com.cortes.combat.client;

import com.cortes.combat.ranged.CrossbowArrowSync;
import com.cortes.combat.ranged.CrossbowModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

/**
 * La cuerda del Arpon: <b>una cinta tipo leash del arma al perno</b>.
 *
 * <p>Se dibuja con {@code RenderType.leash()} (el mismo material que la cuerda de una mascota) en
 * 24 segmentos con la caida de la catenaria de vanilla, uniendo la mano del tirador con la
 * posicion del perno (volando o clavado). Solo lee el modulo sincronizado en el perno. (o_o)</p>
 */
public final class CrossbowRopeRenderer {

    private static final int SEGMENTS = 24;

    private CrossbowRopeRenderer() {
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || event.getPoseStack() == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        Camera camera = event.getCamera();
        if (camera == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = camera.getPosition();
        AABB box = new AABB(camPos.x - 64.0D, camPos.y - 64.0D, camPos.z - 64.0D,
                camPos.x + 64.0D, camPos.y + 64.0D, camPos.z + 64.0D);
        List<AbstractArrow> arrows = minecraft.level.getEntitiesOfClass(AbstractArrow.class, box,
                a -> a.isAlive() && isHarpoon(a));
        if (arrows.isEmpty()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);
        VertexConsumer buffer = minecraft.renderBuffers().bufferSource()
                .getBuffer(RenderType.leash());
        for (AbstractArrow arrow : arrows) {
            if (!(arrow instanceof CrossbowArrowSync sync)) {
                continue;
            }
            Entity owner = minecraft.level.getEntity(sync.ccOwner());
            if (owner == null || !owner.isAlive()) {
                continue;
            }
            Vec3 end = arrow.getPosition(partial);
            Vec3 start = owner.getRopeHoldPosition(partial);
            if (start.distanceToSqr(end) > 64.0D * 64.0D) {
                continue;
            }
            drawRope(buffer, pose, minecraft.level, end, start);
        }
        pose.popPose();
        minecraft.renderBuffers().bufferSource().endBatch(RenderType.leash());
    }

    private static boolean isHarpoon(AbstractArrow arrow) {
        if (!(arrow instanceof CrossbowArrowSync sync)) {
            return false;
        }
        int id = sync.ccModule();
        CrossbowModule[] values = CrossbowModule.values();
        return id > 0 && id < values.length && values[id] == CrossbowModule.ARPON && sync.ccRope();
    }

    private static void drawRope(VertexConsumer buffer, PoseStack pose,
                                 net.minecraft.world.level.Level level, Vec3 end, Vec3 start) {
        Vec3 delta = start.subtract(end);
        float dx = (float) delta.x;
        float dy = (float) delta.y;
        float dz = (float) delta.z;
        float horizontal = Mth.invSqrt(dx * dx + dz * dz) * 0.018F;
        float perpX = dz * horizontal;
        float perpZ = dx * horizontal;
        for (int pass = 0; pass < 2; pass++) {
            boolean reverse = pass == 1;
            for (int step = 0; step <= SEGMENTS; step++) {
                int index = reverse ? SEGMENTS - step : step;
                float f = (float) index / (float) SEGMENTS;
                float sag = dy > 0.0F ? dy * f * f : dy - dy * (1.0F - f) * (1.0F - f);
                double x = end.x + dx * f;
                double y = end.y + sag;
                double z = end.z + dz * f;
                float shade = index % 2 == (reverse ? 1 : 0) ? 0.7F : 1.0F;
                float r = 0.5F * shade;
                float g = 0.4F * shade;
                float b = 0.3F * shade;
                BlockPos pos = BlockPos.containing(x, y, z);
                int light = LightTexture.pack(level.getBrightness(LightLayer.BLOCK, pos),
                        level.getBrightness(LightLayer.SKY, pos));
                float yOffset = reverse ? 0.0125F : 0.025F;
                buffer.addVertex(pose.last().pose(), (float) (x - perpX),
                        (float) (y + 0.0125D), (float) (z + perpZ))
                        .setColor(r, g, b, 1.0F).setLight(light);
                buffer.addVertex(pose.last().pose(), (float) (x + perpX),
                        (float) (y + yOffset - 0.0125D), (float) (z - perpZ))
                        .setColor(r, g, b, 1.0F).setLight(light);
            }
        }
    }
}
