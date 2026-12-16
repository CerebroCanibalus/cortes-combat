package com.cortes.combat.special;

/**
 * Las copias del modelo del Desfase Astral: una por nivel, a los lados del cuerpo, como si varias
 * realidades de la misma entidad coexistieran. (o_o)
 *
 * <p><b>Cada capa es mas oscura y mas transparente que la anterior.</b> La capa 1 es un rojo vivo
 * y bastante visible; la 5 ya es un rojo casi negro y muy tenue. Alternan de lado (1 izquierda,
 * 2 derecha...) y los niveles altos se alejan mas, para que se lea como una fila de copias
 * separandose del original y no como un borron. (^_^)</p>
 *
 * <p>Puro: sin Minecraft, probado en JVM pelada; el mixin solo lee estos numeros. (o_o)</p>
 */
public final class DesfaseEcho {

    /** Separacion lateral de cada par de copias, en bloques. (o_o) */
    public static final double SPACING = 0.30D;

    private DesfaseEcho() {
    }

    /** Cuantas copias dibuja un nivel: una por nivel, con piso y tope. (o_o) */
    public static int count(int level) {
        return Math.max(1, Math.min(AstralRules.MAX_LEVEL, level));
    }

    /** +1 de un lado, -1 del otro: alterna y empieza por un lado. (o_o) */
    public static int side(int layer) {
        int l = Math.max(1, Math.min(AstralRules.MAX_LEVEL, layer));
        return (l % 2 == 1) ? 1 : -1;
    }

    /** Desplazamiento lateral en bloques: los niveles altos se alejan mas. (o_o) */
    public static double offset(int layer) {
        int l = Math.max(1, Math.min(AstralRules.MAX_LEVEL, layer));
        return side(l) * SPACING * ((l + 1) / 2);
    }

    /** 0 en la capa 1 y 1 en la ultima: la mezcla hacia el rojo oscuro y tenue. (o_o) */
    private static float depth(int layer) {
        int l = Math.max(1, Math.min(AstralRules.MAX_LEVEL, layer));
        return (l - 1) / (float) (AstralRules.MAX_LEVEL - 1);
    }

    /** Rojo de la capa: baja de 0.95 a 0.38. (o_o) */
    public static float red(int layer) {
        return 0.95F - 0.57F * depth(layer);
    }

    /** Verde: baja de 0.22 a 0.0. (o_o) */
    public static float green(int layer) {
        return 0.22F - 0.22F * depth(layer);
    }

    /** Azul: baja de 0.22 a 0.04. (o_o) */
    public static float blue(int layer) {
        return 0.22F - 0.18F * depth(layer);
    }

    /** Alpha de la capa: baja de 0.32 a 0.07, cada capa mas transparente como un desfasado. (o_o) */
    public static float alpha(int layer) {
        return 0.32F - 0.25F * depth(layer);
    }

    /** El color ARGB que pide {@code renderToBuffer} en 1.21.1. (o_o) */
    public static int argb(int layer) {
        int a = Math.round(alpha(layer) * 255.0F);
        int r = Math.round(red(layer) * 255.0F);
        int g = Math.round(green(layer) * 255.0F);
        int b = Math.round(blue(layer) * 255.0F);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
