package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.warden.SculkGob;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * El gob de sculk: un cubo central y ocho pegotes alrededor, <b>hechos por codigo</b>. (o_o)
 *
 * <p><b>La amalgama es el punto.</b> No es una esfera prolija: es una masa de bloques de pixeles de
 * sculk de tamanos distintos, cada uno con su UV tomada de un rincon distinto de la misma textura.
 * Que las caras no coincidan es lo que se lee como "esto esta hecho de pedazos", y por eso los
 * offsets de UV no siguen un patron. (o_o)</p>
 *
 * <p><b>Todo el modelo gira alrededor del origen</b> (los pies de la entidad); el renderer lo sube
 * media caja para centrarlo. Asi el giro no tiene que compensar ninguna traslacion. (o_o)</p>
 */
public class SculkGobModel extends HierarchicalModel<SculkGob> {

    /** Donde se hornea este modelo. La registra {@code CortesCombatClient}. (o_o) */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceIds.rl("sculk_gob"), "main");

    private static final CubeDeformation NONE = new CubeDeformation(0.0F);

    private final ModelPart root;

    public SculkGobModel(ModelPart root) {
        this.root = root;
    }

    /**
     * El esqueleto: un nucleo de cinco pixeles y ocho pegotes de dos a tres. (o_o)
     *
     * <p>Los UV son los del atlas del sculk de 64x64: cada pegote toma una esquina distinta para
     * que la masa no se vea como un cubo con la misma cara repetida. (o_o)</p>
     */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("gob", CubeListBuilder.create(),
                PartPose.ZERO);
        lump(root, "core", 0, 0, 0.0F, 0.0F, 0.0F, 5.0F, 5.0F, 5.0F);
        lump(root, "lump_a", 16, 0, -4.0F, -1.0F, -1.0F, 3.0F, 3.0F, 3.0F);
        lump(root, "lump_b", 32, 0, 2.0F, -3.0F, 0.0F, 2.0F, 2.0F, 2.0F);
        lump(root, "lump_c", 48, 0, -1.0F, 2.0F, -3.0F, 3.0F, 2.0F, 3.0F);
        lump(root, "lump_d", 0, 16, 1.0F, 1.0F, 2.0F, 2.0F, 3.0F, 2.0F);
        lump(root, "lump_e", 16, 16, -3.0F, 3.0F, 1.0F, 2.0F, 2.0F, 2.0F);
        lump(root, "lump_f", 32, 16, 3.0F, 0.0F, -2.0F, 3.0F, 3.0F, 2.0F);
        lump(root, "lump_g", 48, 16, -2.0F, -3.0F, 3.0F, 2.0F, 2.0F, 3.0F);
        lump(root, "lump_h", 0, 32, 2.0F, 3.0F, 3.0F, 2.0F, 2.0F, 2.0F);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Un pegote centrado en su pivote, para no repetir el medio tamano en cada linea. (o_o) */
    private static void lump(PartDefinition parent, String name, int u, int v, float x, float y,
                             float z, float width, float height, float depth) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v)
                        .addBox(-width * 0.5F, -height * 0.5F, -depth * 0.5F, width, height, depth,
                                NONE),
                PartPose.offset(x, y, z));
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /**
     * El temblor de la masa: se mece un poco mientras vuela. (o_o)
     *
     * <p>El giro grande lo hace el renderer con la pose; esto es el pulso de la carne, que es lo que
     * separa "un cubo girando" de "algo vivo". (o_o)</p>
     */
    @Override
    public void setupAnim(SculkGob entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root.zRot = Mth.sin(ageInTicks * 0.7F) * 0.08F;
        this.root.yRot = Mth.sin(ageInTicks * 0.45F) * 0.14F;
        this.root.xRot = Mth.cos(ageInTicks * 0.6F) * 0.06F;
    }
}
