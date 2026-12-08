package com.cortes.combat.client;

import com.cortes.combat.config.ClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * La linea del preview a distancia, en <b>una sola pasada de lineas</b>.
 *
 * <p><b>Lineas y no particulas, y el pedido fue explicito:</b> "una linea fina pixelart". Una
 * particula con textura es un quad que se escala y se ablanda; {@code RenderType.lines()} dibuja
 * segmentos de un pixel, sin luz y sin textura, que es exactamente el lenguaje que se pidio. Y de
 * paso resuelve lo que las particulas nunca resolvieron: la linea es continua, no una nube de
 * puntos con huecos. (^_^)</p>
 *
 * <h2>Por que arranca en el arco</h2>
 *
 * <p>Un tiro dibujado desde el ojo se proyecta sobre la mira: en primera persona es una recta que
 * sale del centro de la pantalla y no se puede leer hasta que ya cayo. El renderer arranca la
 * linea en el <b>ancla del item en la mainhand</b> (la traslacion del brazo de
 * {@code ItemInHandRenderer}: {@code 0.56} al costado, {@code -0.52} abajo, {@code 0.72}
 * adelante, espejada si la main es la izquierda) y <b>corrige la curva para que termine en el
 * impacto real</b>: los vertices del medio se corren de forma lineal, asi que la forma de la caida
 * se conserva y el punto final es el mismo que el de la flecha. (o_O)</p>
 *
 * <p><b>Un solo buffer y un solo draw call.</b> Todas las lineas -- la propia, las de otros
 * jugadores y los anillos fantasma -- van al mismo {@code VertexConsumer} y se cierran con un
 * {@code endBatch}. Sin texturas, sin estado por frame, y el trabajo de simulacion vive en
 * {@link ProjectilePreview}, que corre cada dos ticks. (⌒‿⌒)</p>
 */
/*
 * Gemelo de 1.20.1: misma geometria, misma pasada, y solo cambian la API del vertice
 * ({@code vertex/color/normal/endVertex}) y el partial tick del evento (un float aca, un
 * {@code DeltaTracker} en 1.21.1). (mu)
 */
public final class ProjectilePreviewRenderer {

    /** Ancla del item en primera persona, en espacio de camara. Ver el javadoc de la clase. */
    private static final double BOW_FORWARD = 0.62D;
    private static final double BOW_SIDE = 0.34D;
    private static final double BOW_DOWN = 0.28D;

    /** Segmentos del anillo de impacto. Doce se leen redondos y no pesan. */
    private static final int RING_SEGMENTS = 12;

    /**
     * Cuanto se aclara el anaranjado del arcabuz en el pico del latido, como fraccion hacia blanco.
     *
     * <p><b>El parpadeo es de color y no de alpha</b>, que es el pedido del playtest: un cuadrado
     * que se apaga se lee como un widget roto, y uno que cambia de tono se lee como una marca viva
     * sin dejar de estar ahi. (o_o)</p>
     */
    private static final float PULSE_LIGHTEN = 0.45F;

    /** El color del vertice que se esta escribiendo, reutilizado: cero arrays por frame. */
    private static final float[] COLOR = new float[3];

    private ProjectilePreviewRenderer() {
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || event.getPoseStack() == null) {
            return;
        }
        if (!ClientConfig.projectilePreview()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Camera camera = event.getCamera();
        if (camera == null) {
            return;
        }

        // **La geometria, con la direccion de ESTE frame.** La version cada dos ticks se veia a
        // saltos mientras la camara seguia; ver `ProjectilePreview#rebuild`. (o_O)
        ProjectilePreview.rebuild(minecraft,
                event.getPartialTick());

        // Sin nada que dibujar no se toca el buffer: un `endBatch` vacio por frame es barato,
        // pero pedir el buffer no lo es tanto y el caso normal es "no estas tensando". (o_o)
        if (!ProjectilePreview.ownVisible() && ProjectilePreview.others().isEmpty()
                && ProjectilePreview.ghosts().isEmpty()
                && ProjectilePreview.targets().isEmpty()) {
            return;
        }

        VertexConsumer lines = minecraft.renderBuffers().bufferSource()
                .getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.getPosition().x, -camera.getPosition().y,
                -camera.getPosition().z);

        // **La linea y el anillo existen si hay vertices.** El arcabuz no dibuja ninguno de los
        // dos (no dispara un proyectil), asi que su `ownVisible` puede ser cierto con cero
        // vertices y el anillo saldria en el ultimo impacto recordado. (o_o)
        // **Una linea por mano.** Con una ballesta en cada una, el par se dibuja como dos lineas
        // con su propio color y su propio fade: la de la main anclada a la derecha y la de la
        // offhand a la izquierda. Sin bucle habia una sola y la otra mano no existia. (^_^)
        for (ProjectilePreview.Own own : ProjectilePreview.own()) {
            if (ClientConfig.projectilePreviewDots()) {
                ownLine(lines, pose, camera, player, own);
            }
            if (ClientConfig.projectilePreviewDisc()) {
                ownRing(lines, pose, camera, own);
            }
        }
        if (ClientConfig.projectilePreviewDisc()) {
            targets(lines, pose, camera);
        }
        if (ClientConfig.projectilePreviewDots()) {
            others(lines, pose);
        }
        if (ClientConfig.projectilePreviewDisc()) {
            ghosts(lines, pose, camera);
        }

        pose.popPose();
        minecraft.renderBuffers().bufferSource().endBatch(RenderType.lines());
    }

    /**
     * La linea propia: del arco al impacto, con la forma real de la caida y el degradado del
     * arranque.
     *
     * <p><b>Dos correcciones en el mismo vertice, y son cosas distintas.</b> El primer vertice se
     * mueve al ancla del arco y el ultimo se queda en el impacto; los del medio reciben una
     * fraccion de esa traslacion, proporcional a lo que falta del recorrido. Encima, el color y
     * el alpha de cada vertice salen de {@link PreviewGradient}: cero en el origen y plenos al
     * 35 % del largo. Lo primero mueve DONDE esta la linea; lo segundo, cuanto se ve. (o_o)</p>
     */
    private static void ownLine(VertexConsumer lines, PoseStack pose, Camera camera,
                                LocalPlayer player, ProjectilePreview.Own own) {
        double[] path = own.path();
        int count = own.count();
        if (count < 2) {
            return;
        }
        Vec3 origin = bowOrigin(camera, player, own.offhand());
        double offX = origin.x - path[0];
        double offY = origin.y - path[1];
        double offZ = origin.z - path[2];

        int base = own.color();
        // **El tono cercano se calcula una vez por frame**, no por vertice: es una conversion a
        // HSB y volver, y hacerla doscientas veces por frame seria regalar CPU. (o_o)
        int near = PreviewGradient.nearColor(base);
        int last = (count - 1) * 3;
        double lengthX = path[last] - path[0];
        double lengthY = path[last + 1] - path[1];
        double lengthZ = path[last + 2] - path[2];
        double nearFraction = PreviewGradient.nearFraction(
                Math.sqrt(lengthX * lengthX + lengthY * lengthY + lengthZ * lengthZ));
        float alpha = own.alpha();
        double lastX = 0.0D;
        double lastY = 0.0D;
        double lastZ = 0.0D;
        float lastR = 0.0F;
        float lastG = 0.0F;
        float lastB = 0.0F;
        float lastA = 0.0F;
        for (int i = 0; i < count; i++) {
            double t = (double) i / (double) (count - 1);
            double fade = 1.0D - t;
            double x = path[i * 3] + offX * fade;
            double y = path[i * 3 + 1] + offY * fade;
            double z = path[i * 3 + 2] + offZ * fade;
            PreviewGradient.writeColor(base, near, t, nearFraction, COLOR);
            float a = alpha * PreviewGradient.alpha(t, nearFraction);
            if (i > 0) {
                line(lines, pose, lastX, lastY, lastZ, x, y, z,
                        lastR, lastG, lastB, lastA, COLOR[0], COLOR[1], COLOR[2], a);
            }
            lastX = x;
            lastY = y;
            lastZ = z;
            lastR = COLOR[0];
            lastG = COLOR[1];
            lastB = COLOR[2];
            lastA = a;
        }
    }

    /**
     * El anillo del final: el impacto, o el alcance maximo cuando la linea no encontro bloque.
     *
     * <p><b>Siempre hay un anillo.</b> El pedido del dueno fue "cuando tiro lejos se corta y no me
     * marca si puedo dar": la linea termina en el alcance simulado, y el anillo en ese punto dice
     * hasta donde llega. Un tiro sin marca final es una linea que se apaga sin decir nada.
     * (^_^)</p>
     */
    private static void ownRing(VertexConsumer lines, PoseStack pose, Camera camera,
                                ProjectilePreview.Own own) {
        double[] marker = own.marker();
        float[] rgb = rgb(own.color());
        ring(lines, pose, camera, marker[0], marker[1], marker[2],
                own.radius(), rgb[0], rgb[1], rgb[2], own.alpha());
    }

    /** La linea gris de cada otro jugador: direccion, no trayectoria. */
    private static void others(VertexConsumer lines, PoseStack pose) {
        float[] rgb = rgb(ProjectilePreview.othersColor());
        float alpha = ProjectilePreview.othersAlpha();
        for (double[] segment : ProjectilePreview.others()) {
            line(lines, pose, segment[0], segment[1], segment[2],
                    segment[3], segment[4], segment[5], rgb[0], rgb[1], rgb[2], alpha);
        }
    }

    /**
     * Los marcos del arcabuz: <b>uno por cuerpo que el disparo alcanza</b>, del tamano del cuerpo.
     *
     * <p>El arcabuz pega a todo lo que entra en su cono, asi que no hay una linea que dibujar: el
     * disparo no viaja. Lo que se dibuja es el conjunto de blancos, cada uno enmarcado segun su
     * ancho -- ver {@link TargetSquare} -- para que el marco rodee al cuerpo en vez de taparlo.
     * (o_O)</p>
     */
    private static void targets(VertexConsumer lines, PoseStack pose, Camera camera) {
        java.util.List<double[]> targets = ProjectilePreview.targets();
        if (targets.isEmpty()) {
            return;
        }
        float[] rgb = rgb(ProjectilePreview.ownColor());
        // **El latido es de COLOR, no de transparencia.** El alpha queda fijo en el de la config por
        // el fade, y lo que sube y baja es el tono: del anaranjado pleno a uno mas claro. La fase
        // sale del reloj del mundo y no del frame, asi que todos laten juntos. (o_o)
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        float blink = level == null ? 1.0F : 0.5F + 0.5F * (float) Math.sin(
                (double) (level.getGameTime() % 20L) / 20.0D * Math.PI * 2.0D);
        float alpha = ClientConfig.arcabuzPreviewAlpha() * ProjectilePreview.ownFade();
        float lighten = PULSE_LIGHTEN * blink;
        float red = rgb[0] + (1.0F - rgb[0]) * lighten;
        float green = rgb[1] + (1.0F - rgb[1]) * lighten;
        float blue = rgb[2] + (1.0F - rgb[2]) * lighten;
        Vec3 left = vec(camera.getLeftVector());
        Vec3 up = vec(camera.getUpVector());
        for (double[] target : targets) {
            // **El cuarto numero es la media diagonal del marco**, medida del ancho del cuerpo al
            // escanear. Un slime de cuatro bloques pide un marco de cuatro y medio. (o_o)
            square(lines, pose, left, up, target[0], target[1], target[2], target[3],
                    red, green, blue, alpha);
        }
    }

    /**
     * El cuadrado del arcabuz: cuatro segmentos en el plano de la camara.
     *
     * <p><b>Cuadrado y no aro.</b> El aro se confundia con el anillo fantasma de un tiro ajeno y
     * con el disco del impacto final; el cuadrado no lo usa nadie mas en este HUD. `left` y `up`
     * se calculan una vez para los diez cuerpos, asi que esto no reserva nada. (o_o)</p>
     */
    private static void square(VertexConsumer lines, PoseStack pose, Vec3 left, Vec3 up,
                               double x, double y, double z, double half,
                               float r, float g, float b, float a) {
        double lx = left.x * half;
        double ly = left.y * half;
        double lz = left.z * half;
        double ux = up.x * half;
        double uy = up.y * half;
        double uz = up.z * half;
        double ax = x - lx - ux;
        double ay = y - ly - uy;
        double az = z - lz - uz;
        double bx = x + lx - ux;
        double by = y + ly - uy;
        double bz = z + lz - uz;
        double cx = x + lx + ux;
        double cy = y + ly + uy;
        double cz = z + lz + uz;
        double dx = x - lx + ux;
        double dy = y - ly + uy;
        double dz = z - lz + uz;
        line(lines, pose, ax, ay, az, bx, by, bz, r, g, b, a);
        line(lines, pose, bx, by, bz, cx, cy, cz, r, g, b, a);
        line(lines, pose, cx, cy, cz, dx, dy, dz, r, g, b, a);
        line(lines, pose, dx, dy, dz, ax, ay, az, r, g, b, a);
    }

    /** Los anillos fantasma de los tiros ajenos que ya se clavaron. */
    private static void ghosts(VertexConsumer lines, PoseStack pose, Camera camera) {
        float[] rgb = rgb(ProjectilePreview.othersColor());
        float alpha = ProjectilePreview.othersAlpha();
        for (double[] ghost : ProjectilePreview.ghosts()) {
            ring(lines, pose, camera, ghost[0], ghost[1], ghost[2],
                    ProjectilePreview.GHOST_RADIUS, rgb[0], rgb[1], rgb[2], alpha);
        }
    }

    /**
     * El ancla visual del arco: el ojo, corrido al costado, abajo y adelante.
     *
     * <p><b>Los tres numeros son el ancla del item de vanila</b> ({@code 0.56} / {@code -0.52} /
     * {@code 0.72}) traida un poco hacia el centro, porque el modelo del arco se dibuja por encima
     * y a la izquierda de la mano. En tercera persona no hay arco en pantalla: se usa el ojo, que
     * es el origen real del proyectil. (⌒‿⌒)</p>
     */
    private static Vec3 bowOrigin(Camera camera, LocalPlayer player, boolean offhand) {
        if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return player.getEyePosition();
        }
        Vec3 look = vec(camera.getLookVector());
        Vec3 left = vec(camera.getLeftVector());
        Vec3 up = vec(camera.getUpVector());
        double side = player.getMainArm() == HumanoidArm.RIGHT ? -1.0D : 1.0D;
        // **La ballesta de la offhand se ancla del lado izquierdo.** El ancla del arco
        // ya se espeja con la mano principal; la offhand es el otro lado, y el pedido fue
        // que su visualizador se viera orientado hacia la izquierda. (o_o)
        if (offhand) {
            side = -side;
        }
        return camera.getPosition()
                .add(look.scale(BOW_FORWARD))
                .add(left.scale(side * BOW_SIDE))
                .add(up.scale(-BOW_DOWN));
    }

    /** Un anillo en el plano de la camara: es una marca, no un volumen. */
    private static void ring(VertexConsumer lines, PoseStack pose, Camera camera,
                             double x, double y, double z, double radius,
                             float r, float g, float b, float a) {
        Vec3 left = vec(camera.getLeftVector());
        Vec3 up = vec(camera.getUpVector());
        Vec3 centre = new Vec3(x, y, z);
        Vec3 previous = null;
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            double angle = (Math.PI * 2.0D) * i / RING_SEGMENTS;
            Vec3 point = centre
                    .add(left.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius));
            if (previous != null) {
                line(lines, pose, previous.x, previous.y, previous.z,
                        point.x, point.y, point.z, r, g, b, a);
            }
            previous = point;
        }
    }

    /**
     * Un segmento de la linea.
     *
     * <p>El formato de lineas pide <b>posicion, color y normal</b>; la normal no se ve pero falta
     * y el juego tira "Missing elements in vertex: Normal" la primera vez que dibuja. Se calcula
     * del propio segmento, y un segmento de largo cero usa la vertical para no producir NaN.
     * (o_o)</p>
     */
    private static void line(VertexConsumer lines, PoseStack pose,
                             double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ,
                             float r, float g, float b, float a) {
        line(lines, pose, fromX, fromY, fromZ, toX, toY, toZ,
                r, g, b, a, r, g, b, a);
    }

    /**
     * Un segmento con <b>color por punta</b>, que es lo que hace el degradado del arranque.
     *
     * <p>Las lineas de Minecraft interpolan el color entre los dos vertices, asi que un polilineo
     * con el color de cada punta escrito sale con el degradado sin ninguna pasada extra: es el
     * mismo draw call. (^_^)</p>
     */
    private static void line(VertexConsumer lines, PoseStack pose,
                             double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ,
                             float fromR, float fromG, float fromB, float fromA,
                             float toR, float toG, float toB, float toA) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-9D) {
            return;
        }
        float nx = (float) (dx / length);
        float ny = (float) (dy / length);
        float nz = (float) (dz / length);
        lines.vertex(pose.last().pose(), (float) fromX, (float) fromY, (float) fromZ)
                .color(fromR, fromG, fromB, fromA)
                .normal(pose.last().normal(), nx, ny, nz)
                .endVertex();
        lines.vertex(pose.last().pose(), (float) toX, (float) toY, (float) toZ)
                .color(toR, toG, toB, toA)
                .normal(pose.last().normal(), nx, ny, nz)
                .endVertex();
    }

    private static Vec3 vec(org.joml.Vector3f vector) {
        return new Vec3(vector.x, vector.y, vector.z);
    }

    private static float[] rgb(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F};
    }
}
