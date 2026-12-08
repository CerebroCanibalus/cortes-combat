package com.cortes.combat.client;

/**
 * El degradado de la linea cerca del jugador: <b>transparente en el origen y con un tono mas
 * profundo</b> antes de llegar al color de verdad.
 *
 * <h2>El problema que resuelve</h2>
 *
 * <p>La linea arranca en el ancla del arco, a medio metro del ojo. Un pixel de color pleno a esa
 * distancia tapa el centro de la pantalla, que es exactamente donde el jugador apunta, y encima
 * se lee como una raya lavada: un trazo fino y brillante sobre el cielo se mezcla con el fondo y
 * pierde el color. El pedido del dueno fue el arreglo: el punto mas cercano <b>totalmente
 * transparente</b> y, hacia adentro, un tono mas oscuro que aguante el alpha bajo. (o_o)</p>
 *
 * <h2>Por que un corrimiento de tono y no solo oscurecer</h2>
 *
 * <p>Bajar el brillo deja el mismo tono, y a alpha bajo ese tono se lee como gris: el color que
 * queda es una mezcla con el fondo, no el que el jugador eligio. Correr el tono un pelo hacia el
 * lado frio y subir la saturacion mantiene el degradado "de color" en vez de "de ceniza", que es
 * lo que el dueno describio como descolorido. (⌒‿⌒)</p>
 *
 * <p><b>Puro.</b> Las cuentas de color son las que un test puede fijar sin abrir el juego, y por
 * eso viven aca y no en el renderer. (^_^)</p>
 */
public final class PreviewGradient {

    /**
     * Bloques que dura el degradado del arranque. <b>Tres y no ocho.</b>
     *
     * <p>Ocho bloques de transparencia se leian como una linea cortada: el jugador veia el trazo
     * nacer lejos del arco y no cerca de el. El pedido fue el contrario -- que la transparencia
     * total termine cerca del jugador -- asi que la rampa es corta y la linea se lee desde el
     * arma. (o_o)</p>
     */
    public static final double NEAR_BLOCKS = 3.0D;

    /** Piso y techo de la fraccion, para que la curva no se deforme en tiros muy largos o cortos. */
    public static final double MIN_NEAR_FRACTION = 0.05D;
    public static final double MAX_NEAR_FRACTION = 0.5D;

    /** Cuanto baja el brillo en el extremo cercano (0.5 = la mitad). */
    public static final float NEAR_VALUE = 0.5F;

    /** Cuanto se corre el tono en el extremo cercano, en vueltas (0.04 = unos 14 grados). */
    public static final float NEAR_HUE_SHIFT = 0.04F;

    /** Cuanto se satura de mas en el extremo cercano, para que no caiga a gris. */
    public static final float NEAR_SATURATION = 1.15F;

    private PreviewGradient() {
    }

    /**
     * Que fraccion de la linea es el degradado, para un largo dado en bloques.
     *
     * <p><b>Por distancia y no por fraccion fija.</b> Un tercio de un tiro de 96 bloques son 32
     * bloques de degradado, y eso ya no esta "cerca del jugador": la linea se leeria como si le
     * faltara el principio. Ocho bloques se ven igual en cualquier arma y cualquier carga, y el
     * piso y el techo solo evitan que un tiro de tres bloques quede entero transparente o que uno
     * larguisimo pierda la rampa. (o_o)</p>
     */
    public static double nearFraction(double length) {
        if (!(length > 0.0D)) {
            return MAX_NEAR_FRACTION;
        }
        return Math.max(MIN_NEAR_FRACTION,
                Math.min(MAX_NEAR_FRACTION, NEAR_BLOCKS / length));
    }

    /**
     * El alpha del vertice: <b>cero en el origen</b>, y uno desde {@code nearFraction}.
     *
     * <p>La curva es cuadratica, no lineal: el pedido fue "mucho mas transparente" al inicio, y
     * una rampa recta deja el primer tramo demasiado presente. (o_o)</p>
     *
     * @param progress     posicion normalizada en la linea, 0 en el origen y 1 en el final
     * @param nearFraction hasta donde dura el degradado, como fraccion del largo total
     */
    public static float alpha(double progress, double nearFraction) {
        if (!(progress > 0.0D)) {
            return 0.0F;
        }
        double span = Math.max(1.0E-4D, nearFraction);
        double u = progress / span;
        if (u >= 1.0D) {
            return 1.0F;
        }
        return (float) (u * u);
    }

    /**
     * El color del vertice, mezclado del tono cercano al color base con la misma curva que el
     * alpha: el color y la transparencia se mueven juntos y no hay un tramo "apagado" distinto
     * del tramo "transparente". (^_^)
     */
    public static void writeColor(int base, int near, double progress, double nearFraction,
                                  float[] out) {
        float k = alpha(progress, nearFraction);
        out[0] = channel(near, 16, k, base);
        out[1] = channel(near, 8, k, base);
        out[2] = channel(near, 0, k, base);
    }

    private static float channel(int near, int shift, float k, int base) {
        float a = ((near >> shift) & 0xFF) / 255.0F;
        float b = ((base >> shift) & 0xFF) / 255.0F;
        return a + (b - a) * k;
    }

    /** El color del extremo cercano: mismo tono corrido, mas oscuro y mas saturado. */
    public static int nearColor(int base) {
        float r = ((base >> 16) & 0xFF) / 255.0F;
        float g = ((base >> 8) & 0xFF) / 255.0F;
        float b = (base & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float value = max;
        float delta = max - min;
        float saturation = max <= 0.0F ? 0.0F : delta / max;
        float hue = 0.0F;
        if (delta > 1.0E-6F) {
            if (max == r) {
                hue = ((g - b) / delta) / 6.0F;
            } else if (max == g) {
                hue = (2.0F + (b - r) / delta) / 6.0F;
            } else {
                hue = (4.0F + (r - g) / delta) / 6.0F;
            }
            if (hue < 0.0F) {
                hue += 1.0F;
            }
        }
        hue = (hue + NEAR_HUE_SHIFT) % 1.0F;
        saturation = Math.min(1.0F, saturation * NEAR_SATURATION);
        return hsb(hue, saturation, value * NEAR_VALUE);
    }

    /** De tono/saturacion/brillo (0..1) a {@code 0xRRGGBB}. */
    static int hsb(float hue, float saturation, float value) {
        if (saturation <= 0.0F) {
            int grey = clamp((int) Math.round(value * 255.0F));
            return (grey << 16) | (grey << 8) | grey;
        }
        float h = ((hue % 1.0F) + 1.0F) % 1.0F * 6.0F;
        int index = (int) Math.floor(h) % 6;
        float f = h - (float) Math.floor(h);
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * f);
        float t = value * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (index) {
            case 0 -> {
                r = value;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = value;
                b = p;
            }
            case 2 -> {
                r = p;
                g = value;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = value;
            }
            case 4 -> {
                r = t;
                g = p;
                b = value;
            }
            default -> {
                r = value;
                g = p;
                b = q;
            }
        }
        return (clamp((int) Math.round(r * 255.0F)) << 16)
                | (clamp((int) Math.round(g * 255.0F)) << 8)
                | clamp((int) Math.round(b * 255.0F));
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }
}
