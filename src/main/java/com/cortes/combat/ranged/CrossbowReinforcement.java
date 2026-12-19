package com.cortes.combat.ranged;

/**
 * Las plantillas de refuerzo de la ballesta, puras: <b>niveles, colores y quien las suelta</b>.
 *
 * <p>Una plantilla sube la ballesta de nivel (1 a 4). Cada nivel da +1 de dano por perno y +5% de
 * velocidad; la instalacion vive en la mesa de herreria y no sube si la plantilla es de nivel
 * menor o igual que el que la ballesta ya tiene. Los Illagers las sueltan con probabilidad y
 * calidad segun lo dificiles que sean. (o_o)</p>
 */
public final class CrossbowReinforcement {

    /** Nivel maximo de una plantilla. (o_o) */
    public static final int MAX_LEVEL = 4;

    /** Color del pixel blanco del icono de la plantilla por nivel (indice 1..4). (o_o) */
    private static final int[] COLORS = {0xFFFFFF, 0xD8D8D8, 0xF2C14E, 0x4FD98A, 0xB46BFF};

    /** Los Illagers que sueltan plantillas, de mas facil a mas dificil. (o_o) */
    public enum IllagerKind {
        PILLAGER("pillager", 0.015F, new int[]{70, 25, 5, 0}),
        VINDICATOR("vindicator", 0.015F, new int[]{70, 25, 5, 0}),
        WITCH("witch", 0.020F, new int[]{60, 30, 10, 0}),
        ILLUSIONER("illusioner", 0.025F, new int[]{50, 35, 15, 0}),
        EVOKER("evoker", 0.030F, new int[]{40, 35, 20, 5}),
        RAVAGER("ravager", 0.050F, new int[]{25, 35, 30, 10});

        private final String id;
        private final float chance;
        private final int[] weights;

        IllagerKind(String id, float chance, int[] weights) {
            this.id = id;
            this.chance = chance;
            this.weights = weights;
        }

        public String id() {
            return id;
        }

        public float chance() {
            return chance;
        }

        public int[] weights() {
            return weights.clone();
        }
    }

    private CrossbowReinforcement() {
    }

    /** El tipo de Illager por el id de la entidad (sin namespace), o null si no suelta. (o_o) */
    public static IllagerKind kindOf(String id) {
        if (id == null) {
            return null;
        }
        for (IllagerKind kind : IllagerKind.values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return null;
    }

    /** Probabilidad de soltar una plantilla; el capitan duplica su suerte. (o_o) */
    public static float chance(IllagerKind kind, boolean captain) {
        if (kind == null) {
            return 0.0F;
        }
        return kind.chance * (captain ? 2.0F : 1.0F);
    }

    /**
     * Sortea el nivel: {@code roll} en [0,1) elige la fila por pesos y el capitan suma un nivel
     * (tope 4). Devuelve 1..4. (o_o)
     */
    public static int rollLevel(IllagerKind kind, float roll, boolean captain) {
        if (kind == null) {
            return 1;
        }
        int[] weights = kind.weights;
        int total = 0;
        for (int w : weights) {
            total += w;
        }
        float scaled = Math.max(0.0F, Math.min(0.999999F, roll)) * total;
        int level = 1;
        int acc = 0;
        for (int i = 0; i < weights.length; i++) {
            acc += weights[i];
            if (scaled < acc) {
                level = i + 1;
                break;
            }
        }
        if (captain) {
            level = Math.min(MAX_LEVEL, level + 1);
        }
        return Math.max(1, Math.min(MAX_LEVEL, level));
    }

    /** El color del nivel, RGB. (o_o) */
    public static int color(int level) {
        int l = Math.max(0, Math.min(MAX_LEVEL, level));
        return COLORS[l];
    }
}
