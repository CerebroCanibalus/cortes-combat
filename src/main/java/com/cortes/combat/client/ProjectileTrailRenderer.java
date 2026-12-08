package com.cortes.combat.client;

import com.cortes.combat.config.ClientConfig;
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
import java.util.Collection;

/**
 * El rastro de los proyectiles, <b>como una cinta con shader propio</b>.
 *
 * <h2>Por que una cinta y no particulas</h2>
 *
 * <p>Una particula es un quad suelto: su forma, su disolucion y su temblor se deciden al nacer y no
 * pueden cambiar despues. El arte de referencia -- una estela que se deshace en un damero y que
 * fluctua como si el aire le pasara por encima -- necesita <b>una superficie continua</b>: la
 * geometria es la linea de posiciones de {@link ProjectileTrail} y el resto lo hacen el vertex
 * shader (el temblor de la cola) y el fragment shader (el dithering ordenado del final). Un solo
 * draw call por frame para todos los proyectiles. (o_o)</p>
 *
 * <h2>El dibujo inmediato, y por que no un RenderType</h2>
 *
 * <p>Se arma el mesh y se dibuja con {@code BufferUploader}, que es exactamente el camino que usa
 * el juego para un buffer de lineas: el shader recibe {@code ModelViewMat}, {@code ProjMat} y
 * {@code GameTime} de {@code setDefaultUniforms}, y el estado GL (blend, cull, depth) se pone y se
 * restaura alrededor. Evita un {@code RenderType} propio, que en la pata 1.20.1 es de paquete y
 * necesitaria un access transformer para una sola cinta. (⌒‿⌒)</p>
 *
 * <h2>La textura</h2>
 *
 * <p>Es un humo suave con ruido, en {@code textures/effect/trail.png}. El color lo pone el vertice
 * -- blanco del jugador, carmesi enemigo, amarillo espectral, color de la pocion -- y el shader
 * solo la recorta. El dueno puede redibujarla sin tocar una linea de codigo. (^_^)</p>
 */
public final class ProjectileTrailRenderer {

    /** El id del shader: {@code assets/cortescombat/shaders/core/trail.json}. */
    private static final ResourceLocation SHADER = ResourceIds.rl("trail");

    /**
     * El humo: {@code assets/cortescombat/textures/effect/trail.png}.
     *
     * <p><b>La ruta COMPLETA, con {@code textures/} y {@code .png}.</b> `TextureManager` no arma la
     * ruta: la recibe entera. Con `cortescombat:effect/trail` pedia un recurso que no existe y la
     * cinta salia con la textura de error -- el morado con negro del primer playtest. (o_o)</p>
     */
    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/effect/trail.png");

    /** Ancho de la cinta en la cabeza, en bloques. La cola se afina sola. */
    private static final float WIDTH = 0.36F;

    /** Cuanto mas angosta es la cola, como fraccion del ancho de la cabeza. */
    private static final float TAPER = 0.55F;

    /** Los puntos del frame, reutilizados: cabeza interpolada mas una por muestra. */
    private static final double[] PX = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] PY = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] PZ = new double[ProjectileTrail.MAX_SAMPLES + 1];
    private static final double[] AGE = new double[ProjectileTrail.MAX_SAMPLES + 1];

    /** El lado de cada punta, reutilizado: esto corre por frame y un array por tramo es basura. */
    private static final double[] SIDE0 = new double[3];
    private static final double[] SIDE1 = new double[3];

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    private static ShaderInstance shader;

    private ProjectileTrailRenderer() {
    }

    /**
     * El shader, en el bus del mod y no en el del juego.
     *
     * <p><b>Y se guarda el que llega por el callback, no el que se crea.</b> El evento se repite en
     * cada resource reload y el que vale es el ultimo cargado; guardar el de la construccion deja
     * un programa viejo dibujando despues de un F3+T. (o_o)</p>
     */
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SHADER,
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        } catch (IOException broken) {
            // **Sin shader no hay cinta, y hay que poder leerlo.** Un catch vacio dejaria un
            // rastro que no se dibuja y un log sin la causa. El juego sigue. (o_o)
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
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = (double) level.getGameTime() + partial;
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector().x, camera.getLeftVector().y,
                camera.getLeftVector().z);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX_COLOR);
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (ProjectileTrail.Trail trail : trails) {
            ribbon(buffer, pose, cam, left, trail, now);
        }
        pose.popPose();
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }

        // **El estado se pone y se restaura alrededor.** Se dibuja sin escribir profundidad (una
        // cinta translucida no tiene que tapar lo que viene detras) y sin cull (la cinta se ve de
        // los dos lados). (o_o)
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

    /**
     * La cinta de un proyectil: <b>cabeza interpolada, muestras y quiebres de edad</b>.
     *
     * <p>Los vertices se calculan en coordenadas de mundo (el {@code PoseStack} ya tiene la camara
     * restada) y el lado de cada punto es perpendicular a la direccion del tramo y a la vista, asi
     * que la cinta siempre mira a la camara. La edad de cada punta viaja como {@code UV0.y}: el
     * fragment shader la usa para el dithering del final. (o_o)</p>
     */
    private static void ribbon(BufferBuilder out, PoseStack pose, Vec3 cam, Vec3 left,
                               ProjectileTrail.Trail trail, double now) {
        int samples = trail.size();
        if (samples < 2) {
            return;
        }
        double lifetime = Math.max(1, trail.lifetime());
        // Cuantas muestras siguen vivas: la cola se corta donde la edad llega a uno.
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

        // **La cabeza es la posicion interpolada del proyectil en ESTE frame.** La ultima muestra
        // es la del tick anterior; sin esto la cinta arranca un tick atras y se despega. (o_o)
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

    /** El vector lateral unitario, o el de la camara si el tramo apunta justo a ella. */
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

    /** El alpha de la cinta: pleno en la cabeza y cayendo hacia la cola. */
    private static float alphaAt(double age, float base) {
        double fade = Math.max(0.0D, 1.0D - Math.min(1.0D, age));
        return base * (float) Math.pow(fade, 1.35D);
    }

    private static void vertex(BufferBuilder out, PoseStack pose,
                               double x, double y, double z, float u, float v,
                               float r, float g, float b, float a) {
        out.addVertex(pose.last().pose(), (float) x, (float) y, (float) z)
                .setColor(r, g, b, a)
                .setUv(u, v);
    }
}
