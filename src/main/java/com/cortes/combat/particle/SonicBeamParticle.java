package com.cortes.combat.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/**
 * La chispa del rayo sonico del Guardian. (o_o)
 *
 * <h2>Que hace y que no</h2>
 *
 * <p><b>No se mueve sola, no cae y no choca.</b> El haz lo dibuja el servidor: lo que sabe <em>de
 * donde a donde</em> va el rayo es el, y esta particula nace en un punto con una velocidad corta
 * que le dice para donde despegarse. Darle gravedad o friccion seria inventar un movimiento que el
 * haz no tiene.</p>
 *
 * <p><b>Vive poco y el arte manda.</b> El servidor espawnea una tanda cada dos ticks mientras el
 * haz dura cinco segundos; el PNG son cinco cuadros de una onda que se abre y se apaga, asi que la
 * vida esta puesta para que el dibujo se vea entero y no se quede colgado en el ultimo cuadro (que
 * ya es casi invisible). Una chispa de un segundo dejaria el rayo como una nube de cien y no como
 * un chorro.</p>
 *
 * <p><b>El arte son cinco cuadros de 32x32 y el {@code .mcmeta} los recorre.</b> {@code
 * SpriteSet#get(age, lifetime)} es la misma lectura que hace la pluma de purificacion, y por eso
 * una redibujada con mas cuadros es un PNG mas alto y nada de codigo.</p>
 *
 * <p><b>{@code quadSize} y no {@code setSize}.</b> {@code setSize} mueve la caja de colision y deja
 * el cuadro dibujado como estaba: el slash ya se vio a diez centimetros por exactamente eso. Aca no
 * hay colision de todas formas, asi que el unico numero que importa es el del cuadro. (￣ω￣)</p>
 */
public class SonicBeamParticle extends TextureSheetParticle {

    /** Medio segundo justo. Ver el javadoc de la clase. */
    public static final int LIFETIME = 7;

    /**
     * Mas de un bloque: el rayo tiene que ser ancho.
     *
     * <p>El dueño lo pidio con esas palabras ("necesita tener mas anchura"), y el ancho se consigue
     * con dos cosas: este cuadro grande y varias chispas por muestra a lo ancho del haz. (o_o)</p>
     */
    public static final float QUAD_SIZE = 1.15F;

    /** Se guarda para volver a leer el cuadro de la animacion cada tick. */
    private final SpriteSet sprites;

    public SonicBeamParticle(ClientLevel level, double x, double y, double z,
                             double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.9F;
        this.quadSize = QUAD_SIZE;
        this.lifetime = LIFETIME;
        this.setSpriteFromAge(sprites);
        // Un giro fijo por chispa, sorteado una sola vez: dos chispas iguales se ven como una
        // textura repetida, y una que gira por frame se ve como una moneda. (o_o)
        this.roll = this.random.nextFloat() * 6.2832F;
        this.oRoll = this.roll;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
        // El alpha se va en el ultimo tercio: la chispa viaja entera y se apaga al llegar, que es
        // lo que hace que el conjunto se lea como un chorro y no como humo. (o_o)
        float t = (float) this.age / (float) this.lifetime;
        this.setAlpha(t < 0.66F ? 1.0F : 1.0F - (t - 0.66F) / 0.34F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        // El arte tiene bordes suaves y alpha: opaco lo enmarcaria en un cuadrado duro.
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
