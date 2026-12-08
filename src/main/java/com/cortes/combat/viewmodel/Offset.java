package com.cortes.combat.viewmodel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A displacement in the viewmodel's own space, in the units vanilla uses for item transforms.
 *
 * <p>Positions are item units, where a held item is roughly 1 across, and angles are degrees,
 * because that is what {@code Axis.rotationDegrees} takes and what every number in a hand-coded
 * vanilla transform is written in. Keeping the units vanilla's means a value copied out of a
 * decompiled {@code ItemInHandRenderer} lands in a profile and works.</p>
 *
 * <p>Additive by construction, and that is the whole composition model: a profile is a sum of
 * offsets and nothing ever replaces the pose vanilla built. Two tracks that both push the item
 * back add up, which is what lets "wind up" and "tremble" and "strike" be three independent
 * rows of data instead of one function with three branches.</p>
 *
 * <p>Pure. Applying an offset to a pose is the one job that needs {@code PoseStack}, and it
 * lives in {@link ViewModelRenderer} alone.</p>
 */
public record Offset(double x, double y, double z, double pitch, double yaw, double roll) {

    public static final Offset ZERO = new Offset(0, 0, 0, 0, 0, 0);

    public static final Codec<Offset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("x").forGetter(Offset::x),
            Codec.DOUBLE.fieldOf("y").forGetter(Offset::y),
            Codec.DOUBLE.fieldOf("z").forGetter(Offset::z),
            Codec.DOUBLE.fieldOf("pitch").forGetter(Offset::pitch),
            Codec.DOUBLE.fieldOf("yaw").forGetter(Offset::yaw),
            Codec.DOUBLE.fieldOf("roll").forGetter(Offset::roll)
    ).apply(instance, Offset::new));

    public Offset plus(Offset other) {
        return new Offset(
                x + other.x, y + other.y, z + other.z,
                pitch + other.pitch, yaw + other.yaw, roll + other.roll);
    }

    public Offset times(float factor) {
        return new Offset(
                x * factor, y * factor, z * factor,
                pitch * factor, yaw * factor, roll * factor);
    }

    /**
     * The same displacement, mirrored across the vertical plane of the screen.
     *
     * <p><b>La misma animacion, invertida.</b> La mano izquierda es el espejo de la derecha:
     * lo que la derecha hace hacia la derecha, la izquierda lo hace hacia la izquierda. Se
     * reflejan la X (el unico eje que cruza la pantalla) y los angulos que cruzan el cuerpo:
     * el <em>yaw</em> y el <em>roll</em>. La Y, la Z y el <em>pitch</em> se quedan.</p>
     *
     * <p><b>Por que el pitch se queda, y por que eso importa.</b> Reflejar es conjugar la
     * rotacion por {@code M = diag(-1, 1, 1)}, y esa cuenta da {@code M Rx(t) M = Rx(t)} (el
     * giro vive en el plano que el reflejo no toca), {@code M Ry(t) M = Ry(-t)} y
     * {@code M Rz(t) M = Rz(-t)}. Negar el pitch tambien -- que es lo que hacia esta clase
     * antes -- invierte el corte hacia atras: el tajo de la espada son 140 grados de pitch, asi
     * que la izquierda "cortaba" hacia arriba y hacia el jugador. Fue el reporte del playtest:
     * "la animacion de golpe de la offhand se va para atras". (o_o)</p>
     *
     * <p>Y no hace falta creerle a este comentario: es la misma regla que usa vanilla en su
     * propio arco de golpe ({@code applyItemArmAttackTransform}: el signo de la mano multiplica
     * solo a Y y a Z) y la que el cuerpo en tercera persona ya usaba
     * ({@code BodyPose#weaponArmOnTheLeftArm}: "el pitch se queda").</p>
     *
     * <p>Pure, como todo lo de este paquete: el mirror es una regla, no un efecto, y se
     * prueba sin abrir el juego. (^_^)</p>
     */
    public Offset mirrored() {
        return new Offset(-x, y, z, pitch, -yaw, -roll);
    }

    /**
     * A displacement part way to another, for a pose that has to open or close smoothly.
     *
     * <p><b>Existe para el golpe sonico, y es la razon de que sea un metodo y no una cuenta en el
     * llamador.</b> El paso de "los punos contra el pecho" a "los brazos abiertos" es un salto de
     * fase: el estado cambia en un tick y la pose cambiaria en un frame. Interpolar el offset es
     * lo mismo que interpolar la pose del cuerpo, y vive aca para que la mano y el brazo usen la
     * misma aritmetica. (o_o)</p>
     *
     * <p>Clampeado y a prueba de NaN: estos numeros salen de un reloj que tambien se dibuja, y un
     * NaN en un {@code translate} no es una mano torcida, es el render entero cayendose.</p>
     */
    public Offset lerp(Offset other, float t) {
        if (other == null) {
            return this;
        }
        float k = Float.isNaN(t) ? 0.0F : Math.max(0.0F, Math.min(1.0F, t));
        return new Offset(
                x + (other.x - x) * k,
                y + (other.y - y) * k,
                z + (other.z - z) * k,
                pitch + (other.pitch - pitch) * k,
                yaw + (other.yaw - yaw) * k,
                roll + (other.roll - roll) * k);
    }

    /** Whether this offset would move nothing at all, so the pose can be skipped entirely. */
    public boolean isZero() {
        return x == 0.0 && y == 0.0 && z == 0.0
                && pitch == 0.0 && yaw == 0.0 && roll == 0.0;
    }
}
