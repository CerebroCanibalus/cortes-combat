package com.cortes.combat.mixin;

import com.cortes.combat.item.GloveItem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * El guantelete de tercera persona se lleva <b>puesto en la mano</b>, no agarrado.
 *
 * <h2>El pedido y lo que lo causaba</h2>
 *
 * <p>"Los guantes se ven como si los agarrara en vez de tenerlos puestos en las manos." Si, y esta
 * hardcodeado: {@code ItemInHandLayer#renderArmWithItem} arma el marco del <b>item sostenido</b>
 * -- {@code translateToHand}, {@code Rx(-90)}, {@code Ry(180)} y un
 * {@code translate(+-1/16, 0.125, -0.625)} que empuja la pieza 0.625 bloques <b>delante</b> de la
 * palma -- y cualquier cosa que se dibuje ahi se lee como un objeto en el puno, por mas que su
 * modelo sea un puno. El guantelete no es un objeto: es la mano. (o_o)</p>
 *
 * <h2>La cura: cambiar de marco, no de dibujo</h2>
 *
 * <p>La redireccion cae sobre la <b>ultima</b> llamada del metodo, cuando la pose ya tiene todo el
 * marco de vanilla encima. Se lo deshace en orden inverso -- {@code T(-t)}, {@code Ry(-180)},
 * {@code Rx(90)} -- y se queda el de {@code translateToHand}: origen en el hombro y {@code +Y} a
 * lo largo del brazo. Ahi el guantelete se apoya en la mano:</p>
 *
 * <ul>
 *   <li>{@code x}: el centro de la caja del brazo, que esta a {@code -1} del pivote en el derecho y
 *       a {@code +1} en el izquierdo (leido en {@code HumanoidModel#createMesh}: los dos cubos son
 *       de 4 de ancho con pivotes opuestos).</li>
 *   <li>{@code y}: {@code 9/16}, el tramo de la mano. El brazo mide 12 y el guante 5, asi que
 *       cubre del 6,5 al 11,5: la mano entera y nada del codo. (o_o)</li>
 *   <li>{@code Rx(180)}: el puno del modelo vive en {@code -Y} (ver
 *       {@code docs/guantes-render.md}, trampa 5), asi que girarlo lo pone a lo largo del brazo en
 *       vez de apuntarle al hombro.</li>
 * </ul>
 *
 * <p><b>Y hereda las animaciones sin una linea de codigo</b>: {@code translateToHand} es el
 * hueso del brazo, asi que el guante sigue el golpe, el bloqueo y las poses del cuerpo. Por eso
 * esta ruta y no una capa propia. El {@code display} de tercera persona del modelo queda en
 * identidad -- si empujara, volveria a flotar. (^_^)</p>
 */
@Mixin(ItemInHandLayer.class)
public abstract class GloveInHandLayerMixin {

    /**
     * La pieza de la mano, en el marco del brazo.
     *
     * <p>Estatica con el receptor primero: la llamada redirigida es de instancia y su duenio es la
     * capa, no este mixin. Es el mismo patron que {@code CrossbowHoldMixin} con las preguntas del
     * renderer. (o_o)</p>
     */
    @Redirect(method = "renderArmWithItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem("
                            + "Lnet/minecraft/world/entity/LivingEntity;"
                            + "Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/item/ItemDisplayContext;Z"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private static void cortescombat$wornInsteadOfHeld(ItemInHandRenderer renderer,
                                                       LivingEntity entity, ItemStack stack,
                                                       ItemDisplayContext context, boolean leftHand,
                                                       PoseStack pose, MultiBufferSource buffer,
                                                       int light) {
        if (stack.getItem() instanceof GloveItem) {
            // **Deshacer el marco del item.** Los tres pasos son los inversos de vanilla, en orden
            // inverso: la traslacion se aplica primero porque se post-multiplica. (o_o)
            pose.translate(leftHand ? 1.0F / 16.0F : -1.0F / 16.0F, -0.125F, 0.625F);
            pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            // **Y el marco del brazo**: hombro en el origen, +Y hacia la mano, y el cubo del brazo
            // descentrado un pixel hacia afuera en cada lado. (^_^)
            pose.translate(leftHand ? 1.0F / 16.0F : -1.0F / 16.0F, 9.0F / 16.0F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            // **La mano izquierda da media vuelta sobre el EJE DEL BRAZO**, y es lo unico que
            // distingue un puno derecho de uno izquierdo. El espejo de vanilla
            // (`ItemTransform#apply(leftHand)`: niega `x` y las rotaciones Y y Z) no ayuda aca:
            // este marco es propio y no tiene ninguna de esas dos rotaciones que negar, asi que
            // **la mano izquierda salia con el pulgar del mismo lado** (el pedido: "ambos
            // guanteletes estan orientados hacia el mismo lado"). Girar sobre la linea del brazo
            // manda el pulgar al otro lado y deja la bocamanga en la muneca, que es lo que se lee
            // como la otra mano. Un espejo de verdad pediria un modelo por tier con la X reflejada
            // (y `scale(-1,1,1)` invertiria el winding y el culling se comeria las caras). (o_o)
            if (leftHand) {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
        }
        renderer.renderItem(entity, stack, context, leftHand, pose, buffer, light);
    }
}
