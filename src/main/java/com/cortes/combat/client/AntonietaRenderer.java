package com.cortes.combat.client;

import com.cortes.combat.furfun.Antonieta;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * El renderer de Antonieta: su PNG billboard, que se hincha mientras le corre la mecha. (o_o)
 */
public class AntonietaRenderer extends BillboardRenderer<Antonieta> {

    private static final ResourceLocation TEXTURE = ResourceIds.rl("textures/entity/antonieta.png");

    /** Cuanto se infla al final de la mecha (45 %). (o_o) */
    private static final float SWELL = 0.45F;

    public AntonietaRenderer(EntityRendererProvider.Context context) {
        // El PNG es 1220x1079: 1.5 de ancho y 1.33 de alto para no deformarlo. (o_o)
        super(context, TEXTURE, 1.5F, 1.5F * 1079.0F / 1220.0F, 0.05F);
    }

    @Override
    protected float inflate(Antonieta entity, float partialTick) {
        return 1.0F + SWELL * entity.getFuseProgress(partialTick);
    }
}
