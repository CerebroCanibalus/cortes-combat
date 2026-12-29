package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * El sombrero de bruja del Helluva Bunny: tres piezas ({@code cone}, {@code band} y
 * {@code buckle}) sobre el pivote de la cabeza del conejo. (o_o)
 *
 * <p><b>Mismo pivote que la cabeza del {@code RabbitModel}</b> ({@code (0, 16, -1)} en pixeles
 * de modelo) y las cajas puestas en coordenadas de la cabeza: asi la capa solo copia
 * {@code xRot}/{@code yRot} de la cabeza y el sombrero la sigue. En este espacio la Y crece
 * hacia ABAJO, por eso el cono sube con valores negativos. (o_o)</p>
 *
 * <p>La textura es un gris claro con ruido: los colores salen del tinte de vertice que pone
 * {@link WitchHatLayer} sobre cada pieza (morado el sombrero, dorado la cinta, claro la
 * hebilla). (^o^)</p>
 */
public final class WitchHatModel {

    /** Donde se hornea este modelo. La registra {@code CortesCombatClient}. (o_o) */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceIds.rl("witch_hat"), "main");

    /** Pivote de la cabeza del {@code RabbitModel}: {@code (0, 16, -1)}. (o_o) */
    private static final float HEAD_Y = 16.0F;
    private static final float HEAD_Z = -1.0F;

    public final ModelPart cone;
    public final ModelPart band;
    public final ModelPart buckle;

    public WitchHatModel(ModelPart root) {
        this.cone = root.getChild("cone");
        this.band = root.getChild("band");
        this.buckle = root.getChild("buckle");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartPose pivot = PartPose.offset(0.0F, HEAD_Y, HEAD_Z);
        // La cabeza ocupa x -2.5..2.5, y -4..0 (arriba es -4), z -5..0. El ala del sombrero
        // arranca sobre -4 y pasa de largo por todos lados. (o_o)
        root.addOrReplaceChild("cone", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6.0F, -5.0F, -8.0F, 12.0F, 1.0F, 10.0F)  // ala
                .addBox(-4.0F, -8.0F, -6.0F, 8.0F, 3.0F, 7.0F)    // tramo 1
                .addBox(-3.0F, -11.0F, -5.0F, 6.0F, 3.0F, 5.0F)   // tramo 2
                .addBox(-2.0F, -13.5F, -4.0F, 4.0F, 2.5F, 3.0F)   // tramo 3
                .addBox(-1.0F, -15.5F, -3.0F, 2.0F, 2.0F, 1.5F)   // tramo 4
                .addBox(-0.5F, -17.0F, -2.5F, 1.0F, 1.5F, 1.0F), pivot); // punta
        root.addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.3F, -6.5F, -6.3F, 8.6F, 1.3F, 7.6F), pivot);
        root.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.0F, -6.3F, -6.6F, 2.0F, 1.0F, 0.4F), pivot);
        return LayerDefinition.create(mesh, 32, 32);
    }
}
