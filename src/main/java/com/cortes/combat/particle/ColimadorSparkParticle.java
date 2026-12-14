package com.cortes.combat.particle;

import com.cortes.combat.client.ColimadorBeamClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * El pixel astral del haz del Colimador. (o_o)
 *
 * <h2>Que hace</h2>
 *
 * <p>Es un pixel que <b>oscilla entre rojo y negro</b>, se siente tirado hacia el rayo mas
 * cercano y, en sus ultimos ticks, <b>"cae" hacia arriba y desaparece</b>: la gravedad se invierte
 * y el alpha se apaga. El rayo lo dibuja el renderer y el cliente ya sabe donde esta cada haz
 * ({@code ColimadorBeamClient}), asi que la particula no necesita que el servidor le mande
 * destino: pregunta por los haces vivos y se acerca al punto mas cercano del segmento. (^_^)</p>
 *
 * <p><b>Sin parametros.</b> Un sprite y nada mas; el resto es comportamiento de la particula, como
 * la sangre y la curacion. (o_o)</p>
 */
public class ColimadorSparkParticle extends TextureSheetParticle {

    /** Vida total, en ticks. (o_o) */
    public static final int LIFETIME = 18;

    /** Los ultimos ticks en que "cae" hacia arriba y se apaga. (o_o) */
    private static final int RISE_TICKS = 6;

    /** Un pixel chico: cuadro de diez centimetros. (o_o) */
    public static final float QUAD_SIZE = 0.10F;

    /** Hasta donde se siente la atraccion del rayo, en bloques. (o_o) */
    private static final double ATTRACT_RANGE_SQR = 64.0D;

    /** Aceleracion hacia el rayo por tick. (o_o) */
    private static final double PULL = 0.035D;

    /** Velocidad de subida en los ultimos ticks. (o_o) */
    private static final double RISE_SPEED = 0.055D;

    private final SpriteSet sprites;

    /** Fase del ciclo de color, sorteada una vez por pixel para que no oscilen todos juntos. (o_o) */
    private final float phase;

    public ColimadorSparkParticle(ClientLevel level, double x, double y, double z,
                                  double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.90F;
        this.quadSize = QUAD_SIZE;
        this.lifetime = LIFETIME;
        this.phase = this.random.nextFloat() * 6.2832F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        int left = this.lifetime - this.age;
        if (left <= RISE_TICKS) {
            // **Al morir "cae" hacia arriba**: la gravedad del pixel se invierte y el alpha se
            // apaga en los mismos ticks. (o_o)
            this.xd *= 0.4D;
            this.zd *= 0.4D;
            this.yd = RISE_SPEED;
        } else {
            attractTowardTheBeam();
        }
        super.tick();
        this.setSpriteFromAge(this.sprites);
        // **El color oscila entre rojo y negro**, cada pixel con su propia fase. (o_o)
        float wave = 0.5F + 0.5F * (float) Math.sin((this.age + this.phase) * 0.6F);
        this.setColor(0.06F + 0.86F * wave, 0.02F * wave, 0.02F + 0.03F * (1.0F - wave));
        this.setAlpha(left <= RISE_TICKS
                ? Math.max(0.0F, (float) left / (float) RISE_TICKS)
                : 1.0F);
    }

    /** Tira del pixel hacia el punto mas cercano de cualquiera de los haces vivos. (o_o) */
    private void attractTowardTheBeam() {
        List<ColimadorBeamClient.Beam> beams = ColimadorBeamClient.active();
        if (beams.isEmpty()) {
            return;
        }
        Vec3 here = new Vec3(this.x, this.y, this.z);
        Vec3 bestPoint = null;
        double bestDistance = Double.MAX_VALUE;
        for (ColimadorBeamClient.Beam beam : beams) {
            Vec3 from = new Vec3(beam.fx(), beam.fy(), beam.fz());
            Vec3 to = new Vec3(beam.tx(), beam.ty(), beam.tz());
            Vec3 point = closestOnSegment(here, from, to);
            double distance = point.distanceToSqr(here);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestPoint = point;
            }
        }
        if (bestPoint == null || bestDistance > ATTRACT_RANGE_SQR) {
            return;
        }
        Vec3 direction = bestPoint.subtract(here);
        double length = direction.length();
        if (length < 0.05D) {
            return;
        }
        this.xd += direction.x / length * PULL;
        this.yd += direction.y / length * PULL;
        this.zd += direction.z / length * PULL;
    }

    /** El punto del segmento mas cercano a {@code here}. (o_o) */
    private static Vec3 closestOnSegment(Vec3 here, Vec3 from, Vec3 to) {
        Vec3 ab = to.subtract(from);
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return from;
        }
        double t = Math.max(0.0D, Math.min(1.0D, here.subtract(from).dot(ab) / lengthSqr));
        return from.add(ab.scale(t));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
