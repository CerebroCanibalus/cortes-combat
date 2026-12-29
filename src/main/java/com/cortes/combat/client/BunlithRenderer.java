package com.cortes.combat.client;

import com.cortes.combat.furfun.Bunlith;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El renderer de Bunlith, el conejo malvado: PNG billboard grande. (o_o) */
public class BunlithRenderer extends BillboardRenderer<Bunlith> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/bunlith.png");

    public BunlithRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, 2.4F, 2.8F, 0.12F);
    }
}
