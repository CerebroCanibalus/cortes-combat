package com.cortes.combat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * El gemelo de 1.20.1 de {@code SculkFlowBuffer}: mismo flujo, otros verbos. (o_o)
 *
 * <p>1.20.1 escribe con {@code vertex/color/uv/uv2/overlayCoords/normal/endVertex} y ademas exige
 * {@code defaultColor} y {@code unsetDefaultColor}; el hook es {@code uv} y no {@code setUv}. La
 * cuenta es la misma: escala y corre la textura de sculk. (o_o)</p>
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
    public VertexConsumer uv(float u, float v) {
        this.delegate.uv(u * this.scale + this.offsetU, v * this.scale + this.offsetV);
        return this;
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        this.delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        this.delegate.color(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        this.delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        this.delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float normalX, float normalY, float normalZ) {
        this.delegate.normal(normalX, normalY, normalZ);
        return this;
    }

    @Override
    public void endVertex() {
        this.delegate.endVertex();
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        this.delegate.defaultColor(red, green, blue, alpha);
    }

    @Override
    public void unsetDefaultColor() {
        this.delegate.unsetDefaultColor();
    }
}
