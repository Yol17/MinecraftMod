package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class PatagotitanMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-10.0F, -9.0F, -18.0F, 20.0F, 20.0F, 36.0F)
                        .texOffs(54, 56).addBox(-7.0F, -11.0F, -12.0F, 14.0F, 2.0F, 24.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(174, 0).addBox(-5.5F, -5.0F, -15.0F, 11.0F, 11.0F, 18.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, -15.0F, -0.62F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(130, 56).addBox(-4.5F, -4.0F, -15.0F, 9.0F, 9.0F, 16.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck3", CubeListBuilder.create()
                        .texOffs(48, 83).addBox(-3.5F, -3.0F, -14.0F, 7.0F, 7.0F, 15.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(22, 107).addBox(-3.5F, -4.0F, -6.0F, 7.0F, 7.0F, 8.0F)
                        .texOffs(52, 107).addBox(-3.0F, -0.5F, -11.0F, 6.0F, 4.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -13.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-6.5F, -6.0F, 0.0F, 13.0F, 13.0F, 18.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 16.0F, -0.22F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 9.0F, 18.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 17.0F, -0.04F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 83).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 18.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 17.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(92, 83).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 18.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 17.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(134, 83).addBox(-3.0F, -4.0F, -3.5F, 6.0F, 14.0F, 7.0F),
                PartPose.offsetAndRotation(-7.0F, 2.0F, -12.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(160, 83).addBox(-3.0F, -4.0F, -3.5F, 6.0F, 14.0F, 7.0F),
                PartPose.offsetAndRotation(7.0F, 2.0F, -12.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(186, 83).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 11.0F, 6.0F)
                        .texOffs(76, 107).addBox(-3.0F, 10.5F, -4.0F, 6.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(208, 83).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 11.0F, 6.0F)
                        .texOffs(102, 107).addBox(-3.0F, 10.5F, -4.0F, 6.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(180, 56).addBox(-3.5F, -5.0F, -4.5F, 7.0F, 16.0F, 9.0F),
                PartPose.offsetAndRotation(-6.5F, 1.0F, 12.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(212, 56).addBox(-3.5F, -5.0F, -4.5F, 7.0F, 16.0F, 9.0F),
                PartPose.offsetAndRotation(6.5F, 1.0F, 12.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(230, 83).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 11.0F, 6.0F)
                        .texOffs(128, 107).addBox(-3.0F, 10.5F, -4.0F, 6.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 10.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(0, 107).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 11.0F, 6.0F)
                        .texOffs(154, 107).addBox(-3.0F, 10.5F, -4.0F, 6.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 10.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private PatagotitanMesh() {
    }
}
