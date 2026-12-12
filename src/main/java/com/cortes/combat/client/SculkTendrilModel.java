package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.warden.SculkTendril;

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
 * El modelo del zarcillo de sculk: <b>un pico que sube del piso y se sacude</b>. (o_o)
 *
 * <p><b>Tres tramos que se angostan hacia arriba, y nada colgando.</b> La version anterior tenia
 * una cruz de cajas que bajaba hasta los pies y dos planos de ancho cero: en el juego se leia como
 * algo que salia del techo o apuntaba para abajo. Un pico se lee de un vistazo desde cualquier
 * angulo, que es todo lo que este ataque necesita (el jugador tiene que ver DONDE brota). (o_o)</p>
 *
 * <p><b>El brote se dibuja moviendo el pivote, no escalando.</b> El pivote esta en los pies (y = 24
 * en espacio de modelo); {@link #setupAnim} lo baja dieciseis pixeles bajo el piso cuando
 * {@code growth} vale cero y lo sube con el reloj. Escalar habria estirado los planos y el sculk no
 * crece asi: <em>emerge</em>. (o_o)</p>
 *
 * <p><b>La textura es de 64x64</b> y los UV son los del export; no hay retoque. (o_o)</p>
 */
public class SculkTendrilModel extends HierarchicalModel<SculkTendril> {

    /** Donde se hornea este modelo. La registra {@code CortesCombatClient}. (o_o) */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceIds.rl("sculk_tendril"), "main");

    /** Lo que mide el brote, en pixeles de modelo: tambien lo que baja para esconderse. (o_o) */
    private static final float HEIGHT = 17.0F;

    private static final CubeDeformation NONE = new CubeDeformation(0.0F);

    private final ModelPart root;
    private final ModelPart tendril;

    public SculkTendrilModel(ModelPart root) {
        this.root = root;
        this.tendril = root.getChild("tendril");
    }

    /**
     * El esqueleto: <b>tres tramos hacia arriba, cada uno mas angosto</b>. (o_o)
     *
     * <p><b>El piso es y = 0 y arriba es POSITIVO.</b> El zarcillo se dibuja con un
     * {@code EntityRenderer} crudo, que <em>no</em> pasa por el {@code scale(-1, -1, 1)} de
     * {@code LivingEntityRenderer}: la Y del modelo va directo al mundo. Por eso la base va en cero
     * y la punta en 17; con la convencion de los modelos vivientes (pies en 24) el brote salia
     * invertido y flotando dos bloques. (o_o)</p>
     *
     * <p>Los UV salen del export del dueno. (o_o)</p>
     */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();

        PartDefinition tendril = parts.addOrReplaceChild("tendril", CubeListBuilder.create()
                        // Base apoyada en el piso (y = 0).
                        .texOffs(32, 0)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F, NONE)
                        // Cuerpo.
                        .texOffs(32, 9)
                        .addBox(-1.5F, 4.0F, -1.5F, 3.0F, 7.0F, 3.0F, NONE)
                        // Punta: el pico, lo mas angosto arriba.
                        .texOffs(0, 32)
                        .addBox(-1.0F, 11.0F, -1.0F, 2.0F, 6.0F, 2.0F, NONE),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /**
     * El brote: el pivote sube con {@code growth} y el pico <b>se sacude</b>. (o_o)
     *
     * <p><b>Dos senos a distinta frecuencia y amplitud chica</b> (unos tres grados y medio): el
     * zarcillo esta vivo y vibrando, no es una estaca. La sacudida se multiplica por
     * {@code growth} para que el aviso en el piso sea una piedra quieta y el brote arranque con el
     * movimiento. (o_o)</p>
     *
     * <p>El {@code ageInTicks} que llega ya trae la fraccion de frame del renderer, asi que la
     * salida es fluida y no a saltos de tick. (o_o)</p>
     */
    @Override
    public void setupAnim(SculkTendril entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float grow = entity.growth(ageInTicks);
        // **Se esconde hacia ABAJO con Y negativa.** El origen del modelo esta en el piso y arriba es
        // positivo: restar la altura lo mete en la tierra y el crecimiento lo levanta hasta cero. Con
        // la Y positiva el brote "brotaba" desde el cielo. (o_o)
        this.tendril.y = -(1.0F - grow) * HEIGHT;
        float shake = Mth.sin(ageInTicks * 1.7F) * 0.055F + Mth.sin(ageInTicks * 3.1F) * 0.02F;
        this.tendril.zRot = shake * grow;
        this.tendril.xRot = Mth.sin(ageInTicks * 2.3F + 1.1F) * 0.05F * grow;
    }
}
