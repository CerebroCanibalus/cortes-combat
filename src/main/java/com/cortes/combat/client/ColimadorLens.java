package com.cortes.combat.client;

import com.cortes.combat.item.ColimadorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Donde esta la punta del lente del Colimador en primera persona, en espacio de camara. (o_o)
 *
 * <p><b>El haz sale del lente, no del ojo.</b> El servidor traza desde la mirada (el rayo que
 * acierta es el de la mira) y no sabe nada del viewmodel; el cliente, que si dibuja el arma, toma
 * el frame del item en {@code ItemInHandRendererMixin} y le aplica lo mismo que le aplica
 * {@code ItemRenderer}: el transform de display del modelo y el translate(-0.5) que lo centra.
 * El resultado es la punta del cuadro {@code lente} del modelo {@code weapon/colimador}. El haz
 * se dibuja desde ahi hasta el destino que mando el servidor, asi que nace en el cristal y
 * termina en la mira. (^_^)</p>
 *
 * <p><b>Y el frame de la mano trae la camara adentro.</b> {@code GameRenderer#renderItemInHand}
 * arma el {@code PoseStack} de las manos con la rotacion <em>inversa</em> de la camara a la
 * izquierda; el renderer la cancela con el modelview. Leer la matriz tal cual y volver a rotarla
 * por la camara en el renderer aplica la rotacion dos veces: el lente queda fijo al mundo en vez
 * de pegado al arma y el haz se dispara desde el costado cuando giras. Por eso aca se le saca
 * esa rotacion antes de transformar el punto. (o_o)</p>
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
        Camera camera = mc.gameRenderer.getMainCamera();
        PoseStack local = new PoseStack();
        // **Se saca la rotacion de camara que el poseStack de la mano trae a la izquierda**:
        // `rot(q_conj) * (rot(q) * T)` = T, el frame de la vista de verdad. (o_o)
        local.last().pose()
                .set(new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf())))
                .mul(pose.last().pose());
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
