package com.cortes.combat.mixin;

import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Las capas de la ballesta que no tienen modulo ni plantilla: <b>en 1.20.1 el tinte no tiene
 * alfa</b>, asi que devolver alfa cero en {@code CrossbowColors} no las apaga (1.20.1 solo lee
 * RGB en {@code ItemRenderer.renderQuadList}); se dibujaban siempre puestas.
 *
 * <p><b>Se rehace el bucle solo cuando hay una capa que ocultar.</b> La capa 1 es la punta del
 * modulo y la capa 2 la del nivel de refuerzo; {@code ItemModelGenerator} numera las capas en ese
 * orden. Si el stack no es una ballesta o no tiene capas ocultas, se deja correr el metodo de
 * vanilla entero. Si hay alguna, se emiten las demas quads con el mismo color que vanilla pedia a
 * {@code ItemColors}. (o_o)</p>
 */
@Mixin(ItemRenderer.class)
public abstract class CrossbowLayerVisibilityMixin {

    /** La tabla de tintes del renderer, para replicar el color de cada quad. (o_o) */
    @Shadow
    @Final
    private ItemColors itemColors;

    @Inject(require = 1, method = "renderQuadList", at = @At("HEAD"), cancellable = true)
    private void cortescombat$skipEmptyCrossbowLayers(PoseStack pose, VertexConsumer consumer,
                                                      List<BakedQuad> quads, ItemStack stack,
                                                      int packedLight, int packedOverlay,
                                                      CallbackInfo ci) {
        if (!stack.is(Items.CROSSBOW)) {
            return;
        }
        boolean hideAny = false;
        for (BakedQuad quad : quads) {
            if (cortescombat$hiddenLayer(stack, quad.getTintIndex())) {
                hideAny = true;
                break;
            }
        }
        if (!hideAny) {
            return;
        }
        PoseStack.Pose posePose = pose.last();
        boolean tinted = !stack.isEmpty();
        for (BakedQuad quad : quads) {
            if (cortescombat$hiddenLayer(stack, quad.getTintIndex())) {
                continue;
            }
            float red = 1.0F;
            float green = 1.0F;
            float blue = 1.0F;
            if (tinted && quad.isTinted()) {
                int colour = this.itemColors.getColor(stack, quad.getTintIndex());
                red = (float) (colour >> 16 & 255) / 255.0F;
                green = (float) (colour >> 8 & 255) / 255.0F;
                blue = (float) (colour & 255) / 255.0F;
            }
            consumer.putBulkData(posePose, quad, red, green, blue, packedLight, packedOverlay);
        }
        ci.cancel();
    }

    /** Si esta capa de la ballesta no tiene que verse con el stack actual. (o_o) */
    private static boolean cortescombat$hiddenLayer(ItemStack stack, int tintIndex) {
        if (tintIndex == 1) {
            CrossbowModule module = WeaponData.crossbowModule(stack);
            return module == null || module == CrossbowModule.NONE;
        }
        if (tintIndex == 2) {
            return WeaponData.crossbowLevel(stack) <= 0;
        }
        return false;
    }
}
