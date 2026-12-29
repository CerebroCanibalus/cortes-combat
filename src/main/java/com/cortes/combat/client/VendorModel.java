package com.cortes.combat.client;

import com.cortes.combat.furfun.VendorNpc;
import com.cortes.combat.platform.ResourceIds;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * El vendedor robot: cuatro patas articuladas, chasis metalico y una camara de vidrio con tapa y
 * antena. El logo de Qwen flota adentro y lo dibuja {@link VendorRenderer} (es un quad con su
 * propia textura, encima del vidrio). (o_o)
 *
 * <p>Las coordenadas usan pixeles de modelo con la Y hacia abajo (0 = arriba, 24 = piso). La
 * camara ocupa y 2..12, el chasis 13..17 y las patas 16..24; el pivote de la cabeza esta en el
 * cuello (y = 12) asi que el vidrio gira hacia el jugador como una camara montada. (^o^)</p>
 */
public class VendorModel extends HierarchicalModel<VendorNpc> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceIds.rl("vendor_ia"), "main");

    /** Altura (en pixeles de modelo) del centro de la camara, relativa al pivote de la cabeza. (o_o) */
    public static final float CHAMBER_CENTER_Y = -5.0F;

    private final ModelPart root;
    public final ModelPart body;
    public final ModelPart head;
    public final ModelPart glass;
    public final ModelPart cap;
    public final ModelPart antenna;
    public final ModelPart legFL;
    public final ModelPart legFR;
    public final ModelPart legBL;
    public final ModelPart legBR;
    public final ModelPart shinFL;
    public final ModelPart shinFR;
    public final ModelPart shinBL;
    public final ModelPart shinBR;

    public VendorModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.glass = this.head.getChild("glass");
        this.cap = this.head.getChild("cap");
        this.antenna = this.head.getChild("antenna");
        this.legFL = root.getChild("legFL");
        this.legFR = root.getChild("legFR");
        this.legBL = root.getChild("legBL");
        this.legBR = root.getChild("legBR");
        this.shinFL = this.legFL.getChild("shinFL");
        this.shinFR = this.legFR.getChild("shinFR");
        this.shinBL = this.legBL.getChild("shinBL");
        this.shinBR = this.legBR.getChild("shinBR");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-6.0F, -4.0F, -5.0F, 12.0F, 4.0F, 10.0F)
                        .texOffs(48, 24).addBox(-6.0F, -5.0F, -5.0F, 12.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0.0F, -5.0F, 0.0F));
        head.addOrReplaceChild("glass", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("cap", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-6.0F, -12.0F, -6.0F, 12.0F, 2.0F, 12.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("antenna", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(0.0F, -3.0F, -1.0F, 1.0F, 3.0F, 1.0F),
                PartPose.offset(3.0F, -12.0F, 0.0F));
        leg(root, "legFL", "shinFL", -5.0F, 16.0F, -4.0F);
        leg(root, "legFR", "shinFR", 5.0F, 16.0F, -4.0F);
        leg(root, "legBL", "shinBL", -5.0F, 16.0F, 4.0F);
        leg(root, "legBR", "shinBR", 5.0F, 16.0F, 4.0F);
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void leg(PartDefinition root, String legName, String shinName,
                            float x, float y, float z) {
        PartDefinition leg = root.addOrReplaceChild(legName, CubeListBuilder.create()
                        .texOffs(16, 48).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                        .texOffs(0, 48).addBox(-1.0F, 2.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(x, y, z));
        leg.addOrReplaceChild(shinName, CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(16, 64).addBox(-1.5F, 2.0F, -1.5F, 3.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 5.0F, 0.0F));
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(VendorNpc entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        // El cuerpo flota un pixel arriba y abajo: se lee como servos sosteniendo el chasis. (o_o)
        this.body.y = 17.0F + Mth.sin(ageInTicks * 0.07F) * 0.6F;
        // La camara gira hacia el jugador desde el cuello, con un vaiven chico propio. (o_o)
        this.head.yRot = Mth.clamp(netHeadYaw, -80.0F, 80.0F) * Mth.DEG_TO_RAD * 0.75F
                + Mth.sin(ageInTicks * 0.04F) * 0.03F;
        this.head.xRot = Mth.clamp(headPitch, -35.0F, 35.0F) * Mth.DEG_TO_RAD * 0.8F
                + Mth.sin(ageInTicks * 0.05F) * 0.02F;
        this.antenna.xRot = Mth.sin(ageInTicks * 0.25F) * 0.12F + 0.05F;
        float walk = limbSwing * 1.15F;
        legStep(this.legFL, this.shinFL, walk, limbSwingAmount, -0.14F, 0.0F, ageInTicks);
        legStep(this.legFR, this.shinFR, walk, limbSwingAmount, 0.14F, Mth.PI, ageInTicks);
        legStep(this.legBL, this.shinBL, walk, limbSwingAmount, -0.14F, Mth.PI, ageInTicks);
        legStep(this.legBR, this.shinBR, walk, limbSwingAmount, 0.14F, 0.0F, ageInTicks);
    }

    private static void legStep(ModelPart leg, ModelPart shin, float walk, float amount,
                                float splay, float phase, float age) {
        float idle = Mth.sin(age * 0.11F + phase) * 0.03F;
        leg.xRot = Mth.cos(walk + phase) * 0.55F * amount + idle;
        leg.zRot = splay + Mth.sin(age * 0.08F + phase) * 0.02F;
        shin.xRot = -Math.max(0.0F, Mth.cos(walk + phase + 0.6F)) * 0.55F * amount - 0.05F;
    }
}
