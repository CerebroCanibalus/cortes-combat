package com.cortes.combat.client;

import com.cortes.combat.net.WardenDebugPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * El debug visual del Warden, <b>dibujado con lineas y no con particulas</b>. (o_o)
 *
 * <p><b>Por que lineas.</b> Las particulas del debug viejo eran decenas de paquetes por tick
 * (una por nodo de ruta, por entrada de la tabla, por marca de la barra) y el cliente las simulaba
 * como entidades: se veian como una nube y costaban caro. Un solo paquete cada 5 ticks
 * ({@link WardenDebugPayload}) y un solo buffer de lineas por frame da lo mismo mejor: ruta
 * continua, cajas limpias y una barra legible, sin un solo particula. (^_^)</p>
 *
 * <h2>Lo que se dibuja</h2>
 * <ul>
 *   <li><b>Ruta de pathfinding</b> en cian: polilinea por los nodos desde el siguiente, unida a la
 *       posicion del Warden;</li>
 *   <li><b>Destino de caminata</b> ({@code WALK_TARGET} del cerebro) como cubo ambar chico;</li>
 *   <li><b>Objetivo</b> en rojo: caja de su AABB y linea desde el Warden;</li>
 *   <li><b>Tabla de amenaza</b> en amarillo (y el lock en magenta si no es el objetivo);</li>
 *   <li><b>Illagers del grupo</b> en verde (los infestados no, ya no son del grupo);</li>
 *   <li><b>Barra de aggro</b> billboard sobre la cabeza: fila ambar = aggro de jugador, fila cian =
 *       aggro de mob, 0..100 cada una.</li>
 * </ul>
 *
 * <p>Gemelo de 1.20.1: misma geometria y misma pasada; solo cambian la API del vertice
 * ({@code vertex/color/normal/endVertex}) y el paquete de los eventos de Forge. (o_o)</p>
 *
 * <p>El renderer no toca red ni entidades: lee las fotos que {@link WardenDebugClient} ya
 * decodifico y las dibuja. Si no hay fotos vigentes no pide el buffer. (o_o)</p>
 */
public final class WardenDebugRenderer {

    private static final float[] PATH_COLOR = {0.20F, 0.90F, 1.00F, 0.90F};
    private static final float[] TARGET_COLOR = {1.00F, 0.25F, 0.20F, 0.90F};
    private static final float[] LINK_COLOR = {1.00F, 0.25F, 0.20F, 0.55F};
    private static final float[] THREAT_COLOR = {0.95F, 0.85F, 0.25F, 0.60F};
    private static final float[] LOCK_COLOR = {0.90F, 0.35F, 1.00F, 0.95F};
    private static final float[] ILLAGER_COLOR = {0.35F, 1.00F, 0.45F, 0.65F};
    private static final float[] WALK_COLOR = {1.00F, 0.75F, 0.20F, 0.80F};
    private static final float[] PLAYER_AGGRO_COLOR = {1.00F, 0.82F, 0.25F, 0.95F};
    private static final float[] MOB_AGGRO_COLOR = {0.25F, 0.95F, 1.00F, 0.95F};
    private static final float[] BAR_BACK_COLOR = {0.55F, 0.55F, 0.55F, 0.35F};

    private WardenDebugRenderer() {
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || event.getPoseStack() == null) {
            return;
        }
        if (WardenDebugClient.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        Camera camera = event.getCamera();
        if (camera == null) {
            return;
        }
        var snapshots = WardenDebugClient.live();
        if (snapshots.isEmpty()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 cam = camera.getPosition();
        VertexConsumer lines = minecraft.renderBuffers().bufferSource()
                .getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (WardenDebugClient.Snapshot snapshot : snapshots) {
            draw(level, lines, pose, cam, snapshot);
        }
        pose.popPose();
        minecraft.renderBuffers().bufferSource().endBatch(RenderType.lines());
    }

    /** Dibuja una foto completa: ruta, objetivo, tabla, illagers y barra. (o_o) */
    private static void draw(ClientLevel level, VertexConsumer lines, PoseStack pose, Vec3 cam,
                             WardenDebugClient.Snapshot snapshot) {
        Entity warden = level.getEntity(snapshot.wardenId());

        // **La ruta**, polilinea por los nodos y unida al Warden. (o_o)
        BlockPos[] path = snapshot.path();
        if (path.length > 0) {
            Vec3 previous = warden == null ? null
                    : new Vec3(warden.getX(), warden.getY() + 0.2D, warden.getZ());
            for (BlockPos node : path) {
                if (node == null) {
                    continue;
                }
                Vec3 here = new Vec3(node.getX() + 0.5D, node.getY() + 0.5D, node.getZ() + 0.5D);
                if (previous != null) {
                    line(lines, pose, previous, here, PATH_COLOR);
                }
                previous = here;
            }
        }

        // **El destino de caminata del cerebro**: un cubo chico en el centro del bloque. (o_o)
        if (snapshot.walkTarget() != WardenDebugPayload.NO_WALK) {
            BlockPos walk = BlockPos.of(snapshot.walkTarget());
            double cx = walk.getX() + 0.5D;
            double cy = walk.getY() + 0.5D;
            double cz = walk.getZ() + 0.5D;
            box(lines, pose, new AABB(cx - 0.25D, cy - 0.25D, cz - 0.25D,
                    cx + 0.25D, cy + 0.25D, cz + 0.25D), WALK_COLOR);
        }

        // **El objetivo**: caja roja y linea desde el Warden. (o_o)
        Entity target = snapshot.targetId() == WardenDebugPayload.NO_ENTITY ? null
                : level.getEntity(snapshot.targetId());
        if (target != null && target.isAlive()) {
            box(lines, pose, target.getBoundingBox(), TARGET_COLOR);
            if (warden != null) {
                Vec3 eye = new Vec3(warden.getX(), warden.getY() + warden.getBbHeight() * 0.8D,
                        warden.getZ());
                line(lines, pose, eye, target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                        LINK_COLOR);
            }
        }

        // **La tabla de amenaza**: cajas amarillas; el lock en magenta. (o_o)
        int threats = Math.min(snapshot.threatIds().length, snapshot.threatAmount().length);
        for (int i = 0; i < threats; i++) {
            int id = snapshot.threatIds()[i];
            if (id == snapshot.targetId()) {
                continue;
            }
            Entity entity = level.getEntity(id);
            if (entity == null || !entity.isAlive()) {
                continue;
            }
            boolean locked = id == snapshot.lockId();
            box(lines, pose, entity.getBoundingBox(), locked ? LOCK_COLOR : THREAT_COLOR);
        }

        // **Los illagers del grupo** (no infestados), en verde. (o_o)
        for (int id : snapshot.illagers()) {
            Entity illager = level.getEntity(id);
            if (illager instanceof LivingEntity living && living.isAlive()) {
                box(lines, pose, living.getBoundingBox(), ILLAGER_COLOR);
            }
        }

        // **La barra de aggro**, billboard sobre la cabeza: dos filas de 0..100. (o_o)
        if (warden != null) {
            Vec3 head = new Vec3(warden.getX(), warden.getY() + warden.getBbHeight() + 0.45D,
                    warden.getZ());
            Vec3 toHead = head.subtract(cam);
            Vec3 right = new Vec3(0.0D, 1.0D, 0.0D).cross(toHead);
            if (right.lengthSqr() < 1.0E-6) {
                right = new Vec3(1.0D, 0.0D, 0.0D);
            } else {
                right = right.normalize();
            }
            bar(lines, pose, head, right, 1.4D, 0.12D, snapshot.aggro() / 100.0F,
                    PLAYER_AGGRO_COLOR);
            bar(lines, pose, head.add(0.0D, -0.20D, 0.0D), right, 1.4D, 0.12D,
                    snapshot.mobAggro() / 100.0F, MOB_AGGRO_COLOR);
        }
    }

    /** Una barra billboard: fondo tenue y la parte llena en color. (o_o) */
    private static void bar(VertexConsumer lines, PoseStack pose, Vec3 centre, Vec3 right,
                            double width, double height, float fraction, float[] color) {
        Vec3 half = right.scale(width / 2.0D);
        Vec3 left = centre.subtract(half);
        Vec3 end = centre.add(half);
        rectangle(lines, pose, left, end, height / 2.0D, BAR_BACK_COLOR);
        float filled = Math.max(0.0F, Math.min(1.0F, fraction));
        if (filled > 0.0F) {
            Vec3 to = left.add(half.scale(2.0D * filled));
            rectangle(lines, pose, left, to, height / 2.0D, color);
        }
    }

    /** El contorno de un rectangulo billboard. (o_o) */
    private static void rectangle(VertexConsumer lines, PoseStack pose, Vec3 left, Vec3 right,
                                  double halfHeight, float[] color) {
        Vec3 l0 = left.add(0.0D, -halfHeight, 0.0D);
        Vec3 l1 = left.add(0.0D, halfHeight, 0.0D);
        Vec3 r0 = right.add(0.0D, -halfHeight, 0.0D);
        Vec3 r1 = right.add(0.0D, halfHeight, 0.0D);
        line(lines, pose, l0, l1, color);
        line(lines, pose, r0, r1, color);
        line(lines, pose, l0, r0, color);
        line(lines, pose, l1, r1, color);
    }

    /** El contorno de una caja (AABB). (o_o) */
    private static void box(VertexConsumer lines, PoseStack pose, AABB box, float[] color) {
        double minX = box.minX;
        double minY = box.minY;
        double minZ = box.minZ;
        double maxX = box.maxX;
        double maxY = box.maxY;
        double maxZ = box.maxZ;
        Vec3[] corners = {
                new Vec3(minX, minY, minZ), new Vec3(maxX, minY, minZ),
                new Vec3(maxX, minY, maxZ), new Vec3(minX, minY, maxZ),
                new Vec3(minX, maxY, minZ), new Vec3(maxX, maxY, minZ),
                new Vec3(maxX, maxY, maxZ), new Vec3(minX, maxY, maxZ)
        };
        int[][] edges = {
                {0, 1}, {1, 2}, {2, 3}, {3, 0},
                {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        for (int[] edge : edges) {
            line(lines, pose, corners[edge[0]], corners[edge[1]], color);
        }
    }

    /**
     * Un segmento con color. La linea de 1.21.1 lleva posicion, color y normal: sin la normal
     * revienta con "Missing elements in vertex: Normal" la primera vez que se dibuja. (o_o)
     */
    private static void line(VertexConsumer lines, PoseStack pose, Vec3 from, Vec3 to,
                             float[] color) {
        Vec3 delta = to.subtract(from);
        Vec3 dir = delta.lengthSqr() < 1.0E-9 ? new Vec3(0.0D, 1.0D, 0.0D) : delta.normalize();
        lines.vertex(pose.last().pose(), (float) from.x, (float) from.y, (float) from.z)
                .color(color[0], color[1], color[2], color[3])
                .normal(pose.last().normal(), (float) dir.x, (float) dir.y, (float) dir.z)
                .endVertex();
        lines.vertex(pose.last().pose(), (float) to.x, (float) to.y, (float) to.z)
                .color(color[0], color[1], color[2], color[3])
                .normal(pose.last().normal(), (float) dir.x, (float) dir.y, (float) dir.z)
                .endVertex();
    }
}
