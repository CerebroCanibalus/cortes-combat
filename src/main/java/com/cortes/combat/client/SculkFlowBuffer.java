package com.cortes.combat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * El envoltorio que convierte la textura de sculk en <b>un recubrimiento que fluye</b>. (o_o)
 *
 * <p><b>Solo toca {@code setUv}.</b> {@code VertexConsumer} tiene seis metodos abstractos y el resto
 * son {@code default} que se apoyan en ellos, como en {@link HealthFlashBuffer}: se delegan los seis
 * y se queda con uno. El modelo escribe las UV normalizadas (0..1) de su propia skin; aca se
 * <b>escalan</b> para que la textura de 16x16 se repita sobre el cuerpo y se <b>desplazan</b> con el
 * tiempo, asi el patron de sculk camina por el infestado en vez de quedarse quieto como una calco.
 * (o_o)</p>
 *
 * <p><b>La escala y el desplazamiento van en unidades de TEXTURA, no de skin.</b> Con escala 8, una
 * cara de 8 texeles de la skin (0.125 en UV) cubre una textura de sculk entera; el desplazamiento de
 * {@code 0.01} por tick mueve el patron un texel cada cien ticks. Los dos numeros los elige el
 * llamador para que la capa y las venas no vayan al mismo ritmo. (^_^)</p>
 *
 * <p>No se puede testear en JVM pelada porque implementa una interfaz de Minecraft; la cuenta del
 * pulso vive en {@link SculkCoating} y si tiene test. (o_o)</p>
 */
public final class SculkFlowBuffer implements VertexConsumer {

    private final VertexConsumer delegate;
    private final float scale;
    private final float offsetU;
    private final float offsetV;

    public SculkFlowBuffer(VertexConsumer delegate, float scale, float offsetU, float offsetV) {
        this.delegate = delegate;
        this.scale = scale;
        this.offsetU = offsetU;
        this.offsetV = offsetV;
    }

    /** La unica que no delega: escala y corre la textura de sculk. (o_o) */
    @Override
    public VertexConsumer setUv(float u, float v) {
        this.delegate.setUv(u * this.scale + this.offsetU, v * this.scale + this.offsetV);
        return this;
    }

    // Los otros cinco: delegan y nada mas. (o_o)

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        this.delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        this.delegate.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        this.delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        this.delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
        this.delegate.setNormal(normalX, normalY, normalZ);
        return this;
    }
}
