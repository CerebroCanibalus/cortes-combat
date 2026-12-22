package com.cortes.combat.mixin;

import com.cortes.combat.item.ArcabuzItem;
import com.cortes.combat.item.ColimadorItem;
import com.cortes.combat.item.GloveItem;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.thirdperson.BodyPoseDispatcher;
import com.cortes.combat.thirdperson.BodyPoses;
import com.cortes.combat.thirdperson.HoeHold;
import com.cortes.combat.thirdperson.PikeHold;
import com.cortes.combat.client.ItemViewModel;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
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
/**
 * Prioridad 500: ante un conflicto de {@code @Redirect} gana el mixin de otro mod y el nuestro
 * se saltea sin romper el arranque -- el redirect de acá es {@code require = 0} por eso. Un mod
 * de viewmodel instalado es intencionalidad del jugador. En esta pila la prioridad mayor se
 * aplica primero (medido; ver {@code CrossbowHoldMixin}). (o_o)
 */
@Mixin(value = ItemInHandLayer.class, priority = 500)
public abstract class GloveInHandLayerMixin {

    /**
     * La pieza de la mano, en el marco del brazo.
     *
     * <p><b>No es estatica a proposito.</b> El metodo inyectado
     * ({@code ItemInHandLayer#renderArmWithItem}) es de instancia, y el Mixin 0.8.5 que trae
     * Forge 1.20.1 exige que el modificador {@code static} del handler coincida con el del
     * objetivo: un {@code @Redirect} estatico ahi es {@code InvalidInjectionException} y tumba
     * el arranque del cliente. En 1.21.1 (Mixin 0.8.7) pasar un estatico no rompia, y por eso el
     * error solo aparecio en la pata de 1.20.1. (o_o)</p>
     */
    @Redirect(method = "renderArmWithItem", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem("
                            + "Lnet/minecraft/world/entity/LivingEntity;"
                            + "Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/item/ItemDisplayContext;Z"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void cortescombat$wornInsteadOfHeld(ItemInHandRenderer renderer,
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
        } else if (context != ItemDisplayContext.GUI
                && entity instanceof AbstractClientPlayer player
                && cortescombat$shouldered(player, leftHand, stack)) {
            // **El arma al hombro apunta exactamente a donde mira el jugador**, como la ballesta
            // de vanilla: se toma el angulo real del brazo de la pose y la direccion de la cabeza,
            // se deshace el marco del brazo y se orienta el modelo con la mirada. (o_o)
            cortescombat$toArmFrame(pose, leftHand);
            pose.translate(leftHand ? 1.0F / 16.0F : -1.0F / 16.0F, 9.0F / 16.0F, 0.0F);
            BodyPose bodyPose = BodyPoseDispatcher.snapshot(player, ItemViewModel.partialTick());
            float armPitch = -(float) Math.PI / 10.0F + (float) Math.toRadians(bodyPose.rightArmPitch());
            float armYaw = (float) Math.toRadians(bodyPose.rightArmYaw());
            float armRoll = (float) Math.toRadians(bodyPose.rightArmRoll());
            Quaternionf armRot = new Quaternionf().rotationZYX(armRoll, armYaw, armPitch);
            pose.mulPose(armRot.conjugate());
            float lookPitchDeg = player.getXRot();
            float lookYawDeg = Mth.wrapDegrees(player.getYRot() - player.yBodyRot);
            float lookPitch = (float) Math.toRadians(lookPitchDeg);
            float lookYaw = (float) Math.toRadians(lookYawDeg);
            // **El culatazo y la recarga tambien inclinan el arma.** La pose del cuerpo suma
            // `recoil(shoot)` y `reloading` al brazo; lo que excede al hombro puro de la mirada
            // se le pasa al cañon para que el arma acompanne al brazo. (o_o)
            float extraDeg = bodyPose.rightArmPitch()
                    - BodyPoses.aiming(1.0F, lookPitchDeg, lookYawDeg).rightArmPitch();
            Quaternionf lookRot = new Quaternionf().rotationY(lookYaw)
                    .mul(new Quaternionf().rotationX(lookPitch));
            pose.mulPose(lookRot);
            pose.mulPose(Axis.XP.rotationDegrees(extraDeg));
            // **El modelo apunta al FRENTE con su -Z y su arriba es +Y.** El giro de 180 sobre
            // Z manda el cañon al frente y deja la mira arriba; el de X lo daba vuelta al reves.
            // (los dos modelos, arcabuz y Colimador, tienen la boca en -Z). (o_o)
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            renderer.renderItem(entity, stack, ItemDisplayContext.NONE, leftHand,
                    pose, buffer, light);
            return;
        } else if (context != ItemDisplayContext.GUI
                && cortescombat$isPike(entity, stack)) {
            // **La lanza y el tridente apuntan al frente con el mango en la mano.** Se deshace el
            // marco vanilla hasta el del brazo y se usa el contexto NONE; cada modelo tiene su
            // propio origen y sus propios numeros en `PikeHold`. El eje largo (+Y del sprite o
            // del tridente) queda sobre el eje del brazo, asi que con el brazo al frente la
            // punta sale al frente. (o_o)
            cortescombat$toArmFrame(pose, leftHand);
            if (stack.is(net.minecraft.world.item.Items.TRIDENT)) {
                AbstractClientPlayer player = (AbstractClientPlayer) entity;
                BodyPose bodyPose = BodyPoseDispatcher.snapshot(player, ItemViewModel.partialTick());
                boolean mainHand = (player.getMainArm() == HumanoidArm.RIGHT) != leftHand;
                float posePitch = mainHand ? bodyPose.rightArmPitch() : bodyPose.leftArmPitch();
                float poseYaw = mainHand ? bodyPose.rightArmYaw() : bodyPose.leftArmYaw();
                float poseRoll = mainHand ? bodyPose.rightArmRoll() : bodyPose.leftArmRoll();
                // **El tridente se orienta a la MIRADA, no al brazo.** Se deshace el giro del
                // brazo (el mismo que escribe PlayerModelMixin, con su reposo de -PI/10) y se
                // aplica el de la cabeza: en ese marco +Z es el frente y +X el costado. (o_o)
                pose.translate(PikeHold.armCenterX(leftHand), PikeHold.HAND_Y, 0.0F);
                float armPitch = -(float) Math.PI / 10.0F + (float) Math.toRadians(posePitch);
                Quaternionf armRot = new Quaternionf().rotationZYX(
                        (float) Math.toRadians(poseRoll),
                        (float) Math.toRadians(poseYaw), armPitch);
                pose.mulPose(armRot.conjugate());
                float lookPitch = (float) Math.toRadians(player.getXRot());
                float lookYaw = (float) Math.toRadians(
                        Mth.wrapDegrees(player.getYRot() - player.yBodyRot));
                pose.mulPose(new Quaternionf().rotationY(lookYaw)
                        .mul(new Quaternionf().rotationX(lookPitch)));
                // **El agarre cambia con el estado**: por la mitad en reposo y al cargar el tiro,
                // por la parte inferior al atacar. Los pinchos siempre hacia donde apunta el
                // jugador: el modelo tiene el eje largo en +Y y las puntas en -Y, el espejo del
                // renderer las deja en +Y y el giro de -90 en X las manda al frente (-Z). (o_o)
                boolean charging = player.isUsingItem()
                        && player.getUseItem().getUseAnimation()
                                == net.minecraft.world.item.UseAnim.SPEAR;
                float gripPixels = PikeHold.tridentGrip(charging,
                        BodyPoseDispatcher.drawingOwnSwing(player));
                float scale = PikeHold.TRIDENT_SCALE;
                pose.translate(PikeHold.tridentShiftX(scale),
                        PikeHold.tridentShiftY(scale),
                        PikeHold.tridentShiftZ(scale, gripPixels));
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                pose.scale(scale, scale, scale);
            } else {
                // La alabarda es un sprite generado: el origen cae en el centro y el mango vive
                // en -9/32; se levanta para que el mango quede en la mano y la punta adelante. (o_o)
                float scale = PikeHold.HALBERD_SCALE;
                pose.translate(PikeHold.armCenterX(leftHand),
                        PikeHold.halberdY(scale), 0.0F);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.scale(scale, scale, 1.0F);
            }
            renderer.renderItem(entity, stack, ItemDisplayContext.NONE, leftHand,
                    pose, buffer, light);
            return;
        } else if (context != ItemDisplayContext.GUI
                && entity instanceof AbstractClientPlayer player
                && stack.is(ItemTags.HOES)) {
            // **La azada: erguida en reposo y acostada hacia al frente al golpear**, barriendo
            // de un lado al otro con el brazo y el torso (mismo signo que la pose: si el amague
            // esta de un lado, el tajo sale para el contrario). Se deshace el marco del item y
            // el giro del brazo, se toma la mirada y se orienta el sprite; el angulo de barrido
            // sale de la pose que mueve el brazo. (o_o)
            cortescombat$toArmFrame(pose, leftHand);
            pose.translate(PikeHold.armCenterX(leftHand), PikeHold.HAND_Y, 0.0F);
            BodyPose bodyPose = BodyPoseDispatcher.snapshot(player, ItemViewModel.partialTick());
            boolean mainHand = (player.getMainArm() == HumanoidArm.RIGHT) != leftHand;
            float posePitch = mainHand ? bodyPose.rightArmPitch() : bodyPose.leftArmPitch();
            float poseYaw = mainHand ? bodyPose.rightArmYaw() : bodyPose.leftArmYaw();
            float poseRoll = mainHand ? bodyPose.rightArmRoll() : bodyPose.leftArmRoll();
            float armPitch = -(float) Math.PI / 10.0F + (float) Math.toRadians(posePitch);
            Quaternionf armRot = new Quaternionf().rotationZYX(
                    (float) Math.toRadians(poseRoll),
                    (float) Math.toRadians(poseYaw), armPitch);
            pose.mulPose(armRot.conjugate());
            float lookPitch = (float) Math.toRadians(player.getXRot());
            float lookYaw = (float) Math.toRadians(
                    Mth.wrapDegrees(player.getYRot() - player.yBodyRot));
            pose.mulPose(new Quaternionf().rotationY(lookYaw)
                    .mul(new Quaternionf().rotationX(lookPitch)));
            float amount = BodyPoseDispatcher.hoeSlashAmount(player);
            float restYaw = mainHand ? BodyPoses.onTheHaft().rightArmYaw()
                    : BodyPoses.onTheHaft().leftArmYaw();
            pose.mulPose(Axis.YP.rotationDegrees(HoeHold.sweepDegrees(
                    poseYaw, restYaw, bodyPose.bodyYaw(), amount)));
            pose.translate(0.0F, HoeHold.shiftY(amount), HoeHold.shiftZ(amount));
            pose.mulPose(Axis.XP.rotationDegrees(HoeHold.tiltX(amount)));
            pose.mulPose(Axis.ZP.rotationDegrees(HoeHold.UPRIGHT_Z));
            pose.scale(HoeHold.SCALE, HoeHold.SCALE, HoeHold.SCALE);
            renderer.renderItem(entity, stack, ItemDisplayContext.NONE, leftHand,
                    pose, buffer, light);
            return;
        }
        renderer.renderItem(entity, stack, context, leftHand, pose, buffer, light);
    }

    /** Deshace el marco del item de vanilla y deja el origen del hombro con +Y a lo largo del brazo. (o_o) */
    private static void cortescombat$toArmFrame(PoseStack pose, boolean leftHand) {
        pose.translate(leftHand ? 1.0F / 16.0F : -1.0F / 16.0F, -0.125F, 0.625F);
        pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
    }

    /** Si el item de la mano se lleva al hombro (nuestros arcabuces y el Colimador). (o_o) */
    private static boolean cortescombat$shouldered(AbstractClientPlayer player, boolean leftHand,
                                                  ItemStack stack) {
        boolean main = (player.getMainArm() == HumanoidArm.RIGHT) != leftHand;
        if (!main) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ArcabuzItem || item instanceof ColimadorItem;
    }

    /** El tridente y la lanza comparten herramienta de tercera persona: apuntan al frente. (o_o) */
    private static boolean cortescombat$isPike(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof AbstractClientPlayer)) {
            return false;
        }
        if (stack.is(net.minecraft.world.item.Items.TRIDENT)) {
            return true;
        }
        if (!stack.is(HALBERD_TAG)) {
            return false;
        }
        String mode = com.cortes.combat.platform.ItemStances.modeId(stack);
        return "lanza".equalsIgnoreCase(mode) || "lance".equalsIgnoreCase(mode);
    }

    private static final TagKey<Item> HALBERD_TAG = ItemTags.create(
            com.cortes.combat.platform.ResourceIds.rl("profile/halberd"));
}
