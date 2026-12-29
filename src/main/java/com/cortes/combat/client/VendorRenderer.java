package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorNpc;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El renderer del vendedor IA: PNG billboard. (o_o) */
public class VendorRenderer extends BillboardRenderer<VendorNpc> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/vendor_ia.png");

    public VendorRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, 1.0F, 1.8F, 0.05F);
    }
}
