package com.cortes.combat.client;

import com.cortes.combat.item.ColimadorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * Donde esta la punta del lente del Colimador en primera persona, en espacio de camara. (o_o)
 *
 * <p><b>Gemelo 1.20.1: aca NO se cancela la rotacion de camara.</b> En 1.21.1
 * {@code GameRenderer.renderItemInHand} mete la rotacion de camara en el {@code PoseStack} de la
 * mano y por eso el compartido la deshace. En 1.20.1 el metodo recibe el poseStack y lo resetea
 * ({@code setIdentity()}) antes de aplicar el bob: el frame ya esta en espacio de camara. Aplicar
 * ahi la conjugada de la camara rotaba el lente dos veces y lo mandaba lejos (medido en el
 * cliente: {@code lens=(1.685, -0.725, -0.077)}), asi que el haz salia por fuera de la pantalla.
 * (o_o)</p>
 */
public final class ColimadorLens {

    /** El centro del cuadro {@code lente} de {@code weapon/colimador.json}, en unidades 0..1. (o_o) */
    private static final float LENS_X = 8.0F / 16.0F;
    private static final float LENS_Y = 4.5F / 16.0F;
    private static final float LENS_Z = -1.0F / 16.0F;

    private static final Vector3f VIEW = new Vector3f();
    private static boolean valid;

    private ColimadorLens() {
    }

    /**
     * Guarda la punta del lente para el frame actual, si esta mano es la principal y lleva el
     * Colimador. La off-hand no toca el valor; una main hand con otra cosa lo invalida. (o_o)
     */
    public static void capture(PoseStack pose, ItemStack stack, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(stack.getItem() instanceof ColimadorItem)) {
            valid = false;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            valid = false;
            return;
        }
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ItemDisplayContext context = right
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        BakedModel model = mc.getItemRenderer().getModel(stack, player.level(), player, 0);
        PoseStack local = new PoseStack();
        // **El poseStack de la mano en 1.20.1 ya es espacio de camara** (ver la clase): se copia
        // tal cual y solo se suma el transform del modelo y el centrado. (⌒‿⌒)
        local.last().pose().set(pose.last().pose());
        model.getTransforms().getTransform(context).apply(!right, local);
        local.translate(-0.5F, -0.5F, -0.5F);
        VIEW.set(LENS_X, LENS_Y, LENS_Z);
        local.last().pose().transformPosition(VIEW);
        valid = true;
    }

    /** El arma salio de la mano o se cambio de item: el lente ya no sirve. (o_o) */
    public static void clear() {
        valid = false;
    }

    /**
     * La punta del lente en espacio de camara (X derecha, Y arriba, -Z al frente), o {@code null}
     * si este frame no se dibujo el Colimador en la mano principal. (o_o)
     */
    public static Vector3f viewPoint() {
        return valid ? VIEW : null;
    }
}
