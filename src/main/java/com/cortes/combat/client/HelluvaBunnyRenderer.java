package com.cortes.combat.client;

import com.cortes.combat.furfun.HelluvaBunny;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * El renderer del Helluva Bunny: el conejo malvado de vanilla ({@code caerbannog}) con un
 * sombrero de bruja encima. (o_o)
 *
 * <p><b>Es un {@code LivingEntityRenderer} y no un {@code RabbitRenderer}</b> porque el tipo
 * de la entidad es {@code HelluvaBunny} y el proveedor pide {@code EntityRenderer<HelluvaBunny>}
 * exacto; reusar el {@code RabbitModel} de vanilla con {@link WitchHatLayer} da lo mismo y sin
 * casts. (o_o)</p>
 *
 * <p>La escala es x3.0: el conejo de vanilla mide medio bloque y el jefe tiene que leerse
 * desde lejos (la caja de colision es 1.2 x 1.5). (^o^)</p>
 */
public class HelluvaBunnyRenderer extends LivingEntityRenderer<HelluvaBunny, RabbitModel<HelluvaBunny>> {

    /** El conejo blanco de ojos rojos de vanilla: cara de jefe. (o_o) */
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/rabbit/caerbannog.png");

    private static final float SCALE = 3.0F;

    public HelluvaBunnyRenderer(EntityRendererProvider.Context context) {
        super(context, new RabbitModel<>(context.bakeLayer(ModelLayers.RABBIT)), 0.9F);
        this.addLayer(new WitchHatLayer(this,
                new WitchHatModel(context.bakeLayer(WitchHatModel.LAYER))));
    }

    @Override
    public ResourceLocation getTextureLocation(HelluvaBunny entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(HelluvaBunny entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
