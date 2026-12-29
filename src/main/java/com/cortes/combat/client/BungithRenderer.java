package com.cortes.combat.client;

import com.cortes.combat.furfun.Bungith;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El renderer de Bungith, el conejo malvado: PNG billboard grande. (o_o) */
public class BungithRenderer extends BillboardRenderer<Bungith> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/bungith.png");

    public BungithRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, 2.4F, 2.8F, 0.12F);
    }
}
