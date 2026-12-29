package com.cortes.combat.client;

import com.cortes.combat.furfun.Napoleoco;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** El renderer de Napoleoco: su PNG billboard. (o_o) */
public class NapoleocoRenderer extends BillboardRenderer<Napoleoco> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/napoleoco.png");

    public NapoleocoRenderer(EntityRendererProvider.Context context) {
        // El sprite es 109x214: se mantiene la proporcion (0.9 de ancho, ~1.77 de alto). (o_o)
        super(context, TEXTURE, 0.9F, 0.9F * 214.0F / 109.0F, 0.05F);
    }
}
