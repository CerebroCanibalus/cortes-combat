package com.cortes.combat.client;

import com.cortes.combat.furfun.Furro;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El renderer del furro besucon: un PNG billboard. (o_o) */
public class FurroRenderer extends BillboardRenderer<Furro> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/furro.png");

    public FurroRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, 1.0F, 1.4F, 0.08F);
    }
}
