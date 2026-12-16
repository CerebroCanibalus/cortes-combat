package com.cortes.combat.special;

/**
 * El color letra por letra de la Larvikita: gris oscuro, rojo y anaranjado que se mezclan de
 * forma suave y pulsan a destiempo. (o_o)
 *
 * <p><b>Puro, sin Minecraft.</b> Devuelve el RGB de cada letra en un instante dado; el item
 * envuelve cada caracter en su propio estilo y lo recalcula cada vez que el juego pide el nombre,
 * asi el efecto se anima sin mixins ni renderers propios. (^_^)</p>
 */
public final class LarvikitaName {

    public static final int DARK_GRAY = 0x4A4A4A;
    public static final int RED = 0xC62828;
    public static final int ORANGE = 0xFF8C2A;

    /** Un ciclo completo: dos segundos dan una pulsacion legible sin marear. (o_o) */
    public static final long PERIOD_MS = 1800L;

    private static final int[] PALETTE = {DARK_GRAY, RED, ORANGE};
    private static final double PHASE_STEP = 0.17D;

    private LarvikitaName() {
    }

    /** El RGB de la letra {@code index} en el instante {@code millis}. (o_o) */
    public static int colorAt(int index, long millis) {
        long wrapped = Math.floorMod(millis, PERIOD_MS);
        double base = wrapped / (double) PERIOD_MS;
        double phase = (base + Math.floorMod(index, 16) * PHASE_STEP) % 1.0D;
        double scaled = phase * PALETTE.length;
        int slot = (int) scaled;
        double fraction = scaled - slot;
        double eased = fraction * fraction * (3.0D - 2.0D * fraction);
        int from = PALETTE[slot];
        int to = PALETTE[(slot + 1) % PALETTE.length];
        int r = (int) Math.round(mix((from >> 16) & 0xFF, (to >> 16) & 0xFF, eased));
        int g = (int) Math.round(mix((from >> 8) & 0xFF, (to >> 8) & 0xFF, eased));
        int b = (int) Math.round(mix(from & 0xFF, to & 0xFF, eased));
        // **La intermitencia**: un pulso suave de brillo que va y vuelve dos veces por ciclo. (o_o)
        double pulse = 0.72D + 0.28D * Math.sin((base + Math.floorMod(index, 16) * 0.07D)
                * Math.PI * 4.0D);
        r = clamp((int) Math.round(r * pulse));
        g = clamp((int) Math.round(g * pulse));
        b = clamp((int) Math.round(b * pulse));
        return (r << 16) | (g << 8) | b;
    }

    /** Todos los RGB del texto, uno por caracter. (o_o) */
    public static int[] colors(String text, long millis) {
        int length = text == null ? 0 : text.length();
        int[] out = new int[length];
        for (int i = 0; i < length; i++) {
            out[i] = colorAt(i, millis);
        }
        return out;
    }

    private static double mix(int from, int to, double t) {
        return from + (to - from) * t;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
