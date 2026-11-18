package com.cortes.combat.client;

import com.cortes.combat.viewmodel.Offset;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/**
 * The one place an {@link Offset} becomes a pose.
 *
 * <p><b>Una sola copia, y no una por mano.</b> La main y la offhand aplican el mismo
 * calculo: lo que cambia entre ellas es el <em>numero</em> (la offhand lo lleva espejado), no
 * la manera de aplicarlo. Con dos copias del quaternion y del orden de las operaciones, un
 * dia las dos se separan y la mano izquierda corta distinto de la derecha por un signo.</p>
 *
 * <p><b>El quaternion es uno y se reusa.</b> {@code Axis.rotationDegrees} allocates a new
 * {@code Quaternionf} on every call, and the naive version of this composes three of them per
 * axis per frame, inside the item renderer. {@code mulPose} reads the value before it
 * returns, so a single shared instance is safe on the render thread and costs nothing.</p>
 */
public final class ViewModelPose {

    /**
     * One reusable quaternion, mutated and handed to the pose immediately.
     *
     * <p>{@code Axis.rotationDegrees} allocates a new {@code Quaternionf} on every call, and the
     * naive version of this composes three of them per axis per frame, inside the item renderer.
     * {@code mulPose} reads the value before it returns, so a single shared instance is safe on
     * the render thread and costs nothing.</p>
     */
    private static final Quaternionf SCRATCH = new Quaternionf();

    private static final float DEGREES_TO_RADIANS = (float) (Math.PI / 180.0);

    private ViewModelPose() {
    }

    /**
     * Translate, then rotate, all in one matrix.
     *
     * <p>The order is the vanilla one, because the numbers in a profile are written against
     * vanilla's frame: item transforms translate first and rotate about the item's own origin
     * afterwards, so a pitch of 40 degrees tips the blade about its grip rather than swinging it
     * around the camera.</p>
     */
    public static void apply(PoseStack pose, Offset offset) {
        if (offset.x() != 0.0 || offset.y() != 0.0 || offset.z() != 0.0) {
            pose.translate(offset.x(), offset.y(), offset.z());
        }
        if (offset.pitch() == 0.0 && offset.yaw() == 0.0 && offset.roll() == 0.0) {
            return;
        }
        SCRATCH.identity()
                .rotateX((float) offset.pitch() * DEGREES_TO_RADIANS)
                .rotateY((float) offset.yaw() * DEGREES_TO_RADIANS)
                .rotateZ((float) offset.roll() * DEGREES_TO_RADIANS);
        pose.mulPose(SCRATCH);
    }
}
